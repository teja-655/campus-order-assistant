package com.dsce.aiml.orderassistant.exception;

/**
 * Base user-defined checked exception for order assistant failures.
 */
public class AssistantException extends Exception {
    public AssistantException(String message) {
        super(message);
    }

    public AssistantException(String message, Throwable cause) {
        super(message, cause);
    }
}
