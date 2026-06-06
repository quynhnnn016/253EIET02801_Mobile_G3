package com.group3.lostnfoundapplication.activities;

import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.group3.lostnfoundapplication.R;
import com.group3.lostnfoundapplication.adapters.ClaimReviewAdapter;
import com.group3.lostnfoundapplication.models.Claim;
import com.group3.lostnfoundapplication.network.ApiClient;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * Poster-only screen that lists every claim submitted against a single post and
 * lets the owner Accept (→ {@code SUCCESSFUL}) or Reject (→ {@code REJECTED})
 * each one.
 *
 * <p>Backend contract (no new endpoints — all reused from {@code ApiService}):</p>
 * <ul>
 *     <li>{@code GET /claims?post_id=} populates the claimant, so the card can
 *         show their name.</li>
 *     <li>{@code PATCH /claims/:id/review} with body {@code {"action": ...}}.
 *         Accepting one claim auto-closes the post (→ RETURNED) and auto-rejects
 *         the others, so on a successful Accept we just return to the detail
 *         screen, which reloads the now-closed post.</li>
 * </ul>
 *
 * <p>Follows the same direct-call structure as {@link MyPostsActivity}.</p>
 */
public class ClaimReviewActivity extends AppCompatActivity
        implements ClaimReviewAdapter.OnClaimActionListener {

    public static final String EXTRA_POST_ID = "com.group3.lostnfoundapplication.REVIEW_POST_ID";

    private static final String TAG = "ClaimReviewActivity";

    // Review actions accepted by PATCH /claims/:id/review.
    private static final String ACTION_ACCEPT = "SUCCESSFUL";
    private static final String ACTION_REJECT = "REJECTED";

    private RecyclerView rvClaims;
    private ProgressBar progressBar;
    private View llEmptyState;
    private TextView tvEmptyMessage;

    private ClaimReviewAdapter adapter;
    private String postId;
    private boolean actionInFlight = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_claim_review);

        postId = getIntent().getStringExtra(EXTRA_POST_ID);
        if (postId == null || postId.isEmpty()) {
            Toast.makeText(this, R.string.detail_no_post_id, Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        rvClaims       = findViewById(R.id.rvClaims);
        progressBar    = findViewById(R.id.progressBar);
        llEmptyState   = findViewById(R.id.llEmptyState);
        tvEmptyMessage = findViewById(R.id.tvEmptyMessage);

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        adapter = new ClaimReviewAdapter(this);
        rvClaims.setLayoutManager(new LinearLayoutManager(this));
        rvClaims.setAdapter(adapter);

        loadClaims();
    }

    // -------------------------------------------------------------------------
    // Load
    // -------------------------------------------------------------------------

    private void loadClaims() {
        progressBar.setVisibility(View.VISIBLE);
        llEmptyState.setVisibility(View.GONE);

        ApiClient.getService().getClaimsByPost(postId).enqueue(new Callback<List<Claim>>() {
            @Override
            public void onResponse(@NonNull Call<List<Claim>> call,
                                   @NonNull Response<List<Claim>> response) {
                progressBar.setVisibility(View.GONE);
                if (response.isSuccessful() && response.body() != null) {
                    List<Claim> claims = response.body();
                    adapter.setClaims(claims);
                    showEmptyState(claims.isEmpty()
                            ? getString(R.string.claim_review_empty) : null);
                } else {
                    Log.e(TAG, "GET /claims?post_id failed. Code: " + response.code());
                    adapter.setClaims(null);
                    showEmptyState(response.code() == 401
                            ? getString(R.string.myposts_need_login)
                            : getString(R.string.claim_review_load_error, response.code()));
                }
            }

            @Override
            public void onFailure(@NonNull Call<List<Claim>> call, @NonNull Throwable t) {
                progressBar.setVisibility(View.GONE);
                Log.e(TAG, "GET /claims?post_id network failure", t);
                adapter.setClaims(null);
                showEmptyState(getString(R.string.claim_review_connect_error));
            }
        });
    }

    /** Shows the empty/error overlay with {@code message}, or hides it when null. */
    private void showEmptyState(String message) {
        if (message == null) {
            llEmptyState.setVisibility(View.GONE);
            rvClaims.setVisibility(View.VISIBLE);
        } else {
            tvEmptyMessage.setText(message);
            llEmptyState.setVisibility(View.VISIBLE);
            rvClaims.setVisibility(View.GONE);
        }
    }

    // -------------------------------------------------------------------------
    // Accept / Reject (ClaimReviewAdapter.OnClaimActionListener)
    // -------------------------------------------------------------------------

    @Override
    public void onAccept(Claim claim) {
        new AlertDialog.Builder(this)
                .setTitle(R.string.claim_accept_confirm_title)
                .setMessage(R.string.claim_accept_confirm_message)
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton(R.string.claim_accept, (d, w) -> reviewClaim(claim, ACTION_ACCEPT))
                .show();
    }

    @Override
    public void onReject(Claim claim) {
        new AlertDialog.Builder(this)
                .setTitle(R.string.claim_reject_confirm_title)
                .setMessage(R.string.claim_reject_confirm_message)
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton(R.string.claim_reject, (d, w) -> reviewClaim(claim, ACTION_REJECT))
                .show();
    }

    private void reviewClaim(Claim claim, String action) {
        if (actionInFlight) return;
        if (claim == null || claim.getId() == null) {
            Toast.makeText(this, R.string.claim_review_generic_error, Toast.LENGTH_SHORT).show();
            return;
        }
        actionInFlight = true;
        progressBar.setVisibility(View.VISIBLE);

        Map<String, String> body = new HashMap<>();
        body.put("action", action);

        ApiClient.getService().reviewClaim(claim.getId(), body).enqueue(new Callback<Claim>() {
            @Override
            public void onResponse(@NonNull Call<Claim> call, @NonNull Response<Claim> response) {
                actionInFlight = false;
                progressBar.setVisibility(View.GONE);

                if (response.isSuccessful()) {
                    if (ACTION_ACCEPT.equals(action)) {
                        // Accept closes the post and rejects the other claims, so
                        // return to the detail screen which reloads the new state.
                        Toast.makeText(ClaimReviewActivity.this,
                                R.string.claim_accept_success, Toast.LENGTH_LONG).show();
                        setResult(RESULT_OK);
                        finish();
                    } else {
                        Toast.makeText(ClaimReviewActivity.this,
                                R.string.claim_reject_success, Toast.LENGTH_SHORT).show();
                        // Reload so the rejected claim shows its terminal status.
                        loadClaims();
                    }
                } else {
                    Log.e(TAG, "PATCH /claims/" + claim.getId() + "/review failed. Code: " + response.code());
                    String err;
                    switch (response.code()) {
                        case 401: err = getString(R.string.myposts_need_login); break;
                        case 403: err = getString(R.string.claim_review_forbidden); break;
                        default:  err = getString(R.string.claim_review_action_error, response.code());
                    }
                    Toast.makeText(ClaimReviewActivity.this, err, Toast.LENGTH_LONG).show();
                }
            }

            @Override
            public void onFailure(@NonNull Call<Claim> call, @NonNull Throwable t) {
                actionInFlight = false;
                progressBar.setVisibility(View.GONE);
                Log.e(TAG, "PATCH /claims/review network failure", t);
                Toast.makeText(ClaimReviewActivity.this,
                        R.string.claim_review_connect_error, Toast.LENGTH_SHORT).show();
            }
        });
    }
}
