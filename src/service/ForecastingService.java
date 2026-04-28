package smartspend.service;

import smartspend.dao.TransactionDAO;

import java.sql.SQLException;
import java.util.List;

public class ForecastingService {

    private final TransactionDAO transactionDAO;

    public ForecastingService(TransactionDAO transactionDAO) {
        this.transactionDAO = transactionDAO;
    }

    public double predictNextMonthExpense(int userId) throws SQLException {
        List<Double> monthlyExpenses = transactionDAO.getMonthlyExpenseTotals(userId);
        return combined(monthlyExpenses);
    }

    public static double movingAverage(List<Double> expenses, int window) {
        if (expenses.isEmpty()) return 0;
        int n = Math.min(window, expenses.size());
        double sum = 0;
        for (int i = expenses.size() - n; i < expenses.size(); i++) sum += expenses.get(i);
        return sum / n;
    }

    public static double linearTrend(List<Double> expenses) {
        int n = expenses.size();
        if (n == 0) return 0;
        if (n == 1) return expenses.get(0);
        double sumX = 0, sumY = 0, sumXY = 0, sumX2 = 0;
        for (int i = 0; i < n; i++) {
            double x = i + 1, y = expenses.get(i);
            sumX += x; sumY += y; sumXY += x * y; sumX2 += x * x;
        }
        double slope     = (n * sumXY - sumX * sumY) / (n * sumX2 - sumX * sumX);
        double intercept = (sumY - slope * sumX) / n;
        return Math.max(0, intercept + slope * (n + 1));
    }

    public static double combined(List<Double> expenses) {
        return movingAverage(expenses, 3) * 0.4 + linearTrend(expenses) * 0.6;
    }

    public static String healthStatus(double savingsRate, double growthRate) {
        if (savingsRate >= 30 && growthRate < 10) return "Excellent";
        if (savingsRate >= 15)                     return "Good";
        if (savingsRate >= 0)                      return "Warning";
        return "Critical";
    }
}
