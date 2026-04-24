package com.restaurantmanagement; // Paket adınızın bu olduğundan emin olun

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class MenuItemDAO {

    // --- KENDİ BAĞLANTISINI AÇAN METOTLAR (ManagerFrame gibi UI sınıfları için) ---

    public List<MenuItem> getAllMenuItems() throws SQLException {
        List<MenuItem> menuItems = new ArrayList<>();
        String sql = "SELECT item_id, name, description, price, category, cookingTime, stock FROM " 
                   + Config.GROUP_PREFIX + "MenuItem ORDER BY category, name";
        try (Connection con = OnlineDB.connect();
             Statement st = con.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                menuItems.add(mapRowToMenuItem(rs));
            }
        }
        return menuItems;
    }

    public MenuItem getMenuItemById(int itemId) throws SQLException {
        String sql = "SELECT item_id, name, description, price, category, cookingTime, stock FROM "
                   + Config.GROUP_PREFIX + "MenuItem WHERE item_id = ?";
        try (Connection con = OnlineDB.connect();
             PreparedStatement pstmt = con.prepareStatement(sql)) {
            pstmt.setInt(1, itemId);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    return mapRowToMenuItem(rs);
                }
            }
        }
        return null;
    }

    public boolean addMenuItem(MenuItem item) throws SQLException {
        String sql = "INSERT INTO " + Config.GROUP_PREFIX + "MenuItem (name, description, price, category, cookingTime, stock) VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection con = OnlineDB.connect();
             PreparedStatement pstmt = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            pstmt.setString(1, item.getName());
            pstmt.setString(2, item.getDescription());
            pstmt.setDouble(3, item.getPrice());
            pstmt.setString(4, item.getCategory());
            pstmt.setInt(5, item.getCookingTime());
            pstmt.setInt(6, item.getStock());
            int affectedRows = pstmt.executeUpdate();
            if (affectedRows > 0) {
                try (ResultSet generatedKeys = pstmt.getGeneratedKeys()) {
                    if (generatedKeys.next()) {
                        item.setId(generatedKeys.getInt(1)); // Oluşturulan ID'yi modele ata
                    }
                }
                return true;
            }
            return false;
        }
    }

    public boolean updateMenuItem(MenuItem item) throws SQLException {
        String sql = "UPDATE " + Config.GROUP_PREFIX + "MenuItem SET name = ?, description = ?, price = ?, category = ?, cookingTime = ?, stock = ? WHERE item_id = ?";
        try (Connection con = OnlineDB.connect();
             PreparedStatement pstmt = con.prepareStatement(sql)) {
            pstmt.setString(1, item.getName());
            pstmt.setString(2, item.getDescription());
            pstmt.setDouble(3, item.getPrice());
            pstmt.setString(4, item.getCategory());
            pstmt.setInt(5, item.getCookingTime());
            pstmt.setInt(6, item.getStock());
            pstmt.setInt(7, item.getId());
            return pstmt.executeUpdate() > 0;
        }
    }

    public boolean updateMenuItemStock(int itemId, int newStock) throws SQLException {
        String sql = "UPDATE " + Config.GROUP_PREFIX + "MenuItem SET stock = ? WHERE item_id = ?";
        try (Connection con = OnlineDB.connect();
             PreparedStatement pstmt = con.prepareStatement(sql)) {
            pstmt.setInt(1, newStock);
            pstmt.setInt(2, itemId);
            return pstmt.executeUpdate() > 0;
        }
    }

    public boolean deleteMenuItem(int itemId) throws SQLException {
        String sql = "DELETE FROM " + Config.GROUP_PREFIX + "MenuItem WHERE item_id = ?";
        try (Connection con = OnlineDB.connect();
             PreparedStatement pstmt = con.prepareStatement(sql)) {
            pstmt.setInt(1, itemId);
            return pstmt.executeUpdate() > 0;
        }
    }
    
    public List<MenuItem> searchMenuItemsByName(String searchTerm) throws SQLException {
        List<MenuItem> menuItems = new ArrayList<>();
        String sql = "SELECT item_id, name, description, price, category, cookingTime, stock FROM " 
                   + Config.GROUP_PREFIX + "MenuItem WHERE LOWER(name) LIKE LOWER(?) ORDER BY category, name";
        try (Connection con = OnlineDB.connect();
             PreparedStatement pstmt = con.prepareStatement(sql)) {
            pstmt.setString(1, "%" + searchTerm + "%");
            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                     menuItems.add(mapRowToMenuItem(rs));
                }
            }
        }
        return menuItems;
    }

    // --- MEVCUT BAĞLANTIYI KULLANAN METOTLAR (OrderDAO gibi başka DAO'lar için) ---

    public MenuItem getMenuItemById(Connection con, int itemId) throws SQLException {
        // Bu metot zaten bir önceki mesajda doğru şekilde verilmişti, OrderDAO için kullanılıyor.
        String sql = "SELECT item_id, name, description, price, category, cookingTime, stock FROM "
                   + Config.GROUP_PREFIX + "MenuItem WHERE item_id = ?";
        try (PreparedStatement pstmt = con.prepareStatement(sql)) { // Dışarıdan gelen 'con' kullanılır
            pstmt.setInt(1, itemId);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    return mapRowToMenuItem(rs);
                }
            }
        }
        return null;
    }

    public boolean updateMenuItemStock(Connection con, int itemId, int newStock) throws SQLException {
        // Bu metot da bir önceki mesajda doğru şekilde verilmişti, OrderDAO için kullanılıyor.
        String sql = "UPDATE " + Config.GROUP_PREFIX + "MenuItem SET stock = ? WHERE item_id = ?";
        try (PreparedStatement pstmt = con.prepareStatement(sql)) { // Dışarıdan gelen 'con' kullanılır
            pstmt.setInt(1, newStock);
            pstmt.setInt(2, itemId);
            return pstmt.executeUpdate() > 0;
        }
    }

    // Yardımcı metot: ResultSet satırını MenuItem nesnesine mapler
    private MenuItem mapRowToMenuItem(ResultSet rs) throws SQLException {
        return new MenuItem(
                rs.getInt("item_id"),
                rs.getString("name"),
                rs.getString("description"),
                rs.getDouble("price"),
                rs.getString("category"),
                rs.getInt("cookingTime"),
                rs.getInt("stock")
        );
    }
}