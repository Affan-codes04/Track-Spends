package com.example.trackspends.model;

public class Budget {
    private String category;
    private double limit;
    private double usedAmount;

    public Budget() {
        // Default constructor for Firestore
    }

    public Budget(String category, double limit, double usedAmount) {
        this.category = category;
        this.limit = limit;
        this.usedAmount = usedAmount;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public double getLimit() {
        return limit;
    }

    public void setLimit(double limit) {
        this.limit = limit;
    }

    public double getUsedAmount() {
        return usedAmount;
    }

    public void setUsedAmount(double usedAmount) {
        this.usedAmount = usedAmount;
    }
}