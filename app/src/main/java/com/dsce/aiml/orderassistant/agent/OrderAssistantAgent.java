package com.dsce.aiml.orderassistant.agent;

import com.dsce.aiml.orderassistant.exception.AssistantException;
import com.dsce.aiml.orderassistant.model.PendingAction;
import com.dsce.aiml.orderassistant.model.ToolResult;
import com.dsce.aiml.orderassistant.tool.ToolRegistry;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Executes the Reason-Act-Observe agent loop with MAX_STEPS cap,
 * tool argument validation, confirmation guardrails, context memory, and exception recovery.
 */
public class OrderAssistantAgent {
    public static final int MAX_STEPS = 5;

    private final ToolRegistry toolRegistry;
    private final ToolPlanner planner;
    private PendingAction pendingAction;
    private String lastOrderId;
    private String lastProductId;

    public OrderAssistantAgent(ToolRegistry toolRegistry, ToolPlanner planner) {
        this.toolRegistry = toolRegistry;
        this.planner = planner;
    }

    public AgentResponse handleUserMessage(String userMessage) {
        List<ToolResult> observations = new ArrayList<>();
        List<String> executedTools = new ArrayList<>();

        int steps = 0;
        while (steps++ < MAX_STEPS) {
            PlanStep step = planner.planNext(
                    userMessage, observations, pendingAction, lastOrderId, lastProductId);

            if (step.getStepType() == PlanStep.StepType.CALL_TOOL) {
                ToolCall call = step.getToolCall();
                executedTools.add(formatToolCall(call));
                try {
                    ToolResult result = toolRegistry.run(call.getToolName(), call.getArguments());
                    observations.add(result);
                    updateSessionMemory(result);
                } catch (AssistantException ex) {
                    pendingAction = null;
                    return new AgentResponse(
                            ex.getMessage(),
                            executedTools,
                            null,
                            Arrays.asList("Show Catalog", "Show My Orders", "Help"));
                }
            } else if (step.getStepType() == PlanStep.StepType.ASK_CONFIRMATION) {
                pendingAction = step.getPendingAction();
                return new AgentResponse(step.getReplyText(), executedTools, pendingAction);
            } else {
                pendingAction = null;
                return new AgentResponse(
                        step.getReplyText(), executedTools, null, step.getQuickReplies());
            }
        }

        pendingAction = null;
        return new AgentResponse(
                "Stopped after reaching the maximum step guardrail (" + MAX_STEPS + " steps).",
                executedTools,
                null);
    }

    public PendingAction getPendingAction() {
        return pendingAction;
    }

    public String getLastOrderId() {
        return lastOrderId;
    }

    public String getLastProductId() {
        return lastProductId;
    }

    public void resetSession() {
        pendingAction = null;
        lastOrderId = null;
        lastProductId = null;
    }

    private void updateSessionMemory(ToolResult result) {
        String orderId = result.getData().get("order_id");
        if (orderId != null && !orderId.trim().isEmpty()) {
            this.lastOrderId = orderId.trim();
        }
        String productId = result.getData().get("product_id");
        if (productId == null || productId.trim().isEmpty()) {
            productId = result.getData().get("top_product_id");
        }
        if (productId != null && !productId.trim().isEmpty()) {
            this.lastProductId = productId.trim();
        }
    }

    private String formatToolCall(ToolCall call) {
        StringBuilder sb = new StringBuilder(call.getToolName()).append("(");
        boolean first = true;
        for (String val : call.getArguments().values()) {
            if (!first) {
                sb.append(", ");
            }
            sb.append(val);
            first = false;
        }
        sb.append(")");
        return sb.toString();
    }
}
