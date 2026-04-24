package com.restaurantmanagement;

import java.time.LocalDateTime;
import java.util.List;

public class Order {
    private int orderId;
    private int staffId;
    private Integer tableNumber; // *** Integer olmalı ***
    private LocalDateTime orderTime;
    private String status;
    private double totalAmount;
    private List<OrderItem> items;

    public Order(int orderId, int staffId, LocalDateTime orderTime, String status, double totalAmount, List<OrderItem> items) {
        this.orderId = orderId;
        this.staffId = staffId;
        this.orderTime = orderTime;
        this.status = status;
        this.totalAmount = totalAmount;
        this.items = items;
        // tableNumber burada set EDİLMEZ, ayrıca set edilmeli
    }

    // --- Getter ve Setter'lar ---
    public int getOrderId() { return orderId; }
    public void setOrderId(int orderId) { this.orderId = orderId; }
    public int getStaffId() { return staffId; }
    public void setStaffId(int staffId) { this.staffId = staffId; }

    // *** BU METOTLARIN VAR VE DOĞRU OLDUĞUNDAN EMİN OL ***
    public Integer getTableNumber() { return tableNumber; }
    public void setTableNumber(Integer tableNumber) { this.tableNumber = tableNumber; }
    // *******************************************************

    public LocalDateTime getOrderTime() { return orderTime; }
    public void setOrderTime(LocalDateTime orderTime) { this.orderTime = orderTime; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public double getTotalAmount() { return totalAmount; }
    public void setTotalAmount(double totalAmount) { this.totalAmount = totalAmount; }
    public List<OrderItem> getItems() { return items; }
    public void setItems(List<OrderItem> items) { this.items = items; }
}