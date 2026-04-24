package com.restaurantmanagement;

public class Waiter extends Staff {
    private String shift;

    public Waiter(int id, String name, String phone, String password, String shift) {
        super(id, name, phone, password);
        this.shift = shift;
    }

    public String getShift() { return shift; }
    public void setShift(String shift) { this.shift = shift; }

    @Override
    public String getRole() {
        return "Waiter";
    }
}