package com.dsce.aiml.orderassistant.tool;

import com.dsce.aiml.orderassistant.exception.InvalidToolInputException;

import java.util.Map;

/**
 * Shared validation helpers for store tool implementations.
 */
public abstract class AbstractStoreTool implements Tool {
    protected String requireNonBlank(Map<String, String> input, String key) throws InvalidToolInputException {
        if (input == null) {
            throw new InvalidToolInputException("Missing input map for tool " + name());
        }
        String value = input.get(key);
        if (value == null || value.trim().isEmpty()) {
            throw new InvalidToolInputException("Missing required argument '" + key + "' for " + name());
        }
        return value.trim();
    }

    protected String optionalString(Map<String, String> input, String key, String fallback) {
        if (input == null) {
            return fallback;
        }
        String value = input.get(key);
        return (value == null || value.trim().isEmpty()) ? fallback : value.trim();
    }

    protected int parsePositiveInt(Map<String, String> input, String key, int defaultValue)
            throws InvalidToolInputException {
        if (input == null || !input.containsKey(key) || input.get(key) == null
                || input.get(key).trim().isEmpty()) {
            return defaultValue;
        }
        try {
            int parsed = Integer.parseInt(input.get(key).trim());
            if (parsed <= 0) {
                throw new InvalidToolInputException("Argument '" + key + "' must be positive, got: " + parsed);
            }
            return parsed;
        } catch (NumberFormatException ex) {
            throw new InvalidToolInputException("Argument '" + key + "' must be a valid integer.");
        }
    }
}
