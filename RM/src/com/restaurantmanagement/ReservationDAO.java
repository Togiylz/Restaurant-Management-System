package com.restaurantmanagement; // Paket adınızın bu olduğundan emin olun

import java.sql.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter; // Gerekirse kullanılabilir
import java.util.ArrayList;
import java.util.List;

/**
 * Reservation tablosu için Veritabanı Erişim Nesnesi (DAO).
 * Rezervasyon ekleme, getirme, güncelleme gibi işlemleri yönetir.
 */
public class ReservationDAO {

    /**
     * Yeni bir rezervasyon kaydını veritabanına ekler.
     * @param res Eklenecek Reservation nesnesi (ID'si DB tarafından atanacak).
     * @return Ekleme başarılıysa true, değilse false.
     * @throws SQLException Veritabanı hatası olursa.
     */
    public boolean addReservation(Reservation res) throws SQLException {
        // SQL sorgusu: GroupX_Reservation tablosuna yeni kayıt ekle
        String sql = "INSERT INTO " + Config.GROUP_PREFIX + "Reservation "
                   + "(customer_name, customer_phone, table_number, reservation_time, number_of_guests, status, staff_id, notes) "
                   + "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        
        Connection con = null; // Bağlantıyı try-with-resources dışında tanımla ki finally'de kapatılabilsin
        try {
            con = OnlineDB.connect(); // Yeni bağlantı al
            if (con == null) throw new SQLException("Database connection failed.");

            try (PreparedStatement pstmt = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                // Parametreleri ayarla
                pstmt.setString(1, res.getCustomerName());
                pstmt.setString(2, res.getCustomerPhone());
                // table_number null olabilir
                if (res.getTableNumber() != null) {
                    pstmt.setInt(3, res.getTableNumber());
                } else {
                    pstmt.setNull(3, Types.INTEGER);
                }
                // LocalDateTime'ı SQL Timestamp'e çevir
                pstmt.setTimestamp(4, Timestamp.valueOf(res.getReservationTime()));
                pstmt.setInt(5, res.getNumberOfGuests());
                // Status null ise 'Pending' ata
                pstmt.setString(6, res.getStatus() != null ? res.getStatus() : "Pending"); 
                // staff_id null olabilir (eğer DB şeması izin veriyorsa)
                 if (res.getStaffId() > 0) { // Geçerli bir ID varsa
                    pstmt.setInt(7, res.getStaffId());
                 } else {
                     pstmt.setNull(7, Types.INTEGER); // Veya varsayılan bir ID atanabilir
                 }
                pstmt.setString(8, res.getNotes());

                int affectedRows = pstmt.executeUpdate(); // Sorguyu çalıştır

                // Eğer ekleme başarılıysa ve ID döndüyse, modeldeki ID'yi güncelle
                if (affectedRows > 0) {
                    try (ResultSet generatedKeys = pstmt.getGeneratedKeys()) {
                        if (generatedKeys.next()) {
                            res.setReservationId(generatedKeys.getInt(1)); // Otomatik artan ID'yi al
                        }
                    }
                    return true; // Başarılı
                }
                return false; // Ekleme başarısız (etkilenen satır yok)
            }
        } finally {
            // Bağlantıyı kapatmayı unutma
            if (con != null) {
                try { con.close(); } catch (SQLException e) { e.printStackTrace(); }
            }
        }
    }

    /**
     * Belirtilen bir tarihe ait tüm rezervasyonları getirir.
     * @param date Getirilecek rezervasyonların tarihi (LocalDate).
     * @return O tarihe ait Reservation nesnelerinin listesi. Boş olabilir.
     * @throws SQLException Veritabanı hatası olursa.
     */
    public List<Reservation> getReservationsByDate(LocalDate date) throws SQLException {
        List<Reservation> reservations = new ArrayList<>();
        // Tarihin başlangıç (00:00:00) ve bitiş (23:59:59) zamanlarını hesapla
        LocalDateTime startOfDay = date.atStartOfDay();
        LocalDateTime endOfDay = date.atTime(23, 59, 59);

        // SQL sorgusu: Belirtilen tarih aralığındaki rezervasyonları getir, zamana göre sırala
        String sql = "SELECT * FROM " + Config.GROUP_PREFIX + "Reservation "
                   + "WHERE reservation_time >= ? AND reservation_time <= ? ORDER BY reservation_time ASC";
        
        Connection con = null;
        try {
             con = OnlineDB.connect();
             if (con == null) throw new SQLException("Database connection failed.");

            try (PreparedStatement pstmt = con.prepareStatement(sql)) {
                pstmt.setTimestamp(1, Timestamp.valueOf(startOfDay));
                pstmt.setTimestamp(2, Timestamp.valueOf(endOfDay));

                try (ResultSet rs = pstmt.executeQuery()) {
                    // Sonuç kümesindeki her satır için bir Reservation nesnesi oluştur
                    while (rs.next()) {
                        reservations.add(mapRowToReservation(rs));
                    }
                }
            }
        } finally {
            if (con != null) {
                try { con.close(); } catch (SQLException e) { e.printStackTrace(); }
            }
        }
        return reservations;
    }

