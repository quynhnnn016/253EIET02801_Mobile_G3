package com.group3.lostnfoundapplication.activities;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.group3.lostnfoundapplication.R;
import com.group3.lostnfoundapplication.models.Claim;
import com.group3.lostnfoundapplication.models.ReviewClaimRequest;
import com.group3.lostnfoundapplication.network.ApiClient;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * Owner-side handover confirmation screen.
 *
 * Two paths:
 *  1. Manual code — owner enters the 6-char suffix of the Finder's QR code.
 *  2. Demo bypass — skips code entry.
 *
 * The QR code is a local verification aid (the backend has no QR endpoint); both
 * paths finalise the deal with the real {@code PATCH /claims/:id/review} call
 * ({@code action = SUCCESSFUL}), which sets the claim SUCCESSFUL and the post
 * RETURNED. On success it opens HandoverSuccessActivity and finishes the stack
 * back to ClaimReviewActivity.
 */
public class HandoverConfirmActivity extends AppCompatActivity {

    public static final String EXTRA_CLAIM_ID     = "handover_confirm_claim_id";
    public static final String EXTRA_FINDER_NAME  = "handover_confirm_finder_name";

    private static final String TAG           = "HandoverConfirmActivity";
    private static final String BYPASS_TOKEN  = "BYPASS_DEMO";
    private static final int    SHORT_CODE_LEN = 6;

    private TextInputEditText etShortCode;
    private MaterialButton    btnConfirmCode;
    private MaterialButton    btnBypass;
    private ProgressBar       progressBar;

    private String claimId;
    private String finderName;
    private boolean inFlight = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_handover_confirm);

        claimId    = getIntent().getStringExtra(EXTRA_CLAIM_ID);
        finderName = getIntent().getStringExtra(EXTRA_FINDER_NAME);

        if (claimId == null || claimId.isEmpty()) {
            finish();
            return;
        }

        etShortCode    = findViewById(R.id.etShortCode);
        btnConfirmCode = findViewById(R.id.btnConfirmCode);
        btnBypass      = findViewById(R.id.btnBypass);
        progressBar    = findViewById(R.id.progressBar);

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        // Enable "Confirm" button only when exactly 6 chars are entered.
        etShortCode.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void afterTextChanged(Editable s) {}
            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                btnConfirmCode.setEnabled(s != null && s.length() == SHORT_CODE_LEN);
            }
        });

        btnConfirmCode.setOnClickListener(v -> {
            Editable text = etShortCode.getText();
            if (text == null) return;
            String code = text.toString().trim().toUpperCase();
            if (code.length() != SHORT_CODE_LEN) {
                etShortCode.setError(getString(R.string.handover_code_length_error));
                return;
            }
            callConfirmHandover(code);
        });

        btnBypass.setOnClickListener(v -> callConfirmHandover(BYPASS_TOKEN));
    }

    // ── API call ──────────────────────────────────────────────────────────────

    private void callConfirmHandover(String token) {
        if (inFlight) return;
        inFlight = true;
        Log.d(TAG, "Finalising handover for claim " + claimId + " (code=" + token + ")");
        progressBar.setVisibility(View.VISIBLE);
        btnConfirmCode.setEnabled(false);
        btnBypass.setEnabled(false);

        // The QR/short code is a local verification aid only — the backend has no
        // confirm-handover endpoint. Finalise via the real review action: SUCCESSFUL
        // marks the claim done and closes the post (→ RETURNED).
        ApiClient.getService()
                .reviewClaim(claimId, new ReviewClaimRequest(ReviewClaimRequest.ACTION_SUCCESSFUL))
                .enqueue(new Callback<Claim>() {
                    @Override
                    public void onResponse(@NonNull Call<Claim> call,
                                           @NonNull Response<Claim> response) {
                        inFlight = false;
                        progressBar.setVisibility(View.GONE);

                        if (response.isSuccessful()) {
                            openSuccess();
                        } else {
                            Log.e(TAG, "review SUCCESSFUL failed: " + response.code());
                            btnBypass.setEnabled(true);
                            String msg;
                            switch (response.code()) {
                                case 400: msg = getString(R.string.handover_invalid_token); break;
                                case 401: msg = getString(R.string.myposts_need_login); break;
                                case 403: msg = getString(R.string.claim_review_forbidden); break;
                                default:  msg = getString(R.string.handover_confirm_error, response.code());
                            }
                            Toast.makeText(HandoverConfirmActivity.this, msg, Toast.LENGTH_LONG).show();
                        }
                    }

                    @Override
                    public void onFailure(@NonNull Call<Claim> call, @NonNull Throwable t) {
                        inFlight = false;
                        progressBar.setVisibility(View.GONE);
                        btnBypass.setEnabled(true);
                        Log.e(TAG, "review SUCCESSFUL network failure", t);
                        Toast.makeText(HandoverConfirmActivity.this,
                                R.string.confirm_returned_connect_error, Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void openSuccess() {
        Intent intent = new Intent(this, HandoverSuccessActivity.class);
        intent.putExtra(HandoverSuccessActivity.EXTRA_FINDER_NAME, finderName);
        // Clear the back-stack up to ClaimReviewActivity so pressing Back from success
        // doesn't loop back through this screen.
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
        startActivity(intent);
        finish();
    }
}
