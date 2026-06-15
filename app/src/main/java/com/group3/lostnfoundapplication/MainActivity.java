package com.group3.lostnfoundapplication;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.group3.lostnfoundapplication.activities.PostDetailActivity;
import com.group3.lostnfoundapplication.activities.CreatePostActivity;
import com.group3.lostnfoundapplication.activities.LoginActivity;
import com.group3.lostnfoundapplication.activities.ManageProfileActivity;
import com.group3.lostnfoundapplication.activities.MyPostsActivity;
import com.group3.lostnfoundapplication.activities.MatchesActivity;
import com.group3.lostnfoundapplication.activities.SearchActivity;
import com.group3.lostnfoundapplication.adapters.PostCardAdapter;
import com.group3.lostnfoundapplication.models.Post;
import com.group3.lostnfoundapplication.models.User;
import com.group3.lostnfoundapplication.activities.LoginActivity;
import com.group3.lostnfoundapplication.network.ApiClient;
import com.group3.lostnfoundapplication.utils.SessionManager;

import java.util.ArrayList;
import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * Main Activity showing the paginated feed of lost and found posts.
 */
public class MainActivity extends AppCompatActivity {

    private static final String TAG = "MainActivity";
    private static final int PAGE_SIZE = 10;

    private RecyclerView rvFeed;
    private ProgressBar pbLoadingMore;
    private PostCardAdapter adapter;

    private int currentPage = 1;
    private boolean isLoading = false;
    private boolean isLastPage = false;

