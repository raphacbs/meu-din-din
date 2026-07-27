package com.meudindin.api.finance.service;

import com.meudindin.api.common.ResourceNotFoundException;
import com.meudindin.api.common.ValidationException;
import com.meudindin.api.finance.domain.AttachmentMetadataEntity;
import com.meudindin.api.finance.domain.RecurrenceRuleEntity;
import com.meudindin.api.finance.domain.RecurrenceSeriesStatus;
import com.meudindin.api.finance.domain.TransactionEntity;
import com.meudindin.api.finance.domain.TransactionGroupEntity;
import com.meudindin.api.finance.domain.TransactionGroupType;
import com.meudindin.api.finance.domain.TransactionStatus;
import com.meudindin.api.finance.domain.TransactionTagEntity;
import com.meudindin.api.finance.domain.TransactionType;
import com.meudindin.api.finance.domain.UserEntity;
import com.meudindin.api.finance.repository.AttachmentMetadataRepository;
import com.meudindin.api.finance.repository.RecurrenceRuleRepository;
import com.meudindin.api.finance.repository.TransactionGroupRepository;
import com.meudindin.api.finance.repository.TransactionRepository;
import com.meudindin.api.finance.repository.TransactionTagRepository;
import com.meudindin.api.finance.repository.UserRepository;
import com.meudindin.api.finance.web.AttachmentRequest;
import com.meudindin.api.finance.web.AttachmentResponse;
import com.meudindin.api.finance.web.AttachmentUpdateRequest;
import com.meudindin.api.finance.web.InstallmentGroupUpdateRequest;
import com.meudindin.api.finance.web.InstallmentRequest;
import com.meudindin.api.finance.web.RecurrenceRequest;
import com.meudindin.api.finance.web.TransactionBatchDeleteItemRequest;
import com.meudindin.api.finance.web.TransactionBatchDeleteRequest;
import com.meudindin.api.finance.web.TransactionBatchDeleteResponse;
import com.meudindin.api.finance.web.TransactionBatchFailureResponse;
import com.meudindin.api.finance.web.TransactionBatchSettleRequest;
import com.meudindin.api.finance.web.TransactionBatchSettleResponse;
import com.meudindin.api.finance.web.TransactionGroupResponse;
import com.meudindin.api.finance.web.TransactionResponse;
import com.meudindin.api.finance.web.TransactionUpsertRequest;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

@Service
public class TransactionService {

    public static final int MAX_BATCH_ITEMS = 100;

    private final UserRepository userRepository;
    private final TransactionRepository transactionRepository;
    private final RecurrenceRuleRepository recurrenceRuleRepository;
    private final AttachmentMetadataRepository attachmentMetadataRepository;
    private final TransactionGroupRepository transactionGroupRepository;
    private final TransactionTagRepository transactionTagRepository;
    private final TransactionStatusCalculator statusCalculator;
    private final RecurrenceMaterializationService recurrenceMaterializationService;
    private final EntityManager entityManager;
    private final TransactionTemplate transactionTemplate;

    public TransactionService(
            UserRepository userRepository,
            TransactionRepository transactionRepository,
            RecurrenceRuleRepository recurrenceRuleRepository,
            AttachmentMetadataRepository attachmentMetadataRepository,
            TransactionGroupRepository transactionGroupRepository,
            TransactionTagRepository transactionTagRepository,
            TransactionStatusCalculator statusCalculator,
            RecurrenceMaterializationService recurrenceMaterializationService,
            EntityManager entityManager,
            PlatformTransactionManager transactionManager
    ) {
        this.userRepository = userRepository;
        this.transactionRepository = transactionRepository;
        this.recurrenceRuleRepository = recurrenceRuleRepository;
        this.attachmentMetadataRepository = attachmentMetadataRepository;
        this.transactionGroupRepository = transactionGroupRepository;
        this.transactionTagRepository = transactionTagRepository;
        this.statusCalculator = statusCalculator;
        this.recurrenceMaterializationService = recurrenceMaterializationService;
        this.entityManager = entityManager;
        this.transactionTemplate = new TransactionTemplate(transactionManager);
    }

