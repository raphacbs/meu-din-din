package com.meudindin.api.finance.service;

import com.meudindin.api.common.ResourceNotFoundException;
import com.meudindin.api.common.ValidationException;
import com.meudindin.api.finance.domain.TransactionTagEntity;
import com.meudindin.api.finance.domain.UserEntity;
import com.meudindin.api.finance.domain.UserTagEntity;
import com.meudindin.api.finance.repository.TransactionTagRepository;
import com.meudindin.api.finance.repository.TransactionTagRepository.TagUsageView;
import com.meudindin.api.finance.repository.UserRepository;
import com.meudindin.api.finance.repository.UserTagRepository;
import com.meudindin.api.finance.web.TagRenameResponse;
import com.meudindin.api.finance.web.TagSummaryResponse;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TagService {

    public static final String DEFAULT_TAG_COLOR = "#64748B";

    private static final int MAX_TAG_LENGTH = 128;
    private static final Pattern HEX_COLOR = Pattern.compile("^#[0-9A-Fa-f]{6}$");

    private final TransactionTagRepository transactionTagRepository;
    private final UserTagRepository userTagRepository;
    private final UserRepository userRepository;

    public TagService(
            TransactionTagRepository transactionTagRepository,
            UserTagRepository userTagRepository,
            UserRepository userRepository
    ) {
        this.transactionTagRepository = transactionTagRepository;
        this.userTagRepository = userTagRepository;
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public List<TagSummaryResponse> list(Long userId) {
        Map<String, String> colors = loadColorMap(userId);
        return transactionTagRepository.findTagUsageByUserId(userId).stream()
                .map(view -> toSummary(view, colors))
                .toList();
    }

    @Transactional
    public TagSummaryResponse upsert(Long userId, String name, String color) {
        String tagName = normalizeTag(name, "name");
        String tagColor = normalizeColor(color);

        UserTagEntity entity = userTagRepository.findByUserIdAndName(userId, tagName)
                .orElseGet(UserTagEntity::new);

        if (entity.getId() == null) {
            entity.setUser(loadUser(userId));
            entity.setName(tagName);
        }

        entity.setColor(tagColor);
        userTagRepository.save(entity);

        long usageCount = countUsage(userId, tagName);
        return new TagSummaryResponse(tagName, usageCount, tagColor);
    }

    @Transactional
    public TagRenameResponse rename(Long userId, String from, String to) {
        String fromTag = normalizeTag(from, "from");
        String toTag = normalizeTag(to, "to");
        if (fromTag.equals(toTag)) {
            throw new ValidationException("from and to must be different");
        }

        List<TransactionTagEntity> sources =
                transactionTagRepository.findByUserIdAndTagOrderByTransactionIdAsc(userId, fromTag);

        int renamedCount = 0;
        int mergedCount = 0;

        for (TransactionTagEntity source : sources) {
            Long transactionId = source.getTransaction().getId();
            if (transactionTagRepository.existsByUserIdAndTransactionIdAndTag(userId, transactionId, toTag)) {
                transactionTagRepository.delete(source);
                mergedCount++;
            } else {
                source.setTag(toTag);
                transactionTagRepository.save(source);
                renamedCount++;
            }
        }

        userTagRepository.findByUserIdAndName(userId, fromTag).ifPresent(catalogTag -> {
            userTagRepository.findByUserIdAndName(userId, toTag).ifPresentOrElse(
                    existing -> userTagRepository.delete(catalogTag),
                    () -> {
                        catalogTag.setName(toTag);
                        userTagRepository.save(catalogTag);
                    }
            );
        });

        return new TagRenameResponse(renamedCount, mergedCount);
    }

    @Transactional
    public void delete(Long userId, String tagName) {
        String tag = normalizeTag(tagName, "tagName");
        transactionTagRepository.deleteByUserIdAndTag(userId, tag);
        userTagRepository.deleteByUserIdAndName(userId, tag);
    }

    private Map<String, String> loadColorMap(Long userId) {
        Map<String, String> colors = new HashMap<>();
        for (UserTagEntity catalogTag : userTagRepository.findByUserIdOrderByNameAsc(userId)) {
            colors.put(catalogTag.getName(), catalogTag.getColor());
        }
        return colors;
    }

    private TagSummaryResponse toSummary(TagUsageView view, Map<String, String> colors) {
        return new TagSummaryResponse(
                view.getName(),
                view.getUsageCount(),
                colors.getOrDefault(view.getName(), DEFAULT_TAG_COLOR)
        );
    }

    private long countUsage(Long userId, String tagName) {
        return transactionTagRepository.findTagUsageByUserId(userId).stream()
                .filter(view -> view.getName().equals(tagName))
                .mapToLong(TagUsageView::getUsageCount)
                .findFirst()
                .orElse(0L);
    }

    private UserEntity loadUser(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(ResourceNotFoundException::new);
    }

    private String normalizeColor(String color) {
        if (color == null) {
            throw new ValidationException("color must not be blank");
        }
        String trimmed = color.trim();
        if (!HEX_COLOR.matcher(trimmed).matches()) {
            throw new ValidationException("color must be a hex color like #RRGGBB");
        }
        return trimmed.toUpperCase();
    }

    private String normalizeTag(String tag, String fieldName) {
        if (tag == null) {
            throw new ValidationException(fieldName + " must not be blank");
        }
        String trimmed = tag.trim();
        if (trimmed.isEmpty()) {
            throw new ValidationException(fieldName + " must not be blank");
        }
        if (trimmed.length() > MAX_TAG_LENGTH) {
            throw new ValidationException(fieldName + " must be at most " + MAX_TAG_LENGTH + " characters");
        }
        return trimmed.toUpperCase(Locale.ROOT);
    }
}
