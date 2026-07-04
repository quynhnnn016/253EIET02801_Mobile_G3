package com.group3.lostnfoundapplication.activities;

import android.animation.ArgbEvaluator;
import android.animation.ValueAnimator;
import android.app.Dialog;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.net.Uri;
import android.os.Bundle;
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
import androidx.core.widget.NestedScrollView;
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
import com.group3.lostnfoundapplication.models.CreateClaimRequest;
import com.group3.lostnfoundapplication.models.Post;
import com.group3.lostnfoundapplication.models.ReviewClaimRequest;
import com.group3.lostnfoundapplication.models.UploadResponse;
import com.group3.lostnfoundapplication.network.ApiClient;
import com.group3.lostnfoundapplication.utils.AffiliateUtils;
import com.group3.lostnfoundapplication.utils.PostUiHelper;
import com.group3.lostnfoundapplication.utils.SessionManager;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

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

    public static final String EXTRA_POST_ID = "com.group3.lostnfoundapplication.EXTRA_POST_ID";
    /** When true (e.g. from an ARCHIVED-post notification), auto-scroll to and
     *  highlight the affiliate "Gợi ý mua lại" widget. */
    public static final String EXTRA_SHOW_AFFILIATE = "com.group3.lostnfoundapplication.SHOW_AFFILIATE";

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
    private MaterialButton btnClaimAction, btnCallContact, btnViewClaims, btnConfirmReturned, btnTextWithPoster;

    /** Id of the claim under verification — needed to complete the handover. */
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
    private String postAuthorId;
    private String postAuthorName;
    private String postTitle;
    private boolean claimSubmitted = false;

    // ── Affiliate "Gợi ý mua lại" widget (LOST + owner only) ─────────────────
    private NestedScrollView scrollDetail;
    private LinearLayout layoutAffiliateSection;
    private RecyclerView rvAffiliateProducts;
    private ProgressBar pbAffiliate;
    private TextView tvAffiliateSeeAll;
    private TextView tvAffiliateEmpty;
    private AffiliateProductAdapter affiliateAdapter;
    private final ArrayList<AffiliateProduct> affiliateProducts = new ArrayList<>();
    private String affiliateCategory;
    /** Keyword used to rank affiliate products by relevance (Smart Suggest). */
    private String affiliateKeyword;
    /** Requested via {@link #EXTRA_SHOW_AFFILIATE}; pulses the widget once. */
    private boolean showAffiliateRequested = false;
    private boolean affiliateHighlightDone = false;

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

        showAffiliateRequested = getIntent().getBooleanExtra(EXTRA_SHOW_AFFILIATE, false);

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
        btnTextWithPoster   = findViewById(R.id.btnTextWithPoster);
        btnViewClaims       = findViewById(R.id.btnViewClaims);
        btnConfirmReturned  = findViewById(R.id.btnConfirmReturned);
        tvClaimSectionTitle = findViewById(R.id.tvClaimSectionTitle);
        btnToolbarBack      = findViewById(R.id.btnToolbarBack);

        // Affiliate widget
        scrollDetail           = findViewById(R.id.scrollDetail);
        layoutAffiliateSection = findViewById(R.id.layoutAffiliateSection);
        rvAffiliateProducts    = findViewById(R.id.rvAffiliateProducts);
        pbAffiliate            = findViewById(R.id.pbAffiliate);
        tvAffiliateSeeAll      = findViewById(R.id.tvAffiliateSeeAll);
        tvAffiliateEmpty       = findViewById(R.id.tvAffiliateEmpty);

        affiliateAdapter = new AffiliateProductAdapter(
                R.layout.item_affiliate_product, this::onAffiliateProductTapped);
        rvAffiliateProducts.setLayoutManager(
                new LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false));
        rvAffiliateProducts.setAdapter(affiliateAdapter);
        rvAffiliateProducts.setNestedScrollingEnabled(false);

        tvAffiliateSeeAll.setOnClickListener(v -> openMarketplace());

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

        btnTextWithPoster.setOnClickListener(v -> checkLoginAndRun(this::openChatWithPoster));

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

    /**
     * Opens a 1:1 chat with the post's author and (once the chat window resolves
     * the conversation) auto-shares this post into it — mirroring the web
     * client's "share post to chat" behavior (see ChatDetailActivity).
     */
    private void openChatWithPoster() {
        if (postAuthorId == null || postAuthorId.trim().isEmpty()) {
            Toast.makeText(this, R.string.chat_cannot_start, Toast.LENGTH_SHORT).show();
            return;
        }
        Intent intent = new Intent(this, ChatDetailActivity.class);
        intent.putExtra(ChatDetailActivity.EXTRA_OTHER_USER_ID, postAuthorId);
        intent.putExtra(ChatDetailActivity.EXTRA_OTHER_USER_NAME, postAuthorName);
        intent.putExtra(ChatDetailActivity.EXTRA_SHARE_POST_ID, currentPostId);
        intent.putExtra(ChatDetailActivity.EXTRA_SHARE_POST_TITLE, postTitle);
        startActivity(intent);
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

        postAuthorId = post.getAuthorId();
        postAuthorName = author;
        postTitle = post.getTitle();

        bindImages(post.getImageUrls());

        // Localized type + status badges (labels/colors come from PostUiHelper).
        PostUiHelper.applyTypeBadge(tvDetailTypeBadge, post.getType());
        PostUiHelper.applyStatusBadge(tvDetailStatusBadge, post.getStatus(), false);

        String type = post.getType() != null ? post.getType().toLowerCase().trim() : "";
        String status = post.getStatus() != null ? post.getStatus().toLowerCase().trim() : "";

        // ── Claim Section Logic (A7 & B3 Fix) ────────────────────────────────
        boolean isApproved = "approved".equalsIgnoreCase(status);
        String currentUserId = SessionManager.getUserId(this);
        String ownerId = post.getAuthorId();
        boolean isOwner = currentUserId != null && currentUserId.equals(ownerId);

        // Can't message yourself about your own post.
        btnTextWithPoster.setVisibility(isOwner ? View.GONE : View.VISIBLE);

        // Reset handover state each load; re-derived from the claim list below.
        acceptedClaimId = null;
        btnConfirmReturned.setVisibility(View.GONE);

        if (isOwner && isApproved) {
            // Chủ bài viết -> Xem danh sách claim (+ chốt trao trả nếu đã chấp nhận)
            layoutClaimSection.setVisibility(View.VISIBLE);
            tvClaimSectionTitle.setText(R.string.claim_review_title);
            tvClaimDescription.setVisibility(View.GONE);
            btnClaimAction.setVisibility(View.GONE);
            btnViewClaims.setVisibility(View.VISIBLE);
            // Find a claim under verification → reveal the "Handover completed" button.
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

            // Restore submitted state from memory first (fast path),
            // then verify against the server to catch cross-session re-entries.
            if (claimSubmitted) {
                markClaimSubmitted();
            } else {
                checkUserAlreadyClaimed();
            }
        } else {
            // Bài chưa duyệt (PENDING_SYSTEM) hoặc đã đóng (RETURNED, REJECTED)
            layoutClaimSection.setVisibility(View.GONE);
        }

        // Affiliate "Gợi ý mua lại" widget — only for the owner of a LOST post.
        maybeShowAffiliate(post, isOwner, "lost".equals(type) && isApproved);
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

    /**
     * Fetches the current user's claim list from the server and checks whether
     * any active (non-CANCELLED) claim already targets this post. If so, disables
     * the Claim button immediately — this ensures the button stays hidden even
     * when the user revisits the screen in a new app session.
     */
    private void checkUserAlreadyClaimed() {
        if (currentPostId == null || currentPostId.isEmpty()) return;
        ApiClient.getService().getMyClaims().enqueue(new Callback<java.util.List<Claim>>() {
            @Override
            public void onResponse(@NonNull Call<java.util.List<Claim>> call,
                                   @NonNull Response<java.util.List<Claim>> response) {
                if (!response.isSuccessful() || response.body() == null) return;
                for (Claim c : response.body()) {
                    String postId = c.getPostId();
                    String status = c.getStatus() != null ? c.getStatus().toUpperCase() : "";
                    // Any non-cancelled claim on this post means user already submitted.
                    if (currentPostId.equals(postId) && !"CANCELLED".equals(status)) {
                        markClaimSubmitted();
                        return;
                    }
                }
            }

            @Override
            public void onFailure(@NonNull Call<java.util.List<Claim>> call,
                                  @NonNull Throwable t) {
                // Network failure — leave button enabled so user isn't falsely blocked.
                android.util.Log.w("PostDetail", "checkUserAlreadyClaimed: network error", t);
            }
        });
    }

    // -------------------------------------------------------------------------
    // Confirm Returned (owner closes the handover → post becomes RETURNED)
    // -------------------------------------------------------------------------

    /**
     * Looks for a claim in verification (UNDER_VERIFICATION) on this post — i.e. a
     * claimant the owner already selected for handover. When found, stores its id
     * and reveals the "Handover completed" button so the owner can finalise the
     * deal (→ SUCCESSFUL, which closes the post). Runs only for the owner of an
     * active (approved/matched) post; once completed the post becomes RETURNED and
     * this section is hidden entirely.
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
                        if (c != null && "UNDER_VERIFICATION".equalsIgnoreCase(c.getStatus())) {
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

        // Finalise the handover via the real review action: SUCCESSFUL marks the
        // selected claim done and the backend closes the post (→ RETURNED).
        ApiClient.getService()
                .reviewClaim(acceptedClaimId, new ReviewClaimRequest(ReviewClaimRequest.ACTION_SUCCESSFUL))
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
                            android.util.Log.e("DETAIL", "review SUCCESSFUL failed: " + response.code());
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
                        android.util.Log.e("DETAIL", "review SUCCESSFUL network error", t);
                        Toast.makeText(PostDetailActivity.this,
                                R.string.confirm_returned_connect_error, Toast.LENGTH_SHORT).show();
                    }
                });
    }

    // -------------------------------------------------------------------------
    // Affiliate "Gợi ý mua lại" widget
    // -------------------------------------------------------------------------

    /**
     * Shows the affiliate widget only for the owner of a LOST post and loads its
     * products; hides it for everyone else.
     */
    private void maybeShowAffiliate(Post post, boolean isOwner, boolean isLost) {
        if (isOwner && isLost) {
            affiliateCategory = post.getCategory();
            String keyword = AffiliateUtils.extractKeywords(post.getTitle());
            loadAffiliateProducts(affiliateCategory, keyword);
        } else {
            layoutAffiliateSection.setVisibility(View.GONE);
        }
    }

    /**
     * Loads matching products from {@code GET /affiliate-products?category=…&keyword=…}.
     * The section is hidden entirely when there are no products or the endpoint is
     * unavailable (so the screen degrades gracefully before T3 ships the backend).
     */
    /**
     * Ranks the products by relevance to {@link #affiliateKeyword}, flags the top 2
     * with the "⭐ Phù hợp" badge, and hands them to the adapter. Also refreshes
     * {@link #affiliateProducts} (in ranked order) so "Xem tất cả" carries the same
     * ordering into the LNF Shop.
     */
    private void applyAffiliateProducts(List<AffiliateProduct> list) {
        List<AffiliateProduct> sorted = AffiliateUtils.sortByRelevance(list, affiliateKeyword);
        java.util.Set<String> topIds = AffiliateUtils.topProductIds(sorted, 2);
        affiliateProducts.clear();
        affiliateProducts.addAll(sorted);
        affiliateAdapter.setProducts(sorted, topIds);
    }

    private void loadAffiliateProducts(String category, String keyword) {
        affiliateKeyword = keyword;
        layoutAffiliateSection.setVisibility(View.VISIBLE);
        pbAffiliate.setVisibility(View.VISIBLE);
        rvAffiliateProducts.setVisibility(View.GONE);
        if (tvAffiliateEmpty != null) tvAffiliateEmpty.setVisibility(View.GONE);

        Call<List<AffiliateProduct>> call;
        if (keyword != null && !keyword.trim().isEmpty()) {
            call = ApiClient.getService().getAffiliateProductsWithKeyword(category, keyword);
        } else {
            call = ApiClient.getService().getAffiliateProducts(category);
        }

        call.enqueue(new Callback<List<AffiliateProduct>>() {
            @Override
            public void onResponse(@NonNull Call<List<AffiliateProduct>> call,
                                   @NonNull Response<List<AffiliateProduct>> response) {
                if (isFinishing()) return;
                pbAffiliate.setVisibility(View.GONE);

                List<AffiliateProduct> list = response.isSuccessful() ? response.body() : null;
                if (list != null && !list.isEmpty()) {
                    applyAffiliateProducts(list);
                    rvAffiliateProducts.setVisibility(View.VISIBLE);
                    if (tvAffiliateEmpty != null) tvAffiliateEmpty.setVisibility(View.GONE);
                    layoutAffiliateSection.setVisibility(View.VISIBLE);
                    maybeHighlightAffiliate();
                } else {
                    // Empty/null from the backend → fall back to local mock data
                    // instead of hiding the widget.
                    useMockAffiliateProducts(category);
                }
            }

            @Override
            public void onFailure(@NonNull Call<List<AffiliateProduct>> call, @NonNull Throwable t) {
                if (isFinishing()) return;
                android.util.Log.w("DETAIL", "affiliate-products load failed", t);
                pbAffiliate.setVisibility(View.GONE);
                // Network/parse error → same local mock fallback.
                useMockAffiliateProducts(category);
            }
        });
    }

    /**
     * Fallback used when the backend returns no products (null/empty) or the
     * request fails: render a hard-coded local list instead of hiding the widget,
     * so the "Gợi ý mua lại" section is never empty during the demo.
     */
    private void useMockAffiliateProducts(String category) {
        android.util.Log.d("Affiliate", "[Affiliate] using mock data for category: " + category);
        List<AffiliateProduct> mock = getMockAffiliateProducts(category);
        applyAffiliateProducts(mock);
        pbAffiliate.setVisibility(View.GONE);
        layoutAffiliateSection.setVisibility(View.VISIBLE);

        if (mock.isEmpty()) {
            rvAffiliateProducts.setVisibility(View.GONE);
            if (tvAffiliateEmpty != null) tvAffiliateEmpty.setVisibility(View.VISIBLE);
        } else {
            rvAffiliateProducts.setVisibility(View.VISIBLE);
            if (tvAffiliateEmpty != null) tvAffiliateEmpty.setVisibility(View.GONE);
            maybeHighlightAffiliate();
        }
    }

    /** Builds one mock product (default placeholder image + 0 clicks). */
    private AffiliateProduct mockProduct(String name, String category, String url, String price) {
        AffiliateProduct p = new AffiliateProduct();
        p.setName(name);
        p.setCategory(category);
        p.setAffiliateUrl(url);
        p.setPriceDisplay(price);
        p.setImageUrl("https://picsum.photos/200");
        p.setClickCount(0);
        return p;
    }

    /**
     * Hard-coded affiliate suggestions keyed by item category. Covers the seeded
     * English keys (wallets, electronics, keys, bags, documents, pets) plus common
     * Vietnamese category values, with a generic default for everything else.
     */
    private List<AffiliateProduct> getMockAffiliateProducts(String category) {
        String cat = category == null ? "" : category.trim().toLowerCase();
        List<AffiliateProduct> list = new ArrayList<>();
        switch (cat) {
            case "wallets":
            case "ví tiền":
                list.add(mockProduct("Ví da nam cao cấp chính hãng", cat, "https://shopee.vn/search?keyword=vi+da+nam", "₫299.000"));
                list.add(mockProduct("Ví nữ thời trang nhiều ngăn", cat, "https://shopee.vn/search?keyword=vi+nu", "₫189.000"));
                list.add(mockProduct("Ví đựng thẻ chống mất cắp RFID", cat, "https://shopee.vn/search?keyword=vi+rfid", "₫129.000"));
                break;
            case "electronics":
            case "thiết bị điện tử":
                list.add(mockProduct("Thẻ định vị Bluetooth chống thất lạc", cat, "https://shopee.vn/search?keyword=dinh+vi+bluetooth", "₫159.000"));
                list.add(mockProduct("Sạc dự phòng 10000mAh", cat, "https://shopee.vn/search?keyword=sac+du+phong", "₫349.000"));
                list.add(mockProduct("Tai nghe Bluetooth không dây", cat, "https://shopee.vn/search?keyword=tai+nghe+bluetooth", "₫259.000"));
                break;
            case "keys":
            case "chìa khóa":
                list.add(mockProduct("Móc khóa định vị thông minh", cat, "https://shopee.vn/search?keyword=moc+khoa+dinh+vi", "₫149.000"));
                list.add(mockProduct("Bao da đựng chìa khóa cao cấp", cat, "https://shopee.vn/search?keyword=bao+da+chia+khoa", "₫99.000"));
                list.add(mockProduct("Móc khóa khắc tên theo yêu cầu", cat, "https://shopee.vn/search?keyword=moc+khoa+khac+ten", "₫59.000"));
                break;
            case "bags":
            case "túi xách & hành lý":
                list.add(mockProduct("Balo chống nước thời trang", cat, "https://shopee.vn/search?keyword=balo+chong+nuoc", "₫399.000"));
                list.add(mockProduct("Túi đeo chéo nam nữ", cat, "https://shopee.vn/search?keyword=tui+deo+cheo", "₫219.000"));
                list.add(mockProduct("Thẻ định vị gắn hành lý", cat, "https://shopee.vn/search?keyword=the+dinh+vi+hanh+ly", "₫129.000"));
                break;
            case "documents":
            case "id & documents":
            case "giấy tờ":
                list.add(mockProduct("Bao đựng giấy tờ tùy thân", cat, "https://shopee.vn/search?keyword=bao+dung+giay+to", "₫79.000"));
                list.add(mockProduct("Ví đựng hộ chiếu chống nước", cat, "https://shopee.vn/search?keyword=vi+ho+chieu", "₫119.000"));
                list.add(mockProduct("Túi hồ sơ khóa kéo A4", cat, "https://shopee.vn/search?keyword=tui+ho+so", "₫49.000"));
                break;
            case "pets":
            case "thú cưng":
                list.add(mockProduct("Vòng cổ định vị GPS cho thú cưng", cat, "https://shopee.vn/search?keyword=vong+co+gps+thu+cung", "₫459.000"));
                list.add(mockProduct("Thẻ tên khắc cho chó mèo", cat, "https://shopee.vn/search?keyword=the+ten+thu+cung", "₫69.000"));
                list.add(mockProduct("Dây dắt kèm vòng cổ phản quang", cat, "https://shopee.vn/search?keyword=day+dat+thu+cung", "₫139.000"));
                break;
            default:
                list.add(mockProduct("Thẻ định vị Bluetooth chống thất lạc", "others", "https://shopee.vn/search?keyword=chong+that+lac", "₫159.000"));
                list.add(mockProduct("Móc khóa định vị thông minh", "others", "https://shopee.vn/search?keyword=moc+khoa+dinh+vi", "₫149.000"));
                list.add(mockProduct("Bao đựng giấy tờ tùy thân", "others", "https://shopee.vn/search?keyword=bao+dung+giay+to", "₫79.000"));
        }
        return list;
    }

    /** Widget card / "Xem ngay" tap: record the click, then open the LNF Shop. */
    private void onAffiliateProductTapped(AffiliateProduct product) {
        if (product != null && product.getId() != null && !product.getId().isEmpty()) {
            ApiClient.getService().trackAffiliateClick(product.getId())
                    .enqueue(new Callback<Map<String, Object>>() {
                        @Override
                        public void onResponse(@NonNull Call<Map<String, Object>> call,
                                               @NonNull Response<Map<String, Object>> response) {
                            android.util.Log.d("DETAIL", "affiliate click tracked: " + response.code());
                        }

                        @Override
                        public void onFailure(@NonNull Call<Map<String, Object>> call, @NonNull Throwable t) {
                            android.util.Log.w("DETAIL", "affiliate click track failed", t);
                        }
                    });
        }
        openMarketplace();
    }

    /** Opens the LNF Shop, reusing the already-loaded product list. */
    private void openMarketplace() {
        Intent intent = new Intent(this, AffiliateMarketplaceActivity.class);
        intent.putExtra(AffiliateMarketplaceActivity.EXTRA_CATEGORY, affiliateCategory);
        intent.putExtra(AffiliateMarketplaceActivity.EXTRA_KEYWORD, affiliateKeyword);
        intent.putExtra(AffiliateMarketplaceActivity.EXTRA_PRODUCTS, new ArrayList<>(affiliateProducts));
        startActivity(intent);
    }

    /** When arriving from an ARCHIVED-post notification, scroll to + pulse the widget once. */
    private void maybeHighlightAffiliate() {
        if (!showAffiliateRequested || affiliateHighlightDone) return;
        affiliateHighlightDone = true;
        scrollDetail.post(() -> {
            scrollDetail.smoothScrollTo(0, layoutAffiliateSection.getTop());
            pulseAffiliateSection();
        });
    }

    /** Subtle 2× orange background pulse to draw the eye to the widget. */
    private void pulseAffiliateSection() {
        final int normal = Color.parseColor("#FFFFFF");
        final int highlight = Color.parseColor("#FFE0B2");
        ValueAnimator anim = ValueAnimator.ofObject(new ArgbEvaluator(), normal, highlight, normal);
        anim.setDuration(900);
        anim.setRepeatCount(2);
        anim.addUpdateListener(a -> {
            if (layoutAffiliateSection != null) {
                layoutAffiliateSection.setBackgroundColor((int) a.getAnimatedValue());
            }
        });
        anim.start();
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

}
