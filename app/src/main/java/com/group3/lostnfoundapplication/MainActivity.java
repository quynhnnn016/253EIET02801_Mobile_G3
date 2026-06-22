package com.group3.lostnfoundapplication;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.fragment.app.FragmentTransaction;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.group3.lostnfoundapplication.activities.CreatePostActivity;
import com.group3.lostnfoundapplication.activities.LoginActivity;
import com.group3.lostnfoundapplication.activities.NotificationActivity;
import com.group3.lostnfoundapplication.fragments.ManageFragment;
import com.group3.lostnfoundapplication.fragments.HomeFragment;
import com.group3.lostnfoundapplication.fragments.ProfileFragment;
import com.group3.lostnfoundapplication.fragments.SearchFragment;
import com.group3.lostnfoundapplication.models.UnreadCountResponse;
import com.group3.lostnfoundapplication.network.ApiClient;
import com.group3.lostnfoundapplication.utils.SessionManager;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * Main Activity with Bottom Navigation Bar (5 tabs).
 * Uses Fragment show/hide approach to avoid recreating fragments when switching tabs,
 * preserving scroll state and preventing flicker.
 *
 * <p>Tabs:
 * <ol>
 *   <li>Home — feed of posts</li>
 *   <li>Search — keyword + filter search</li>
 *   <li>Create — opens CreatePostActivity (not a fragment)</li>
 *   <li>My Claims — reuses ProfileClaimsFragment</li>
 *   <li>Profile — full profile with ViewPager2 tabs</li>
 * </ol>
 */
public class MainActivity extends AppCompatActivity {

    private static final String TAG = "MainActivity";

    // Fragment tags for show/hide management
    private static final String TAG_HOME       = "frag_home";
    private static final String TAG_SEARCH     = "frag_search";
    private static final String TAG_MANAGE     = "frag_manage";
    private static final String TAG_PROFILE    = "frag_profile";

    private BottomNavigationView bottomNavigation;
    private TextView tvBadgeCount;
    private View layoutBellIcon;

    /** Tracks which fragment tag is currently active (visible). */
    private String activeFragmentTag = TAG_HOME;

    /** Tracks the previously selected tab ID so the Create tab can restore it. */
    private int previousTabId = R.id.nav_home;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        ApiClient.init(this);

        Log.d(TAG, "MainActivity created — setting up Bottom Navigation.");

        // Bind views
        bottomNavigation = findViewById(R.id.bottomNavigation);
        tvBadgeCount     = findViewById(R.id.tvBadgeCount);
        layoutBellIcon   = findViewById(R.id.layoutBellIcon);

        // Bell icon click → open NotificationActivity
        layoutBellIcon.setOnClickListener(v -> {
            if (SessionManager.isLoggedIn(this)) {
                Intent intent = new Intent(this, NotificationActivity.class);
                startActivity(intent);
            } else {
                showLoginDialog();
            }
        });

        // Setup fragments (only on first creation, not on config change)
        if (savedInstanceState == null) {
            setupFragments();
        } else {
            // Restore active fragment tag after config change (e.g. locale switch recreate)
            activeFragmentTag = savedInstanceState.getString("activeFragmentTag", TAG_HOME);
            previousTabId = savedInstanceState.getInt("previousTabId", R.id.nav_home);
            // FragmentManager auto-restores fragment instances, but we must ensure
            // only the correct one is visible (others may all be shown or hidden incorrectly).
            restoreFragmentVisibility();
        }

        // Setup bottom navigation
        setupBottomNavigation();
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString("activeFragmentTag", activeFragmentTag);
        outState.putInt("previousTabId", previousTabId);
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Poll unread count when app resumes
        fetchUnreadCount();
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Fragment setup — show/hide approach
    // ─────────────────────────────────────────────────────────────────────────

