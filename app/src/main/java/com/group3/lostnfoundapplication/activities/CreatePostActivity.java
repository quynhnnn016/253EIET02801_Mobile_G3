package com.group3.lostnfoundapplication.activities;

import android.app.DatePickerDialog;
import android.net.Uri;
import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.PickVisualMediaRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.group3.lostnfoundapplication.R;
import com.group3.lostnfoundapplication.models.Post;
import com.group3.lostnfoundapplication.network.ApiClient;
import com.group3.lostnfoundapplication.network.ApiResponse;
import com.group3.lostnfoundapplication.utils.SessionManager;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.HashMap;
import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class CreatePostActivity extends AppCompatActivity {

    private RadioGroup rgPostType;
    private TextInputEditText etTitle, etDescription, etLocation, etColor, etBrand, etDistinctiveMarks, etDate;
    private AutoCompleteTextView actvCategory;
    private MaterialButton btnSelectImages, btnSubmit;
    private LinearLayout llImageContainer;
    private android.widget.TextView tvImageCount;

    private final List<Uri> selectedImageUris = new ArrayList<>();

    private ActivityResultLauncher<PickVisualMediaRequest> pickMultipleMedia;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_create_post);

        initViews();
        setupPickers();
        setupImagePicker();
        updateImageUI(); // initialize the "Selected: 0/5" counter

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        btnSubmit.setOnClickListener(v -> validateAndSubmit());
    }

    private void initViews() {
        rgPostType           = findViewById(R.id.rgPostType);
        etTitle              = findViewById(R.id.etTitle);
        actvCategory         = findViewById(R.id.actvCategory);
        etDescription        = findViewById(R.id.etDescription);
        etLocation           = findViewById(R.id.etLocation);
        etColor              = findViewById(R.id.etColor);
        etBrand              = findViewById(R.id.etBrand);
        etDistinctiveMarks   = findViewById(R.id.etDistinctiveMarks);
        etDate               = findViewById(R.id.etDate);
        btnSelectImages      = findViewById(R.id.btnSelectImages);
        btnSubmit            = findViewById(R.id.btnSubmit);
        llImageContainer     = findViewById(R.id.llImageContainer);
        tvImageCount         = findViewById(R.id.tvImageCount);

        String[] categories = {"electronics", "clothing", "documents", "keys", "pets", "wallets", "others"};
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this,
                android.R.layout.simple_dropdown_item_1line, categories);
        actvCategory.setAdapter(adapter);
    }

    private void setupPickers() {
        etDate.setOnClickListener(v -> {
            Calendar c = Calendar.getInstance();
            DatePickerDialog dp = new DatePickerDialog(this, (view, year, month, day) -> {
                etDate.setText(String.format("%04d-%02d-%02d", year, month + 1, day));
            }, c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH));
            dp.getDatePicker().setMaxDate(System.currentTimeMillis());
            dp.show();
        });
    }

    private void setupImagePicker() {
        pickMultipleMedia = registerForActivityResult(
                new ActivityResultContracts.PickMultipleVisualMedia(5), uris -> {
                    if (!uris.isEmpty()) {
                        selectedImageUris.clear();
                        selectedImageUris.addAll(uris);
                        updateImageUI();
                    }
                });

        btnSelectImages.setOnClickListener(v ->
                pickMultipleMedia.launch(new PickVisualMediaRequest.Builder()
                        .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE)
                        .build()));
    }

    private void updateImageUI() {
        llImageContainer.removeAllViews();
        for (Uri uri : selectedImageUris) {
            ImageView iv = new ImageView(this);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(250, 250);
            lp.setMargins(0, 0, 16, 0);
            iv.setLayoutParams(lp);
            iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
            iv.setImageURI(uri);
            llImageContainer.addView(iv);
        }
        tvImageCount.setText(getString(R.string.create_image_count, selectedImageUris.size()));
    }

    private void validateAndSubmit() {
        String title = etTitle.getText() != null ? etTitle.getText().toString().trim() : "";
        int selectedTypeId = rgPostType.getCheckedRadioButtonId();

        if (title.isEmpty()) {
            etTitle.setError(getString(R.string.create_error_title_required));
            return;
        }
        if (selectedTypeId == -1) {
            Toast.makeText(this, R.string.create_error_select_type, Toast.LENGTH_SHORT).show();
            return;
        }

        String authToken = SessionManager.getAuthToken(this);
        if (authToken == null || authToken.isEmpty()) {
            Toast.makeText(this, "Bạn chưa đăng nhập. Vui lòng đăng nhập lại!", Toast.LENGTH_LONG).show();
            return;
        }

        btnSubmit.setEnabled(false);
        btnSubmit.setText("Đang xử lý...");
        submitPost();
    }

    private void submitPost() {
        Post post = new Post();
        post.setTitle(etTitle.getText().toString().trim());
        post.setDescription(etDescription.getText() != null ? etDescription.getText().toString().trim() : "");
        post.setCategory(actvCategory.getText().toString().trim());
        post.setLocationAddress(etLocation.getText() != null ? etLocation.getText().toString().trim() : "");
        post.setColor(etColor.getText() != null ? etColor.getText().toString().trim() : "");
        post.setBrand(etBrand.getText() != null ? etBrand.getText().toString().trim() : "");
        post.setDistinctiveMarks(etDistinctiveMarks.getText() != null ? etDistinctiveMarks.getText().toString().trim() : "");
        post.setLostFoundDate(etDate.getText() != null ? etDate.getText().toString().trim() : "");
        post.setImageUrls(new ArrayList<>());
        post.setStatus("PENDING_APPROVAL");

        RadioButton rbSelected = findViewById(rgPostType.getCheckedRadioButtonId());
        post.setType(rbSelected.getText().toString().contains("LOST") ? "LOST" : "FOUND");

        ApiClient.getService().createPost(post).enqueue(new Callback<ApiResponse<Post>>() {
            @Override
            public void onResponse(Call<ApiResponse<Post>> call, Response<ApiResponse<Post>> response) {
                if (response.isSuccessful()) {
                    Toast.makeText(CreatePostActivity.this,
                            "Bài đăng đã được gửi, đang chờ duyệt", Toast.LENGTH_LONG).show();
                    finish();
                } else {
                    handleError();
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<Post>> call, Throwable t) {
                handleError();
            }
        });
    }

    private void handleError() {
        btnSubmit.setEnabled(true);
        btnSubmit.setText(R.string.create_submit);
        Toast.makeText(this, R.string.create_error_generic, Toast.LENGTH_SHORT).show();
    }
}
