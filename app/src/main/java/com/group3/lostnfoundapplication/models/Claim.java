package com.group3.lostnfoundapplication.models;

import com.google.gson.annotations.SerializedName;

public class Claim {

    @SerializedName("_id")
    private String id;

    // "target_post_id" in GET response, "post_id" in POST request body
    @SerializedName(value = "target_post_id", alternate = {"post_id"})
    private String postId;

    @SerializedName("claimant_user_id")
    private String claimantId;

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

    // Populated by the backend when a claim is accepted (status = SUCCESSFUL).
    // Contains the claimant's contact info (email, phone) for the handover flow.
    @SerializedName("claimant_user")
    private User claimantUser;

    // Populated by the backend — owner user object embedded in claim response.
    @SerializedName("post_owner")
    private User postOwner;

    public Claim() {}

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getPostId() { return postId; }
    public void setPostId(String postId) { this.postId = postId; }

    public String getClaimantId() { return claimantId; }
    public void setClaimantId(String claimantId) { this.claimantId = claimantId; }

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

    public User getClaimantUser() { return claimantUser; }
    public void setClaimantUser(User claimantUser) { this.claimantUser = claimantUser; }

    public User getPostOwner() { return postOwner; }
    public void setPostOwner(User postOwner) { this.postOwner = postOwner; }

    // ── Convenience helpers for the handover UI ──────────────────────────────

    /** Returns claimant email, or null if the user object was not populated. */
    public String getClaimantEmail() {
        return claimantUser != null ? claimantUser.getEmail() : null;
    }

    /** Returns claimant phone, or null if the user object was not populated. */
    public String getClaimantPhone() {
        return claimantUser != null ? claimantUser.getPhone() : null;
    }

    /** Returns claimant display name, or null if the user object was not populated. */
    public String getClaimantName() {
        return claimantUser != null ? claimantUser.getDisplayName() : null;
    }
}
