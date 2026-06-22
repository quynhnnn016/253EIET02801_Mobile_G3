package com.group3.lostnfoundapplication.fragments;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ProgressBar;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.group3.lostnfoundapplication.R;
import com.group3.lostnfoundapplication.activities.PostDetailActivity;
import com.group3.lostnfoundapplication.adapters.PostCardAdapter;
import com.group3.lostnfoundapplication.models.Post;
import com.group3.lostnfoundapplication.models.User;
import com.group3.lostnfoundapplication.network.ApiClient;

import java.util.ArrayList;
import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * Fragment for the Home feed tab.
 * Displays a paginated list of lost &amp; found posts from the backend API,
 * falling back to mock data when offline.
 */
public class HomeFragment extends Fragment {

    private static final String TAG = "HomeFragment";
    private static final int PAGE_SIZE = 10;

    private RecyclerView rvFeed;
    private ProgressBar pbLoadingMore;
    private PostCardAdapter adapter;

    private int currentPage = 1;
    private boolean isLoading = false;
    private boolean isLastPage = false;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_home, container, false);

        rvFeed        = view.findViewById(R.id.rvFeed);
        pbLoadingMore = view.findViewById(R.id.pbLoadingMore);

        setupRecyclerView();

        // Only load data on first creation; show/hide preserves state
        if (savedInstanceState == null && adapter.getItemCount() == 0) {
            loadFeedData(true);
        }

        return view;
    }

    private void setupRecyclerView() {
        LinearLayoutManager layoutManager = new LinearLayoutManager(requireContext());
        rvFeed.setLayoutManager(layoutManager);

        adapter = new PostCardAdapter(post -> {
            Intent intent = new Intent(requireContext(), PostDetailActivity.class);
            intent.putExtra(PostDetailActivity.EXTRA_POST_ID, post.getId());
            startActivity(intent);
        });
        rvFeed.setAdapter(adapter);

        // Pagination scroll listener
        rvFeed.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override
            public void onScrolled(@NonNull RecyclerView recyclerView, int dx, int dy) {
                super.onScrolled(recyclerView, dx, dy);

                if (dy > 0) {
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

    private void loadFeedData(boolean isFirstPage) {
        isLoading = true;
        if (isFirstPage) {
            currentPage = 1;
            isLastPage = false;
            adapter.clear();
        }

        pbLoadingMore.setVisibility(View.VISIBLE);
        Log.d(TAG, "Loading feed data page: " + currentPage);

        ApiClient.getService().getPosts(currentPage, PAGE_SIZE).enqueue(new Callback<List<Post>>() {
            @Override
            public void onResponse(@NonNull Call<List<Post>> call, @NonNull Response<List<Post>> response) {
                if (!isAdded()) return;
                isLoading = false;
                pbLoadingMore.setVisibility(View.GONE);

                if (response.isSuccessful() && response.body() != null) {
                    List<Post> posts = response.body();
                    Log.d(TAG, "GET /api/items succeeded! Code: " + response.code());

                    if (posts != null && !posts.isEmpty()) {
                        Log.d(TAG, "Parsed " + posts.size() + " posts from backend.");
                        adapter.setPosts(posts); // Replace instead of append since server isn't paginating yet
                        // Backend returns full list for now, so treat as last page
                        isLastPage = true;
                        Log.d(TAG, "Loaded result set (" + posts.size() + " posts).");
                    } else {
                        isLastPage = true;
                        if (isFirstPage) {
                            Toast.makeText(requireContext(), R.string.feed_empty, Toast.LENGTH_SHORT).show();
                        }
                    }
                } else {
                    Log.e(TAG, "GET /api/items failed. Code: " + response.code());
                    handleNetworkFailure(isFirstPage,
                            getString(R.string.feed_server_error, response.code()));
                }
            }

            @Override
            public void onFailure(@NonNull Call<List<Post>> call, @NonNull Throwable t) {
                if (!isAdded()) return;
                isLoading = false;
                pbLoadingMore.setVisibility(View.GONE);
                Log.e(TAG, "Network call failed: " + t.getMessage(), t);
                handleNetworkFailure(isFirstPage, getString(R.string.feed_connect_failed));
            }
        });
    }

    private void handleNetworkFailure(boolean isFirstPage, String errorMessage) {
        if (isFirstPage) {
            Log.w(TAG, "Backend offline — falling back to mock data.");
            Toast.makeText(requireContext(),
                    getString(R.string.feed_demo_mode, errorMessage), Toast.LENGTH_LONG).show();
            List<Post> mockList = getMockPosts();
            adapter.setPosts(mockList);
            isLastPage = true;
        } else {
            Toast.makeText(requireContext(), R.string.feed_load_more_failed, Toast.LENGTH_SHORT).show();
        }
    }

    private List<Post> getMockPosts() {
        List<Post> list = new ArrayList<>();

        Post p1 = new Post();
        p1.setId("mock_id_001");
        p1.setTitle("Thất lạc ví da màu nâu chứa CCCD và bằng lái xe");
        p1.setCategory("wallets");
        p1.setType("lost");
        p1.setStatus("open");
        p1.setCreatedAt(java.time.Instant.now().minusSeconds(7200).toString());
        p1.setAuthorId("user_101");
        User u1 = new User();
        u1.setDisplayName("Trần Thanh Nam");
        p1.setAuthor(u1);
        List<String> images1 = new ArrayList<>();
        images1.add("https://images.unsplash.com/photo-1627124357627-c10b7d19c0d6?w=400");
        p1.setImageUrls(images1);
        list.add(p1);

        Post p2 = new Post();
        p2.setId("mock_id_002");
        p2.setTitle("Nhặt được chìa khóa xe máy Honda Smartkey kèm móc khóa gấu bông");
        p2.setCategory("keys");
        p2.setType("found");
        p2.setStatus("open");
        p2.setCreatedAt(java.time.Instant.now().minusSeconds(18000).toString());
        p2.setAuthorId("user_102");
        User u2 = new User();
        u2.setDisplayName("Nguyễn Thị Lan");
        p2.setAuthor(u2);
        List<String> images2 = new ArrayList<>();
        images2.add("https://images.unsplash.com/photo-1582139329536-e7284fece509?w=400");
        p2.setImageUrls(images2);
        list.add(p2);

        Post p3 = new Post();
        p3.setId("mock_id_003");
        p3.setTitle("Tìm kiếm mèo Anh lông ngắn màu xám, bị lạc ở khu vực Thủ Đức");
        p3.setCategory("pets");
        p3.setType("lost");
        p3.setStatus("matched");
        p3.setCreatedAt(java.time.Instant.now().minusSeconds(86400).toString());
        p3.setAuthorId("user_103");
        User u3 = new User();
        u3.setDisplayName("Phạm Minh Hoàng");
        p3.setAuthor(u3);
        List<String> images3 = new ArrayList<>();
        images3.add("https://images.unsplash.com/photo-1514888286974-6c03e2ca1dba?w=400");
        p3.setImageUrls(images3);
        list.add(p3);

        Post p4 = new Post();
        p4.setId("mock_id_004");
        p4.setTitle("Nhặt được iPhone 13 Pro Max màu vàng rơi ở công viên");
        p4.setCategory("electronics");
        p4.setType("found");
        p4.setStatus("claimed");
        p4.setCreatedAt(java.time.Instant.now().minusSeconds(172800).toString());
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
