package com.group3.lostnfoundapplication.activities;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;
import com.group3.lostnfoundapplication.R;
import com.group3.lostnfoundapplication.adapters.NotificationAdapter;
import com.group3.lostnfoundapplication.models.Notification;
import com.group3.lostnfoundapplication.network.ApiClient;

import java.util.List;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * Notification Center screen.
 * Displays all notifications from GET /notifications, supports:
 * - Tap item → mark read + navigate to related screen
 * - "Mark all read" button → PATCH /notifications/mark-all-read
 */
public class NotificationActivity extends AppCompatActivity {

    private static final String TAG = "NotificationActivity";

    private RecyclerView rvNotifications;
    private LinearLayout layoutEmpty;
    private ProgressBar progressBar;
    private MaterialButton btnMarkAllRead;
    private NotificationAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_notification);

        // Bind views
        rvNotifications = findViewById(R.id.rvNotifications);
        layoutEmpty     = findViewById(R.id.layoutEmpty);
        progressBar     = findViewById(R.id.progressBar);
        btnMarkAllRead  = findViewById(R.id.btnMarkAllRead);

        // Back button
        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        // Setup RecyclerView
        setupRecyclerView();

        // Mark all read button
        btnMarkAllRead.setOnClickListener(v -> markAllRead());

        // Load notifications
        loadNotifications();
    }

    private void setupRecyclerView() {
        adapter = new NotificationAdapter((notification, position) -> {
            // 1. Mark as read via API
            markNotificationRead(notification, position);

            // 2. Navigate to related screen
            navigateToRelated(notification);
        });

        rvNotifications.setLayoutManager(new LinearLayoutManager(this));
        rvNotifications.setAdapter(adapter);
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Data loading
    // ─────────────────────────────────────────────────────────────────────────

    private void loadNotifications() {
        progressBar.setVisibility(View.VISIBLE);
        layoutEmpty.setVisibility(View.GONE);
        rvNotifications.setVisibility(View.GONE);

        ApiClient.getService().getNotifications().enqueue(new Callback<List<Notification>>() {
            @Override
            public void onResponse(@NonNull Call<List<Notification>> call,
                                   @NonNull Response<List<Notification>> response) {
                if (isFinishing()) return;
                progressBar.setVisibility(View.GONE);

                if (response.isSuccessful() && response.body() != null) {
                    List<Notification> notifications = response.body();
                    if (notifications.isEmpty()) {
                        layoutEmpty.setVisibility(View.VISIBLE);
                        rvNotifications.setVisibility(View.GONE);
                    } else {
                        adapter.setNotifications(notifications);
                        rvNotifications.setVisibility(View.VISIBLE);
                        layoutEmpty.setVisibility(View.GONE);
                    }
                } else {
                    Log.e(TAG, "GET /notifications failed: " + response.code());
                    layoutEmpty.setVisibility(View.VISIBLE);
                    Toast.makeText(NotificationActivity.this,
                            R.string.notification_load_error, Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(@NonNull Call<List<Notification>> call, @NonNull Throwable t) {
                if (isFinishing()) return;
                progressBar.setVisibility(View.GONE);
                layoutEmpty.setVisibility(View.VISIBLE);
                Log.e(TAG, "GET /notifications network error", t);
                Toast.makeText(NotificationActivity.this,
                        R.string.notification_connect_error, Toast.LENGTH_SHORT).show();
            }
        });
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Mark read actions
    // ─────────────────────────────────────────────────────────────────────────

    /**
     * Marks a single notification as read — updates UI immediately,
     * then fires API call in background.
     */
    private void markNotificationRead(Notification notification, int position) {
        if (notification.isRead()) return; // Already read

        // Optimistic UI update
        adapter.markAsRead(position);

        // Fire API call
        String notifId = notification.getId();
        if (notifId != null) {
            ApiClient.getService().markNotificationRead(notifId).enqueue(new Callback<Notification>() {
                @Override
                public void onResponse(@NonNull Call<Notification> call,
                                       @NonNull Response<Notification> response) {
                    if (response.isSuccessful()) {
                        Log.d(TAG, "Notification " + notifId + " marked as read.");
                    } else {
                        Log.e(TAG, "PATCH /notifications/" + notifId + "/read failed: " + response.code());
                    }
                }

                @Override
                public void onFailure(@NonNull Call<Notification> call, @NonNull Throwable t) {
                    Log.e(TAG, "Mark read network error for " + notifId, t);
                }
            });
        }
    }

    /**
     * Marks all notifications as read — updates entire list UI immediately,
     * then fires API call.
     */
    private void markAllRead() {
        // Optimistic UI update
        adapter.markAllAsRead();

        ApiClient.getService().markAllRead().enqueue(new Callback<Map<String, Object>>() {
            @Override
            public void onResponse(@NonNull Call<Map<String, Object>> call,
                                   @NonNull Response<Map<String, Object>> response) {
                if (isFinishing()) return;
                if (response.isSuccessful()) {
                    Toast.makeText(NotificationActivity.this,
                            R.string.notification_mark_all_success, Toast.LENGTH_SHORT).show();
                } else {
                    Log.e(TAG, "PATCH /notifications/mark-all-read failed: " + response.code());
                }
            }

            @Override
            public void onFailure(@NonNull Call<Map<String, Object>> call, @NonNull Throwable t) {
                Log.e(TAG, "Mark all read network error", t);
            }
        });
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Navigation
    // ─────────────────────────────────────────────────────────────────────────

    /**
     * Navigates to the screen related to the notification.
     * - type contains "claim" → PostDetailActivity (using related_id as post ID)
     * - type contains "post"  → PostDetailActivity
     * - default               → PostDetailActivity
     */
    private void navigateToRelated(Notification notification) {
        String relatedId = notification.getRelatedId();
        if (relatedId == null || relatedId.isEmpty()) return;

        String type = notification.getType() != null ? notification.getType().toLowerCase() : "";

        if (type.contains("claim")) {
            // Navigate to the post detail (the claim is tied to a post)
            // In future, could navigate to ClaimReviewActivity if the user is the post owner
            Intent intent = new Intent(this, PostDetailActivity.class);
            intent.putExtra(PostDetailActivity.EXTRA_POST_ID, relatedId);
            startActivity(intent);
        } else {
            // Default: navigate to post detail
            Intent intent = new Intent(this, PostDetailActivity.class);
            intent.putExtra(PostDetailActivity.EXTRA_POST_ID, relatedId);
            startActivity(intent);
        }
    }
}
