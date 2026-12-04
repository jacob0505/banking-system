package com.example.banking_system.repository;

import com.example.banking_system.model.Account;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface AccountRepository extends JpaRepository<Account, Long> {
    boolean existsByOwnerNameIgnoreCase(String ownerName);
}