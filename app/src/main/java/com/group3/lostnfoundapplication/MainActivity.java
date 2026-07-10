package com.group3.lostnfoundapplication;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.GravityCompat;
import androidx.drawerlayout.widget.DrawerLayout;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.fragment.app.FragmentTransaction;

import com.bumptech.glide.Glide;
import com.bumptech.glide.request.RequestOptions;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.group3.lostnfoundapplication.activities.CreatePostActivity;
import com.group3.lostnfoundapplication.activities.LoginActivity;
import com.group3.lostnfoundapplication.activities.ManageProfileActivity;
import com.group3.lostnfoundapplication.activities.MyPostsActivity;
import com.group3.lostnfoundapplication.activities.NotificationActivity;
import com.group3.lostnfoundapplication.activities.SubscriptionActivity;
import com.group3.lostnfoundapplication.fragments.ManageFragment;
import com.group3.lostnfoundapplication.fragments.HomeFragment;
import com.group3.lostnfoundapplication.fragments.ChatFragment;
import com.group3.lostnfoundapplication.fragments.MatchingFragment;
import com.group3.lostnfoundapplication.models.UnreadCountResponse;
import com.group3.lostnfoundapplication.models.User;
import com.group3.lostnfoundapplication.network.ApiClient;
import com.group3.lostnfoundapplication.activities.AdminBroadcastActivity;
import com.group3.lostnfoundapplication.utils.FcmUtils;
import com.group3.lostnfoundapplication.utils.LocaleUtils;
import com.group3.lostnfoundapplication.utils.SessionManager;
import com.group3.lostnfoundapplication.utils.ThemeUtils;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * Main Activity: a {@link DrawerLayout} hosting a top toolbar, a fragment container
 * and a Bottom Navigation Bar. Fragments use a show/hide approach to avoid recreation
 * when switching tabs, preserving scroll state and preventing flicker.
 *
 * <p>Bottom navigation tabs:
 * <ol>
 *   <li>Home — feed / search ({@link HomeFragment})</li>
 *   <li>Create — opens CreatePostActivity (not a fragment)</li>
 *   <li>Manage — My Posts + My Claims ({@link ManageFragment})</li>
 *   <li>Matching — match suggestions ({@link MatchingFragment})</li>
 *   <li>Chat — messaging ({@link ChatFragment})</li>
 * </ol>
 *
 * <p>The hamburger in the toolbar opens a left navigation drawer whose header shows the
 * signed-in user (avatar / name / email) and whose menu links to Profile, My Posts,
 * Notifications, Subscription and Logout. Protected destinations are gated behind login.
 */
public class MainActivity extends AppCompatActivity {

    private static final String TAG = "MainActivity";

    /** Optional intent extra: a {@code R.id.nav_*} id to select on launch/resume
     *  (e.g. used by ChatDetailActivity's back button to land on the Chat tab
     *  instead of whatever screen — often a post — originally opened the chat). */
    public static final String EXTRA_OPEN_TAB = "extra_open_tab";

    // Fragment tags for show/hide management
    private static final String TAG_HOME       = "frag_home";
    private static final String TAG_MANAGE     = "frag_manage";
    private static final String TAG_MATCHING   = "frag_matching";
    private static final String TAG_CHAT       = "frag_chat";

    private BottomNavigationView bottomNavigation;
    private TextView tvBadgeCount;
    private View layoutBellIcon;

    // Navigation drawer
    private DrawerLayout drawerLayout;
    private ImageView ivDrawerAvatar;
    private TextView tvDrawerName;
    private TextView tvDrawerSubtitle;
    private TextView tvDrawerHello;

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

        // Navigation drawer (hamburger, header, menu, back-press handling)
        setupNavigationDrawer();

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

        applyOpenTabExtra(getIntent());

