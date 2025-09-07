package banking;

import java.io.Serializable;
import java.util.concurrent.locks.ReentrantLock;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class Account implements Serializable {
    private static final long serialVersionUID = 1L;
    private final String accountNumber;
    private final String pin;
    private double balance;
    private transient ReentrantLock lock; // Remove final, keep transient
    private final LocalDateTime creationDate;

    public Account(String accountNumber, String pin, double initialBalance) {
        this.accountNumber = accountNumber;
        this.pin = pin;
        this.balance = initialBalance;
        this.lock = new ReentrantLock();
        this.creationDate = LocalDateTime.now();
    }

    public String getAccountNumber() { return accountNumber; }
    public String getPin() { return pin; }
    public LocalDateTime getCreationDate() { return creationDate; }

    // Lazy initialization for the lock
    private ReentrantLock getLock() {
        if (lock == null) {
            lock = new ReentrantLock();
        }
        return lock;
    }

    public double getBalance() {
        ReentrantLock currentLock = getLock();
        currentLock.lock();
        try {
            return balance;
        } finally {
            currentLock.unlock();
        }
    }

    public boolean withdraw(double amount) {
        if (amount <= 0) return false;

        ReentrantLock currentLock = getLock();
        currentLock.lock();
        try {
            if (balance >= amount) {
                balance -= amount;
                return true;
            }
            return false;
        } finally {
            currentLock.unlock();
        }
    }

    public void deposit(double amount) {
        if (amount <= 0) return;

        ReentrantLock currentLock = getLock();
        currentLock.lock();
        try {
            balance += amount;
        } finally {
            currentLock.unlock();
        }
    }

    public boolean transfer(Account target, double amount) {
        if (amount <= 0 || target == null || target == this) return false;

        // Acquire locks in consistent order to prevent deadlock
        Account first = this.accountNumber.compareTo(target.accountNumber) < 0 ? this : target;
        Account second = first == this ? target : this;

        ReentrantLock firstLock = first.getLock();
        ReentrantLock secondLock = second.getLock();

        firstLock.lock();
        try {
            secondLock.lock();
            try {
                if (this.balance >= amount) {
                    this.balance -= amount;
                    target.balance += amount;
                    return true;
                }
                return false;
            } finally {
                secondLock.unlock();
            }
        } finally {
            firstLock.unlock();
        }
    }

    @Override
    public String toString() {
        return String.format("Account{number=%s, balance=%.2f, created=%s}",
                accountNumber, balance,
                creationDate.format(DateTimeFormatter.ISO_LOCAL_DATE));
    }
}