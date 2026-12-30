package com.dsce.aiml.orderassistant.model;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Standardized outcome returned by any Tool execution.
 */
public class ToolResult {
    private final boolean success;
    private final String toolName;
    private final String message;
    private final Map<String, String> data;

    public ToolResult(boolean success, String toolName, String message, Map<String, String> data) {
        this.success = success;
        this.toolName = toolName;
        this.message = message;
        this.data = data == null
                ? Collections.emptyMap()
                : Collections.unmodifiableMap(new LinkedHashMap<>(data));
    }

    public boolean isSuccess() {
        return success;
    }

    public String getToolName() {
        return toolName;
    }

    public String getMessage() {
        return message;
    }

    public Map<String, String> getData() {
        return data;
    }
}
