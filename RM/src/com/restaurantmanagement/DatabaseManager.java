package com.restaurantmanagement; // Paket adınızın bu olduğundan emin olun

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp; // ReservationDAO için gerekli olabilir
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime; // <<<--- EKSİK OLAN IMPORT
import java.util.ArrayList;
import java.util.List;

/**
 * Veritabanı şemasını (tabloları) yöneten ve başlangıç/örnek verilerini
 * ekleyen yardımcı sınıf. Tüm tablo adları Config.GROUP_PREFIX kullanır.
 */
public class DatabaseManager {

    // --- TABLO OLUŞTURMA METOTLARI ---

    /**
     * Tüm gerekli tabloları oluşturur veya var olup olmadığını kontrol eder.
     * Tablo oluşturma sırası bağımlılıklara göre önemlidir (örn: Staff önce, Order sonra).
     * @param con Aktif veritabanı bağlantısı.
     * @throws SQLException SQL hatası olursa.
     */
    public static void createAllTables(Connection con) throws SQLException {
        System.out.println("Checking/Creating tables with prefix: " + Config.GROUP_PREFIX);
        // Bağımlılığı olmayan veya az olan tablolar önce
        createStaffTable(con);
        createMenuItemTable(con);
        // Diğer tablolar
        createOrderTable(con);       // Staff'a bağlı
        createOrderItemTable(con);   // Order ve MenuItem'a bağlı
        createReservationTable(con); // Staff'a bağlı (opsiyonel)
        createExpenseTable(con);
        System.out.println("Table check/creation process complete.");
    }

    /**
     * Staff tablosunu oluşturur (IF NOT EXISTS).
     * @param con Aktif veritabanı bağlantısı.
     * @throws SQLException SQL hatası olursa.
     */
    public static void createStaffTable(Connection con) throws SQLException {
        String sql = "CREATE TABLE IF NOT EXISTS " + Config.GROUP_PREFIX + "Staff ("
                + "staff_id INT AUTO_INCREMENT PRIMARY KEY, "
                + "name VARCHAR(100) NOT NULL, "
                + "role ENUM('Manager', 'Waiter') NOT NULL, "
                + "phone VARCHAR(20) UNIQUE NOT NULL, "
                + "password VARCHAR(255) NOT NULL, "
                + "shift VARCHAR(50))";
        try (Statement st = con.createStatement()) {
            st.execute(sql);
             System.out.println("Checked/Created table: " + Config.GROUP_PREFIX + "Staff");
        } catch(SQLException e) {
             System.err.println("Error creating table " + Config.GROUP_PREFIX + "Staff: " + e.getMessage());
             throw e; // Hatayı yukarı fırlat
        }
    }

    /**
     * MenuItem tablosunu oluşturur (IF NOT EXISTS).
     * @param con Aktif veritabanı bağlantısı.
     * @throws SQLException SQL hatası olursa.
     */
    public static void createMenuItemTable(Connection con) throws SQLException {
        String sql = "CREATE TABLE IF NOT EXISTS " + Config.GROUP_PREFIX + "MenuItem ("
                + "item_id INT AUTO_INCREMENT PRIMARY KEY, "
                + "name VARCHAR(100) NOT NULL UNIQUE, "
                + "description TEXT, "
                + "price DECIMAL(10,2) NOT NULL CHECK (price >= 0), "
                + "category VARCHAR(50), "
                + "stock INT NOT NULL CHECK (stock >= 0), "
                + "cookingTime INT NOT NULL CHECK (cookingTime >= 0))";
        try (Statement st = con.createStatement()) {
            st.execute(sql);
            System.out.println("Checked/Created table: " + Config.GROUP_PREFIX + "MenuItem");
        } catch(SQLException e) {
             System.err.println("Error creating table " + Config.GROUP_PREFIX + "MenuItem: " + e.getMessage());
             throw e;
        }
    }

