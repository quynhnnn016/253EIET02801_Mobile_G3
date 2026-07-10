package com.group3.lostnfoundapplication.models;

import com.google.gson.annotations.SerializedName;

/** Response của POST /admin/broadcast. */
public class BroadcastSendResponse {

    @SerializedName("success")
    private boolean success;

    @SerializedName("message")
    private String message;

    @SerializedName("data")
    private Data data;

    public boolean isSuccess() { return success; }
    public String getMessage() { return message; }
    public Data getData() { return data; }

    public static class Data {
        @SerializedName("id")
        private String id;

        @SerializedName("target")
        private String target;

        /** false = server chưa cấu hình Firebase key (demo mode). */
        @SerializedName("fcmEnabled")
        private boolean fcmEnabled;

        @SerializedName("successCount")
        private int successCount;

        @SerializedName("failureCount")
        private int failureCount;

        @SerializedName("recipientCount")
        private Integer recipientCount;

        public String getId() { return id; }
        public String getTarget() { return target; }
        public boolean isFcmEnabled() { return fcmEnabled; }
        public int getSuccessCount() { return successCount; }
        public int getFailureCount() { return failureCount; }
        public Integer getRecipientCount() { return recipientCount; }
    }
}
