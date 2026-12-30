package com.dsce.aiml.orderassistant.agent;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Represents a structured tool invocation proposed by the planner.
 */
public class ToolCall {
    private final String toolName;
    private final Map<String, String> arguments;

    public ToolCall(String toolName, Map<String, String> arguments) {
        this.toolName = toolName;
        this.arguments = arguments == null
                ? Collections.emptyMap()
                : Collections.unmodifiableMap(new LinkedHashMap<>(arguments));
    }

    public String getToolName() {
        return toolName;
    }

    public Map<String, String> getArguments() {
        return arguments;
    }
}
