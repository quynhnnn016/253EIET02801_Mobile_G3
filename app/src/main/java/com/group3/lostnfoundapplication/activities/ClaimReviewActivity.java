package com.group3.lostnfoundapplication.activities;

import android.app.Dialog;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;

import com.group3.lostnfoundapplication.R;
import com.group3.lostnfoundapplication.adapters.ClaimReviewAdapter;
import com.group3.lostnfoundapplication.models.Claim;
import com.group3.lostnfoundapplication.network.ApiClient;

import com.group3.lostnfoundapplication.models.ReviewClaimRequest;

import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * Poster-only screen that lists every claim submitted against a single post and
 * drives each one through the backend claim lifecycle
 * ({@code PENDING → UNDER_VERIFICATION → SUCCESSFUL}, or {@code REJECTED}).
 *
 * <p>Backend contract (no new endpoints — all reused from {@code ApiService}):</p>
 * <ul>
 *     <li>{@code GET /claims?post_id=} populates the claimant (name/email/phone),
 *         so the card and the handover dialog can show their contact directly.</li>
 *     <li>{@code PATCH /claims/:id/review} with body {@code {"action": ...}}:
 *         <ul>
 *             <li>First Accept on a PENDING claim sends {@code UNDER_VERIFICATION}:
 *                 the backend auto-rejects the other claims and locks this one in
 *                 for verification, keeping the post APPROVED while the two parties
 *                 arrange the handover.</li>
 *             <li>A second Accept on an UNDER_VERIFICATION claim sends
 *                 {@code SUCCESSFUL}: the backend closes the post (→ RETURNED).
 *                 The same SUCCESSFUL transition is also reachable from the QR
 *                 handover-confirm screen and the post-detail "Confirm returned"
 *                 button.</li>
 *         </ul>
 *     </li>
 * </ul>
 *
 * <p>Follows the same direct-call structure as {@link MyPostsActivity}.</p>
 */