    /**
     * Belirtilen ID'ye sahip rezervasyonun durumunu günceller.
     * @param reservationId Durumu güncellenecek rezervasyonun ID'si.
     * @param newStatus Rezervasyonun yeni durumu ('Confirmed', 'Cancelled', 'Completed', 'NoShow').
     * @return Güncelleme başarılıysa true, değilse false.
     * @throws SQLException Veritabanı hatası olursa.
     */
    public boolean updateReservationStatus(int reservationId, String newStatus) throws SQLException {
        // SQL sorgusu: Belirtilen ID'li rezervasyonun status sütununu güncelle
        String sql = "UPDATE " + Config.GROUP_PREFIX + "Reservation SET status = ? WHERE reservation_id = ?";
        
        Connection con = null;
        try{
            con = OnlineDB.connect();
            if (con == null) throw new SQLException("Database connection failed.");

            try (PreparedStatement pstmt = con.prepareStatement(sql)) {
                pstmt.setString(1, newStatus);
                pstmt.setInt(2, reservationId);
                // executeUpdate() etkilenen satır sayısını döndürür
                return pstmt.executeUpdate() > 0; // 0'dan büyükse başarılı
            }
        } finally {
             if (con != null) {
                try { con.close(); } catch (SQLException e) { e.printStackTrace(); }
            }
        }
    }
    
    public boolean updateReservation(Reservation res) throws SQLException {
        // SQL sorgusu: Belirtilen ID'li rezervasyonun tüm ilgili alanlarını güncelle
        String sql = "UPDATE " + Config.GROUP_PREFIX + "Reservation SET "
                   + "customer_name = ?, customer_phone = ?, table_number = ?, "
                   + "reservation_time = ?, number_of_guests = ?, status = ?, "
                   + "staff_id = ?, notes = ? "
                   + "WHERE reservation_id = ?";

        Connection con = null;
        try {
            con = OnlineDB.connect();
            if (con == null) throw new SQLException("Database connection failed.");

            try (PreparedStatement pstmt = con.prepareStatement(sql)) {
                pstmt.setString(1, res.getCustomerName());
                pstmt.setString(2, res.getCustomerPhone());
                if (res.getTableNumber() != null) pstmt.setInt(3, res.getTableNumber());
                else pstmt.setNull(3, Types.INTEGER);
                pstmt.setTimestamp(4, Timestamp.valueOf(res.getReservationTime()));
                pstmt.setInt(5, res.getNumberOfGuests());
                pstmt.setString(6, res.getStatus()); // Durum da güncellenebilir
                 if (res.getStaffId() > 0) pstmt.setInt(7, res.getStaffId());
                 else pstmt.setNull(7, Types.INTEGER); // Staff ID'si 0 veya negatifse null ata
                pstmt.setString(8, res.getNotes());
                pstmt.setInt(9, res.getReservationId()); // WHERE koşulu için ID

                return pstmt.executeUpdate() > 0; // Etkilenen satır varsa başarılı
            }
        } finally {
            if (con != null) {
                try { con.close(); } catch (SQLException e) { e.printStackTrace(); }
            }
        }
    }
    /**
     * Belirtilen ID'ye sahip rezervasyonu getirir.
     * @param reservationId Getirilecek rezervasyonun ID'si.
     * @return Bulunan Reservation nesnesi, bulunamazsa null.
     * @throws SQLException Veritabanı hatası olursa.
     */
    public Reservation getReservationById(int reservationId) throws SQLException {
        // SQL sorgusu: Belirtilen ID'ye sahip rezervasyonu seç
        String sql = "SELECT * FROM " + Config.GROUP_PREFIX + "Reservation WHERE reservation_id = ?";
        
        Connection con = null;
        try{
            con = OnlineDB.connect();
             if (con == null) throw new SQLException("Database connection failed.");

            try (PreparedStatement pstmt = con.prepareStatement(sql)) {
                pstmt.setInt(1, reservationId);
                try (ResultSet rs = pstmt.executeQuery()) {
                    // Eğer sonuç varsa, ilk satırı mapleyip döndür
                    if (rs.next()) {
                        return mapRowToReservation(rs);
                    }
                }
            }
        } finally {
             if (con != null) {
                try { con.close(); } catch (SQLException e) { e.printStackTrace(); }
            }
        }
        return null; // Rezervasyon bulunamadı
    }

