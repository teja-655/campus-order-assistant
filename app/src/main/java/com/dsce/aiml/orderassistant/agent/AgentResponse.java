package com.dsce.aiml.orderassistant.agent;

import com.dsce.aiml.orderassistant.model.PendingAction;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Output of one turn of OrderAssistantAgent.
 */
public class AgentResponse {
    private final String reply;
    private final List<String> executedTools;
    private final PendingAction pendingAction;
    private final List<String> quickReplies;

    public AgentResponse(String reply, List<String> executedTools, PendingAction pendingAction) {
        this(reply, executedTools, pendingAction, Collections.emptyList());
    }

    public AgentResponse(String reply, List<String> executedTools,
                         PendingAction pendingAction, List<String> quickReplies) {
        this.reply = reply;
        this.executedTools = executedTools == null
                ? Collections.emptyList()
                : Collections.unmodifiableList(new ArrayList<>(executedTools));
        this.pendingAction = pendingAction;
        this.quickReplies = quickReplies == null
                ? Collections.emptyList()
                : Collections.unmodifiableList(new ArrayList<>(quickReplies));
    }

    public String getReply() {
        return reply;
    }

    public List<String> getExecutedTools() {
        return executedTools;
    }

    public PendingAction getPendingAction() {
        return pendingAction;
    }

    public List<String> getQuickReplies() {
        return quickReplies;
    }
}
