package com.group3.lostnfoundapplication.models;

import com.google.gson.annotations.SerializedName;

/**
 * Request body for PATCH /claims/:id/review.
 *
 * The backend {@code ReviewClaimDto} accepts exactly one of the action values
 * below (a 4-state claim lifecycle). The owner moves a claim
 * {@code PENDING → UNDER_VERIFICATION → SUCCESSFUL}; either {@code SUCCESSFUL}
 * (owner) closes the post (→ RETURNED), while {@code REJECTED} (owner) and
 * {@code CANCELLED} (claimant) release it.
 */
public class ReviewClaimRequest {

    // Valid action values — must match server/src/claims/dto/review-claim.dto.ts.
    public static final String ACTION_UNDER_VERIFICATION = "UNDER_VERIFICATION";
    public static final String ACTION_SUCCESSFUL         = "SUCCESSFUL";
    public static final String ACTION_REJECTED           = "REJECTED";
    public static final String ACTION_CANCELLED          = "CANCELLED";

    @SerializedName("action")
    private String action;

    // Optional: owner may add a rejection reason when action = REJECT.
    @SerializedName("reason")
    private String reason;

    public ReviewClaimRequest(String action) {
        this.action = action;
    }

    public ReviewClaimRequest(String action, String reason) {
        this.action = action;
        this.reason = reason;
    }

    public String getAction() { return action; }
    public void setAction(String action) { this.action = action; }

    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }
}
