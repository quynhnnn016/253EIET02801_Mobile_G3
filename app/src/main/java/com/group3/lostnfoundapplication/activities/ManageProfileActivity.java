package com.group3.lostnfoundapplication.activities;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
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
import com.group3.lostnfoundapplication.models.MeResponse;
import com.group3.lostnfoundapplication.models.User;
import com.group3.lostnfoundapplication.network.ApiClient;
import com.group3.lostnfoundapplication.utils.SessionManager;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * Manage Profile screen.
 *
 * <h3>Header</h3>
 * Shows user avatar, name, email, phone.  Data is pulled from two sources:
 * <ol>
 *   <li><b>SessionManager</b> — cached at login time, displayed instantly (no flicker).</li>
 *   <li>{@code GET /users/profile} — refreshes the header once the API responds.</li>
 * </ol>
 *
 * <h3>Content tabs (ViewPager2)</h3>
 * <ul>
 *   <li><b>My Posts</b> — {@link ProfilePostsFragment}: filter by status + sort by time.</li>
 *   <li><b>My Claims</b> — {@link ProfileClaimsFragment}: filter by claim status.</li>
 *   <li><b>Subscription</b> — placeholder (grey tab).</li>
 *   <li><b>Orders</b> — placeholder (grey tab).</li>
 * </ul>
 *
 * <h3>Settings</h3>
 * ⚙ gear icon on toolbar opens a bottom sheet / dialog with Edit Profile and Logout.
 */
public class ManageProfileActivity extends AppCompatActivity {

    private static final String TAG = "ManageProfileActivity";
    private static final int RC_EDIT_PROFILE = 101;

    // ── Header views ──────────────────────────────────────────────────────────
    private ImageView      ivAvatar;
    private TextView       tvProfileName;
    private TextView       tvProfileEmail;
    private TextView       tvProfilePhone;
    private MaterialButton btnEditProfile;

    /** Snapshot of live data — passed as extras to EditProfileActivity. */
    private User loadedUser = null;

