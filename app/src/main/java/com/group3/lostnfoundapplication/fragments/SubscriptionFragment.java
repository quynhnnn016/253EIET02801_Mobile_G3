package com.group3.lostnfoundapplication.fragments;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.google.android.material.button.MaterialButton;
import com.group3.lostnfoundapplication.R;
import com.group3.lostnfoundapplication.activities.SubscriptionActivity;
import com.group3.lostnfoundapplication.models.User;
import com.group3.lostnfoundapplication.network.ApiClient;
import com.group3.lostnfoundapplication.utils.SubscriptionUtils;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * "Subscription" tab inside the Profile screen. Shows the user's current plan
 * (tier, price, benefits) and a CTA into {@link SubscriptionActivity} to compare
 * plans / upgrade. Refreshes the tier on resume so it reflects a just-completed
 * upgrade.
 */
public class SubscriptionFragment extends Fragment {

    private static final String TAG = "SubscriptionFragment";

    private TextView tvCurrentTier;
    private TextView tvCurrentPrice;
    private TextView tvCurrentFeatures;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_subscription, container, false);

        tvCurrentTier     = view.findViewById(R.id.tvCurrentTier);
        tvCurrentPrice    = view.findViewById(R.id.tvCurrentPrice);
        tvCurrentFeatures = view.findViewById(R.id.tvCurrentFeatures);

        MaterialButton btnViewPlans = view.findViewById(R.id.btnViewPlans);
        btnViewPlans.setOnClickListener(v ->
                startActivity(new Intent(requireContext(), SubscriptionActivity.class)));

        render(SubscriptionUtils.TIER_FREE); // instant default; refreshed from API below
        return view;
    }

    @Override
    public void onResume() {
        super.onResume();
        loadTier();
    }

    private void loadTier() {
        ApiClient.getService().getProfile().enqueue(new Callback<User>() {
            @Override
            public void onResponse(@NonNull Call<User> call, @NonNull Response<User> response) {
                if (!isAdded()) return;
                if (response.isSuccessful() && response.body() != null) {
                    String backendTier = SubscriptionUtils.normalize(response.body().getSubscriptionTier());
                    String cachedTier = com.group3.lostnfoundapplication.utils.SessionManager.getUserSubscriptionTier(requireContext());
                    
                    String tierToRender = backendTier;
                    if (!SubscriptionUtils.isPaid(backendTier) && SubscriptionUtils.isPaid(cachedTier)) {
                        tierToRender = cachedTier;
                    }
                    render(tierToRender);
                }
            }

            @Override
            public void onFailure(@NonNull Call<User> call, @NonNull Throwable t) {
                Log.w(TAG, "Couldn't load tier", t);
            }
        });
    }

    private void render(String tier) {
        if (tvCurrentTier == null) return;
        String norm = SubscriptionUtils.normalize(tier);

        tvCurrentTier.setText(norm);
        tvCurrentTier.setBackgroundTintList(
                ColorStateList.valueOf(SubscriptionUtils.badgeColor(norm)));

        int priceRes, featuresRes;
        switch (norm) {
            case SubscriptionUtils.TIER_PREMIUM:
                priceRes = R.string.sub_price_premium;
                featuresRes = R.string.sub_features_premium;
                break;
            case SubscriptionUtils.TIER_PRO:
                priceRes = R.string.sub_price_pro;
                featuresRes = R.string.sub_features_pro;
                break;
            default:
                priceRes = R.string.sub_price_free;
                featuresRes = R.string.sub_features_free;
                break;
        }
        tvCurrentPrice.setText(priceRes);
        tvCurrentFeatures.setText(featuresRes);
    }
}
