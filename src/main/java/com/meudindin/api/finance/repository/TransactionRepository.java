package com.meudindin.api.finance.repository;

import com.meudindin.api.finance.domain.TransactionEntity;
import com.meudindin.api.finance.domain.TransactionStatus;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface TransactionRepository extends JpaRepository<TransactionEntity, Long> {

    Optional<TransactionEntity> findByIdAndUserId(Long id, Long userId);

    List<TransactionEntity> findByIdInAndUserId(List<Long> ids, Long userId);

    List<TransactionEntity> findByUserId(Long userId);

    List<TransactionEntity> findByUserIdOrderByTransactionDateDesc(Long userId);

    @Query("""
            select t from TransactionEntity t
            where t.user.id = :userId
              and coalesce(t.dueDate, t.transactionDate) between :fromDate and :toDate
            order by coalesce(t.dueDate, t.transactionDate) desc
            """)
    List<TransactionEntity> findExtractForUser(
            @Param("userId") Long userId,
            @Param("fromDate") LocalDate fromDate,
            @Param("toDate") LocalDate toDate
    );

    List<TransactionEntity> findByUserIdAndStatusInAndDueDateBefore(
            Long userId,
            List<TransactionStatus> statuses,
            LocalDate date
    );

    List<TransactionEntity> findByTransactionGroupIdAndUserId(Long groupId, Long userId);

    @Query("""
            select t from TransactionEntity t
            where t.user.id = :userId
              and t.transactionGroup.id = :groupId
              and coalesce(t.dueDate, t.transactionDate) >= :fromDate
            """)
    List<TransactionEntity> findByGroupFromOccurrenceDate(
            @Param("userId") Long userId,
            @Param("groupId") Long groupId,
            @Param("fromDate") LocalDate fromDate
    );

    boolean existsByUserIdAndTransactionGroupIdAndDueDate(Long userId, Long groupId, LocalDate dueDate);

    java.util.Optional<TransactionEntity> findFirstByUserIdAndRecurrenceRuleIdOrderByDueDateAsc(
            Long userId,
            Long recurrenceRuleId
    );

    @Query("""
            select t from TransactionEntity t
            where t.paymentDate is null
              and t.canceledAt is null
              and t.status not in (
                  com.meudindin.api.finance.domain.TransactionStatus.CANCELADA,
                  com.meudindin.api.finance.domain.TransactionStatus.PAGO,
                  com.meudindin.api.finance.domain.TransactionStatus.PAGO_COM_ATRASO
              )
            """)
    List<TransactionEntity> findOpenForStatusRefresh();

    @Query("""
            select t from TransactionEntity t
            where t.user.id = :userId
              and t.status <> com.meudindin.api.finance.domain.TransactionStatus.CANCELADA
              and coalesce(t.dueDate, t.transactionDate) between :fromDate and :toDate
            """)
    List<TransactionEntity> findActiveForUserInEffectiveDateRange(
            @Param("userId") Long userId,
            @Param("fromDate") LocalDate fromDate,
            @Param("toDate") LocalDate toDate
    );

    @Query("""
            select distinct cast(extract(year from coalesce(t.dueDate, t.transactionDate)) as integer)
            from TransactionEntity t
            where t.user.id = :userId
              and t.status <> com.meudindin.api.finance.domain.TransactionStatus.CANCELADA
            """)
    List<Integer> findDistinctEffectiveYearsForUser(@Param("userId") Long userId);
}
