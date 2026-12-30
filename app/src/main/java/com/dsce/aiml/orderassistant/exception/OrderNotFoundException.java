package com.dsce.aiml.orderassistant.exception;

/**
 * Thrown when an order or product identifier cannot be found.
 */
public class OrderNotFoundException extends AssistantException {
    public OrderNotFoundException(String message) {
        super(message);
    }
}