public class ClaimReviewActivity extends AppCompatActivity
        implements ClaimReviewAdapter.OnClaimActionListener {

    public static final String EXTRA_POST_ID = "com.group3.lostnfoundapplication.REVIEW_POST_ID";

    private static final String TAG = "ClaimReviewActivity";

    // Review actions accepted by PATCH /claims/:id/review (see ReviewClaimDto).
    private static final String ACTION_VERIFY  = ReviewClaimRequest.ACTION_UNDER_VERIFICATION; // select claimant for handover
    private static final String ACTION_SUCCESS = ReviewClaimRequest.ACTION_SUCCESSFUL;         // complete handover → post RETURNED
    private static final String ACTION_REJECT  = ReviewClaimRequest.ACTION_REJECTED;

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
        // Tapping a claim card navigates to the linked post detail screen.
        adapter.setOnClaimItemClickListener(claim -> {
            String targetPostId = claim.getPostId();
            if (targetPostId != null && !targetPostId.isEmpty()) {
                Intent intent = new Intent(ClaimReviewActivity.this, PostDetailActivity.class);
                intent.putExtra(PostDetailActivity.EXTRA_POST_ID, targetPostId);
                startActivity(intent);
            }
        });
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
        // Advance this claim one step along the lifecycle. A PENDING claim is
        // selected for verification (UNDER_VERIFICATION); an already-verifying
        // claim is completed (SUCCESSFUL → post RETURNED).
        boolean completing = claim != null
                && "UNDER_VERIFICATION".equalsIgnoreCase(claim.getStatus());
        String action = completing ? ACTION_SUCCESS : ACTION_VERIFY;
        new AlertDialog.Builder(this)
                .setTitle(completing ? R.string.confirm_returned_title
                                     : R.string.claim_accept_confirm_title)
                .setMessage(completing ? R.string.confirm_returned_message
                                       : R.string.claim_accept_confirm_message)
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton(R.string.claim_accept, (d, w) -> reviewClaim(claim, action))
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

        ApiClient.getService().reviewClaim(claim.getId(), new ReviewClaimRequest(action)).enqueue(new Callback<Claim>() {
            @Override
            public void onResponse(@NonNull Call<Claim> call, @NonNull Response<Claim> response) {
                actionInFlight = false;
                progressBar.setVisibility(View.GONE);

                if (response.isSuccessful()) {
                    if (ACTION_VERIFY.equals(action)) {
                        // Claimant selected for verification; the others are auto-rejected.
                        // Surface this claimant's contact (already populated on the
                        // claim from GET /claims?post_id=) so the two parties can meet
                        // for the handover before the post is finally closed.
                        Toast.makeText(ClaimReviewActivity.this,
                                R.string.claim_accept_success, Toast.LENGTH_SHORT).show();
                        showHandoverDialog(claim);
                    } else if (ACTION_SUCCESS.equals(action)) {
                        // Handover completed — backend closed the post (→ RETURNED).
                        Toast.makeText(ClaimReviewActivity.this,
                                R.string.confirm_returned_success, Toast.LENGTH_LONG).show();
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

    // -------------------------------------------------------------------------
    // Handover contact dialog (shown after a successful Accept)
    // -------------------------------------------------------------------------

    private void showHandoverDialog(Claim claim) {
        Dialog dialog = new Dialog(this);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dialog.setContentView(R.layout.dialog_handover_contact);
        dialog.setCancelable(false);

        Window window = dialog.getWindow();
        if (window != null) {
            window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            window.setLayout(
                    (int) (getResources().getDisplayMetrics().widthPixels * 0.90),
                    WindowManager.LayoutParams.WRAP_CONTENT);
        }

        TextView tvName  = dialog.findViewById(R.id.tvHandoverName);
        TextView tvPhone = dialog.findViewById(R.id.tvHandoverPhone);
        TextView tvEmail = dialog.findViewById(R.id.tvHandoverEmail);
        View rowPhone    = dialog.findViewById(R.id.rowHandoverPhone);
        View rowEmail    = dialog.findViewById(R.id.rowHandoverEmail);
        View tvNoContact = dialog.findViewById(R.id.tvHandoverNoContact);
        MaterialButton btnCall  = dialog.findViewById(R.id.btnHandoverCall);
        MaterialButton btnEmail = dialog.findViewById(R.id.btnHandoverEmail);
        MaterialButton btnDone  = dialog.findViewById(R.id.btnHandoverDone);

        String name  = claim != null ? claim.getClaimantName()  : null;
        String phone = claim != null ? claim.getClaimantPhone() : null;
        String email = claim != null ? claim.getClaimantEmail() : null;

        tvName.setText(name != null && !name.trim().isEmpty()
                ? name : getString(R.string.detail_author_anonymous));

        boolean hasPhone = phone != null && !phone.trim().isEmpty();
        boolean hasEmail = email != null && !email.trim().isEmpty();

        if (hasPhone) {
            tvPhone.setText(phone);
            final String dialPhone = phone.trim();
            btnCall.setOnClickListener(v -> {
                Intent intent = new Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + dialPhone));
                startActivity(intent);
            });
        } else {
            rowPhone.setVisibility(View.GONE);
        }

        if (hasEmail) {
            tvEmail.setText(email);
            final String mailTo = email.trim();
            btnEmail.setOnClickListener(v -> {
                Intent intent = new Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:" + mailTo));
                try {
                    startActivity(intent);
                } catch (android.content.ActivityNotFoundException e) {
                    Toast.makeText(ClaimReviewActivity.this,
                            R.string.handover_no_email_app, Toast.LENGTH_SHORT).show();
                }
            });
        } else {
            rowEmail.setVisibility(View.GONE);
        }

        if (!hasPhone && !hasEmail) {
            tvNoContact.setVisibility(View.VISIBLE);
        }

        // "Xác nhận bàn giao" → opens HandoverConfirmActivity so owner can verify QR token.
        MaterialButton btnHandover = dialog.findViewById(R.id.btnHandoverConfirm);
        if (btnHandover != null) {
            final String finderName = name;
            final String finalClaimId = claim != null ? claim.getId() : null;
            if (finalClaimId != null) {
                btnHandover.setVisibility(View.VISIBLE);
                btnHandover.setOnClickListener(v -> {
                    dialog.dismiss();
                    Intent intent = new Intent(ClaimReviewActivity.this,
                            HandoverConfirmActivity.class);
                    intent.putExtra(HandoverConfirmActivity.EXTRA_CLAIM_ID, finalClaimId);
                    intent.putExtra(HandoverConfirmActivity.EXTRA_FINDER_NAME, finderName);
                    startActivity(intent);
                    finish();
                });
            }
        }

        // Closing returns to the detail screen, which reloads the post and shows
        // the owner's "Handover completed" action for the now-matched post.
        btnDone.setOnClickListener(v -> {
            dialog.dismiss();
            setResult(RESULT_OK);
            finish();
        });

        dialog.show();
    }
}
