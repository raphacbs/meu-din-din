package com.meudindin.api.finance;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.meudindin.api.finance.domain.TransactionEntity;
import com.meudindin.api.finance.domain.TransactionStatus;
import com.meudindin.api.finance.domain.TransactionType;
import com.meudindin.api.finance.domain.UserEntity;
import com.meudindin.api.finance.repository.TransactionRepository;
import com.meudindin.api.finance.repository.UserRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;

@SpringBootTest
class DatabaseTenantConstraintIntegrationTest {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private TransactionRepository transactionRepository;

    private Long ownerUserId;
    private Long otherUserId;
    private Long ownerTransactionId;

    @BeforeEach
    void setUp() {
        ownerUserId = persistUser("owner").getId();
        otherUserId = persistUser("other").getId();

        TransactionEntity transaction = new TransactionEntity();
        transaction.setUser(userRepository.findById(ownerUserId).orElseThrow());
        transaction.setType(TransactionType.DESPESA);
        transaction.setAmount(new BigDecimal("50.00"));
        transaction.setTransactionDate(LocalDate.now());
        transaction.setDueDate(LocalDate.now().plusDays(3));
        transaction.setStatus(TransactionStatus.A_VENCER);
        ownerTransactionId = transactionRepository.save(transaction).getId();
    }

    @Test
    void attachmentInsertWithMismatchedTenantIsRejected() {
        assertThatThrownBy(() -> jdbcTemplate.update("""
                insert into attachment_metadata
                    (user_id, transaction_id, file_name, file_url, mime_type, file_size, created_at)
                values (?, ?, ?, ?, ?, ?, current_timestamp)
                """,
                otherUserId,
                ownerTransactionId,
                "receipt.pdf",
                "https://storage.example/receipt.pdf",
                "application/pdf",
                1024L
        )).isInstanceOf(DataIntegrityViolationException.class);
    }

    private UserEntity persistUser(String prefix) {
        UserEntity user = new UserEntity();
        user.setEmail(prefix + "-" + UUID.randomUUID() + "@test.com");
        return userRepository.save(user);
    }
}
