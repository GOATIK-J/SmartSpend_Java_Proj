package smartspend.model;

import java.time.LocalDate;

public class Income extends Transaction {
    public Income(int id, double amount, String category, LocalDate date) {
        super(id, "INCOME", amount, category, date);
    }

    @Override
    public void displayDetails() {
        System.out.printf("[INCOME]  %-15s | Rs.%.2f | %s%n", getCategory(), getAmount(), getDate());
    }
}
