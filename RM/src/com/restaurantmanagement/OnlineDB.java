package com.restaurantmanagement;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class OnlineDB {
    private static final String URL = "jdbc:mysql://156.67.76.7:3306/u997807830_softwareConst" +
                                      "?useSSL=false" +
                                      "&serverTimezone=UTC" +
                                      "&allowPublicKeyRetrieval=true" +
                                      "&connectTimeout=5000" +  // 5 saniye bağlantı kurma zaman aşımı
                                      "&socketTimeout=30000";   // 30 saniye sorgu zaman aşımı

    private static final String USER = "u997807830_SE204";
    private static final String PASSWORD = "SE204softwareconstruction";

    public static Connection connect() {
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
            Connection connection = DriverManager.getConnection(URL, USER, PASSWORD);
            return connection;
        } catch (ClassNotFoundException e) {
            System.err.println("MySQL JDBC Driver not found: " + e.getMessage());
            e.printStackTrace();
        } catch (SQLException e) {
            
            System.err.println("Failed to connect to database. SQLState: " + e.getSQLState() + ", ErrorCode: " + e.getErrorCode());
            System.err.println("Message: " + e.getMessage());
            
        }
        return null;
    }
}