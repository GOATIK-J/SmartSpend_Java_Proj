package smartspend.dao;

import smartspend.model.Transaction;
import smartspend.util.DBConnection;

import java.sql.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class TransactionDAO {

    public void createTransaction(int userId, int categoryId, String type, double amount,
                                 String description, LocalDate date) throws SQLException {
        String sql = "INSERT INTO transactions (user_id, category_id, type, amount, description, txn_date) VALUES (?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = DBConnection.getConnection().prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.setInt(2, categoryId);
            ps.setString(3, type);
            ps.setDouble(4, amount);
            ps.setString(5, description);
            ps.setDate(6, Date.valueOf(date));
            ps.executeUpdate();
        }
    }

    public void updateTransaction(int id, int categoryId, String type, double amount,
                                 String description, LocalDate date) throws SQLException {
        String sql = "UPDATE transactions SET category_id = ?, type = ?, amount = ?, description = ?, txn_date = ? WHERE id = ?";
        try (PreparedStatement ps = DBConnection.getConnection().prepareStatement(sql)) {
            ps.setInt(1, categoryId);
            ps.setString(2, type);
            ps.setDouble(3, amount);
            ps.setString(4, description);
            ps.setDate(5, Date.valueOf(date));
            ps.setInt(6, id);
            ps.executeUpdate();
        }
    }

    public void deleteTransaction(int id) throws SQLException {
        String sql = "DELETE FROM transactions WHERE id = ?";
        try (PreparedStatement ps = DBConnection.getConnection().prepareStatement(sql)) {
            ps.setInt(1, id);
            ps.executeUpdate();
        }
    }

    public List<Transaction> findByUserId(int userId) throws SQLException {
        List<Transaction> transactions = new ArrayList<>();
        String sql = "SELECT t.*, c.name as category_name FROM transactions t " +
                     "LEFT JOIN categories c ON t.category_id = c.id " +
                     "WHERE t.user_id = ? ORDER BY t.txn_date DESC, t.id DESC";
        try (PreparedStatement ps = DBConnection.getConnection().prepareStatement(sql)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    transactions.add(mapRowWithCategory(rs));
                }
            }
        }
        return transactions;
    }

    public List<Transaction> findByUserIdAndDateRange(int userId, LocalDate startDate, LocalDate endDate) throws SQLException {
        List<Transaction> transactions = new ArrayList<>();
        String sql = "SELECT * FROM transactions WHERE user_id = ? AND txn_date BETWEEN ? AND ? ORDER BY txn_date DESC, id DESC";
        try (PreparedStatement ps = DBConnection.getConnection().prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.setDate(2, Date.valueOf(startDate));
            ps.setDate(3, Date.valueOf(endDate));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    transactions.add(mapRow(rs));
                }
            }
        }
        return transactions;
    }

    public Transaction findById(int id) throws SQLException {
        String sql = "SELECT * FROM transactions WHERE id = ?";
        try (PreparedStatement ps = DBConnection.getConnection().prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapRow(rs);
                }
            }
        }
        return null;
    }

    // Get monthly expense totals for forecasting
    public List<Double> getMonthlyExpenseTotals(int userId) throws SQLException {
        List<Double> totals = new ArrayList<>();
        String sql = "SELECT DATE_FORMAT(txn_date,'%Y-%m') AS mo, SUM(amount) AS total " +
                     "FROM transactions WHERE user_id = ? AND type='EXPENSE' " +
                     "GROUP BY mo ORDER BY mo ASC";
        try (PreparedStatement ps = DBConnection.getConnection().prepareStatement(sql)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    totals.add(rs.getDouble("total"));
                }
            }
        }
        return totals;
    }

    public java.util.LinkedHashMap<String, Double> getMonthlyExpenseTotalsByMonth(int userId) throws SQLException {
        java.util.LinkedHashMap<String, Double> totals = new java.util.LinkedHashMap<>();
        String sql = "SELECT DATE_FORMAT(txn_date,'%Y-%m') AS mo, SUM(amount) AS total " +
                     "FROM transactions WHERE user_id = ? AND type='EXPENSE' " +
                     "GROUP BY mo ORDER BY mo ASC";
        try (PreparedStatement ps = DBConnection.getConnection().prepareStatement(sql)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    totals.put(rs.getString("mo"), rs.getDouble("total"));
                }
            }
        }
        return totals;
    }

    // Get total income for a user
    public double getTotalIncome(int userId) throws SQLException {
        String sql = "SELECT SUM(amount) FROM transactions WHERE user_id = ? AND type = 'INCOME'";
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

    // Get total expenses for a user
    public double getTotalExpenses(int userId) throws SQLException {
        String sql = "SELECT SUM(amount) FROM transactions WHERE user_id = ? AND type = 'EXPENSE'";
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

    // Get all transactions (for demo purposes)
    public List<Transaction> getAll() throws SQLException {
        List<Transaction> transactions = new ArrayList<>();
        String sql = "SELECT t.*, c.name as category_name FROM transactions t " +
                     "LEFT JOIN categories c ON t.category_id = c.id " +
                     "ORDER BY t.txn_date DESC, t.id DESC";
        try (PreparedStatement ps = DBConnection.getConnection().prepareStatement(sql)) {
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    transactions.add(mapRowWithCategory(rs));
                }
            }
        }
        return transactions;
    }

    // Get expenses by category for a user
    public Map<String, Double> getCategoryExpenses(int userId) throws SQLException {
        Map<String, Double> expenses = new HashMap<>();
        String sql = "SELECT c.name, SUM(t.amount) AS total " +
                     "FROM transactions t " +
                     "JOIN categories c ON t.category_id = c.id " +
                     "WHERE t.user_id = ? AND t.type = 'EXPENSE' " +
                     "GROUP BY c.name";
        try (PreparedStatement ps = DBConnection.getConnection().prepareStatement(sql)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    expenses.put(rs.getString("name"), rs.getDouble("total"));
                }
            }
        }
        return expenses;
    }

    // Get monthly income and expense summary for a user
    public List<Map<String, Object>> getMonthlyIncomeExpense(int userId) throws SQLException {
        List<Map<String, Object>> summary = new ArrayList<>();
        String sql = "SELECT DATE_FORMAT(txn_date,'%Y-%m') AS mo, " +
                     "SUM(CASE WHEN type='INCOME' THEN amount ELSE 0 END) AS income, " +
                     "SUM(CASE WHEN type='EXPENSE' THEN amount ELSE 0 END) AS expense " +
                     "FROM transactions WHERE user_id = ? " +
                     "GROUP BY mo ORDER BY mo DESC LIMIT 6";
        try (PreparedStatement ps = DBConnection.getConnection().prepareStatement(sql)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Map<String, Object> row = new HashMap<>();
                    row.put("month", rs.getString("mo"));
                    row.put("income", rs.getDouble("income"));
                    row.put("expense", rs.getDouble("expense"));
                    summary.add(row);
                }
            }
        }
        return summary;
    }

    private Transaction mapRow(ResultSet rs) throws SQLException {
        return new Transaction(
            rs.getInt("id"),
            rs.getInt("user_id"),
            rs.getInt("category_id"),
            null, // categoryName
            rs.getString("type"),
            rs.getDouble("amount"),
            rs.getString("description"),
            rs.getDate("txn_date").toLocalDate(),
            rs.getTimestamp("created_at").toLocalDateTime()
        );
    }

    private Transaction mapRowWithCategory(ResultSet rs) throws SQLException {
        return new Transaction(
            rs.getInt("id"),
            rs.getInt("user_id"),
            rs.getInt("category_id"),
            rs.getString("category_name"),
            rs.getString("type"),
            rs.getDouble("amount"),
            rs.getString("description"),
            rs.getDate("txn_date").toLocalDate(),
            rs.getTimestamp("created_at").toLocalDateTime()
        );
    }
}
