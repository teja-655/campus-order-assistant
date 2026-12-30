package com.dsce.aiml.orderassistant.model;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Guardrail object representing a sensitive action waiting for explicit user confirmation.
 */
public class PendingAction {
    public enum ActionType {
        PLACE_ORDER,
        CANCEL_ORDER,
        PROCESS_REFUND
    }

    private final ActionType actionType;
    private final String toolName;
    private final Map<String, String> parameters;
    private final String confirmationPrompt;

    public PendingAction(ActionType actionType, String toolName,
                         Map<String, String> parameters, String confirmationPrompt) {
        this.actionType = actionType;
        this.toolName = toolName;
        this.parameters = parameters == null
                ? Collections.emptyMap()
                : Collections.unmodifiableMap(new LinkedHashMap<>(parameters));
        this.confirmationPrompt = confirmationPrompt;
    }

    public ActionType getActionType() {
        return actionType;
    }

    public String getToolName() {
        return toolName;
    }

    public Map<String, String> getParameters() {
        return parameters;
    }

    public String getConfirmationPrompt() {
        return confirmationPrompt;
    }
}
