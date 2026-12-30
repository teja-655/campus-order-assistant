package com.dsce.aiml.orderassistant.tool;

import com.dsce.aiml.orderassistant.exception.AssistantException;
import com.dsce.aiml.orderassistant.model.ToolResult;

import java.util.Map;

/**
 * Common contract implemented by every backend store tool.
 * Demonstrates Java Interface and Dynamic Polymorphism.
 */
public interface Tool {
    String name();

    String description();

    ToolResult execute(Map<String, String> input) throws AssistantException;
}
