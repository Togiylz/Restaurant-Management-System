package com.restaurantmanagement;

import java.time.LocalDate;

public class Expense {
    private int expenseId;
    private String description;
    private double amount;
    private LocalDate expenseDate; // Sadece Tarih yeterli olabilir
    private String category; // Opsiyonel
    private int staffId; // Kaydeden personel
    private String notes; // Opsiyonel

    // Constructor (Yeni Gider için)
    public Expense(String description, double amount, LocalDate expenseDate, String category, int staffId, String notes) {
        this.description = description;
        this.amount = amount;
        this.expenseDate = expenseDate;
        this.category = category;
        this.staffId = staffId;
        this.notes = notes;
    }

    // Constructor (DB'den Okuma için)
    public Expense(int expenseId, String description, double amount, LocalDate expenseDate, String category, int staffId, String notes) {
        this(description, amount, expenseDate, category, staffId, notes);
        this.expenseId = expenseId;
    }

    // --- Getter ve Setter'lar ---
    public int getExpenseId() { return expenseId; }
    public void setExpenseId(int expenseId) { this.expenseId = expenseId; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public double getAmount() { return amount; }
    public void setAmount(double amount) { this.amount = amount; }
    public LocalDate getExpenseDate() { return expenseDate; }
    public void setExpenseDate(LocalDate expenseDate) { this.expenseDate = expenseDate; }
    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }
    public int getStaffId() { return staffId; }
    public void setStaffId(int staffId) { this.staffId = staffId; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
}