    @Transactional
    public TransactionResponse create(Long userId, TransactionUpsertRequest request) {
        validateRequest(request);
        UserEntity user = resolveUser(userId);

        if (request.installment() != null) {
            return createInstallmentPurchase(user, request);
        }

        TransactionEntity entity = buildTransaction(user, request);
        if (request.recurrence() != null) {
            RecurrenceRuleEntity rule = createRecurrence(user, request.recurrence(), request.dueDate());
            entity.setRecurrenceRule(rule);
            TransactionGroupEntity group = new TransactionGroupEntity();
            group.setUser(user);
            group.setType(TransactionGroupType.RECORRENCIA);
            group.setSeriesStatus(RecurrenceSeriesStatus.ATIVA);
            group.setRecurrenceRule(rule);
            entity.setTransactionGroup(transactionGroupRepository.save(group));
            entity = transactionRepository.save(entity);
            persistTags(entity, request.tags());
            recurrenceMaterializationService.materializeMissingOccurrences(rule, group, entity);
            return toResponse(entity);
        }
        entity = transactionRepository.save(entity);
        persistTags(entity, request.tags());
        return toResponse(entity);
    }

    @Transactional(readOnly = true)
    public TransactionResponse getById(Long userId, Long transactionId) {
        return toResponse(resolveTransaction(transactionId, userId));
    }

