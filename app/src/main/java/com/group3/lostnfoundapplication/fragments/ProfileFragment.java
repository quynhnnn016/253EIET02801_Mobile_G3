package com.group3.lostnfoundapplication.fragments;

import android.app.Activity;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentActivity;
import androidx.viewpager2.adapter.FragmentStateAdapter;
import androidx.viewpager2.widget.ViewPager2;

import com.bumptech.glide.Glide;
import com.bumptech.glide.request.RequestOptions;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.tabs.TabLayout;
import com.google.android.material.tabs.TabLayoutMediator;
import com.group3.lostnfoundapplication.R;
import com.group3.lostnfoundapplication.activities.EditProfileActivity;
import com.group3.lostnfoundapplication.activities.LoginActivity;
import com.group3.lostnfoundapplication.activities.ProfileClaimsFragment;
import com.group3.lostnfoundapplication.activities.ProfilePostsFragment;
import com.group3.lostnfoundapplication.activities.SubscriptionActivity;
import com.group3.lostnfoundapplication.models.User;
import com.group3.lostnfoundapplication.network.ApiClient;
import com.group3.lostnfoundapplication.utils.LocaleUtils;
import com.group3.lostnfoundapplication.utils.SessionManager;
import com.group3.lostnfoundapplication.utils.SubscriptionUtils;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * Fragment for the Profile tab in bottom navigation.
 * Shows user profile header + ViewPager2 with My Posts / My Claims tabs.
 * When not logged in, shows a login prompt instead.
 */
public class ProfileFragment extends Fragment {

    private static final String TAG = "ProfileFragment";
    private static final int RC_EDIT_PROFILE = 201;

    // Header views
    private View layoutProfileHeader;
    private LinearLayout layoutLoginPrompt;
    private ImageView ivAvatar;
    private TextView tvProfileName;
    private TextView tvProfileEmail;
    private TextView tvProfilePhone;
    private TextView tvProfileTierBadge;
    private MaterialButton btnEditProfile;
    private ViewPager2 viewPager;
    private TabLayout tabLayout;
    private View btnSettings;

