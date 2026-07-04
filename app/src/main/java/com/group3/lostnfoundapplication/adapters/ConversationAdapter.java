package com.group3.lostnfoundapplication.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.group3.lostnfoundapplication.R;
import com.group3.lostnfoundapplication.models.ChatParticipant;
import com.group3.lostnfoundapplication.models.Conversation;
import com.group3.lostnfoundapplication.utils.PostUiHelper;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** RecyclerView adapter for the conversation list on {@code ChatFragment}. */
public class ConversationAdapter extends RecyclerView.Adapter<ConversationAdapter.ConversationViewHolder> {

    public interface OnConversationClickListener {
        void onConversationClick(Conversation conversation);
    }

    private final List<Conversation> conversations = new ArrayList<>();
    private final OnConversationClickListener clickListener;

    public ConversationAdapter(OnConversationClickListener clickListener) {
        this.clickListener = clickListener;
    }

    public void setConversations(List<Conversation> newList) {
        conversations.clear();
        if (newList != null) conversations.addAll(newList);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ConversationViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_conversation, parent, false);
        return new ConversationViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ConversationViewHolder holder, int position) {
        holder.bind(conversations.get(position), clickListener);
    }

    @Override
    public int getItemCount() {
        return conversations.size();
    }

    static class ConversationViewHolder extends RecyclerView.ViewHolder {
        private final TextView tvAvatarInitial;
        private final View viewOnlineDot;
        private final TextView tvOtherUserName;
        private final TextView tvLastMessage;
        private final TextView tvLastMessageTime;
        private final TextView tvUnreadCount;

        ConversationViewHolder(@NonNull View itemView) {
            super(itemView);
            tvAvatarInitial   = itemView.findViewById(R.id.tvAvatarInitial);
            viewOnlineDot     = itemView.findViewById(R.id.viewOnlineDot);
            tvOtherUserName   = itemView.findViewById(R.id.tvOtherUserName);
            tvLastMessage     = itemView.findViewById(R.id.tvLastMessage);
            tvLastMessageTime = itemView.findViewById(R.id.tvLastMessageTime);
            tvUnreadCount     = itemView.findViewById(R.id.tvUnreadCount);
        }

        void bind(Conversation conversation, OnConversationClickListener listener) {
            ChatParticipant other = conversation.getOtherUser();
            String name = (other != null && other.getName() != null && !other.getName().trim().isEmpty())
                    ? other.getName().trim()
                    : (other != null ? other.getUsername() : null);
            if (name == null || name.isEmpty()) name = "?";

            tvOtherUserName.setText(name);
            tvAvatarInitial.setText(name.substring(0, 1).toUpperCase(Locale.getDefault()));
            viewOnlineDot.setVisibility(other != null && other.isOnline() ? View.VISIBLE : View.GONE);

            String preview = conversation.getLastMessagePreview();
            tvLastMessage.setText(preview == null || preview.isEmpty() ? "" : preview);

            tvLastMessageTime.setText(conversation.getLastMessageAt() != null
                    ? PostUiHelper.relativeTime(itemView.getContext(), conversation.getLastMessageAt())
                    : "");

            int unread = conversation.getUnreadCount();
            if (unread > 0) {
                tvUnreadCount.setVisibility(View.VISIBLE);
                tvUnreadCount.setText(unread > 9 ? "9+" : String.valueOf(unread));
            } else {
                tvUnreadCount.setVisibility(View.GONE);
            }

            itemView.setOnClickListener(v -> {
                if (listener != null) listener.onConversationClick(conversation);
            });
        }
    }
}
