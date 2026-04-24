package com.restaurantmanagement;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class StaffDAO {

    // authenticateStaff metodu (öncekiyle aynı)
    public Staff authenticateStaff(String phone, String password) throws SQLException { /* ... önceki kod ... */
        String sql = "SELECT staff_id, name, role, phone, shift, password FROM " + Config.GROUP_PREFIX + "Staff WHERE phone = ? AND password = ?"; Staff staff = null;
        try (Connection con = OnlineDB.connect(); PreparedStatement pstmt = con.prepareStatement(sql)) {
            pstmt.setString(1, phone); pstmt.setString(2, password);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) { int id = rs.getInt("staff_id"); String name = rs.getString("name"); String role = rs.getString("role"); String dbPhone = rs.getString("phone"); String dbPassword = rs.getString("password"); String shift = rs.getString("shift");
                    if ("Manager".equalsIgnoreCase(role)) { staff = new Manager(id, name, dbPhone, dbPassword); } else if ("Waiter".equalsIgnoreCase(role)) { staff = new Waiter(id, name, dbPhone, dbPassword, shift); }
                }
            }
        } return staff;
     }

    // addStaff metodu (öncekiyle aynı)
    public boolean addStaff(Staff staffMember) throws SQLException { /* ... önceki kod ... */
        String sql = "INSERT INTO " + Config.GROUP_PREFIX + "Staff (name, role, phone, password, shift) VALUES (?, ?, ?, ?, ?)";
        try (Connection con = OnlineDB.connect(); PreparedStatement pstmt = con.prepareStatement(sql)) {
            pstmt.setString(1, staffMember.getName()); pstmt.setString(3, staffMember.getPhone()); pstmt.setString(4, staffMember.getPassword());
            if (staffMember instanceof Manager) { pstmt.setString(2, "Manager"); pstmt.setNull(5, Types.VARCHAR); } else if (staffMember instanceof Waiter) { pstmt.setString(2, "Waiter"); pstmt.setString(5, ((Waiter) staffMember).getShift()); } else { return false; }
            return pstmt.executeUpdate() > 0;
        }
     }

    // updateStaffPassword metodu (öncekiyle aynı)
    public boolean updateStaffPassword(int staffId, String newPassword) throws SQLException { /* ... önceki kod ... */
        String sql = "UPDATE " + Config.GROUP_PREFIX + "Staff SET password = ? WHERE staff_id = ?";
        try (Connection con = OnlineDB.connect(); PreparedStatement pstmt = con.prepareStatement(sql)) {
            pstmt.setString(1, newPassword); pstmt.setInt(2, staffId); return pstmt.executeUpdate() > 0;
        }
     }

    // ---- YENİ METOTLAR ----

    /**
     * Tüm personeli veritabanından getirir.
     * @return Staff nesnelerinin listesi (Manager veya Waiter olabilir).
     * @throws SQLException Veritabanı hatası olursa.
     */
    public List<Staff> getAllStaff() throws SQLException {
        List<Staff> staffList = new ArrayList<>();
        String sql = "SELECT staff_id, name, role, phone, shift, password FROM " + Config.GROUP_PREFIX + "Staff ORDER BY role, name"; // Role ve isme göre sırala
         Connection con = null;
         try {
             con = OnlineDB.connect();
             if(con == null) throw new SQLException("Database connection failed.");
             try (Statement stmt = con.createStatement();
                  ResultSet rs = stmt.executeQuery(sql)) {
                while (rs.next()) {
                     staffList.add(mapRowToStaff(rs)); // Yardımcı metot kullan
                }
             }
         } finally {
              if (con != null) { try { con.close(); } catch (SQLException e) { e.printStackTrace(); } }
         }
         return staffList;
    }

    /**
     * Belirtilen ID'ye sahip personeli getirir.
     * @param staffId Getirilecek personelin ID'si.
     * @return Bulunan Staff nesnesi (Manager/Waiter) veya null.
     * @throws SQLException Veritabanı hatası olursa.
     */
    public Staff getStaffById(int staffId) throws SQLException {
        String sql = "SELECT staff_id, name, role, phone, shift, password FROM " + Config.GROUP_PREFIX + "Staff WHERE staff_id = ?";
        Staff staff = null;
        Connection con = null;
        try {
            con = OnlineDB.connect();
            if(con == null) throw new SQLException("Database connection failed.");
            try (PreparedStatement pstmt = con.prepareStatement(sql)) {
                pstmt.setInt(1, staffId);
                try (ResultSet rs = pstmt.executeQuery()) {
                    if (rs.next()) {
                        staff = mapRowToStaff(rs); // Yardımcı metot kullan
                    }
                }
            }
        } finally {
              if (con != null) { try { con.close(); } catch (SQLException e) { e.printStackTrace(); } }
        }
        return staff;
    }

    /**
     * Mevcut bir personelin bilgilerini günceller (ŞİFRE HARİÇ).
     * @param staff Güncellenmiş bilgileri içeren Staff nesnesi (ID'si güncellenecek kaydı belirtir).
     * @return Güncelleme başarılıysa true, değilse false.
     * @throws SQLException Veritabanı hatası olursa (örn: telefon numarası zaten kullanımda).
     */
    public boolean updateStaffInfo(Staff staff) throws SQLException {
        String sql = "UPDATE " + Config.GROUP_PREFIX + "Staff SET name = ?, role = ?, phone = ?, shift = ? WHERE staff_id = ?";
        Connection con = null;
         try {
            con = OnlineDB.connect();
            if(con == null) throw new SQLException("Database connection failed.");
             try (PreparedStatement pstmt = con.prepareStatement(sql)) {
                pstmt.setString(1, staff.getName());
                pstmt.setString(3, staff.getPhone());
                // Role ve Shift'i tipe göre ayarla
                if (staff instanceof Manager) {
                    pstmt.setString(2, "Manager");
                    pstmt.setNull(4, Types.VARCHAR); // Manager'ın shift'i olmaz/null
                } else if (staff instanceof Waiter) {
                     pstmt.setString(2, "Waiter");
                     pstmt.setString(4, ((Waiter) staff).getShift());
                } else {
                     return false; // Bilinmeyen tip
                }
                pstmt.setInt(5, staff.getId()); // WHERE koşulu için ID
                return pstmt.executeUpdate() > 0;
            }
         } finally {
              if (con != null) { try { con.close(); } catch (SQLException e) { e.printStackTrace(); } }
         }
    }

    /**
     * Belirtilen ID'ye sahip personeli siler.
     * DİKKAT: Eğer personel sipariş veya rezervasyonlarla ilişkiliyse
     * ve FOREIGN KEY kısıtlaması RESTRICT ise bu işlem hata verecektir.
     * @param staffId Silinecek personelin ID'si.
     * @return Silme başarılıysa true, değilse false.
     * @throws SQLException Veritabanı hatası veya Foreign Key ihlali olursa.
     */
    public boolean deleteStaff(int staffId) throws SQLException {
        String sql = "DELETE FROM " + Config.GROUP_PREFIX + "Staff WHERE staff_id = ?";
         Connection con = null;
         try {
            con = OnlineDB.connect();
            if(con == null) throw new SQLException("Database connection failed.");
             try (PreparedStatement pstmt = con.prepareStatement(sql)) {
                pstmt.setInt(1, staffId);
                return pstmt.executeUpdate() > 0;
            }
         } finally {
              if (con != null) { try { con.close(); } catch (SQLException e) { e.printStackTrace(); } }
         }
    }


    /**
     * Yardımcı metot: ResultSet satırını Staff nesnesine (Manager veya Waiter) mapler.
     */
    private Staff mapRowToStaff(ResultSet rs) throws SQLException {
         int id = rs.getInt("staff_id");
         String name = rs.getString("name");
         String role = rs.getString("role");
         String dbPhone = rs.getString("phone");
         String dbPassword = rs.getString("password"); // Modeli oluşturmak için şifreyi de alalım
         String shift = rs.getString("shift");
         if ("Manager".equalsIgnoreCase(role)) {
            return new Manager(id, name, dbPhone, dbPassword);
        } else if ("Waiter".equalsIgnoreCase(role)) {
            return new Waiter(id, name, dbPhone, dbPassword, shift);
        } else {
             // Bilinmeyen rol durumu - null dönebilir veya genel bir Staff nesnesi (eğer varsa)
             System.err.println("Warning: Unknown staff role found in DB: " + role + " for staff ID: " + id);
             return null;
        }
    }
}