        // Android 13+: xin quyền hiển thị notification (FCM broadcast)
        requestNotificationPermissionIfNeeded();
    }

    /** Android 13+ requires the POST_NOTIFICATIONS runtime permission for push. */
    private void requestNotificationPermissionIfNeeded() {
        if (android.os.Build.VERSION.SDK_INT >= 33
                && androidx.core.content.ContextCompat.checkSelfPermission(
                        this, android.Manifest.permission.POST_NOTIFICATIONS)
                   != android.content.pm.PackageManager.PERMISSION_GRANTED) {
            androidx.core.app.ActivityCompat.requestPermissions(
                    this, new String[]{android.Manifest.permission.POST_NOTIFICATIONS}, 1001);
        }
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        applyOpenTabExtra(intent);
    }

    /** Selects the tab requested via {@link #EXTRA_OPEN_TAB}, if present. */
    private void applyOpenTabExtra(Intent intent) {
        int tabId = intent.getIntExtra(EXTRA_OPEN_TAB, -1);
        if (tabId != -1) {
            bottomNavigation.setSelectedItemId(tabId);
        }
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
        // Refresh the drawer header (login state may have changed while away)
        bindDrawerHeaderFromSession();
        if (SessionManager.isLoggedIn(this)) {
            refreshDrawerHeaderFromApi();
        }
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
        ManageFragment manageFragment = new ManageFragment();
        MatchingFragment matchingFragment = new MatchingFragment();
        ChatFragment chatFragment = new ChatFragment();

        ft.add(R.id.fragmentContainer, homeFragment,      TAG_HOME);
        ft.add(R.id.fragmentContainer, manageFragment,    TAG_MANAGE);
        ft.add(R.id.fragmentContainer, matchingFragment,  TAG_MATCHING);
        ft.add(R.id.fragmentContainer, chatFragment,      TAG_CHAT);

        // Show Home, hide rest
        ft.show(homeFragment);
        ft.hide(manageFragment);
        ft.hide(matchingFragment);
        ft.hide(chatFragment);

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
            } else if (itemId == R.id.nav_manage) {
                // Only track previousTabId if the user is actually logged in
                if (!SessionManager.isLoggedIn(this)) {
                    checkLoginAndRun(() -> {});
                    return false;
                }
                previousTabId = itemId;
                switchFragment(TAG_MANAGE);
            } else if (itemId == R.id.nav_matching) {
                previousTabId = itemId;
                switchFragment(TAG_MATCHING);
            } else if (itemId == R.id.nav_chat) {
                previousTabId = itemId;
                switchFragment(TAG_CHAT);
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
        String[] allTags = {TAG_HOME, TAG_MANAGE, TAG_MATCHING, TAG_CHAT};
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
    // Navigation drawer
    // ─────────────────────────────────────────────────────────────────────────

    /**
     * Binds the custom drawer (white header + blue banner + menu list), wires the
     * hamburger toggle, the close button, quick actions and menu rows, and makes the
     * back button close the drawer when it is open.
     */
    private void setupNavigationDrawer() {
        drawerLayout = findViewById(R.id.drawerLayout);

        ivDrawerAvatar   = findViewById(R.id.ivDrawerAvatar);
        tvDrawerName     = findViewById(R.id.tvDrawerName);
        tvDrawerSubtitle = findViewById(R.id.tvDrawerSubtitle);
        tvDrawerHello    = findViewById(R.id.tvDrawerHello);

        // Hamburger (toolbar) opens, ✕ (drawer header) closes
        findViewById(R.id.btnDrawerToggle).setOnClickListener(
                v -> drawerLayout.openDrawer(GravityCompat.START));
        findViewById(R.id.btnDrawerClose).setOnClickListener(
                v -> drawerLayout.closeDrawer(GravityCompat.START));

        // Tapping the header row opens the full profile (or login when signed out)
        findViewById(R.id.layoutDrawerHeader).setOnClickListener(
                v -> openFromDrawer(() -> startActivity(new Intent(this, ManageProfileActivity.class))));

        // Quick actions (blue banner)
        findViewById(R.id.qaProfile).setOnClickListener(
                v -> openFromDrawer(() -> startActivity(new Intent(this, ManageProfileActivity.class))));
        findViewById(R.id.qaSubscription).setOnClickListener(
                v -> openFromDrawer(() -> startActivity(new Intent(this, SubscriptionActivity.class))));
        findViewById(R.id.qaNotifications).setOnClickListener(
                v -> openFromDrawer(() -> startActivity(new Intent(this, NotificationActivity.class))));
        findViewById(R.id.qaLogout).setOnClickListener(v -> {
            drawerLayout.closeDrawer(GravityCompat.START);
            if (SessionManager.isLoggedIn(this)) confirmLogout();
            else showLoginDialog();
        });

        // Menu rows
        findViewById(R.id.rowHome).setOnClickListener(v -> {
            drawerLayout.closeDrawer(GravityCompat.START);
            bottomNavigation.setSelectedItemId(R.id.nav_home);
        });
        findViewById(R.id.rowMyPosts).setOnClickListener(
                v -> openFromDrawer(() -> startActivity(new Intent(this, MyPostsActivity.class))));
        findViewById(R.id.rowMyClaims).setOnClickListener(v -> {
            drawerLayout.closeDrawer(GravityCompat.START);
            checkLoginAndRun(() -> bottomNavigation.setSelectedItemId(R.id.nav_manage));
        });
        findViewById(R.id.rowChat).setOnClickListener(v -> {
            drawerLayout.closeDrawer(GravityCompat.START);
            bottomNavigation.setSelectedItemId(R.id.nav_chat);
        });
        findViewById(R.id.rowMatching).setOnClickListener(v -> {
            drawerLayout.closeDrawer(GravityCompat.START);
            bottomNavigation.setSelectedItemId(R.id.nav_matching);
        });
        findViewById(R.id.rowActivityLog).setOnClickListener(
                v -> openFromDrawer(() -> startActivity(new Intent(this, NotificationActivity.class))));
        findViewById(R.id.rowSettings).setOnClickListener(v -> {
            drawerLayout.closeDrawer(GravityCompat.START);
            showSettingsDialog();
        });

        // Send Broadcast — chỉ hiện với ADMIN (leader/CEO); bind ở bindDrawerHeaderFromSession()
        findViewById(R.id.rowBroadcast).setOnClickListener(
                v -> openFromDrawer(() -> startActivity(new Intent(this, AdminBroadcastActivity.class))));

        // Back button closes the drawer first (callback only enabled while it is open)
        OnBackPressedCallback backCallback = new OnBackPressedCallback(false) {
            @Override
            public void handleOnBackPressed() {
                drawerLayout.closeDrawer(GravityCompat.START);
            }
        };
        getOnBackPressedDispatcher().addCallback(this, backCallback);
        drawerLayout.addDrawerListener(new DrawerLayout.SimpleDrawerListener() {
            @Override
            public void onDrawerOpened(@NonNull View drawerView) {
                backCallback.setEnabled(true);
            }

            @Override
            public void onDrawerClosed(@NonNull View drawerView) {
                backCallback.setEnabled(false);
            }
        });

        bindDrawerHeaderFromSession();
    }

    /** Closes the drawer, then runs {@code action} behind the login guard. */
    private void openFromDrawer(Runnable action) {
        drawerLayout.closeDrawer(GravityCompat.START);
        checkLoginAndRun(action);
    }

    // ── Settings (language + theme) ───────────────────────────────────────────

    /** Top-level settings chooser opened from the drawer's Settings row. */
    private void showSettingsDialog() {
        new AlertDialog.Builder(this)
                .setTitle(R.string.nav_settings)
                .setItems(new CharSequence[]{
                        getString(R.string.settings_language_item),
                        getString(R.string.settings_item_theme)
                }, (dialog, which) -> {
                    if (which == 0) showLanguageDialog();
                    else            showThemeDialog();
                })
                .show();
    }

    /** EN/VI language chooser. Applying a change recreates the activity automatically. */
    private void showLanguageDialog() {
        boolean english = LocaleUtils.isEnglish();
        new AlertDialog.Builder(this)
                .setTitle(R.string.settings_language_dialog_title)
                .setSingleChoiceItems(new CharSequence[]{
                        getString(R.string.lang_option_english),
                        getString(R.string.lang_option_vietnamese)
                }, english ? 0 : 1, (dialog, which) -> {
                    dialog.dismiss();
                    boolean pickEnglish = (which == 0);
                    if (pickEnglish != english) {
                        LocaleUtils.setLanguage(pickEnglish ? LocaleUtils.LANG_EN : LocaleUtils.LANG_VI);
                    }
                })
                .setNegativeButton(R.string.action_cancel, null)
                .show();
    }

    /** System / Light / Dark theme chooser. Applying a change recreates the activity automatically. */
    private void showThemeDialog() {
        int current = ThemeUtils.getSavedMode(this);
        new AlertDialog.Builder(this)
                .setTitle(R.string.theme_dialog_title)
                .setSingleChoiceItems(new CharSequence[]{
                        getString(R.string.theme_option_system),
                        getString(R.string.theme_option_light),
                        getString(R.string.theme_option_dark)
                }, current, (dialog, which) -> {
                    dialog.dismiss();
                    if (which != current) ThemeUtils.setMode(this, which);
                })
                .setNegativeButton(R.string.action_cancel, null)
                .show();
    }

    /** Fills the drawer header from the cached session (instant, no network wait). */
    private void bindDrawerHeaderFromSession() {
        if (tvDrawerName == null) return; // drawer not bound yet

        if (SessionManager.isLoggedIn(this)) {
            String name  = nonEmpty(SessionManager.getUserName(this), getString(R.string.profile_name_unknown));
            String email = SessionManager.getUserEmail(this);
            String photo = SessionManager.getUserPhotoUrl(this);

            tvDrawerName.setText(name);
            tvDrawerSubtitle.setText(nonEmpty(email, getString(R.string.profile_no_email)));
            tvDrawerHello.setText(getString(R.string.drawer_hello, firstName(name)));
            loadDrawerAvatar(photo);
        } else {
            tvDrawerName.setText(getString(R.string.nav_header_guest));
            tvDrawerSubtitle.setText(getString(R.string.nav_header_login_hint));
            tvDrawerHello.setText(getString(R.string.drawer_hello, getString(R.string.nav_header_guest)));
            ivDrawerAvatar.setImageResource(android.R.drawable.ic_menu_myplaces);
        }

        // Broadcast row: chỉ ADMIN (leader/CEO) thấy
        View rowBroadcast = findViewById(R.id.rowBroadcast);
        if (rowBroadcast != null) {
            rowBroadcast.setVisibility(
                    SessionManager.isLoggedIn(this) && SessionManager.isAdmin(this)
                            ? View.VISIBLE : View.GONE);
        }
    }

    /** Refreshes the drawer header once GET /users/profile responds. */
    private void refreshDrawerHeaderFromApi() {
        ApiClient.getService().getProfile().enqueue(new Callback<User>() {
            @Override
            public void onResponse(@NonNull Call<User> call, @NonNull Response<User> response) {
                if (isFinishing() || tvDrawerName == null) return;
                if (response.isSuccessful() && response.body() != null) {
                    User user = response.body();
                    String name = nonEmpty(user.getDisplayName(), getString(R.string.profile_name_unknown));
                    tvDrawerName.setText(name);
                    tvDrawerSubtitle.setText(nonEmpty(user.getEmail(), getString(R.string.profile_no_email)));
                    tvDrawerHello.setText(getString(R.string.drawer_hello, firstName(name)));
                    loadDrawerAvatar(user.getPhotoUrl());
                    SessionManager.saveUserProfile(MainActivity.this,
                            user.getDisplayName(), user.getEmail(), user.getPhone(), user.getPhotoUrl());
                }
            }

            @Override
            public void onFailure(@NonNull Call<User> call, @NonNull Throwable t) {
                Log.e(TAG, "Drawer profile refresh failed: " + t.getMessage());
            }
        });
    }

    /** Returns the first whitespace-delimited token of a display name (for "Hello, X"). */
    private static String firstName(String fullName) {
        if (fullName == null) return "";
        String trimmed = fullName.trim();
        int space = trimmed.indexOf(' ');
        return space > 0 ? trimmed.substring(0, space) : trimmed;
    }

    private void loadDrawerAvatar(String photoUrl) {
        if (photoUrl != null && !photoUrl.isEmpty()) {
            Glide.with(this)
                    .load(photoUrl)
                    .apply(RequestOptions.circleCropTransform())
                    .placeholder(android.R.drawable.ic_menu_myplaces)
                    .into(ivDrawerAvatar);
        } else {
            ivDrawerAvatar.setImageResource(android.R.drawable.ic_menu_myplaces);
        }
    }

    private static String nonEmpty(String value, String fallback) {
        return (value != null && !value.isEmpty()) ? value : fallback;
    }

    private void confirmLogout() {
        new AlertDialog.Builder(this)
                .setTitle(R.string.logout_confirm_title)
                .setMessage(R.string.logout_confirm_message)
                .setNegativeButton(R.string.auth_guard_cancel_btn, null)
                .setPositiveButton(R.string.action_logout, (d, w) -> performLogout())
                .show();
    }

    private void performLogout() {
        // Gỡ FCM token khỏi user trên server trước khi xoá session (cần JWT)
        FcmUtils.unregisterDeviceToken(this);
        SessionManager.clear(this);
        Intent intent = new Intent(this, LoginActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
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