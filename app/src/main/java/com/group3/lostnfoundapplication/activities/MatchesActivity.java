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

import com.group3.lostnfoundapplication.R;
import com.group3.lostnfoundapplication.adapters.MatchAdapter;
import com.group3.lostnfoundapplication.models.Match;
import com.group3.lostnfoundapplication.models.Post;
import com.group3.lostnfoundapplication.network.ApiClient;

import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * "Gợi ý ghép đôi" — potential LOST&#8596;FOUND matches for the signed-in user's
 * approved posts.
 *
 * <p>Loads {@code GET /api/matches/my-suggestions} (a single call returning the
 * complete list, already sorted by score desc and filtered to score &gt;= 60 by
 * the backend). Each card pairs the user's own post with the matched post; tapping
 * a card opens {@link PostDetailActivity} for the matched post.</p>
 */
public class MatchesActivity extends AppCompatActivity {

    private static final String TAG = "MatchesActivity";

    private RecyclerView rvMatches;
    private ProgressBar progressBar;
    private View llEmptyState;
    private TextView tvEmptyMessage;

    private MatchAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_matches);

        rvMatches      = findViewById(R.id.rvMatches);
        progressBar    = findViewById(R.id.progressBar);
        llEmptyState   = findViewById(R.id.llEmptyState);
        tvEmptyMessage = findViewById(R.id.tvEmptyMessage);

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        setupRecyclerView();
        loadSuggestions();
    }

    private void setupRecyclerView() {
        adapter = new MatchAdapter(match -> {
            Post matched = match.getMatchedPost();
            if (matched != null && matched.getId() != null) {
                Intent intent = new Intent(this, PostDetailActivity.class);
                intent.putExtra(PostDetailActivity.EXTRA_POST_ID, matched.getId());
                startActivity(intent);
            }
        });
        rvMatches.setLayoutManager(new LinearLayoutManager(this));
        rvMatches.setAdapter(adapter);
    }

    private void loadSuggestions() {
        progressBar.setVisibility(View.VISIBLE);
        llEmptyState.setVisibility(View.GONE);
        rvMatches.setVisibility(View.GONE);

        ApiClient.getService().getMySuggestions().enqueue(new Callback<List<Match>>() {
            @Override
            public void onResponse(@NonNull Call<List<Match>> call,
                                   @NonNull Response<List<Match>> response) {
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
                    // 401 here means the request is not carrying a valid backend JWT.
                    showMessage(response.code() == 401
                            ? getString(R.string.matches_need_login)
                            : getString(R.string.matches_load_error, response.code()));
                }
            }

            @Override
            public void onFailure(@NonNull Call<List<Match>> call, @NonNull Throwable t) {
                progressBar.setVisibility(View.GONE);
                Log.e(TAG, "GET /matches/my-suggestions network failure", t);
                adapter.setMatches(null);
                showMessage(getString(R.string.matches_connect_error));
            }
        });
    }

    /** Shows the centered empty/error state with the given message and hides the list. */
    private void showMessage(String message) {
        tvEmptyMessage.setText(message);
        llEmptyState.setVisibility(View.VISIBLE);
        rvMatches.setVisibility(View.GONE);
    }
}
