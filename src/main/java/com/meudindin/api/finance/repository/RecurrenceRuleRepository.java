package com.meudindin.api.finance.repository;

import com.meudindin.api.finance.domain.RecurrenceRuleEntity;
import java.time.LocalDate;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface RecurrenceRuleRepository extends JpaRepository<RecurrenceRuleEntity, Long> {

    List<RecurrenceRuleEntity> findByUserIdAndNextOccurrenceDateLessThanEqual(Long userId, LocalDate date);

    @Query("""
            select r from RecurrenceRuleEntity r
            join TransactionGroupEntity g on g.recurrenceRule.id = r.id and g.user.id = r.user.id
            where g.type = com.meudindin.api.finance.domain.TransactionGroupType.RECORRENCIA
              and g.seriesStatus = com.meudindin.api.finance.domain.RecurrenceSeriesStatus.ATIVA
              and r.nextOccurrenceDate <= r.generationUntilDate
            """)
    List<RecurrenceRuleEntity> findActiveWithPendingOccurrences();
}
