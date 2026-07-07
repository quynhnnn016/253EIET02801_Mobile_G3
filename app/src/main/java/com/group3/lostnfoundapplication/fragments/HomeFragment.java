package com.group3.lostnfoundapplication.fragments;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.group3.lostnfoundapplication.R;
import com.group3.lostnfoundapplication.activities.FilterBottomSheetFragment;
import com.group3.lostnfoundapplication.activities.PostDetailActivity;
import com.group3.lostnfoundapplication.adapters.CategoryChipAdapter;
import com.group3.lostnfoundapplication.adapters.PostCardAdapter;
import com.group3.lostnfoundapplication.models.Post;
import com.group3.lostnfoundapplication.models.User;
import com.group3.lostnfoundapplication.network.ApiClient;
import com.group3.lostnfoundapplication.utils.SessionManager;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * Merged Home + Search screen: greeting header, inline keyword search, a LOST/FOUND
 * tab toggle, horizontal category chips, and the results feed — all backed by a
 * single {@code getFilteredPosts} call. Falls back to mock data when offline.
 */
public class HomeFragment extends Fragment implements FilterBottomSheetFragment.FilterListener {

    private static final String TAG = "HomeFragment";
    private static final long SEARCH_DEBOUNCE_MS = 350;

    private TextView tvGreeting;
    private EditText etSearch;
    private ImageButton btnFilter;
    private TextView tabLost, tabFound;
    private RecyclerView rvCategories;
    private RecyclerView rvFeed;
    private LinearLayout llEmptyState;
    private ProgressBar pbLoadingMore;

    private PostCardAdapter feedAdapter;
    private CategoryChipAdapter categoryAdapter;

    private String currentType = "FOUND";
    private String currentCategory = "all";
    private final Map<String, String> extraFilters = new HashMap<>();

