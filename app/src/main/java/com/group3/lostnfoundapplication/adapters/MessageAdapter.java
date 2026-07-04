package com.group3.lostnfoundapplication.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.group3.lostnfoundapplication.R;
import com.group3.lostnfoundapplication.models.ChatMessage;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/** RecyclerView adapter for the message bubbles in {@code ChatDetailActivity}. */
public class MessageAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {

    private static final int VIEW_TYPE_SENT = 1;
    private static final int VIEW_TYPE_RECEIVED = 2;

    private static final DateTimeFormatter TIME_FORMAT =
            DateTimeFormatter.ofPattern("HH:mm").withZone(ZoneId.systemDefault());

    private final List<ChatMessage> messages = new ArrayList<>();
    private final String currentUserId;

    public MessageAdapter(String currentUserId) {
        this.currentUserId = currentUserId;
    }

    public void setMessages(List<ChatMessage> newMessages) {
        messages.clear();
        if (newMessages != null) messages.addAll(newMessages);
        notifyDataSetChanged();
    }

    /** Appends a single message (e.g. from the {@code newMessage} socket event) and returns its position. */
    public int appendMessage(ChatMessage message) {
        messages.add(message);
        int position = messages.size() - 1;
        notifyItemInserted(position);
        return position;
    }

    /**
     * Appends a message unless one with the same {@code messageId} is already present.
     * Both the REST send call and the socket broadcast can deliver the same message
     * (the backend echoes "newMessage" to the sender's own room too), so callers use
     * this instead of {@link #appendMessage} to avoid rendering it twice.
     *
     * @return the new item's position, or -1 if it was a duplicate (nothing appended).
     */
    public int appendMessageIfAbsent(ChatMessage message) {
        if (message.getMessageId() != null) {
            for (int i = messages.size() - 1; i >= 0; i--) {
                if (message.getMessageId().equals(messages.get(i).getMessageId())) {
                    return -1;
                }
            }
        }
        return appendMessage(message);
    }

    @Override
    public int getItemViewType(int position) {
        ChatMessage message = messages.get(position);
        boolean mine = currentUserId != null && currentUserId.equals(message.getSenderId());
        return mine ? VIEW_TYPE_SENT : VIEW_TYPE_RECEIVED;
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        int layoutRes = viewType == VIEW_TYPE_SENT
                ? R.layout.item_message_sent
                : R.layout.item_message_received;
        View view = LayoutInflater.from(parent.getContext()).inflate(layoutRes, parent, false);
        return new MessageViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        ((MessageViewHolder) holder).bind(messages.get(position));
    }

    @Override
    public int getItemCount() {
        return messages.size();
    }

    static class MessageViewHolder extends RecyclerView.ViewHolder {
        private final TextView tvMessageContent;
        private final TextView tvMessageTime;

        MessageViewHolder(@NonNull View itemView) {
            super(itemView);
            tvMessageContent = itemView.findViewById(R.id.tvMessageContent);
            tvMessageTime    = itemView.findViewById(R.id.tvMessageTime);
        }

        void bind(ChatMessage message) {
            tvMessageContent.setText(ChatMessage.TYPE_IMAGE.equals(message.getMessageType())
                    ? message.getImageUrl()
                    : message.getContent());
            tvMessageTime.setText(formatTime(message.getCreatedAt()));
        }

        private static String formatTime(String isoString) {
            if (isoString == null || isoString.isEmpty()) return "";
            try {
                return TIME_FORMAT.format(Instant.parse(isoString));
            } catch (Exception e) {
                return "";
            }
        }
    }
}
