package com.dsce.aiml.orderassistant.agent;

import com.dsce.aiml.orderassistant.model.PendingAction;
import com.dsce.aiml.orderassistant.model.ToolResult;

import java.util.List;

/**
 * Strategy interface for reasoning over a customer message and current tool observations.
 */
public interface ToolPlanner {
    PlanStep planNext(String userMessage,
                      List<ToolResult> observations,
                      PendingAction pendingAction,
                      String lastOrderId);

    default PlanStep planNext(String userMessage,
                              List<ToolResult> observations,
                              PendingAction pendingAction,
                              String lastOrderId,
                              String lastProductId) {
        return planNext(userMessage, observations, pendingAction, lastOrderId);
    }
}
