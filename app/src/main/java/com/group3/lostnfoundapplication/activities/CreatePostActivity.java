package com.group3.lostnfoundapplication.activities;

import android.app.DatePickerDialog;
import android.net.Uri;
import android.os.Bundle;
import android.util.Log;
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
import com.group3.lostnfoundapplication.models.UploadResponse;
import com.group3.lostnfoundapplication.network.ApiClient;
import com.group3.lostnfoundapplication.utils.SessionManager;

import java.io.InputStream;
import java.util.ArrayList;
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

public class CreatePostActivity extends AppCompatActivity {

    private static final String TAG = "CREATE_POST";

    private RadioGroup rgPostType;
    private TextInputEditText etTitle, etDescription, etColor, etBrand, etDistinctiveMarks, etDate;
    private AutoCompleteTextView actvCategory, actvLocation;
    private MaterialButton btnSelectImages, btnSubmit;
    private LinearLayout llImageContainer;
    private android.widget.TextView tvImageCount;

    private final List<Uri> selectedImageUris = new ArrayList<>();
    private final List<String> uploadedImageUrls = new ArrayList<>();

    private ActivityResultLauncher<PickVisualMediaRequest> pickMultipleMedia;

    // Canonical backend category values (must match the web/backend vocabulary and
    // R.array.category_items). Sent verbatim as the post's "category" field.
    private final String[] CATEGORY_KEYS = {"Thiết bị điện tử", "Ví tiền", "Giấy tờ", "Chìa khóa", "Túi xách & Hành lý", "Trang sức & Phụ kiện", "Thể thao & Ngoài trời", "Khác"};
    private String[] categoryLabels;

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
        actvLocation         = findViewById(R.id.actvLocation);
        etColor              = findViewById(R.id.etColor);
        etBrand              = findViewById(R.id.etBrand);
        etDistinctiveMarks   = findViewById(R.id.etDistinctiveMarks);
        etDate               = findViewById(R.id.etDate);
        btnSelectImages      = findViewById(R.id.btnSelectImages);
        btnSubmit            = findViewById(R.id.btnSubmit);
        llImageContainer     = findViewById(R.id.llImageContainer);
        tvImageCount         = findViewById(R.id.tvImageCount);

        categoryLabels = new String[CATEGORY_KEYS.length];
        for (int i = 0; i < CATEGORY_KEYS.length; i++) {
            categoryLabels[i] = com.group3.lostnfoundapplication.utils.PostUiHelper.categoryDisplayName(this, CATEGORY_KEYS[i]);
        }
        ArrayAdapter<String> catAdapter = new ArrayAdapter<>(this,
                android.R.layout.simple_dropdown_item_1line, categoryLabels);
        actvCategory.setAdapter(catAdapter);