    /**
     * Belirtilen telefon numarası veya müşteri adına göre rezervasyonları arar.
     * (Basit LIKE araması yapar, performansı büyük tablolarda düşebilir)
     * @param searchTerm Aranan metin (müşteri adı veya telefon numarasının bir kısmı).
     * @return Eşleşen rezervasyonların listesi (zamana göre tersten sıralı, limitli).
     * @throws SQLException Veritabanı hatası olursa.
     */
    public List<Reservation> searchReservations(String searchTerm) throws SQLException {
        List<Reservation> reservations = new ArrayList<>();
        // SQL sorgusu: Müşteri adında VEYA telefon numarasında arama terimini içeren kayıtları getir
         String sql = "SELECT * FROM " + Config.GROUP_PREFIX + "Reservation "
                   + "WHERE LOWER(customer_name) LIKE LOWER(?) OR customer_phone LIKE ? "
                   + "ORDER BY reservation_time DESC LIMIT 50"; // Son 50 eşleşme
        
        Connection con = null;
        try{
            con = OnlineDB.connect();
             if (con == null) throw new SQLException("Database connection failed.");

            try (PreparedStatement pstmt = con.prepareStatement(sql)) {
                String likePattern = "%" + searchTerm + "%"; // LIKE için wildcard
                pstmt.setString(1, likePattern);
                pstmt.setString(2, likePattern); // Telefon için de aynı pattern
                 try (ResultSet rs = pstmt.executeQuery()) {
                    while (rs.next()) {
                        reservations.add(mapRowToReservation(rs));
                    }
                }
            }
        } finally {
             if (con != null) {
                try { con.close(); } catch (SQLException e) { e.printStackTrace(); }
            }
        }
        return reservations;
    }

    /**
     * Belirtilen telefon numarası ve tam tarih/saat için bir rezervasyonun
     * zaten var olup olmadığını kontrol eder (Örnek veri eklerken kullanılır).
     * @param phone Müşteri telefonu
     * @param dateTime Rezervasyon tarihi ve saati
     * @return Rezervasyon varsa true, yoksa veya hata oluşursa false.
     * @throws SQLException Veritabanı hatası olursa.
     */
    public boolean reservationExists(String phone, LocalDateTime dateTime) throws SQLException {
        String sql = "SELECT 1 FROM " + Config.GROUP_PREFIX + "Reservation "
                   + "WHERE customer_phone = ? AND reservation_time = ? LIMIT 1";
        
        Connection con = null;
        try {
            con = OnlineDB.connect();
             if (con == null) throw new SQLException("Database connection failed.");
             
            try (PreparedStatement pstmt = con.prepareStatement(sql)) {
                pstmt.setString(1, phone);
                pstmt.setTimestamp(2, Timestamp.valueOf(dateTime));
                try (ResultSet rs = pstmt.executeQuery()) {
                    return rs.next(); // Kayıt varsa (rs.next() true dönerse) true döner
                }
            }
        } finally {
             if (con != null) {
                try { con.close(); } catch (SQLException e) { e.printStackTrace(); }
            }
        }
        // Normalde buraya gelinmez, hata varsa exception fırlar.
        // Güvenlik için false döndürülebilir ama exception daha doğru bilgi verir.
    }


    /**
     * Yardımcı metot: Veritabanından okunan bir ResultSet satırını
     * bir Reservation nesnesine dönüştürür (mapler).
     * @param rs Maplenecek ResultSet.
     * @return Oluşturulan Reservation nesnesi.
     * @throws SQLException ResultSet okuma hatası olursa.
     */
    private Reservation mapRowToReservation(ResultSet rs) throws SQLException {
        // table_number null olabilir, getObject ile alıp kontrol etmek daha güvenli
        Integer tableNum = rs.getObject("table_number") != null ? rs.getInt("table_number") : null;
        // reservation_time null olmamalı ama yine de kontrol edilebilir
        Timestamp ts = rs.getTimestamp("reservation_time");
        LocalDateTime resTime = (ts != null) ? ts.toLocalDateTime() : null; // Varsa çevir, yoksa null bırak

        return new Reservation(
                rs.getInt("reservation_id"),
                rs.getString("customer_name"),
                rs.getString("customer_phone"),
                tableNum,
                resTime, // Null olabilir (DB'de NOT NULL ama güvenli kodlama)
                rs.getInt("number_of_guests"),
                rs.getString("status"),
                rs.getInt("staff_id"), // Bu da null olabilir
                rs.getString("notes")
        );
    }
}