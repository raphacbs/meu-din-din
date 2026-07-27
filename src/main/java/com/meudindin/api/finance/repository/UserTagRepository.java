package com.meudindin.api.finance.repository;

import com.meudindin.api.finance.domain.UserTagEntity;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserTagRepository extends JpaRepository<UserTagEntity, Long> {

    List<UserTagEntity> findByUserIdOrderByNameAsc(Long userId);

    Optional<UserTagEntity> findByUserIdAndName(Long userId, String name);

    void deleteByUserIdAndName(Long userId, String name);
}
