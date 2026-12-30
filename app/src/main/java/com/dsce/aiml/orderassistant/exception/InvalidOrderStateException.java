package com.dsce.aiml.orderassistant.exception;

/**
 * Thrown when an operation is disallowed by the current order status
 * (for example, cancelling an already shipped order).
 */
public class InvalidOrderStateException extends AssistantException {
    public InvalidOrderStateException(String message) {
        super(message);
    }
}
