package persistence;

import java.util.Map;

import banking.Account;

public interface DataStorage {
    Map<String, Account> loadAccounts();
    void saveAccounts(Map<String, Account> accounts);
    void addAccount(Account account);
    Account getAccount(String accountNumber);
    boolean deleteAccount(String accountNumber);
}