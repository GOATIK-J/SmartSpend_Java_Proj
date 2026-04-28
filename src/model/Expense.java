package smartspend.model;

import java.time.LocalDate;

public class Expense extends Transaction {
    public Expense(int id, double amount, String category, LocalDate date) {
        super(id, "EXPENSE", amount, category, date);
    }

    @Override
    public void displayDetails() {
        System.out.printf("[EXPENSE] %-15s | Rs.%.2f | %s%n", getCategory(), getAmount(), getDate());
    }
}