    /**
     * Order tablosunu oluşturur (IF NOT EXISTS). Staff tablosuna bağımlıdır.
     * @param con Aktif veritabanı bağlantısı.
     * @throws SQLException SQL hatası olursa.
     */
    public static void createOrderTable(Connection con) throws SQLException {
        String sql = "CREATE TABLE IF NOT EXISTS " + Config.GROUP_PREFIX + "Order ("
                + "order_id INT AUTO_INCREMENT PRIMARY KEY, "
                + "staff_id INT NOT NULL, "
                + "table_number INT, "
                + "order_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP, "
                + "status ENUM('Pending', 'Preparing', 'Ready', 'Completed', 'Cancelled') DEFAULT 'Pending', "
                + "total_amount DECIMAL(10,2) NOT NULL CHECK (total_amount >= 0), "
                + "FOREIGN KEY (staff_id) REFERENCES " + Config.GROUP_PREFIX + "Staff(staff_id) ON DELETE RESTRICT"
                + ")";
        try (Statement st = con.createStatement()) {
            st.execute(sql);
            System.out.println("Checked/Created table: " + Config.GROUP_PREFIX + "Order");
        } catch(SQLException e) {
             System.err.println("Error creating table " + Config.GROUP_PREFIX + "Order: " + e.getMessage());
             throw e;
        }
    }

    /**
     * OrderItem tablosunu oluşturur (IF NOT EXISTS). Order ve MenuItem tablolarına bağımlıdır.
     * @param con Aktif veritabanı bağlantısı.
     * @throws SQLException SQL hatası olursa.
     */
    public static void createOrderItemTable(Connection con) throws SQLException {
        String sql = "CREATE TABLE IF NOT EXISTS " + Config.GROUP_PREFIX + "OrderItem ("
                + "order_item_id INT AUTO_INCREMENT PRIMARY KEY, "
                + "order_id INT NOT NULL, "
                + "item_id INT NOT NULL, "
                + "quantity INT NOT NULL CHECK (quantity > 0), "
                + "price_at_order_time DECIMAL(10,2) NOT NULL CHECK (price_at_order_time >= 0), "
                + "FOREIGN KEY (order_id) REFERENCES " + Config.GROUP_PREFIX + "Order(order_id) ON DELETE CASCADE, " // Order silinirse itemlar da silinsin
                + "FOREIGN KEY (item_id) REFERENCES " + Config.GROUP_PREFIX + "MenuItem(item_id) ON DELETE RESTRICT"  // MenuItem silinemez eğer siparişte varsa
                + ")";
         try (Statement st = con.createStatement()) {
            st.execute(sql);
             System.out.println("Checked/Created table: " + Config.GROUP_PREFIX + "OrderItem");
        } catch(SQLException e) {
             System.err.println("Error creating table " + Config.GROUP_PREFIX + "OrderItem: " + e.getMessage());
             throw e;
        }
    }

    /**
     * Reservation tablosunu oluşturur (IF NOT EXISTS). Staff tablosuna bağımlıdır (opsiyonel).
     * @param con Aktif veritabanı bağlantısı.
     * @throws SQLException SQL hatası olursa.
     */
    public static void createReservationTable(Connection con) throws SQLException {
        String sql = "CREATE TABLE IF NOT EXISTS " + Config.GROUP_PREFIX + "Reservation ("
                + "reservation_id INT AUTO_INCREMENT PRIMARY KEY, "
                + "customer_name VARCHAR(100) NOT NULL, "
                + "customer_phone VARCHAR(20) NOT NULL, "
                + "table_number INT, "
                + "reservation_time DATETIME NOT NULL, "
                + "number_of_guests INT NOT NULL CHECK (number_of_guests > 0), "
                + "status ENUM('Pending', 'Confirmed', 'Cancelled', 'Completed', 'NoShow') DEFAULT 'Pending', "
                + "staff_id INT, "
                + "notes TEXT, "
                + "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP, "
                + "FOREIGN KEY (staff_id) REFERENCES " + Config.GROUP_PREFIX + "Staff(staff_id) ON DELETE SET NULL" // Personel silinirse staff_id null olsun
                + ")";
        try (Statement st = con.createStatement()) {
            st.execute(sql);
            System.out.println("Checked/Created table: " + Config.GROUP_PREFIX + "Reservation");
        } catch(SQLException e) {
             System.err.println("Error creating table " + Config.GROUP_PREFIX + "Reservation: " + e.getMessage());
             throw e;
        }
    }

    // --- VARSAYILAN/ÖRNEK VERİ EKLEME METOTLARI ---

