package com.meudindin.api.finance.repository;

import com.meudindin.api.finance.domain.ProjectionSnapshotEntity;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProjectionSnapshotRepository extends JpaRepository<ProjectionSnapshotEntity, Long> {

    Optional<ProjectionSnapshotEntity> findByUserId(Long userId);
}
