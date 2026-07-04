package com.group3.lostnfoundapplication.models;

import com.google.gson.annotations.SerializedName;

/** Response of {@code POST /chat/conversations/:id/messages}: {"data": ChatMessage}. */
public class SendMessageResponse {

    @SerializedName("data")
    private ChatMessage data;

    public ChatMessage getData() { return data; }
}