    /**
     * Staff tablosu boşsa, varsayılan yönetici ve garsonları ekler.
     * @param con Aktif veritabanı bağlantısı.
     * @throws SQLException SQL hatası olursa.
     */
    public static void insertDefaultStaffIfNotExists(Connection con) throws SQLException {
        if (isTableEmpty(con, Config.GROUP_PREFIX + "Staff")) {
             System.out.println("Staff table is empty. Inserting default staff...");
            String insertSql = "INSERT INTO " + Config.GROUP_PREFIX + "Staff (name, role, phone, password, shift) VALUES "
                    + "('Admin User', 'Manager', 'admin', 'admin123', 'All Day'), "
                    + "('Waiter One', 'Waiter', 'waiter1', 'waiter123', 'Morning'), "
                    + "('Waiter Two', 'Waiter', 'waiter2', 'waiter123', 'Evening')";
            try (Statement st = con.createStatement()) {
                st.executeUpdate(insertSql);
                System.out.println("Default staff records inserted.");
            } catch (SQLException e) {
                 System.err.println("Error inserting default staff: " + e.getMessage());
                 throw e; // Hatayı tekrar fırlat ki ana metot bilsin
            }
        }
    }

    /**
     * MenuItem tablosu boşsa, varsayılan menü öğelerini ekler.
     * @param con Aktif veritabanı bağlantısı.
     * @throws SQLException SQL hatası olursa.
     */
    public static void insertDefaultMenuIfNotExists(Connection con) throws SQLException {
        if (isTableEmpty(con, Config.GROUP_PREFIX + "MenuItem")) {
             System.out.println("MenuItem table is empty. Inserting default menu items...");
            String insertSql = "INSERT INTO " + Config.GROUP_PREFIX + "MenuItem (name, description, price, category, stock, cookingTime) VALUES "
                    + "('Margherita Pizza', 'Classic cheese and tomato pizza', 25.00, 'Main Course', 20, 15), "
                    + "('Spaghetti Bolognese', 'Rich meat sauce with spaghetti', 30.00, 'Main Course', 15, 20), "
                    + "('Caesar Salad', 'Fresh romaine lettuce with Caesar dressing and croutons', 18.00, 'Starter', 30, 5), "
                    + "('Coca-Cola', 'Classic Coca-Cola soft drink', 5.00, 'Beverage', 50, 0)";
            try (Statement st = con.createStatement()) {
                st.executeUpdate(insertSql);
                System.out.println("Default menu items inserted.");
            } catch (SQLException e) {
                 System.err.println("Error inserting default menu items: " + e.getMessage());
                 throw e;
            }
        }
    }

    /**
     * Başlangıçta veritabanına DAO'ları kullanarak örnek rezervasyonları ekler (eğer yoksa).
     * Bu metot, tablolar oluşturulduktan ve varsayılan Staff eklendikten SONRA çağrılmalıdır.
     * @param con Aktif veritabanı bağlantısı (DAO'lar kendi bağlantısını açacağı için aslında burada gerekli değil, ama loglama için kullanılabilir).
     */
    public static void insertSampleReservationsUsingDAO(Connection con) { // con parametresi opsiyonel
        System.out.println("Attempting to insert sample reservations using DAO (if they dont exist)...");
        try {
            // Gerekli DAO'ları oluştur
            StaffDAO staffDAO = new StaffDAO();
            ReservationDAO reservationDAO = new ReservationDAO();

            // Rezervasyonu ekleyecek bir Manager ID'si bulmaya çalış (veya varsay)
            Staff managerStaff = staffDAO.authenticateStaff("admin", "admin123");
            int managerId = (managerStaff != null && managerStaff instanceof Manager) ? managerStaff.getId() : 1; // Bulamazsa ID=1 varsay

            // Eklenecek örnek rezervasyon listesi
            List<Reservation> sampleReservations = new ArrayList<>();
            LocalDate today = LocalDate.now();
            LocalDate tomorrow = today.plusDays(1);

            sampleReservations.add(new Reservation("Ali Veli ", "507-111111", 5, LocalDateTime.of(today, LocalTime.of(19, 0)), 4, "Pending", managerId, "Pencere"));
            sampleReservations.add(new Reservation("Ayşe Can ", "507-222222", 10, LocalDateTime.of(today, LocalTime.of(20, 30)), 2, "Confirmed", managerId, "Özel istek"));
            sampleReservations.add(new Reservation("Mehmet Taş ", "507-333333", null, LocalDateTime.of(tomorrow, LocalTime.of(18, 0)), 6, "Pending", managerId, "Masa Yok"));
            sampleReservations.add(new Reservation("Zeynep Su ", "507-444444", 2, LocalDateTime.of(tomorrow, LocalTime.of(21, 15)), 3, "Confirmed", managerId, " "));

            int addedCount = 0;
            for (Reservation res : sampleReservations) {
                try {
                    // Eklemeden önce var olup olmadığını basitçe kontrol et (aynı telefon, aynı saat)
                    if (!reservationDAO.reservationExists(res.getCustomerPhone(), res.getReservationTime())) {
                        if (reservationDAO.addReservation(res)) {
                            addedCount++;
                            // System.out.println("Added sample reservation for: " + res.getCustomerName());
                        } else {
                             System.err.println("DAO returned false when adding sample reservation for: " + res.getCustomerName());
                        }
                    }
                } catch (SQLException e) {
                    // UNIQUE constraint ihlali veya başka bir DB hatası olabilir
                    System.err.println("SQL Error adding sample reservation for " + res.getCustomerName() + ": " + e.getMessage());
                }
            }
            if(addedCount > 0) System.out.println("Added " + addedCount + " new sample reservations.");
             else System.out.println("No new sample reservations added (they might already exist).");

        } catch (SQLException e) { // StaffDAO.authenticateStaff hatası olabilir
            System.err.println("Error during sample reservation setup (Staff fetch?): " + e.getMessage());
            e.printStackTrace();
        } catch (Exception e) { // Beklenmedik hatalar
             System.err.println("An unexpected error occurred during sample reservation insertion: " + e.getMessage());
             e.printStackTrace();
        }
    }

