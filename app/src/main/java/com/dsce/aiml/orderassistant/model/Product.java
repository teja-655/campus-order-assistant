package com.dsce.aiml.orderassistant.model;

import java.util.Locale;

/**
 * Represents a product available in the Campus Store catalog.
 * Demonstrates encapsulation and constructor chaining using this(...).
 */
public class Product {
    private final String id;
    private final String name;
    private final String category;
    private final double price;
    private int stock;
    private final String description;

    public Product(String id, String name, double price) {
        this(id, name, "General", price, 10, name);
    }

    public Product(String id, String name, String category, double price, int stock) {
        this(id, name, category, price, stock, name + " - " + category);
    }

    public Product(String id, String name, String category, double price, int stock, String description) {
        if (id == null || id.trim().isEmpty()) {
            throw new IllegalArgumentException("Product id cannot be empty");
        }
        if (name == null || name.trim().isEmpty()) {
            throw new IllegalArgumentException("Product name cannot be empty");
        }
        if (price < 0) {
            throw new IllegalArgumentException("Product price cannot be negative");
        }
        if (stock < 0) {
            throw new IllegalArgumentException("Product stock cannot be negative");
        }
        this.id = id.trim().toUpperCase(Locale.ROOT);
        this.name = name.trim();
        this.category = (category == null || category.trim().isEmpty()) ? "General" : category.trim();
        this.price = price;
        this.stock = stock;
        this.description = (description == null || description.trim().isEmpty()) ? this.name : description.trim();
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getCategory() {
        return category;
    }

    public double getPrice() {
        return price;
    }

    public int getStock() {
        return stock;
    }

    public void setStock(int stock) {
        if (stock < 0) {
            throw new IllegalArgumentException("Stock cannot be negative");
        }
        this.stock = stock;
    }

    public String getDescription() {
        return description;
    }

    public boolean isInStock(int quantity) {
        return quantity > 0 && stock >= quantity;
    }

    public String formatSummary() {
        return String.format(Locale.US, "%s (%s) - Rs. %.0f | Stock: %d",
                name, id, price, stock);
    }
}
