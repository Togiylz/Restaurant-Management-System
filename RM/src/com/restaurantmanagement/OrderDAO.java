package com.restaurantmanagement; // Paket adınızın bu olduğundan emin olun

import java.sql.*;
import java.time.LocalDate;
import java.time.LocalDateTime; // mapRowToOrderHeader için
import java.util.ArrayList;
import java.util.List;
import java.util.StringJoiner; // Dinamik IN clause için

/**
 * Order ve OrderItem tabloları için Veritabanı Erişim Nesnesi (DAO).
 * Sipariş oluşturma, getirme, durum güncelleme gibi işlemleri yönetir.
 */
public class OrderDAO {

    private MenuItemDAO menuItemDAO; // Stok işlemleri için gerekli

    public OrderDAO() {
        // MenuItemDAO'yu initialize et
        this.menuItemDAO = new MenuItemDAO();
    }

    /**
     * Yeni bir sipariş ve ona bağlı sipariş kalemlerini veritabanına ekler.
     * Bu işlem bir transaction içinde atomik olarak gerçekleştirilir.
     * Stok kontrolü yapar ve stoğu günceller.
     *
     * @param staff      Siparişi alan Staff (Waiter) nesnesi.
     * @param orderItems Siparişe ait OrderItem nesnelerinin listesi.
     * @param tableNumber Siparişin alındığı masa numarası (null olabilir).
     * @return Oluşturulan siparişin veritabanındaki ID'si.
     * @throws SQLException Stok yetersizse, bağlantı hatası olursa veya başka bir DB hatası oluşursa.
     */
    public int placeOrder(Staff staff, List<OrderItem> orderItems, Integer tableNumber) throws SQLException {
        if (orderItems == null || orderItems.isEmpty()) {
            throw new SQLException("Order cart cannot be empty.");
        }
        if (staff == null || !(staff instanceof Waiter)) {
             throw new SQLException("Invalid staff member provided for placing order.");
        }

        Connection con = null;
        int generatedOrderId = -1;
        double totalAmount = 0;

        // Önce toplam tutarı hesapla ve itemların geçerliliğini kontrol et
        for (OrderItem oi : orderItems) {
            if (oi == null || oi.getMenuItem() == null || oi.getQuantity() <= 0) {
                throw new SQLException("Invalid order item found in the cart.");
            }
            totalAmount += oi.getTotalPrice(); // OrderItem içindeki metodu kullan
        }

        try {
            con = OnlineDB.connect();
            if (con == null) throw new SQLException("Cannot connect to database to place order.");
            
            con.setAutoCommit(false); // Transaction başlat

            // --- Stok Kontrolü (Transaction Başında) ---
            // Siparişteki her ürün için güncel stoğu kontrol et
            for (OrderItem oi : orderItems) {
                 MenuItem itemInDB = menuItemDAO.getMenuItemById(con, oi.getMenuItem().getId()); // AYNI bağlantıyı kullan
                 if (itemInDB == null) {
                     throw new SQLException("Menu item '" + oi.getMenuItem().getName() + "' not found in database.");
                 }
                 if (itemInDB.getStock() < oi.getQuantity()) {
                    throw new SQLException("Not enough stock for item: '" + itemInDB.getName() +
                                           "'. Requested: " + oi.getQuantity() + ", Available: " + itemInDB.getStock());
                 }
            }

            // 1. GroupX_Order tablosuna kayıt
            String sqlOrder = "INSERT INTO " + Config.GROUP_PREFIX + "Order "
                            + "(staff_id, table_number, status, total_amount) VALUES (?, ?, ?, ?)";
            try (PreparedStatement psOrder = con.prepareStatement(sqlOrder, Statement.RETURN_GENERATED_KEYS)) {
        psOrder.setInt(1, staff.getId()); // 1. parametre: staff_id

        // ---- BURAYI KONTROL ET ----
        if (tableNumber != null && tableNumber > 0) { // tableNumber Integer olduğu için null kontrolü ve >0 kontrolü
            System.out.println("!!! DAO placeOrder - Setting table_number parameter (index 2) to: " + tableNumber);
            psOrder.setInt(2, tableNumber);     // 2. parametre: table_number
        } else {
        psOrder.setNull(2, Types.INTEGER); // Eğer null veya 0 ise DB'ye NULL yaz
        }
                psOrder.setString(3, "Pending"); // Varsayılan durum
                psOrder.setDouble(4, totalAmount); // Hesaplanan toplam tutar
                psOrder.executeUpdate();

                try (ResultSet generatedKeys = psOrder.getGeneratedKeys()) {
                    if (generatedKeys.next()) {
                        generatedOrderId = generatedKeys.getInt(1);
                    } else {
                        throw new SQLException("Creating order failed, no Order ID obtained.");
                    }
                }
            }

            // 2. GroupX_OrderItem tablosuna kayıtlar (Batch Insert)
            String sqlOrderItem = "INSERT INTO " + Config.GROUP_PREFIX + "OrderItem "
                                + "(order_id, item_id, quantity, price_at_order_time) VALUES (?, ?, ?, ?)";
            try (PreparedStatement psOrderItem = con.prepareStatement(sqlOrderItem)) {
                for (OrderItem oi : orderItems) {
                    psOrderItem.setInt(1, generatedOrderId);
                    psOrderItem.setInt(2, oi.getMenuItem().getId());
                    psOrderItem.setInt(3, oi.getQuantity());
                    psOrderItem.setDouble(4, oi.getPriceAtOrderTime()); // Sipariş anındaki fiyatı kaydet
                    psOrderItem.addBatch();
                }
                psOrderItem.executeBatch(); // Toplu eklemeyi gerçekleştir
            }

            // 3. Stok Güncelleme (Batch Update de yapılabilir ama tek tek daha anlaşılır)
            for (OrderItem oi : orderItems) {
                 // MenuItemDAO'nun Connection alan metodunu kullan
                 // Yeni stok = mevcut stok - sipariş miktarı
                 // (Stoğu tekrar okumaya gerek yok, transaction başında kontrol ettik.
                 // Ancak çok yüksek eşzamanlılık durumlarında burada tekrar kontrol etmek veya
                 // DB seviyesinde kilit mekanizması gerekebilir.)
                 // Basitleştirilmiş: UPDATE stock = stock - ? WHERE id = ? AND stock >= ?
                String sqlUpdateStock = "UPDATE " + Config.GROUP_PREFIX + "MenuItem SET stock = stock - ? WHERE item_id = ? AND stock >= ?";
                 try (PreparedStatement psUpdateStock = con.prepareStatement(sqlUpdateStock)){
                    psUpdateStock.setInt(1, oi.getQuantity());
                    psUpdateStock.setInt(2, oi.getMenuItem().getId());
                    psUpdateStock.setInt(3, oi.getQuantity()); // Stokun hala yeterli olup olmadığını kontrol et
                    int rowsAffected = psUpdateStock.executeUpdate();
                    if (rowsAffected == 0) {
                        // Bu durum, stok kontrolü yapılmasına rağmen arada başka bir işlemin stoğu bitirmesi
                        // (yarış durumu) veya item_id'nin bulunamaması durumunda oluşabilir. Transaction rollback edilmeli.
                        throw new SQLException("Stock update failed for item '" + oi.getMenuItem().getName() + "' (ID: " + oi.getMenuItem().getId() + "). Possible race condition or item not found.");
                    }
                 }
            }

            con.commit(); // Tüm işlemler başarılıysa transaction'ı onayla
            System.out.println("Order placed successfully. Order ID: " + generatedOrderId);

        } catch (SQLException e) {
            System.err.println("Transaction failed for placing order: " + e.getMessage());
            if (con != null) {
                try {
                    System.err.println("Rolling back transaction...");
                    con.rollback(); // Hata olursa tüm işlemleri geri al
                } catch (SQLException exRollback) {
                    System.err.println("Rollback failed: " + exRollback.getMessage());
                    e.addSuppressed(exRollback); // Ana hataya ekle
                }
            }
            throw e; // Hatayı yukarı fırlat
        } finally {
            if (con != null) {
                try {
                    con.setAutoCommit(true); // Bağlantıyı varsayılan duruma geri getir
                    con.close(); // Bağlantıyı kapat
                } catch (SQLException exClose) {
                    System.err.println("Error closing connection after placeOrder: " + exClose.getMessage());
                }
            }
        }
        return generatedOrderId; // Başarılı olursa sipariş ID'sini döndür
    }


