package com.group3.lostnfoundapplication.models;

import com.google.gson.annotations.SerializedName;

/**
 * Request body for {@code POST /subscriptions/upgrade} (T3 Phase-3 backend).
 *
 * <p>{@code tier} is the target plan ("PRO"/"PREMIUM"); {@code mock_payment_token}
 * is a fake gateway token of the form {@code "MOCK_" + System.currentTimeMillis()}
 * produced by the mock-payment sheet.</p>
 */
public class UpgradeSubscriptionRequest {

    @SerializedName("plan")
    private String tier;

    @SerializedName("mock_payment_token")
    private String mockPaymentToken;

    public UpgradeSubscriptionRequest(String tier, String mockPaymentToken) {
        this.tier = tier;
        this.mockPaymentToken = mockPaymentToken;
    }

    public String getTier() { return tier; }
    public void setTier(String tier) { this.tier = tier; }

    public String getMockPaymentToken() { return mockPaymentToken; }
    public void setMockPaymentToken(String mockPaymentToken) { this.mockPaymentToken = mockPaymentToken; }
}
