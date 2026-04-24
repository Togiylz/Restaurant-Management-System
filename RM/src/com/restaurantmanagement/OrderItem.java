package com.restaurantmanagement;

public class OrderItem {
    private int orderItemId; 
    private int orderId;     
    private MenuItem menuItem;
    private int quantity;
    private double priceAtOrderTime;

    public OrderItem(MenuItem menuItem, int quantity) {
        this.menuItem = menuItem;
        this.quantity = quantity;
        if (menuItem != null) { // Null check eklendi
            this.priceAtOrderTime = menuItem.getPrice();
        }
    }

    public OrderItem(int orderItemId, int orderId, MenuItem menuItem, int quantity, double priceAtOrderTime) {
        this.orderItemId = orderItemId;
        this.orderId = orderId;
        this.menuItem = menuItem;
        this.quantity = quantity;
        this.priceAtOrderTime = priceAtOrderTime;
    }

    public int getOrderItemId() { return orderItemId; }
    public void setOrderItemId(int orderItemId) { this.orderItemId = orderItemId; }
    public int getOrderId() { return orderId; }
    public void setOrderId(int orderId) { this.orderId = orderId; }
    public MenuItem getMenuItem() { return menuItem; }
    public void setMenuItem(MenuItem menuItem) { this.menuItem = menuItem; }
    public int getQuantity() { return quantity; }
    public void setQuantity(int quantity) { if(quantity >=0) this.quantity = quantity; }
    public double getPriceAtOrderTime() { return priceAtOrderTime; }
    public void setPriceAtOrderTime(double priceAtOrderTime) { this.priceAtOrderTime = priceAtOrderTime; }

    public double getTotalPrice() {
        return this.priceAtOrderTime * this.quantity;
    }
}