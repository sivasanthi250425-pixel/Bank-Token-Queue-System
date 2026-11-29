package model;

import java.time.LocalDateTime;

/**
 * Inheritance: Customer is a specialised Person.
 * Encapsulation: all fields are private and changed through validated setters.
 */
public class Customer extends Person {
    private int customerId;
    private LocalDateTime createdAt;

    public Customer(String name, String phone) {
        super(name, phone);
    }

    public Customer(int customerId, String name, String phone, LocalDateTime createdAt) {
        this(name, phone);
        setCustomerId(customerId);
        this.createdAt = createdAt;
    }

    public int getCustomerId() {
        return customerId;
    }

    public void setCustomerId(int customerId) {
        if (customerId < 0) {
            throw new IllegalArgumentException("Customer id cannot be negative.");
        }
        this.customerId = customerId;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    @Override
    public String getDisplayName() {
        return getName();
    }

    @Override
    public String toString() {
        return getDisplayName();
    }
}
