package com.group3.lostnfoundapplication.models;

import com.google.gson.annotations.SerializedName;

public class ConfirmHandoverRequest {

    @SerializedName("token")
    private final String token;

    public ConfirmHandoverRequest(String token) {
        this.token = token;
    }

    public String getToken() { return token; }
}
