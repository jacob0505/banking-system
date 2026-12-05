package com.example.banking_system.service;

import com.example.banking_system.exception.BankingException;
import com.example.banking_system.model.Account;
import com.example.banking_system.model.Transaction;
import com.example.banking_system.repository.AccountRepository;
import com.example.banking_system.repository.TransactionRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AccountService {

    @Autowired
    private AccountRepository accountRepository;

    @Autowired
    private TransactionRepository transactionRepository;

    // 開戶（戶口綁定到目前登入的 user）
    public Account createAccount(String ownerName, String username) {
        if (ownerName == null || ownerName.trim().isEmpty()) {
            throw new BankingException("Owner name cannot be empty", "INVALID_OWNER_NAME");
        }
        if (accountRepository.existsByOwnerUsernameAndOwnerNameIgnoreCase(username, ownerName.trim())) {
            throw new BankingException("You already have an account for this owner", "DUPLICATE_OWNER");
        }
        Account account = new Account();
        account.setOwnerName(ownerName.trim());
        account.setOwnerUsername(username);
        account.setAccountNumber(UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        account.setBalance(0.0);
        return accountRepository.save(account);
    }

    // 查看自己的所有戶口
    public List<Account> getAccountsByUser(String username) {
        return accountRepository.findByOwnerUsername(username);
    }

    // 查看單一戶口（必須是自己的）
    public Account getAccount(Long id, String username) {
        Account account = accountRepository.findById(id)
                .orElseThrow(() -> accountNotFound(id));
        checkOwner(account, username);
        return account;
    }

    // 刪除戶口（餘額必須為 0）
    @Transactional
    public void deleteAccount(Long id, String username) {
        Account account = getOwnedAccountForUpdate(id, username);
        if (account.getBalance() > 0) {
            throw new BankingException(
                "Cannot delete an account with a balance of " + account.getBalance()
                + ". Please withdraw or transfer the money first.",
                "ACCOUNT_NOT_EMPTY");
        }
        accountRepository.delete(account);
    }

    // 存款
    @Transactional
    public Account deposit(Long id, double amount, String username) {
        if (amount <= 0) {
            throw new BankingException("Deposit amount must be greater than 0", "INVALID_AMOUNT");
        }
        Account account = getOwnedAccountForUpdate(id, username);
        account.setBalance(account.getBalance() + amount);
        accountRepository.save(account);
        saveTransaction(null, id, amount, "DEPOSIT", null);
        return account;
    }

    // 提款
    @Transactional
    public Account withdraw(Long id, double amount, String username) {
        if (amount <= 0) {
            throw new BankingException("Withdraw amount must be greater than 0", "INVALID_AMOUNT");
        }
        Account account = getOwnedAccountForUpdate(id, username);
        if (account.getBalance() < amount) {
            throw new BankingException(
                "Insufficient balance. Current balance: " + account.getBalance(), 
                "INSUFFICIENT_BALANCE");
        }
        account.setBalance(account.getBalance() - amount);
        accountRepository.save(account);
        saveTransaction(id, null, amount, "WITHDRAW", null);
        return account;
    }

    // 轉帳（付款戶口必須是自己的；收款戶口可以是任何人的）
    @Transactional
    public Account transfer(Long fromId, Long toId, double amount, String idempotencyKey, String username) {
        if (amount <= 0) {
            throw new BankingException("Transfer amount must be greater than 0", "INVALID_AMOUNT");
        }
        if (fromId.equals(toId)) {
            throw new BankingException("Cannot transfer to the same account", "SAME_ACCOUNT");
        }
        String key = (idempotencyKey == null || idempotencyKey.isBlank()) ? null : idempotencyKey.trim();

        Account first  = getAccountForUpdate(Math.min(fromId, toId));
        Account second = getAccountForUpdate(Math.max(fromId, toId));
        Account fromAccount = fromId.equals(first.getId()) ? first : second;
        Account toAccount   = fromId.equals(first.getId()) ? second : first;

        // 付款戶口必須屬於目前登入的 user
        checkOwner(fromAccount, username);

        // 這個 key 已經處理過：直接回傳，不再扣款
        if (key != null && transactionRepository.findByIdempotencyKey(key).isPresent()) {
            return fromAccount;
        }

        if (fromAccount.getBalance() < amount) {
            throw new BankingException(
                "Insufficient balance. Current balance: " + fromAccount.getBalance(),
                "INSUFFICIENT_BALANCE");
        }
        fromAccount.setBalance(fromAccount.getBalance() - amount);
        toAccount.setBalance(toAccount.getBalance() + amount);
        accountRepository.save(fromAccount);
        accountRepository.save(toAccount);
        saveTransaction(fromId, toId, amount, "TRANSFER", key);
        return fromAccount;
    }

    // 查看交易記錄（只能看自己戶口的）
    public List<Transaction> getTransactionHistory(Long accountId, String username) {
        getAccount(accountId, username);
        return transactionRepository.findByFromAccountIdOrToAccountId(accountId, accountId);
    }

    // 儲存交易記錄
    private void saveTransaction(Long fromId, Long toId, double amount, String type, String idempotencyKey) {
        Transaction transaction = new Transaction();
        transaction.setFromAccountId(fromId);
        transaction.setToAccountId(toId);
        transaction.setAmount(amount);
        transaction.setType(type);
        transaction.setTimestamp(LocalDateTime.now());
        transaction.setIdempotencyKey(idempotencyKey);
        transactionRepository.save(transaction);
    }

    private Account getAccountForUpdate(Long id) {
        return accountRepository.findByIdForUpdate(id)
                .orElseThrow(() -> accountNotFound(id));
    }

    private Account getOwnedAccountForUpdate(Long id, String username) {
        Account account = getAccountForUpdate(id);
        checkOwner(account, username);
        return account;
    }

    // 不是自己的戶口：回傳「找不到」，不透露該戶口是否存在
    private void checkOwner(Account account, String username) {
        if (account.getOwnerUsername() == null || !account.getOwnerUsername().equals(username)) {
            throw accountNotFound(account.getId());
        }
    }

    private BankingException accountNotFound(Long id) {
        return new BankingException("Account not found with id: " + id, "ACCOUNT_NOT_FOUND");
    }
}