        // Location dropdown — preloaded from arrays.xml, but user can also type a custom address.
        String[] locations = getResources().getStringArray(R.array.location_options);
        ArrayAdapter<String> locAdapter = new ArrayAdapter<>(this,
                android.R.layout.simple_dropdown_item_1line, locations);
        actvLocation.setAdapter(locAdapter);
        actvLocation.setThreshold(1); // show suggestions after 1 character typed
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
            Toast.makeText(this, R.string.error_not_logged_in, Toast.LENGTH_LONG).show();
            return;
        }

        btnSubmit.setEnabled(false);
        btnSubmit.setText(R.string.create_submitting);

        if (!selectedImageUris.isEmpty()) {
            // Upload images to Cloudinary via backend first, then submit post
            uploadImagesToCloudinary();
        } else {
            // No images selected — submit directly
            uploadedImageUrls.clear();
            submitPost();
        }
    }

    // -------------------------------------------------------------------------
    // Image Upload (uses POST /items/upload-image → Cloudinary)
    // -------------------------------------------------------------------------

    private void uploadImagesToCloudinary() {
        uploadedImageUrls.clear();
        final int total = selectedImageUris.size();
        final AtomicInteger completed = new AtomicInteger(0);
        final boolean[] aborted = {false};

        btnSubmit.setText(R.string.create_uploading_images);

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
                        synchronized (uploadedImageUrls) {
                            uploadedImageUrls.add(response.body().getUrl());
                        }
                        Log.d(TAG, "✅ Image uploaded: " + response.body().getUrl());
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

    private void onImageUploadFailed(boolean[] aborted) {
        if (aborted[0]) return;
        aborted[0] = true;
        runOnUiThread(() -> {
            btnSubmit.setEnabled(true);
            btnSubmit.setText(R.string.create_submit);
            Toast.makeText(this, R.string.create_error_generic, Toast.LENGTH_SHORT).show();
        });
    }

    // -------------------------------------------------------------------------
    // Submit Post — uses Map<String,Object> matching backend CreatePostDto
    // -------------------------------------------------------------------------

    private void submitPost() {
        runOnUiThread(() -> btnSubmit.setText(R.string.create_posting));

        // Build request body matching backend CreatePostDto exactly.
        // Backend expects flat fields: title, description, category, post_type,
        // location_text (converted to GeoJSON by server), color, brand,
        // distinctive_marks, lost_found_date, images.
        // Do NOT send nested location object or status.
        Map<String, Object> body = new HashMap<>();

        body.put("title", textOf(etTitle));
        body.put("description", textOf(etDescription));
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
        body.put("category", selectedKey);

        // Send location as flat string — backend converts to GeoJSON via location_text
        String location = actvLocation.getText().toString().trim();
        if (!location.isEmpty()) {
            body.put("location_text", location);
        }

        // Metadata fields — backend merges them into metadata object
        String color = textOf(etColor);
        if (!color.isEmpty()) body.put("color", color);

        String brand = textOf(etBrand);
        if (!brand.isEmpty()) body.put("brand", brand);

        String marks = textOf(etDistinctiveMarks);
        if (!marks.isEmpty()) body.put("distinctive_marks", marks);

        String date = textOf(etDate);
        if (!date.isEmpty()) body.put("lost_found_date", date);

        // Images from Cloudinary upload
        body.put("images", new ArrayList<>(uploadedImageUrls));

        // Post type — determined by RadioButton ID, not displayed text (locale-safe)
        RadioButton rbSelected = findViewById(rgPostType.getCheckedRadioButtonId());
        body.put("post_type", rbSelected.getId() == R.id.rbLost ? "LOST" : "FOUND");

        // Do NOT send status — backend auto-sets "PENDING_SYSTEM"

        Log.d(TAG, "📤 Submitting post: " + body);

        ApiClient.getService().createPost(body).enqueue(new Callback<Map<String, Object>>() {
            @Override
            public void onResponse(Call<Map<String, Object>> call, Response<Map<String, Object>> response) {
                if (response.isSuccessful()) {
                    Log.d(TAG, "✅ Post created successfully!");
                    Toast.makeText(CreatePostActivity.this,
                            "Bài đăng đã được gửi, đang chờ duyệt", Toast.LENGTH_LONG).show();
                    finish();
                } else {
                    try {
                        String errBody = response.errorBody() != null
                                ? response.errorBody().string() : "no body";
                        Log.e(TAG, "❌ Create post failed: " + response.code() + " — " + errBody);
                    } catch (Exception ignored) {}
                    handleError(response.code());
                }
            }

            @Override
            public void onFailure(Call<Map<String, Object>> call, Throwable t) {
                Log.e(TAG, "❌ Create post network error", t);
                handleError(-1);
            }
        });
    }

    private void handleError(int code) {
        btnSubmit.setEnabled(true);
        btnSubmit.setText(R.string.create_submit);
        String msg = code == 401
                ? "Phiên đăng nhập hết hạn. Vui lòng đăng nhập lại."
                : getString(R.string.create_error_generic);
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
    }

    /** Safely extracts trimmed text from a TextInputEditText. */
    private String textOf(TextInputEditText et) {
        return et.getText() != null ? et.getText().toString().trim() : "";
    }
}
