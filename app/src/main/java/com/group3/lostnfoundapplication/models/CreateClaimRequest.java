package com.group3.lostnfoundapplication.models;

import com.google.gson.annotations.SerializedName;

public class CreateClaimRequest {

    @SerializedName("post_id")
    private String postId;

    @SerializedName("message")
    private String message;

    @SerializedName("secret_info")
    private String secretInfo;

    @SerializedName("image_proof_url")
    private String imageProofUrl;

    public CreateClaimRequest(String postId) {
        this.postId = postId;
    }

    public String getPostId() { return postId; }
    public void setPostId(String postId) { this.postId = postId; }

    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }

    public String getSecretInfo() { return secretInfo; }
    public void setSecretInfo(String secretInfo) { this.secretInfo = secretInfo; }

    public String getImageProofUrl() { return imageProofUrl; }
    public void setImageProofUrl(String imageProofUrl) { this.imageProofUrl = imageProofUrl; }
}
