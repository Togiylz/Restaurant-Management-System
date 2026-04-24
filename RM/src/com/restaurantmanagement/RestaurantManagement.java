package com.restaurantmanagement; // Veya com.restaurantmanagement.main

import javax.swing.*;
import java.sql.Connection;
import java.sql.SQLException;

public class RestaurantManagement {
    public static void main(String[] args) {
        Connection con = null;
        try {
            con = OnlineDB.connect();
            if (con == null) {
                JOptionPane.showMessageDialog(null, "CRITICAL: Cannot connect to DB. Exiting.", "DB Error", JOptionPane.ERROR_MESSAGE);
                System.exit(1);
            }
            System.out.println("DB Connected for setup.");

            // 1. Tabloları Oluştur/Kontrol Et
            DatabaseManager.createAllTables(con);

            // 2. Varsayılan Admin/Garsonları Ekle (Eğer Yoksa)
            DatabaseManager.insertDefaultStaffIfNotExists(con);

            // 3. Varsayılan Menü Öğelerini Ekle (Eğer Yoksa)
            DatabaseManager.insertDefaultMenuIfNotExists(con);

            // --- YENİ: Örnek Rezervasyonları KOD ile Ekle ---
            DatabaseManager.insertSampleReservationsUsingDAO(con); // Yeni metodu çağır
            // ------------------------------------------------------

            System.out.println("Database setup check complete.");

        } catch (SQLException e) {
            JOptionPane.showMessageDialog(null, "CRITICAL: DB setup error: " + e.getMessage() + "\nExiting.", "DB Error", JOptionPane.ERROR_MESSAGE);
            e.printStackTrace();
            System.exit(1);
        } finally {
            if (con != null) {
                try { con.close(); } catch (SQLException e) { System.err.println("Error closing setup connection: " + e.getMessage()); }
            }
        }

        // Login Ekranını Başlat
        SwingUtilities.invokeLater(() -> {
            new LoginFrame().setVisible(true);
        });
    }
}