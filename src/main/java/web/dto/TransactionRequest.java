package web.dto;

public class TransactionRequest {
    private double amount;
    private String targetAccount;

    public TransactionRequest() {
    }

    public TransactionRequest(double amount, String targetAccount) {
        this.amount = amount;
        this.targetAccount = targetAccount;
    }

    public double getAmount() {
        return amount;
    }

    public void setAmount(double amount) {
        this.amount = amount;
    }

    public String getTargetAccount() {
        return targetAccount;
    }

    public void setTargetAccount(String targetAccount) {
        this.targetAccount = targetAccount;
    }
}