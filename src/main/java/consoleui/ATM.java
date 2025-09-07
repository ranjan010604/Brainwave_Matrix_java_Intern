package consoleui;

import java.util.Map;
import java.util.Scanner;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import banking.Account;
import persistence.DataStorage;
import persistence.FileDataStorage;


public class ATM {
    private static final Logger logger = LogManager.getLogger(ATM.class);
    private final DataStorage dataStorage;
    private Map<String, Account> accounts;
    private Account currentAccount;

    public ATM() {
        this.dataStorage = new FileDataStorage();
        this.accounts = dataStorage.loadAccounts();
        createAdminAccountIfNeeded();
        logger.info("ATM system initialized");
    }

    private void createAdminAccountIfNeeded() {
        if (!accounts.containsKey("admin")) {
            Account adminAccount = new Account("admin", "admin", 0);
            dataStorage.addAccount(adminAccount);
            accounts.put("admin", adminAccount);
            logger.info("Admin account created");
        }
    }

    public void start() {
        Scanner scanner = new Scanner(System.in);
        logger.info("ATM system started");

        while (true) {
            System.out.println("\n=== Welcome to Java ATM ===");
            System.out.println("1. Login");
            System.out.println("2. Create Account");
            System.out.println("3. Admin Utilities");
            System.out.println("4. Exit");
            System.out.print("Please select an option: ");

            String choice = scanner.nextLine();

            switch (choice) {
                case "1":
                    login(scanner);
                    break;
                case "2":
                    createAccount(scanner);
                    break;
                case "3":
                    adminUtilities(scanner);
                    break;
                case "4":
                    System.out.println("Thank you for using Java ATM. Goodbye!");
                    logger.info("ATM system shutdown");
                    scanner.close();
                    return;
                default:
                    System.out.println("Invalid option. Please try again.");
            }
        }
    }

    private void login(Scanner scanner) {
        System.out.print("Enter account number: ");
        String accountNumber = scanner.nextLine();
        System.out.print("Enter PIN: ");
        String pin = scanner.nextLine();

        Account account = accounts.get(accountNumber);
        if (account != null && account.getPin().equals(pin)) {
            currentAccount = account;
            logger.info("User {} logged in successfully", accountNumber);
            showAccountMenu(scanner);
        } else {
            System.out.println("Invalid account number or PIN.");
            logger.warn("Failed login attempt for account: {}", accountNumber);
        }
    }

    private void createAccount(Scanner scanner) {
        System.out.print("Enter new account number: ");
        String accountNumber = scanner.nextLine();

        if (accounts.containsKey(accountNumber)) {
            System.out.println("Account number already exists.");
            return;
        }

        System.out.print("Set PIN: ");
        String pin = scanner.nextLine();

        Account newAccount = new Account(accountNumber, pin, 0);
        dataStorage.addAccount(newAccount);
        accounts.put(accountNumber, newAccount);

        System.out.println("Account created successfully!");
        logger.info("New account created: {}", accountNumber);
    }

    private void showAccountMenu(Scanner scanner) {
        while (currentAccount != null) {
            System.out.println("\n=== Account Menu ===");
            System.out.println("1. Check Balance");
            System.out.println("2. Deposit");
            System.out.println("3. Withdraw");
            System.out.println("4. Transfer");
            System.out.println("5. Logout");
            System.out.print("Please select an option: ");

            String choice = scanner.nextLine();

            switch (choice) {
                case "1":
                    System.out.printf("Current balance: $%.2f%n", currentAccount.getBalance());
                    break;
                case "2":
                    processDeposit(scanner);
                    break;
                case "3":
                    processWithdrawal(scanner);
                    break;
                case "4":
                    processTransfer(scanner);
                    break;
                case "5":
                    logger.info("User {} logged out", currentAccount.getAccountNumber());
                    currentAccount = null;
                    return;
                default:
                    System.out.println("Invalid option. Please try again.");
            }
        }
    }