    private final Handler debounceHandler = new Handler(Looper.getMainLooper());
    private Runnable pendingSearch;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_home_v2, container, false);

        tvGreeting    = view.findViewById(R.id.tvGreeting);
        etSearch      = view.findViewById(R.id.etSearch);
        btnFilter     = view.findViewById(R.id.btnFilter);
        tabLost       = view.findViewById(R.id.tabLost);
        tabFound      = view.findViewById(R.id.tabFound);
        rvCategories  = view.findViewById(R.id.rvCategories);
        rvFeed        = view.findViewById(R.id.rvFeed);
        llEmptyState  = view.findViewById(R.id.llEmptyState);
        pbLoadingMore = view.findViewById(R.id.pbLoadingMore);

        bindGreeting();
        setupTabs();
        setupCategoryChips();
        setupFeed();
        setupSearch();

        performSearch();

        return view;
    }

    private void bindGreeting() {
        String name = SessionManager.getUserName(requireContext());
        if (name == null || name.trim().isEmpty()) {
            name = getString(R.string.nav_header_guest);
        }
        tvGreeting.setText(getString(R.string.home_greeting, name));
    }

    private void setupTabs() {
        tabLost.setOnClickListener(v -> setActiveTab("LOST"));
        tabFound.setOnClickListener(v -> setActiveTab("FOUND"));
        applyTabStyles();
    }

    private void setActiveTab(String type) {
        if (type.equals(currentType)) return;
        currentType = type;
        applyTabStyles();
        performSearch();
    }

    private void applyTabStyles() {
        boolean lostActive = "LOST".equals(currentType);

        tabLost.setBackgroundResource(lostActive ? R.drawable.bg_tab_pill_active : 0);
        setTabTextStyle(tabLost, lostActive);

        tabFound.setBackgroundResource(!lostActive ? R.drawable.bg_tab_pill_active : 0);
        setTabTextStyle(tabFound, !lostActive);
    }

    private void setTabTextStyle(TextView tab, boolean active) {
        tab.setTextColor(active
                ? requireContext().getColor(R.color.primary)
                : requireContext().getColor(R.color.white));
    }

    private void setupCategoryChips() {
        List<String> categories = Arrays.asList(getResources().getStringArray(R.array.category_items));
        categoryAdapter = new CategoryChipAdapter(categories, currentCategory, category -> {
            currentCategory = category;
            performSearch();
        });
        rvCategories.setLayoutManager(
                new LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false));
        rvCategories.setAdapter(categoryAdapter);
    }

    private void setupFeed() {
        feedAdapter = new PostCardAdapter(post -> {
            Intent intent = new Intent(requireContext(), PostDetailActivity.class);
            intent.putExtra(PostDetailActivity.EXTRA_POST_ID, post.getId());
            startActivity(intent);
        });
        rvFeed.setLayoutManager(new LinearLayoutManager(requireContext()));
        rvFeed.setAdapter(feedAdapter);
    }

    private void setupSearch() {
        etSearch.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                cancelPendingSearch();
                performSearch();
                return true;
            }
            return false;
        });

        etSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) { }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) { }

            @Override
            public void afterTextChanged(Editable s) {
                cancelPendingSearch();
                pendingSearch = () -> performSearch();
                debounceHandler.postDelayed(pendingSearch, SEARCH_DEBOUNCE_MS);
            }
        });

        btnFilter.setOnClickListener(v -> {
            FilterBottomSheetFragment filterSheet = new FilterBottomSheetFragment();
            filterSheet.setFilterListener(this);
            filterSheet.show(getChildFragmentManager(), "filter_sheet");
        });
    }

    private void cancelPendingSearch() {
        if (pendingSearch != null) {
            debounceHandler.removeCallbacks(pendingSearch);
        }
    }

    @Override
    public void onFilterApplied(Map<String, String> filters) {
        extraFilters.clear();
        if (filters.containsKey("fromDate")) extraFilters.put("fromDate", filters.get("fromDate"));
        if (filters.containsKey("toDate")) extraFilters.put("toDate", filters.get("toDate"));

        // Type/category picked in the dialog override the tab/chip selection so the
        // dialog isn't silently ignored; keep the tab and chips in sync with the result.
        if (filters.containsKey("type")) {
            currentType = filters.get("type");
            applyTabStyles();
        }
        if (filters.containsKey("category")) {
            currentCategory = filters.get("category");
            categoryAdapter.setSelectedCategory(currentCategory);
        }
        performSearch();
    }

    private Map<String, String> buildFilterParams() {
        Map<String, String> params = new HashMap<>(extraFilters);
        params.put("type", currentType);
        if (!"all".equalsIgnoreCase(currentCategory)) {
            params.put("category", currentCategory);
        }
        String keyword = etSearch.getText().toString().trim();
        if (!keyword.isEmpty()) {
            params.put("q", keyword);
        }
        return params;
    }

    private void performSearch() {
        Map<String, String> params = buildFilterParams();

        pbLoadingMore.setVisibility(View.VISIBLE);
        llEmptyState.setVisibility(View.GONE);
        Log.d(TAG, "getFilteredPosts params=" + params);

        ApiClient.getService().getFilteredPosts(params).enqueue(new Callback<List<Post>>() {
            @Override
            public void onResponse(@NonNull Call<List<Post>> call, @NonNull Response<List<Post>> response) {
                if (!isAdded()) return;
                pbLoadingMore.setVisibility(View.GONE);

                if (response.isSuccessful() && response.body() != null) {
                    List<Post> posts = response.body();
                    feedAdapter.setPosts(posts);
                    llEmptyState.setVisibility(posts.isEmpty() ? View.VISIBLE : View.GONE);
                } else {
                    Log.e(TAG, "getFilteredPosts failed. Code: " + response.code());
                    handleNetworkFailure(getString(R.string.feed_server_error, response.code()));
                }
            }

            @Override
            public void onFailure(@NonNull Call<List<Post>> call, @NonNull Throwable t) {
                if (!isAdded()) return;
                pbLoadingMore.setVisibility(View.GONE);
                Log.e(TAG, "Network call failed: " + t.getMessage(), t);
                handleNetworkFailure(getString(R.string.feed_connect_failed));
            }
        });
    }

    private void handleNetworkFailure(String errorMessage) {
        Log.w(TAG, "Backend offline — falling back to mock data.");
        Toast.makeText(requireContext(),
                getString(R.string.feed_demo_mode, errorMessage), Toast.LENGTH_LONG).show();

        List<Post> filtered = filterMockPosts(getMockPosts());
        feedAdapter.setPosts(filtered);
        llEmptyState.setVisibility(filtered.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private List<Post> filterMockPosts(List<Post> posts) {
        String keyword = etSearch.getText().toString().trim().toLowerCase(Locale.ROOT);
        List<Post> result = new ArrayList<>();
        for (Post post : posts) {
            if (post.getType() == null || !post.getType().equalsIgnoreCase(currentType)) continue;
            if (!"all".equalsIgnoreCase(currentCategory)
                    && (post.getCategory() == null || !post.getCategory().equalsIgnoreCase(currentCategory))) {
                continue;
            }
            if (!keyword.isEmpty()
                    && (post.getTitle() == null || !post.getTitle().toLowerCase(Locale.ROOT).contains(keyword))) {
                continue;
            }
            result.add(post);
        }
        return result;
    }

    private List<Post> getMockPosts() {
        List<Post> list = new ArrayList<>();

        Post p1 = new Post();
        p1.setId("mock_id_001");
        p1.setTitle("Thất lạc ví da màu nâu chứa CCCD và bằng lái xe");
        p1.setCategory("Ví tiền");
        p1.setType("LOST");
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
        p2.setCategory("Chìa khóa");
        p2.setType("FOUND");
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
        p3.setCategory("Khác");
        p3.setType("LOST");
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
        p4.setCategory("Thiết bị điện tử");
        p4.setType("FOUND");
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
