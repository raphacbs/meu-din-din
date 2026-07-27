package com.meudindin.api.finance.repository;

import com.meudindin.api.finance.domain.TransactionTagEntity;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface TransactionTagRepository extends JpaRepository<TransactionTagEntity, Long> {

    List<TransactionTagEntity> findByTransactionIdAndUserIdOrderByTagAsc(Long transactionId, Long userId);

    void deleteByTransactionIdAndUserId(Long transactionId, Long userId);

    List<TransactionTagEntity> findByUserIdAndTagOrderByTransactionIdAsc(Long userId, String tag);

    void deleteByUserIdAndTag(Long userId, String tag);

    boolean existsByUserIdAndTransactionIdAndTag(Long userId, Long transactionId, String tag);

    @Query("""
            select tt.tag as name, count(tt) as usageCount
            from TransactionTagEntity tt
            where tt.user.id = :userId
            group by tt.tag
            order by tt.tag asc
            """)
    List<TagUsageView> findTagUsageByUserId(@Param("userId") Long userId);

    @Query("""
            select tt from TransactionTagEntity tt
            where tt.user.id = :userId
              and tt.transaction.id in :transactionIds
            """)
    List<TransactionTagEntity> findByUserIdAndTransactionIdIn(
            @Param("userId") Long userId,
            @Param("transactionIds") Collection<Long> transactionIds
    );

    interface TagUsageView {
        String getName();

        Long getUsageCount();
    }
}