    /**
     * Belirli bir garsona ait ve belirtilen durumlardaki siparişleri getirir.
     * Sadece sipariş başlık bilgilerini içerir (OrderItem listesi olmadan).
     * @param waiterId Garsonun ID'si.
     * @param statuses İstenen durumların listesi (örn: ["Pending", "Preparing"]).
     * @return Belirtilen kriterlere uyan Order nesnelerinin listesi (items olmadan).
     * @throws SQLException Veritabanı hatası olursa.
     */
    public List<Order> getOrdersByWaiterAndStatus(int waiterId, List<String> statuses) throws SQLException {
        List<Order> orders = new ArrayList<>();
        if (statuses == null || statuses.isEmpty()) {
            return orders; // Geçerli durum yoksa boş liste dön
        }

        // IN clause için dinamik placeholder (?) oluşturma
        StringJoiner statusPlaceholders = new StringJoiner(", ");
        for (int i = 0; i < statuses.size(); i++) {
            statusPlaceholders.add("?");
        }

        String sql = "SELECT order_id, staff_id, table_number, order_time, status, total_amount FROM "
                   + Config.GROUP_PREFIX + "Order WHERE staff_id = ? AND status IN ("
                   + statusPlaceholders.toString() + ") ORDER BY order_time DESC"; // En yeni siparişler üstte

        Connection con = null;
        try {
            con = OnlineDB.connect();
            if (con == null) throw new SQLException("Database connection failed.");

            try (PreparedStatement pstmt = con.prepareStatement(sql)) {
                pstmt.setInt(1, waiterId); // staff_id
                // Durumları parametre olarak ata (index 2'den başlar)
                for (int i = 0; i < statuses.size(); i++) {
                    pstmt.setString(i + 2, statuses.get(i));
                }

                try (ResultSet rs = pstmt.executeQuery()) {
                    while (rs.next()) {
                        // Sadece başlık bilgilerini içeren Order nesnesi oluştur
                        orders.add(mapRowToOrderHeader(rs));
                    }
                }
            }
        } finally {
            if (con != null) { try { con.close(); } catch (SQLException e) { e.printStackTrace(); } }
        }
        return orders;
    }

