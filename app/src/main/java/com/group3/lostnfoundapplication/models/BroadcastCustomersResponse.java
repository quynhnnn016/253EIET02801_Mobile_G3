package com.group3.lostnfoundapplication.models;

import com.google.gson.annotations.SerializedName;

import java.util.List;

/** Response của GET /admin/broadcast/users — danh sách khách hàng để chọn người nhận. */
public class BroadcastCustomersResponse {

    @SerializedName("success")
    private boolean success;

    @SerializedName("message")
    private String message;

    @SerializedName("data")
    private List<Customer> data;

    public boolean isSuccess() { return success; }
    public String getMessage() { return message; }
    public List<Customer> getData() { return data; }

    public static class Customer {
        @SerializedName("id")
        private String id;

        @SerializedName("name")
        private String name;

        @SerializedName("email")
        private String email;

        @SerializedName("username")
        private String username;

        /** Số thiết bị đã đăng ký nhận push của user này. */
        @SerializedName("deviceCount")
        private int deviceCount;

        public String getId() { return id; }
        public String getName() { return name; }
        public String getEmail() { return email; }
        public String getUsername() { return username; }
        public int getDeviceCount() { return deviceCount; }
    }
}
