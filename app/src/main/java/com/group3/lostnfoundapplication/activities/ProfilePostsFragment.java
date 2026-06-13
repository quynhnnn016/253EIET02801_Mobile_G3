package com.group3.lostnfoundapplication.activities;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.chip.ChipGroup;
import com.group3.lostnfoundapplication.R;
import com.group3.lostnfoundapplication.adapters.PostCardAdapter;
import com.group3.lostnfoundapplication.models.Post;
import com.group3.lostnfoundapplication.network.ApiClient;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * Fragment for the "My Posts" tab in ManageProfileActivity.
 *
 * <p>Features:
 * <ul>
 *   <li>Loads all posts via {@code GET /items/my}.</li>
 *   <li>ChipGroup with every backend status for client-side filtering.</li>
 *   <li>Sort toggle between Newest-first and Oldest-first.</li>
 *   <li>Tapping a card navigates to {@link PostDetailActivity}.</li>
 * </ul>
 */
public class ProfilePostsFragment extends Fragment {

    private static final String TAG = "ProfilePostsFragment";

    // All backend POST statuses
    private static final String STATUS_ALL            = "ALL";
    private static final String STATUS_APPROVED       = "APPROVED";
    private static final String STATUS_PENDING_SYSTEM = "PENDING_SYSTEM";
    private static final String STATUS_PENDING_ADMIN  = "PENDING_ADMIN";
    private static final String STATUS_NEEDS_UPDATE   = "NEEDS_UPDATE";
    private static final String STATUS_RETURNED       = "RETURNED";
    private static final String STATUS_REJECTED       = "REJECTED";
    private static final String STATUS_ARCHIVED       = "ARCHIVED";

    private ChipGroup     chipGroupStatus;
    private MaterialButton btnSort;
    private RecyclerView  rvPosts;
    private View          llEmpty;
    private TextView      tvEmpty;
    private ProgressBar   progressBar;

    private PostCardAdapter adapter;
    private final List<Post> allPosts = new ArrayList<>();

    private String  selectedStatus = STATUS_ALL;
    private boolean sortNewest = true;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_profile_posts, container, false);

        chipGroupStatus = view.findViewById(R.id.chipGroupStatus);
        btnSort         = view.findViewById(R.id.btnSort);
        rvPosts         = view.findViewById(R.id.rvPosts);
        llEmpty         = view.findViewById(R.id.llEmpty);
        tvEmpty         = view.findViewById(R.id.tvEmpty);
        progressBar     = view.findViewById(R.id.progressBar);

        setupRecyclerView();
        setupChips();
        setupSort();

        loadPosts();
        return view;
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Setup
    // ─────────────────────────────────────────────────────────────────────────

    private void setupRecyclerView() {
        adapter = new PostCardAdapter(post -> {
            Intent intent = new Intent(requireContext(), PostDetailActivity.class);
            intent.putExtra(PostDetailActivity.EXTRA_POST_ID, post.getId());
            startActivity(intent);
        });
        rvPosts.setLayoutManager(new LinearLayoutManager(requireContext()));
        rvPosts.setAdapter(adapter);
    }

    private void setupChips() {
        chipGroupStatus.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds.isEmpty()) return;
            int id = checkedIds.get(0);
            if      (id == R.id.chipAll)           selectedStatus = STATUS_ALL;
            else if (id == R.id.chipApproved)      selectedStatus = STATUS_APPROVED;
            else if (id == R.id.chipPendingSystem) selectedStatus = STATUS_PENDING_SYSTEM;
            else if (id == R.id.chipPendingAdmin)  selectedStatus = STATUS_PENDING_ADMIN;
            else if (id == R.id.chipNeedsUpdate)   selectedStatus = STATUS_NEEDS_UPDATE;
            else if (id == R.id.chipReturned)      selectedStatus = STATUS_RETURNED;
            else if (id == R.id.chipRejected)      selectedStatus = STATUS_REJECTED;
            else if (id == R.id.chipArchived)      selectedStatus = STATUS_ARCHIVED;
            applyFilterAndSort();
        });
    }

    private void setupSort() {
        btnSort.setOnClickListener(v -> {
            sortNewest = !sortNewest;
            btnSort.setText(sortNewest
                    ? getString(R.string.sort_newest)
                    : getString(R.string.sort_oldest));
            applyFilterAndSort();
        });
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Load
    // ─────────────────────────────────────────────────────────────────────────

    private void loadPosts() {
        progressBar.setVisibility(View.VISIBLE);
        llEmpty.setVisibility(View.GONE);
        rvPosts.setVisibility(View.GONE);

        ApiClient.getService().getMyPosts().enqueue(new Callback<List<Post>>() {
            @Override
            public void onResponse(@NonNull Call<List<Post>> call,
                                   @NonNull Response<List<Post>> response) {
                if (!isAdded()) return;
                progressBar.setVisibility(View.GONE);

                if (response.isSuccessful() && response.body() != null) {
                    allPosts.clear();
                    allPosts.addAll(response.body());
                    applyFilterAndSort();
                } else {
                    Log.e(TAG, "GET /items/my failed: " + response.code());
                    showEmpty(response.code() == 401
                            ? getString(R.string.myposts_need_login)
                            : getString(R.string.myposts_load_error, response.code()));
                }
            }

            @Override
            public void onFailure(@NonNull Call<List<Post>> call, @NonNull Throwable t) {
                if (!isAdded()) return;
                progressBar.setVisibility(View.GONE);
                Log.e(TAG, "GET /items/my network failure", t);
                showEmpty(getString(R.string.myposts_connect_error));
            }
        });
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Filter + Sort
    // ─────────────────────────────────────────────────────────────────────────

    private void applyFilterAndSort() {
        List<Post> filtered = new ArrayList<>();
        for (Post post : allPosts) {
            String status = post.getStatus() != null
                    ? post.getStatus().toUpperCase().trim() : "";
            if (STATUS_ALL.equals(selectedStatus) || selectedStatus.equals(status)) {
                filtered.add(post);
            }
        }

        // Sort by createdAt
        filtered.sort((a, b) -> {
            String ta = a.getCreatedAt() != null ? a.getCreatedAt() : "";
            String tb = b.getCreatedAt() != null ? b.getCreatedAt() : "";
            return sortNewest ? tb.compareTo(ta) : ta.compareTo(tb);
        });

        adapter.setPosts(filtered);

        if (filtered.isEmpty()) {
            String msg = allPosts.isEmpty()
                    ? getString(R.string.profile_no_posts)
                    : getString(R.string.myposts_empty_group);
            showEmpty(msg);
        } else {
            llEmpty.setVisibility(View.GONE);
            rvPosts.setVisibility(View.VISIBLE);
        }
    }

    private void showEmpty(String message) {
        tvEmpty.setText(message);
        llEmpty.setVisibility(View.VISIBLE);
        rvPosts.setVisibility(View.GONE);
    }
}
