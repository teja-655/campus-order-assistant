package com.dsce.aiml.orderassistant.model;

/**
 * Represents a product and quantity placed inside the shopping bag before checkout.
 */
public class CartItem {
    private final Product product;
    private int quantity;

    public CartItem(Product product, int quantity) {
        this.product = product;
        this.quantity = Math.max(1, quantity);
    }

    public Product getProduct() {
        return product;
    }

    public int getQuantity() {
        return quantity;
    }

    public void setQuantity(int quantity) {
        this.quantity = Math.max(1, quantity);
    }

    public double getSubtotal() {
        return product.getPrice() * quantity;
    }
}
