package com.example.banking_system.controller;

import com.example.banking_system.model.Account;

import com.example.banking_system.model.Transaction;
import com.example.banking_system.service.AccountService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.validation.annotation.Validated;
import java.util.List;
import jakarta.validation.constraints.Size;
import org.springframework.web.bind.annotation.DeleteMapping;
import java.util.Map;
import org.springframework.web.bind.annotation.RequestHeader;

@RestController
@RequestMapping("/api/accounts")
@Validated
public class AccountController {

    @Autowired
    private AccountService accountService;

    @PostMapping("/create")
    public Account createAccount(@RequestParam @Size(min = 2, max = 50, 
        message = "Owner name must be between 2 and 50 characters") String ownerName,
        java.security.Principal principal) {
        return accountService.createAccount(ownerName, principal.getName());
    }

    @GetMapping
    public List<Account> getAllAccounts(java.security.Principal principal) {
        return accountService.getAccountsByUser(principal.getName());
    }

    @GetMapping("/{id}")
    public Account getAccount(@PathVariable Long id, java.security.Principal principal) {
        return accountService.getAccount(id, principal.getName());
    }

    @PostMapping("/{id}/deposit")
    public Account deposit(@PathVariable Long id, @RequestParam double amount,
                           java.security.Principal principal) {
        return accountService.deposit(id, amount, principal.getName());
    }

    @PostMapping("/{id}/withdraw")
    public Account withdraw(@PathVariable Long id, @RequestParam double amount,
                            java.security.Principal principal) {
        return accountService.withdraw(id, amount, principal.getName());
    }

    @PostMapping("/transfer")
    public Account transfer(@RequestParam Long fromId, @RequestParam Long toId, @RequestParam double amount,
                            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
                            java.security.Principal principal) {
        return accountService.transfer(fromId, toId, amount, idempotencyKey, principal.getName());
    }

    @GetMapping("/{id}/transactions")
    public List<Transaction> getTransactionHistory(@PathVariable Long id, java.security.Principal principal) {
        return accountService.getTransactionHistory(id, principal.getName());
    }

    @DeleteMapping("/{id}")
    public Map<String, String> deleteAccount(@PathVariable Long id, java.security.Principal principal) {
        accountService.deleteAccount(id, principal.getName());
        return Map.of("message", "Account deleted successfully");
    }
}