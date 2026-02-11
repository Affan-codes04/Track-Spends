package com.example.trackspends.model;

import java.util.Date;

public class Transaction {
    private String id;
    private double amount;
    private String name;
    private String type;
    private String category;
    private Date date;
    private String raw;

    // Default constructor for Firestore
    public Transaction() {}

    public Transaction(String id, double amount, String name, String type, String category, Date date, String raw) {
        this.id = id;
        this.amount = amount;
        this.name = name;
        this.type = type;
        this.category = category;
        this.date = date;
        this.raw = raw;
    }

    // Getters and setters
    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public double getAmount() { return amount; }
    public void setAmount(double amount) { this.amount = amount; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }

    public String getType() { return type; }
    public void setType(String type) { this.type = type; }

    public Date getDate() { return date; }
    public void setDate(Date date) { this.date = date; }

    public String getRaw() { return raw; }
    public void setRaw(String raw) { this.raw = raw; }
}