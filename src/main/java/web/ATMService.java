package web;

import java.util.HashMap;
import java.util.Map;
import java.util.stream.Collectors;

import com.google.gson.Gson;

import banking.Account;
import persistence.DataStorage;
import spark.Request;
import spark.Response;
import web.dto.AccountResponse;
import web.dto.TransactionRequest;

public class ATMService {
    private final DataStorage dataStorage;
    private final Gson gson;
    private final Map<String, String> activeSessions; // Simple session management

    public ATMService(DataStorage dataStorage, Gson gson) {
        this.dataStorage = dataStorage;
        this.gson = gson;
        this.activeSessions = new HashMap<>();
    }

    public Object handleLogin(Request req, Response res) {
        try {
            Map<String, String> credentials = gson.fromJson(req.body(), Map.class);
            String accountNumber = credentials.get("accountNumber");
            String pin = credentials.get("pin");

            // Load fresh account data from storage
            Account account = dataStorage.getAccount(accountNumber);
            if (account != null && account.getPin().equals(pin)) {
                // Create session token
                String sessionToken = java.util.UUID.randomUUID().toString();
                activeSessions.put(sessionToken, accountNumber);
                
                Map<String, Object> response = new HashMap<>();
                response.put("success", true);
                response.put("sessionToken", sessionToken);
                response.put("account", new AccountResponse(account));
                return response;
            } else {
                res.status(401);
                return Map.of("success", false, "message", "Invalid credentials");
            }
        } catch (Exception e) {
            res.status(500);
            return Map.of("success", false, "message", "Login failed: " + e.getMessage());
        }
    }

    public Object createAccount(Request req, Response res) {
        try {
            Map<String, String> accountData = gson.fromJson(req.body(), Map.class);
            String accountNumber = accountData.get("accountNumber");
            String pin = accountData.get("pin");

            if (dataStorage.getAccount(accountNumber) != null) {
                res.status(400);
                return Map.of("success", false, "message", "Account already exists");
            }

            Account newAccount = new Account(accountNumber, pin, 0.0);
            dataStorage.addAccount(newAccount);

            return Map.of("success", true, "message", "Account created successfully");
        } catch (Exception e) {
            res.status(500);
            return Map.of("success", false, "message", "Account creation failed: " + e.getMessage());
        }
    }

    public Object getBalance(Request req, Response res) {
        if (!validateSession(req, res)) return null;
        
        String accountNumber = req.params("accountNumber");
        // Always get fresh account data from storage
        Account account = dataStorage.getAccount(accountNumber);
        
        if (account != null) {
            return Map.of("success", true, "balance", account.getBalance());
        } else {
            res.status(404);
            return Map.of("success", false, "message", "Account not found");
        }
    }

    public Object deposit(Request req, Response res) {
        if (!validateSession(req, res)) return null;
        
        try {
            String accountNumber = req.params("accountNumber");
            TransactionRequest transaction = gson.fromJson(req.body(), TransactionRequest.class);
            
            // Get fresh account data
            Account account = dataStorage.getAccount(accountNumber);
            if (account != null) {
                // Perform deposit
                account.deposit(transaction.getAmount());
                
                // Save the updated account
                Map<String, Account> accounts = dataStorage.loadAccounts();
                accounts.put(accountNumber, account);
                dataStorage.saveAccounts(accounts);
                
                // Return the updated balance
                return Map.of("success", true, "newBalance", account.getBalance());
            } else {
                res.status(404);
                return Map.of("success", false, "message", "Account not found");
            }
        } catch (Exception e) {
            res.status(500);
            return Map.of("success", false, "message", "Deposit failed: " + e.getMessage());
        }
    }

