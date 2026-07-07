package com.group3.lostnfoundapplication.activities;

import android.app.DatePickerDialog;
import android.net.Uri;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.PickVisualMediaRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

import com.bumptech.glide.Glide;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.group3.lostnfoundapplication.R;
import com.group3.lostnfoundapplication.models.Post;
import com.group3.lostnfoundapplication.models.UploadResponse;
import com.group3.lostnfoundapplication.network.ApiClient;
import com.group3.lostnfoundapplication.utils.SessionManager;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

import okhttp3.MediaType;
import okhttp3.MultipartBody;
import okhttp3.RequestBody;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class EditPostActivity extends AppCompatActivity {

    private static final String TAG = "EDIT_POST";
    public static final String EXTRA_POST_ID = "com.group3.lostnfoundapplication.EXTRA_POST_ID";

    private String postId;
    private Post currentPost;

    private RadioGroup rgPostType;
    private RadioButton rbLost, rbFound;
    private TextInputEditText etTitle, etDescription, etColor, etBrand, etDistinctiveMarks, etDate;
    private AutoCompleteTextView actvCategory, actvLocation;
    private MaterialButton btnSelectImages, btnSubmit;
    private LinearLayout llImageContainer;
    private TextView tvImageCount, tvRejectReason;

    private final List<Uri> selectedImageUris = new ArrayList<>();
    private final List<String> uploadedImageUrls = new ArrayList<>();
    private List<String> existingImageUrls = new ArrayList<>();

    private ActivityResultLauncher<PickVisualMediaRequest> pickMultipleMedia;

    // Canonical backend category values (must match the web/backend vocabulary and
    // R.array.category_items). Sent verbatim as the post's "category" field.
    private final String[] CATEGORY_KEYS = {"Thiết bị điện tử", "Ví tiền", "Giấy tờ", "Chìa khóa", "Túi xách & Hành lý", "Trang sức & Phụ kiện", "Thể thao & Ngoài trời", "Khác"};
    private String[] categoryLabels;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_create_post); // Reuse CreatePost layout

        postId = getIntent().getStringExtra(EXTRA_POST_ID);
        if (postId == null || postId.isEmpty()) {
            Toast.makeText(this, R.string.edit_not_found, Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        initViews();
        setupPickers();
        setupImagePicker();

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        btnSubmit.setOnClickListener(v -> validateAndSubmit());

        try {
            // Update title to "Chỉnh sửa bài đăng" programmatically since it has no ID
            View backBtn = findViewById(R.id.btnBack);
            if (backBtn != null && backBtn.getParent() instanceof LinearLayout) {
                LinearLayout parent = (LinearLayout) backBtn.getParent();
                if (parent.getChildCount() > 1 && parent.getChildAt(1) instanceof TextView) {
                    ((TextView) parent.getChildAt(1)).setText(R.string.edit_title);
                }
            }
        } catch (Exception e) {
            Log.e(TAG, "Could not change title text", e);
        }

        loadPostData();
    }

    private void initViews() {
        tvRejectReason = findViewById(R.id.tvRejectReason);
        rgPostType = findViewById(R.id.rgPostType);
        rbLost = findViewById(R.id.rbLost);
        rbFound = findViewById(R.id.rbFound);
        etTitle = findViewById(R.id.etTitle);
        actvCategory = findViewById(R.id.actvCategory);
        etDescription = findViewById(R.id.etDescription);
        actvLocation = findViewById(R.id.actvLocation);
        etColor = findViewById(R.id.etColor);
        etBrand = findViewById(R.id.etBrand);
        etDistinctiveMarks = findViewById(R.id.etDistinctiveMarks);
        etDate = findViewById(R.id.etDate);
        btnSelectImages = findViewById(R.id.btnSelectImages);
        btnSubmit = findViewById(R.id.btnSubmit);
        btnSubmit.setText(R.string.edit_submit);
        llImageContainer = findViewById(R.id.llImageContainer);
        tvImageCount = findViewById(R.id.tvImageCount);

        // Setup Categories
        categoryLabels = new String[CATEGORY_KEYS.length];
        for (int i = 0; i < CATEGORY_KEYS.length; i++) {
            categoryLabels[i] = com.group3.lostnfoundapplication.utils.PostUiHelper.categoryDisplayName(this, CATEGORY_KEYS[i]);
        }
        ArrayAdapter<String> catAdapter = new ArrayAdapter<>(this, android.R.layout.simple_dropdown_item_1line, categoryLabels);
        actvCategory.setAdapter(catAdapter);

        // Setup Location dropdown (same list as CreatePost, user can also type custom address)
        String[] locations = getResources().getStringArray(R.array.location_options);
        ArrayAdapter<String> locAdapter = new ArrayAdapter<>(this, android.R.layout.simple_dropdown_item_1line, locations);
        actvLocation.setAdapter(locAdapter);
        actvLocation.setThreshold(1);
    }

    private void loadPostData() {
        btnSubmit.setEnabled(false); // disable until loaded
        ApiClient.getService().getPostById(postId).enqueue(new Callback<Post>() {
            @Override
            public void onResponse(Call<Post> call, Response<Post> response) {
                btnSubmit.setEnabled(true);
                if (response.isSuccessful() && response.body() != null) {
                    currentPost = response.body();
                    verifyStatusAndPopulate();
                } else {
                    Toast.makeText(EditPostActivity.this, R.string.edit_load_error, Toast.LENGTH_SHORT).show();
                    finish();
                }
            }

            @Override
            public void onFailure(Call<Post> call, Throwable t) {
                btnSubmit.setEnabled(true);
                Toast.makeText(EditPostActivity.this, R.string.edit_network_error, Toast.LENGTH_SHORT).show();
                finish();
            }
        });
    }

    private void verifyStatusAndPopulate() {
        String status = currentPost.getStatus() != null ? currentPost.getStatus() : "";
        if (!"NEEDS_UPDATE".equals(status) && !"PENDING_SYSTEM".equals(status) && !"APPROVED".equals(status)) {
            Toast.makeText(this, R.string.edit_not_editable, Toast.LENGTH_LONG).show();
            finish();
            return;
        }

        if ("NEEDS_UPDATE".equals(status) && currentPost.getRejectReason() != null && !currentPost.getRejectReason().isEmpty()) {
            tvRejectReason.setVisibility(View.VISIBLE);
            tvRejectReason.setText(getString(R.string.edit_reject_reason, currentPost.getRejectReason()));
        }

        // Pre-fill data
        etTitle.setText(currentPost.getTitle());
        etDescription.setText(currentPost.getDescription());
        actvCategory.setText(com.group3.lostnfoundapplication.utils.PostUiHelper.categoryDisplayName(this, currentPost.getCategory()), false);
        actvLocation.setText(currentPost.getLocationAddress());
        etColor.setText(currentPost.getColor());
        etBrand.setText(currentPost.getBrand());
        etDistinctiveMarks.setText(currentPost.getDistinctiveMarks());
        
        String formattedDate = currentPost.getLostFoundDate();
        if (formattedDate != null && formattedDate.contains("T")) {
            formattedDate = formattedDate.split("T")[0];
        }
        etDate.setText(formattedDate);

        if ("LOST".equalsIgnoreCase(currentPost.getType())) {
            rbLost.setChecked(true);
        } else if ("FOUND".equalsIgnoreCase(currentPost.getType())) {
            rbFound.setChecked(true);
        }

        // Images
        if (currentPost.getImageUrls() != null) {
            existingImageUrls.addAll(currentPost.getImageUrls());
            updateImageUIWithExisting();
        }
    }

    private void updateImageUIWithExisting() {
        llImageContainer.removeAllViews();
        for (String url : existingImageUrls) {
            ImageView imageView = new ImageView(this);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(250, 250);
            lp.setMargins(0, 0, 16, 0);
            imageView.setLayoutParams(lp);
            imageView.setScaleType(ImageView.ScaleType.CENTER_CROP);
            Glide.with(this).load(url).into(imageView);
            llImageContainer.addView(imageView);
        }
        tvImageCount.setText(getString(R.string.edit_current_images, existingImageUrls.size()));
    }

    private void setupPickers() {
        etDate.setOnClickListener(v -> {
            Calendar c = Calendar.getInstance();
            DatePickerDialog datePicker = new DatePickerDialog(this, (view, year, month, dayOfMonth) -> {
                String date = String.format("%04d-%02d-%02d", year, month + 1, dayOfMonth);
                etDate.setText(date);
            }, c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH));
            
            datePicker.getDatePicker().setMaxDate(System.currentTimeMillis());
            datePicker.show();
        });
    }

    private void setupImagePicker() {
        pickMultipleMedia = registerForActivityResult(new ActivityResultContracts.PickMultipleVisualMedia(5), uris -> {
            if (!uris.isEmpty()) {
                selectedImageUris.clear();
                selectedImageUris.addAll(uris);
                existingImageUrls.clear(); // If they pick new images, we clear existing
                updateImageUI();
            }
        });

        btnSelectImages.setOnClickListener(v -> pickMultipleMedia.launch(new PickVisualMediaRequest.Builder()
                .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE)
                .build()));
    }

    private void updateImageUI() {
        llImageContainer.removeAllViews();
        for (Uri uri : selectedImageUris) {
            ImageView imageView = new ImageView(this);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(250, 250);
            lp.setMargins(0, 0, 16, 0);
            imageView.setLayoutParams(lp);
            imageView.setScaleType(ImageView.ScaleType.CENTER_CROP);
            imageView.setImageURI(uri);
            llImageContainer.addView(imageView);
        }
        tvImageCount.setText(getString(R.string.create_image_count, selectedImageUris.size()));
    }

    private void validateAndSubmit() {
        String title = etTitle.getText().toString().trim();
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
            Toast.makeText(this, R.string.edit_need_login, Toast.LENGTH_LONG).show();
            return;
        }

        btnSubmit.setEnabled(false);
        btnSubmit.setText(R.string.edit_submitting);

        if (selectedImageUris.isEmpty() && !existingImageUrls.isEmpty()) {
            // Keep existing images
            uploadedImageUrls.clear();
            uploadedImageUrls.addAll(existingImageUrls);
            submitPost();
        } else if (!selectedImageUris.isEmpty()) {
            // Upload new images to Cloudinary (via the backend), then submit.
            uploadImagesToCloudinary();
        } else {
            // No images at all (is that allowed? CreatePost allows it if empty)
            uploadedImageUrls.clear();
            submitPost();
        }
    }

    /**
     * Uploads each newly-picked image to Cloudinary through the backend's
     * {@code POST /items/upload-image} endpoint (NO Firebase). When every upload
     * has returned a URL, {@link #submitPost()} runs once with the collected URLs.
     */
    private void uploadImagesToCloudinary() {
        uploadedImageUrls.clear();
        final int total = selectedImageUris.size();
        final AtomicInteger completed = new AtomicInteger(0);
        // One-shot guard so a single failure doesn't fire the error path repeatedly.
        final boolean[] aborted = {false};

        for (Uri uri : selectedImageUris) {
            MultipartBody.Part part;
            try {
                InputStream is = getContentResolver().openInputStream(uri);
                if (is == null) {
                    onImageUploadFailed(aborted);
                    return;
                }
                byte[] bytes = is.readAllBytes();
                is.close();

                String mimeType = getContentResolver().getType(uri);
                if (mimeType == null) mimeType = "image/jpeg";

                RequestBody reqBody = RequestBody.create(MediaType.parse(mimeType), bytes);
                part = MultipartBody.Part.createFormData(
                        "file", UUID.randomUUID().toString() + ".jpg", reqBody);
            } catch (Exception e) {
                Log.e(TAG, "Failed to read image for upload: " + e.getMessage(), e);
                onImageUploadFailed(aborted);
                return;
            }

            ApiClient.getService().uploadImage(part).enqueue(new Callback<UploadResponse>() {
                @Override
                public void onResponse(Call<UploadResponse> call, Response<UploadResponse> response) {
                    if (aborted[0]) return;
                    if (response.isSuccessful() && response.body() != null
                            && response.body().getUrl() != null) {
                        uploadedImageUrls.add(response.body().getUrl());
                        if (completed.incrementAndGet() == total) {
                            submitPost();
                        }
                    } else {
                        Log.e(TAG, "Image upload failed, code: " + response.code());
                        onImageUploadFailed(aborted);
                    }
                }

                @Override
                public void onFailure(Call<UploadResponse> call, Throwable t) {
                    Log.e(TAG, "Image upload network error", t);
                    onImageUploadFailed(aborted);
                }
            });
        }
    }

    /** Resets the submit button and shows the upload error once. */
    private void onImageUploadFailed(boolean[] aborted) {
        if (aborted[0]) return;
        aborted[0] = true;
        btnSubmit.setEnabled(true);
        btnSubmit.setText(R.string.edit_submit);
        Toast.makeText(this, R.string.create_upload_failed, Toast.LENGTH_SHORT).show();
    }

    private void submitPost() {
        Map<String, Object> updates = new HashMap<>();
        updates.put("title", etTitle.getText().toString().trim());
        updates.put("description", etDescription.getText().toString().trim());
        
        String selectedLabel = actvCategory.getText().toString().trim();
        String selectedKey = "Khác"; // canonical fallback if no label matches
        if (categoryLabels != null) {
            for (int i = 0; i < categoryLabels.length; i++) {
                if (categoryLabels[i].equals(selectedLabel)) {
                    selectedKey = CATEGORY_KEYS[i];
                    break;
                }
            }
        }
        updates.put("category", selectedKey);
        
        // Backend UpdatePostDto expects a flat location_text string, NOT a GeoJSON object
        updates.put("location_text", actvLocation.getText().toString().trim());

        // Backend UpdatePostDto expects flat metadata fields
        updates.put("color", etColor.getText().toString().trim());
        updates.put("brand", etBrand.getText().toString().trim());
        updates.put("distinctive_marks", etDistinctiveMarks.getText().toString().trim());
        updates.put("lost_found_date", etDate.getText().toString().trim());
        
        updates.put("images", uploadedImageUrls);

        // Post type — determined by RadioButton ID, not displayed text (locale-safe)
        RadioButton rbSelected = findViewById(rgPostType.getCheckedRadioButtonId());
        String type = rbSelected.getId() == R.id.rbLost ? "LOST" : "FOUND";
        updates.put("type", type);

        ApiClient.getService().updatePost(postId, updates).enqueue(new Callback<Post>() {
            @Override
            public void onResponse(Call<Post> call, Response<Post> response) {
                if (response.isSuccessful()) {
                    Toast.makeText(EditPostActivity.this, R.string.edit_update_success, Toast.LENGTH_LONG).show();
                    finish(); // Navigate back to Detail
                } else {
                    handleError();
                }
            }

            @Override
            public void onFailure(Call<Post> call, Throwable t) {
                handleError();
            }
        });
    }

    private void handleError() {
        btnSubmit.setEnabled(true);
        btnSubmit.setText(R.string.edit_submit);
        Toast.makeText(this, R.string.edit_update_error, Toast.LENGTH_SHORT).show();
    }
}
