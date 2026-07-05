package com.group3.lostnfoundapplication.activities;

import android.net.Uri;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.PickVisualMediaRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.group3.lostnfoundapplication.R;
import com.group3.lostnfoundapplication.models.Claim;
import com.group3.lostnfoundapplication.models.CreateClaimRequest;
import com.group3.lostnfoundapplication.models.User;
import com.group3.lostnfoundapplication.network.ApiClient;
import com.group3.lostnfoundapplication.utils.SubscriptionUtils;

import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * Standalone claim screen — kept for deep-link / future use.
 * The primary flow now uses the inline dialog in PostDetailActivity.
 */
public class CreateClaimActivity extends AppCompatActivity {

    public static final String EXTRA_POST_ID = "com.group3.lostnfoundapplication.CLAIM_POST_ID";
    private static final String TAG = "CREATE_CLAIM";

    private TextInputEditText etMessage, etSecretInfo;
    private MaterialButton btnSelectImage, btnSubmitClaim;
    private ImageView ivProofPreview;
    private TextView tvImageStatus;

    private String postId;
    private Uri selectedImageUri = null;

    private ActivityResultLauncher<PickVisualMediaRequest> pickMedia;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_create_claim);

        postId = getIntent().getStringExtra(EXTRA_POST_ID);
        if (postId == null || postId.isEmpty()) {
            Toast.makeText(this, R.string.detail_no_post_id, Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        bindViews();

        pickMedia = registerForActivityResult(new ActivityResultContracts.PickVisualMedia(), uri -> {
            if (uri != null) {
                selectedImageUri = uri;
                ivProofPreview.setImageURI(uri);
                ivProofPreview.setVisibility(View.VISIBLE);
                tvImageStatus.setText(R.string.claim_return_image_selected);
            }
        });

        btnSelectImage.setOnClickListener(v -> pickMedia.launch(
                new PickVisualMediaRequest.Builder()
                        .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE)
                        .build()
        ));

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        btnSubmitClaim.setOnClickListener(v -> submit());
    }

    private void bindViews() {
        etMessage      = findViewById(R.id.etMessage);
        etSecretInfo   = findViewById(R.id.etSecretInfo);
        btnSelectImage = findViewById(R.id.btnSelectImage);
        btnSubmitClaim = findViewById(R.id.btnSubmitClaim);
        ivProofPreview = findViewById(R.id.ivProofPreview);
        tvImageStatus  = findViewById(R.id.tvImageStatus);
    }

    private void submit() {
        btnSubmitClaim.setEnabled(false);
        btnSubmitClaim.setText(R.string.claim_processing);
        // Step 1: guard the claim slot limit before sending the actual request.
        checkSlotThenSubmit();
    }

    /**
     * Fetches the current user's active claim count and subscription tier, then
     * blocks the submission if they have reached their tier's limit. If the slot
     * is available (or tier is PREMIUM = unlimited), proceeds to {@link #doSubmit()}.
     */
    private void checkSlotThenSubmit() {
        ApiClient.getService().getMyClaims().enqueue(new Callback<List<Claim>>() {
            @Override
            public void onResponse(@NonNull Call<List<Claim>> call,
                                   @NonNull Response<List<Claim>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    List<Claim> myClaims = response.body();
                    // Count only active (PENDING / UNDER_VERIFICATION) claims.
                    int activeCount = 0;
                    for (Claim c : myClaims) {
                        String st = c.getStatus() != null ? c.getStatus().toUpperCase() : "";
                        if ("PENDING".equals(st) || "UNDER_VERIFICATION".equals(st)) activeCount++;
                    }
                    // Fetch tier to determine limit.
                    final int finalActiveCount = activeCount;
                    ApiClient.getService().getProfile().enqueue(new Callback<User>() {
                        @Override
                        public void onResponse(@NonNull Call<User> call2,
                                               @NonNull Response<User> res2) {
                            String backendTier = (res2.isSuccessful() && res2.body() != null)
                                    ? SubscriptionUtils.normalize(res2.body().getSubscriptionTier())
                                    : SubscriptionUtils.TIER_FREE;
                            String cachedTier = com.group3.lostnfoundapplication.utils.SessionManager.getUserSubscriptionTier(CreateClaimActivity.this);
                            String tier = backendTier;
                            if (!SubscriptionUtils.isPaid(backendTier) && SubscriptionUtils.isPaid(cachedTier)) {
                                tier = cachedTier;
                            }
                            int limit = SubscriptionUtils.claimLimit(tier);
                            if (limit != SubscriptionUtils.UNLIMITED && finalActiveCount >= limit) {
                                // BLOCKED — notify user and re-enable button.
                                resetBtn();
                                String msg = getString(R.string.claim_slot_limit_reached,
                                        finalActiveCount, limit, tier);
                                Toast.makeText(CreateClaimActivity.this, msg, Toast.LENGTH_LONG).show();
                            } else {
                                doSubmit();
                            }
                        }

                        @Override
                        public void onFailure(@NonNull Call<User> call2,
                                              @NonNull Throwable t) {
                            // Cannot fetch tier — fail safe: allow submit (server will enforce limit).
                            Log.w(TAG, "Could not fetch tier for slot check — proceeding", t);
                            doSubmit();
                        }
                    });
                } else {
                    // Cannot fetch claims — fail safe: proceed (server enforces 409 if over limit).
                    Log.w(TAG, "Could not fetch my claims for slot check (code: "
                            + response.code() + ") — proceeding");
                    doSubmit();
                }
            }

            @Override
            public void onFailure(@NonNull Call<List<Claim>> call,
                                  @NonNull Throwable t) {
                Log.w(TAG, "Network error during slot check — proceeding", t);
                doSubmit();
            }
        });
    }

    /** The actual claim submission. Called only after the slot guard has passed. */
    private void doSubmit() {
        CreateClaimRequest request = new CreateClaimRequest(postId);
        String msg = etMessage.getText() != null ? etMessage.getText().toString().trim() : "";
        if (!msg.isEmpty()) request.setMessage(msg);
        String secret = etSecretInfo.getText() != null ? etSecretInfo.getText().toString().trim() : "";
        if (!secret.isEmpty()) request.setSecretInfo(secret);

        ApiClient.getService().createClaim(request).enqueue(new Callback<Claim>() {
            @Override
            public void onResponse(@NonNull Call<Claim> call, @NonNull Response<Claim> response) {
                if (response.isSuccessful() && response.body() != null) {
                    Toast.makeText(CreateClaimActivity.this, R.string.claim_return_success, Toast.LENGTH_LONG).show();
                    setResult(RESULT_OK);
                    finish();
                } else {
                    resetBtn();
                    String err = response.code() == 403
                            ? getString(R.string.claim_return_forbidden)
                            : getString(R.string.claim_return_failed, response.code());
                    Toast.makeText(CreateClaimActivity.this, err, Toast.LENGTH_LONG).show();
                }
            }

            @Override
            public void onFailure(@NonNull Call<Claim> call, @NonNull Throwable t) {
                Log.e(TAG, "Network error", t);
                resetBtn();
                Toast.makeText(CreateClaimActivity.this, R.string.claim_network_error, Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void resetBtn() {
        btnSubmitClaim.setEnabled(true);
        btnSubmitClaim.setText(R.string.claim_return_request_btn);
    }
}
