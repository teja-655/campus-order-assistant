package com.dsce.aiml.orderassistant.model;

/**
 * Represents one message item in the mobile chat timeline.
 */
public class ChatMessage {
    public enum Sender {
        USER,
        ASSISTANT,
        TOOL_TRACE,
        TYPING
    }

    private final Sender sender;
    private final String text;
    private final String timestamp;
    private boolean actionPending;

    public ChatMessage(Sender sender, String text, String timestamp) {
        this(sender, text, timestamp, false);
    }

    public ChatMessage(Sender sender, String text, String timestamp, boolean actionPending) {
        this.sender = sender;
        this.text = text;
        this.timestamp = timestamp;
        this.actionPending = actionPending;
    }

    public Sender getSender() {
        return sender;
    }

    public String getText() {
        return text;
    }

    public String getTimestamp() {
        return timestamp;
    }

    public boolean isActionPending() {
        return actionPending;
    }

    public void setActionPending(boolean actionPending) {
        this.actionPending = actionPending;
    }
}
