package com.group3.lostnfoundapplication.models;

import com.google.gson.annotations.SerializedName;

public class GenerateQrResponse {

    @SerializedName("qr_token")
    private String qrToken;

    @SerializedName("expires_at")
    private String expiresAt;

    public GenerateQrResponse() {}

    public String getQrToken() { return qrToken; }
    public String getExpiresAt() { return expiresAt; }
}
