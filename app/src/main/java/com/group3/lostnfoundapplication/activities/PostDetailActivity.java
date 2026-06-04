package com.group3.lostnfoundapplication.activities;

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
import androidx.viewpager2.widget.ViewPager2;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.group3.lostnfoundapplication.R;
import com.group3.lostnfoundapplication.models.Claim;
import com.group3.lostnfoundapplication.models.CreateClaimRequest;
import com.group3.lostnfoundapplication.models.Post;
import com.group3.lostnfoundapplication.models.UploadResponse;
import com.group3.lostnfoundapplication.network.ApiClient;
import com.group3.lostnfoundapplication.utils.PostUiHelper;
import com.group3.lostnfoundapplication.utils.SessionManager;

import java.io.InputStream;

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

    // Activity views
    private ProgressBar progressBar;
    private ImageView ivDetailImage, btnToolbarBack;
    private TextView tvDetailTypeBadge, tvDetailStatusBadge;
    private TextView tvDetailTitle, tvDetailCategory, tvDetailTime;
    private TextView tvDetailDescription, tvDetailAddress, tvDetailAuthorName;
    private TextView tvPostInfoDate, tvClaimDescription;
    private LinearLayout layoutClaimSection;
    private MaterialButton btnClaimAction, btnCallContact;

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

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_post_detail);

        bindViews();

        currentPostId = getIntent().getStringExtra(EXTRA_POST_ID);
        if (currentPostId == null || currentPostId.isEmpty()) {
            Toast.makeText(this, "Không tìm thấy ID bài đăng", Toast.LENGTH_SHORT).show();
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
        progressBar         = findViewById(R.id.progressBar);
        ivDetailImage       = findViewById(R.id.ivDetailImage);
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
        btnToolbarBack      = findViewById(R.id.btnToolbarBack);

        btnToolbarBack.setOnClickListener(v -> finish());

        btnCallContact.setOnClickListener(v -> {
            if (phoneNumber != null && !phoneNumber.trim().isEmpty()) {
                Intent intent = new Intent(Intent.ACTION_DIAL);
                intent.setData(Uri.parse("tel:" + phoneNumber.trim()));
                startActivity(intent);
            } else {
                Toast.makeText(this, "Người đăng không để lại số điện thoại.", Toast.LENGTH_LONG).show();
            }
        });

        btnClaimAction.setOnClickListener(v -> {
            if (!claimSubmitted) showClaimDialog();
        });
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
                            "Không thể tải chi tiết. Code: " + response.code(), Toast.LENGTH_SHORT).show();
                    finish();
                }
            }

            @Override
            public void onFailure(@NonNull Call<Post> call, @NonNull Throwable t) {
                progressBar.setVisibility(View.GONE);
                Toast.makeText(PostDetailActivity.this,
                        "Lỗi kết nối mạng: " + t.getMessage(), Toast.LENGTH_LONG).show();
                finish();
            }
        });
    }

    private void bindPostData(Post post) {
        tvDetailTitle.setText(post.getTitle());
        tvDetailDescription.setText(post.getDescription());
        tvDetailCategory.setText("Danh mục: " + getCategoryDisplayName(post.getCategory()));
        tvDetailTime.setText("Đăng lúc: " + getRelativeTime(post.getCreatedAt()));

        if (post.getLocation() != null && post.getLocation().getAddress() != null) {
            tvDetailAddress.setText(post.getLocation().getAddress());
        } else {
            tvDetailAddress.setText(R.string.detail_address_unknown);
        }

        if (post.getAuthor() != null) {
            tvDetailAuthorName.setText(post.getAuthor().getDisplayName());
            phoneNumber = post.getAuthor().getPhone();
        } else if (post.getAuthorId() != null && post.getAuthorId().length() > 5) {
            tvDetailAuthorName.setText("User_" + post.getAuthorId().substring(0, 5));
        } else {
            tvDetailAuthorName.setText(R.string.detail_author_anonymous);
        }

        String author = post.getAuthor() != null ? post.getAuthor().getDisplayName() : "—";
        tvPostInfoDate.setText(
                "Date posted: " + formatDisplayDate(post.getCreatedAt()) + "\n" +
                "Updated: "     + formatDisplayDate(post.getUpdatedAt())  + "\n" +
                "Posted by: "   + author
        );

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

        String type = post.getType() != null ? post.getType().toLowerCase().trim() : "";
        if ("lost".equals(type)) {
            tvDetailTypeBadge.setText("LOST");
            tvDetailTypeBadge.setBackgroundTintList(ColorStateList.valueOf(Color.parseColor("#E53935")));
        } else if ("found".equals(type)) {
            tvDetailTypeBadge.setText("FOUND");
            tvDetailTypeBadge.setBackgroundTintList(ColorStateList.valueOf(Color.parseColor("#4CAF50")));
        } else {
            tvDetailTypeBadge.setText(type.toUpperCase());
            tvDetailTypeBadge.setBackgroundTintList(ColorStateList.valueOf(Color.parseColor("#757575")));
        }

        String status = post.getStatus() != null ? post.getStatus().toLowerCase().trim() : "";
        tvDetailStatusBadge.setText(status.toUpperCase());
        switch (status) {
            case "open":
                tvDetailStatusBadge.setBackgroundTintList(ColorStateList.valueOf(Color.parseColor("#FF9800")));
                break;
            case "matched":
                tvDetailStatusBadge.setBackgroundTintList(ColorStateList.valueOf(Color.parseColor("#00ACC1")));
                break;
            case "claimed":
                tvDetailStatusBadge.setBackgroundTintList(ColorStateList.valueOf(Color.parseColor("#8E24AA")));
                break;
            default:
                tvDetailStatusBadge.setBackgroundTintList(ColorStateList.valueOf(Color.parseColor("#757575")));
                break;
        }

        // Claim chỉ dành cho FOUND post (người mất đồ xác nhận đồ của mình)
        boolean isFoundPost = "found".equals(type);
        boolean isClosedStatus = "returned".equals(status) || "archived".equals(status)
                || "rejected".equals(status) || "cancelled".equals(status)
                || "closed".equals(status);
        boolean showClaim = isFoundPost && !isClosedStatus;
        layoutClaimSection.setVisibility(showClaim ? View.VISIBLE : View.GONE);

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
            btnSend.setText("Đang xử lý...");

            String msg    = etMessage.getText() != null ? etMessage.getText().toString().trim() : "";
            String secret = etSecretInfo.getText() != null ? etSecretInfo.getText().toString().trim() : "";

            if (selectedProofUri != null) {
                // Upload ảnh lên Cloudinary qua NestJS trước, rồi submit claim
                btnSend.setText("Đang upload ảnh...");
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
        btnSend.setText("Đang gửi...");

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
                    btnSend.setText("Send request");
                    try {
                        String errBody = response.errorBody() != null
                                ? response.errorBody().string() : "no body";
                        android.util.Log.e("CLAIM", "❌ " + response.code() + " — " + errBody);
                    } catch (Exception ignored) {}
                    String err;
                    switch (response.code()) {
                        case 400: err = "Yêu cầu không hợp lệ"; break;
                        case 403: err = "Bạn không có quyền gửi yêu cầu này"; break;
                        case 409: err = "Bạn đã gửi yêu cầu cho bài đăng này rồi"; break;
                        default:  err = "Gửi thất bại (lỗi " + response.code() + ")";
                    }
                    Toast.makeText(PostDetailActivity.this, err, Toast.LENGTH_LONG).show();
                }
            }

            @Override
            public void onFailure(@NonNull Call<Claim> call, @NonNull Throwable t) {
                btnSend.setEnabled(true);
                btnSend.setText("Send request");
                Toast.makeText(PostDetailActivity.this, "Lỗi kết nối mạng", Toast.LENGTH_SHORT).show();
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
        btnClaimAction.setText("VERIFICATION REQUEST SENT");
        btnClaimAction.setBackgroundTintList(ColorStateList.valueOf(Color.parseColor("#888888")));
        btnClaimAction.setEnabled(false);
        tvClaimDescription.setText("Your verification request has been sent. The poster will review and contact you.");
    }

    // -------------------------------------------------------------------------
    // Helpers
    // -------------------------------------------------------------------------

    private String getCategoryDisplayName(String category) {
        if (category == null) return "Khác";
        switch (category.toLowerCase().trim()) {
            case "electronics": return "Thiết bị Điện tử";
            case "clothing":    return "Quần áo & Phụ kiện";
            case "documents":   return "Giấy tờ tùy thân";
            case "keys":        return "Chìa khóa";
            case "pets":        return "Thú cưng";
            case "wallets":     return "Ví & Bóp tiền";
            default:
                return category.substring(0, 1).toUpperCase() + category.substring(1);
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

    private String getRelativeTime(String isoString) {
        if (isoString == null || isoString.isEmpty()) return "vài giây trước";
        try {
            Instant instant = Instant.parse(isoString);
            long diff  = System.currentTimeMillis() - instant.toEpochMilli();
            if (diff < 0) diff = 0;
            long mins  = diff / 60_000;
            long hours = diff / 3_600_000;
            long days  = diff / 86_400_000;
            if (mins  < 1)  return "Vừa xong";
            if (mins  < 60) return mins + " phút trước";
            if (hours < 24) return hours + " giờ trước";
            if (days  < 7)  return days + " ngày trước";
            return formatDisplayDate(isoString);
        } catch (Exception e) {
            try { return isoString.split("T")[0]; } catch (Exception ex) { return "vài ngày trước"; }
        }
    }
}
