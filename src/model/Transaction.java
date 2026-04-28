package smartspend.model;

import java.time.LocalDate;
import java.time.LocalDateTime;

public class Transaction {
    private int id;
    private int userId;
    private int categoryId;
    private String categoryName;  // Added for UI display
    private String type;      // "INCOME" or "EXPENSE"
    private double amount;
    private String description;
    private LocalDate date;
    private LocalDateTime createdAt;

    public Transaction() {}

    public Transaction(int id, int userId, int categoryId, String categoryName, String type, double amount,
                      String description, LocalDate date, LocalDateTime createdAt) {
        this.id = id;
        this.userId = userId;
        this.categoryId = categoryId;
        this.categoryName = categoryName;
        this.type = type;
        this.amount = amount;
        this.description = description;
        this.date = date;
        this.createdAt = createdAt;
    }

    public Transaction(int userId, int categoryId, String type, double amount,
                      String description, LocalDate date) {
        this.userId = userId;
        this.categoryId = categoryId;
        this.type = type;
        this.amount = amount;
        this.description = description;
        this.date = date;
    }

    // Getters and Setters
    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public int getUserId() { return userId; }
    public void setUserId(int userId) { this.userId = userId; }

    public int getCategoryId() { return categoryId; }
    public void setCategoryId(int categoryId) { this.categoryId = categoryId; }

    public String getCategory() { return categoryName != null ? categoryName : "Category " + categoryId; }
    public void setCategoryName(String categoryName) { this.categoryName = categoryName; }

    public String getType() { return type; }
    public void setType(String type) { this.type = type; }

    public double getAmount() { return amount; }
    public void setAmount(double amount) { this.amount = amount; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public LocalDate getDate() { return date; }
    public void setDate(LocalDate date) { this.date = date; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public void displayDetails() {
        System.out.printf("[%s] %-15s | Rs.%.2f | %s | %s%n",
                         type, description != null ? description : "No description",
                         amount, date, createdAt);
    }

    @Override
    public String toString() {
        return String.format("%s: %.2f (%s)", type, amount, date);
    }
}
