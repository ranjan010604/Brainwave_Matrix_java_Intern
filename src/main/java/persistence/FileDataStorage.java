package persistence;

import java.io.File;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.lang.reflect.Type;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;

import banking.Account;

public class FileDataStorage implements DataStorage {
    private static final Logger logger = LogManager.getLogger(FileDataStorage.class);
    private static final String DATA_FILE = "data/accounts.json";
    private final Gson gson;
    
    public FileDataStorage() {
        this.gson = new GsonBuilder()
                .registerTypeAdapter(LocalDateTime.class, new util.LocalDateTimeAdapter())
                .setPrettyPrinting()
                .create();
        ensureDataDirectoryExists();
    }
    
    private void ensureDataDirectoryExists() {
        File directory = new File("data");
        if (!directory.exists()) {
            if (directory.mkdirs()) {
                logger.info("Created data directory");
            } else {
                logger.error("Failed to create data directory");
            }
        }
    }
    
    @Override
    public Map<String, Account> loadAccounts() {
        File file = new File(DATA_FILE);
        if (!file.exists()) {
            logger.info("Data file does not exist, creating new empty accounts map");
            return new HashMap<>();
        }
        
        try (Reader reader = Files.newBufferedReader(Paths.get(DATA_FILE))) {
            Type accountMapType = new TypeToken<Map<String, Account>>(){}.getType();
            Map<String, Account> accounts = gson.fromJson(reader, accountMapType);
            logger.info("Loaded {} accounts from storage", accounts != null ? accounts.size() : 0);
            return accounts != null ? accounts : new HashMap<>();
        } catch (IOException e) {
            logger.error("Error loading accounts from file: {}", e.getMessage());
            return new HashMap<>();
        }
    }
    
    @Override
    public void saveAccounts(Map<String, Account> accounts) {
        try (Writer writer = Files.newBufferedWriter(Paths.get(DATA_FILE))) {
            gson.toJson(accounts, writer);
            logger.info("Saved {} accounts to storage", accounts.size());
        } catch (IOException e) {
            logger.error("Error saving accounts to file: {}", e.getMessage());
        }
    }
    
    @Override
    public void addAccount(Account account) {
        Map<String, Account> accounts = loadAccounts();
        accounts.put(account.getAccountNumber(), account);
        saveAccounts(accounts);
        logger.info("Added new account: {}", account.getAccountNumber());
    }
    
    @Override
    public Account getAccount(String accountNumber) {
        Map<String, Account> accounts = loadAccounts();
        return accounts.get(accountNumber);
    }
    
    @Override
    public boolean deleteAccount(String accountNumber) {
        Map<String, Account> accounts = loadAccounts();
        if (accounts.containsKey(accountNumber)) {
            accounts.remove(accountNumber);
            saveAccounts(accounts);
            logger.info("Deleted account: {}", accountNumber);
            return true;
        }
        return false;
    }
}