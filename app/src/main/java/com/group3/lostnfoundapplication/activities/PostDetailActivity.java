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

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.resource.bitmap.CenterCrop;
import com.bumptech.glide.load.resource.bitmap.RoundedCorners;
import com.google.android.material.button.MaterialButton;
import com.group3.lostnfoundapplication.R;
import com.group3.lostnfoundapplication.models.Post;
import com.group3.lostnfoundapplication.network.ApiClient;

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
    private ImageView ivDetailImage;
    private TextView tvDetailTypeBadge, tvDetailStatusBadge;
    private TextView tvDetailTitle, tvDetailCategory, tvDetailTime;
    private TextView tvDetailDescription, tvDetailAddress, tvDetailAuthorName;
    private MaterialButton btnCallContact, btnClaimAction;
    private ImageView btnToolbarBack;

    private String phoneNumber = null;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_post_detail);

        bindViews();
        setupClickListeners();

        // Retrieve postId passed during navigation
        String postId = getIntent().getStringExtra(EXTRA_POST_ID);
        if (postId != null && !postId.isEmpty()) {
            loadPostDetails(postId);
        } else {
            Toast.makeText(this, "Không tìm thấy ID bài đăng", Toast.LENGTH_SHORT).show();
            finish();
        }
    }

    private void bindViews() {
        progressBar          = findViewById(R.id.progressBar);
        ivDetailImage        = findViewById(R.id.ivDetailImage);
        tvDetailTypeBadge    = findViewById(R.id.tvDetailTypeBadge);
        tvDetailStatusBadge  = findViewById(R.id.tvDetailStatusBadge);
        tvDetailTitle        = findViewById(R.id.tvDetailTitle);
        tvDetailCategory     = findViewById(R.id.tvDetailCategory);
        tvDetailTime         = findViewById(R.id.tvDetailTime);
        tvDetailDescription  = findViewById(R.id.tvDetailDescription);
        tvDetailAddress      = findViewById(R.id.tvDetailAddress);
        tvDetailAuthorName   = findViewById(R.id.tvDetailAuthorName);
        btnCallContact       = findViewById(R.id.btnCallContact);
        btnClaimAction       = findViewById(R.id.btnClaimAction);
        btnToolbarBack       = findViewById(R.id.btnToolbarBack);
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
                Toast.makeText(this, "Người đăng không để lại số điện thoại hoặc tin ẩn danh.", Toast.LENGTH_LONG).show();
            }
        });

        // Claim Button click
        btnClaimAction.setOnClickListener(v -> {
            Toast.makeText(this, "Gửi yêu cầu xác minh / nhận lại thành công! Quản trị viên đang xem xét.", Toast.LENGTH_LONG).show();
        });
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
                    Toast.makeText(PostDetailActivity.this, "Không thể tải chi tiết. Code: " + response.code(), Toast.LENGTH_SHORT).show();
                    finish();
                }
            }

            @Override
            public void onFailure(@NonNull Call<Post> call, @NonNull Throwable t) {
                progressBar.setVisibility(View.GONE);
                Toast.makeText(PostDetailActivity.this, "Lỗi kết nối mạng: " + t.getMessage(), Toast.LENGTH_LONG).show();
                finish();
            }
        });
    }

    private void bindPostData(Post post) {
        // Title & Description
        tvDetailTitle.setText(post.getTitle());
        tvDetailDescription.setText(post.getDescription());

        // Category Translation
        tvDetailCategory.setText(String.format("Danh mục: %s", getCategoryDisplayName(post.getCategory())));

        // Time Creation Relative
        tvDetailTime.setText(String.format("Đăng lúc: %s", getRelativeTime(post.getCreatedAt())));

        // Location Address
        if (post.getLocation() != null && post.getLocation().getAddress() != null) {
            tvDetailAddress.setText(post.getLocation().getAddress());
        } else {
            tvDetailAddress.setText("Địa chỉ không xác định");
        }

        // Author Name & Phone Setup
        if (post.getAuthor() != null) {
            tvDetailAuthorName.setText(post.getAuthor().getDisplayName());
            phoneNumber = post.getAuthor().getPhone();
        } else if (post.getAuthorId() != null && post.getAuthorId().length() > 5) {
            tvDetailAuthorName.setText(String.format("User_%s", post.getAuthorId().substring(0, 5)));
        } else {
            tvDetailAuthorName.setText("Người dùng ẩn danh");
        }

        // Load Main Photo (Glide)
        String imageUrl = null;
        if (post.getImageUrls() != null && !post.getImageUrls().isEmpty()) {
            imageUrl = post.getImageUrls().get(0);
        }

        Glide.with(this)
                .load(imageUrl)
                .transform(new CenterCrop(), new RoundedCorners(24))
                .placeholder(android.R.drawable.ic_menu_gallery)
                .error(android.R.drawable.stat_notify_error)
                .into(ivDetailImage);

        // Type Badge Setup (LOST: Red, FOUND: Green)
        String type = post.getType() != null ? post.getType().toLowerCase().trim() : "";
        if ("lost".equals(type)) {
            tvDetailTypeBadge.setText("LOST");
            tvDetailTypeBadge.setBackgroundTintList(ColorStateList.valueOf(Color.parseColor("#E53935"))); // Vibrant Red
        } else if ("found".equals(type)) {
            tvDetailTypeBadge.setText("FOUND");
            tvDetailTypeBadge.setBackgroundTintList(ColorStateList.valueOf(Color.parseColor("#4CAF50"))); // Emerald Green
        } else {
            tvDetailTypeBadge.setText(type.toUpperCase());
            tvDetailTypeBadge.setBackgroundTintList(ColorStateList.valueOf(Color.parseColor("#757575"))); // Default Grey
        }

        // Status Badge Setup (Open: Orange, Matched: Cyan, Claimed: Purple, Closed: Grey)
        String status = post.getStatus() != null ? post.getStatus().toLowerCase().trim() : "";
        tvDetailStatusBadge.setText(status.toUpperCase());
        switch (status) {
            case "open":
                tvDetailStatusBadge.setBackgroundTintList(ColorStateList.valueOf(Color.parseColor("#FF9800"))); // Orange-Yellow
                break;
            case "matched":
                tvDetailStatusBadge.setBackgroundTintList(ColorStateList.valueOf(Color.parseColor("#00ACC1"))); // Teal-Cyan
                break;
            case "claimed":
                tvDetailStatusBadge.setBackgroundTintList(ColorStateList.valueOf(Color.parseColor("#8E24AA"))); // Violet-Purple
                break;
            case "closed":
            default:
                tvDetailStatusBadge.setBackgroundTintList(ColorStateList.valueOf(Color.parseColor("#757575"))); // Cool Gray
                break;
        }
    }

    private String getCategoryDisplayName(String category) {
        if (category == null) return "Khác";
        switch (category.toLowerCase().trim()) {
            case "electronics": return "Thiết bị Điện tử";
            case "clothing": return "Quần áo & Phụ kiện";
            case "documents": return "Giấy tờ tùy thân";
            case "keys": return "Chìa khóa";
            case "pets": return "Thú cưng";
            case "wallets": return "Ví & Bóp tiền";
            default:
                return category.substring(0, 1).toUpperCase() + category.substring(1);
        }
    }

    private String getRelativeTime(String isoString) {
        if (isoString == null || isoString.isEmpty()) return "vài giây trước";
        try {
            Instant instant = Instant.parse(isoString);
            long timeMs = instant.toEpochMilli();
            long now = System.currentTimeMillis();
            long diff = now - timeMs;

            if (diff < 0) diff = 0;

            long diffMinutes = diff / (60 * 1000);
            long diffHours = diff / (60 * 60 * 1000);
            long diffDays = diff / (24 * 60 * 60 * 1000);

            if (diffMinutes < 1) {
                return "Vừa xong";
            } else if (diffMinutes < 60) {
                return diffMinutes + " phút trước";
            } else if (diffHours < 24) {
                return diffHours + " giờ trước";
            } else if (diffDays < 7) {
                return diffDays + " ngày trước";
            } else {
                DateTimeFormatter formatter = DateTimeFormatter
                        .ofPattern("dd/MM/yyyy")
                        .withZone(ZoneId.systemDefault());
                return formatter.format(instant);
            }
        } catch (Exception e) {
            try {
                return isoString.split("T")[0];
            } catch (Exception ex) {
                return "vài ngày trước";
            }
        }
    }
}
