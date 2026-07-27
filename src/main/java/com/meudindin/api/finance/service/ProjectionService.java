package com.meudindin.api.finance.service;

import com.meudindin.api.common.ResourceNotFoundException;
import com.meudindin.api.finance.domain.ProjectionSnapshotEntity;
import com.meudindin.api.finance.domain.TransactionEntity;
import com.meudindin.api.finance.domain.TransactionType;
import com.meudindin.api.finance.domain.UserEntity;
import com.meudindin.api.finance.repository.ProjectionSnapshotRepository;
import com.meudindin.api.finance.repository.TransactionRepository;
import com.meudindin.api.finance.repository.UserRepository;
import com.meudindin.api.finance.web.ProjectionResponse;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ProjectionService {

    private final UserRepository userRepository;
    private final TransactionRepository transactionRepository;
    private final ProjectionSnapshotRepository projectionSnapshotRepository;

    public ProjectionService(
            UserRepository userRepository,
            TransactionRepository transactionRepository,
            ProjectionSnapshotRepository projectionSnapshotRepository
    ) {
        this.userRepository = userRepository;
        this.transactionRepository = transactionRepository;
        this.projectionSnapshotRepository = projectionSnapshotRepository;
    }

    @Scheduled(fixedDelayString = "${app.projection.fixed-delay-ms:300000}")
    @Transactional
    public void refreshAll() {
        List<UserEntity> users = userRepository.findAll();
        for (UserEntity user : users) {
            persistSnapshot(user);
        }
    }

    @Transactional(readOnly = true)
    public ProjectionResponse getCurrentForUser(Long userId) {
        ProjectionSnapshotEntity snapshot = projectionSnapshotRepository.findByUserId(userId)
                .orElseThrow(ResourceNotFoundException::new);
        return new ProjectionResponse(snapshot.getProjectedBalance(), snapshot.getGeneratedAt());
    }

    @Transactional
    public ProjectionResponse recalculateNow(Long userId) {
        UserEntity user = userRepository.findById(userId).orElseThrow(ResourceNotFoundException::new);
        ProjectionSnapshotEntity snapshot = persistSnapshot(user);
        return new ProjectionResponse(snapshot.getProjectedBalance(), snapshot.getGeneratedAt());
    }

    private ProjectionSnapshotEntity persistSnapshot(UserEntity user) {
        BigDecimal projected = calculateProjection(user.getId());
        ProjectionSnapshotEntity snapshot = projectionSnapshotRepository.findByUserId(user.getId())
                .orElseGet(ProjectionSnapshotEntity::new);
        snapshot.setUser(user);
        snapshot.setProjectedBalance(projected);
        snapshot.setGeneratedAt(Instant.now());
        return projectionSnapshotRepository.save(snapshot);
    }

    private BigDecimal calculateProjection(Long userId) {
        return transactionRepository.findByUserId(userId).stream()
                .map(this::signedAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private BigDecimal signedAmount(TransactionEntity entity) {
        return entity.getType() == TransactionType.RECEITA ? entity.getAmount() : entity.getAmount().negate();
    }
}
