package com.restaurantmanagement; // Paket adınızın bu olduğundan emin olun

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.List;
import java.util.Optional;

/**
 * Garson arayüzü penceresi. Sipariş alma, aktif siparişleri yönetme
 * ve rezervasyonları görüntüleme işlevlerini içerir.
 */
public class WaiterFrame extends JFrame {

    private Waiter waiter;
    private MenuItemDAO menuItemDAO;
    private OrderDAO orderDAO;
    private StaffDAO staffDAO;
    private ReservationDAO reservationDAO;

    // Ana Sekmeler
    private JTabbedPane mainTabbedPane;

    // Sipariş Sekmesi Bileşenleri
    private JTable tblMenu;
    private DefaultTableModel menuModel;
    private JTable tblOrderCart;
    private DefaultTableModel orderCartModel;
    private JLabel lblTotalPrice;
    private JSpinner spnTableNumberForOrder;
    private List<OrderItem> currentOrderItems = new ArrayList<>(); // Mevcut sipariş sepeti

    // Aktif Siparişler Sekmesi Bileşenleri
    private JTable tblActiveOrders;
    private DefaultTableModel activeOrdersModel;
    private TableRowSorter<DefaultTableModel> activeOrdersSorter;

    // Rezervasyon Sekmesi Bileşenleri
    private JTable tblReservations;
    private DefaultTableModel reservationsModel;
    private TableRowSorter<DefaultTableModel> reservationSorter;
    private JSpinner dateSpinnerForReservationListing;
    private JTextField txtSearchReservation;

    public WaiterFrame(Waiter waiter) {
        if (waiter == null) { throw new IllegalArgumentException("Waiter object cannot be null for WaiterFrame."); }
        this.waiter = waiter;
        this.menuItemDAO = new MenuItemDAO();
        this.orderDAO = new OrderDAO();
        this.staffDAO = new StaffDAO();
        this.reservationDAO = new ReservationDAO();

        initComponents();
        loadInitialData();

        setTitle("Waiter Panel: " + waiter.getName() + " (Shift: " + waiter.getShift() + ")");
        setSize(1050, 750);
        setMinimumSize(new Dimension(800, 600));
        setLocationRelativeTo(null);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
    }

    /**
     * Arayüz bileşenlerini oluşturur ve yerleştirir.
     */
    private void initComponents() {
        mainTabbedPane = new JTabbedPane();
        JPanel orderPanel = createOrderPanel();
        mainTabbedPane.addTab("Take Order", null, orderPanel, "Create new customer orders");
        JPanel activeOrdersPanel = createActiveOrdersPanel();
        mainTabbedPane.addTab("My Active Orders", null, activeOrdersPanel, "View and manage your current orders");
        JPanel reservationsViewPanel = createReservationsViewPanel();
        mainTabbedPane.addTab("View Reservations", null, reservationsViewPanel, "View reservations for selected date");
        add(mainTabbedPane, BorderLayout.CENTER);
        createMenuBar();
    }

    /**
     * Menü çubuğunu ve menü öğelerini oluşturur.
     */
    private void createMenuBar(){
        JMenuBar menuBar = new JMenuBar(); JMenu accountMenu = new JMenu("Account"); JMenuItem menuItemLogout = new JMenuItem("Logout"); menuItemLogout.setAccelerator(KeyStroke.getKeyStroke(java.awt.event.KeyEvent.VK_L, java.awt.event.InputEvent.CTRL_DOWN_MASK)); menuItemLogout.addActionListener(this::logoutAction); accountMenu.add(menuItemLogout); JMenuItem menuItemChangePassword = new JMenuItem("Change Password"); menuItemChangePassword.addActionListener(this::openChangePasswordDialogForWaiterAction); accountMenu.add(menuItemChangePassword); accountMenu.addSeparator(); JMenuItem menuItemExitApp = new JMenuItem("Exit Application"); menuItemExitApp.setAccelerator(KeyStroke.getKeyStroke(java.awt.event.KeyEvent.VK_Q, java.awt.event.InputEvent.CTRL_DOWN_MASK)); menuItemExitApp.addActionListener(e -> System.exit(0)); accountMenu.add(menuItemExitApp); menuBar.add(accountMenu); setJMenuBar(menuBar);
    }

