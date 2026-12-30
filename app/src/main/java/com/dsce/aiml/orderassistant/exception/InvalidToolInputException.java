package com.dsce.aiml.orderassistant.exception;

/**
 * Thrown when tool arguments are missing, blank, or invalid.
 */
public class InvalidToolInputException extends AssistantException {
    public InvalidToolInputException(String message) {
        super(message);
    }
}