    @Transactional(readOnly = true)
    public List<TransactionResponse> list(Long userId) {
        return transactionRepository.findByUserIdOrderByTransactionDateDesc(userId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<TransactionResponse> extract(Long userId, LocalDate fromDate, LocalDate toDate) {
        LocalDate from = fromDate != null ? fromDate : LocalDate.now().minusDays(30);
        LocalDate to = toDate != null ? toDate : LocalDate.now();
        return transactionRepository.findExtractForUser(userId, from, to).stream().map(this::toResponse).toList();
    }

    @Transactional
    public TransactionResponse update(Long userId, Long transactionId, TransactionUpsertRequest request) {
        validateRequest(request);
        if (request.installment() != null) {
            throw new ValidationException("installment cannot be set on update");
        }
        TransactionEntity entity = resolveTransaction(transactionId, userId);
        if (entity.getCanceledAt() != null) {
            throw new ValidationException("canceled transactions cannot be updated");
        }
        applyCommonFields(entity, request);
        if (request.recurrence() != null) {
            RecurrenceRuleEntity rule = createRecurrence(entity.getUser(), request.recurrence(), request.dueDate());
            entity.setRecurrenceRule(rule);
            if (entity.getTransactionGroup() == null
                    || entity.getTransactionGroup().getType() != TransactionGroupType.RECORRENCIA) {
                TransactionGroupEntity group = new TransactionGroupEntity();
                group.setUser(entity.getUser());
                group.setType(TransactionGroupType.RECORRENCIA);
                group.setSeriesStatus(RecurrenceSeriesStatus.ATIVA);
                group.setRecurrenceRule(rule);
                entity.setTransactionGroup(transactionGroupRepository.save(group));
            } else {
                TransactionGroupEntity group = entity.getTransactionGroup();
                group.setRecurrenceRule(rule);
                group.setSeriesStatus(RecurrenceSeriesStatus.ATIVA);
            }
        }
        replaceTags(entity, request.tags());
        statusCalculator.applyStatus(entity, LocalDate.now());
        return toResponse(entity);
    }

    @Transactional
    public void delete(Long userId, Long transactionId) {
        TransactionEntity entity = resolveTransaction(transactionId, userId);
        deleteTransactionCascade(entity, userId);
    }

    @Transactional
    public void deleteRecurrenceFromHere(Long userId, Long transactionId) {
        TransactionEntity target = resolveTransaction(transactionId, userId);
        TransactionGroupEntity group = target.getTransactionGroup();
        if (group == null || group.getType() != TransactionGroupType.RECORRENCIA) {
            throw new ValidationException("transaction is not part of a recurrence series");
        }

        LocalDate referenceDate = effectiveOccurrenceDate(target);
        List<TransactionEntity> toDelete = transactionRepository.findByGroupFromOccurrenceDate(
                userId,
                group.getId(),
                referenceDate
        );
        for (TransactionEntity entity : toDelete) {
            deleteTransactionCascade(entity, userId);
        }

        truncateRecurrenceGeneration(group, referenceDate);
    }

    @Transactional
    public TransactionResponse cancel(Long userId, Long transactionId) {
        TransactionEntity entity = resolveTransaction(transactionId, userId);
        if (entity.getTransactionGroup() != null
                && entity.getTransactionGroup().getType() == TransactionGroupType.PARCELAMENTO) {
            throw new ValidationException(
                    "installment groups cannot be canceled; delete the installment group instead"
            );
        }
        if (entity.getCanceledAt() != null) {
            return toResponse(entity);
        }
        entity.setCanceledAt(Instant.now());
        entity.setStatus(TransactionStatus.CANCELADA);
        return toResponse(entity);
    }

    @Transactional
    public void deleteInstallmentGroup(Long userId, Long groupId) {
        TransactionGroupEntity group = resolveInstallmentGroup(userId, groupId);
        List<TransactionEntity> installments = transactionRepository.findByTransactionGroupIdAndUserId(groupId, userId);
        for (TransactionEntity installment : installments) {
            transactionTagRepository.deleteByTransactionIdAndUserId(installment.getId(), userId);
            transactionRepository.delete(installment);
        }
        transactionGroupRepository.delete(group);
    }

    @Transactional(readOnly = true)
    public List<TransactionResponse> listInstallmentGroup(Long userId, Long groupId) {
        resolveInstallmentGroup(userId, groupId);
        return loadOrderedInstallments(userId, groupId).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public List<TransactionResponse> updateInstallmentGroup(
            Long userId,
            Long groupId,
            InstallmentGroupUpdateRequest request
    ) {
        validateInstallmentGroupUpdate(request);
        TransactionGroupEntity group = resolveInstallmentGroup(userId, groupId);
        List<TransactionEntity> installments = loadOrderedInstallments(userId, groupId);
        if (installments.isEmpty()) {
            throw new ValidationException("installment group has no installments");
        }

        int currentCount = installments.size();
        int newCount = request.installmentCount();
        BigDecimal amount = request.installmentAmount();
        LocalDate firstDueDate = request.firstDueDate();
        LocalDate today = LocalDate.now();

        if (newCount < currentCount) {
            for (int i = currentCount - 1; i >= newCount; i--) {
                TransactionEntity toRemove = installments.get(i);
                if (isLiquidated(toRemove)) {
                    throw new ValidationException(
                            "cannot reduce installment count: would remove a liquidated installment"
                    );
                }
            }
            for (int i = currentCount - 1; i >= newCount; i--) {
                deleteTransactionCascade(installments.get(i), userId);
            }
            installments = new ArrayList<>(installments.subList(0, newCount));
        }

        for (TransactionEntity installment : installments) {
            int number = installment.getInstallmentNumber();
            installment.setAmount(amount);
            installment.setDescription(request.description());
            installment.setDueDate(firstDueDate.plusMonths(number - 1L));
            installment.setInstallmentCount(newCount);
            replaceTags(installment, request.tags());
            if (!isLiquidated(installment)) {
                statusCalculator.applyStatus(installment, today);
            }
        }

        if (newCount > currentCount) {
            UserEntity user = group.getUser();
            for (int number = currentCount + 1; number <= newCount; number++) {
                LocalDate dueDate = firstDueDate.plusMonths(number - 1L);
                TransactionEntity entity = new TransactionEntity();
                entity.setUser(user);
                entity.setType(TransactionType.DESPESA);
                entity.setAmount(amount);
                entity.setDescription(request.description());
                entity.setTransactionDate(dueDate);
                entity.setDueDate(dueDate);
                entity.setPaymentDate(null);
                entity.setTransactionGroup(group);
                entity.setInstallmentNumber(number);
                entity.setInstallmentCount(newCount);
                statusCalculator.applyStatus(entity, today);
                entity = transactionRepository.save(entity);
                persistTags(entity, request.tags());
                installments.add(entity);
            }
        }

        return installments.stream().map(this::toResponse).toList();
    }

    @Transactional
    public TransactionGroupResponse deactivateRecurrenceSeries(Long userId, Long groupId) {
        TransactionGroupEntity group = transactionGroupRepository.findByIdAndUserId(groupId, userId)
                .orElseThrow(ResourceNotFoundException::new);
        if (group.getType() != TransactionGroupType.RECORRENCIA) {
            throw new ValidationException("group is not a recurrence series");
        }
        group.setSeriesStatus(RecurrenceSeriesStatus.INATIVA);
        return toGroupResponse(group);
    }

    @Transactional
    public AttachmentResponse addAttachment(Long userId, Long transactionId, AttachmentRequest request) {
        TransactionEntity transaction = resolveTransaction(transactionId, userId);
        AttachmentMetadataEntity attachment = new AttachmentMetadataEntity();
        attachment.setUser(transaction.getUser());
        attachment.setTransaction(transaction);
        attachment.setFileName(request.fileName());
        attachment.setFileUrl(request.fileUrl());
        attachment.setMimeType(request.mimeType());
        attachment.setFileSize(request.fileSize());
        return toAttachmentResponse(attachmentMetadataRepository.save(attachment));
    }

    @Transactional(readOnly = true)
    public List<AttachmentResponse> listAttachments(Long userId, Long transactionId) {
        resolveTransaction(transactionId, userId);
        return attachmentMetadataRepository.findByTransactionIdAndUserId(transactionId, userId).stream()
                .map(this::toAttachmentResponse)
                .toList();
    }

    @Transactional
    public AttachmentResponse updateAttachment(
            Long userId,
            Long transactionId,
            Long attachmentId,
            AttachmentUpdateRequest request
    ) {
        resolveTransaction(transactionId, userId);
        AttachmentMetadataEntity attachment = attachmentMetadataRepository
                .findByIdAndTransactionIdAndUserId(attachmentId, transactionId, userId)
                .orElseThrow(ResourceNotFoundException::new);
        attachment.setFileName(request.fileName());
        return toAttachmentResponse(attachmentMetadataRepository.save(attachment));
    }

    @Transactional
    public void deleteAttachment(Long userId, Long transactionId, Long attachmentId) {
        resolveTransaction(transactionId, userId);
        AttachmentMetadataEntity attachment = attachmentMetadataRepository
                .findByIdAndTransactionIdAndUserId(attachmentId, transactionId, userId)
                .orElseThrow(ResourceNotFoundException::new);
        attachmentMetadataRepository.delete(attachment);
    }

    public TransactionBatchSettleResponse batchSettle(Long userId, TransactionBatchSettleRequest request) {
        validateBatchRequest(request.ids());
        List<Long> succeeded = new ArrayList<>();
        List<TransactionBatchFailureResponse> failures = new ArrayList<>();

        for (Long id : request.ids()) {
            try {
                transactionTemplate.executeWithoutResult(status -> settleOne(userId, id, request.paymentDate()));
                succeeded.add(id);
            } catch (RuntimeException ex) {
                failures.add(new TransactionBatchFailureResponse(id, messageOf(ex)));
            }
        }

        return new TransactionBatchSettleResponse(succeeded, failures);
    }

    public TransactionBatchDeleteResponse batchDelete(Long userId, TransactionBatchDeleteRequest request) {
        validateBatchRequest(request.items().size());
        List<Long> succeeded = new ArrayList<>();
        List<TransactionBatchFailureResponse> failures = new ArrayList<>();
        Set<Long> processedInstallmentGroups = new HashSet<>();
        Set<Long> deletedInstallmentTransactionIds = new HashSet<>();

        for (TransactionBatchDeleteItemRequest item : request.items()) {
            try {
                transactionTemplate.executeWithoutResult(
                        status -> deleteBatchItem(
                                userId,
                                item,
                                processedInstallmentGroups,
                                deletedInstallmentTransactionIds
                        )
                );
                succeeded.add(item.id());
            } catch (RuntimeException ex) {
                failures.add(new TransactionBatchFailureResponse(item.id(), messageOf(ex)));
            }
        }

        return new TransactionBatchDeleteResponse(succeeded, failures);
    }

    private void settleOne(Long userId, Long transactionId, LocalDate paymentDate) {
        TransactionEntity entity = resolveTransaction(transactionId, userId);
        if (entity.getCanceledAt() != null) {
            throw new ValidationException("canceled transactions cannot be settled");
        }
        entity.setPaymentDate(paymentDate);
        statusCalculator.applyStatus(entity, LocalDate.now());
    }

    private void deleteBatchItem(
            Long userId,
            TransactionBatchDeleteItemRequest item,
            Set<Long> processedInstallmentGroups,
            Set<Long> deletedInstallmentTransactionIds
    ) {
        switch (item.scope()) {
            case SINGLE -> delete(userId, item.id());
            case RECURRENCE_FROM_HERE -> deleteRecurrenceFromHere(userId, item.id());
            case INSTALLMENT_GROUP -> deleteInstallmentGroupBatchItem(
                    userId,
                    item.id(),
                    processedInstallmentGroups,
                    deletedInstallmentTransactionIds
            );
        }
    }

    private void deleteInstallmentGroupBatchItem(
            Long userId,
            Long transactionId,
            Set<Long> processedInstallmentGroups,
            Set<Long> deletedInstallmentTransactionIds
    ) {
        var optional = transactionRepository.findByIdAndUserId(transactionId, userId);
        if (optional.isEmpty()) {
            if (deletedInstallmentTransactionIds.contains(transactionId)) {
                return;
            }
            throw new ResourceNotFoundException();
        }
        TransactionEntity entity = optional.get();
        TransactionGroupEntity group = entity.getTransactionGroup();
        if (group == null || group.getType() != TransactionGroupType.PARCELAMENTO) {
            throw new ValidationException("transaction is not part of an installment group");
        }
        Long groupId = group.getId();
        if (processedInstallmentGroups.contains(groupId)) {
            return;
        }
        List<TransactionEntity> installments = transactionRepository.findByTransactionGroupIdAndUserId(groupId, userId);
        for (TransactionEntity installment : installments) {
            deletedInstallmentTransactionIds.add(installment.getId());
        }
        deleteInstallmentGroup(userId, groupId);
        processedInstallmentGroups.add(groupId);
    }

    private void validateBatchRequest(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            throw new ValidationException("batch must not be empty");
        }
        if (ids.size() > MAX_BATCH_ITEMS) {
            throw new ValidationException("batch exceeds the maximum of " + MAX_BATCH_ITEMS);
        }
    }

    private void validateBatchRequest(int itemCount) {
        if (itemCount <= 0) {
            throw new ValidationException("batch must not be empty");
        }
        if (itemCount > MAX_BATCH_ITEMS) {
            throw new ValidationException("batch exceeds the maximum of " + MAX_BATCH_ITEMS);
        }
    }

    private static String messageOf(RuntimeException ex) {
        String message = ex.getMessage();
        return message != null && !message.isBlank() ? message : ex.getClass().getSimpleName();
    }

    private TransactionResponse createInstallmentPurchase(UserEntity user, TransactionUpsertRequest request) {
        InstallmentRequest installment = request.installment();
        if (request.recurrence() != null) {
            throw new ValidationException("installment and recurrence cannot be used together");
        }
        if (request.type() != TransactionType.DESPESA) {
            throw new ValidationException("installment purchases are supported only for DESPESA");
        }

        TransactionGroupEntity group = new TransactionGroupEntity();
        group.setUser(user);
        group.setType(TransactionGroupType.PARCELAMENTO);
        group = transactionGroupRepository.save(group);

        int startNumber = installment.startingInstallmentNumber() != null
                ? installment.startingInstallmentNumber()
                : 1;
        int totalCount = installment.originalInstallmentCount() != null
                ? installment.originalInstallmentCount()
                : installment.installmentCount();
        int endNumber = startNumber + installment.installmentCount() - 1;

        if (startNumber < 1 || totalCount < 2 || endNumber > totalCount) {
            throw new ValidationException("invalid installment range");
        }

        TransactionEntity firstSaved = null;
        for (int number = startNumber; number <= endNumber; number++) {
            TransactionEntity entity = new TransactionEntity();
            entity.setUser(user);
            entity.setType(request.type());
            entity.setAmount(installment.installmentAmount());
            entity.setDescription(request.description());
            entity.setTransactionDate(request.transactionDate());
            entity.setDueDate(installment.firstDueDate().plusMonths(number - (long) startNumber));
            entity.setPaymentDate(null);
            entity.setTransactionGroup(group);
            entity.setInstallmentNumber(number);
            entity.setInstallmentCount(totalCount);
            statusCalculator.applyStatus(entity, LocalDate.now());
            entity = transactionRepository.save(entity);
            persistTags(entity, request.tags());
            if (firstSaved == null) {
                firstSaved = entity;
            }
        }
        return toResponse(firstSaved);
    }

    private TransactionEntity buildTransaction(UserEntity user, TransactionUpsertRequest request) {
        TransactionEntity entity = new TransactionEntity();
        entity.setUser(user);
        applyCommonFields(entity, request);
        statusCalculator.applyStatus(entity, LocalDate.now());
        return entity;
    }

    private void applyCommonFields(TransactionEntity entity, TransactionUpsertRequest request) {
        entity.setType(request.type());
        entity.setAmount(request.amount());
        entity.setDescription(request.description());
        entity.setTransactionDate(request.transactionDate());
        entity.setDueDate(request.dueDate());
        entity.setPaymentDate(request.paymentDate());
    }

    private void deleteTransactionCascade(TransactionEntity entity, Long userId) {
        Long transactionId = entity.getId();
        attachmentMetadataRepository.deleteByTransactionIdAndUserId(transactionId, userId);
        transactionTagRepository.deleteByTransactionIdAndUserId(transactionId, userId);
        transactionRepository.delete(entity);
    }

    private LocalDate effectiveOccurrenceDate(TransactionEntity entity) {
        return entity.getDueDate() != null ? entity.getDueDate() : entity.getTransactionDate();
    }

    private void truncateRecurrenceGeneration(TransactionGroupEntity group, LocalDate referenceDate) {
        LocalDate cutoff = referenceDate.minusDays(1);
        RecurrenceRuleEntity rule = group.getRecurrenceRule();
        if (rule != null) {
            if (rule.getGenerationUntilDate() == null || !rule.getGenerationUntilDate().isBefore(referenceDate)) {
                rule.setGenerationUntilDate(cutoff);
            }
            if (rule.getNextOccurrenceDate() == null
                    || !rule.getNextOccurrenceDate().isAfter(rule.getGenerationUntilDate())) {
                rule.setNextOccurrenceDate(rule.getGenerationUntilDate().plusDays(1));
            }
            recurrenceRuleRepository.save(rule);
        }
        group.setSeriesStatus(RecurrenceSeriesStatus.INATIVA);
    }

    private TransactionGroupEntity resolveInstallmentGroup(Long userId, Long groupId) {
        TransactionGroupEntity group = transactionGroupRepository.findByIdAndUserId(groupId, userId)
                .orElseThrow(ResourceNotFoundException::new);
        if (group.getType() != TransactionGroupType.PARCELAMENTO) {
            throw new ValidationException("group is not an installment purchase");
        }
        return group;
    }

    private List<TransactionEntity> loadOrderedInstallments(Long userId, Long groupId) {
        List<TransactionEntity> installments = new ArrayList<>(
                transactionRepository.findByTransactionGroupIdAndUserId(groupId, userId)
        );
        installments.sort(Comparator.comparing(
                TransactionEntity::getInstallmentNumber,
                Comparator.nullsLast(Integer::compareTo)
        ));
        return installments;
    }

    private void validateInstallmentGroupUpdate(InstallmentGroupUpdateRequest request) {
        if (request.installmentCount() == null || request.installmentCount() < 2) {
            throw new ValidationException("installmentCount must be at least 2");
        }
        if (request.installmentAmount() == null || request.installmentAmount().signum() <= 0) {
            throw new ValidationException("installmentAmount must be greater than zero");
        }
        if (request.firstDueDate() == null) {
            throw new ValidationException("firstDueDate is required");
        }
    }

    private boolean isLiquidated(TransactionEntity entity) {
        TransactionStatus status = entity.getStatus();
        return status == TransactionStatus.PAGO || status == TransactionStatus.PAGO_COM_ATRASO;
    }

    private UserEntity resolveUser(Long userId) {
        return userRepository.findById(userId).orElseThrow(ResourceNotFoundException::new);
    }

    private TransactionEntity resolveTransaction(Long transactionId, Long userId) {
        return transactionRepository.findByIdAndUserId(transactionId, userId)
                .orElseThrow(ResourceNotFoundException::new);
    }

    private RecurrenceRuleEntity createRecurrence(
            UserEntity user,
            RecurrenceRequest recurrenceRequest,
            LocalDate anchorDueDate
    ) {
        if (recurrenceRequest.intervalCount() == null || recurrenceRequest.intervalCount() < 1) {
            throw new ValidationException("intervalCount must be greater than zero");
        }
        RecurrenceRuleEntity rule = new RecurrenceRuleEntity();
        rule.setUser(user);
        rule.setFrequency(recurrenceRequest.frequency());
        rule.setIntervalCount(recurrenceRequest.intervalCount());
        rule.setNextOccurrenceDate(recurrenceRequest.nextOccurrenceDate());
        rule.setEndDate(recurrenceRequest.endDate());
        rule.setGenerationUntilDate(recurrenceRequest.endDate() != null
                ? recurrenceRequest.endDate()
                : anchorDueDate.plusYears(1));
        return recurrenceRuleRepository.save(rule);
    }

    private void validateRequest(TransactionUpsertRequest request) {
        if (request.status() != null) {
            throw new ValidationException("status cannot be set directly");
        }
        if (request.amount() == null || request.amount().signum() <= 0) {
            throw new ValidationException("amount must be greater than zero");
        }
        if (request.type() == null) {
            throw new ValidationException("type is required");
        }
        if (request.transactionDate() == null) {
            throw new ValidationException("transactionDate is required");
        }
        if (request.installment() == null && request.type() == TransactionType.DESPESA && request.dueDate() == null) {
            throw new ValidationException("dueDate is required for DESPESA");
        }
        if (request.recurrence() != null && request.dueDate() == null) {
            throw new ValidationException("dueDate is required for recurring transactions");
        }
        if (request.installment() != null) {
            InstallmentRequest installment = request.installment();
            if (installment.installmentCount() < 2) {
                throw new ValidationException("installmentCount must be at least 2");
            }
            if (installment.installmentAmount() == null || installment.installmentAmount().signum() <= 0) {
                throw new ValidationException("installmentAmount must be greater than zero");
            }
        }
    }

    private void persistTags(TransactionEntity entity, List<String> tags) {
        if (tags == null || tags.isEmpty()) {
            return;
        }
        for (String tag : normalizeTags(tags)) {
            TransactionTagEntity tagEntity = new TransactionTagEntity();
            tagEntity.setUser(entity.getUser());
            tagEntity.setTransaction(entity);
            tagEntity.setTag(tag);
            transactionTagRepository.save(tagEntity);
        }
    }

    private void replaceTags(TransactionEntity entity, List<String> tags) {
        transactionTagRepository.deleteByTransactionIdAndUserId(entity.getId(), entity.getUser().getId());
        entityManager.flush();
        persistTags(entity, tags);
    }

    private List<String> normalizeTags(List<String> tags) {
        Set<String> normalized = new LinkedHashSet<>();
        for (String tag : tags) {
            if (tag == null) {
                continue;
            }
            String trimmed = tag.trim();
            if (!trimmed.isEmpty()) {
                normalized.add(trimmed.toUpperCase(Locale.ROOT));
            }
        }
        return new ArrayList<>(normalized);
    }

    private List<String> loadTags(Long transactionId, Long userId) {
        return transactionTagRepository.findByTransactionIdAndUserIdOrderByTagAsc(transactionId, userId).stream()
                .map(TransactionTagEntity::getTag)
                .toList();
    }

    private TransactionResponse toResponse(TransactionEntity entity) {
        TransactionGroupEntity group = entity.getTransactionGroup();
        return new TransactionResponse(
                entity.getId(),
                entity.getType(),
                entity.getAmount(),
                entity.getDescription(),
                entity.getTransactionDate(),
                entity.getDueDate(),
                entity.getStatus(),
                entity.getPaymentDate(),
                entity.getCanceledAt(),
                loadTags(entity.getId(), entity.getUser().getId()),
                group != null ? toGroupResponse(group) : null,
                entity.getInstallmentNumber(),
                entity.getInstallmentCount()
        );
    }

    private TransactionGroupResponse toGroupResponse(TransactionGroupEntity group) {
        return new TransactionGroupResponse(group.getId(), group.getType(), group.getSeriesStatus());
    }

    private AttachmentResponse toAttachmentResponse(AttachmentMetadataEntity entity) {
        return new AttachmentResponse(
                entity.getId(),
                entity.getFileName(),
                entity.getFileUrl(),
                entity.getMimeType(),
                entity.getFileSize()
        );
    }
}
