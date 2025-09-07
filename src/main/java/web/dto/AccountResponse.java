package web.dto;

import banking.Account;

import java.time.LocalDateTime;

public class AccountResponse {
    private String accountNumber;
    private double balance;
    private LocalDateTime creationDate;

    public AccountResponse(Account account) {
        this.accountNumber = account.getAccountNumber();
        this.balance = account.getBalance();
        this.creationDate = account.getCreationDate();
    }

    // Getters
    public String getAccountNumber() {
        return accountNumber;
    }

    public double getBalance() {
        return balance;
    }

    public LocalDateTime getCreationDate() {
        return creationDate;
    }
}