    /**
     * Frame ilk açıldığında gerekli verileri yükler.
     */
    private void loadInitialData() {
        loadMenuItems(); updateOrderSummary(); listTodaysReservations(); loadActiveOrders();
    }

    // --- SİPARİŞ ALMA PANELİ OLUŞTURMA ---
    private JPanel createOrderPanel() {
        JPanel mainOrderPanel = new JPanel(new BorderLayout(10,10));
        mainOrderPanel.setBorder(BorderFactory.createEmptyBorder(10,10,10,10));

        // Sol Panel: Menü Listesi
        menuModel = new DefaultTableModel(
            new String[]{"ID", "Name", "Price", "Category", "Stock", "Prep. Time (min)"}, 0) { // Prep. Time sütunu eklendi
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        tblMenu = new JTable(menuModel); tblMenu.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tblMenu.addMouseListener(new MouseAdapter() { public void mouseClicked(MouseEvent e) { if (e.getClickCount() == 2) addSelectedItemToCart(); } });
        tblMenu.getColumnModel().getColumn(0).setMaxWidth(50); tblMenu.getColumnModel().getColumn(1).setPreferredWidth(160);
        tblMenu.getColumnModel().getColumn(2).setPreferredWidth(70); tblMenu.getColumnModel().getColumn(3).setPreferredWidth(100);
        tblMenu.getColumnModel().getColumn(4).setPreferredWidth(50); tblMenu.getColumnModel().getColumn(5).setPreferredWidth(100); // Prep. Time genişliği
        tblMenu.setAutoResizeMode(JTable.AUTO_RESIZE_OFF); // Yatay scroll için
        JScrollPane scrollMenu = new JScrollPane(tblMenu, JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED, JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED);
        JButton btnAddToCart = new JButton("Add Selected (or Dbl-Click)"); btnAddToCart.addActionListener(e -> addSelectedItemToCart());
        JPanel menuControlPanel = new JPanel(new FlowLayout(FlowLayout.LEFT)); menuControlPanel.add(btnAddToCart);
        JPanel menuOuterPanel = new JPanel(new BorderLayout()); menuOuterPanel.setBorder(BorderFactory.createTitledBorder("Available Menu Items"));
        menuOuterPanel.add(scrollMenu, BorderLayout.CENTER); menuOuterPanel.add(menuControlPanel, BorderLayout.SOUTH);

        // Sağ Panel: Sipariş Sepeti ve Ödeme
        JPanel rightPanel = new JPanel(new BorderLayout(0,10));
        JPanel cartOuterPanel = new JPanel(new BorderLayout()); cartOuterPanel.setBorder(BorderFactory.createTitledBorder("Order Cart"));
        orderCartModel = new DefaultTableModel(new String[]{"Item Name", "Qty", "Unit Price", "Total"}, 0) { @Override public boolean isCellEditable(int r, int c) { return false; } };
        tblOrderCart = new JTable(orderCartModel); tblOrderCart.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        JScrollPane scrollOrderCart = new JScrollPane(tblOrderCart); JButton btnIncreaseQty = new JButton("+"); btnIncreaseQty.setToolTipText("Increase quantity"); btnIncreaseQty.addActionListener(e -> updateCartItemQuantity(1)); JButton btnDecreaseQty = new JButton("-"); btnDecreaseQty.setToolTipText("Decrease quantity"); btnDecreaseQty.addActionListener(e -> updateCartItemQuantity(-1)); JButton btnRemoveFromCart = new JButton("Remove"); btnRemoveFromCart.setToolTipText("Remove item from cart"); btnRemoveFromCart.addActionListener(e -> removeSelectedItemFromCart()); JButton btnClearCart = new JButton("Clear Cart"); btnClearCart.addActionListener(e -> clearCartAction());
        JPanel cartButtonsPanel = new JPanel(new FlowLayout(FlowLayout.LEFT)); cartButtonsPanel.add(btnIncreaseQty); cartButtonsPanel.add(btnDecreaseQty); cartButtonsPanel.add(btnRemoveFromCart); cartButtonsPanel.add(btnClearCart); cartOuterPanel.add(scrollOrderCart, BorderLayout.CENTER); cartOuterPanel.add(cartButtonsPanel, BorderLayout.SOUTH);
        rightPanel.add(cartOuterPanel, BorderLayout.CENTER);
        JPanel checkoutPanel = new JPanel(new BorderLayout(10, 5)); checkoutPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        JPanel tableSelectionPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 5, 0)); JLabel lblTableNo = new JLabel("Table No:"); lblTableNo.setFont(new Font("Arial", Font.BOLD, 14)); tableSelectionPanel.add(lblTableNo);
        spnTableNumberForOrder = new JSpinner(new SpinnerNumberModel(1, 1, 99, 1)); JFormattedTextField tf = ((JSpinner.DefaultEditor) spnTableNumberForOrder.getEditor()).getTextField(); tf.setColumns(3); tableSelectionPanel.add(spnTableNumberForOrder); checkoutPanel.add(tableSelectionPanel, BorderLayout.WEST);
        lblTotalPrice = new JLabel("Total: $0.00"); lblTotalPrice.setFont(new Font("Arial", Font.BOLD, 18)); lblTotalPrice.setHorizontalAlignment(SwingConstants.CENTER); checkoutPanel.add(lblTotalPrice, BorderLayout.CENTER);
        JButton btnPlaceOrder = new JButton("Place Order"); btnPlaceOrder.setFont(new Font("Arial", Font.BOLD, 16)); btnPlaceOrder.setBackground(new Color(0, 128, 0)); btnPlaceOrder.setForeground(Color.WHITE); btnPlaceOrder.setPreferredSize(new Dimension(150, 40)); btnPlaceOrder.addActionListener(e -> placeOrderAction()); checkoutPanel.add(btnPlaceOrder, BorderLayout.EAST);
        rightPanel.add(checkoutPanel, BorderLayout.SOUTH);

