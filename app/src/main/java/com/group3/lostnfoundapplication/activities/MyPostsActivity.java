package com.group3.lostnfoundapplication.activities;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.tabs.TabLayout;
import com.group3.lostnfoundapplication.R;
import com.group3.lostnfoundapplication.adapters.PostCardAdapter;
import com.group3.lostnfoundapplication.models.Post;
import com.group3.lostnfoundapplication.network.ApiClient;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * "Bài đăng của tôi" — post history of the signed-in user.
 *
 * <p>Loads the user's posts from GET /api/items/my (a single call), then filters
 * client-side via a 4-group tab bar. Cards reuse {@link PostCardAdapter} (T1.1)
 * and tapping a card opens {@link PostDetailActivity}.</p>
 */
public class MyPostsActivity extends AppCompatActivity {

    private static final String TAG = "MyPostsActivity";

    // Tab indices
    private static final int TAB_ALL = 0;
    private static final int TAB_ACTIVE = 1;
    private static final int TAB_PENDING = 2;
    private static final int TAB_CLOSED = 3;

    // Status groupings (uppercase backend POST_STATUS values)
    private static final List<String> ACTIVE_STATUSES = Arrays.asList("APPROVED");
    private static final List<String> PENDING_STATUSES =
            Arrays.asList("PENDING_SYSTEM", "PENDING_ADMIN", "NEEDS_UPDATE");
    private static final List<String> CLOSED_STATUSES =
            Arrays.asList("RETURNED", "ARCHIVED", "REJECTED");

    private RecyclerView rvMyPosts;
    private TabLayout tabStatus;
    private ProgressBar progressBar;
    private View llEmptyState;
    private TextView tvEmptyMessage;

    private PostCardAdapter adapter;

    /** Full, unfiltered list returned by the API. */
    private final List<Post> allPosts = new ArrayList<>();
    private int selectedTab = TAB_ALL;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_my_posts);

        rvMyPosts      = findViewById(R.id.rvMyPosts);
        tabStatus      = findViewById(R.id.tabStatus);
        progressBar    = findViewById(R.id.progressBar);
        llEmptyState   = findViewById(R.id.llEmptyState);
        tvEmptyMessage = findViewById(R.id.tvEmptyMessage);

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        setupRecyclerView();
        setupTabs();
        loadMyPosts();
    }

    private void setupRecyclerView() {
        adapter = new PostCardAdapter(post -> {
            Intent intent = new Intent(this, PostDetailActivity.class);
            intent.putExtra(PostDetailActivity.EXTRA_POST_ID, post.getId());
            startActivity(intent);
        });
        rvMyPosts.setLayoutManager(new LinearLayoutManager(this));
        rvMyPosts.setAdapter(adapter);
    }

    private void setupTabs() {
        tabStatus.addTab(tabStatus.newTab().setText(getString(R.string.tab_all)));
        tabStatus.addTab(tabStatus.newTab().setText(getString(R.string.tab_active)));
        tabStatus.addTab(tabStatus.newTab().setText(getString(R.string.tab_pending)));
        tabStatus.addTab(tabStatus.newTab().setText(getString(R.string.tab_closed)));

        tabStatus.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                selectedTab = tab.getPosition();
                applyFilter();
            }

            @Override
            public void onTabUnselected(TabLayout.Tab tab) { }

            @Override
            public void onTabReselected(TabLayout.Tab tab) { }
        });
    }

    private void loadMyPosts() {
        progressBar.setVisibility(View.VISIBLE);
        llEmptyState.setVisibility(View.GONE);

        ApiClient.getService().getMyPosts().enqueue(new Callback<List<Post>>() {
            @Override
            public void onResponse(@NonNull Call<List<Post>> call, @NonNull Response<List<Post>> response) {
                progressBar.setVisibility(View.GONE);

                if (response.isSuccessful() && response.body() != null) {
                    allPosts.clear();
                    allPosts.addAll(response.body());
                    applyFilter();
                } else {
                    Log.e(TAG, "GET /items/my failed. Code: " + response.code());
                    // 401 here means the request is not carrying a valid backend JWT.
                    allPosts.clear();
                    applyFilter();
                    showError(response.code() == 401
                            ? getString(R.string.myposts_need_login)
                            : getString(R.string.myposts_load_error, response.code()));
                }
            }

            @Override
            public void onFailure(@NonNull Call<List<Post>> call, @NonNull Throwable t) {
                progressBar.setVisibility(View.GONE);
                Log.e(TAG, "GET /items/my network failure", t);
                allPosts.clear();
                applyFilter();
                showError(getString(R.string.myposts_connect_error));
            }
        });
    }

    /** Filters {@link #allPosts} by the selected tab and updates the list / empty state. */
    private void applyFilter() {
        List<Post> filtered = new ArrayList<>();
        for (Post post : allPosts) {
            if (matchesSelectedTab(post)) {
                filtered.add(post);
            }
        }
        adapter.setPosts(filtered);

        if (filtered.isEmpty()) {
            tvEmptyMessage.setText(allPosts.isEmpty()
                    ? getString(R.string.myposts_empty_all)
                    : getString(R.string.myposts_empty_group));
            llEmptyState.setVisibility(View.VISIBLE);
            rvMyPosts.setVisibility(View.GONE);
        } else {
            llEmptyState.setVisibility(View.GONE);
            rvMyPosts.setVisibility(View.VISIBLE);
        }
    }

    private boolean matchesSelectedTab(Post post) {
        if (selectedTab == TAB_ALL) return true;
        String status = post.getStatus() != null ? post.getStatus().toUpperCase().trim() : "";
        switch (selectedTab) {
            case TAB_ACTIVE:  return ACTIVE_STATUSES.contains(status);
            case TAB_PENDING: return PENDING_STATUSES.contains(status);
            case TAB_CLOSED:  return CLOSED_STATUSES.contains(status);
            default:          return true;
        }
    }

    private void showError(String message) {
        tvEmptyMessage.setText(message);
        llEmptyState.setVisibility(View.VISIBLE);
        rvMyPosts.setVisibility(View.GONE);
    }
}
