package com.group3.lostnfoundapplication.models;

import com.google.gson.annotations.SerializedName;

import java.util.List;

/**
 * Represents a claim submitted by a user for a found item.
 * Fields are matched to the backend JSON schema; @SerializedName is applied
 * wherever the Java field name differs from the JSON key.
 */
public class Claim {

    /** MongoDB ObjectId string */
    @SerializedName("_id")
    private String id;

    /** ObjectId of the post being claimed */
    @SerializedName("postId")
    private String postId;

    /** ObjectId of the match that triggered this claim (nullable) */
    @SerializedName("matchId")
    private String matchId;

    /** UID of the user submitting the claim */
    @SerializedName("claimantId")
    private String claimantId;

    /**
     * Claim status lifecycle:
     * "pending" | "under_review" | "approved" | "rejected"
     */
    @SerializedName("status")
    private String status;

    /** Free-text description / proof of ownership provided by the claimant */
    @SerializedName("description")
    private String description;

    /**
     * Firebase Storage URLs of proof-of-ownership images
     * uploaded by the claimant.
     */
    @SerializedName("proofImageUrls")
    private List<String> proofImageUrls;

    /** Optional reviewer note left by admin / post owner */
    @SerializedName("reviewNote")
    private String reviewNote;

    /** ISO-8601 creation timestamp */
    @SerializedName("createdAt")
    private String createdAt;

    /** ISO-8601 last-update timestamp */
    @SerializedName("updatedAt")
    private String updatedAt;

    // -------------------------------------------------------------------------
    // Constructors
    // -------------------------------------------------------------------------

    public Claim() { /* Required by Firestore & Gson */ }

    // -------------------------------------------------------------------------
    // Getters & Setters
    // -------------------------------------------------------------------------

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getPostId() { return postId; }
    public void setPostId(String postId) { this.postId = postId; }

    public String getMatchId() { return matchId; }
    public void setMatchId(String matchId) { this.matchId = matchId; }

    public String getClaimantId() { return claimantId; }
    public void setClaimantId(String claimantId) { this.claimantId = claimantId; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public List<String> getProofImageUrls() { return proofImageUrls; }
    public void setProofImageUrls(List<String> proofImageUrls) { this.proofImageUrls = proofImageUrls; }

    public String getReviewNote() { return reviewNote; }
    public void setReviewNote(String reviewNote) { this.reviewNote = reviewNote; }

    public String getCreatedAt() { return createdAt; }
    public void setCreatedAt(String createdAt) { this.createdAt = createdAt; }

    public String getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(String updatedAt) { this.updatedAt = updatedAt; }
}
