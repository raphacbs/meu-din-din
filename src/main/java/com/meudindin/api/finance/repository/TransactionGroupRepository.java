package com.meudindin.api.finance.repository;

import com.meudindin.api.finance.domain.TransactionGroupEntity;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TransactionGroupRepository extends JpaRepository<TransactionGroupEntity, Long> {

    Optional<TransactionGroupEntity> findByIdAndUserId(Long id, Long userId);

    Optional<TransactionGroupEntity> findByRecurrenceRuleIdAndUserId(Long recurrenceRuleId, Long userId);
}