    /**
     * Belirtilen ID'ye sahip siparişin durumunu günceller.
     * @param orderId Durumu güncellenecek siparişin ID'si.
     * @param newStatus Siparişin yeni durumu ('Preparing', 'Ready', 'Completed', 'Cancelled').
     * @return Güncelleme başarılıysa true, değilse false.
     * @throws SQLException Veritabanı hatası olursa.
     */
    public boolean updateOrderStatus(int orderId, String newStatus) throws SQLException {
        // TODO: newStatus'un geçerli bir ENUM değeri olup olmadığını kontrol etmek iyi olabilir.
        String sql = "UPDATE " + Config.GROUP_PREFIX + "Order SET status = ? WHERE order_id = ?";
        Connection con = null;
        try{
            con = OnlineDB.connect();
            if (con == null) throw new SQLException("Database connection failed.");

            try (PreparedStatement pstmt = con.prepareStatement(sql)) {
                pstmt.setString(1, newStatus);
                pstmt.setInt(2, orderId);
                return pstmt.executeUpdate() > 0; // Etkilenen satır sayısı > 0 ise true
            }
        } finally {
             if (con != null) { try { con.close(); } catch (SQLException e) { e.printStackTrace(); } }
        }
    }

    // İleride gerekirse: Belirli bir siparişin tüm detaylarını (itemlar dahil) getiren metot
    /*
    public Order getOrderWithDetails(int orderId) throws SQLException {
        Order order = null;
        // 1. Order başlığını çek
        // 2. OrderItem'ları çek (ilgili MenuItem bilgilerini de JOIN ile alabilirsin)
        // 3. Order nesnesini oluşturup item listesini set et
        return order;
    }
    */

