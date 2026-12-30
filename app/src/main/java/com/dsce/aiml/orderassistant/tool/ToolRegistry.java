package com.dsce.aiml.orderassistant.tool;

import com.dsce.aiml.orderassistant.exception.AssistantException;
import com.dsce.aiml.orderassistant.exception.InvalidToolInputException;
import com.dsce.aiml.orderassistant.model.ToolResult;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Maps tool names to Tool instances and dispatches tool executions polymorphically
 * while recording every call in an audit log.
 */
public class ToolRegistry {
    private final Map<String, Tool> tools = new LinkedHashMap<>();
    private final List<String> auditLog = new ArrayList<>();
    private final Consumer<String> auditConsumer;

    public ToolRegistry(List<Tool> registeredTools) {
        this(registeredTools, null);
    }

    public ToolRegistry(List<Tool> registeredTools, Consumer<String> auditConsumer) {
        if (registeredTools != null) {
            for (Tool tool : registeredTools) {
                tools.put(tool.name(), tool);
            }
        }
        this.auditConsumer = auditConsumer;
    }

    public ToolResult run(String toolName, Map<String, String> input) throws AssistantException {
        if (toolName == null || toolName.trim().isEmpty()) {
            throw new InvalidToolInputException("Tool name cannot be empty.");
        }
        Tool tool = tools.get(toolName.trim());
        if (tool == null) {
            recordAudit("REJECTED " + toolName + " -> unknown tool");
            throw new InvalidToolInputException("Unknown tool: " + toolName);
        }

        try {
            ToolResult result = tool.execute(input);
            recordAudit("OK " + tool.name() + "(" + formatArgs(input) + ")");
            return result;
        } catch (AssistantException ex) {
            recordAudit("ERROR " + tool.name() + "(" + formatArgs(input) + ") -> " + ex.getMessage());
            throw ex;
        }
    }

    public List<Tool> getAllTools() {
        return Collections.unmodifiableList(new ArrayList<>(tools.values()));
    }

    public List<String> getAuditLog() {
        return Collections.unmodifiableList(new ArrayList<>(auditLog));
    }

    public void clearAuditLog() {
        auditLog.clear();
    }

    private void recordAudit(String entry) {
        String time = new SimpleDateFormat("HH:mm:ss", Locale.US).format(new Date());
        String stamped = "[" + time + "] " + entry;
        auditLog.add(stamped);
        if (auditConsumer != null) {
            auditConsumer.accept(stamped);
        }
    }

    private String formatArgs(Map<String, String> input) {
        if (input == null || input.isEmpty()) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        for (Map.Entry<String, String> entry : input.entrySet()) {
            if (sb.length() > 0) {
                sb.append(", ");
            }
            sb.append(entry.getKey()).append("=").append(entry.getValue());
        }
        return sb.toString();
    }
}