    public Object withdraw(Request req, Response res) {
        if (!validateSession(req, res)) return null;
        
        try {
            String accountNumber = req.params("accountNumber");
            TransactionRequest transaction = gson.fromJson(req.body(), TransactionRequest.class);
            
            // Get fresh account data
            Account account = dataStorage.getAccount(accountNumber);
            if (account != null) {
                // Check if sufficient funds are available
                if (account.getBalance() < transaction.getAmount()) {
                    res.status(400);
                    return Map.of("success", false, "message", "Insufficient funds");
                }
                
                // Perform withdrawal
                boolean success = account.withdraw(transaction.getAmount());
                if (success) {
                    // Save the updated account
                    Map<String, Account> accounts = dataStorage.loadAccounts();
                    accounts.put(accountNumber, account);
                    dataStorage.saveAccounts(accounts);
                    
                    return Map.of("success", true, "newBalance", account.getBalance());
                } else {
                    res.status(400);
                    return Map.of("success", false, "message", "Withdrawal failed");
                }
            } else {
                res.status(404);
                return Map.of("success", false, "message", "Account not found");
            }
        } catch (Exception e) {
            res.status(500);
            return Map.of("success", false, "message", "Withdrawal failed: " + e.getMessage());
        }
    }

    public Object transfer(Request req, Response res) {
        if (!validateSession(req, res)) return null;
        
        try {
            String fromAccountNumber = req.params("accountNumber");
            TransactionRequest transaction = gson.fromJson(req.body(), TransactionRequest.class);
            
            // Get fresh account data for both accounts
            Account fromAccount = dataStorage.getAccount(fromAccountNumber);
            Account toAccount = dataStorage.getAccount(transaction.getTargetAccount());
            
            if (fromAccount != null && toAccount != null) {
                // Check if sufficient funds are available
                if (fromAccount.getBalance() < transaction.getAmount()) {
                    res.status(400);
                    return Map.of("success", false, "message", "Insufficient funds for transfer");
                }
                
                // Check if transferring to same account
                if (fromAccountNumber.equals(transaction.getTargetAccount())) {
                    res.status(400);
                    return Map.of("success", false, "message", "Cannot transfer to the same account");
                }
                
                // Perform transfer
                boolean success = fromAccount.transfer(toAccount, transaction.getAmount());
                if (success) {
                    // Save both updated accounts
                    Map<String, Account> accounts = dataStorage.loadAccounts();
                    accounts.put(fromAccountNumber, fromAccount);
                    accounts.put(transaction.getTargetAccount(), toAccount);
                    dataStorage.saveAccounts(accounts);
                    
                    return Map.of("success", true, "newBalance", fromAccount.getBalance());
                } else {
                    res.status(400);
                    return Map.of("success", false, "message", "Transfer failed");
                }
            } else {
                res.status(404);
                return Map.of("success", false, "message", "Account not found");
            }
        } catch (Exception e) {
            res.status(500);
            return Map.of("success", false, "message", "Transfer failed: " + e.getMessage());
        }
    }

    public Object getAllAccounts(Request req, Response res) {
        if (!validateAdminSession(req, res)) return null;
        
        // Always load fresh data from storage
        Map<String, Account> accounts = dataStorage.loadAccounts();
        Map<String, AccountResponse> accountResponses = accounts.entrySet().stream()
                .filter(entry -> !entry.getKey().equals("admin"))
                .collect(Collectors.toMap(
                        Map.Entry::getKey,
                        entry -> new AccountResponse(entry.getValue())
                ));
        
        return Map.of("success", true, "accounts", accountResponses);
    }

    public Object deleteAccount(Request req, Response res) {
        if (!validateAdminSession(req, res)) return null;
        
        String accountNumber = req.params("accountNumber");
        boolean success = dataStorage.deleteAccount(accountNumber);
        
        if (success) {
            return Map.of("success", true, "message", "Account deleted successfully");
        } else {
            res.status(404);
            return Map.of("success", false, "message", "Account not found");
        }
    }

    private boolean validateSession(Request req, Response res) {
        String sessionToken = req.headers("Authorization");
        if (sessionToken == null || !activeSessions.containsKey(sessionToken)) {
            res.status(401);
            res.body(gson.toJson(Map.of("success", false, "message", "Unauthorized")));
            return false;
        }
        return true;
    }

    private boolean validateAdminSession(Request req, Response res) {
        if (!validateSession(req, res)) return false;
        
        String sessionToken = req.headers("Authorization");
        String accountNumber = activeSessions.get(sessionToken);
        
        if (!"admin".equals(accountNumber)) {
            res.status(403);
            res.body(gson.toJson(Map.of("success", false, "message", "Admin access required")));
            return false;
        }
        return true;
    }
}