package smartspend.model;

import java.time.LocalDateTime;

public class Budget {
    private int id;
    private int userId;
    private int categoryId;
    private double budgetLimit;
    private LocalDateTime createdAt;

    public Budget() {}

    public Budget(int id, int userId, int categoryId, double budgetLimit, LocalDateTime createdAt) {
        this.id = id;
        this.userId = userId;
        this.categoryId = categoryId;
        this.budgetLimit = budgetLimit;
        this.createdAt = createdAt;
    }

    public Budget(int userId, int categoryId, double budgetLimit) {
        this.userId = userId;
        this.categoryId = categoryId;
        this.budgetLimit = budgetLimit;
    }

    // Getters and Setters
    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public int getUserId() { return userId; }
    public void setUserId(int userId) { this.userId = userId; }

    public int getCategoryId() { return categoryId; }
    public void setCategoryId(int categoryId) { this.categoryId = categoryId; }

    public double getBudgetLimit() { return budgetLimit; }
    public void setBudgetLimit(double budgetLimit) { this.budgetLimit = budgetLimit; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    @Override
    public String toString() {
        return String.format("Budget: %.2f", budgetLimit);
    }
}