        // Ana Bölme
        JSplitPane splitPane = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, menuOuterPanel, rightPanel);
        splitPane.setDividerLocation(550); // Ayırıcı konumu güncellendi
        splitPane.setResizeWeight(0.55);
        mainOrderPanel.add(splitPane, BorderLayout.CENTER);
        return mainOrderPanel;
     }

    // --- AKTİF SİPARİŞLER PANELİ OLUŞTURMA ---
    private JPanel createActiveOrdersPanel() {
        JPanel panel = new JPanel(new BorderLayout(10, 10)); panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        JPanel topControlPanel = new JPanel(new FlowLayout(FlowLayout.LEFT)); JButton btnRefreshOrders = new JButton("Refresh Active Orders"); btnRefreshOrders.addActionListener(e -> loadActiveOrders()); topControlPanel.add(btnRefreshOrders); panel.add(topControlPanel, BorderLayout.NORTH);
        activeOrdersModel = new DefaultTableModel(new String[]{"Order ID", "Table No", "Order Time", "Status", "Total Amount"}, 0) { @Override public boolean isCellEditable(int r, int c) { return false; } }; tblActiveOrders = new JTable(activeOrdersModel); tblActiveOrders.setSelectionMode(ListSelectionModel.SINGLE_SELECTION); activeOrdersSorter = new TableRowSorter<>(activeOrdersModel); tblActiveOrders.setRowSorter(activeOrdersSorter);
        tblActiveOrders.getColumnModel().getColumn(0).setMaxWidth(70); tblActiveOrders.getColumnModel().getColumn(1).setMaxWidth(80); tblActiveOrders.getColumnModel().getColumn(2).setPreferredWidth(150); panel.add(new JScrollPane(tblActiveOrders), BorderLayout.CENTER);
        JPanel bottomButtonPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 5)); JButton btnMarkReady = new JButton("Mark as Ready"); btnMarkReady.addActionListener(e -> updateSelectedOrderStatus("Ready")); bottomButtonPanel.add(btnMarkReady); JButton btnMarkCompleted = new JButton("Mark as Completed"); btnMarkCompleted.setBackground(Color.GREEN.darker()); btnMarkCompleted.setForeground(Color.WHITE); btnMarkCompleted.addActionListener(e -> updateSelectedOrderStatus("Completed")); bottomButtonPanel.add(btnMarkCompleted); JButton btnReportIssue = new JButton("Report Issue"); btnReportIssue.setBackground(Color.ORANGE); btnReportIssue.addActionListener(e -> reportIssueForSelectedOrder()); bottomButtonPanel.add(btnReportIssue); panel.add(bottomButtonPanel, BorderLayout.SOUTH);
        return panel;
     }

    // --- REZERVASYON GÖRÜNTÜLEME PANELİ OLUŞTURMA ---
    private JPanel createReservationsViewPanel() {
        JPanel panel = new JPanel(new BorderLayout(10, 10)); panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10)); JPanel topControlPanel = new JPanel(new BorderLayout(10,5)); JPanel datePanel = new JPanel(new FlowLayout(FlowLayout.LEFT)); datePanel.add(new JLabel("View Reservations for Date:")); SpinnerDateModel dateModel = new SpinnerDateModel(new Date(), null, null, java.util.Calendar.DAY_OF_MONTH); dateSpinnerForReservationListing = new JSpinner(dateModel); JSpinner.DateEditor dateEditor = new JSpinner.DateEditor(dateSpinnerForReservationListing, "yyyy-MM-dd"); dateSpinnerForReservationListing.setEditor(dateEditor); dateSpinnerForReservationListing.setPreferredSize(new Dimension(120, dateSpinnerForReservationListing.getPreferredSize().height)); datePanel.add(dateSpinnerForReservationListing); JButton btnListReservations = new JButton("List"); btnListReservations.addActionListener(e -> listReservationsAction()); datePanel.add(btnListReservations); topControlPanel.add(datePanel, BorderLayout.WEST); JPanel searchReservationPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT)); searchReservationPanel.add(new JLabel("Search (Name/Phone):")); txtSearchReservation = new JTextField(15); searchReservationPanel.add(txtSearchReservation); JButton btnSearchRes = new JButton("Search in List"); btnSearchRes.addActionListener(e -> filterReservationsInTableAction()); searchReservationPanel.add(btnSearchRes); topControlPanel.add(searchReservationPanel, BorderLayout.EAST); panel.add(topControlPanel, BorderLayout.NORTH);
        reservationsModel = new DefaultTableModel(new String[]{"ID", "Time", "Customer", "Phone", "Guests", "Table", "Status"}, 0) { @Override public boolean isCellEditable(int r, int c) { return false; } }; tblReservations = new JTable(reservationsModel); tblReservations.setSelectionMode(ListSelectionModel.SINGLE_SELECTION); reservationSorter = new TableRowSorter<>(reservationsModel); tblReservations.setRowSorter(reservationSorter); tblReservations.addMouseListener(new MouseAdapter() { @Override public void mouseClicked(MouseEvent e) { if (e.getClickCount() == 2) useSelectedReservationForOrder(); } }); JScrollPane scrollPane = new JScrollPane(tblReservations); panel.add(scrollPane, BorderLayout.CENTER);
        JPanel bottomButtonPanel = new JPanel(new FlowLayout(FlowLayout.CENTER)); JButton btnUseReservation = new JButton("Use Selected Reservation for Order"); btnUseReservation.addActionListener(e -> useSelectedReservationForOrder()); bottomButtonPanel.add(btnUseReservation); panel.add(bottomButtonPanel, BorderLayout.SOUTH); return panel;
     }

    // --- VERİ YÜKLEME VE GÜNCELLEME METOTLARI ---
    private void loadMenuItems() {
        try {
            menuModel.setRowCount(0); List<MenuItem> items = menuItemDAO.getAllMenuItems();
            if (items != null) {
                for (MenuItem item : items) {
                    if (item.getStock() > 0) {
                        menuModel.addRow(new Object[]{ item.getId(), item.getName(), String.format("%.2f", item.getPrice()), item.getCategory(), item.getStock(), item.getCookingTime() }); // CookingTime eklendi
                    }
                }
            }
        } catch (SQLException e) { showError("Error loading menu items: " + e.getMessage()); e.printStackTrace(); }
    }
    private void loadActiveOrders() { try { List<String> activeStatuses = Arrays.asList("Pending", "Preparing", "Ready"); List<Order> orders = orderDAO.getOrdersByWaiterAndStatus(waiter.getId(), activeStatuses); activeOrdersModel.setRowCount(0); DateTimeFormatter dateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"); if (orders != null) { for (Order order : orders) { String tableDisplay = "-"; Integer tableNum = order.getTableNumber(); if (tableNum != null && tableNum > 0) { tableDisplay = tableNum.toString(); } activeOrdersModel.addRow(new Object[]{ order.getOrderId(), tableDisplay, order.getOrderTime() != null ? order.getOrderTime().format(dateTimeFormatter) : "-", order.getStatus(), String.format("%.2f", order.getTotalAmount()) }); } } } catch (SQLException e) { showError("Error loading active orders: " + e.getMessage()); e.printStackTrace(); } catch (Exception e) { showError("Unexpected error loading active orders: " + e.getMessage()); e.printStackTrace(); } }
    private void listTodaysReservations() { SwingUtilities.invokeLater(() -> { dateSpinnerForReservationListing.setValue(new Date()); listReservationsAction(); }); }
    private void listReservationsAction() { java.util.Date selectedDateUtil = (java.util.Date) dateSpinnerForReservationListing.getValue(); LocalDate selectedDate = selectedDateUtil.toInstant().atZone(ZoneId.systemDefault()).toLocalDate(); txtSearchReservation.setText(""); if (reservationSorter != null) { reservationSorter.setRowFilter(null); } loadReservationsFromDB(selectedDate); }
    private void loadReservationsFromDB(LocalDate date) { try { List<Reservation> reservations = reservationDAO.getReservationsByDate(date); reservationsModel.setRowCount(0); DateTimeFormatter timeFormatter = DateTimeFormatter.ofPattern("HH:mm"); DateTimeFormatter dateFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd"); boolean reservationsFound = false; if (reservations != null) { for (Reservation res : reservations) { if (res.getStatus().equalsIgnoreCase("Pending") || res.getStatus().equalsIgnoreCase("Confirmed")) { reservationsModel.addRow(new Object[]{ res.getReservationId(), res.getReservationTime().format(timeFormatter), res.getCustomerName(), res.getCustomerPhone(), res.getNumberOfGuests(), res.getTableNumber() != null ? res.getTableNumber().toString() : "Any", res.getStatus() }); reservationsFound = true; } } } if (!reservationsFound && txtSearchReservation.getText().trim().isEmpty()) { showMessage("No pending/confirmed reservations found in DB for " + date.format(dateFormatter) + "."); } } catch (SQLException e) { showError("Error loading reservations from DB: " + e.getMessage()); e.printStackTrace(); } }

    // --- ACTION METOTLARI ---
    private void addSelectedItemToCart() { int selectedMenuRow = tblMenu.getSelectedRow(); if (selectedMenuRow < 0) { showWarning("Please select an item from the menu."); return; } int itemId = (int) menuModel.getValueAt(selectedMenuRow, 0); MenuItem selectedMenuItem; try { selectedMenuItem = menuItemDAO.getMenuItemById(itemId); if (selectedMenuItem == null || selectedMenuItem.getStock() <= 0) { showError("Selected item is out of stock or no longer available."); loadMenuItems(); return; } } catch (SQLException e) { showError("Error fetching item details: " + e.getMessage()); e.printStackTrace(); return; } String quantityStr = JOptionPane.showInputDialog(this, "Enter quantity for '" + selectedMenuItem.getName() + "':", "1"); if (quantityStr == null) return; int quantity; try { quantity = Integer.parseInt(quantityStr); if (quantity <= 0) { showWarning("Quantity must be positive."); return; } } catch (NumberFormatException e) { showWarning("Invalid quantity."); return; } Optional<OrderItem> existingOrderItemOpt = currentOrderItems.stream().filter(oi -> oi.getMenuItem().getId() == selectedMenuItem.getId()).findFirst(); int currentQtyInCart = existingOrderItemOpt.map(OrderItem::getQuantity).orElse(0); if (currentQtyInCart + quantity > selectedMenuItem.getStock()) { showWarning("Not enough stock for " + selectedMenuItem.getName() + ". Available: " + selectedMenuItem.getStock() + (currentQtyInCart > 0 ? ", In Cart: " + currentQtyInCart : "") + ", Requested: " + quantity); return; } if (existingOrderItemOpt.isPresent()) { existingOrderItemOpt.get().setQuantity(currentQtyInCart + quantity); } else { currentOrderItems.add(new OrderItem(selectedMenuItem, quantity)); } updateOrderSummary(); }
    private void updateCartItemQuantity(int change) { int selectedCartRow = tblOrderCart.getSelectedRow(); if (selectedCartRow < 0) { showWarning("Select an item from the cart."); return; } int modelRowIndex = selectedCartRow; if(tblOrderCart.getRowSorter() != null){ try { modelRowIndex = tblOrderCart.convertRowIndexToModel(selectedCartRow); } catch (IndexOutOfBoundsException ignore) { return; } } if(modelRowIndex >= currentOrderItems.size() || modelRowIndex < 0) return; OrderItem orderItemToUpdate = currentOrderItems.get(modelRowIndex); int newQuantity = orderItemToUpdate.getQuantity() + change; if (newQuantity <= 0) { currentOrderItems.remove(modelRowIndex); } else { if (change > 0) { try { MenuItem dbItem = menuItemDAO.getMenuItemById(orderItemToUpdate.getMenuItem().getId()); if (dbItem == null || newQuantity > dbItem.getStock()) { showWarning("Not enough stock for " + (dbItem != null ? dbItem.getName() : "item") + ". Available: " + (dbItem != null ? dbItem.getStock() : "N/A")); return; } } catch (SQLException e) { showError("Error checking stock: " + e.getMessage()); e.printStackTrace(); return; } } orderItemToUpdate.setQuantity(newQuantity); } updateOrderSummary(); if (!currentOrderItems.isEmpty()) { int newSelection = Math.min(modelRowIndex, currentOrderItems.size() -1); if (newSelection >=0 && newSelection < tblOrderCart.getRowCount()) { try { tblOrderCart.setRowSelectionInterval(tblOrderCart.convertRowIndexToView(newSelection), tblOrderCart.convertRowIndexToView(newSelection)); } catch (IndexOutOfBoundsException ignore) { tblOrderCart.clearSelection();} } else tblOrderCart.clearSelection(); } }
    private void removeSelectedItemFromCart() { int selectedCartRow = tblOrderCart.getSelectedRow(); if (selectedCartRow < 0) { showWarning("Select an item from the cart to remove."); return; } int modelRowIndex = selectedCartRow; if(tblOrderCart.getRowSorter() != null){ try { modelRowIndex = tblOrderCart.convertRowIndexToModel(selectedCartRow); } catch (IndexOutOfBoundsException ignore) { return; } } if(modelRowIndex >= currentOrderItems.size() || modelRowIndex < 0) return; currentOrderItems.remove(modelRowIndex); updateOrderSummary(); }
    private void clearCartAction(){ if (!currentOrderItems.isEmpty()) { int confirm = JOptionPane.showConfirmDialog(this, "Are you sure you want to clear the cart?", "Confirm Clear Cart", JOptionPane.YES_NO_OPTION); if (confirm == JOptionPane.YES_OPTION) { currentOrderItems.clear(); updateOrderSummary(); } } }
    private void updateOrderSummary() { orderCartModel.setRowCount(0); double grandTotal = 0; for (OrderItem oi : currentOrderItems) { grandTotal += oi.getTotalPrice(); orderCartModel.addRow(new Object[]{ oi.getMenuItem().getName(), oi.getQuantity(), String.format("%.2f", oi.getPriceAtOrderTime()), String.format("%.2f", oi.getTotalPrice()) }); } lblTotalPrice.setText(String.format("Total: $%.2f", grandTotal)); }
    private void placeOrderAction() { if (currentOrderItems.isEmpty()) { showWarning("Order cart is empty."); return; } Integer tableNo; try { spnTableNumberForOrder.commitEdit(); tableNo = (Integer) spnTableNumberForOrder.getValue(); if (tableNo <= 0) { showWarning("Please select a valid table number."); spnTableNumberForOrder.requestFocusInWindow(); return; } } catch (java.text.ParseException e) { showWarning("Invalid table number."); spnTableNumberForOrder.requestFocusInWindow(); e.printStackTrace(); return; } double total = calculateGrandTotal(); int confirm = JOptionPane.showConfirmDialog(this, "Confirm placing the order for Table " + tableNo + "?\nTotal: " + String.format("$%.2f", total), "Confirm Order", JOptionPane.YES_NO_OPTION); if (confirm == JOptionPane.YES_OPTION) { try { int orderId = orderDAO.placeOrder(this.waiter, this.currentOrderItems, tableNo); showMessage("Order (ID: " + orderId + ") placed successfully for Table " + tableNo + "!"); currentOrderItems.clear(); updateOrderSummary(); loadMenuItems(); loadActiveOrders(); spnTableNumberForOrder.setValue(1); } catch (SQLException e) { showError("Error placing order: " + e.getMessage() + "\nPlease check item stocks and try again."); e.printStackTrace(); loadMenuItems(); } } }
    private double calculateGrandTotal(){ return currentOrderItems.stream().mapToDouble(OrderItem::getTotalPrice).sum(); }
    private void filterReservationsInTableAction() { String searchTerm = txtSearchReservation.getText().trim(); if (reservationSorter == null) { showWarning("Sorter not ready."); return; } if (searchTerm.isEmpty()) { reservationSorter.setRowFilter(null); } else { try { reservationSorter.setRowFilter(RowFilter.regexFilter("(?i)" + searchTerm, 2, 3)); } catch (java.util.regex.PatternSyntaxException pse) { showWarning("Invalid search pattern."); } } if (tblReservations.getRowCount() == 0 && !searchTerm.isEmpty()) { showMessage("No matching reservations found in the list."); } }
    private void useSelectedReservationForOrder() { int viewRow = tblReservations.getSelectedRow(); if (viewRow < 0) { showWarning("Please select a reservation."); return; } int modelRow = tblReservations.convertRowIndexToModel(viewRow); Object tableNumObj = reservationsModel.getValueAt(modelRow, 5); if (tableNumObj != null && !tableNumObj.toString().equalsIgnoreCase("Any")) { try { int tableNumber = Integer.parseInt(tableNumObj.toString()); spnTableNumberForOrder.setValue(tableNumber); showMessage("Table number " + tableNumber + " selected."); mainTabbedPane.setSelectedIndex(0); } catch (NumberFormatException e) { showWarning("Invalid table number in reservation data."); } } else { showMessage("No specific table assigned. Assign manually."); mainTabbedPane.setSelectedIndex(0); spnTableNumberForOrder.requestFocusInWindow(); } }
    private Order getSelectedActiveOrderFromTable() { int viewRow = tblActiveOrders.getSelectedRow(); if (viewRow < 0) { return null; } int modelRow = tblActiveOrders.convertRowIndexToModel(viewRow); try { int orderId = (int) activeOrdersModel.getValueAt(modelRow, 0); String status = (String) activeOrdersModel.getValueAt(modelRow, 3); Integer tableNumber = null; Object tableObj = activeOrdersModel.getValueAt(modelRow, 1); if(tableObj != null && !tableObj.toString().equals("-") && !tableObj.toString().isEmpty()){ try { tableNumber = Integer.parseInt(tableObj.toString()); } catch (NumberFormatException ignore) {} } double totalAmount = 0.0; Object amountObj = activeOrdersModel.getValueAt(modelRow, 4); if (amountObj != null) { try { totalAmount = Double.parseDouble(amountObj.toString().replace(',', '.')); } catch (NumberFormatException ignore) {} } Order simpleOrder = new Order(orderId, waiter.getId(), null, status, totalAmount, null); simpleOrder.setTableNumber(tableNumber); return simpleOrder; } catch (Exception e) { showError("Error processing selected order data: " + e.getMessage()); e.printStackTrace(); return null; } }
    private void updateSelectedOrderStatus(String newStatus) { Order selectedOrder = getSelectedActiveOrderFromTable(); if (selectedOrder == null) { showWarning("Please select an order from the 'My Active Orders' list first."); return; } String currentStatus = selectedOrder.getStatus() != null ? selectedOrder.getStatus() : ""; if (currentStatus.equalsIgnoreCase("Cancelled") || currentStatus.equalsIgnoreCase("Completed")) { showWarning("Cannot change status of a 'Completed' or 'Cancelled' order."); return; } if (currentStatus.equalsIgnoreCase(newStatus)) { showMessage("Order (ID: " + selectedOrder.getOrderId() + ") is already marked as '" + newStatus + "'."); return; } int confirm = JOptionPane.showConfirmDialog(this, "Mark Order ID " + selectedOrder.getOrderId() + " (Table: " + (selectedOrder.getTableNumber() != null ? selectedOrder.getTableNumber() : "N/A") + ") as '" + newStatus + "'?", "Confirm Status Change", JOptionPane.YES_NO_OPTION); if (confirm == JOptionPane.YES_OPTION) { try { if (orderDAO.updateOrderStatus(selectedOrder.getOrderId(), newStatus)) { showMessage("Order " + selectedOrder.getOrderId() + " status updated to '" + newStatus + "'."); loadActiveOrders(); } else { showError("Failed to update order status in database for Order ID: " + selectedOrder.getOrderId() + ". Order might not exist or status unchanged."); } } catch (SQLException e) { showError("Database error updating order status: " + e.getMessage()); e.printStackTrace(); } } }
    private void reportIssueForSelectedOrder() { Order selectedOrder = getSelectedActiveOrderFromTable(); if (selectedOrder == null) { showWarning("Please select an order first."); return; } String currentStatus = selectedOrder.getStatus() != null ? selectedOrder.getStatus() : ""; if (currentStatus.equalsIgnoreCase("Cancelled") || currentStatus.equalsIgnoreCase("Completed")) { showWarning("Cannot report issue for a 'Completed' or 'Cancelled' order."); return; } String issueNote = JOptionPane.showInputDialog(this, "Describe the issue for Order ID " + selectedOrder.getOrderId() + " (e.g., 'Missing item: Pizza'):", "Report Issue", JOptionPane.PLAIN_MESSAGE); if (issueNote != null && !issueNote.trim().isEmpty()) { System.out.println("Issue reported for Order ID " + selectedOrder.getOrderId() + ": " + issueNote); showMessage("Issue reported for Order ID " + selectedOrder.getOrderId() + ".\nPlease inform the manager or kitchen."); } else if (issueNote != null) { showWarning("Issue description cannot be empty."); } }
    private void logoutAction(ActionEvent e) { int confirm = JOptionPane.showConfirmDialog(this, "Are you sure you want to logout?", "Confirm Logout", JOptionPane.YES_NO_OPTION); if (confirm == JOptionPane.YES_OPTION) { performLogout(); } }
    private void performLogout() { this.dispose(); SwingUtilities.invokeLater(() -> { new LoginFrame().setVisible(true); }); }
    private void openChangePasswordDialogForWaiterAction(ActionEvent e) { openChangePasswordDialogForWaiter(); }
    private void openChangePasswordDialogForWaiter() { JPanel panel = new JPanel(new GridLayout(0, 2, 10, 10)); JPasswordField oldPasswordField = new JPasswordField(15); JPasswordField newPasswordField = new JPasswordField(15); JPasswordField confirmPasswordField = new JPasswordField(15); panel.add(new JLabel("Current Password:")); panel.add(oldPasswordField); panel.add(new JLabel("New Password:")); panel.add(newPasswordField); panel.add(new JLabel("Confirm New Password:")); panel.add(confirmPasswordField); int result = JOptionPane.showConfirmDialog(this, panel, "Change Password", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE); if (result == JOptionPane.OK_OPTION) { String oldPass = new String(oldPasswordField.getPassword()); String newPass = new String(newPasswordField.getPassword()); String confirmPass = new String(confirmPasswordField.getPassword()); if (oldPass.isEmpty() || newPass.isEmpty() || confirmPass.isEmpty()) { showWarning("All password fields are required."); return; } if (this.waiter == null || !this.waiter.getPassword().equals(oldPass)) { showError("Incorrect current password."); return; } if (!newPass.equals(confirmPass)) { showError("New passwords do not match."); return; } if (newPass.length() < 4) { showWarning("New password must be at least 4 characters long."); return; } try { if (staffDAO.updateStaffPassword(this.waiter.getId(), newPass)) { showMessage("Password changed. It will be active on next login."); this.waiter = new Waiter(this.waiter.getId(), this.waiter.getName(), this.waiter.getPhone(), newPass, this.waiter.getShift()); } else { showError("Failed to change password (DB error)."); } } catch (SQLException ex) { showError("Database error changing password: " + ex.getMessage()); ex.printStackTrace(); } } }

    // Yardımcı Metotlar
    private void showMessage(String message) { JOptionPane.showMessageDialog(this, message, "Information", JOptionPane.INFORMATION_MESSAGE); }
    private void showWarning(String message) { JOptionPane.showMessageDialog(this, message, "Warning", JOptionPane.WARNING_MESSAGE); }
    private void showError(String message) { JOptionPane.showMessageDialog(this, message, "Error", JOptionPane.ERROR_MESSAGE); }

} // End of WaiterFrame class