    // ─────────────────────────────────────────────────────────────────────────
    // Lifecycle
    // ─────────────────────────────────────────────────────────────────────────

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_manage_profile);

        bindViews();
        setupViewPager();
        wireListeners();

        // 1. Show cached data immediately (no network wait)
        bindCachedProfile();

        // 2. Refresh from backend in background
        refreshProfileFromApi();
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Setup
    // ─────────────────────────────────────────────────────────────────────────

    private void bindViews() {
        ivAvatar       = findViewById(R.id.ivAvatar);
        tvProfileName  = findViewById(R.id.tvProfileName);
        tvProfileEmail = findViewById(R.id.tvProfileEmail);
        tvProfilePhone = findViewById(R.id.tvProfilePhone);
        btnEditProfile = findViewById(R.id.btnEditProfile);
    }

    private void setupViewPager() {
        ViewPager2  viewPager = findViewById(R.id.viewPager);
        TabLayout   tabLayout = findViewById(R.id.tabLayout);

        viewPager.setAdapter(new ProfilePagerAdapter(this));
        viewPager.setOffscreenPageLimit(2);  // keep Posts + Claims alive

        new TabLayoutMediator(tabLayout, viewPager, (tab, position) -> {
            switch (position) {
                case 0: tab.setText(getString(R.string.profile_tab_posts));        break;
                case 1: tab.setText(getString(R.string.profile_tab_claims));       break;
                case 2: tab.setText(getString(R.string.profile_tab_subscription)); break;
                case 3: tab.setText(getString(R.string.profile_tab_orders));       break;
            }
        }).attach();
    }

    private void wireListeners() {
        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        btnEditProfile.setOnClickListener(v -> openEditProfile());
        findViewById(R.id.btnSettings).setOnClickListener(v -> showSettingsDialog());
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Profile header — cached + live
    // ─────────────────────────────────────────────────────────────────────────

    /**
     * Populate header instantly from data saved in SharedPreferences at login time.
     * Shows "—" for fields that were never cached.
     */
    private void bindCachedProfile() {
        String name  = SessionManager.getUserName(this);
        String email = SessionManager.getUserEmail(this);
        String phone = SessionManager.getUserPhone(this);
        String photo = SessionManager.getUserPhotoUrl(this);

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
    }

    /** Fetch fresh data from backend; updates header and refreshes cache. */
    private void refreshProfileFromApi() {
        ApiClient.getService().getProfile().enqueue(new Callback<MeResponse>() {
            @Override
            public void onResponse(@NonNull Call<MeResponse> call, @NonNull Response<MeResponse> response) {
                if (!isFinishing() && response.isSuccessful()
                        && response.body() != null && response.body().getUser() != null) {
                    loadedUser = response.body().getUser();
                    bindLiveProfile(loadedUser);
                    // Keep cache fresh for next open
                    SessionManager.saveUserProfile(ManageProfileActivity.this,
                            loadedUser.getDisplayName(),
                            loadedUser.getEmail(),
                            loadedUser.getPhone(),
                            loadedUser.getPhotoUrl());
                } else {
                    Log.e(TAG, "GET /me failed. Code: " + response.code());
                }
            }

            @Override
            public void onFailure(@NonNull Call<MeResponse> call, @NonNull Throwable t) {
                Log.e(TAG, "GET /me network failure", t);
                // Cached data is already showing — no extra Toast needed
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
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Navigation
    // ─────────────────────────────────────────────────────────────────────────

    private void openEditProfile() {
        Intent intent = new Intent(this, EditProfileActivity.class);
        // Prefer live data; fall back to cache
        String name  = loadedUser != null ? loadedUser.getDisplayName()
                                          : SessionManager.getUserName(this);
        String phone = loadedUser != null ? loadedUser.getPhone()
                                          : SessionManager.getUserPhone(this);
        String email = loadedUser != null ? loadedUser.getEmail()
                                          : SessionManager.getUserEmail(this);
        String photo = loadedUser != null ? loadedUser.getPhotoUrl()
                                          : SessionManager.getUserPhotoUrl(this);
        if (name  != null) intent.putExtra(EditProfileActivity.EXTRA_NAME,  name);
        if (phone != null) intent.putExtra(EditProfileActivity.EXTRA_PHONE, phone);
        if (email != null) intent.putExtra(EditProfileActivity.EXTRA_EMAIL, email);
        if (photo != null) intent.putExtra(EditProfileActivity.EXTRA_PHOTO, photo);
        startActivityForResult(intent, RC_EDIT_PROFILE);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == RC_EDIT_PROFILE && resultCode == Activity.RESULT_OK) {
            refreshProfileFromApi();
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Settings dialog (gear icon)
    // ─────────────────────────────────────────────────────────────────────────

    private void showSettingsDialog() {
        new AlertDialog.Builder(this)
                .setTitle(getString(R.string.profile_settings_title))
                .setItems(new CharSequence[]{
                        getString(R.string.profile_edit_btn),
                        getString(R.string.action_logout)
                }, (dialog, which) -> {
                    if (which == 0) openEditProfile();
                    else            confirmLogout();
                })
                .show();
    }

    private void confirmLogout() {
        new AlertDialog.Builder(this)
                .setTitle(R.string.logout_confirm_title)
                .setMessage(R.string.logout_confirm_message)
                .setNegativeButton(R.string.action_cancel, null)
                .setPositiveButton(R.string.action_logout, (d, w) -> performLogout())
                .show();
    }

    private void performLogout() {
        SessionManager.clear(this);
        Intent intent = new Intent(this, LoginActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Helpers
    // ─────────────────────────────────────────────────────────────────────────

    private static String nonEmpty(String value, String fallback) {
        return (value != null && !value.isEmpty()) ? value : fallback;
    }

    // ─────────────────────────────────────────────────────────────────────────
    // ViewPager2 adapter
    // ─────────────────────────────────────────────────────────────────────────

    private static class ProfilePagerAdapter extends FragmentStateAdapter {

        ProfilePagerAdapter(@NonNull FragmentActivity fa) {
            super(fa);
        }

        @Override
        public int getItemCount() { return 4; }

        @NonNull
        @Override
        public Fragment createFragment(int position) {
            switch (position) {
                case 0:  return new ProfilePostsFragment();
                case 1:  return new ProfileClaimsFragment();
                default: return new PlaceholderFragment();
            }
        }
    }

    /**
     * Placeholder fragment for future tabs (Subscription, Orders).
     * Shows a "Coming soon" message.
     */
    public static class PlaceholderFragment extends Fragment {
        @Nullable
        @Override
        public android.view.View onCreateView(@NonNull android.view.LayoutInflater inflater,
                                              @Nullable android.view.ViewGroup container,
                                              @Nullable Bundle savedInstanceState) {
            android.widget.TextView tv = new android.widget.TextView(requireContext());
            tv.setText(requireContext().getString(R.string.profile_coming_soon));
            tv.setTextColor(0xFF888888);
            tv.setTextSize(15);
            tv.setGravity(android.view.Gravity.CENTER);
            tv.setPadding(48, 96, 48, 48);
            return tv;
        }
    }
}