    /**
     * Yardımcı metot: ResultSet satırını sipariş başlık bilgilerini içeren
     * bir Order nesnesine dönüştürür (OrderItem listesi olmadan).
     * @param rs Maplenecek ResultSet.
     * @return Oluşturulan Order nesnesi (items=null).
     * @throws SQLException ResultSet okuma hatası olursa.
     */
    private Order mapRowToOrderHeader(ResultSet rs) throws SQLException {
        Timestamp ts = rs.getTimestamp("order_time");
        LocalDateTime orderTime = (ts != null) ? ts.toLocalDateTime() : null;
        // table_number null olabilir, getObject ile kontrol et
        Integer tableNum = rs.getObject("table_number") != null ? rs.getInt("table_number") : null;

        return new Order(
                rs.getInt("order_id"),
                rs.getInt("staff_id"),
                orderTime,
                rs.getString("status"),
                rs.getDouble("total_amount"),
                null // OrderItem listesi bu metotta doldurulmuyor
        );
    }
     /**
     * Belirtilen tarih aralığındaki 'Completed' durumundaki siparişlerin
     * toplam tutarını hesaplar.
     * @param startDate Başlangıç tarihi (dahil).
     * @param endDate Bitiş tarihi (dahil).
     * @return Belirtilen aralıktaki tamamlanmış siparişlerin toplam geliri.
     * @throws SQLException Veritabanı hatası olursa.
     */
    public double getTotalRevenueForDateRange(LocalDate startDate, LocalDate endDate) throws SQLException {
        double totalRevenue = 0.0;
        // Tarih aralığının başlangıç ve bitiş zamanlarını belirle
        LocalDateTime startDateTime = startDate.atStartOfDay(); // Günün başı 00:00:00
        LocalDateTime endDateTime = endDate.atTime(23, 59, 59); // Günün sonu 23:59:59

        // SQL Sorgusu: Belirtilen tarih aralığında ve durumu 'Completed' olan siparişlerin
        // total_amount sütunlarının toplamını al. SUM() null dönerse COALESCE ile 0 yap.
        String sql = "SELECT COALESCE(SUM(total_amount), 0.0) AS totalRevenue FROM "
                   + Config.GROUP_PREFIX + "Order "
                   + "WHERE status = ? AND order_time >= ? AND order_time <= ?";

        Connection con = null;
        try {
            con = OnlineDB.connect();
            if (con == null) throw new SQLException("Database connection failed.");

            try (PreparedStatement pstmt = con.prepareStatement(sql)) {
                pstmt.setString(1, "Completed"); // Sadece tamamlanmış siparişler
                pstmt.setTimestamp(2, Timestamp.valueOf(startDateTime));
                pstmt.setTimestamp(3, Timestamp.valueOf(endDateTime));

                try (ResultSet rs = pstmt.executeQuery()) {
                    if (rs.next()) {
                        totalRevenue = rs.getDouble("totalRevenue"); // Veya rs.getDouble(1)
                    }
                }
            }
        } finally {
            if (con != null) { try { con.close(); } catch (SQLException e) { e.printStackTrace(); } }
        }
        return totalRevenue;
    }
     /**
     * Belirtilen tarih aralığındaki 'Completed' durumundaki sipariş başlıklarını getirir.
     * @param startDate Başlangıç tarihi (dahil).
     * @param endDate Bitiş tarihi (dahil).
     * @return Belirtilen aralıktaki tamamlanmış Order nesnelerinin listesi (items olmadan).
     * @throws SQLException Veritabanı hatası olursa.
     */
    public List<Order> getCompletedOrdersForDateRange(LocalDate startDate, LocalDate endDate) throws SQLException {
        List<Order> orders = new ArrayList<>();
        LocalDateTime startDateTime = startDate.atStartOfDay();
        LocalDateTime endDateTime = endDate.atTime(23, 59, 59);

        String sql = "SELECT order_id, staff_id, table_number, order_time, status, total_amount FROM "
                   + Config.GROUP_PREFIX + "Order "
                   + "WHERE status = ? AND order_time >= ? AND order_time <= ? ORDER BY order_time ASC"; // Önce eski siparişler

        Connection con = null;
        try {
            con = OnlineDB.connect();
            if (con == null) throw new SQLException("Database connection failed.");

            try (PreparedStatement pstmt = con.prepareStatement(sql)) {
                pstmt.setString(1, "Completed"); // Sadece tamamlanmışlar
                pstmt.setTimestamp(2, Timestamp.valueOf(startDateTime));
                pstmt.setTimestamp(3, Timestamp.valueOf(endDateTime));

                try (ResultSet rs = pstmt.executeQuery()) {
                    while (rs.next()) {
                        orders.add(mapRowToOrderHeader(rs)); // Mevcut yardımcı metot kullanılır
                    }
                }
            }
        } finally {
            if (con != null) { try { con.close(); } catch (SQLException e) { e.printStackTrace(); } }
        }
        return orders;
    }
     /**
     * Belirtilen bir sipariş ID'sine ait tüm sipariş kalemlerini (OrderItem)
     * ve ilişkili menü öğesi (MenuItem) bilgilerini getirir.
     * @param orderId Detayları istenen siparişin ID'si.
     * @return OrderItem nesnelerinin listesi.
     * @throws SQLException Veritabanı hatası olursa.
     */
    public List<OrderItem> getOrderItems(int orderId) throws SQLException {
        List<OrderItem> items = new ArrayList<>();
        // OrderItem ve MenuItem tablolarını JOIN ile birleştirerek gerekli bilgileri al
        String sql = "SELECT oi.order_item_id, oi.order_id, oi.quantity, oi.price_at_order_time, "
                   + "mi.item_id, mi.name, mi.description, mi.category, mi.cookingTime, mi.stock " // MenuItem detayları
                   + "FROM " + Config.GROUP_PREFIX + "OrderItem oi "
                   + "JOIN " + Config.GROUP_PREFIX + "MenuItem mi ON oi.item_id = mi.item_id "
                   + "WHERE oi.order_id = ?";

        Connection con = null;
        try {
            con = OnlineDB.connect();
             if (con == null) throw new SQLException("Database connection failed.");

            try (PreparedStatement pstmt = con.prepareStatement(sql)) {
                pstmt.setInt(1, orderId);
                try (ResultSet rs = pstmt.executeQuery()) {
                    while (rs.next()) {
                        items.add(mapRowToOrderItemWithMenuItem(rs)); // Yeni yardımcı metot
                    }
                }
            }
        } finally {
             if (con != null) { try { con.close(); } catch (SQLException e) { e.printStackTrace(); } }
        }
        return items;
    }
     // ---- YENİ YARDIMCI METOT ----
    /**
     * ResultSet satırını, ilişkili MenuItem bilgisiyle birlikte
     * bir OrderItem nesnesine mapler.
     * @param rs Maplenecek ResultSet (JOIN sonucu).
     * @return Oluşturulan OrderItem nesnesi.
     * @throws SQLException ResultSet okuma hatası olursa.
     */
    private OrderItem mapRowToOrderItemWithMenuItem(ResultSet rs) throws SQLException {
        // Önce MenuItem nesnesini oluştur
        MenuItem menuItem = new MenuItem(
            rs.getInt("item_id"),
            rs.getString("name"),
            rs.getString("description"),
            0, // Fiyatı OrderItem'dan alacağız, buradaki önemsiz
            rs.getString("category"),
            rs.getInt("cookingTime"),
            rs.getInt("stock") // Stok bilgisi burada önemsiz olabilir ama alalım
        );

        // Sonra OrderItem nesnesini oluştur, MenuItem'ı ve diğer bilgileri ata
        OrderItem orderItem = new OrderItem(
            rs.getInt("order_item_id"),
            rs.getInt("order_id"),
            menuItem, // Oluşturulan MenuItem nesnesi
            rs.getInt("quantity"),
            rs.getDouble("price_at_order_time") // Sipariş anındaki fiyat
        );
        return orderItem;
    }
}