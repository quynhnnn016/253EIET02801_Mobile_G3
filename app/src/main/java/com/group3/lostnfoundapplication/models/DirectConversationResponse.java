package com.group3.lostnfoundapplication.models;

import com.google.gson.annotations.SerializedName;

/** Response of {@code POST /chat/conversations/direct}: {"data": {"conversationId": "..."}}. */
public class DirectConversationResponse {

    public static class Data {
        @SerializedName("conversationId")
        private String conversationId;

        public String getConversationId() { return conversationId; }
    }

    @SerializedName("data")
    private Data data;

    public Data getData() { return data; }
}
