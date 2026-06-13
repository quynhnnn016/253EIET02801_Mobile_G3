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

import com.google.android.material.chip.ChipGroup;
import com.group3.lostnfoundapplication.R;
import com.group3.lostnfoundapplication.adapters.MyClaimAdapter;
import com.group3.lostnfoundapplication.models.Claim;
import com.group3.lostnfoundapplication.network.ApiClient;

import java.util.ArrayList;
import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * Fragment for the "My Claims" tab in ManageProfileActivity.
 * Loads claims from {@code GET /claims/my} and filters client-side by claim status.
 */
public class ProfileClaimsFragment extends Fragment {

    private static final String TAG = "ProfileClaimsFragment";

    private static final String STATUS_ALL            = "ALL";
    private static final String STATUS_PENDING        = "PENDING";
    private static final String STATUS_UNDER_VERIF    = "UNDER_VERIFICATION";
    private static final String STATUS_SUCCESSFUL     = "SUCCESSFUL";
    private static final String STATUS_REJECTED       = "REJECTED";
    private static final String STATUS_CANCELLED      = "CANCELLED";

    private ChipGroup    chipGroupClaimStatus;
    private RecyclerView rvClaims;
    private View         llEmpty;
    private TextView     tvEmpty;
    private ProgressBar  progressBar;

    private MyClaimAdapter adapter;
    private final List<Claim> allClaims = new ArrayList<>();
    private String selectedStatus = STATUS_ALL;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_profile_claims, container, false);

        chipGroupClaimStatus = view.findViewById(R.id.chipGroupClaimStatus);
        rvClaims             = view.findViewById(R.id.rvClaims);
        llEmpty              = view.findViewById(R.id.llEmpty);
        tvEmpty              = view.findViewById(R.id.tvEmpty);
        progressBar          = view.findViewById(R.id.progressBar);

        setupRecyclerView();
        setupChips();
        loadClaims();
        return view;
    }

    private void setupRecyclerView() {
        adapter = new MyClaimAdapter(claim -> {
            // Navigate to the post detail of the claimed post
            String postId = claim.getPostId();
            if (postId != null) {
                Intent intent = new Intent(requireContext(), PostDetailActivity.class);
                intent.putExtra(PostDetailActivity.EXTRA_POST_ID, postId);
                startActivity(intent);
            }
        });
        rvClaims.setLayoutManager(new LinearLayoutManager(requireContext()));
        rvClaims.setAdapter(adapter);
    }

    private void setupChips() {
        chipGroupClaimStatus.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds.isEmpty()) return;
            int id = checkedIds.get(0);
            if      (id == R.id.chipClaimAll)       selectedStatus = STATUS_ALL;
            else if (id == R.id.chipClaimPending)   selectedStatus = STATUS_PENDING;
            else if (id == R.id.chipClaimVerifying) selectedStatus = STATUS_UNDER_VERIF;
            else if (id == R.id.chipClaimAccepted)  selectedStatus = STATUS_SUCCESSFUL;
            else if (id == R.id.chipClaimRejected)  selectedStatus = STATUS_REJECTED;
            else if (id == R.id.chipClaimCancelled) selectedStatus = STATUS_CANCELLED;
            applyFilter();
        });
    }

    private void loadClaims() {
        progressBar.setVisibility(View.VISIBLE);
        llEmpty.setVisibility(View.GONE);
        rvClaims.setVisibility(View.GONE);

        ApiClient.getService().getMyClaims().enqueue(new Callback<List<Claim>>() {
            @Override
            public void onResponse(@NonNull Call<List<Claim>> call,
                                   @NonNull Response<List<Claim>> response) {
                if (!isAdded()) return;
                progressBar.setVisibility(View.GONE);
                if (response.isSuccessful() && response.body() != null) {
                    allClaims.clear();
                    allClaims.addAll(response.body());
                    applyFilter();
                } else {
                    Log.e(TAG, "GET /claims/my failed: " + response.code());
                    showEmpty(response.code() == 401
                            ? getString(R.string.myposts_need_login)
                            : getString(R.string.profile_claims_load_error));
                }
            }

            @Override
            public void onFailure(@NonNull Call<List<Claim>> call, @NonNull Throwable t) {
                if (!isAdded()) return;
                progressBar.setVisibility(View.GONE);
                Log.e(TAG, "GET /claims/my network failure", t);
                showEmpty(getString(R.string.myposts_connect_error));
            }
        });
    }

    private void applyFilter() {
        List<Claim> filtered = new ArrayList<>();
        for (Claim claim : allClaims) {
            String st = claim.getStatus() != null ? claim.getStatus().toUpperCase() : "";
            if (STATUS_ALL.equals(selectedStatus) || selectedStatus.equals(st)) {
                filtered.add(claim);
            }
        }
        adapter.setClaims(filtered);

        if (filtered.isEmpty()) {
            showEmpty(allClaims.isEmpty()
                    ? getString(R.string.profile_no_claims)
                    : getString(R.string.myposts_empty_group));
        } else {
            llEmpty.setVisibility(View.GONE);
            rvClaims.setVisibility(View.VISIBLE);
        }
    }

    private void showEmpty(String message) {
        tvEmpty.setText(message);
        llEmpty.setVisibility(View.VISIBLE);
        rvClaims.setVisibility(View.GONE);
    }
}
