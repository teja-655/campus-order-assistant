package com.dsce.aiml.orderassistant.ui;

import android.graphics.Typeface;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.dsce.aiml.orderassistant.R;
import com.dsce.aiml.orderassistant.model.ChatMessage;
import com.google.android.material.button.MaterialButton;

import java.util.ArrayList;
import java.util.List;

/**
 * RecyclerView adapter displaying user messages, typing indicator, tool-call traces, and rich AI replies.
 */
public class ChatAdapter extends RecyclerView.Adapter<ChatAdapter.ChatViewHolder> {

    public interface OnConfirmationListener {
        void onConfirmDecision(int position, boolean confirmed);
    }

    private final List<ChatMessage> messages = new ArrayList<>();
    private final OnConfirmationListener confirmationListener;

    public ChatAdapter(OnConfirmationListener confirmationListener) {
        this.confirmationListener = confirmationListener;
    }

    public void addMessage(ChatMessage message) {
        messages.add(message);
        notifyItemInserted(messages.size() - 1);
    }

    public void showTypingIndicator(String timestamp) {
        removeTypingIndicator();
        addMessage(new ChatMessage(ChatMessage.Sender.TYPING,
                "Thinking and checking campus store tools…", timestamp));
    }

    public void removeTypingIndicator() {
        for (int i = messages.size() - 1; i >= 0; i--) {
            if (messages.get(i).getSender() == ChatMessage.Sender.TYPING) {
                messages.remove(i);
                notifyItemRemoved(i);
            }
        }
    }

    public void markActionHandled(int position) {
        if (position >= 0 && position < messages.size()) {
            messages.get(position).setActionPending(false);
            notifyItemChanged(position);
        }
    }

    public void clearPreviousPendingActions() {
        for (int i = 0; i < messages.size(); i++) {
            if (messages.get(i).isActionPending()) {
                messages.get(i).setActionPending(false);
                notifyItemChanged(i);
            }
        }
    }

    public void clearAll() {
        messages.clear();
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ChatViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_chat_message, parent, false);
        return new ChatViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ChatViewHolder holder, int position) {
        ChatMessage msg = messages.get(position);
        holder.tvMessageText.setText(msg.getText());
        holder.tvMessageText.setTypeface(null, Typeface.NORMAL);
        holder.tvTimestamp.setText(msg.getTimestamp());

        if (msg.getSender() == ChatMessage.Sender.USER) {
            holder.chatRowContainer.setGravity(Gravity.END);
            holder.bubbleContainer.setBackgroundResource(R.drawable.bg_bubble_user);
            holder.tvSenderTag.setText("You");
            holder.tvSenderTag.setTextColor(0xFFBDBDBD);
            holder.tvMessageText.setTextColor(
                    ContextCompat.getColor(holder.itemView.getContext(), android.R.color.white));
            holder.tvTimestamp.setTextColor(0xFFBDBDBD);
        } else if (msg.getSender() == ChatMessage.Sender.TOOL_TRACE) {
            holder.chatRowContainer.setGravity(Gravity.START);
            holder.bubbleContainer.setBackgroundResource(R.drawable.bg_bubble_trace);
            holder.tvSenderTag.setText("Tool Call Trace");
            int traceColor = ContextCompat.getColor(holder.itemView.getContext(), R.color.trace_text);
            holder.tvSenderTag.setTextColor(traceColor);
            holder.tvMessageText.setTextColor(traceColor);
            holder.tvTimestamp.setTextColor(traceColor);
        } else if (msg.getSender() == ChatMessage.Sender.TYPING) {
            holder.chatRowContainer.setGravity(Gravity.START);
            holder.bubbleContainer.setBackgroundResource(R.drawable.bg_bubble_bot);
            holder.tvSenderTag.setText("Campus AI");
            holder.tvSenderTag.setTextColor(
                    ContextCompat.getColor(holder.itemView.getContext(), R.color.ai_accent));
            holder.tvMessageText.setTextColor(
                    ContextCompat.getColor(holder.itemView.getContext(), R.color.text_secondary));
            holder.tvMessageText.setTypeface(null, Typeface.ITALIC);
            holder.tvTimestamp.setTextColor(
                    ContextCompat.getColor(holder.itemView.getContext(), R.color.text_muted));
        } else {
            holder.chatRowContainer.setGravity(Gravity.START);
            holder.bubbleContainer.setBackgroundResource(R.drawable.bg_bubble_bot);
            holder.tvSenderTag.setText("Campus AI");
            holder.tvSenderTag.setTextColor(
                    ContextCompat.getColor(holder.itemView.getContext(), R.color.ai_accent));
            holder.tvMessageText.setTextColor(
                    ContextCompat.getColor(holder.itemView.getContext(), R.color.text_primary));
            holder.tvTimestamp.setTextColor(
                    ContextCompat.getColor(holder.itemView.getContext(), R.color.text_secondary));
        }

        if (msg.isActionPending()) {
            holder.layoutConfirmButtons.setVisibility(View.VISIBLE);
            holder.btnConfirmAction.setOnClickListener(v -> {
                int pos = holder.getAdapterPosition();
                if (pos != RecyclerView.NO_POSITION && confirmationListener != null) {
                    confirmationListener.onConfirmDecision(pos, true);
                }
            });
            holder.btnDeclineAction.setOnClickListener(v -> {
                int pos = holder.getAdapterPosition();
                if (pos != RecyclerView.NO_POSITION && confirmationListener != null) {
                    confirmationListener.onConfirmDecision(pos, false);
                }
            });
        } else {
            holder.layoutConfirmButtons.setVisibility(View.GONE);
            holder.btnConfirmAction.setOnClickListener(null);
            holder.btnDeclineAction.setOnClickListener(null);
        }
    }

    @Override
    public int getItemCount() {
        return messages.size();
    }

    static class ChatViewHolder extends RecyclerView.ViewHolder {
        final LinearLayout chatRowContainer;
        final LinearLayout bubbleContainer;
        final TextView tvSenderTag;
        final TextView tvMessageText;
        final TextView tvTimestamp;
        final LinearLayout layoutConfirmButtons;
        final MaterialButton btnConfirmAction;
        final MaterialButton btnDeclineAction;

        ChatViewHolder(@NonNull View itemView) {
            super(itemView);
            chatRowContainer = itemView.findViewById(R.id.chatRowContainer);
            bubbleContainer = itemView.findViewById(R.id.bubbleContainer);
            tvSenderTag = itemView.findViewById(R.id.tvSenderTag);
            tvMessageText = itemView.findViewById(R.id.tvMessageText);
            tvTimestamp = itemView.findViewById(R.id.tvTimestamp);
            layoutConfirmButtons = itemView.findViewById(R.id.layoutConfirmButtons);
            btnConfirmAction = itemView.findViewById(R.id.btnConfirmAction);
            btnDeclineAction = itemView.findViewById(R.id.btnDeclineAction);
        }
    }
}
