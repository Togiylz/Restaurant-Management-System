package com.restaurantmanagement;

import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class ExpenseDAO {

    /**
     * Yeni bir gider kaydını veritabanına ekler.
     */
    public boolean addExpense(Expense expense) throws SQLException {
        String sql = "INSERT INTO " + Config.GROUP_PREFIX + "Expense "
                   + "(description, amount, expense_date, category, staff_id, notes) "
                   + "VALUES (?, ?, ?, ?, ?, ?)";
        Connection con = null;
        try {
            con = OnlineDB.connect();
            if (con == null) throw new SQLException("DB connection failed.");
            try (PreparedStatement pstmt = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                pstmt.setString(1, expense.getDescription());
                pstmt.setDouble(2, expense.getAmount());
                pstmt.setDate(3, java.sql.Date.valueOf(expense.getExpenseDate())); // LocalDate -> java.sql.Date
                pstmt.setString(4, expense.getCategory());
                pstmt.setInt(5, expense.getStaffId());
                pstmt.setString(6, expense.getNotes());

                int affectedRows = pstmt.executeUpdate();
                if (affectedRows > 0) {
                    try (ResultSet generatedKeys = pstmt.getGeneratedKeys()) {
                        if (generatedKeys.next()) {
                            expense.setExpenseId(generatedKeys.getInt(1)); // ID'yi modele ata
                        }
                    }
                    return true;
                }
                return false;
            }
        } finally {
            if (con != null) { try { con.close(); } catch (SQLException e) { e.printStackTrace(); } }
        }
    }

    /**
     * Belirtilen tarih aralığındaki tüm giderleri getirir.
     */
    public List<Expense> getExpensesForDateRange(LocalDate startDate, LocalDate endDate) throws SQLException {
        List<Expense> expenses = new ArrayList<>();
        String sql = "SELECT * FROM " + Config.GROUP_PREFIX + "Expense "
                   + "WHERE expense_date >= ? AND expense_date <= ? ORDER BY expense_date DESC"; // En yeni üstte

        Connection con = null;
        try {
            con = OnlineDB.connect();
             if (con == null) throw new SQLException("DB connection failed.");
            try (PreparedStatement pstmt = con.prepareStatement(sql)) {
                pstmt.setDate(1, java.sql.Date.valueOf(startDate));
                pstmt.setDate(2, java.sql.Date.valueOf(endDate));
                try (ResultSet rs = pstmt.executeQuery()) {
                    while (rs.next()) {
                        expenses.add(mapRowToExpense(rs));
                    }
                }
            }
        } finally {
            if (con != null) { try { con.close(); } catch (SQLException e) { e.printStackTrace(); } }
        }
        return expenses;
    }

    /**
     * Belirtilen tarih aralığındaki toplam gider tutarını hesaplar.
     */
    public double getTotalExpensesForDateRange(LocalDate startDate, LocalDate endDate) throws SQLException {
        double totalExpenses = 0.0;
        String sql = "SELECT COALESCE(SUM(amount), 0.0) AS totalExpenses FROM "
                   + Config.GROUP_PREFIX + "Expense "
                   + "WHERE expense_date >= ? AND expense_date <= ?";
        Connection con = null;
        try {
             con = OnlineDB.connect();
             if (con == null) throw new SQLException("DB connection failed.");
            try (PreparedStatement pstmt = con.prepareStatement(sql)) {
                pstmt.setDate(1, java.sql.Date.valueOf(startDate));
                pstmt.setDate(2, java.sql.Date.valueOf(endDate));
                try (ResultSet rs = pstmt.executeQuery()) {
                    if (rs.next()) {
                        totalExpenses = rs.getDouble("totalExpenses");
                    }
                }
            }
        } finally {
             if (con != null) { try { con.close(); } catch (SQLException e) { e.printStackTrace(); } }
        }
        return totalExpenses;
    }

    /**
     * Yardımcı metot: ResultSet satırını Expense nesnesine mapler.
     */
    private Expense mapRowToExpense(ResultSet rs) throws SQLException {
        Date expenseSqlDate = rs.getDate("expense_date");
        LocalDate expenseLocalDate = (expenseSqlDate != null) ? expenseSqlDate.toLocalDate() : null;

        return new Expense(
                rs.getInt("expense_id"),
                rs.getString("description"),
                rs.getDouble("amount"),
                expenseLocalDate,
                rs.getString("category"),
                rs.getInt("staff_id"),
                rs.getString("notes")
        );
    }
    // Gider silme/düzenleme metotları da eklenebilir.
}