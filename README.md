# Restaurant Management System 🍽️

> A comprehensive, role-based desktop application built with **Java Swing** and **JDBC**, implementing the **Data Access Object (DAO)** design pattern for a robust MySQL database integration.

## 🌟 Overview

This project is a fully functional Restaurant Management System. It provides a complete end-to-end solution for managing daily restaurant operations, including order processing, menu management, staff administration, table reservations, and financial tracking (expenses). 

The application is designed to demonstrate strong **Object-Oriented Programming (OOP)** principles, clear architectural separation, and thread-safe GUI development in Java.

## ✨ Key Features

*   **Role-Based Access Control (RBAC):** Distinct dashboards and permissions for `Manager` and `Waiter` roles. Secure login system overriding access to sensitive operations.
*   **Order & Table Management:** Real-time tracking of table status, order processing, dynamic total calculations, and lifecycle management (Pending -> Preparing -> Ready -> Completed).
*   **Menu Management:** Full CRUD (Create, Read, Update, Delete) operations for menu items including stock tracking and cooking times.
*   **Reservation System:** Schedule, confirm, cancel, and manage table reservations with customer details and timing conflicts.
*   **Financial Tracking:** Expense recording and monitoring for the restaurant's operational costs.
*   **Automated Database Initialization:** The application intelligently checks for required MySQL database schemas and automatically seeds default administrative accounts and menus on the first launch.

## 🛠️ Tech Stack & Architecture

*   **Language:** Java (JDK 8+)
*   **GUI Framework:** Java Swing
*   **Database:** MySQL (Configured for remote cloud hosting)
*   **Database Connectivity:** JDBC (Java Database Connectivity)
*   **Architecture Pattern:** DAO (Data Access Object)
*   **Build System:** Apache Ant (NetBeans project structure)

### 📐 Software Engineering Practices Showcased

1.  **DAO Design Pattern:** Complete separation of business logic and data access layers. Entities (`Staff`, `Order`, `Reservation`, `MenuItem`, `Expense`) have dedicated DAOs (`StaffDAO.java`, `OrderDAO.java`, etc.) encapsulating all SQL queries.
2.  **Object-Oriented Design:** 
    *   **Inheritance & Polymorphism:** Base `Staff` class extended by specialized `Manager` and `Waiter` entities.
    *   **Encapsulation:** Strict use of private fields, getters/setters, and immutable properties where applicable.
3.  **Concurrency & Thread Safety:**
    *   Utilizing `SwingUtilities.invokeLater()` to ensure thread-safe UI rendering and updates on the Event Dispatch Thread (EDT).
    *   Handling database I/O independently from the main UI thread to prevent application freezing.
4.  **Resource & Exception Management:** 
    *   Implementation of `try-with-resources` blocks to ensure automatic closure of `ResultSet`, `Statement`, and `Connection` objects, preventing memory and connection leaks.
    *   Robust SQL exception catching and user-friendly GUI error dialogues (`JOptionPane`).

## 📁 Project Structure

```text
RM/src/com/restaurantmanagement/
├── RestaurantManagement.java  # Main application entry point & DB Setup
├── Config.java                # Application-wide configuration and constants
├── OnlineDB.java              # Database connection singleton / factory
├── DatabaseManager.java       # DDL and schema initialization logic
│
├── *Entity Classes*           # (POJOs representing DB tables)
│   ├── Staff.java, Manager.java, Waiter.java
│   ├── MenuItem.java, Expense.java
│   └── Order.java, OrderItem.java, Reservation.java
│
├── *DAO Classes*              # (Data Access Layer)
│   ├── StaffDAO.java, MenuItemDAO.java, ExpenseDAO.java
│   └── OrderDAO.java, ReservationDAO.java
│
└── *GUI Classes*              # (Presentation Layer - Swing)
    ├── LoginFrame.java
    ├── ManagerFrame.java
    └── WaiterFrame.java
```

## 🚀 Running the Application

### Prerequisites
*   Java Development Kit (JDK) 8 or higher.
*   The MySQL JDBC Driver (`mysql-connector-java.jar`) must be included in your classpath.

### Execution
1.  Clone the repository.
2.  Open the project in **Apache NetBeans** (or any IDE supporting Ant builds).
3.  Build the project to resolve dependencies.
4.  Run `RestaurantManagement.java`. 

*Note: The application requires an active internet connection as it connects to a remote MySQL database configured in `OnlineDB.java`.*

## 📸 Default Credentials

Upon the very first execution, the system creates the following default accounts if the database is empty:

*   **Manager / Admin:**
    *   **Phone / ID:** `admin`
    *   **Password:** `admin123`
*   **Waiter:**
    *   **Phone / ID:** `waiter1`
    *   **Password:** `waiter123`

---
*Developed as a showcase of Java Software Construction, Architectural Design, and Desktop GUI Development capabilities.*
