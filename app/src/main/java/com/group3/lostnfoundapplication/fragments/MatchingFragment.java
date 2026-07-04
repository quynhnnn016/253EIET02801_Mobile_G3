package com.group3.lostnfoundapplication.fragments;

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

import com.group3.lostnfoundapplication.R;
import com.group3.lostnfoundapplication.activities.PostDetailActivity;
import com.group3.lostnfoundapplication.adapters.MatchAdapter;
import com.group3.lostnfoundapplication.models.Match;
import com.group3.lostnfoundapplication.models.Post;
import com.group3.lostnfoundapplication.network.ApiClient;
import com.group3.lostnfoundapplication.utils.SessionManager;

import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * "Gợi ý ghép đôi" Fragment — potential LOST↔FOUND matches for the signed-in user's
 * approved posts.
 *
 * <p>Loads {@code GET /api/matches/my-suggestions} and shows suggestions inside Bottom Nav.
 * Reuses {@link MatchAdapter}. Handles auth checking, empty state, and fragment lifecycle.</p>
 */
public class MatchingFragment extends Fragment {

    private static final String TAG = "MatchingFragment";

    private RecyclerView rvMatches;
    private ProgressBar progressBar;
    private View llEmptyState;
    private TextView tvEmptyMessage;

    private MatchAdapter adapter;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_matching, container, false);

        rvMatches      = view.findViewById(R.id.rvMatches);
        progressBar    = view.findViewById(R.id.progressBar);
        llEmptyState   = view.findViewById(R.id.llEmptyState);
        tvEmptyMessage = view.findViewById(R.id.tvEmptyMessage);

        setupRecyclerView();

        return view;
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        loadSuggestions();
    }

    @Override
    public void onResume() {
        super.onResume();
        loadSuggestions();
    }

    @Override
    public void onHiddenChanged(boolean hidden) {
        super.onHiddenChanged(hidden);
        if (!hidden) {
            loadSuggestions();
        }
    }

    private void setupRecyclerView() {
        adapter = new MatchAdapter(match -> {
            Post matched = match.getMatchedPost();
            if (matched != null && matched.getId() != null) {
                Intent intent = new Intent(requireContext(), PostDetailActivity.class);
                intent.putExtra(PostDetailActivity.EXTRA_POST_ID, matched.getId());
                startActivity(intent);
            }
        });
        rvMatches.setLayoutManager(new LinearLayoutManager(requireContext()));
        rvMatches.setAdapter(adapter);
    }

    private void loadSuggestions() {
        if (!isAdded()) return;

        if (!SessionManager.isLoggedIn(requireContext())) {
            progressBar.setVisibility(View.GONE);
            rvMatches.setVisibility(View.GONE);
            showMessage(getString(R.string.matches_need_login));
            return;
        }

        progressBar.setVisibility(View.VISIBLE);
        llEmptyState.setVisibility(View.GONE);
        rvMatches.setVisibility(View.GONE);

        ApiClient.getService().getMySuggestions().enqueue(new Callback<List<Match>>() {
            @Override
            public void onResponse(@NonNull Call<List<Match>> call,
                                   @NonNull Response<List<Match>> response) {
                if (!isAdded()) return;
                progressBar.setVisibility(View.GONE);

                if (response.isSuccessful() && response.body() != null) {
                    List<Match> matches = response.body();
                    adapter.setMatches(matches);
                    if (matches.isEmpty()) {
                        showMessage(getString(R.string.matches_empty));
                    } else {
                        rvMatches.setVisibility(View.VISIBLE);
                    }
                } else {
                    Log.e(TAG, "GET /matches/my-suggestions failed. Code: " + response.code());
                    adapter.setMatches(null);
                    showMessage(response.code() == 401
                            ? getString(R.string.matches_need_login)
                            : getString(R.string.matches_load_error, response.code()));
                }
            }

            @Override
            public void onFailure(@NonNull Call<List<Match>> call, @NonNull Throwable t) {
                if (!isAdded()) return;
                progressBar.setVisibility(View.GONE);
                Log.e(TAG, "GET /matches/my-suggestions network failure", t);
                adapter.setMatches(null);
                showMessage(getString(R.string.matches_connect_error));
            }
        });
    }

    private void showMessage(String message) {
        if (!isAdded()) return;
        tvEmptyMessage.setText(message);
        llEmptyState.setVisibility(View.VISIBLE);
        rvMatches.setVisibility(View.GONE);
    }
}
