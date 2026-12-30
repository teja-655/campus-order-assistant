package com.dsce.aiml.orderassistant.exception;

/**
 * Thrown when requested order quantity exceeds available inventory.
 */
public class OutOfStockException extends AssistantException {
    private final String productName;
    private final int availableStock;

    public OutOfStockException(String productName, int availableStock, int requestedQuantity) {
        super(productName + " has only " + availableStock
                + " unit(s) available (requested " + requestedQuantity + ").");
        this.productName = productName;
        this.availableStock = availableStock;
    }

    public String getProductName() {
        return productName;
    }

    public int getAvailableStock() {
        return availableStock;
    }
}