    /**
     * Belirtilen tablonun boş olup olmadığını kontrol eder.
     * @param con Aktif veritabanı bağlantısı
     * @param tableName Kontrol edilecek tablo adı (prefix dahil)
     * @return Tablo boşsa true, doluysa veya hata oluşursa false.
     */
    private static boolean isTableEmpty(Connection con, String tableName) {
        // Tablo adında özel karakterler olabileceği için backtick kullanmak daha güvenli.
        // SQL injection'a karşı hala %100 koruma sağlamaz, dikkatli olunmalı.
        String sql = "SELECT 1 FROM `" + tableName + "` LIMIT 1";
        try (Statement stmt = con.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            return !rs.next(); // Kayıt yoksa (next() false ise) true döner (boştur)
        } catch (SQLException e) {
             if (e.getMessage().toLowerCase().contains("doesn't exist")) {
                 return true; // Tablo yoksa boştur.
             }
            System.err.println("Error checking if table `" + tableName + "` is empty: " + e.getMessage());
            return false; // Hata durumunda dolu varsaymak daha güvenli olabilir.
        }
    }
     /**
     * Expense tablosunu oluşturur (IF NOT EXISTS). Staff tablosuna bağımlıdır (opsiyonel).
     * @param con Aktif veritabanı bağlantısı.
     * @throws SQLException SQL hatası olursa.
     */
    public static void createExpenseTable(Connection con) throws SQLException {
        String sql = "CREATE TABLE IF NOT EXISTS " + Config.GROUP_PREFIX + "Expense ("
                + "expense_id INT AUTO_INCREMENT PRIMARY KEY, "
                + "description VARCHAR(255) NOT NULL, "           // Gider açıklaması
                + "amount DECIMAL(10,2) NOT NULL CHECK (amount >= 0), " // Tutar
                + "expense_date DATE NOT NULL, "                   // Giderin yapıldığı tarih
                + "category VARCHAR(50), "                         // Kategori (Malzeme, Fatura, Maaş vb.)
                + "staff_id INT, "                                 // Kaydeden personel (opsiyonel)
                + "notes TEXT, "                                   // Ek notlar
                + "recorded_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP, " // Kaydın oluşturulma zamanı
                + "FOREIGN KEY (staff_id) REFERENCES " + Config.GROUP_PREFIX + "Staff(staff_id) ON DELETE SET NULL"
                + ")";
        try (Statement st = con.createStatement()) {
            st.execute(sql);
            System.out.println("Checked/Created table: " + Config.GROUP_PREFIX + "Expense");
        } catch(SQLException e) {
             System.err.println("Error creating table " + Config.GROUP_PREFIX + "Expense: " + e.getMessage());
             throw e;
        }
    }
}