    private User loadedUser = null;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_profile, container, false);

        bindViews(view);
        wireListeners(view);

        return view;
    }

    @Override
    public void onResume() {
        super.onResume();
        // Refresh login state each time tab is shown
        updateLoginState();
    }

    private void bindViews(View view) {
        layoutProfileHeader = view.findViewById(R.id.layoutProfileHeader);
        layoutLoginPrompt   = view.findViewById(R.id.layoutLoginPrompt);
        ivAvatar            = view.findViewById(R.id.ivAvatar);
        tvProfileName       = view.findViewById(R.id.tvProfileName);
        tvProfileEmail      = view.findViewById(R.id.tvProfileEmail);
        tvProfilePhone      = view.findViewById(R.id.tvProfilePhone);
        tvProfileTierBadge  = view.findViewById(R.id.tvProfileTierBadge);
        btnEditProfile      = view.findViewById(R.id.btnEditProfile);
        viewPager           = view.findViewById(R.id.viewPager);
        tabLayout           = view.findViewById(R.id.tabLayout);
        btnSettings         = view.findViewById(R.id.btnSettings);
    }

    private void wireListeners(View view) {
        btnEditProfile.setOnClickListener(v -> openEditProfile());
        btnSettings.setOnClickListener(v -> showSettingsDialog());

        tvProfileTierBadge.setOnClickListener(v ->
                startActivity(new Intent(requireContext(), SubscriptionActivity.class)));

        // Login prompt button
        View btnLoginPrompt = view.findViewById(R.id.btnLoginPrompt);
        if (btnLoginPrompt != null) {
            btnLoginPrompt.setOnClickListener(v -> {
                Intent intent = new Intent(requireContext(), LoginActivity.class);
                intent.putExtra("is_from_protected_action", true);
                startActivity(intent);
            });
        }
    }

    private void updateLoginState() {
        if (SessionManager.isLoggedIn(requireContext())) {
            // Show profile content
            layoutLoginPrompt.setVisibility(View.GONE);
            layoutProfileHeader.setVisibility(View.VISIBLE);
            viewPager.setVisibility(View.VISIBLE);
            tabLayout.setVisibility(View.VISIBLE);
            btnSettings.setVisibility(View.VISIBLE);

            setupViewPager();
            bindCachedProfile();
            refreshProfileFromApi();
        } else {
            // Show login prompt, hide profile content
            layoutLoginPrompt.setVisibility(View.VISIBLE);
            layoutProfileHeader.setVisibility(View.GONE);
            viewPager.setVisibility(View.GONE);
            tabLayout.setVisibility(View.GONE);
            btnSettings.setVisibility(View.GONE);
        }
    }

    private void setupViewPager() {
        if (viewPager.getAdapter() != null) return; // Already setup

        viewPager.setAdapter(new ProfilePagerAdapter(this));
        viewPager.setOffscreenPageLimit(2);

        new TabLayoutMediator(tabLayout, viewPager, (tab, position) -> {
            switch (position) {
                case 0: tab.setText(getString(R.string.profile_tab_subscription)); break;
                case 1: tab.setText(getString(R.string.profile_tab_orders));       break;
            }
        }).attach();
    }

    private void bindCachedProfile() {
        String name  = SessionManager.getUserName(requireContext());
        String email = SessionManager.getUserEmail(requireContext());
        String phone = SessionManager.getUserPhone(requireContext());
        String photo = SessionManager.getUserPhotoUrl(requireContext());

        tvProfileName.setText (nonEmpty(name,  getString(R.string.profile_name_unknown)));
        tvProfileEmail.setText(nonEmpty(email, getString(R.string.profile_no_email)));
        tvProfilePhone.setText(nonEmpty(phone, getString(R.string.profile_no_phone)));

        if (photo != null && !photo.isEmpty()) {
            Glide.with(this)
                    .load(photo)
                    .apply(RequestOptions.circleCropTransform())
                    .placeholder(android.R.drawable.ic_menu_myplaces)
                    .into(ivAvatar);
        }

        String cachedTier = SessionManager.getUserSubscriptionTier(requireContext());
        applyTierBadge(cachedTier);
    }

    private void refreshProfileFromApi() {
        ApiClient.getService().getProfile().enqueue(new Callback<User>() {
            @Override
            public void onResponse(@NonNull Call<User> call, @NonNull Response<User> response) {
                if (!isAdded()) return;
                if (response.isSuccessful() && response.body() != null) {
                    loadedUser = response.body();
                    bindLiveProfile(loadedUser);
                    SessionManager.saveUserProfile(requireContext(),
                            loadedUser.getDisplayName(),
                            loadedUser.getEmail(),
                            loadedUser.getPhone(),
                            loadedUser.getPhotoUrl());
                } else {
                    Log.e(TAG, "GET /auth/profile failed. Code: " + response.code());
                }
            }

            @Override
            public void onFailure(@NonNull Call<User> call, @NonNull Throwable t) {
                Log.e(TAG, "GET /auth/profile network failure", t);
            }
        });
    }

    private void bindLiveProfile(User user) {
        tvProfileName.setText (nonEmpty(user.getDisplayName(), getString(R.string.profile_name_unknown)));
        tvProfileEmail.setText(nonEmpty(user.getEmail(),       getString(R.string.profile_no_email)));
        tvProfilePhone.setText(nonEmpty(user.getPhone(),       getString(R.string.profile_no_phone)));

        if (user.getPhotoUrl() != null && !user.getPhotoUrl().isEmpty()) {
            Glide.with(this)
                    .load(user.getPhotoUrl())
                    .apply(RequestOptions.circleCropTransform())
                    .placeholder(android.R.drawable.ic_menu_myplaces)
                    .into(ivAvatar);
        }

        String backendTier = SubscriptionUtils.normalize(user.getSubscriptionTier());
        String cachedTier = SessionManager.getUserSubscriptionTier(requireContext());
        
        String tierToApply = backendTier;
        if (!SubscriptionUtils.isPaid(backendTier) && SubscriptionUtils.isPaid(cachedTier)) {
            tierToApply = cachedTier;
        } else {
            SessionManager.saveUserSubscriptionTier(requireContext(), backendTier);
        }
        applyTierBadge(tierToApply);
    }

    /**
     * Renders the tier chip next to the name: PRO/PREMIUM show the tier in its
     * accent colour; FREE shows an orange "Upgrade" call-to-action. Tapping it
     * always opens {@link SubscriptionActivity}.
     */
    private void applyTierBadge(String tier) {
        if (tvProfileTierBadge == null) return;
        String norm = SubscriptionUtils.normalize(tier);
        if (SubscriptionUtils.isPaid(norm)) {
            tvProfileTierBadge.setText(norm);
            tvProfileTierBadge.setBackgroundTintList(
                    ColorStateList.valueOf(SubscriptionUtils.badgeColor(norm)));
        } else {
            tvProfileTierBadge.setText(getString(R.string.sub_btn_upgrade));
            tvProfileTierBadge.setBackgroundTintList(ColorStateList.valueOf(0xFFFF6D00));
        }
    }

    // ── Navigation ───────────────────────────────────────────────────────────

    private void openEditProfile() {
        Intent intent = new Intent(requireContext(), EditProfileActivity.class);
        String name  = loadedUser != null ? loadedUser.getDisplayName()
                                          : SessionManager.getUserName(requireContext());
        String phone = loadedUser != null ? loadedUser.getPhone()
                                          : SessionManager.getUserPhone(requireContext());
        String email = loadedUser != null ? loadedUser.getEmail()
                                          : SessionManager.getUserEmail(requireContext());
        String photo = loadedUser != null ? loadedUser.getPhotoUrl()
                                          : SessionManager.getUserPhotoUrl(requireContext());
        if (name  != null) intent.putExtra(EditProfileActivity.EXTRA_NAME,  name);
        if (phone != null) intent.putExtra(EditProfileActivity.EXTRA_PHONE, phone);
        if (email != null) intent.putExtra(EditProfileActivity.EXTRA_EMAIL, email);
        if (photo != null) intent.putExtra(EditProfileActivity.EXTRA_PHOTO, photo);
        startActivityForResult(intent, RC_EDIT_PROFILE);
    }

    @Override
    public void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == RC_EDIT_PROFILE && resultCode == Activity.RESULT_OK) {
            refreshProfileFromApi();
        }
    }

    // ── Settings dialog ──────────────────────────────────────────────────────

    private void showSettingsDialog() {
        new AlertDialog.Builder(requireContext())
                .setTitle(getString(R.string.profile_settings_title))
                .setItems(new CharSequence[]{
                        getString(R.string.profile_edit_btn),
                        getString(R.string.settings_language_item),
                        getString(R.string.action_logout)
                }, (dialog, which) -> {
                    if      (which == 0) openEditProfile();
                    else if (which == 1) showLanguageDialog();
                    else                 confirmLogout();
                })
                .show();
    }

    private void showLanguageDialog() {
        boolean english = LocaleUtils.isEnglish();
        new AlertDialog.Builder(requireContext())
                .setTitle(R.string.settings_language_dialog_title)
                .setSingleChoiceItems(
                        new CharSequence[]{
                                getString(R.string.lang_option_english),
                                getString(R.string.lang_option_vietnamese)
                        },
                        english ? 0 : 1,
                        (dialog, which) -> {
                            String newLang = which == 0 ? LocaleUtils.LANG_EN : LocaleUtils.LANG_VI;
                            boolean changed = (english && which == 1) || (!english && which == 0);
                            if (changed) {
                                LocaleUtils.setLanguage(newLang);
                                dialog.dismiss();
                                promptAppRestart();
                            } else {
                                dialog.dismiss();
                            }
                        })
                .show();
    }

    private void promptAppRestart() {
        new AlertDialog.Builder(requireContext())
                .setTitle(R.string.lang_restart_title)
                .setMessage(R.string.lang_restart_message)
                .setPositiveButton(R.string.lang_restart_button, (dialog, which) -> {
                    android.content.Intent intent = new android.content.Intent(requireContext(), com.group3.lostnfoundapplication.MainActivity.class);
                    intent.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK | android.content.Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    startActivity(intent);
                    Runtime.getRuntime().exit(0);
                })
                .setNegativeButton(R.string.action_cancel, null)
                .setCancelable(false)
                .show();
    }

    private void confirmLogout() {
        new AlertDialog.Builder(requireContext())
                .setTitle(R.string.logout_confirm_title)
                .setMessage(R.string.logout_confirm_message)
                .setNegativeButton(R.string.action_cancel, null)
                .setPositiveButton(R.string.action_logout, (d, w) -> performLogout())
                .show();
    }

    private void performLogout() {
        // Gỡ FCM token khỏi user trên server trước khi xoá session (cần JWT)
        com.group3.lostnfoundapplication.utils.FcmUtils.unregisterDeviceToken(requireContext());
        SessionManager.clear(requireContext());
        Intent intent = new Intent(requireContext(), LoginActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        requireActivity().finish();
    }

    // ── Helpers ──────────────────────────────────────────────────────────────

    private static String nonEmpty(String value, String fallback) {
        return (value != null && !value.isEmpty()) ? value : fallback;
    }

    // ── ViewPager2 adapter ───────────────────────────────────────────────────

    private static class ProfilePagerAdapter extends FragmentStateAdapter {

        ProfilePagerAdapter(@NonNull Fragment fragment) {
            super(fragment);
        }

        @Override
        public int getItemCount() { return 2; }

        @NonNull
        @Override
        public Fragment createFragment(int position) {
            // Tab 0 = Subscription (current plan + upgrade); tab 1 = Orders (mock).
            if (position == 0) return new SubscriptionFragment();
            return new OrdersFragment();
        }
    }

    /** Placeholder fragment for future tabs. */
    public static class PlaceholderFragment extends Fragment {
        @Nullable
        @Override
        public View onCreateView(@NonNull LayoutInflater inflater,
                                 @Nullable ViewGroup container,
                                 @Nullable Bundle savedInstanceState) {
            TextView tv = new TextView(requireContext());
            tv.setText(requireContext().getString(R.string.profile_coming_soon));
            tv.setTextColor(0xFF888888);
            tv.setTextSize(15);
            tv.setGravity(android.view.Gravity.CENTER);
            tv.setPadding(48, 96, 48, 48);
            return tv;
        }
    }
}
