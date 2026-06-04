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
import com.group3.lostnfoundapplication.network.ApiClient;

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
            Toast.makeText(this, "Thiếu ID bài đăng", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        bindViews();

        pickMedia = registerForActivityResult(new ActivityResultContracts.PickVisualMedia(), uri -> {
            if (uri != null) {
                selectedImageUri = uri;
                ivProofPreview.setImageURI(uri);
                ivProofPreview.setVisibility(View.VISIBLE);
                tvImageStatus.setText("Đã chọn 1 ảnh");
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
        btnSubmitClaim.setText("Đang xử lý...");

        CreateClaimRequest request = new CreateClaimRequest(postId);
        String msg = etMessage.getText() != null ? etMessage.getText().toString().trim() : "";
        if (!msg.isEmpty()) request.setMessage(msg);
        String secret = etSecretInfo.getText() != null ? etSecretInfo.getText().toString().trim() : "";
        if (!secret.isEmpty()) request.setSecretInfo(secret);

        ApiClient.getService().createClaim(request).enqueue(new Callback<Claim>() {
            @Override
            public void onResponse(@NonNull Call<Claim> call, @NonNull Response<Claim> response) {
                if (response.isSuccessful() && response.body() != null) {
                    Toast.makeText(CreateClaimActivity.this, "Yêu cầu đã được gửi!", Toast.LENGTH_LONG).show();
                    setResult(RESULT_OK);
                    finish();
                } else {
                    resetBtn();
                    String err = response.code() == 403
                            ? "Bạn không có quyền gửi yêu cầu này"
                            : "Gửi thất bại (lỗi " + response.code() + ")";
                    Toast.makeText(CreateClaimActivity.this, err, Toast.LENGTH_LONG).show();
                }
            }

            @Override
            public void onFailure(@NonNull Call<Claim> call, @NonNull Throwable t) {
                Log.e(TAG, "Network error", t);
                resetBtn();
                Toast.makeText(CreateClaimActivity.this, "Lỗi kết nối mạng", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void resetBtn() {
        btnSubmitClaim.setEnabled(true);
        btnSubmitClaim.setText("Gửi yêu cầu nhận lại");
    }
}
