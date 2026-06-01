package com.group3.lostnfoundapplication.activities;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.viewpager2.widget.ViewPager2;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.tabs.TabLayout;
import com.google.android.material.tabs.TabLayoutMediator;
import com.group3.lostnfoundapplication.R;
import com.group3.lostnfoundapplication.adapters.ImagePagerAdapter;
import com.group3.lostnfoundapplication.models.Post;
import com.group3.lostnfoundapplication.network.ApiClient;
import com.group3.lostnfoundapplication.utils.PostUiHelper;
import com.group3.lostnfoundapplication.utils.SessionManager;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * Premium screen displaying the detailed view of a selected Post.
 * Fetches data in real-time from the NestJS /api/items/{id} endpoint.
 */
public class PostDetailActivity extends AppCompatActivity {

    public static final String EXTRA_POST_ID = "com.group3.lostnfoundapplication.EXTRA_POST_ID";

    // Views
    private ProgressBar progressBar;
    private ViewPager2 vpDetailImages;
    private ImageView ivDetailImagePlaceholder;
    private TextView tvImageCounter;
    private TabLayout tabImageDots;
    private TextView tvDetailTypeBadge, tvDetailStatusBadge;
    private TextView tvDetailTitle, tvDetailCategory, tvDetailTime;
    private TextView tvDetailDescription, tvDetailAddress, tvDetailAuthorName;
    // Attributes card + rows
    private View cardDetailAttributes, rowDetailColor, rowDetailBrand, rowDetailMarks, rowDetailLostFoundDate;
    private TextView tvDetailColor, tvDetailBrand, tvDetailMarks, tvDetailLostFoundDate;
    private MaterialButton btnCallContact, btnClaimAction;
    private ImageView btnToolbarBack, btnToolbarEdit;