    @Override
    protected void onStart() {
        super.onStart();
        // ── Authentication Guard Removed ──
        // Guest mode enabled: users can browse the feed without logging in.
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        ApiClient.init(this);

        Log.d(TAG, "Token exists — proceeding to load feed.");

        // Bind Views
        rvFeed        = findViewById(R.id.rvFeed);
        pbLoadingMore = findViewById(R.id.pbLoadingMore);

        // Set Click Listeners for navigation
        findViewById(R.id.btnSearch).setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, SearchActivity.class);
            startActivity(intent);
        });

        findViewById(R.id.btnMyPosts).setOnClickListener(v -> {
            checkLoginAndRun(() -> {
                Intent intent = new Intent(MainActivity.this, MyPostsActivity.class);
                startActivity(intent);
            });
        });

        findViewById(R.id.btnMatches).setOnClickListener(v -> {
            checkLoginAndRun(() -> {
                Intent intent = new Intent(MainActivity.this, MatchesActivity.class);
                startActivity(intent);
            });
        });

        findViewById(R.id.btnProfile).setOnClickListener(v -> {
            checkLoginAndRun(() -> {
                Intent intent = new Intent(MainActivity.this, ManageProfileActivity.class);
                startActivity(intent);
            });
        });

        findViewById(R.id.fabAddPost).setOnClickListener(v -> {
            checkLoginAndRun(() -> {
                Intent intent = new Intent(MainActivity.this, CreatePostActivity.class);
                startActivity(intent);
            });
        });

        // Setup RecyclerView & Adapter
        setupRecyclerView();

        // Initial Load
        loadFeedData(true);
    }

    private void checkLoginAndRun(Runnable action) {
        if (SessionManager.isLoggedIn(this)) {
            action.run();
        } else {
            new androidx.appcompat.app.AlertDialog.Builder(this)
                .setTitle(R.string.auth_guard_title)
                .setMessage(R.string.auth_guard_message)
                .setPositiveButton(R.string.auth_guard_login_btn, (dialog, which) -> {
                    Intent intent = new Intent(MainActivity.this, LoginActivity.class);
                    intent.putExtra("is_from_protected_action", true);
                    startActivity(intent);
                })
                .setNegativeButton(R.string.auth_guard_cancel_btn, null)
                .show();
        }
    }

    private void setupRecyclerView() {
        LinearLayoutManager layoutManager = new LinearLayoutManager(this);
        rvFeed.setLayoutManager(layoutManager);

        adapter = new PostCardAdapter(post -> {
            // Navigate to Post Detail Screen
            Intent intent = new Intent(MainActivity.this, PostDetailActivity.class);
            intent.putExtra(PostDetailActivity.EXTRA_POST_ID, post.getId());
            startActivity(intent);
        });
        rvFeed.setAdapter(adapter);

        // Setup Scroll Listener for Pagination
        rvFeed.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override
            public void onScrolled(@NonNull RecyclerView recyclerView, int dx, int dy) {
                super.onScrolled(recyclerView, dx, dy);

                if (dy > 0) { // Only check scroll down
                    int visibleItemCount = layoutManager.getChildCount();
                    int totalItemCount = layoutManager.getItemCount();
                    int firstVisibleItemPosition = layoutManager.findFirstVisibleItemPosition();

                    if (!isLoading && !isLastPage) {
                        if ((visibleItemCount + firstVisibleItemPosition) >= totalItemCount
                                && firstVisibleItemPosition >= 0
                                && totalItemCount >= PAGE_SIZE) {
                            loadFeedData(false);
                        }
                    }
                }
            }
        });
    }

    /**
     * Loads feed data from NestJS backend API. Falls back to realistic local mock data
     * if the server is offline to facilitate seamless frontend UI testing.
     *
     * @param isFirstPage true if clearing previous results and loading page 1, false for loading more.
     */
    private void loadFeedData(boolean isFirstPage) {
        isLoading = true;
        if (isFirstPage) {
            currentPage = 1;
            isLastPage = false;
            adapter.clear();
        }

        pbLoadingMore.setVisibility(View.VISIBLE);

        Log.d(TAG, "Loading feed data page: " + currentPage);

        // Call Retrofit service (mapped to NestJS GET /api/posts)
        ApiClient.getService().getPosts(currentPage, PAGE_SIZE).enqueue(new Callback<List<Post>>() {
            @Override
            public void onResponse(@NonNull Call<List<Post>> call, @NonNull Response<List<Post>> response) {
                isLoading = false;
                pbLoadingMore.setVisibility(View.GONE);

                if (response.isSuccessful() && response.body() != null) {
                    List<Post> posts = response.body();
                    Log.d(TAG, "GET /api/posts request succeeded! Code: " + response.code());

                    if (posts != null && !posts.isEmpty()) {
                        Log.d(TAG, "Parsed " + posts.size() + " posts from NestJS backend:");
                        for (int i = 0; i < posts.size(); i++) {
                            Log.d(TAG, String.format(" Post [%d]: ID=%s, Title=%s, Type=%s, Status=%s",
                                    i, posts.get(i).getId(), posts.get(i).getTitle(), posts.get(i).getType(), posts.get(i).getStatus()));
                        }

                        adapter.appendPosts(posts);
                        // GET /api/items returns the complete result set in one array
                        // (no server-side pagination), so there are no further pages to
                        // load — marking last page prevents duplicate re-fetches on scroll.
                        isLastPage = true;
                        Log.d(TAG, "Loaded full result set (" + posts.size() + " posts); no further pages.");
                    } else {
                        isLastPage = true;
                        Log.d(TAG, "No posts returned from API.");
                        if (isFirstPage) {
                            Toast.makeText(MainActivity.this, R.string.feed_empty, Toast.LENGTH_SHORT).show();
                        }
                    }
                } else {
                    Log.e(TAG, "GET /api/items failed. Code: " + response.code() + " ErrorBody: " + response.errorBody());
                    handleNetworkFailure(isFirstPage, getString(R.string.feed_server_error, response.code()));
                }
            }

            @Override
            public void onFailure(@NonNull Call<List<Post>> call, @NonNull Throwable t) {
                isLoading = false;
                pbLoadingMore.setVisibility(View.GONE);

                Log.e(TAG, "Network call GET /api/items failed due to: " + t.getMessage(), t);
                handleNetworkFailure(isFirstPage, getString(R.string.feed_connect_failed));
            }
        });
    }

    /**
     * Gracefully handles server offline states by presenting beautiful mock data.
     */
    private void handleNetworkFailure(boolean isFirstPage, String errorMessage) {
        if (isFirstPage) {
            Log.w(TAG, "Backend NestJS server is offline or unreachable. " +
                    "FALLING BACK TO LOCAL MOCK DATA for layout & navigation testing.");
            
            Toast.makeText(this, getString(R.string.feed_demo_mode, errorMessage), Toast.LENGTH_LONG).show();

            List<Post> mockList = getMockPosts();
            adapter.setPosts(mockList);
            isLastPage = true; // No more mock pages in demo mode
        } else {
            Toast.makeText(this, R.string.feed_load_more_failed, Toast.LENGTH_SHORT).show();
        }
    }

    /**
     * Helper generator that returns high-fidelity mock data.
     */
    private List<Post> getMockPosts() {
        List<Post> list = new ArrayList<>();

        // Post 1: LOST
        Post p1 = new Post();
        p1.setId("mock_id_001");
        p1.setTitle("Thất lạc ví da màu nâu chứa CCCD và bằng lái xe");
        p1.setCategory("wallets");
        p1.setType("lost");
        p1.setStatus("open");
        p1.setCreatedAt(java.time.Instant.now().minusSeconds(7200).toString()); // 2 hours ago
        p1.setAuthorId("user_101");
        User u1 = new User();
        u1.setDisplayName("Trần Thanh Nam");
        p1.setAuthor(u1);
        List<String> images1 = new ArrayList<>();
        images1.add("https://images.unsplash.com/photo-1627124357627-c10b7d19c0d6?w=400");
        p1.setImageUrls(images1);
        list.add(p1);

        // Post 2: FOUND
        Post p2 = new Post();
        p2.setId("mock_id_002");
        p2.setTitle("Nhặt được chìa khóa xe máy Honda Smartkey kèm móc khóa gấu bông");
        p2.setCategory("keys");
        p2.setType("found");
        p2.setStatus("open");
        p2.setCreatedAt(java.time.Instant.now().minusSeconds(18000).toString()); // 5 hours ago
        p2.setAuthorId("user_102");
        User u2 = new User();
        u2.setDisplayName("Nguyễn Thị Lan");
        p2.setAuthor(u2);
        List<String> images2 = new ArrayList<>();
        images2.add("https://images.unsplash.com/photo-1582139329536-e7284fece509?w=400");
        p2.setImageUrls(images2);
        list.add(p2);

        // Post 3: MATCHED (LOST)
        Post p3 = new Post();
        p3.setId("mock_id_003");
        p3.setTitle("Tìm kiếm mèo Anh lông ngắn màu xám, bị lạc ở khu vực Thủ Đức");
        p3.setCategory("pets");
        p3.setType("lost");
        p3.setStatus("matched");
        p3.setCreatedAt(java.time.Instant.now().minusSeconds(86400).toString()); // 1 day ago
        p3.setAuthorId("user_103");
        User u3 = new User();
        u3.setDisplayName("Phạm Minh Hoàng");
        p3.setAuthor(u3);
        List<String> images3 = new ArrayList<>();
        images3.add("https://images.unsplash.com/photo-1514888286974-6c03e2ca1dba?w=400");
        p3.setImageUrls(images3);
        list.add(p3);

        // Post 4: CLAIMED (FOUND)
        Post p4 = new Post();
        p4.setId("mock_id_004");
        p4.setTitle("Nhặt được iPhone 13 Pro Max màu vàng rơi ở công viên");
        p4.setCategory("electronics");
        p4.setType("found");
        p4.setStatus("claimed");
        p4.setCreatedAt(java.time.Instant.now().minusSeconds(172800).toString()); // 2 days ago
        p4.setAuthorId("user_104");
        User u4 = new User();
        u4.setDisplayName("Lê Anh Tuấn");
        p4.setAuthor(u4);
        List<String> images4 = new ArrayList<>();
        images4.add("https://images.unsplash.com/photo-1511707171634-5f897ff02aa9?w=400");
        p4.setImageUrls(images4);
        list.add(p4);

        return list;
    }
}