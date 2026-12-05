package com.example.banking_system.repository;

import com.example.banking_system.model.Account;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.Optional;


@Repository
public interface AccountRepository extends JpaRepository<Account, Long> {
    boolean existsByOwnerNameIgnoreCase(String ownerName);

    // 同一個登入用戶底下，owner name 不可重複
    boolean existsByOwnerUsernameAndOwnerNameIgnoreCase(String ownerUsername, String ownerName);

    // 只查詢屬於某個登入用戶的戶口
    java.util.List<Account> findByOwnerUsername(String ownerUsername);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from Account a where a.id = :id")
    Optional<Account> findByIdForUpdate(@Param("id") Long id);
}