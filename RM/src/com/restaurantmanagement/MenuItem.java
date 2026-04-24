package com.restaurantmanagement;

public class MenuItem {
    private int id;
    private String name;
    private String description;
    private double price;
    private String category;
    private int cookingTime;
    private int stock;

    public MenuItem(int id, String name, String description, double price, String category, int cookingTime, int stock) {
        this.id = id;
        this.name = name;
        this.description = description;
        this.price = price;
        this.category = category;
        this.cookingTime = cookingTime;
        this.stock = stock;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public double getPrice() { return price; }
    public void setPrice(double price) { this.price = price; }
    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }
    public int getCookingTime() { return cookingTime; }
    public void setCookingTime(int cookingTime) { this.cookingTime = cookingTime; }
    public int getStock() { return stock; }
    public void setStock(int stock) { this.stock = stock; }
}