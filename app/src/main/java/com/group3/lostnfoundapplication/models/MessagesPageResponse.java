package com.group3.lostnfoundapplication.models;

import com.google.gson.annotations.SerializedName;

import java.util.List;

/** Response of {@code GET /chat/conversations/:id/messages} (see ChatService.getMessages()). */
public class MessagesPageResponse {

    @SerializedName("conversationId")
    private String conversationId;

    @SerializedName("page")
    private int page;

    @SerializedName("limit")
    private int limit;

    @SerializedName("hasMore")
    private boolean hasMore;

    @SerializedName("data")
    private List<ChatMessage> data;

    public String getConversationId() { return conversationId; }
    public int getPage() { return page; }
    public int getLimit() { return limit; }
    public boolean isHasMore() { return hasMore; }
    public List<ChatMessage> getData() { return data; }
}
