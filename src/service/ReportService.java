package smartspend.service;

import smartspend.dao.BudgetDAO;
import smartspend.dao.TransactionDAO;
import smartspend.model.Transaction;

import java.io.FileWriter;
import java.io.IOException;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

public class ReportService {

    private final TransactionDAO transactionDAO;
    private final BudgetDAO budgetDAO;

    public ReportService(TransactionDAO transactionDAO, BudgetDAO budgetDAO) {
        this.transactionDAO = transactionDAO;
        this.budgetDAO = budgetDAO;
    }

    public double getTotalIncome(int userId) throws SQLException {
        return transactionDAO.getTotalIncome(userId);
    }

    public double getTotalExpenses(int userId) throws SQLException {
        return transactionDAO.getTotalExpenses(userId);
    }

    public double getRemainingBudget(int userId) throws SQLException {
        double totalBudget = budgetDAO.getTotalBudgetLimit(userId);
        double totalExpenses = getTotalExpenses(userId);
        return totalBudget - totalExpenses;
    }

    public List<Transaction> getMonthlyTransactions(int userId, int year, int month) throws SQLException {
        LocalDate startDate = LocalDate.of(year, month, 1);
        LocalDate endDate = startDate.withDayOfMonth(startDate.lengthOfMonth());
        return transactionDAO.findByUserIdAndDateRange(userId, startDate, endDate);
    }

    public void exportMonthlyReportToCSV(int userId, int year, int month, String filePath) throws SQLException, IOException {
        List<Transaction> transactions = getMonthlyTransactions(userId, year, month);
        double totalIncome = transactions.stream()
                .filter(t -> "INCOME".equals(t.getType()))
                .mapToDouble(Transaction::getAmount)
                .sum();
        double totalExpenses = transactions.stream()
                .filter(t -> "EXPENSE".equals(t.getType()))
                .mapToDouble(Transaction::getAmount)
                .sum();

        try (FileWriter writer = new FileWriter(filePath)) {
            writer.write("SmartSpend Monthly Report\n");
            writer.write("Month: " + year + "-" + String.format("%02d", month) + "\n");
            writer.write("Generated on: " + LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE) + "\n\n");

            writer.write("Summary:\n");
            writer.write("Total Income: " + String.format("%.2f", totalIncome) + "\n");
            writer.write("Total Expenses: " + String.format("%.2f", totalExpenses) + "\n");
            writer.write("Net: " + String.format("%.2f", totalIncome - totalExpenses) + "\n\n");

            writer.write("Transactions:\n");
            writer.write("Date,Type,Amount,Description\n");
            for (Transaction t : transactions) {
                writer.write(t.getDate() + "," + t.getType() + "," +
                           String.format("%.2f", t.getAmount()) + "," +
                           (t.getDescription() != null ? t.getDescription() : "") + "\n");
            }
        }
    }

    public String generateMonthlySummary(int userId, int year, int month) throws SQLException {
        List<Transaction> transactions = getMonthlyTransactions(userId, year, month);
        double totalIncome = transactions.stream()
                .filter(t -> "INCOME".equals(t.getType()))
                .mapToDouble(Transaction::getAmount)
                .sum();
        double totalExpenses = transactions.stream()
                .filter(t -> "EXPENSE".equals(t.getType()))
                .mapToDouble(Transaction::getAmount)
                .sum();

        Map<Integer, Double> budgetLimits = budgetDAO.getBudgetLimitsByUserId(userId);

        StringBuilder summary = new StringBuilder();
        summary.append("Monthly Summary for ").append(year).append("-").append(String.format("%02d", month)).append("\n");
        summary.append("Total Income: ₹").append(String.format("%.2f", totalIncome)).append("\n");
        summary.append("Total Expenses: ₹").append(String.format("%.2f", totalExpenses)).append("\n");
        summary.append("Net Savings: ₹").append(String.format("%.2f", totalIncome - totalExpenses)).append("\n\n");

        // Category-wise breakdown
        Map<String, Double> categoryExpenses = new java.util.HashMap<>();
        for (Transaction t : transactions) {
            if ("EXPENSE".equals(t.getType())) {
                // Note: This would need category name lookup, simplified for now
                categoryExpenses.merge("Category " + t.getCategoryId(),
                                     t.getAmount(), Double::sum);
            }
        }

        summary.append("Category-wise Expenses:\n");
        for (Map.Entry<String, Double> entry : categoryExpenses.entrySet()) {
            summary.append(entry.getKey()).append(": ₹").append(String.format("%.2f", entry.getValue())).append("\n");
        }

        return summary.toString();
    }
}