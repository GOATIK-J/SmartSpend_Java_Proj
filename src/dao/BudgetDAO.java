package smartspend.dao;

import smartspend.model.Budget;
import smartspend.util.DBConnection;

import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class BudgetDAO {

    public void createBudget(int userId, int categoryId, double budgetLimit) throws SQLException {
        String sql = "INSERT INTO budgets (user_id, category_id, budget_limit) VALUES (?, ?, ?) " +
                     "ON DUPLICATE KEY UPDATE budget_limit = ?";
        try (PreparedStatement ps = DBConnection.getConnection().prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.setInt(2, categoryId);
            ps.setDouble(3, budgetLimit);
            ps.setDouble(4, budgetLimit);
            ps.executeUpdate();
        }
    }

    public void updateBudget(int id, double budgetLimit) throws SQLException {
        String sql = "UPDATE budgets SET budget_limit = ? WHERE id = ?";
        try (PreparedStatement ps = DBConnection.getConnection().prepareStatement(sql)) {
            ps.setDouble(1, budgetLimit);
            ps.setInt(2, id);
            ps.executeUpdate();
        }
    }

    public void deleteBudget(int id) throws SQLException {
        String sql = "DELETE FROM budgets WHERE id = ?";
        try (PreparedStatement ps = DBConnection.getConnection().prepareStatement(sql)) {
            ps.setInt(1, id);
            ps.executeUpdate();
        }
    }

    public List<Budget> findByUserId(int userId) throws SQLException {
        List<Budget> budgets = new ArrayList<>();
        String sql = "SELECT * FROM budgets WHERE user_id = ?";
        try (PreparedStatement ps = DBConnection.getConnection().prepareStatement(sql)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    budgets.add(mapRow(rs));
                }
            }
        }
        return budgets;
    }

    public Optional<Budget> findByUserIdAndCategoryId(int userId, int categoryId) throws SQLException {
        String sql = "SELECT * FROM budgets WHERE user_id = ? AND category_id = ?";
        try (PreparedStatement ps = DBConnection.getConnection().prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.setInt(2, categoryId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRow(rs));
                }
            }
        }
        return Optional.empty();
    }

    public Map<Integer, Double> getBudgetLimitsByUserId(int userId) throws SQLException {
        Map<Integer, Double> budgetLimits = new HashMap<>();
        String sql = "SELECT category_id, budget_limit FROM budgets WHERE user_id = ?";
        try (PreparedStatement ps = DBConnection.getConnection().prepareStatement(sql)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    budgetLimits.put(rs.getInt("category_id"), rs.getDouble("budget_limit"));
                }
            }
        }
        return budgetLimits;
    }

    public Map<Integer, Double> getCurrentMonthExpenses(int userId) throws SQLException {
        Map<Integer, Double> expenses = new HashMap<>();
        String sql = "SELECT category_id, SUM(amount) AS total " +
                     "FROM transactions WHERE user_id = ? AND type = 'EXPENSE' " +
                     "AND YEAR(txn_date)=YEAR(CURRENT_DATE()) AND MONTH(txn_date)=MONTH(CURRENT_DATE()) " +
                     "GROUP BY category_id";
        try (PreparedStatement ps = DBConnection.getConnection().prepareStatement(sql)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    expenses.put(rs.getInt("category_id"), rs.getDouble("total"));
                }
            }
        }
        return expenses;
    }

    // Get total budget limit for a user
    public double getTotalBudgetLimit(int userId) throws SQLException {
        String sql = "SELECT SUM(budget_limit) FROM budgets WHERE user_id = ?";
        try (PreparedStatement ps = DBConnection.getConnection().prepareStatement(sql)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getDouble(1);
                }
            }
        }
        return 0.0;
    }

    private Budget mapRow(ResultSet rs) throws SQLException {
        return new Budget(
            rs.getInt("id"),
            rs.getInt("user_id"),
            rs.getInt("category_id"),
            rs.getDouble("budget_limit"),
            rs.getTimestamp("created_at").toLocalDateTime()
        );
    }
}