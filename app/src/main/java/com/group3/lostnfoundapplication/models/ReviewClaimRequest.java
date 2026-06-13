package com.group3.lostnfoundapplication.models;

import com.google.gson.annotations.SerializedName;

/**
 * Request body for PATCH /claims/:id/review
 *
 * The backend expects an "action" field with one of the values below.
 * On ACCEPT the response Claim object will include a populated "claimant_user"
 * with email and phone — used by the handover UI (Task 6).
 */
public class ReviewClaimRequest {

    // Valid action values as string constants for call-sites.
    public static final String ACTION_ACCEPT = "ACCEPT";
    public static final String ACTION_REJECT = "REJECT";
    public static final String ACTION_CANCEL = "CANCEL";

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
