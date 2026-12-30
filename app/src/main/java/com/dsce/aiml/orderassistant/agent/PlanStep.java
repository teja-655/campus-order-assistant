package com.dsce.aiml.orderassistant.agent;

import com.dsce.aiml.orderassistant.model.PendingAction;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * One step returned by ToolPlanner during the Reason-Act-Observe agent loop.
 */
public class PlanStep {
    public enum StepType {
        CALL_TOOL,
        ASK_CONFIRMATION,
        FINAL_REPLY
    }

    private final StepType stepType;
    private final ToolCall toolCall;
    private final PendingAction pendingAction;
    private final String replyText;
    private final List<String> quickReplies;

    private PlanStep(StepType stepType, ToolCall toolCall, PendingAction pendingAction,
                     String replyText, List<String> quickReplies) {
        this.stepType = stepType;
        this.toolCall = toolCall;
        this.pendingAction = pendingAction;
        this.replyText = replyText;
        this.quickReplies = quickReplies == null
                ? Collections.emptyList()
                : Collections.unmodifiableList(new ArrayList<>(quickReplies));
    }

    public static PlanStep callTool(ToolCall toolCall) {
        return new PlanStep(StepType.CALL_TOOL, toolCall, null, null, null);
    }

    public static PlanStep askConfirmation(PendingAction pendingAction) {
        return new PlanStep(StepType.ASK_CONFIRMATION, null, pendingAction,
                pendingAction.getConfirmationPrompt(), null);
    }

    public static PlanStep reply(String replyText) {
        return new PlanStep(StepType.FINAL_REPLY, null, null, replyText, null);
    }

    public static PlanStep reply(String replyText, List<String> quickReplies) {
        return new PlanStep(StepType.FINAL_REPLY, null, null, replyText, quickReplies);
    }

    public StepType getStepType() {
        return stepType;
    }

    public ToolCall getToolCall() {
        return toolCall;
    }

    public PendingAction getPendingAction() {
        return pendingAction;
    }

    public String getReplyText() {
        return replyText;
    }

    public List<String> getQuickReplies() {
        return quickReplies;
    }
}
