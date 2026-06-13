package com.group3.lostnfoundapplication.models;

import com.google.gson.annotations.SerializedName;

/**
 * Request body for PATCH /claims/:id/confirm-return
 *
 * Called by the Owner after physically handing the item back to the Claimant.
 * The backend sets the Post status to "returned" and the Claim status to "RETURNED".
 *
 * If the backend instead reuses PATCH /items/:id, pass this body to updatePost().
 */
public class ConfirmReturnedRequest {

    /** Hardcoded status value expected by the backend to close the handover. */
    @SerializedName("status")
    private String status = "returned";

    // Optional note the owner can attach when confirming the return.
    @SerializedName("note")
    private String note;

    public ConfirmReturnedRequest() {}

    public ConfirmReturnedRequest(String note) {
        this.note = note;
    }

    public String getStatus() { return status; }

    public String getNote() { return note; }
    public void setNote(String note) { this.note = note; }
}