    private void processDeposit(Scanner scanner) {
        System.out.print("Enter deposit amount: ");
        try {
            double amount = Double.parseDouble(scanner.nextLine());
            if (amount > 0) {
                currentAccount.deposit(amount);
                dataStorage.saveAccounts(accounts);
                System.out.printf("Deposited $%.2f successfully.%n", amount);
                logger.info("Account {} deposited: ${}",
                        currentAccount.getAccountNumber(), amount);
            } else {
                System.out.println("Amount must be positive.");
            }
        } catch (NumberFormatException e) {
            System.out.println("Invalid amount.");
        }
    }

    private void processWithdrawal(Scanner scanner) {
        System.out.print("Enter withdrawal amount: ");
        try {
            double amount = Double.parseDouble(scanner.nextLine());
            if (amount > 0) {
                if (currentAccount.withdraw(amount)) {
                    dataStorage.saveAccounts(accounts);
                    System.out.printf("Withdrew $%.2f successfully.%n", amount);
                    logger.info("Account {} withdrew: ${}",
                            currentAccount.getAccountNumber(), amount);
                } else {
                    System.out.println("Insufficient funds.");
                }
            } else {
                System.out.println("Amount must be positive.");
            }
        } catch (NumberFormatException e) {
            System.out.println("Invalid amount.");
        }
    }

    private void processTransfer(Scanner scanner) {
        System.out.print("Enter target account number: ");
        String targetAccountNumber = scanner.nextLine();
        Account targetAccount = accounts.get(targetAccountNumber);

        if (targetAccount == null) {
            System.out.println("Target account does not exist.");
            return;
        }

        if (targetAccount == currentAccount) {
            System.out.println("Cannot transfer to your own account.");
            return;
        }

        System.out.print("Enter transfer amount: ");
        try {
            double amount = Double.parseDouble(scanner.nextLine());
            if (amount > 0) {
                if (currentAccount.transfer(targetAccount, amount)) {
                    dataStorage.saveAccounts(accounts);
                    System.out.printf("Transferred $%.2f to account %s successfully.%n",
                            amount, targetAccountNumber);
                    logger.info("Account {} transferred ${} to account {}",
                            currentAccount.getAccountNumber(), amount, targetAccountNumber);
                } else {
                    System.out.println("Insufficient funds for transfer.");
                }
            } else {
                System.out.println("Amount must be positive.");
            }
        } catch (NumberFormatException e) {
            System.out.println("Invalid amount.");
        }
    }

    private void adminUtilities(Scanner scanner) {
        System.out.print("Enter admin account number: ");
        String adminNumber = scanner.nextLine();
        System.out.print("Enter admin PIN: ");
        String adminPin = scanner.nextLine();

        if (!adminNumber.equals("admin") || !adminPin.equals("admin")) {
            System.out.println("Invalid admin credentials.");
            return;
        }

        while (true) {
            System.out.println("\n=== Admin Utilities ===");
            System.out.println("1. View All Accounts");
            System.out.println("2. Delete Account");
            System.out.println("3. Back to Main Menu");
            System.out.print("Please select an option: ");

            String choice = scanner.nextLine();

            switch (choice) {
                case "1":
                    System.out.println("\n=== All Accounts ===");
                    for (Account account : accounts.values()) {
                        if (!account.getAccountNumber().equals("admin")) {
                            System.out.printf("Account: %s, Balance: $%.2f, Created: %s%n",
                                    account.getAccountNumber(),
                                    account.getBalance(),
                                    account.getCreationDate());
                        }
                    }
                    break;
                case "2":
                    System.out.print("Enter account number to delete: ");
                    String accountToDelete = scanner.nextLine();
                    if (dataStorage.deleteAccount(accountToDelete)) {
                        accounts.remove(accountToDelete);
                        System.out.println("Account deleted successfully.");
                    } else {
                        System.out.println("Account not found.");
                    }
                    break;
                case "3":
                    return;
                default:
                    System.out.println("Invalid option. Please try again.");
            }
        }
    }

    public static void main(String[] args) {
        new ATM().start();
    }
}