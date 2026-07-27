package com.meudindin.api.finance.repository;

import com.meudindin.api.finance.domain.AttachmentMetadataEntity;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AttachmentMetadataRepository extends JpaRepository<AttachmentMetadataEntity, Long> {

    List<AttachmentMetadataEntity> findByTransactionIdAndUserId(Long transactionId, Long userId);

    Optional<AttachmentMetadataEntity> findByIdAndTransactionIdAndUserId(
            Long id,
            Long transactionId,
            Long userId
    );

    void deleteByTransactionIdAndUserId(Long transactionId, Long userId);
}
