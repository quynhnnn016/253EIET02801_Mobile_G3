package com.group3.lostnfoundapplication.models;

import com.google.gson.annotations.JsonAdapter;
import com.google.gson.annotations.SerializedName;

public class Claim {

    @SerializedName("_id")
    private String id;

    /**
     * The claimed post. Like {@code claimant_user_id}, this key carries two shapes:
     * a plain ObjectId <b>string</b> in most endpoints ({@code POST /claims},
     * {@code GET /claims?post_id=}, review, single-claim), but a <b>populated object</b>
     * {@code { _id, title, status }} in {@code GET /claims/my} (findByUser does
     * {@code .populate("target_post_id", "title status")}). {@link StringOrPostTypeAdapter}
     * folds both into one {@link Post} so we can show the post title when available
     * while {@link #getPostId()} still returns the id for navigation.
     */
    @SerializedName(value = "target_post_id", alternate = {"post_id"})
    @JsonAdapter(StringOrPostTypeAdapter.class)
    private Post targetPost;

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

    public Post getTargetPost() { return targetPost; }
    public void setTargetPost(Post targetPost) { this.targetPost = targetPost; }

    /** @return the claimed post's id regardless of populate shape, or null. */
    public String getPostId() {
        return targetPost != null ? targetPost.getId() : null;
    }

    public void setPostId(String postId) {
        if (targetPost == null) targetPost = new Post();
        targetPost.setId(postId);
    }

    /** @return the claimed post's title when the endpoint populated it (e.g. /claims/my), else null. */
    public String getPostTitle() {
        return targetPost != null ? targetPost.getTitle() : null;
    }

    /** @return the claimed post's status when populated, else null. */
    public String getPostStatus() {
        return targetPost != null ? targetPost.getStatus() : null;
    }

    public User getClaimant() { return claimant; }
    public void setClaimant(User claimant) { this.claimant = claimant; }

    /** @return the claimant's id regardless of populate shape, or null. */
    public String getClaimantId() {
        return claimant != null ? claimant.getUid() : null;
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

    public User getClaimantUser() { return claimantUser; }
    public void setClaimantUser(User claimantUser) { this.claimantUser = claimantUser; }

    public User getPostOwner() { return postOwner; }
    public void setPostOwner(User postOwner) { this.postOwner = postOwner; }

    // ── Convenience helpers for the handover UI ──────────────────────────────

    /**
     * Returns claimant email. Prefers {@code claimant_user} (accept/handover flow),
     * falls back to {@code claimant} — the claimant_user_id object populated with
     * "name email phone" by {@code GET /claims?post_id=} (findByPost) — so the
     * review screen's handover dialog can show the email without a separate fetch.
     */
    public String getClaimantEmail() {
        if (claimantUser != null && claimantUser.getEmail() != null) return claimantUser.getEmail();
        return claimant != null ? claimant.getEmail() : null;
    }

    /** Returns claimant phone. Prefers claimantUser (handover flow), falls back to claimant (review endpoint). */
    public String getClaimantPhone() {
        if (claimantUser != null) return claimantUser.getPhone();
        return claimant != null ? claimant.getPhone() : null;
    }

    /** Returns claimant display name. Prefers claimantUser (handover flow), falls back to claimant (review endpoint). */
    public String getClaimantName() {
        if (claimantUser != null) return claimantUser.getDisplayName();
        return claimant != null ? claimant.getDisplayName() : null;
    }
}
