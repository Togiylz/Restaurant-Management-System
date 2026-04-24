package com.restaurantmanagement; // Paket adınızın bu olduğundan emin olun

// Gerekli importlar
import javax.swing.*;
import javax.swing.border.TitledBorder;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.sql.SQLException;
import java.text.NumberFormat; // Para formatlama için
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Date; // JSpinner için
import java.util.List;

/**
 * Yönetici arayüzü penceresi. Menü yönetimi, rezervasyon yönetimi,
 * personel yönetimi, raporlama ve profil yönetimi işlevlerini içerir.
 * Tüm veritabanı işlemleri ilgili DAO sınıfları üzerinden yapılır.
 */
public class ManagerFrame extends JFrame {

    // --- DAO Nesneleri ---
    private Manager manager;
    private MenuItemDAO menuItemDAO;
    private StaffDAO staffDAO;
    private ReservationDAO reservationDAO;
    private OrderDAO orderDAO;
    private ExpenseDAO expenseDAO;

    // --- UI Bileşenleri ---
    private JTabbedPane tabbedPane;

    // Menü Sekmesi
    private JTable tblMenuItems;
    private DefaultTableModel menuItemsModel;
    private JTextField txtSearchMenuItem;

    // Rezervasyon Sekmesi
    private JTable tblReservations;
    private DefaultTableModel reservationsModel;
    private TableRowSorter<DefaultTableModel> reservationSorter;
    private JSpinner dateSpinnerForReservationListing;

    // Personel Sekmesi
    private JTable tblStaff;
    private DefaultTableModel staffModel;
    private TableRowSorter<DefaultTableModel> staffSorter;

    // Rapor Sekmesi
    private JSpinner dateSpinnerReportStart;
    private JSpinner dateSpinnerReportEnd;
    private JLabel lblTotalRevenueValue;
    private JLabel lblTotalExpensesValue;
    private JLabel lblNetResultValue;
    private JTable tblCompletedOrders;
    private DefaultTableModel completedOrdersModel;
    private JTable tblExpenses;
    private DefaultTableModel expensesModel;
    private JLabel lblReportTableTitle;

    // --- Para Formatı ---
    private static final NumberFormat CURRENCY_FORMAT = NumberFormat.getCurrencyInstance(new java.util.Locale("tr", "TR"));

    // --- Constructor ---
    public ManagerFrame(Manager manager) {
        if (manager == null) {
            throw new IllegalArgumentException("Manager object cannot be null for ManagerFrame.");
        }
        this.manager = manager;
        this.menuItemDAO = new MenuItemDAO();
        this.staffDAO = new StaffDAO();
        this.reservationDAO = new ReservationDAO();
        this.orderDAO = new OrderDAO();
        this.expenseDAO = new ExpenseDAO();

        initComponents();
        loadInitialData();

        setTitle("Manager Panel - Welcome, " + manager.getName());
        setSize(1150, 800);
        setMinimumSize(new Dimension(950, 650));
        setLocationRelativeTo(null);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
    }

    // --- Arayüz Kurulumu ---

    private void initComponents() {
        tabbedPane = new JTabbedPane();

        // Sekmeleri oluştur ve ekle
        tabbedPane.addTab("Menu Management", null, createMenuManagementPanel(),
                "Manage menu items, prices, and stock");
        tabbedPane.addTab("Reservations", null, createReservationPanel(),
                "Manage customer reservations");
        tabbedPane.addTab("Staff Management", null, createStaffManagementPanel(),
                "Manage staff accounts");
        tabbedPane.addTab("Reports", null, createReportsPanel(),
                "View financial summaries and record expenses");
        tabbedPane.addTab("My Profile", null, createProfilePanel(),
                "Manage your account details");

        add(tabbedPane, BorderLayout.CENTER);
        createMenuBar();
    }

    private void createMenuBar() {
        JMenuBar menuBar = new JMenuBar();
        JMenu fileMenu = new JMenu("File");

        JMenuItem logoutItem = new JMenuItem("Logout");
        logoutItem.setAccelerator(KeyStroke.getKeyStroke(
                java.awt.event.KeyEvent.VK_L, java.awt.event.InputEvent.CTRL_DOWN_MASK));
        logoutItem.addActionListener(this::logoutAction);
        fileMenu.add(logoutItem);

        fileMenu.addSeparator();

        JMenuItem exitItem = new JMenuItem("Exit Application");
        exitItem.setAccelerator(KeyStroke.getKeyStroke(
                java.awt.event.KeyEvent.VK_Q, java.awt.event.InputEvent.CTRL_DOWN_MASK));
        exitItem.addActionListener(e -> System.exit(0));
        fileMenu.add(exitItem);

        menuBar.add(fileMenu);
        setJMenuBar(menuBar);
    }

    private void loadInitialData() {
        loadAllMenuItems();
        listTodaysReservations();
        loadStaffList();
        generateReportAction(null); // Başlangıç raporunu göster
    }

    // --- MENÜ YÖNETİMİ PANELİ VE METOTLARI ---
    private JPanel createMenuManagementPanel() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        // Üst Panel: Arama
        JPanel topPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        topPanel.add(new JLabel("Search by Name:"));
        txtSearchMenuItem = new JTextField(20);
        topPanel.add(txtSearchMenuItem);
        JButton btnSearch = new JButton("Search");
        btnSearch.addActionListener(e -> searchMenuItemsAction());
        topPanel.add(btnSearch);
        JButton btnRefreshMenu = new JButton("Show All / Refresh");
        btnRefreshMenu.addActionListener(e -> {
            txtSearchMenuItem.setText("");
            loadAllMenuItems();
        });
        topPanel.add(btnRefreshMenu);
        panel.add(topPanel, BorderLayout.NORTH);

