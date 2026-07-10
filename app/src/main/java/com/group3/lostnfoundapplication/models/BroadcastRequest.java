package com.group3.lostnfoundapplication.models;

import com.google.gson.annotations.SerializedName;

import java.util.List;

/** Body của POST /admin/broadcast (gửi push tới ALL hoặc SELECTED user). */
public class BroadcastRequest {

    public static final String TARGET_ALL = "ALL";
    public static final String TARGET_SELECTED = "SELECTED";

    @SerializedName("title")
    private final String title;

    @SerializedName("message")
    private final String message;

    /** "ALL" | "SELECTED". */
    @SerializedName("target")
    private final String target;

    /** Chỉ dùng khi target = SELECTED. */
    @SerializedName("userIds")
    private final List<String> userIds;

    /** Đánh dấu nguồn gửi để lưu lịch sử: app mobile. */
    @SerializedName("sentFrom")
    private final String sentFrom = "MOBILE_APP";

    public BroadcastRequest(String title, String message, String target, List<String> userIds) {
        this.title = title;
        this.message = message;
        this.target = target;
        this.userIds = userIds;
    }

    public static BroadcastRequest toAll(String title, String message) {
        return new BroadcastRequest(title, message, TARGET_ALL, null);
    }

    public static BroadcastRequest toSelected(String title, String message, List<String> userIds) {
        return new BroadcastRequest(title, message, TARGET_SELECTED, userIds);
    }
}
