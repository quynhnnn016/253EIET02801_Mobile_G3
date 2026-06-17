package com.group3.lostnfoundapplication.fragments;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.group3.lostnfoundapplication.R;
import com.group3.lostnfoundapplication.activities.FilterBottomSheetFragment;
import com.group3.lostnfoundapplication.activities.PostDetailActivity;
import com.group3.lostnfoundapplication.adapters.PostCardAdapter;
import com.group3.lostnfoundapplication.models.Post;
import com.group3.lostnfoundapplication.network.ApiClient;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * Fragment for the Search tab in bottom navigation.
 * Provides keyword search with filter support, ported from SearchActivity.
 */
public class SearchFragment extends Fragment implements FilterBottomSheetFragment.FilterListener {

    private EditText etSearch;
    private ImageButton btnFilter;
    private RecyclerView rvSearchResults;
    private LinearLayout llEmptyState;
    private ProgressBar progressBar;

    private PostCardAdapter adapter;
    private final Map<String, String> currentFilters = new HashMap<>();

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_search, container, false);

        etSearch        = view.findViewById(R.id.etSearch);
        btnFilter       = view.findViewById(R.id.btnFilter);
        rvSearchResults = view.findViewById(R.id.rvSearchResults);
        llEmptyState    = view.findViewById(R.id.llEmptyState);
        progressBar     = view.findViewById(R.id.progressBar);

        setupRecyclerView();
        setupListeners();

        // Initial search on first creation
        if (savedInstanceState == null) {
            performSearch();
        }

        return view;
    }

    private void setupRecyclerView() {
        adapter = new PostCardAdapter(post -> {
            Intent intent = new Intent(requireContext(), PostDetailActivity.class);
            intent.putExtra(PostDetailActivity.EXTRA_POST_ID, post.getId());
            startActivity(intent);
        });
        rvSearchResults.setLayoutManager(new LinearLayoutManager(requireContext()));
        rvSearchResults.setAdapter(adapter);
    }

    private void setupListeners() {
        etSearch.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                performSearch();
                return true;
            }
            return false;
        });

        btnFilter.setOnClickListener(v -> {
            FilterBottomSheetFragment filterSheet = new FilterBottomSheetFragment();
            filterSheet.setFilterListener(this);
            filterSheet.show(getChildFragmentManager(), "filter_sheet");
        });
    }

    @Override
    public void onFilterApplied(Map<String, String> filters) {
        currentFilters.clear();
        currentFilters.putAll(filters);
        performSearch();
    }

    private void performSearch() {
        String keyword = etSearch.getText().toString().trim();

        Map<String, String> params = new HashMap<>(currentFilters);
        if (!keyword.isEmpty()) {
            params.put("q", keyword);
        }

        progressBar.setVisibility(View.VISIBLE);
        llEmptyState.setVisibility(View.GONE);

        ApiClient.getService().searchPosts(params).enqueue(new Callback<List<Post>>() {
            @Override
            public void onResponse(@NonNull Call<List<Post>> call,
                                   @NonNull Response<List<Post>> response) {
                if (!isAdded()) return;
                progressBar.setVisibility(View.GONE);
                if (response.isSuccessful() && response.body() != null) {
                    List<Post> posts = response.body();
                    adapter.setPosts(posts);
                    if (posts.isEmpty()) {
                        llEmptyState.setVisibility(View.VISIBLE);
                    }
                } else {
                    Toast.makeText(requireContext(), R.string.search_load_error,
                            Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(@NonNull Call<List<Post>> call, @NonNull Throwable t) {
                if (!isAdded()) return;
                progressBar.setVisibility(View.GONE);
                Toast.makeText(requireContext(), R.string.search_connect_error,
                        Toast.LENGTH_SHORT).show();
            }
        });
    }
}
