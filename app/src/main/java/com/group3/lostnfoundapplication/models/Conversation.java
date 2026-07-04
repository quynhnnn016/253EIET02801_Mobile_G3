package com.group3.lostnfoundapplication.models;

import com.google.gson.annotations.SerializedName;

import java.util.List;

/**
 * One row of {@code GET /chat/conversations}. See {@code ChatService.listConversations()}
 * on the backend for the exact shape.
 */
public class Conversation {

    @SerializedName("conversationId")
    private String conversationId;

    @SerializedName("participants")
    private List<ChatParticipant> participants;

    @SerializedName("otherUser")
    private ChatParticipant otherUser;

    @SerializedName("lastMessagePreview")
    private String lastMessagePreview;

    @SerializedName("lastMessageAt")
    private String lastMessageAt;

    @SerializedName("unreadCount")
    private int unreadCount;

    public String getConversationId() { return conversationId; }
    public List<ChatParticipant> getParticipants() { return participants; }
    public ChatParticipant getOtherUser() { return otherUser; }
    public String getLastMessagePreview() { return lastMessagePreview; }
    public String getLastMessageAt() { return lastMessageAt; }
    public int getUnreadCount() { return unreadCount; }
}
