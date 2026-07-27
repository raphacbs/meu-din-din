package com.meudindin.api.users.service;

import com.meudindin.api.common.ResourceNotFoundException;
import com.meudindin.api.finance.domain.UserEntity;
import com.meudindin.api.finance.repository.UserRepository;
import com.meudindin.api.users.web.UserPreferencesRequest;
import com.meudindin.api.users.web.UserPreferencesResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserPreferencesService {

    private final UserRepository userRepository;

    public UserPreferencesService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public UserPreferencesResponse get(Long userId) {
        UserEntity user = resolveUser(userId);
        return toResponse(user);
    }

    @Transactional
    public UserPreferencesResponse update(Long userId, UserPreferencesRequest request) {
        UserEntity user = resolveUser(userId);
        user.setBlockPastMonthMutations(Boolean.TRUE.equals(request.blockPastMonthMutations()));
        return toResponse(user);
    }

    private UserEntity resolveUser(Long userId) {
        return userRepository.findById(userId).orElseThrow(ResourceNotFoundException::new);
    }

    private UserPreferencesResponse toResponse(UserEntity user) {
        return new UserPreferencesResponse(user.isBlockPastMonthMutations());
    }
}
