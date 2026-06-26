package com.group3.lostnfoundapplication.activities;

import android.app.Dialog;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.PickVisualMediaRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.viewpager2.widget.ViewPager2;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.tabs.TabLayout;
import com.google.android.material.tabs.TabLayoutMediator;
import com.google.android.material.textfield.TextInputEditText;
import com.group3.lostnfoundapplication.R;
import com.group3.lostnfoundapplication.adapters.AffiliateProductAdapter;
import com.group3.lostnfoundapplication.adapters.ImagePagerAdapter;
import com.group3.lostnfoundapplication.models.AffiliateProduct;
import com.group3.lostnfoundapplication.models.Claim;
import com.group3.lostnfoundapplication.models.ConfirmReturnedRequest;
import com.group3.lostnfoundapplication.models.CreateClaimRequest;
import com.group3.lostnfoundapplication.models.Post;
import com.group3.lostnfoundapplication.models.UploadResponse;
import com.group3.lostnfoundapplication.network.ApiClient;
import com.group3.lostnfoundapplication.utils.PostUiHelper;
import com.group3.lostnfoundapplication.utils.SessionManager;

import java.io.InputStream;
import java.util.Arrays;
import java.util.List;

import okhttp3.MediaType;
import okhttp3.MultipartBody;
import okhttp3.RequestBody;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class PostDetailActivity extends AppCompatActivity {

    private static final String TAG = "PostDetail";

    public static final String EXTRA_POST_ID = "com.group3.lostnfoundapplication.EXTRA_POST_ID";

    // Activity views
    private ProgressBar progressBar;
    private ImageView btnToolbarBack, ivDetailImagePlaceholder;
    private ViewPager2 vpDetailImages;
    private TextView tvImageCounter;
    private TabLayout tabImageDots;
    private final ImagePagerAdapter imagePagerAdapter = new ImagePagerAdapter();
    private TabLayoutMediator imageDotsMediator;
    private TextView tvDetailTypeBadge, tvDetailStatusBadge;
    private TextView tvDetailTitle, tvDetailCategory, tvDetailTime;
    private TextView tvDetailDescription, tvDetailAddress, tvDetailAuthorName;
    private TextView tvPostInfoDate, tvClaimDescription, tvClaimSectionTitle;
    private LinearLayout layoutClaimSection;
    private MaterialButton btnClaimAction, btnCallContact, btnViewClaims, btnConfirmReturned;

    // Affiliate products carousel
    private LinearLayout layoutAffiliateSection;
    private RecyclerView rvAffiliateProducts;
    private AffiliateProductAdapter affiliateAdapter;

    /** Id of the accepted (SUCCESSFUL) claim — needed to confirm the handover. */
    private String acceptedClaimId = null;
    private boolean returnInFlight = false;

    // Dialog views — kept as fields so the picker callback can update them
    private ImageView dialogIvPreview;
    private LinearLayout dialogLayoutPlaceholder;
    private Uri selectedProofUri = null;

    // Registered in onCreate — MUST NOT be registered inside a method called later
    private final ActivityResultLauncher<PickVisualMediaRequest> proofPicker =
            registerForActivityResult(new ActivityResultContracts.PickVisualMedia(), uri -> {
                if (uri != null) {
                    selectedProofUri = uri;
                    if (dialogIvPreview != null) {
                        dialogIvPreview.setImageURI(uri);
                        dialogIvPreview.setVisibility(View.VISIBLE);
                    }
                    if (dialogLayoutPlaceholder != null) {
                        dialogLayoutPlaceholder.setVisibility(View.GONE);
                    }
                }
            });

    private String currentPostId;
    private String phoneNumber;
    private boolean claimSubmitted = false;

    /** Keeps the "1/N" counter in sync as the user swipes the image carousel. */
    private final ViewPager2.OnPageChangeCallback pageChangeCallback =
            new ViewPager2.OnPageChangeCallback() {
                @Override
                public void onPageSelected(int position) {
                    updateImageCounter(position, imagePagerAdapter.getItemCount());
                }
            };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_post_detail);

        bindViews();

        currentPostId = getIntent().getStringExtra(EXTRA_POST_ID);
        if (currentPostId == null || currentPostId.isEmpty()) {
            Toast.makeText(this, R.string.detail_no_post_id, Toast.LENGTH_SHORT).show();
            finish();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        String postId = getIntent().getStringExtra(EXTRA_POST_ID);
        if (postId != null && !postId.isEmpty()) {
            loadPostDetails(postId);
        }
    }

    @Override
    protected void onDestroy() {
        if (imageDotsMediator != null) {
            imageDotsMediator.detach();
            imageDotsMediator = null;
        }
        if (vpDetailImages != null) {
            vpDetailImages.unregisterOnPageChangeCallback(pageChangeCallback);
        }
        super.onDestroy();
    }

    private void bindViews() {
        progressBar              = findViewById(R.id.progressBar);
        vpDetailImages           = findViewById(R.id.vpDetailImages);
        ivDetailImagePlaceholder = findViewById(R.id.ivDetailImagePlaceholder);
        tvImageCounter           = findViewById(R.id.tvImageCounter);
        tabImageDots             = findViewById(R.id.tabImageDots);
        vpDetailImages.setAdapter(imagePagerAdapter);
        vpDetailImages.registerOnPageChangeCallback(pageChangeCallback);
        tvDetailTypeBadge   = findViewById(R.id.tvDetailTypeBadge);
        tvDetailStatusBadge = findViewById(R.id.tvDetailStatusBadge);
        tvDetailTitle       = findViewById(R.id.tvDetailTitle);
        tvDetailCategory    = findViewById(R.id.tvDetailCategory);
        tvDetailTime        = findViewById(R.id.tvDetailTime);
        tvDetailDescription = findViewById(R.id.tvDetailDescription);
        tvDetailAddress     = findViewById(R.id.tvDetailAddress);
        tvDetailAuthorName  = findViewById(R.id.tvDetailAuthorName);
        tvPostInfoDate      = findViewById(R.id.tvPostInfoDate);
        tvClaimDescription  = findViewById(R.id.tvClaimDescription);
        layoutClaimSection  = findViewById(R.id.layoutClaimSection);
        btnClaimAction      = findViewById(R.id.btnClaimAction);
        btnCallContact      = findViewById(R.id.btnCallContact);
        btnViewClaims       = findViewById(R.id.btnViewClaims);
        btnConfirmReturned  = findViewById(R.id.btnConfirmReturned);
        tvClaimSectionTitle = findViewById(R.id.tvClaimSectionTitle);
        btnToolbarBack      = findViewById(R.id.btnToolbarBack);

        layoutAffiliateSection = findViewById(R.id.layoutAffiliateSection);
        rvAffiliateProducts    = findViewById(R.id.rvAffiliateProducts);
        affiliateAdapter = new AffiliateProductAdapter(this::openAffiliateProduct);
        rvAffiliateProducts.setLayoutManager(
                new LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false));
        rvAffiliateProducts.setAdapter(affiliateAdapter);

        btnToolbarBack.setOnClickListener(v -> finish());

        btnCallContact.setOnClickListener(v -> {
            checkLoginAndRun(() -> {
                if (phoneNumber != null && !phoneNumber.trim().isEmpty()) {
                    Intent intent = new Intent(Intent.ACTION_DIAL);
                    intent.setData(Uri.parse("tel:" + phoneNumber.trim()));
                    startActivity(intent);
                } else {
                    Toast.makeText(this, R.string.detail_no_phone, Toast.LENGTH_LONG).show();
                }
            });
        });

        btnClaimAction.setOnClickListener(v -> {
            checkLoginAndRun(() -> {
                if (!claimSubmitted) showClaimDialog();
            });
        });

        // Owner-only: open the claim-review screen for this post.
        btnViewClaims.setOnClickListener(v -> {
            checkLoginAndRun(() -> {
                if (currentPostId == null || currentPostId.isEmpty()) return;
                Intent intent = new Intent(this, ClaimReviewActivity.class);
                intent.putExtra(ClaimReviewActivity.EXTRA_POST_ID, currentPostId);
                startActivity(intent);
            });
        });

        // Owner-only: close the handover by marking the item as returned.
        btnConfirmReturned.setOnClickListener(v ->
                checkLoginAndRun(this::confirmReturnedDialog));
    }

    // -------------------------------------------------------------------------
    // Load post
    // -------------------------------------------------------------------------

    private void loadPostDetails(String postId) {
        progressBar.setVisibility(View.VISIBLE);

        ApiClient.getService().getPostById(postId).enqueue(new Callback<Post>() {
            @Override
            public void onResponse(@NonNull Call<Post> call, @NonNull Response<Post> response) {
                progressBar.setVisibility(View.GONE);
                if (response.isSuccessful() && response.body() != null) {
                    bindPostData(response.body());
                } else {
                    Toast.makeText(PostDetailActivity.this,
                            getString(R.string.detail_load_error, response.code()), Toast.LENGTH_SHORT).show();
                    finish();
                }
            }

            @Override
            public void onFailure(@NonNull Call<Post> call, @NonNull Throwable t) {
                progressBar.setVisibility(View.GONE);
                Toast.makeText(PostDetailActivity.this,
                        getString(R.string.detail_network_error, t.getMessage()), Toast.LENGTH_LONG).show();
                finish();
            }
        });
    }

    private void bindPostData(Post post) {
        tvDetailTitle.setText(post.getTitle());
        tvDetailDescription.setText(post.getDescription());
        tvDetailCategory.setText(getString(R.string.card_category,
                PostUiHelper.categoryDisplayName(this, post.getCategory())));
        tvDetailTime.setText(getString(R.string.detail_posted_at,
                PostUiHelper.relativeTime(this, post.getCreatedAt())));

        if (post.getLocation() != null && post.getLocation().getAddress() != null) {
            tvDetailAddress.setText(post.getLocation().getAddress());
        } else {
            tvDetailAddress.setText(R.string.detail_address_unknown);
        }

        if (post.getAuthor() != null) {
            tvDetailAuthorName.setText(post.getAuthor().getDisplayName());
            phoneNumber = post.getAuthor().getPhone();
        } else if (post.getCreatedByName() != null && !post.getCreatedByName().trim().isEmpty()) {
            tvDetailAuthorName.setText(post.getCreatedByName());
        } else if (post.getAuthorId() != null && post.getAuthorId().length() > 5) {
            tvDetailAuthorName.setText(
                    getString(R.string.detail_author_user_fmt, post.getAuthorId().substring(0, 5)));
        } else {
            tvDetailAuthorName.setText(R.string.detail_author_anonymous);
        }

        String author = post.getAuthor() != null ? post.getAuthor().getDisplayName() :
                (post.getCreatedByName() != null && !post.getCreatedByName().trim().isEmpty() ? post.getCreatedByName() : "—");
        tvPostInfoDate.setText(getString(R.string.detail_post_info,
                formatDisplayDate(post.getCreatedAt()),
                formatDisplayDate(post.getUpdatedAt()),
                author));

        bindImages(post.getImageUrls());

        // Sponsored product suggestions matched to this item's category.
        loadAffiliateProducts(post.getCategory());

        // Localized type + status badges (labels/colors come from PostUiHelper).
        PostUiHelper.applyTypeBadge(tvDetailTypeBadge, post.getType());
        PostUiHelper.applyStatusBadge(tvDetailStatusBadge, post.getStatus(), false);

        String type = post.getType() != null ? post.getType().toLowerCase().trim() : "";
        String status = post.getStatus() != null ? post.getStatus().toLowerCase().trim() : "";

        // ── Claim Section Logic (A7 & B3 Fix) ────────────────────────────────
        boolean isApproved = "approved".equalsIgnoreCase(status);
        // After a claim is accepted the post moves to matched/claimed; the owner
        // still needs to act on it (confirm the handover), so treat it as active.
        boolean isMatchedOrClaimed = "matched".equalsIgnoreCase(status)
                || "claimed".equalsIgnoreCase(status);
        String currentUserId = SessionManager.getUserId(this);
        String ownerId = post.getAuthorId();
        boolean isOwner = currentUserId != null && currentUserId.equals(ownerId);

        // Reset handover state each load; re-derived from the claim list below.
        acceptedClaimId = null;
        btnConfirmReturned.setVisibility(View.GONE);

        if (isOwner && (isApproved || isMatchedOrClaimed)) {
            // Chủ bài viết -> Xem danh sách claim (+ chốt trao trả nếu đã chấp nhận)
            layoutClaimSection.setVisibility(View.VISIBLE);
            tvClaimSectionTitle.setText(R.string.claim_review_title);
            tvClaimDescription.setVisibility(View.GONE);
            btnClaimAction.setVisibility(View.GONE);
            btnViewClaims.setVisibility(View.VISIBLE);
            // Find an accepted claim → reveal the "Handover completed" button.
            loadOwnerHandoverState();
        } else if (isApproved) {
            // Người dùng khác -> Nút gửi Claim (áp dụng cho cả LOST và FOUND)
            layoutClaimSection.setVisibility(View.VISIBLE);
            if ("lost".equals(type)) {
                tvClaimSectionTitle.setText(R.string.detail_claim_section_title_lost);
                tvClaimDescription.setText(R.string.claim_ownership_desc_lost);
            } else {
                tvClaimSectionTitle.setText(R.string.detail_claim_section_title);
                tvClaimDescription.setText(R.string.claim_ownership_desc);
            }
            tvClaimDescription.setVisibility(View.VISIBLE);
            btnClaimAction.setVisibility(View.VISIBLE);
            btnViewClaims.setVisibility(View.GONE);
        } else {
            // Bài chưa duyệt (PENDING_SYSTEM) hoặc đã đóng (RETURNED, REJECTED)
            layoutClaimSection.setVisibility(View.GONE);
        }

        // Restore submitted state if user already claimed (survives server refresh)
        if (claimSubmitted) {
            markClaimSubmitted();
        }
    }

    // -------------------------------------------------------------------------
    // Claim Dialog
    // -------------------------------------------------------------------------

    private void showClaimDialog() {
        // Reset proof image state each time dialog opens
        selectedProofUri    = null;
        dialogIvPreview     = null;
        dialogLayoutPlaceholder = null;

        Dialog dialog = new Dialog(this);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dialog.setContentView(R.layout.dialog_create_claim);

        Window window = dialog.getWindow();
        if (window != null) {
            window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            window.setLayout(
                    (int) (getResources().getDisplayMetrics().widthPixels * 0.92),
                    WindowManager.LayoutParams.WRAP_CONTENT
            );
        }

        // Bind dialog views — also store image-related ones as fields for picker callback
        TextInputEditText etMessage    = dialog.findViewById(R.id.etClaimMessage);
        TextInputEditText etSecretInfo = dialog.findViewById(R.id.etClaimSecretInfo);
        LinearLayout layoutUploadArea  = dialog.findViewById(R.id.layoutUploadArea);
        dialogLayoutPlaceholder        = dialog.findViewById(R.id.layoutUploadPlaceholder);
        dialogIvPreview                = dialog.findViewById(R.id.ivProofPreview);
        MaterialButton btnSend         = dialog.findViewById(R.id.btnSendClaim);
        MaterialButton btnCancel       = dialog.findViewById(R.id.btnCancelClaim);

        layoutUploadArea.setOnClickListener(v ->
                proofPicker.launch(new PickVisualMediaRequest.Builder()
                        .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE)
                        .build())
        );

        dialog.findViewById(R.id.btnCloseDialog).setOnClickListener(v -> dialog.dismiss());
        btnCancel.setOnClickListener(v -> dialog.dismiss());

        btnSend.setOnClickListener(v -> {
            btnSend.setEnabled(false);
            btnSend.setText(R.string.claim_processing);

            String msg    = etMessage.getText() != null ? etMessage.getText().toString().trim() : "";
            String secret = etSecretInfo.getText() != null ? etSecretInfo.getText().toString().trim() : "";

            if (selectedProofUri != null) {
                // Upload ảnh lên Cloudinary qua NestJS trước, rồi submit claim
                btnSend.setText(R.string.claim_uploading_image);
                uploadProofThenClaim(dialog, btnSend, msg, secret, selectedProofUri);
            } else {
                // Không có ảnh — submit thẳng
                submitClaim(dialog, btnSend, msg, secret, null);
            }
        });

        dialog.show();
    }

    private void uploadProofThenClaim(Dialog dialog, MaterialButton btnSend,
                                       String msg, String secret, Uri imageUri) {
        try {
            InputStream is = getContentResolver().openInputStream(imageUri);
            if (is == null) {
                submitClaim(dialog, btnSend, msg, secret, null);
                return;
            }
            byte[] bytes = is.readAllBytes();
            is.close();

            String mimeType = getContentResolver().getType(imageUri);
            if (mimeType == null) mimeType = "image/jpeg";

            RequestBody reqBody = RequestBody.create(MediaType.parse(mimeType), bytes);
            MultipartBody.Part part = MultipartBody.Part.createFormData("file", "proof.jpg", reqBody);

            ApiClient.getService().uploadImage(part).enqueue(new Callback<UploadResponse>() {
                @Override
                public void onResponse(@NonNull Call<UploadResponse> call,
                                       @NonNull Response<UploadResponse> response) {
                    String imageUrl = null;
                    if (response.isSuccessful() && response.body() != null) {
                        imageUrl = response.body().getUrl();
                        android.util.Log.d("CLAIM", "✅ Image uploaded: " + imageUrl);
                    } else {
                        android.util.Log.w("CLAIM", "⚠️ Image upload failed (" + response.code() + "), submitting without image");
                    }
                    submitClaim(dialog, btnSend, msg, secret, imageUrl);
                }

                @Override
                public void onFailure(@NonNull Call<UploadResponse> call, @NonNull Throwable t) {
                    android.util.Log.w("CLAIM", "⚠️ Image upload network error, submitting without image");
                    submitClaim(dialog, btnSend, msg, secret, null);
                }
            });
        } catch (Exception e) {
            android.util.Log.e("CLAIM", "Failed to read image: " + e.getMessage());
            submitClaim(dialog, btnSend, msg, secret, null);
        }
    }

    private void submitClaim(Dialog dialog, MaterialButton btnSend,
                              String msg, String secret, String imageUrl) {
        btnSend.setText(R.string.claim_sending);

        CreateClaimRequest request = new CreateClaimRequest(currentPostId);
        if (!msg.isEmpty()) request.setMessage(msg);
        if (!secret.isEmpty()) request.setSecretInfo(secret);
        if (imageUrl != null && !imageUrl.isEmpty()) request.setImageProofUrl(imageUrl);

        ApiClient.getService().createClaim(request).enqueue(new Callback<Claim>() {
            @Override
            public void onResponse(@NonNull Call<Claim> call, @NonNull Response<Claim> response) {
                if (response.isSuccessful() && response.body() != null) {
                    dialog.dismiss();
                    showSuccessDialog();
                } else {
                    btnSend.setEnabled(true);
                    btnSend.setText(R.string.claim_send_request);
                    try {
                        String errBody = response.errorBody() != null
                                ? response.errorBody().string() : "no body";
                        android.util.Log.e("CLAIM", "❌ " + response.code() + " — " + errBody);
                        
                        if (errBody.startsWith("{")) {
                            org.json.JSONObject json = new org.json.JSONObject(errBody);
                            if (json.has("message")) {
                                String msg = json.optString("message");
                                if (!msg.isEmpty()) {
                                    Toast.makeText(PostDetailActivity.this, msg, Toast.LENGTH_LONG).show();
                                    return;
                                }
                            }
                        }
                    } catch (Exception ignored) {}
                    
                    String err;
                    switch (response.code()) {
                        case 400: err = getString(R.string.claim_error_invalid); break;
                        case 403: err = getString(R.string.claim_error_forbidden); break;
                        case 409: err = getString(R.string.claim_error_duplicate); break;
                        default:  err = getString(R.string.claim_error_send_failed, response.code());
                    }
                    Toast.makeText(PostDetailActivity.this, err, Toast.LENGTH_LONG).show();
                }
            }

            @Override
            public void onFailure(@NonNull Call<Claim> call, @NonNull Throwable t) {
                btnSend.setEnabled(true);
                btnSend.setText(R.string.claim_send_request);
                Toast.makeText(PostDetailActivity.this, R.string.claim_network_error, Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void showSuccessDialog() {
        Dialog dialog = new Dialog(this);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dialog.setContentView(R.layout.dialog_claim_success);
        dialog.setCancelable(false);

        Window window = dialog.getWindow();
        if (window != null) {
            window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            window.setLayout(
                    (int) (getResources().getDisplayMetrics().widthPixels * 0.85),
                    WindowManager.LayoutParams.WRAP_CONTENT
            );
        }

        dialog.findViewById(R.id.btnCloseSuccess).setOnClickListener(v -> {
            dialog.dismiss();
            // Mark UI immediately then refresh from server to get latest post state
            markClaimSubmitted();
            loadPostDetails(currentPostId);
        });

        dialog.show();
    }

    private void markClaimSubmitted() {
        claimSubmitted = true;
        btnClaimAction.setText(R.string.claim_request_sent_button);
        btnClaimAction.setBackgroundTintList(ColorStateList.valueOf(Color.parseColor("#888888")));
        btnClaimAction.setEnabled(false);
        tvClaimDescription.setText(R.string.claim_request_sent_desc);
    }

    // -------------------------------------------------------------------------
    // Confirm Returned (owner closes the handover → post becomes RETURNED)
    // -------------------------------------------------------------------------

    /**
     * Looks for an accepted (SUCCESSFUL) claim on this post. When found, stores
     * its id and reveals the "Handover completed" button so the owner can close
     * the loop. Runs only for the owner of an active (approved/matched) post.
     */
    private void loadOwnerHandoverState() {
        if (currentPostId == null || currentPostId.isEmpty()) return;

        ApiClient.getService().getClaimsByPost(currentPostId).enqueue(new Callback<java.util.List<Claim>>() {
            @Override
            public void onResponse(@NonNull Call<java.util.List<Claim>> call,
                                   @NonNull Response<java.util.List<Claim>> response) {
                if (isFinishing()) return;
                if (response.isSuccessful() && response.body() != null) {
                    for (Claim c : response.body()) {
                        if (c != null && "SUCCESSFUL".equalsIgnoreCase(c.getStatus())) {
                            acceptedClaimId = c.getId();
                            break;
                        }
                    }
                }
                btnConfirmReturned.setVisibility(
                        acceptedClaimId != null ? View.VISIBLE : View.GONE);
            }

            @Override
            public void onFailure(@NonNull Call<java.util.List<Claim>> call, @NonNull Throwable t) {
                android.util.Log.w("DETAIL", "Couldn't load claims for handover state", t);
            }
        });
    }

    private void confirmReturnedDialog() {
        if (acceptedClaimId == null) {
            Toast.makeText(this, R.string.claim_review_generic_error, Toast.LENGTH_SHORT).show();
            return;
        }
        new androidx.appcompat.app.AlertDialog.Builder(this)
                .setTitle(R.string.confirm_returned_title)
                .setMessage(R.string.confirm_returned_message)
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton(R.string.confirm_returned_button, (d, w) -> confirmReturned())
                .show();
    }

    private void confirmReturned() {
        if (returnInFlight || acceptedClaimId == null) return;
        returnInFlight = true;
        btnConfirmReturned.setEnabled(false);
        progressBar.setVisibility(View.VISIBLE);

        ApiClient.getService()
                .confirmReturn(acceptedClaimId, new ConfirmReturnedRequest())
                .enqueue(new Callback<Claim>() {
                    @Override
                    public void onResponse(@NonNull Call<Claim> call, @NonNull Response<Claim> response) {
                        returnInFlight = false;
                        progressBar.setVisibility(View.GONE);
                        btnConfirmReturned.setEnabled(true);
                        if (response.isSuccessful()) {
                            Toast.makeText(PostDetailActivity.this,
                                    R.string.confirm_returned_success, Toast.LENGTH_LONG).show();
                            // Reload so the status badge flips to RETURNED and the
                            // owner action buttons disappear.
                            loadPostDetails(currentPostId);
                        } else {
                            android.util.Log.e("DETAIL", "confirm-return failed: " + response.code());
                            String err = response.code() == 401
                                    ? getString(R.string.myposts_need_login)
                                    : getString(R.string.confirm_returned_error, response.code());
                            Toast.makeText(PostDetailActivity.this, err, Toast.LENGTH_LONG).show();
                        }
                    }

                    @Override
                    public void onFailure(@NonNull Call<Claim> call, @NonNull Throwable t) {
                        returnInFlight = false;
                        progressBar.setVisibility(View.GONE);
                        btnConfirmReturned.setEnabled(true);
                        android.util.Log.e("DETAIL", "confirm-return network error", t);
                        Toast.makeText(PostDetailActivity.this,
                                R.string.confirm_returned_connect_error, Toast.LENGTH_SHORT).show();
                    }
                });
    }

    // -------------------------------------------------------------------------
    // Helpers
    // -------------------------------------------------------------------------

    /**
     * Binds the image carousel: shows a placeholder when there are no images,
     * a single page for one image, or a swipeable pager with dot indicator and
     * "1/N" counter for multiple images.
     */
    private void bindImages(java.util.List<String> imageUrls) {
        java.util.List<String> urls = new java.util.ArrayList<>();
        if (imageUrls != null) {
            for (String u : imageUrls) {
                if (u != null && !u.trim().isEmpty()) urls.add(u);
            }
        }

        // Detach any previous dot mediator before re-binding (onResume re-runs this).
        if (imageDotsMediator != null) {
            imageDotsMediator.detach();
            imageDotsMediator = null;
        }

        if (urls.isEmpty()) {
            ivDetailImagePlaceholder.setVisibility(View.VISIBLE);
            vpDetailImages.setVisibility(View.GONE);
            tvImageCounter.setVisibility(View.GONE);
            tabImageDots.setVisibility(View.GONE);
            imagePagerAdapter.setImages(null);
            return;
        }

        ivDetailImagePlaceholder.setVisibility(View.GONE);
        vpDetailImages.setVisibility(View.VISIBLE);
        imagePagerAdapter.setImages(urls);

        boolean multiple = urls.size() > 1;
        if (multiple) {
            tabImageDots.setVisibility(View.VISIBLE);
            imageDotsMediator = new TabLayoutMediator(tabImageDots, vpDetailImages,
                    (tab, position) -> { /* dot indicators only — no labels */ });
            imageDotsMediator.attach();
        } else {
            tabImageDots.setVisibility(View.GONE);
        }
        updateImageCounter(vpDetailImages.getCurrentItem(), urls.size());
    }

    /** Updates the "1/N" overlay; hidden when there's a single image. */
    private void updateImageCounter(int position, int total) {
        if (total > 1) {
            tvImageCounter.setVisibility(View.VISIBLE);
            tvImageCounter.setText((position + 1) + "/" + total);
        } else {
            tvImageCounter.setVisibility(View.GONE);
        }
    }

    private String formatDisplayDate(String isoString) {
        if (isoString == null || isoString.isEmpty()) return "—";
        try {
            Instant instant = Instant.parse(isoString);
            return DateTimeFormatter.ofPattern("HH:mm dd/MM/yyyy")
                    .withZone(ZoneId.systemDefault())
                    .format(instant);
        } catch (Exception e) {
            try { return isoString.split("T")[0]; } catch (Exception ex) { return "—"; }
        }
    }

    private void checkLoginAndRun(Runnable action) {
        if (SessionManager.isLoggedIn(this)) {
            action.run();
        } else {
            new androidx.appcompat.app.AlertDialog.Builder(this)
                .setTitle(R.string.auth_guard_title)
                .setMessage(R.string.auth_guard_message)
                .setPositiveButton(R.string.auth_guard_login_btn, (dialog, which) -> {
                    Intent intent = new Intent(PostDetailActivity.this, LoginActivity.class);
                    intent.putExtra("is_from_protected_action", true);
                    startActivity(intent);
                })
                .setNegativeButton(R.string.auth_guard_cancel_btn, null)
                .show();
        }
    }

    // -------------------------------------------------------------------------
    // Affiliate products
    // -------------------------------------------------------------------------

    /**
     * Loads sponsored product suggestions for the given item category from
     * GET /affiliate-products?category=…. When the server returns no rows (null
     * or empty) — or the request fails — we fall back to a local hard-coded list
     * instead of hiding the widget, so the carousel is never empty in the demo.
     */
    private void loadAffiliateProducts(String category) {
        final String cat = (category == null || category.trim().isEmpty())
                ? "others" : category.trim().toLowerCase();

        ApiClient.getService().getAffiliateProducts(cat).enqueue(new Callback<List<AffiliateProduct>>() {
            @Override
            public void onResponse(@NonNull Call<List<AffiliateProduct>> call,
                                   @NonNull Response<List<AffiliateProduct>> response) {
                List<AffiliateProduct> list = response.isSuccessful() ? response.body() : null;
                if (list == null || list.isEmpty()) {
                    Log.d(TAG, "[Affiliate] using mock data for category: " + cat);
                    showAffiliateProducts(getMockAffiliateProducts(cat));
                } else {
                    showAffiliateProducts(list);
                }
            }

            @Override
            public void onFailure(@NonNull Call<List<AffiliateProduct>> call, @NonNull Throwable t) {
                // Network/parse error → same fallback so the widget still renders.
                Log.d(TAG, "[Affiliate] using mock data for category: " + cat
                        + " (request failed: " + t.getMessage() + ")");
                showAffiliateProducts(getMockAffiliateProducts(cat));
            }
        });
    }

    /** Renders the carousel, hiding the whole section only if there is nothing to show. */
    private void showAffiliateProducts(List<AffiliateProduct> products) {
        if (products == null || products.isEmpty()) {
            layoutAffiliateSection.setVisibility(View.GONE);
            return;
        }
        affiliateAdapter.setProducts(products);
        layoutAffiliateSection.setVisibility(View.VISIBLE);
    }

    /** Opens the product's affiliate URL in the browser. */
    private void openAffiliateProduct(AffiliateProduct product) {
        String url = product != null ? product.getAffiliateUrl() : null;
        if (url == null || url.trim().isEmpty()) return;
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url.trim())));
        } catch (Exception e) {
            Toast.makeText(this, R.string.detail_no_phone, Toast.LENGTH_SHORT).show();
        }
    }

    /**
     * Local hard-coded fallback list of affiliate products, keyed by item category.
     * Used when the backend has no rows for the category (or the request fails),
     * so the suggestion carousel is never empty during the demo.
     */
    private List<AffiliateProduct> getMockAffiliateProducts(String category) {
        String cat = category == null ? "others" : category.trim().toLowerCase();
        switch (cat) {
            case "wallets":
                return Arrays.asList(
                        new AffiliateProduct("Ví da nam cao cấp chính hãng", "wallets",
                                "https://cf.shopee.vn/file/sg-11134201-wallet-brown",
                                "https://shopee.vn/search?keyword=v%C3%AD%20da%20nam", "₫299.000"),
                        new AffiliateProduct("Ví nữ thời trang nhiều ngăn", "wallets",
                                "https://cf.shopee.vn/file/sg-11134201-wallet-women",
                                "https://shopee.vn/search?keyword=v%C3%AD%20n%E1%BB%AF", "₫189.000"),
                        new AffiliateProduct("Ví đựng thẻ chống mất cắp RFID", "wallets",
                                "https://cf.shopee.vn/file/sg-11134201-card-holder",
                                "https://shopee.vn/search?keyword=v%C3%AD%20rfid", "₫129.000"));
            case "electronics":
                return Arrays.asList(
                        new AffiliateProduct("Thẻ định vị Bluetooth chống thất lạc", "electronics",
                                "https://cf.shopee.vn/file/sg-11134201-bluetooth-tracker",
                                "https://shopee.vn/search?keyword=thi%E1%BA%BFt%20b%E1%BB%8B%20%C4%91%E1%BB%8Bnh%20v%E1%BB%8B", "₫159.000"),
                        new AffiliateProduct("Sạc dự phòng 10000mAh", "electronics",
                                "https://cf.shopee.vn/file/sg-11134201-powerbank",
                                "https://shopee.vn/search?keyword=s%E1%BA%A1c%20d%E1%BB%B1%20ph%C3%B2ng", "₫349.000"),
                        new AffiliateProduct("Tai nghe Bluetooth không dây", "electronics",
                                "https://cf.shopee.vn/file/sg-11134201-earbuds",
                                "https://shopee.vn/search?keyword=tai%20nghe%20bluetooth", "₫259.000"));
            case "keys":
                return Arrays.asList(
                        new AffiliateProduct("Móc khóa định vị thông minh", "keys",
                                "https://cf.shopee.vn/file/sg-11134201-key-finder",
                                "https://shopee.vn/search?keyword=m%C3%B3c%20kh%C3%B3a%20%C4%91%E1%BB%8Bnh%20v%E1%BB%8B", "₫149.000"),
                        new AffiliateProduct("Bao da đựng chìa khóa cao cấp", "keys",
                                "https://cf.shopee.vn/file/sg-11134201-key-case",
                                "https://shopee.vn/search?keyword=bao%20da%20ch%C3%ACa%20kh%C3%B3a", "₫99.000"),
                        new AffiliateProduct("Móc khóa khắc tên theo yêu cầu", "keys",
                                "https://cf.shopee.vn/file/sg-11134201-custom-keychain",
                                "https://shopee.vn/search?keyword=m%C3%B3c%20kh%C3%B3a%20kh%E1%BA%AFc%20t%C3%AAn", "₫59.000"));
            case "bags":
                return Arrays.asList(
                        new AffiliateProduct("Balo chống nước thời trang", "bags",
                                "https://cf.shopee.vn/file/sg-11134201-backpack",
                                "https://shopee.vn/search?keyword=balo%20ch%E1%BB%91ng%20n%C6%B0%E1%BB%9Bc", "₫399.000"),
                        new AffiliateProduct("Túi đeo chéo nam nữ", "bags",
                                "https://cf.shopee.vn/file/sg-11134201-crossbody-bag",
                                "https://shopee.vn/search?keyword=t%C3%BAi%20%C4%91eo%20ch%C3%A9o", "₫219.000"),
                        new AffiliateProduct("Thẻ định vị gắn hành lý", "bags",
                                "https://cf.shopee.vn/file/sg-11134201-luggage-tag",
                                "https://shopee.vn/search?keyword=th%E1%BA%BB%20%C4%91%E1%BB%8Bnh%20v%E1%BB%8B%20h%C3%A0nh%20l%C3%BD", "₫129.000"));
            case "documents":
                return Arrays.asList(
                        new AffiliateProduct("Bao đựng giấy tờ tùy thân", "documents",
                                "https://cf.shopee.vn/file/sg-11134201-document-holder",
                                "https://shopee.vn/search?keyword=bao%20%C4%91%E1%BB%B1ng%20gi%E1%BA%A5y%20t%E1%BB%9D", "₫79.000"),
                        new AffiliateProduct("Ví đựng hộ chiếu chống nước", "documents",
                                "https://cf.shopee.vn/file/sg-11134201-passport-holder",
                                "https://shopee.vn/search?keyword=v%C3%AD%20h%E1%BB%99%20chi%E1%BA%BFu", "₫119.000"),
                        new AffiliateProduct("Túi hồ sơ khóa kéo A4", "documents",
                                "https://cf.shopee.vn/file/sg-11134201-file-bag",
                                "https://shopee.vn/search?keyword=t%C3%BAi%20h%E1%BB%93%20s%C6%A1", "₫49.000"));
            case "pets":
                return Arrays.asList(
                        new AffiliateProduct("Vòng cổ định vị GPS cho thú cưng", "pets",
                                "https://cf.shopee.vn/file/sg-11134201-pet-gps",
                                "https://shopee.vn/search?keyword=v%C3%B2ng%20c%E1%BB%95%20gps%20th%C3%BA%20c%C6%B0ng", "₫459.000"),
                        new AffiliateProduct("Thẻ tên khắc cho chó mèo", "pets",
                                "https://cf.shopee.vn/file/sg-11134201-pet-tag",
                                "https://shopee.vn/search?keyword=th%E1%BA%BB%20t%C3%AAn%20th%C3%BA%20c%C6%B0ng", "₫69.000"),
                        new AffiliateProduct("Dây dắt kèm vòng cổ phản quang", "pets",
                                "https://cf.shopee.vn/file/sg-11134201-pet-leash",
                                "https://shopee.vn/search?keyword=d%C3%A2y%20d%E1%BA%AFt%20th%C3%BA%20c%C6%B0ng", "₫139.000"));
            default:
                return Arrays.asList(
                        new AffiliateProduct("Thẻ định vị Bluetooth chống thất lạc", "others",
                                "https://cf.shopee.vn/file/sg-11134201-bluetooth-tracker",
                                "https://shopee.vn/search?keyword=thi%E1%BA%BFt%20b%E1%BB%8B%20ch%E1%BB%91ng%20th%E1%BA%A5t%20l%E1%BA%A1c", "₫159.000"),
                        new AffiliateProduct("Móc khóa định vị thông minh", "others",
                                "https://cf.shopee.vn/file/sg-11134201-key-finder",
                                "https://shopee.vn/search?keyword=m%C3%B3c%20kh%C3%B3a%20%C4%91%E1%BB%8Bnh%20v%E1%BB%8B", "₫149.000"),
                        new AffiliateProduct("Bao đựng giấy tờ tùy thân", "others",
                                "https://cf.shopee.vn/file/sg-11134201-document-holder",
                                "https://shopee.vn/search?keyword=bao%20%C4%91%E1%BB%B1ng%20gi%E1%BA%A5y%20t%E1%BB%9D", "₫79.000"));
        }
    }

}
