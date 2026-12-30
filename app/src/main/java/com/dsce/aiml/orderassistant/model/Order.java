package com.dsce.aiml.orderassistant.model;

import java.util.Locale;

/**
 * Represents a customer order in the Campus Store system.
 * Demonstrates encapsulation and constructor chaining using this(...).
 */
public class Order {
    private final String orderId;
    private final String productId;
    private final String productName;
    private final int quantity;
    private final double unitPrice;
    private final double totalAmount;
    private final String promoCode;
    private OrderStatus status;
    private final String createdDate;
    private final String expectedDeliveryDate;

    public Order(String orderId, String productId, String productName, int quantity,
                 double unitPrice, String createdDate, String expectedDeliveryDate) {
        this(orderId, productId, productName, quantity, unitPrice,
                OrderStatus.PLACED, createdDate, expectedDeliveryDate);
    }

    public Order(String orderId, String productId, String productName, int quantity,
                 double unitPrice, OrderStatus status, String createdDate, String expectedDeliveryDate) {
        this(orderId, productId, productName, quantity, unitPrice,
                unitPrice * quantity, "", status, createdDate, expectedDeliveryDate);
    }

    public Order(String orderId, String productId, String productName, int quantity,
                 double unitPrice, double totalAmount, String promoCode,
                 OrderStatus status, String createdDate, String expectedDeliveryDate) {
        if (orderId == null || orderId.trim().isEmpty()) {
            throw new IllegalArgumentException("Order ID cannot be empty");
        }
        if (quantity <= 0) {
            throw new IllegalArgumentException("Order quantity must be positive");
        }
        this.orderId = orderId.trim();
        this.productId = productId;
        this.productName = productName;
        this.quantity = quantity;
        this.unitPrice = unitPrice;
        this.totalAmount = totalAmount >= 0 ? totalAmount : (unitPrice * quantity);
        this.promoCode = promoCode == null ? "" : promoCode.trim().toUpperCase(Locale.ROOT);
        this.status = status == null ? OrderStatus.PLACED : status;
        this.createdDate = createdDate;
        this.expectedDeliveryDate = expectedDeliveryDate;
    }

    public String getOrderId() {
        return orderId;
    }

    public String getProductId() {
        return productId;
    }

    public String getProductName() {
        return productName;
    }

    public int getQuantity() {
        return quantity;
    }

    public double getUnitPrice() {
        return unitPrice;
    }

    public double getTotalAmount() {
        return totalAmount;
    }

    public String getPromoCode() {
        return promoCode;
    }

    public OrderStatus getStatus() {
        return status;
    }

    public void setStatus(OrderStatus status) {
        if (status == null) {
            throw new IllegalArgumentException("Order status cannot be null");
        }
        this.status = status;
    }

    public String getCreatedDate() {
        return createdDate;
    }

    public String getExpectedDeliveryDate() {
        return expectedDeliveryDate;
    }

    public boolean canCancel() {
        return status == OrderStatus.PLACED;
    }

    public boolean canRefund() {
        return status == OrderStatus.CANCELLED || status == OrderStatus.DELIVERED;
    }

    public boolean countsTowardSpend() {
        return status != OrderStatus.CANCELLED && status != OrderStatus.REFUNDED;
    }

    public boolean isInProgress() {
        return status == OrderStatus.PLACED || status == OrderStatus.SHIPPED;
    }

    public String formatSummary() {
        String promoSuffix = promoCode.isEmpty() ? "" : " [" + promoCode + "]";
        return String.format(Locale.US, "Order #%s: %dx %s | Rs. %.0f%s | %s (ETA: %s)",
                orderId, quantity, productName, totalAmount, promoSuffix, status.name(), expectedDeliveryDate);
    }
}
