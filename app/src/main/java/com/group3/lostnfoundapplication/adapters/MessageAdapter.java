package com.group3.lostnfoundapplication.adapters;

import android.content.Context;
import android.content.Intent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.resource.bitmap.CenterCrop;
import com.bumptech.glide.load.resource.bitmap.RoundedCorners;
import com.group3.lostnfoundapplication.R;
import com.group3.lostnfoundapplication.activities.PostDetailActivity;
import com.group3.lostnfoundapplication.models.ChatMessage;
import com.group3.lostnfoundapplication.models.Post;
import com.group3.lostnfoundapplication.network.ApiClient;
import com.group3.lostnfoundapplication.utils.PostShareUtils;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * RecyclerView adapter for the message bubbles in {@code ChatDetailActivity}.
 * A message whose content matches the "shared post" convention (see
 * {@link PostShareUtils}) renders as a tappable post card instead of plain
 * text/link, mirroring the web client's chat UI.
 */
public class MessageAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {

    private static final int VIEW_TYPE_SENT = 1;
    private static final int VIEW_TYPE_RECEIVED = 2;
    private static final int VIEW_TYPE_SENT_POST_SHARE = 3;
    private static final int VIEW_TYPE_RECEIVED_POST_SHARE = 4;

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
        boolean isPostShare = ChatMessage.TYPE_TEXT.equals(message.getMessageType())
                && PostShareUtils.isPostShareMessage(message.getContent());

        if (isPostShare) {
            return mine ? VIEW_TYPE_SENT_POST_SHARE : VIEW_TYPE_RECEIVED_POST_SHARE;
        }
        return mine ? VIEW_TYPE_SENT : VIEW_TYPE_RECEIVED;
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        LayoutInflater inflater = LayoutInflater.from(parent.getContext());

        if (viewType == VIEW_TYPE_SENT_POST_SHARE || viewType == VIEW_TYPE_RECEIVED_POST_SHARE) {
            int layoutRes = viewType == VIEW_TYPE_SENT_POST_SHARE
                    ? R.layout.item_message_post_share_sent
                    : R.layout.item_message_post_share_received;
            return new PostShareViewHolder(inflater.inflate(layoutRes, parent, false));
        }

        int layoutRes = viewType == VIEW_TYPE_SENT
                ? R.layout.item_message_sent
                : R.layout.item_message_received;
        return new MessageViewHolder(inflater.inflate(layoutRes, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        ChatMessage message = messages.get(position);
        if (holder instanceof PostShareViewHolder) {
            ((PostShareViewHolder) holder).bind(message);
        } else {
            ((MessageViewHolder) holder).bind(message);
        }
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
    }

    static class PostShareViewHolder extends RecyclerView.ViewHolder {
        private final View cardRoot;
        private final ImageView ivThumbnail;
        private final TextView tvTitle;
        private final TextView tvMessageTime;

        PostShareViewHolder(@NonNull View itemView) {
            super(itemView);
            cardRoot      = itemView.findViewById(R.id.layoutPostShareCard);
            ivThumbnail   = itemView.findViewById(R.id.ivPostShareThumbnail);
            tvTitle       = itemView.findViewById(R.id.tvPostShareTitle);
            tvMessageTime = itemView.findViewById(R.id.tvMessageTime);
        }

        void bind(ChatMessage message) {
            Context context = itemView.getContext();
            String content = message.getContent();
            String postId = PostShareUtils.extractPostId(content);
            String fallbackTitle = PostShareUtils.extractTitle(
                    content, context.getString(R.string.chat_post_share_fallback_title));

            tvTitle.setText(fallbackTitle);
            ivThumbnail.setImageResource(android.R.drawable.ic_menu_gallery);
            tvMessageTime.setText(formatTime(message.getCreatedAt()));

            cardRoot.setOnClickListener(v -> {
                if (postId == null) return;
                Intent intent = new Intent(context, PostDetailActivity.class);
                intent.putExtra(PostDetailActivity.EXTRA_POST_ID, postId);
                context.startActivity(intent);
            });

            if (postId != null) {
                enrichFromPost(postId);
            }
        }

        /** Fetches the real title/thumbnail so the card matches what's actually being discussed. */
        private void enrichFromPost(String postId) {
            ApiClient.getService().getPostById(postId).enqueue(new Callback<Post>() {
                @Override
                public void onResponse(@NonNull Call<Post> call, @NonNull Response<Post> response) {
                    if (getBindingAdapterPosition() == RecyclerView.NO_POSITION) return;
                    if (!response.isSuccessful() || response.body() == null) return;

                    Post post = response.body();
                    if (post.getTitle() != null && !post.getTitle().trim().isEmpty()) {
                        tvTitle.setText(post.getTitle());
                    }
                    String imageUrl = (post.getImageUrls() != null && !post.getImageUrls().isEmpty())
                            ? post.getImageUrls().get(0) : null;
                    if (imageUrl != null) {
                        Glide.with(itemView.getContext())
                                .load(imageUrl)
                                .transform(new CenterCrop(), new RoundedCorners(8))
                                .placeholder(android.R.drawable.ic_menu_gallery)
                                .error(android.R.drawable.ic_menu_gallery)
                                .into(ivThumbnail);
                    }
                }

                @Override
                public void onFailure(@NonNull Call<Post> call, @NonNull Throwable t) {
                    // Keep the fallback title/placeholder parsed from the message text.
                }
            });
        }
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
