package com.group3.lostnfoundapplication.models;

import com.google.gson.annotations.SerializedName;

import java.util.List;

/** Envelope for {@code GET /chat/conversations}: {"data": [...]}. */
public class ConversationsResponse {

    @SerializedName("data")
    private List<Conversation> data;

    public List<Conversation> getData() { return data; }
}
