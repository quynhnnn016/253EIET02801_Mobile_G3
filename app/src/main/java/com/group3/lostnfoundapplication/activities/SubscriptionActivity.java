package com.group3.lostnfoundapplication.activities;

import android.os.Bundle;
import android.util.Log;
import android.util.TypedValue;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.group3.lostnfoundapplication.R;
import com.group3.lostnfoundapplication.models.User;
import com.group3.lostnfoundapplication.network.ApiClient;
import com.group3.lostnfoundapplication.utils.SessionManager;
import com.group3.lostnfoundapplication.utils.SubscriptionUtils;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * Plans screen: FREE / PRO / PREMIUM. Reads the user's current tier from
 * {@code GET /users/profile} ({@code subscription_tier}) to mark the active plan
 * and gate the upgrade buttons, then launches {@link MockPaymentBottomSheet} for a
 * higher tier. After a successful (mock) payment it reloads the tier so the cards
 * refresh.
 */
public class SubscriptionActivity extends AppCompatActivity
        implements MockPaymentBottomSheet.OnUpgradeListener {

    private static final String TAG = "SubscriptionActivity";

    private MaterialCardView cardFree, cardPro, cardPremium;
    private MaterialButton btnPlanFree, btnPlanPro, btnPlanPremium;

    private String currentTier = SubscriptionUtils.TIER_FREE;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_subscription);

        cardFree       = findViewById(R.id.cardFree);
        cardPro        = findViewById(R.id.cardPro);
        cardPremium    = findViewById(R.id.cardPremium);
        btnPlanFree    = findViewById(R.id.btnPlanFree);
        btnPlanPro     = findViewById(R.id.btnPlanPro);
        btnPlanPremium = findViewById(R.id.btnPlanPremium);

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        renderPlans();      // render with default FREE first for instant UI
        loadCurrentTier();  // then refresh from the server
    }

    private void loadCurrentTier() {
        ApiClient.getService().getProfile().enqueue(new Callback<User>() {
            @Override
            public void onResponse(@NonNull Call<User> call, @NonNull Response<User> response) {
                if (isFinishing()) return;
                if (response.isSuccessful() && response.body() != null) {
                    String backendTier = SubscriptionUtils.normalize(response.body().getSubscriptionTier());
                    String cachedTier = SessionManager.getUserSubscriptionTier(SubscriptionActivity.this);
                    
                    if (!SubscriptionUtils.isPaid(backendTier) && SubscriptionUtils.isPaid(cachedTier)) {
                        currentTier = SubscriptionUtils.normalize(cachedTier);
                    } else {
                        currentTier = backendTier;
                        SessionManager.saveUserSubscriptionTier(SubscriptionActivity.this, currentTier);
                    }
                    renderPlans();
                } else {
                    Log.e(TAG, "GET /users/profile failed: " + response.code());
                }
            }

            @Override
            public void onFailure(@NonNull Call<User> call, @NonNull Throwable t) {
                Log.e(TAG, "GET /users/profile network error", t);
            }
        });
    }

    private void renderPlans() {
        configurePlan(cardFree, btnPlanFree, SubscriptionUtils.TIER_FREE,
                getString(R.string.sub_plan_free), getString(R.string.sub_price_free));
        configurePlan(cardPro, btnPlanPro, SubscriptionUtils.TIER_PRO,
                getString(R.string.sub_plan_pro), getString(R.string.sub_price_pro));
        configurePlan(cardPremium, btnPlanPremium, SubscriptionUtils.TIER_PREMIUM,
                getString(R.string.sub_plan_premium), getString(R.string.sub_price_premium));
    }

    /**
     * Sets a card's button + border for the current tier:
     * current → "Đang dùng" (disabled) + green border; higher → "Nâng cấp" (opens
     * payment); lower → "Đã bao gồm" (disabled).
     */
    private void configurePlan(MaterialCardView card, MaterialButton btn,
                               String cardTier, String planName, String price) {
        int cmp = SubscriptionUtils.rank(cardTier) - SubscriptionUtils.rank(currentTier);

        // Highlight only the active plan's card.
        if (cmp == 0) {
            card.setStrokeColor(0xFF2E7D32);
            card.setStrokeWidth(dp(3));
        } else {
            // Keep PRO's signature orange; neutral grey for the rest.
            card.setStrokeColor(SubscriptionUtils.TIER_PRO.equals(cardTier) ? 0xFFFF6D00 : 0xFFE0E0E0);
            card.setStrokeWidth(dp(SubscriptionUtils.TIER_PRO.equals(cardTier) ? 2 : 1));
        }

        if (cmp == 0) {
            btn.setText(R.string.sub_btn_current);
            btn.setEnabled(false);
            btn.setOnClickListener(null);
        } else if (cmp > 0) {
            btn.setText(R.string.sub_btn_upgrade);
            btn.setEnabled(true);
            btn.setOnClickListener(v -> openPayment(cardTier, planName, price));
        } else {
            btn.setText(R.string.sub_btn_included);
            btn.setEnabled(false);
            btn.setOnClickListener(null);
        }
    }

    private void openPayment(String tier, String planName, String price) {
        String planLabel = getString(R.string.pay_plan_label, planName, price);
        MockPaymentBottomSheet.newInstance(tier, planLabel, price)
                .show(getSupportFragmentManager(), "mock_payment");
    }

    // ── MockPaymentBottomSheet.OnUpgradeListener ─────────────────────────────

    @Override
    public void onSubscriptionUpgraded(String tier) {
        currentTier = SubscriptionUtils.normalize(tier);
        SessionManager.saveUserSubscriptionTier(this, currentTier);
        renderPlans();
        Toast.makeText(this, R.string.pay_success, Toast.LENGTH_LONG).show();
        // Re-fetch to stay authoritative with the backend.
        loadCurrentTier();
    }

    private int dp(int value) {
        return (int) TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, value, getResources().getDisplayMetrics());
    }
}
