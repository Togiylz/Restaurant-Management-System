package com.restaurantmanagement;

import javax.swing.*;
import java.awt.event.ActionEvent;
import java.sql.SQLException;

public class LoginFrame extends JFrame {
    private JTextField txtPhone;
    private JPasswordField txtPassword;
    private StaffDAO staffDAO;
    private JButton btnLogin; // Butonu sınıf seviyesinde tanımla

    public LoginFrame() {
        this.staffDAO = new StaffDAO(); // StaffDAO nesnesini oluştur
        initComponents(); // UI bileşenlerini başlat

        setTitle("Restaurant Login");
        setSize(380, 250); // Boyutu biraz ayarladım
        setLocationRelativeTo(null); // Ekranın ortasında aç
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE); // Uygulamadan çıkış için
        setResizable(false); // Boyutlandırmayı engelle
    }

    private void initComponents() {
        JPanel panel = new JPanel();
        panel.setLayout(null); // Manuel konumlandırma için null layout (daha iyi layoutlar tercih edilebilir)
        panel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20)); // Kenar boşlukları

        JLabel lblTitle = new JLabel("STAFF LOGIN");
        lblTitle.setFont(new java.awt.Font("Arial", java.awt.Font.BOLD, 18));
        lblTitle.setHorizontalAlignment(SwingConstants.CENTER);
        lblTitle.setBounds(20, 10, 320, 30); // x, y, width, height
        panel.add(lblTitle);

        JLabel lblPhone = new JLabel("Phone / Login ID:");
        lblPhone.setBounds(40, 60, 120, 25);
        panel.add(lblPhone);

        txtPhone = new JTextField();
        txtPhone.setBounds(170, 60, 170, 25);
        panel.add(txtPhone);
        // Enter tuşuna basıldığında loginAction'ı tetikle
        txtPhone.addActionListener(this::loginAction);


        JLabel lblPassword = new JLabel("Password:");
        lblPassword.setBounds(40, 100, 120, 25);
        panel.add(lblPassword);

        txtPassword = new JPasswordField();
        txtPassword.setBounds(170, 100, 170, 25);
        panel.add(txtPassword);
        // Enter tuşuna basıldığında loginAction'ı tetikle
        txtPassword.addActionListener(this::loginAction);

        btnLogin = new JButton("Login");
        btnLogin.setFont(new java.awt.Font("Arial", java.awt.Font.BOLD, 14));
        btnLogin.setBounds(130, 150, 100, 35); // Buton boyutu ve konumu
        btnLogin.addActionListener(this::loginAction); // Metot referansı ile action listener
        panel.add(btnLogin);
        
        // Ana frame'e paneli ekle
        setContentPane(panel);
    }

    private void loginAction(ActionEvent e) {
        // Butonu geçici olarak devre dışı bırak (çoklu tıklamayı önlemek için)
        btnLogin.setEnabled(false);
        btnLogin.setText("Logging in...");

        String phone = txtPhone.getText().trim();
        String password = new String(txtPassword.getPassword()).trim();

        if (phone.isEmpty() || password.isEmpty()) {
            JOptionPane.showMessageDialog(this,
                    "Phone/Login ID and Password cannot be empty.",
                    "Login Error",
                    JOptionPane.ERROR_MESSAGE);
            resetLoginButton(); // Butonu tekrar aktif et
            return;
        }

        // Giriş işlemini ayrı bir thread'de yapmak UI'ın donmasını engeller (uzun sürebilecek DB işlemleri için)
        // Ancak bu basit login için direkt çağrı yeterli olabilir.
        // SwingWorker kullanılabilir daha karmaşık senaryolarda.
        try {
            Staff staff = staffDAO.authenticateStaff(phone, password);

            if (staff != null) {
                // Başarılı giriş
                JOptionPane.showMessageDialog(this,
                        "Welcome, " + staff.getName() + "!",
                        "Login Successful",
                        JOptionPane.INFORMATION_MESSAGE);

                if (staff instanceof Manager) {
                    // ManagerFrame'i Event Dispatch Thread'de başlat
                    SwingUtilities.invokeLater(() -> new ManagerFrame((Manager) staff).setVisible(true));
                } else if (staff instanceof Waiter) {
                    // WaiterFrame'i Event Dispatch Thread'de başlat
                    SwingUtilities.invokeLater(() -> new WaiterFrame((Waiter) staff).setVisible(true));
                } else {
                    // Bu durum oluşmamalı ama bir güvenlik önlemi
                    JOptionPane.showMessageDialog(this, "Unknown staff role detected.", "Role Error", JOptionPane.ERROR_MESSAGE);
                    resetLoginButton();
                    return;
                }
                this.dispose(); // Login ekranını kapat
            } else {
                // Başarısız giriş
                JOptionPane.showMessageDialog(this,
                        "Invalid Phone/Login ID or Password. Please try again.",
                        "Login Failed",
                        JOptionPane.ERROR_MESSAGE);
                txtPassword.setText(""); // Şifre alanını temizle
                txtPhone.requestFocus(); // Telefon alanına odaklan
                resetLoginButton();
            }
        } catch (SQLException ex) {
            // Veritabanı hatası
            JOptionPane.showMessageDialog(this,
                    "Database error during login: " + ex.getMessage() +
                    "\nPlease check your connection or contact support.",
                    "Database Error",
                    JOptionPane.ERROR_MESSAGE);
            ex.printStackTrace(); // Geliştirme sırasında konsola hatayı yazdır
            resetLoginButton();
        } catch (Exception ex) {
            // Beklenmedik diğer hatalar
             JOptionPane.showMessageDialog(this,
                    "An unexpected error occurred: " + ex.getMessage(),
                    "System Error",
                    JOptionPane.ERROR_MESSAGE);
            ex.printStackTrace();
            resetLoginButton();
        }
    }
    
    private void resetLoginButton() {
        // Butonu tekrar aktif et ve metnini düzelt
        // Bu UI güncellemesi EDT üzerinde yapılmalı
        SwingUtilities.invokeLater(() -> {
            btnLogin.setEnabled(true);
            btnLogin.setText("Login");
        });
    }

    // Ana metot (uygulamayı başlatmak için, RestaurantManagement.java'da zaten var,
    // bu yüzden bu sadece test için veya LoginFrame'i doğrudan çalıştırmak için)
    /*
    public static void main(String[] args) {
        // Look and Feel ayarı (opsiyonel, daha modern bir görünüm için)
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception e) {
            e.printStackTrace();
        }

        // Veritabanı tablolarını ve varsayılan verileri kontrol et/oluştur
        // Bu işlem RestaurantManagement.main içinde yapılmalı, burada sadece bir örnek
        Connection con = null;
        try {
            con = OnlineDB.connect();
            if (con != null) {
                DatabaseManager.createAllTables(con);
                DatabaseManager.insertDefaultStaffIfNotExists(con);
                DatabaseManager.insertDefaultMenuIfNotExists(con);
                con.close();
            } else {
                 JOptionPane.showMessageDialog(null, "Cannot connect to database. Application might not work correctly.", "DB Warning", JOptionPane.WARNING_MESSAGE);
            }
        } catch (SQLException e) {
            e.printStackTrace();
            JOptionPane.showMessageDialog(null, "Database setup error: " + e.getMessage(), "DB Error", JOptionPane.ERROR_MESSAGE);
        }


        // LoginFrame'i Event Dispatch Thread'de başlat
        SwingUtilities.invokeLater(() -> {
            new LoginFrame().setVisible(true);
        });
    }
    */
}