        // Orta Panel: Tablo
        menuItemsModel = new DefaultTableModel(
                new String[]{"ID", "Name", "Category", "Price", "Stock", "Cook Time", "Description"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        tblMenuItems = new JTable(menuItemsModel);
        tblMenuItems.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        setupTableColumnWidths(tblMenuItems);
        JScrollPane scrollPane = new JScrollPane(tblMenuItems,
                JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED, JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED);
        panel.add(scrollPane, BorderLayout.CENTER);

        // Alt Panel: Butonlar
        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 5));
        JButton btnAddItem = new JButton("Add New Item");
        btnAddItem.addActionListener(e -> openMenuItemDialog(null));
        buttonPanel.add(btnAddItem);
        JButton btnEditItem = new JButton("Edit Selected");
        btnEditItem.addActionListener(e -> {
            MenuItem selected = getSelectedMenuItemFromTable();
            if (selected != null) openMenuItemDialog(selected);
        });
        buttonPanel.add(btnEditItem);
        JButton btnDeleteItem = new JButton("Delete Selected");
        btnDeleteItem.addActionListener(e -> deleteMenuItemAction());
        buttonPanel.add(btnDeleteItem);
        JButton btnUpdateStock = new JButton("Quick Update Stock");
        btnUpdateStock.addActionListener(e -> quickUpdateStockAction());
        buttonPanel.add(btnUpdateStock);
        panel.add(buttonPanel, BorderLayout.SOUTH);
        return panel;
    }
    private void setupTableColumnWidths(JTable table) { try{ if (table == tblMenuItems) { table.getColumnModel().getColumn(0).setMaxWidth(50); table.getColumnModel().getColumn(1).setPreferredWidth(180); table.getColumnModel().getColumn(2).setPreferredWidth(100); table.getColumnModel().getColumn(3).setPreferredWidth(70); table.getColumnModel().getColumn(4).setPreferredWidth(60); table.getColumnModel().getColumn(5).setPreferredWidth(80); table.getColumnModel().getColumn(6).setPreferredWidth(250); table.setAutoResizeMode(JTable.AUTO_RESIZE_OFF); } else if (table == tblReservations) { table.getColumnModel().getColumn(0).setMaxWidth(50); table.getColumnModel().getColumn(1).setPreferredWidth(60); table.getColumnModel().getColumn(2).setPreferredWidth(150); table.getColumnModel().getColumn(3).setPreferredWidth(100); table.getColumnModel().getColumn(4).setPreferredWidth(50); table.getColumnModel().getColumn(5).setPreferredWidth(50); table.getColumnModel().getColumn(6).setPreferredWidth(80); table.getColumnModel().getColumn(7).setPreferredWidth(200); table.setAutoResizeMode(JTable.AUTO_RESIZE_OFF); } else if (table == tblStaff) { table.getColumnModel().getColumn(0).setMaxWidth(50); table.getColumnModel().getColumn(1).setPreferredWidth(150); table.getColumnModel().getColumn(2).setPreferredWidth(80); table.getColumnModel().getColumn(3).setPreferredWidth(120); table.getColumnModel().getColumn(4).setPreferredWidth(100); } else if (table == tblCompletedOrders) { table.getColumnModel().getColumn(0).setMaxWidth(80); table.getColumnModel().getColumn(1).setPreferredWidth(250); table.getColumnModel().getColumn(2).setPreferredWidth(80); table.getColumnModel().getColumn(3).setPreferredWidth(100); table.getColumnModel().getColumn(4).setPreferredWidth(100); } else if (table == tblExpenses) { table.getColumnModel().getColumn(0).setMaxWidth(50); table.getColumnModel().getColumn(1).setPreferredWidth(90); table.getColumnModel().getColumn(2).setPreferredWidth(250); table.getColumnModel().getColumn(3).setPreferredWidth(100); table.getColumnModel().getColumn(4).setPreferredWidth(90); } } catch(Exception e) { System.err.println("Error setting column widths: " + e.getMessage()); } }
    private void loadAllMenuItems() { try { List<MenuItem> items = menuItemDAO.getAllMenuItems(); populateMenuItemTable(items); } catch (SQLException e) { showError("Error loading menu items: " + e.getMessage()); e.printStackTrace(); } }
    private void searchMenuItemsAction() { String searchTerm = txtSearchMenuItem.getText().trim(); if (searchTerm.isEmpty()) { loadAllMenuItems(); return; } try { List<MenuItem> items = menuItemDAO.searchMenuItemsByName(searchTerm); populateMenuItemTable(items); if (items.isEmpty()) showMessage("No menu items found matching '" + searchTerm + "'."); } catch (SQLException e) { showError("Error searching menu items: " + e.getMessage()); e.printStackTrace(); } }
    private void populateMenuItemTable(List<MenuItem> items) { menuItemsModel.setRowCount(0); if (items != null) { for (MenuItem item : items) { menuItemsModel.addRow(new Object[]{ item.getId(), item.getName(), item.getCategory(), CURRENCY_FORMAT.format(item.getPrice()), item.getStock(), item.getCookingTime(), item.getDescription() }); } } }
    private MenuItem getSelectedMenuItemFromTable() { int viewRow = tblMenuItems.getSelectedRow(); if (viewRow < 0) { showWarning("Please select a menu item from the table."); return null; } int modelRow = tblMenuItems.convertRowIndexToModel(viewRow); int itemId = (int) menuItemsModel.getValueAt(modelRow, 0); try { MenuItem item = menuItemDAO.getMenuItemById(itemId); if(item == null) showError("Selected menu item (ID: " + itemId + ") not found in DB."); return item; } catch (SQLException e) { showError("Error fetching item details: " + e.getMessage()); e.printStackTrace(); return null; } }
    private void openMenuItemDialog(MenuItem itemToEdit) { String dialogTitle = (itemToEdit == null) ? "Add New Menu Item" : "Edit Menu Item (ID: " + itemToEdit.getId() + ")"; JTextField nameField = new JTextField(25); JTextArea descArea = new JTextArea(3, 25); descArea.setLineWrap(true); descArea.setWrapStyleWord(true); JScrollPane descScrollPane = new JScrollPane(descArea); JTextField priceField = new JTextField(10); JTextField categoryField = new JTextField(15); JTextField cookTimeField = new JTextField(5); JTextField stockField = new JTextField(5); if (itemToEdit != null) { nameField.setText(itemToEdit.getName()); descArea.setText(itemToEdit.getDescription()); priceField.setText(String.valueOf(itemToEdit.getPrice())); categoryField.setText(itemToEdit.getCategory()); cookTimeField.setText(String.valueOf(itemToEdit.getCookingTime())); stockField.setText(String.valueOf(itemToEdit.getStock())); } JPanel formPanel = new JPanel(new GridBagLayout()); GridBagConstraints gbc = new GridBagConstraints(); gbc.gridx = 0; gbc.gridy = 0; gbc.anchor = GridBagConstraints.WEST; gbc.insets = new Insets(5,5,5,5); formPanel.add(new JLabel("Name*:"), gbc); gbc.gridx = 1; gbc.fill = GridBagConstraints.HORIZONTAL; gbc.weightx = 1.0; formPanel.add(nameField, gbc); gbc.gridx = 0; gbc.gridy++; gbc.fill = GridBagConstraints.NONE; gbc.weightx = 0; formPanel.add(new JLabel("Description:"), gbc); gbc.gridx = 1; gbc.fill = GridBagConstraints.BOTH; gbc.weightx = 1.0; gbc.weighty = 1.0; formPanel.add(descScrollPane, gbc); gbc.gridx = 0; gbc.gridy++; gbc.fill = GridBagConstraints.NONE; gbc.weightx = 0; gbc.weighty = 0; formPanel.add(new JLabel("Price ("+CURRENCY_FORMAT.getCurrency().getSymbol()+")*:"), gbc); gbc.gridx = 1; gbc.fill = GridBagConstraints.HORIZONTAL; gbc.weightx = 1.0; formPanel.add(priceField, gbc); gbc.gridx = 0; gbc.gridy++; gbc.fill = GridBagConstraints.NONE; gbc.weightx = 0; formPanel.add(new JLabel("Category*:"), gbc); gbc.gridx = 1; gbc.fill = GridBagConstraints.HORIZONTAL; gbc.weightx = 1.0; formPanel.add(categoryField, gbc); gbc.gridx = 0; gbc.gridy++; gbc.fill = GridBagConstraints.NONE; gbc.weightx = 0; formPanel.add(new JLabel("Cook Time (min)*:"), gbc); gbc.gridx = 1; gbc.fill = GridBagConstraints.HORIZONTAL; gbc.weightx = 1.0; formPanel.add(cookTimeField, gbc); gbc.gridx = 0; gbc.gridy++; gbc.fill = GridBagConstraints.NONE; gbc.weightx = 0; formPanel.add(new JLabel("Stock*:"), gbc); gbc.gridx = 1; gbc.fill = GridBagConstraints.HORIZONTAL; gbc.weightx = 1.0; formPanel.add(stockField, gbc); int result = JOptionPane.showConfirmDialog(this, formPanel, dialogTitle, JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE); if (result == JOptionPane.OK_OPTION) { try { String name = nameField.getText().trim(); String desc = descArea.getText().trim(); String category = categoryField.getText().trim(); if (name.isEmpty() || category.isEmpty() || priceField.getText().trim().isEmpty() || cookTimeField.getText().trim().isEmpty() || stockField.getText().trim().isEmpty()) { showWarning("Fields marked with * are required."); return; } double price = Double.parseDouble(priceField.getText().replace(",",".")); int cookTime = Integer.parseInt(cookTimeField.getText()); int stock = Integer.parseInt(stockField.getText()); if (price < 0 || cookTime < 0 || stock < 0) { showWarning("Price, Cook Time, and Stock must be non-negative."); return; } MenuItem menuItem; boolean success; if (itemToEdit == null) { menuItem = new MenuItem(0, name, desc, price, category, cookTime, stock); success = menuItemDAO.addMenuItem(menuItem); } else { itemToEdit.setName(name); itemToEdit.setDescription(desc); itemToEdit.setPrice(price); itemToEdit.setCategory(category); itemToEdit.setCookingTime(cookTime); itemToEdit.setStock(stock); success = menuItemDAO.updateMenuItem(itemToEdit); } if (success) { showMessage("Menu item " + (itemToEdit == null ? "added" : "updated") + " successfully."); loadAllMenuItems(); } else { showError("Failed to " + (itemToEdit == null ? "add" : "update") + " menu item."); } } catch (NumberFormatException nfe) { showWarning("Invalid number for Price, Cook Time, or Stock."); } catch (SQLException ex) { showError("Database error: " + ex.getMessage()); ex.printStackTrace(); } } }
    private void deleteMenuItemAction() { MenuItem selected = getSelectedMenuItemFromTable(); if (selected == null) return; int confirm = JOptionPane.showConfirmDialog(this, "Delete '" + selected.getName() + "' (ID: " + selected.getId() + ")?", "Confirm Deletion", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE); if (confirm == JOptionPane.YES_OPTION) { try { if (menuItemDAO.deleteMenuItem(selected.getId())) { showMessage("Menu item deleted."); loadAllMenuItems(); } else { showError("Failed to delete. Item might be already deleted."); } } catch (SQLException ex) { if (ex.getSQLState() != null && ex.getSQLState().startsWith("23")) { showError("Cannot delete '" + selected.getName() + "'. It is in use in existing orders."); } else { showError("Error deleting item: " + ex.getMessage()); } ex.printStackTrace(); } } }
    private void quickUpdateStockAction() { MenuItem selected = getSelectedMenuItemFromTable(); if (selected == null) return; String newStockStr = JOptionPane.showInputDialog(this, "Enter new stock for '" + selected.getName() + "':", selected.getStock()); if (newStockStr == null) return; try { int newStock = Integer.parseInt(newStockStr); if (newStock < 0) { showWarning("Stock cannot be negative."); return; } if (menuItemDAO.updateMenuItemStock(selected.getId(), newStock)) { showMessage("Stock for '" + selected.getName() + "' updated to " + newStock + "."); loadAllMenuItems(); } else { showError("Failed to update stock for '" + selected.getName() + "'."); } } catch (NumberFormatException e) { showWarning("Invalid stock value. Enter a whole number."); } catch (SQLException e) { showError("Database error updating stock: " + e.getMessage()); e.printStackTrace(); } }

    // --- REZERVASYON YÖNETİMİ PANELİ VE METOTLARI ---
    private JPanel createReservationPanel() { JPanel panel = new JPanel(new BorderLayout(10, 10)); panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10)); JPanel topControlPanel = new JPanel(new FlowLayout(FlowLayout.LEFT)); topControlPanel.add(new JLabel("Select Date:")); SpinnerDateModel dateModel = new SpinnerDateModel(new Date(), null, null, java.util.Calendar.DAY_OF_MONTH); dateSpinnerForReservationListing = new JSpinner(dateModel); JSpinner.DateEditor dateEditor = new JSpinner.DateEditor(dateSpinnerForReservationListing, "yyyy-MM-dd"); dateSpinnerForReservationListing.setEditor(dateEditor); dateSpinnerForReservationListing.setPreferredSize(new Dimension(120, dateSpinnerForReservationListing.getPreferredSize().height)); topControlPanel.add(dateSpinnerForReservationListing); JButton btnListReservations = new JButton("List Reservations for Date"); btnListReservations.addActionListener(e -> listReservationsAction()); topControlPanel.add(btnListReservations); panel.add(topControlPanel, BorderLayout.NORTH); reservationsModel = new DefaultTableModel(new String[]{"ID", "Time", "Customer", "Phone", "Guests", "Table", "Status", "Notes"}, 0) { @Override public boolean isCellEditable(int r, int c) { return false; } }; tblReservations = new JTable(reservationsModel); tblReservations.setSelectionMode(ListSelectionModel.SINGLE_SELECTION); reservationSorter = new TableRowSorter<>(reservationsModel); tblReservations.setRowSorter(reservationSorter); setupTableColumnWidths(tblReservations); JScrollPane scrollPane = new JScrollPane(tblReservations, JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED, JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED); panel.add(scrollPane, BorderLayout.CENTER); JPanel bottomButtonPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 5)); JButton btnNewReservation = new JButton("Create New Reservation"); btnNewReservation.addActionListener(e -> openReservationDialog(null)); bottomButtonPanel.add(btnNewReservation); JButton btnEditReservation = new JButton("Edit Selected Reservation"); btnEditReservation.addActionListener(this::editSelectedReservationAction); bottomButtonPanel.add(btnEditReservation); JButton btnConfirmReservation = new JButton("Confirm Selected"); btnConfirmReservation.addActionListener(e -> updateSelectedReservationStatus("Confirmed")); bottomButtonPanel.add(btnConfirmReservation); JButton btnCancelReservation = new JButton("Cancel Selected"); btnCancelReservation.addActionListener(e -> updateSelectedReservationStatus("Cancelled")); bottomButtonPanel.add(btnCancelReservation); JButton btnSetNoShow = new JButton("Set No-Show"); btnSetNoShow.addActionListener(e -> updateSelectedReservationStatus("NoShow")); bottomButtonPanel.add(btnSetNoShow); panel.add(bottomButtonPanel, BorderLayout.SOUTH); return panel; }
    private void listTodaysReservations() { SwingUtilities.invokeLater(() -> { dateSpinnerForReservationListing.setValue(new Date()); listReservationsAction(); }); }
    private void listReservationsAction() { java.util.Date selectedDateUtil = (java.util.Date) dateSpinnerForReservationListing.getValue(); LocalDate selectedDate = selectedDateUtil.toInstant().atZone(ZoneId.systemDefault()).toLocalDate(); if (reservationSorter != null) { reservationSorter.setRowFilter(null); } loadReservationsFromDB(selectedDate); }
    private void loadReservationsFromDB(LocalDate date) { try { List<Reservation> reservations = reservationDAO.getReservationsByDate(date); reservationsModel.setRowCount(0); DateTimeFormatter timeFormatter = DateTimeFormatter.ofPattern("HH:mm"); DateTimeFormatter dateFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd"); boolean reservationsFound = false; if (reservations != null) { for (Reservation res : reservations) { reservationsModel.addRow(new Object[]{ res.getReservationId(), res.getReservationTime().format(timeFormatter), res.getCustomerName(), res.getCustomerPhone(), res.getNumberOfGuests(), res.getTableNumber() != null ? res.getTableNumber().toString() : "Any", res.getStatus(), res.getNotes() }); reservationsFound = true; } } if (!reservationsFound) { showMessage("No reservations found in DB for " + date.format(dateFormatter) + "."); } } catch (SQLException e) { showError("Error loading reservations from DB: " + e.getMessage()); e.printStackTrace(); } }
    private Reservation getSelectedReservationFromTable() { int viewRow = tblReservations.getSelectedRow(); if (viewRow < 0) { showWarning("Please select a reservation."); return null; } int modelRow = tblReservations.convertRowIndexToModel(viewRow); int reservationId = (int) reservationsModel.getValueAt(modelRow, 0); try { Reservation selectedRes = reservationDAO.getReservationById(reservationId); if(selectedRes == null){ showError("Selected reservation (ID: " + reservationId +") not found in DB."); return null; } return selectedRes; } catch (SQLException e) { showError("Error fetching details for reservation ID " + reservationId + ": " + e.getMessage()); e.printStackTrace(); return null; } }
    private void updateSelectedReservationStatus(String newStatus) { Reservation selected = getSelectedReservationFromTable(); if (selected == null) return; if (selected.getStatus().equalsIgnoreCase(newStatus)) { showMessage("Reservation (ID: " + selected.getReservationId() + ") is already " + newStatus + "."); return; } int confirm = JOptionPane.showConfirmDialog(this, "Change status of reservation for " + selected.getCustomerName() + " (ID: " + selected.getReservationId() + ") to '" + newStatus + "'?", "Confirm Status Change", JOptionPane.YES_NO_OPTION); if (confirm == JOptionPane.YES_OPTION) { try { if (reservationDAO.updateReservationStatus(selected.getReservationId(), newStatus)) { showMessage("Reservation status updated successfully."); listReservationsAction(); } else { showError("Failed to update status in DB."); } } catch (SQLException e) { showError("DB error updating status: " + e.getMessage()); e.printStackTrace(); } } }
    private void editSelectedReservationAction(ActionEvent e) { Reservation selectedReservation = getSelectedReservationFromTable(); if (selectedReservation != null) { openReservationDialog(selectedReservation); } }
    private void openReservationDialog(Reservation resToEdit) { String dialogTitle = (resToEdit == null) ? "Create New Reservation" : "Edit Reservation (ID: " + resToEdit.getReservationId() + ")"; JTextField customerNameField = new JTextField(20); JTextField customerPhoneField = new JTextField(15); JSpinner guestsSpinner = new JSpinner(new SpinnerNumberModel(2, 1, 20, 1)); JTextField dateField = new JTextField(10); JTextField timeField = new JTextField(5); DateTimeFormatter dateFormatter = DateTimeFormatter.ISO_LOCAL_DATE; DateTimeFormatter timeFormatter = DateTimeFormatter.ofPattern("HH:mm"); JSpinner tableNumberSpinner = new JSpinner(new SpinnerNumberModel(0, 0, 50, 1)); JTextArea notesArea = new JTextArea(3, 20); notesArea.setLineWrap(true); notesArea.setWrapStyleWord(true); JLabel statusLabel = new JLabel("Pending"); statusLabel.setFont(statusLabel.getFont().deriveFont(Font.ITALIC)); if (resToEdit != null) { customerNameField.setText(resToEdit.getCustomerName()); customerPhoneField.setText(resToEdit.getCustomerPhone()); guestsSpinner.setValue(resToEdit.getNumberOfGuests()); if (resToEdit.getReservationTime() != null) { dateField.setText(resToEdit.getReservationTime().format(dateFormatter)); timeField.setText(resToEdit.getReservationTime().format(timeFormatter)); } else { dateField.setText(LocalDate.now().format(dateFormatter)); timeField.setText(LocalTime.now().format(timeFormatter)); } tableNumberSpinner.setValue(resToEdit.getTableNumber() != null ? resToEdit.getTableNumber() : 0); notesArea.setText(resToEdit.getNotes()); statusLabel.setText(resToEdit.getStatus()); } else { dateField.setText(LocalDate.now().format(dateFormatter)); timeField.setText(LocalTime.now().plusHours(1).format(timeFormatter)); } JPanel panel = new JPanel(new GridBagLayout()); GridBagConstraints gbc = new GridBagConstraints(); gbc.insets = new Insets(5,5,5,5); gbc.anchor = GridBagConstraints.WEST; int y = 0; gbc.gridx = 0; gbc.gridy = y; panel.add(new JLabel("Customer Name*:"), gbc); gbc.gridx = 1; gbc.fill = GridBagConstraints.HORIZONTAL; panel.add(customerNameField, gbc); gbc.gridx = 0; gbc.gridy = ++y; gbc.fill = GridBagConstraints.NONE; panel.add(new JLabel("Customer Phone*:"), gbc); gbc.gridx = 1; gbc.fill = GridBagConstraints.HORIZONTAL; panel.add(customerPhoneField, gbc); gbc.gridx = 0; gbc.gridy = ++y; gbc.fill = GridBagConstraints.NONE; panel.add(new JLabel("Number of Guests*:"), gbc); gbc.gridx = 1; gbc.fill = GridBagConstraints.HORIZONTAL; panel.add(guestsSpinner, gbc); gbc.gridx = 0; gbc.gridy = ++y; gbc.fill = GridBagConstraints.NONE; panel.add(new JLabel("Date (YYYY-MM-DD)*:"), gbc); gbc.gridx = 1; gbc.fill = GridBagConstraints.HORIZONTAL; panel.add(dateField, gbc); gbc.gridx = 0; gbc.gridy = ++y; gbc.fill = GridBagConstraints.NONE; panel.add(new JLabel("Time (HH:MM)*:"), gbc); gbc.gridx = 1; gbc.fill = GridBagConstraints.HORIZONTAL; panel.add(timeField, gbc); gbc.gridx = 0; gbc.gridy = ++y; gbc.fill = GridBagConstraints.NONE; panel.add(new JLabel("Assign Table (0=Any):"), gbc); gbc.gridx = 1; gbc.fill = GridBagConstraints.HORIZONTAL; panel.add(tableNumberSpinner, gbc); gbc.gridx = 0; gbc.gridy = ++y; gbc.fill = GridBagConstraints.NONE; panel.add(new JLabel("Notes:"), gbc); gbc.gridx = 1; gbc.fill = GridBagConstraints.BOTH; gbc.weighty=0.5; panel.add(new JScrollPane(notesArea), gbc); if (resToEdit != null) { gbc.gridx = 0; gbc.gridy = ++y; gbc.fill = GridBagConstraints.NONE; gbc.weighty=0; panel.add(new JLabel("Current Status:"), gbc); gbc.gridx = 1; gbc.fill = GridBagConstraints.HORIZONTAL; panel.add(statusLabel, gbc); } int result = JOptionPane.showConfirmDialog(this, panel, dialogTitle, JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE); if (result == JOptionPane.OK_OPTION) { try { String custName = customerNameField.getText().trim(); String custPhone = customerPhoneField.getText().trim(); if (custName.isEmpty() || custPhone.isEmpty() || dateField.getText().trim().isEmpty() || timeField.getText().trim().isEmpty()) { showWarning("Required fields (*) missing."); return; } int numGuests = (Integer) guestsSpinner.getValue(); LocalDate resDate = LocalDate.parse(dateField.getText().trim(), dateFormatter); LocalTime resTime = LocalTime.parse(timeField.getText().trim(), timeFormatter); LocalDateTime reservationDateTime = LocalDateTime.of(resDate, resTime); if (resToEdit == null && reservationDateTime.isBefore(LocalDateTime.now().minusMinutes(5))) { showWarning("Cannot create reservation for a past date/time."); return; } else if (resToEdit != null && reservationDateTime.isBefore(LocalDateTime.now().minusMinutes(5)) && !resToEdit.getReservationTime().equals(reservationDateTime)) { showWarning("Cannot change reservation time to the past."); return; } Integer tableNum = (Integer) tableNumberSpinner.getValue(); if (tableNum == 0) tableNum = null; String notes = notesArea.getText().trim(); boolean success; if (resToEdit == null) { Reservation newRes = new Reservation(custName, custPhone, tableNum, reservationDateTime, numGuests, "Pending", manager.getId(), notes); success = reservationDAO.addReservation(newRes); if(success) showMessage("Reservation created successfully (ID: " + newRes.getReservationId() + ")."); } else { resToEdit.setCustomerName(custName); resToEdit.setCustomerPhone(custPhone); resToEdit.setTableNumber(tableNum); resToEdit.setReservationTime(reservationDateTime); resToEdit.setNumberOfGuests(numGuests); resToEdit.setNotes(notes); success = reservationDAO.updateReservation(resToEdit); if(success) showMessage("Reservation (ID: " + resToEdit.getReservationId() + ") updated successfully."); } if (success) { listReservationsAction(); } else { showError("Failed to " + (resToEdit == null ? "create" : "update") + " reservation in database."); } } catch (DateTimeParseException dtpe) { showWarning("Invalid date (YYYY-MM-DD) or time (HH:MM) format."); } catch (NumberFormatException nfe) { showWarning("Invalid number format for Guests or Table No."); } catch (SQLException ex) { showError("Database error: " + ex.getMessage()); ex.printStackTrace(); } } }

    // --- PERSONEL YÖNETİMİ PANELİ VE METOTLARI ---
    private JPanel createStaffManagementPanel() { JPanel panel = new JPanel(new BorderLayout(10, 10)); panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10)); staffModel = new DefaultTableModel( new String[]{"ID", "Name", "Role", "Phone", "Shift"}, 0) { @Override public boolean isCellEditable(int r, int c) { return false; } }; tblStaff = new JTable(staffModel); tblStaff.setSelectionMode(ListSelectionModel.SINGLE_SELECTION); staffSorter = new TableRowSorter<>(staffModel); tblStaff.setRowSorter(staffSorter); setupTableColumnWidths(tblStaff); JScrollPane scrollPane = new JScrollPane(tblStaff); panel.add(scrollPane, BorderLayout.CENTER); JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 5)); JButton btnAddStaff = new JButton("Add New Staff"); btnAddStaff.addActionListener(e -> openStaffDialog(null)); buttonPanel.add(btnAddStaff); JButton btnEditStaff = new JButton("Edit Selected Staff"); btnEditStaff.addActionListener(this::editSelectedStaffAction); buttonPanel.add(btnEditStaff); JButton btnDeleteStaff = new JButton("Delete Selected Staff"); btnDeleteStaff.addActionListener(this::deleteSelectedStaffAction); buttonPanel.add(btnDeleteStaff); JButton btnRefreshStaff = new JButton("Refresh List"); btnRefreshStaff.addActionListener(e -> loadStaffList()); buttonPanel.add(btnRefreshStaff); panel.add(buttonPanel, BorderLayout.SOUTH); return panel; }
    private void loadStaffList() { try { List<Staff> staffList = staffDAO.getAllStaff(); staffModel.setRowCount(0); if (staffList != null) { for (Staff staff : staffList) { if (staff == null) continue; String shift = (staff instanceof Waiter) ? ((Waiter) staff).getShift() : "-"; staffModel.addRow(new Object[]{ staff.getId(), staff.getName(), staff.getRole(), staff.getPhone(), shift }); } } } catch (SQLException e) { showError("Error loading staff list: " + e.getMessage()); e.printStackTrace(); } }
    private Staff getSelectedStaffFromTable() { int viewRow = tblStaff.getSelectedRow(); if (viewRow < 0) { showWarning("Please select a staff member."); return null; } int modelRow = tblStaff.convertRowIndexToModel(viewRow); int staffId = (int) staffModel.getValueAt(modelRow, 0); try { Staff staff = staffDAO.getStaffById(staffId); if (staff == null) { showError("Selected staff (ID: " + staffId + ") not found. Refreshing list."); loadStaffList(); } return staff; } catch (SQLException e) { showError("Error fetching staff details ID " + staffId + ": " + e.getMessage()); e.printStackTrace(); return null; } }
    private void editSelectedStaffAction(ActionEvent e) { Staff selectedStaff = getSelectedStaffFromTable(); if (selectedStaff != null) { if (selectedStaff.getId() == this.manager.getId()) { showWarning("Use 'My Profile' tab."); return; } openStaffDialog(selectedStaff); } }
    private void deleteSelectedStaffAction(ActionEvent e) { Staff selectedStaff = getSelectedStaffFromTable(); if (selectedStaff == null) return; if (selectedStaff.getId() == this.manager.getId()) { showWarning("Cannot delete yourself."); return; } int confirm = JOptionPane.showConfirmDialog(this, "Delete staff '" + selectedStaff.getName() + "'?", "Confirm Deletion", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE); if (confirm == JOptionPane.YES_OPTION) { try { if (staffDAO.deleteStaff(selectedStaff.getId())) { showMessage("Staff member deleted."); loadStaffList(); } else { showError("Failed to delete staff member."); } } catch (SQLException ex) { if (ex.getSQLState() != null && ex.getSQLState().startsWith("23")) { showError("Cannot delete staff '" + selectedStaff.getName() + "'. Linked records exist."); } else { showError("DB error deleting staff: " + ex.getMessage()); } ex.printStackTrace(); } } }
    private void openStaffDialog(Staff staffToEdit) { boolean isEditMode = (staffToEdit != null); String dialogTitle = isEditMode ? "Edit Staff Member (ID: " + staffToEdit.getId() + ")" : "Add New Staff Member"; JTextField nameField = new JTextField(20); JComboBox<String> roleComboBox = new JComboBox<>(new String[]{"Waiter", "Manager"}); JTextField phoneField = new JTextField(15); JPasswordField passwordField = new JPasswordField(15); JLabel passwordLabel = new JLabel("Password*:"); JTextField shiftField = new JTextField(15); JLabel shiftLabel = new JLabel("Shift (Morning/Evening):"); if (isEditMode) { nameField.setText(staffToEdit.getName()); roleComboBox.setSelectedItem(staffToEdit.getRole()); phoneField.setText(staffToEdit.getPhone()); passwordField.setEnabled(false); passwordField.setText("********"); passwordLabel.setText("Password:"); passwordLabel.setForeground(Color.GRAY); if (staffToEdit instanceof Waiter) { shiftField.setText(((Waiter) staffToEdit).getShift()); shiftField.setEnabled(true); shiftLabel.setEnabled(true); } else { shiftField.setText(""); shiftField.setEnabled(false); shiftLabel.setEnabled(false); } } else { shiftField.setEnabled(false); shiftLabel.setEnabled(false); } roleComboBox.addActionListener(ae -> { boolean isWaiter = "Waiter".equals(roleComboBox.getSelectedItem()); shiftField.setEnabled(isWaiter); shiftLabel.setEnabled(isWaiter); if (!isWaiter) shiftField.setText(""); }); JPanel panel = new JPanel(new GridBagLayout()); GridBagConstraints gbc = new GridBagConstraints(); gbc.insets = new Insets(5, 5, 5, 5); gbc.anchor = GridBagConstraints.WEST; int y = 0; gbc.gridx = 0; gbc.gridy = y; panel.add(new JLabel("Name*:"), gbc); gbc.gridx = 1; gbc.fill = GridBagConstraints.HORIZONTAL; panel.add(nameField, gbc); gbc.gridx = 0; gbc.gridy = ++y; gbc.fill = GridBagConstraints.NONE; panel.add(new JLabel("Role*:"), gbc); gbc.gridx = 1; gbc.fill = GridBagConstraints.HORIZONTAL; panel.add(roleComboBox, gbc); gbc.gridx = 0; gbc.gridy = ++y; gbc.fill = GridBagConstraints.NONE; panel.add(new JLabel("Phone (Login ID)*:"), gbc); gbc.gridx = 1; gbc.fill = GridBagConstraints.HORIZONTAL; panel.add(phoneField, gbc); gbc.gridx = 0; gbc.gridy = ++y; gbc.fill = GridBagConstraints.NONE; panel.add(passwordLabel, gbc); gbc.gridx = 1; gbc.fill = GridBagConstraints.HORIZONTAL; panel.add(passwordField, gbc); gbc.gridx = 0; gbc.gridy = ++y; gbc.fill = GridBagConstraints.NONE; panel.add(shiftLabel, gbc); gbc.gridx = 1; gbc.fill = GridBagConstraints.HORIZONTAL; panel.add(shiftField, gbc); int result = JOptionPane.showConfirmDialog(this, panel, dialogTitle, JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE); if (result == JOptionPane.OK_OPTION) { try { String name = nameField.getText().trim(); String role = (String) roleComboBox.getSelectedItem(); String phone = phoneField.getText().trim(); String password = new String(passwordField.getPassword()); String shift = shiftField.getText().trim(); if (name.isEmpty() || role == null || phone.isEmpty() || (!isEditMode && password.isEmpty())) { showWarning("Fields marked with * are required."); return; } if ("Waiter".equals(role) && shift.isEmpty()) { showWarning("Shift is required for Waiter role."); return; } Staff staffMember; boolean success; if (!isEditMode) { if ("Manager".equals(role)) { staffMember = new Manager(0, name, phone, password); } else { staffMember = new Waiter(0, name, phone, password, shift); } success = staffDAO.addStaff(staffMember); if(success) showMessage("New staff member added."); } else { staffToEdit.setName(name); staffToEdit.setPhone(phone); if (staffToEdit instanceof Waiter) ((Waiter) staffToEdit).setShift("Waiter".equals(role) ? shift : null); success = staffDAO.updateStaffInfo(staffToEdit); if(success) showMessage("Staff info updated."); } if (success) { loadStaffList(); } else { showError("Failed to " + (isEditMode ? "update" : "add") + " staff. Phone may exist."); } } catch (SQLException ex) { if (ex.getErrorCode() == 1062 && ex.getMessage().contains("phone")) { showError("Error: Phone number '" + phoneField.getText().trim() + "' is already in use."); } else { showError("Database error: " + ex.getMessage()); } ex.printStackTrace(); } catch (Exception ex) { showError("An unexpected error occurred: " + ex.getMessage()); ex.printStackTrace(); } } }

    // --- RAPORLAMA PANELİ VE METOTLARI ---
    private JPanel createReportsPanel() {
        // Ana panel BorderLayout kullanacak
        JPanel mainPanel = new JPanel(new BorderLayout(10, 15));
        mainPanel.setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));

        // --- Üst Panel: Tarih Seçimi ve Özet (GridBagLayout ile) ---
        JPanel topPanel = new JPanel(new GridBagLayout()); // Bu panel GridBagLayout kullanacak
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 8, 5, 8); // Bileşenler arası boşluk
        gbc.anchor = GridBagConstraints.WEST; // Bileşenleri sola yasla

        // Başlık (GridBagLayout'a ekleniyor)
        gbc.gridx = 0; gbc.gridy = 0; gbc.gridwidth = 4; gbc.anchor = GridBagConstraints.CENTER; // Ortala ve 4 sütun kapla
        JLabel titleLabel = new JLabel("Revenue Report (Completed Orders)");
        titleLabel.setFont(new Font("Arial", Font.BOLD, 18));
        topPanel.add(titleLabel, gbc); // <<<--- topPanel'e eklendi

        // Tarih Seçimi Satırı
        gbc.gridy++; gbc.gridwidth = 1; gbc.anchor = GridBagConstraints.EAST; // Etiketleri sağa yasla
        topPanel.add(new JLabel("Start Date:"), gbc); // <<<--- topPanel'e eklendi

        gbc.gridx = 1; gbc.anchor = GridBagConstraints.WEST; // Spinner'ı sola yasla
        SpinnerDateModel startDateModel = new SpinnerDateModel(getYesterday(), null, null, java.util.Calendar.DAY_OF_MONTH);
        dateSpinnerReportStart = new JSpinner(startDateModel);
        dateSpinnerReportStart.setEditor(new JSpinner.DateEditor(dateSpinnerReportStart, "yyyy-MM-dd"));
        dateSpinnerReportStart.setPreferredSize(new Dimension(120, dateSpinnerReportStart.getPreferredSize().height));
        topPanel.add(dateSpinnerReportStart, gbc); // <<<--- topPanel'e eklendi

        gbc.gridx = 2; gbc.anchor = GridBagConstraints.EAST;
        topPanel.add(new JLabel("End Date:"), gbc); // <<<--- topPanel'e eklendi

        gbc.gridx = 3; gbc.anchor = GridBagConstraints.WEST;
        SpinnerDateModel endDateModel = new SpinnerDateModel(new Date(), null, null, java.util.Calendar.DAY_OF_MONTH);
        dateSpinnerReportEnd = new JSpinner(endDateModel);
        dateSpinnerReportEnd.setEditor(new JSpinner.DateEditor(dateSpinnerReportEnd, "yyyy-MM-dd"));
        dateSpinnerReportEnd.setPreferredSize(new Dimension(120, dateSpinnerReportEnd.getPreferredSize().height));
        topPanel.add(dateSpinnerReportEnd, gbc); // <<<--- topPanel'e eklendi

        // Hesapla Butonu Satırı
        gbc.gridy++; gbc.gridx = 0; gbc.gridwidth = 4; gbc.anchor = GridBagConstraints.CENTER; // Ortala
        gbc.fill = GridBagConstraints.NONE; // Boyutunu koru
        JButton btnCalculate = new JButton("Generate Report");
        btnCalculate.addActionListener(this::generateReportAction);
        topPanel.add(btnCalculate, gbc); // <<<--- topPanel'e eklendi

        // Özet Etiketleri Satırları
        gbc.gridy++; gbc.gridwidth = 2; gbc.anchor = GridBagConstraints.EAST; gbc.fill = GridBagConstraints.HORIZONTAL; // Yatayda doldur
        topPanel.add(new JLabel("Total Revenue:", SwingConstants.RIGHT), gbc); // <<<--- topPanel'e eklendi
        gbc.gridx = 2; gbc.gridwidth = 2; gbc.anchor = GridBagConstraints.WEST;
        lblTotalRevenueValue = new JLabel(CURRENCY_FORMAT.format(0.0));
        lblTotalRevenueValue.setFont(new Font("Arial", Font.BOLD, 14));
        lblTotalRevenueValue.setForeground(Color.BLUE.darker());
        topPanel.add(lblTotalRevenueValue, gbc); // <<<--- topPanel'e eklendi

        gbc.gridy++; gbc.gridx = 0; gbc.gridwidth = 2; gbc.anchor = GridBagConstraints.EAST;
        topPanel.add(new JLabel("Total Expenses:", SwingConstants.RIGHT), gbc); // <<<--- topPanel'e eklendi
        gbc.gridx = 2; gbc.gridwidth = 2; gbc.anchor = GridBagConstraints.WEST;
        lblTotalExpensesValue = new JLabel(CURRENCY_FORMAT.format(0.0));
        lblTotalExpensesValue.setFont(new Font("Arial", Font.BOLD, 14));
        lblTotalExpensesValue.setForeground(Color.RED);
        topPanel.add(lblTotalExpensesValue, gbc); // <<<--- topPanel'e eklendi

        gbc.gridy++; gbc.gridx = 0; gbc.gridwidth = 2; gbc.anchor = GridBagConstraints.EAST;
        topPanel.add(new JLabel("Net Result:", SwingConstants.RIGHT), gbc); // <<<--- topPanel'e eklendi
        gbc.gridx = 2; gbc.gridwidth = 2; gbc.anchor = GridBagConstraints.WEST;
        lblNetResultValue = new JLabel(CURRENCY_FORMAT.format(0.0));
        lblNetResultValue.setFont(new Font("Arial", Font.BOLD, 16));
        topPanel.add(lblNetResultValue, gbc); // <<<--- topPanel'e eklendi

        // topPanel'i ana panelin NORTH bölgesine ekle
        mainPanel.add(topPanel, BorderLayout.NORTH);

        // --- Orta Panel: Detay Tabloları (Split Pane ile) ---
        JPanel centerPanel = new JPanel(new BorderLayout(5,5));
        centerPanel.setBorder(BorderFactory.createEmptyBorder(15,0,10,0)); // Üstten boşluk
        lblReportTableTitle = new JLabel("Details for Selected Period:");
        lblReportTableTitle.setFont(new Font("Arial", Font.BOLD, 14));
        centerPanel.add(lblReportTableTitle, BorderLayout.NORTH);

        // Tamamlanmış Sipariş Detayları Tablosu
        completedOrdersModel = new DefaultTableModel( new String[]{"Order ID", "Item Name", "Qty", "Unit Price", "Item Total"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; } };
        tblCompletedOrders = new JTable(completedOrdersModel);
        setupTableColumnWidths(tblCompletedOrders);
        tblCompletedOrders.setFillsViewportHeight(true);
        JScrollPane completedOrdersScrollPane = new JScrollPane(tblCompletedOrders);
        completedOrdersScrollPane.setBorder(BorderFactory.createTitledBorder("Completed Order Items"));

        // Giderler Tablosu
        expensesModel = new DefaultTableModel( new String[]{"ID", "Date", "Description", "Category", "Amount"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; } };
        tblExpenses = new JTable(expensesModel);
        setupTableColumnWidths(tblExpenses);
        tblExpenses.setFillsViewportHeight(true);
        JScrollPane expensesScrollPane = new JScrollPane(tblExpenses);
        expensesScrollPane.setBorder(BorderFactory.createTitledBorder("Recorded Expenses"));

        // Tabloları SplitPane içine koy
        JSplitPane detailsSplitPane = new JSplitPane(JSplitPane.VERTICAL_SPLIT, completedOrdersScrollPane, expensesScrollPane);
        detailsSplitPane.setResizeWeight(0.6); // Gelir tablosuna daha çok yer ver
        centerPanel.add(detailsSplitPane, BorderLayout.CENTER);

        // centerPanel'i ana panelin CENTER bölgesine ekle
        mainPanel.add(centerPanel, BorderLayout.CENTER);

        // --- Alt Panel: Yeni Gider Ekleme Butonu ---
        JPanel bottomPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JButton btnAddExpense = new JButton("Record New Expense");
        btnAddExpense.addActionListener(e -> openNewExpenseDialog());
        bottomPanel.add(btnAddExpense);
        mainPanel.add(bottomPanel, BorderLayout.SOUTH);

        return mainPanel;
    }
    private void generateReportAction(ActionEvent e) { java.util.Date startDateUtil = (java.util.Date) dateSpinnerReportStart.getValue(); java.util.Date endDateUtil = (java.util.Date) dateSpinnerReportEnd.getValue(); LocalDate startDate = startDateUtil.toInstant().atZone(ZoneId.systemDefault()).toLocalDate(); LocalDate endDate = endDateUtil.toInstant().atZone(ZoneId.systemDefault()).toLocalDate(); if (endDate.isBefore(startDate)) { showWarning("End date cannot be before start date."); return; } DateTimeFormatter dateFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd"); lblReportTableTitle.setText("Details for Period: " + startDate.format(dateFormatter) + " to " + endDate.format(dateFormatter)); double totalRevenue = 0.0; double totalExpenses = 0.0; try { totalRevenue = orderDAO.getTotalRevenueForDateRange(startDate, endDate); lblTotalRevenueValue.setText(CURRENCY_FORMAT.format(totalRevenue)); } catch (SQLException ex) { showError("Error calculating revenue: " + ex.getMessage()); ex.printStackTrace(); lblTotalRevenueValue.setText("ERROR"); } try { totalExpenses = expenseDAO.getTotalExpensesForDateRange(startDate, endDate); lblTotalExpensesValue.setText(CURRENCY_FORMAT.format(totalExpenses)); loadExpenses(startDate, endDate); } catch (SQLException ex) { showError("Error calculating/loading expenses: " + ex.getMessage()); ex.printStackTrace(); lblTotalExpensesValue.setText("ERROR"); expensesModel.setRowCount(0); } double netResult = totalRevenue - totalExpenses; lblNetResultValue.setText(CURRENCY_FORMAT.format(netResult)); lblNetResultValue.setForeground(netResult >= 0 ? new Color(0, 100, 0) : Color.RED); loadCompletedOrderDetails(startDate, endDate); }
    private void loadCompletedOrderDetails(LocalDate startDate, LocalDate endDate) { completedOrdersModel.setRowCount(0); boolean detailsFound = false; try { List<Order> completedOrders = orderDAO.getCompletedOrdersForDateRange(startDate, endDate); if (completedOrders != null) { for (Order order : completedOrders) { List<OrderItem> items = orderDAO.getOrderItems(order.getOrderId()); if (items != null) { for (OrderItem item : items) { completedOrdersModel.addRow(new Object[]{ order.getOrderId(), item.getMenuItem().getName(), item.getQuantity(), CURRENCY_FORMAT.format(item.getPriceAtOrderTime()), CURRENCY_FORMAT.format(item.getTotalPrice()) }); detailsFound = true; } } } } if (!detailsFound) { /* showMessage("No completed order details found."); */ } } catch (SQLException e) { showError("Error loading completed order details: " + e.getMessage()); e.printStackTrace(); } catch (Exception e){ showError("Unexpected error loading completed order details: " + e.getMessage()); e.printStackTrace(); } }
    private void loadExpenses(LocalDate startDate, LocalDate endDate) { expensesModel.setRowCount(0); DateTimeFormatter dateFormatter = DateTimeFormatter.ISO_LOCAL_DATE; try { List<Expense> expenses = expenseDAO.getExpensesForDateRange(startDate, endDate); if(expenses != null) { for(Expense exp : expenses) { expensesModel.addRow(new Object[]{ exp.getExpenseId(), exp.getExpenseDate() != null ? exp.getExpenseDate().format(dateFormatter) : "-", exp.getDescription(), exp.getCategory() != null ? exp.getCategory() : "-", CURRENCY_FORMAT.format(exp.getAmount()) }); } } } catch (SQLException e) { showError("Error loading expenses: " + e.getMessage()); e.printStackTrace(); } }
    private void openNewExpenseDialog() { JTextField descriptionField = new JTextField(25); NumberFormat amountFormat = NumberFormat.getNumberInstance(); amountFormat.setMinimumFractionDigits(2); amountFormat.setMaximumFractionDigits(2); JFormattedTextField amountField = new JFormattedTextField(amountFormat); amountField.setColumns(10); amountField.setValue(0.00); SpinnerDateModel dateModel = new SpinnerDateModel(); JSpinner expenseDateSpinner = new JSpinner(dateModel); expenseDateSpinner.setEditor(new JSpinner.DateEditor(expenseDateSpinner, "yyyy-MM-dd")); JTextField categoryField = new JTextField(15); JTextArea notesArea = new JTextArea(3, 25); notesArea.setLineWrap(true); notesArea.setWrapStyleWord(true); JPanel panel = new JPanel(new GridBagLayout()); GridBagConstraints gbc = new GridBagConstraints(); gbc.insets = new Insets(5,5,5,5); gbc.anchor = GridBagConstraints.WEST; int y = 0; gbc.gridx = 0; gbc.gridy = y; panel.add(new JLabel("Description*:"), gbc); gbc.gridx = 1; gbc.fill = GridBagConstraints.HORIZONTAL; panel.add(descriptionField, gbc); gbc.gridx = 0; gbc.gridy = ++y; gbc.fill = GridBagConstraints.NONE; panel.add(new JLabel("Amount ("+CURRENCY_FORMAT.getCurrency().getSymbol()+")*:"), gbc); gbc.gridx = 1; gbc.fill = GridBagConstraints.HORIZONTAL; panel.add(amountField, gbc); gbc.gridx = 0; gbc.gridy = ++y; gbc.fill = GridBagConstraints.NONE; panel.add(new JLabel("Expense Date*:"), gbc); gbc.gridx = 1; gbc.fill = GridBagConstraints.HORIZONTAL; panel.add(expenseDateSpinner, gbc); gbc.gridx = 0; gbc.gridy = ++y; gbc.fill = GridBagConstraints.NONE; panel.add(new JLabel("Category:"), gbc); gbc.gridx = 1; gbc.fill = GridBagConstraints.HORIZONTAL; panel.add(categoryField, gbc); gbc.gridx = 0; gbc.gridy = ++y; gbc.fill = GridBagConstraints.NONE; panel.add(new JLabel("Notes:"), gbc); gbc.gridx = 1; gbc.fill = GridBagConstraints.BOTH; gbc.weighty=0.5; panel.add(new JScrollPane(notesArea), gbc); int result = JOptionPane.showConfirmDialog(this, panel, "Record New Expense", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE); if (result == JOptionPane.OK_OPTION) { try { String description = descriptionField.getText().trim(); Number amountNum = (Number) amountField.getValue(); double amount = (amountNum != null) ? amountNum.doubleValue() : 0.0; java.util.Date utilDate = (java.util.Date) expenseDateSpinner.getValue(); LocalDate expenseDate = utilDate.toInstant().atZone(ZoneId.systemDefault()).toLocalDate(); String category = categoryField.getText().trim(); String notes = notesArea.getText().trim(); if (description.isEmpty() || amount <= 0) { showWarning("Description and a positive Amount are required."); return; } Expense newExpense = new Expense(description, amount, expenseDate, category, manager.getId(), notes); if (expenseDAO.addExpense(newExpense)) { showMessage("Expense recorded successfully."); generateReportAction(null); } else { showError("Failed to record expense in database."); } } catch (NumberFormatException | ClassCastException ex) { showWarning("Invalid amount entered."); } catch (SQLException ex) { showError("Database error recording expense: " + ex.getMessage()); ex.printStackTrace(); } catch (Exception ex) { showError("An unexpected error occurred: " + ex.getMessage()); ex.printStackTrace(); } } }

    // --- PROFİL YÖNETİMİ PANELİ VE METOTLARI ---
    private JPanel createProfilePanel() { JPanel panel = new JPanel(new GridBagLayout()); panel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20)); GridBagConstraints gbc = new GridBagConstraints(); gbc.insets = new Insets(10, 10, 10, 10); gbc.anchor = GridBagConstraints.WEST; gbc.gridx = 0; gbc.gridy = 0; panel.add(new JLabel("Name:"), gbc); gbc.gridx = 1; panel.add(new JLabel(manager.getName()), gbc); gbc.gridx = 0; gbc.gridy++; panel.add(new JLabel("Phone (Login ID):"), gbc); gbc.gridx = 1; panel.add(new JLabel(manager.getPhone()), gbc); gbc.gridx = 0; gbc.gridy++; panel.add(new JLabel("Role:"), gbc); gbc.gridx = 1; panel.add(new JLabel(manager.getRole()), gbc); gbc.gridx = 0; gbc.gridy++; JButton btnChangePassword = new JButton("Change My Password"); gbc.gridx = 0; gbc.gridwidth = 2; gbc.anchor = GridBagConstraints.CENTER; panel.add(btnChangePassword, gbc); btnChangePassword.addActionListener(e -> openChangePasswordDialog()); return panel; }
    private void openChangePasswordDialog() { JPanel panel = new JPanel(new GridLayout(0, 2, 10, 10)); JPasswordField oldPasswordField = new JPasswordField(15); JPasswordField newPasswordField = new JPasswordField(15); JPasswordField confirmPasswordField = new JPasswordField(15); panel.add(new JLabel("Current Password:")); panel.add(oldPasswordField); panel.add(new JLabel("New Password:")); panel.add(newPasswordField); panel.add(new JLabel("Confirm New Password:")); panel.add(confirmPasswordField); int result = JOptionPane.showConfirmDialog(this, panel, "Change Password", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE); if (result == JOptionPane.OK_OPTION) { String oldPass = new String(oldPasswordField.getPassword()); String newPass = new String(newPasswordField.getPassword()); String confirmPass = new String(confirmPasswordField.getPassword()); if (oldPass.isEmpty() || newPass.isEmpty() || confirmPass.isEmpty()) { showWarning("All password fields are required."); return; } if (!manager.getPassword().equals(oldPass)) { showError("Incorrect current password."); return; } if (!newPass.equals(confirmPass)) { showError("New passwords do not match."); return; } if (newPass.length() < 4) { showWarning("New password must be at least 4 characters long."); return; } try { if (staffDAO.updateStaffPassword(manager.getId(), newPass)) { showMessage("Password changed successfully. It will be active on your next login."); this.manager = new Manager(manager.getId(), manager.getName(), manager.getPhone(), newPass); } else { showError("Failed to change password (DB error)."); } } catch (SQLException ex) { showError("Database error changing password: " + ex.getMessage()); ex.printStackTrace(); } } }

    // --- ÇIKIŞ İŞLEMİ ---
    private void logoutAction(ActionEvent e) {
        int confirm = JOptionPane.showConfirmDialog(this, "Are you sure you want to logout?", "Confirm Logout", JOptionPane.YES_NO_OPTION);
        if (confirm == JOptionPane.YES_OPTION) {
            this.dispose();
            SwingUtilities.invokeLater(() -> new LoginFrame().setVisible(true));
        }
    }

    // --- YARDIMCI METOTLAR ---
    private void showMessage(String message) { JOptionPane.showMessageDialog(this, message, "Information", JOptionPane.INFORMATION_MESSAGE); }
    private void showWarning(String message) { JOptionPane.showMessageDialog(this, message, "Warning", JOptionPane.WARNING_MESSAGE); }
    private void showError(String message) { JOptionPane.showMessageDialog(this, message, "Error", JOptionPane.ERROR_MESSAGE); }
    /** Helper method to get yesterday's date */
    private Date getYesterday() { return Date.from(LocalDate.now().minusDays(1).atStartOfDay(ZoneId.systemDefault()).toInstant()); }

} // End of ManagerFrame class