package com.restaurantmanagement;

import java.time.LocalDateTime;

public class Reservation {
    private int reservationId;
    private String customerName;
    private String customerPhone;
    private Integer tableNumber;
    private LocalDateTime reservationTime;
    private int numberOfGuests;
    private String status;
    private int staffId;
    private String notes;

    public Reservation(String customerName, String customerPhone, Integer tableNumber,
                       LocalDateTime reservationTime, int numberOfGuests, String status, int staffId, String notes) {
        this.customerName = customerName; this.customerPhone = customerPhone; this.tableNumber = tableNumber;
        this.reservationTime = reservationTime; this.numberOfGuests = numberOfGuests; this.status = status;
        this.staffId = staffId; this.notes = notes;
    }

    public Reservation(int reservationId, String customerName, String customerPhone, Integer tableNumber,
                       LocalDateTime reservationTime, int numberOfGuests, String status, int staffId, String notes) {
        this(customerName, customerPhone, tableNumber, reservationTime, numberOfGuests, status, staffId, notes);
        this.reservationId = reservationId;
    }

    // Tüm Getter ve Setter'lar...
    public int getReservationId() { return reservationId; }
    public void setReservationId(int reservationId) { this.reservationId = reservationId; }
    public String getCustomerName() { return customerName; }
    public void setCustomerName(String customerName) { this.customerName = customerName; }
    public String getCustomerPhone() { return customerPhone; }
    public void setCustomerPhone(String customerPhone) { this.customerPhone = customerPhone; }
    public Integer getTableNumber() { return tableNumber; }
    public void setTableNumber(Integer tableNumber) { this.tableNumber = tableNumber; }
    public LocalDateTime getReservationTime() { return reservationTime; }
    public void setReservationTime(LocalDateTime reservationTime) { this.reservationTime = reservationTime; }
    public int getNumberOfGuests() { return numberOfGuests; }
    public void setNumberOfGuests(int numberOfGuests) { this.numberOfGuests = numberOfGuests; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public int getStaffId() { return staffId; }
    public void setStaffId(int staffId) { this.staffId = staffId; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
}