    private final ImagePagerAdapter imagePagerAdapter = new ImagePagerAdapter();
    private String phoneNumber = null;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_post_detail);

        bindViews();
        setupClickListeners();

        // Retrieve postId passed during navigation
        String postId = getIntent().getStringExtra(EXTRA_POST_ID);
        if (postId == null || postId.isEmpty()) {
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

    private void bindViews() {
        progressBar               = findViewById(R.id.progressBar);
        vpDetailImages            = findViewById(R.id.vpDetailImages);
        ivDetailImagePlaceholder  = findViewById(R.id.ivDetailImagePlaceholder);
        tvImageCounter            = findViewById(R.id.tvImageCounter);
        tabImageDots              = findViewById(R.id.tabImageDots);
        tvDetailTypeBadge         = findViewById(R.id.tvDetailTypeBadge);
        tvDetailStatusBadge       = findViewById(R.id.tvDetailStatusBadge);
        tvDetailTitle             = findViewById(R.id.tvDetailTitle);
        tvDetailCategory          = findViewById(R.id.tvDetailCategory);
        tvDetailTime              = findViewById(R.id.tvDetailTime);
        tvDetailDescription       = findViewById(R.id.tvDetailDescription);
        tvDetailAddress           = findViewById(R.id.tvDetailAddress);
        tvDetailAuthorName        = findViewById(R.id.tvDetailAuthorName);
        cardDetailAttributes      = findViewById(R.id.cardDetailAttributes);
        rowDetailColor            = findViewById(R.id.rowDetailColor);
        rowDetailBrand            = findViewById(R.id.rowDetailBrand);
        rowDetailMarks            = findViewById(R.id.rowDetailMarks);
        rowDetailLostFoundDate    = findViewById(R.id.rowDetailLostFoundDate);
        tvDetailColor             = findViewById(R.id.tvDetailColor);
        tvDetailBrand             = findViewById(R.id.tvDetailBrand);
        tvDetailMarks             = findViewById(R.id.tvDetailMarks);
        tvDetailLostFoundDate     = findViewById(R.id.tvDetailLostFoundDate);
        btnCallContact            = findViewById(R.id.btnCallContact);
        btnClaimAction            = findViewById(R.id.btnClaimAction);
        btnToolbarBack            = findViewById(R.id.btnToolbarBack);
        btnToolbarEdit            = findViewById(R.id.btnToolbarEdit);

        setupImagePager();
    }

    /** Wires the ViewPager2 carousel with its dot indicator and "n/total" counter. */
    private void setupImagePager() {
        vpDetailImages.setAdapter(imagePagerAdapter);
        new TabLayoutMediator(tabImageDots, vpDetailImages, (tab, position) -> { }).attach();
        vpDetailImages.registerOnPageChangeCallback(new ViewPager2.OnPageChangeCallback() {
            @Override
            public void onPageSelected(int position) {
                int total = imagePagerAdapter.getItemCount();
                if (total > 1) {
                    tvImageCounter.setText(String.format("%d/%d", position + 1, total));
                }
            }
        });
    }

    private void setupClickListeners() {
        btnToolbarBack.setOnClickListener(v -> finish());

        // Make Phone Call Intent
        btnCallContact.setOnClickListener(v -> {
            if (phoneNumber != null && !phoneNumber.trim().isEmpty()) {
                Intent intent = new Intent(Intent.ACTION_DIAL);
                intent.setData(Uri.parse("tel:" + phoneNumber.trim()));
                startActivity(intent);
            } else {
                Toast.makeText(this, R.string.detail_no_phone, Toast.LENGTH_LONG).show();
            }
        });

        // The "Tạo Claim" button's visibility and click are configured once the
        // post loads — see evaluateClaimButton(...).
    }

    private void loadPostDetails(String postId) {
        progressBar.setVisibility(View.VISIBLE);

        // Fetch single post by ID
        ApiClient.getService().getPostById(postId).enqueue(new Callback<Post>() {
            @Override
            public void onResponse(@NonNull Call<Post> call, @NonNull Response<Post> response) {
                progressBar.setVisibility(View.GONE);

                if (response.isSuccessful() && response.body() != null) {
                    Post post = response.body();
                    bindPostData(post);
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
        // Title & Description (null-safe)
        tvDetailTitle.setText(post.getTitle() != null ? post.getTitle() : getString(R.string.detail_no_title));
        String description = post.getDescription();
        tvDetailDescription.setText(
                description != null && !description.trim().isEmpty()
                        ? description : getString(R.string.detail_no_description));

        // Category (localized)
        tvDetailCategory.setText(getString(R.string.card_category,
                PostUiHelper.categoryDisplayName(this, post.getCategory())));

        // Relative post time
        tvDetailTime.setText(getString(R.string.detail_posted_at,
                PostUiHelper.relativeTime(this, post.getCreatedAt())));

        // Location Address
        if (post.getLocation() != null && post.getLocation().getAddress() != null) {
            tvDetailAddress.setText(post.getLocation().getAddress());
        } else {
            tvDetailAddress.setText(R.string.detail_address_unknown);
        }

        // Author Name & Phone Setup.
        // GET /items/:id attaches the poster's display name as a plain "created_by"
        // string (PostsService.findOne); the populated "author" object / phone are
        // not returned by this endpoint, so fall back gracefully.
        if (post.getCreatedByName() != null && !post.getCreatedByName().isEmpty()) {
            tvDetailAuthorName.setText(post.getCreatedByName());
        } else if (post.getAuthor() != null && post.getAuthor().getDisplayName() != null) {
            tvDetailAuthorName.setText(post.getAuthor().getDisplayName());
        } else if (post.getAuthorId() != null && post.getAuthorId().length() > 5) {
            tvDetailAuthorName.setText(getString(R.string.detail_author_user_fmt,
                    post.getAuthorId().substring(0, 5)));
        } else {
            tvDetailAuthorName.setText(R.string.detail_author_anonymous);
        }

        if (post.getAuthor() != null) {
            phoneNumber = post.getAuthor().getPhone();
        }

        // Image carousel (ViewPager2). Adapter discards null/blank URLs internally.
        imagePagerAdapter.setImages(post.getImageUrls());
        int imageCount = imagePagerAdapter.getItemCount();
        boolean hasImages = imageCount > 0;
        boolean multipleImages = imageCount > 1;
        vpDetailImages.setVisibility(hasImages ? View.VISIBLE : View.GONE);
        ivDetailImagePlaceholder.setVisibility(hasImages ? View.GONE : View.VISIBLE);
        // The counter and dots only make sense when there is more than one image.
        tvImageCounter.setVisibility(multipleImages ? View.VISIBLE : View.GONE);
        tabImageDots.setVisibility(multipleImages ? View.VISIBLE : View.GONE);
        if (multipleImages) {
            tvImageCounter.setText(String.format("1/%d", imageCount));
        }

        // Distinctive attributes (color / brand / marks / date)
        bindAttributes(post);

        // Type & status badges (localized, shared with the feed card).
        PostUiHelper.applyTypeBadge(tvDetailTypeBadge, post.getType());
        // On the detail screen we always show the status (don't hide APPROVED).
        String status = post.getStatus() != null ? post.getStatus().toUpperCase().trim() : "";
        PostUiHelper.applyStatusBadge(tvDetailStatusBadge, status, false);

        // "Tạo Claim" button visibility
        evaluateClaimButton(post, status);

        // Edit button visibility
        evaluateEditButton(post, status);
    }

    private void evaluateEditButton(Post post, String status) {
        String currentUserId = SessionManager.getUserId(this);
        boolean isOwner = currentUserId != null && currentUserId.equals(post.getAuthorId());
        boolean isEditableStatus = "NEEDS_UPDATE".equals(status) || "PENDING_SYSTEM".equals(status) || "APPROVED".equals(status);

        if (isOwner && isEditableStatus) {
            btnToolbarEdit.setVisibility(View.VISIBLE);
            btnToolbarEdit.setOnClickListener(v -> {
                Intent intent = new Intent(this, EditPostActivity.class);
                intent.putExtra(EXTRA_POST_ID, post.getId());
                startActivity(intent);
            });
        } else {
            btnToolbarEdit.setVisibility(View.GONE);
        }
    }

    /**
     * Fills the distinctive-attributes card. Each row hides when its value is
     * missing; the whole card hides when nothing is present.
     */
    private void bindAttributes(Post post) {
        boolean hasColor = bindAttributeRow(rowDetailColor, tvDetailColor, post.getColor());
        boolean hasBrand = bindAttributeRow(rowDetailBrand, tvDetailBrand, post.getBrand());
        boolean hasMarks = bindAttributeRow(rowDetailMarks, tvDetailMarks, post.getDistinctiveMarks());
        boolean hasDate  = bindAttributeRow(rowDetailLostFoundDate, tvDetailLostFoundDate,
                formatLostFoundDate(post.getLostFoundDate()));

        boolean anyPresent = hasColor || hasBrand || hasMarks || hasDate;
        cardDetailAttributes.setVisibility(anyPresent ? View.VISIBLE : View.GONE);
    }

    /** Sets a row's value and visibility; returns true if the value is present. */
    private boolean bindAttributeRow(View row, TextView valueView, String value) {
        boolean present = value != null && !value.trim().isEmpty();
        if (present) {
            valueView.setText(value.trim());
            row.setVisibility(View.VISIBLE);
        } else {
            row.setVisibility(View.GONE);
        }
        return present;
    }

    /** Formats an ISO/date string to dd/MM/yyyy when possible; otherwise returns it as-is. */
    private String formatLostFoundDate(String raw) {
        if (raw == null || raw.trim().isEmpty()) return null;
        try {
            Instant instant = Instant.parse(raw.trim());
            return DateTimeFormatter.ofPattern("dd/MM/yyyy")
                    .withZone(ZoneId.systemDefault())
                    .format(instant);
        } catch (Exception e) {
            // Already a plain date like "2026-03-25" or free text — show first token.
            return raw.trim().split("T")[0];
        }
    }

    /**
     * Shows the "Tạo Claim" button only when the post is APPROVED AND it does not
     * belong to the current user (you cannot claim your own post).
     *
     * <p>Ownership compares the post's {@code created_by_user_id} against the
     * backend user id from {@link SessionManager}. When that id is unknown (the
     * backend login/token-exchange is not yet wired), we cannot prove ownership,
     * so we fall back to showing the button on APPROVED posts — the backend still
     * enforces all claim rules on submit.</p>
     */
    private void evaluateClaimButton(Post post, String status) {
        boolean isApproved = "APPROVED".equals(status);

        String currentUserId = SessionManager.getUserId(this);
        boolean isOwner = currentUserId != null
                && currentUserId.equals(post.getAuthorId());

        boolean canClaim = isApproved && !isOwner;
        btnClaimAction.setVisibility(canClaim ? View.VISIBLE : View.GONE);

        if (canClaim) {
            final String postId = post.getId();
            btnClaimAction.setOnClickListener(v -> {
                // Screen 15 (Create Claim) — implemented in Phase 2.
                Toast.makeText(this, R.string.detail_claim_phase2, Toast.LENGTH_SHORT).show();
                // TODO(Phase 2): startActivity to CreateClaimActivity with postId.
            });
        }
    }
}
