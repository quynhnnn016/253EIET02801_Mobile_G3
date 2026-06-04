package com.group3.lostnfoundapplication.models;

import com.google.gson.annotations.SerializedName;

public class UploadResponse {

    @SerializedName("url")
    private String url;

    @SerializedName("publicId")
    private String publicId;

    public String getUrl() { return url; }
    public String getPublicId() { return publicId; }
}