    /**
     * Adds all fragments initially, showing only the Home tab.
     * This ensures fragments exist for show/hide without recreation.
     */
    private void setupFragments() {
        FragmentManager fm = getSupportFragmentManager();
        FragmentTransaction ft = fm.beginTransaction();

        HomeFragment homeFragment = new HomeFragment();
        SearchFragment searchFragment = new SearchFragment();
        ManageFragment manageFragment = new ManageFragment();
        ProfileFragment profileFragment = new ProfileFragment();

        ft.add(R.id.fragmentContainer, homeFragment,     TAG_HOME);
        ft.add(R.id.fragmentContainer, searchFragment,   TAG_SEARCH);
        ft.add(R.id.fragmentContainer, manageFragment,   TAG_MANAGE);
        ft.add(R.id.fragmentContainer, profileFragment,  TAG_PROFILE);

        // Show Home, hide rest
        ft.show(homeFragment);
        ft.hide(searchFragment);
        ft.hide(manageFragment);
        ft.hide(profileFragment);

        ft.commit();
        activeFragmentTag = TAG_HOME;
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Bottom Navigation
    // ─────────────────────────────────────────────────────────────────────────

    private void setupBottomNavigation() {
        bottomNavigation.setOnItemSelectedListener(item -> {
            int itemId = item.getItemId();

            if (itemId == R.id.nav_create) {
                // Create tab: open CreatePostActivity, don't switch fragment
                checkLoginAndRun(() -> {
                    Intent intent = new Intent(this, CreatePostActivity.class);
                    startActivity(intent);
                });
                // Restore previous tab selection (don't stay on Create)
                bottomNavigation.post(() -> bottomNavigation.setSelectedItemId(previousTabId));
                return false; // Don't actually select this tab
            }

            if (itemId == R.id.nav_home) {
                previousTabId = itemId;
                switchFragment(TAG_HOME);
            } else if (itemId == R.id.nav_search) {
                previousTabId = itemId;
                switchFragment(TAG_SEARCH);
            } else if (itemId == R.id.nav_manage) {
                // Only track previousTabId if the user is actually logged in
                if (!SessionManager.isLoggedIn(this)) {
                    checkLoginAndRun(() -> {});
                    return false;
                }
                previousTabId = itemId;
                switchFragment(TAG_MANAGE);
            } else if (itemId == R.id.nav_profile) {
                previousTabId = itemId;
                switchFragment(TAG_PROFILE);
            }

            return true;
        });

        // Default selection
        bottomNavigation.setSelectedItemId(R.id.nav_home);
    }

    /**
     * Switches visible fragment using show/hide — avoids recreation,
     * preserves scroll position and fragment state.
     */
    private void switchFragment(String targetTag) {
        if (targetTag.equals(activeFragmentTag)) return;

        FragmentManager fm = getSupportFragmentManager();
        Fragment currentFragment = fm.findFragmentByTag(activeFragmentTag);
        Fragment targetFragment = fm.findFragmentByTag(targetTag);

        if (currentFragment != null && targetFragment != null) {
            fm.beginTransaction()
                    .hide(currentFragment)
                    .show(targetFragment)
                    .commit();
            activeFragmentTag = targetTag;
        }
    }

    /**
     * After a configuration change (locale switch), FragmentManager restores all
     * fragment instances but their visibility state may be inconsistent. This method
     * hides every known fragment except the one that was active before the change.
     */
    private void restoreFragmentVisibility() {
        FragmentManager fm = getSupportFragmentManager();
        String[] allTags = {TAG_HOME, TAG_SEARCH, TAG_MANAGE, TAG_PROFILE};
        FragmentTransaction ft = fm.beginTransaction();
        boolean anyTransaction = false;
        for (String tag : allTags) {
            Fragment f = fm.findFragmentByTag(tag);
            if (f != null) {
                if (tag.equals(activeFragmentTag)) {
                    ft.show(f);
                } else {
                    ft.hide(f);
                }
                anyTransaction = true;
            }
        }
        if (anyTransaction) {
            ft.commitAllowingStateLoss();
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Notification badge
    // ─────────────────────────────────────────────────────────────────────────

    /**
     * Polls GET /notifications/unread-count when app resumes.
     * Updates the red badge on the bell icon.
     */
    private void fetchUnreadCount() {
        if (!SessionManager.isLoggedIn(this)) {
            tvBadgeCount.setVisibility(View.GONE);
            return;
        }

        ApiClient.getService().getUnreadCount().enqueue(new Callback<UnreadCountResponse>() {
            @Override
            public void onResponse(@NonNull Call<UnreadCountResponse> call,
                                   @NonNull Response<UnreadCountResponse> response) {
                if (isFinishing()) return;
                if (response.isSuccessful() && response.body() != null) {
                    int count = response.body().getCount();
                    updateBadge(count);
                } else {
                    Log.e(TAG, "GET /notifications/unread-count failed: " + response.code());
                    tvBadgeCount.setVisibility(View.GONE);
                }
            }

            @Override
            public void onFailure(@NonNull Call<UnreadCountResponse> call, @NonNull Throwable t) {
                Log.e(TAG, "Unread count fetch failed: " + t.getMessage());
                // Silently hide badge on failure
                if (!isFinishing()) {
                    tvBadgeCount.setVisibility(View.GONE);
                }
            }
        });
    }

    /**
     * Updates the red badge count on the bell icon.
     * Hides badge when count is 0, caps display at "99+".
     */
    private void updateBadge(int count) {
        if (count <= 0) {
            tvBadgeCount.setVisibility(View.GONE);
        } else {
            tvBadgeCount.setVisibility(View.VISIBLE);
            tvBadgeCount.setText(count > 99 ? "99+" : String.valueOf(count));
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Auth guard
    // ─────────────────────────────────────────────────────────────────────────

    private void checkLoginAndRun(Runnable action) {
        if (SessionManager.isLoggedIn(this)) {
            action.run();
        } else {
            showLoginDialog();
        }
    }

    private void showLoginDialog() {
        new AlertDialog.Builder(this)
                .setTitle(R.string.auth_guard_title)
                .setMessage(R.string.auth_guard_message)
                .setPositiveButton(R.string.auth_guard_login_btn, (dialog, which) -> {
                    Intent intent = new Intent(this, LoginActivity.class);
                    intent.putExtra("is_from_protected_action", true);
                    startActivity(intent);
                })
                .setNegativeButton(R.string.auth_guard_cancel_btn, null)
                .show();
    }
}