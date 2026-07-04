package com.group3.lostnfoundapplication.models;

import com.google.gson.annotations.SerializedName;

/**
 * A single chat message. Matches the flat shape returned both by
 * {@code GET /chat/conversations/:id/messages} and the {@code newMessage}
 * Socket.IO event (both are produced by {@code ChatService.sendMessage()}
 * on the backend, so the shape is identical).
 */
public class ChatMessage {

    public static final String TYPE_TEXT = "TEXT";
    public static final String TYPE_IMAGE = "IMAGE";

    @SerializedName("messageId")
    private String messageId;

    @SerializedName("conversationId")
    private String conversationId;

    @SerializedName("senderId")
    private String senderId;

    @SerializedName("receiverId")
    private String receiverId;

    @SerializedName("messageType")
    private String messageType;

    @SerializedName("content")
    private String content;

    @SerializedName("imageUrl")
    private String imageUrl;

    @SerializedName("isRead")
    private boolean read;

    @SerializedName("readAt")
    private String readAt;

    @SerializedName("createdAt")
    private String createdAt;

    public String getMessageId() { return messageId; }
    public String getConversationId() { return conversationId; }
    public String getSenderId() { return senderId; }
    public String getReceiverId() { return receiverId; }
    public String getMessageType() { return messageType; }
    public String getContent() { return content; }
    public String getImageUrl() { return imageUrl; }
    public boolean isRead() { return read; }
    public String getReadAt() { return readAt; }
    public String getCreatedAt() { return createdAt; }
}
