package com.group3.lostnfoundapplication.models;

import com.google.gson.annotations.SerializedName;

/** Response of {@code PATCH /chat/conversations/:id/read}. */
public class MarkReadResponse {

    @SerializedName("message")
    private String message;

    @SerializedName("updatedCount")
    private int updatedCount;

    public String getMessage() { return message; }
    public int getUpdatedCount() { return updatedCount; }
}
