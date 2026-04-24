package com.restaurantmanagement;

public class Manager extends Staff {
    public Manager(int id, String name, String phone, String password) {
        super(id, name, phone, password);
    }

    @Override
    public String getRole() {
        return "Manager";
    }
}