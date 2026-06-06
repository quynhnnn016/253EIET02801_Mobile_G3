package com.group3.lostnfoundapplication.models;

import com.google.gson.annotations.JsonAdapter;
import com.google.gson.annotations.SerializedName;

public class Claim {

    @SerializedName("_id")
    private String id;

    // "target_post_id" in GET response, "post_id" in POST request body
    @SerializedName(value = "target_post_id", alternate = {"post_id"})
    private String postId;

    /**
     * The claimant. The backend sends {@code claimant_user_id} as a plain id
     * string in most responses, but as a populated {@code { _id, name, email,
     * phone, ... }} object in {@code GET /claims?post_id=} (poster review).
     * {@link StringOrUserTypeAdapter} normalises both shapes into this single
     * field — see {@link #getClaimantName()} for the review screen.
     */
    @SerializedName("claimant_user_id")
    @JsonAdapter(StringOrUserTypeAdapter.class)
    private User claimant;

    // Status values: PENDING | UNDER_VERIFICATION | SUCCESSFUL | REJECTED | CANCELLED
    @SerializedName("status")
    private String status;

    @SerializedName("message")
    private String message;

    @SerializedName("secret_info")
    private String secretInfo;

    // Single URL string — NOT a list
    @SerializedName("image_proof_url")
    private String imageProofUrl;

    @SerializedName("created_at")
    private String createdAt;

    @SerializedName("updated_at")
    private String updatedAt;

    public Claim() {}

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getPostId() { return postId; }
    public void setPostId(String postId) { this.postId = postId; }

    public User getClaimant() { return claimant; }
    public void setClaimant(User claimant) { this.claimant = claimant; }

    /** @return the claimant's id regardless of populate shape, or null. */
    public String getClaimantId() {
        return claimant != null ? claimant.getUid() : null;
    }

    /** @return the claimant's display name when populated (review endpoint), else null. */
    public String getClaimantName() {
        return claimant != null ? claimant.getDisplayName() : null;
    }

    /** @return the claimant's phone when populated (review endpoint), else null. */
    public String getClaimantPhone() {
        return claimant != null ? claimant.getPhone() : null;
    }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }

    public String getSecretInfo() { return secretInfo; }
    public void setSecretInfo(String secretInfo) { this.secretInfo = secretInfo; }

    public String getImageProofUrl() { return imageProofUrl; }
    public void setImageProofUrl(String imageProofUrl) { this.imageProofUrl = imageProofUrl; }

    public String getCreatedAt() { return createdAt; }
    public void setCreatedAt(String createdAt) { this.createdAt = createdAt; }

    public String getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(String updatedAt) { this.updatedAt = updatedAt; }
}
