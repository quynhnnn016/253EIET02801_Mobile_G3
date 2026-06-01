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
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;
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
import java.util.Map;
import java.util.UUID;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class CreatePostActivity extends AppCompatActivity {

    private static final String TAG = "CREATE_POST";
    
    private RadioGroup rgPostType;
    private TextInputEditText etTitle, etDescription, etLocation, etColor, etBrand, etDistinctiveMarks, etDate;
    private AutoCompleteTextView actvCategory;
    private MaterialButton btnSelectImages, btnSubmit;
    private LinearLayout llImageContainer;
    private android.widget.TextView tvImageCount;

    private final List<Uri> selectedImageUris = new ArrayList<>();
    private final List<String> uploadedImageUrls = new ArrayList<>();
    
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
        rgPostType = findViewById(R.id.rgPostType);
        etTitle = findViewById(R.id.etTitle);
        actvCategory = findViewById(R.id.actvCategory);
        etDescription = findViewById(R.id.etDescription);
        etLocation = findViewById(R.id.etLocation);
        etColor = findViewById(R.id.etColor);
        etBrand = findViewById(R.id.etBrand);
        etDistinctiveMarks = findViewById(R.id.etDistinctiveMarks);
        etDate = findViewById(R.id.etDate);
        btnSelectImages = findViewById(R.id.btnSelectImages);
        btnSubmit = findViewById(R.id.btnSubmit);
        llImageContainer = findViewById(R.id.llImageContainer);
        tvImageCount = findViewById(R.id.tvImageCount);

        // Setup Categories
        String[] categories = {"electronics", "clothing", "documents", "keys", "pets", "wallets", "others"};
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_dropdown_item_1line, categories);
        actvCategory.setAdapter(adapter);
    }

    private void setupPickers() {
        etDate.setOnClickListener(v -> {
            Calendar c = Calendar.getInstance();
            DatePickerDialog datePicker = new DatePickerDialog(this, (view, year, month, dayOfMonth) -> {
                String date = String.format("%04d-%02d-%02d", year, month + 1, dayOfMonth);
                etDate.setText(date);
            }, c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH));
            
            // Limit to past or present
            datePicker.getDatePicker().setMaxDate(System.currentTimeMillis());
            datePicker.show();
        });
    }

    private void setupImagePicker() {
        pickMultipleMedia = registerForActivityResult(new ActivityResultContracts.PickMultipleVisualMedia(5), uris -> {
            if (!uris.isEmpty()) {
                selectedImageUris.clear();
                selectedImageUris.addAll(uris);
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
            Toast.makeText(this, "Bạn chưa đăng nhập. Vui lòng đăng nhập lại!", Toast.LENGTH_LONG).show();
            return;
        }

        btnSubmit.setEnabled(false);
        btnSubmit.setText(R.string.create_submitting);

        if (selectedImageUris.isEmpty()) {
            submitPost();
        } else {
            uploadImagesToFirebase();
        }
    }

    /**
     * Firebase Storage upload flow:
     * 1. Iterate through selected local Uris.
     * 2. Upload each to 'post_images/' with a unique UUID.
     * 3. Collect download URLs.
     * 4. Once all are uploaded, proceed to build and send the API request.
     */
    private void uploadImagesToFirebase() {
        uploadedImageUrls.clear();
        FirebaseStorage storage = FirebaseStorage.getInstance();
        StorageReference storageRef = storage.getReference().child("post_images");

        for (Uri uri : selectedImageUris) {
            String fileName = UUID.randomUUID().toString();
            StorageReference fileRef = storageRef.child(fileName);

            fileRef.putFile(uri).addOnSuccessListener(taskSnapshot -> {
                fileRef.getDownloadUrl().addOnSuccessListener(downloadUri -> {
                    uploadedImageUrls.add(downloadUri.toString());
                    if (uploadedImageUrls.size() == selectedImageUris.size()) {
                        submitPost();
                    }
                });
            }).addOnFailureListener(e -> {
                Log.e(TAG, "Upload failed", e);
                btnSubmit.setEnabled(true);
                btnSubmit.setText(R.string.create_submit);
                Toast.makeText(this, R.string.create_upload_failed, Toast.LENGTH_SHORT).show();
            });
        }
    }

    /**
     * How to build request body:
     * We use the Post model, mapping form fields to Java fields.
     * The image URLs obtained from Firebase are added to the 'images' list.
     * Retrofit/Gson converts this object to a JSON payload matching NestJS expectation.
     */
    private void submitPost() {
        Post post = new Post();
        post.setTitle(etTitle.getText().toString().trim());
        post.setDescription(etDescription.getText().toString().trim());
        post.setCategory(actvCategory.getText().toString().trim());

        // Build a GeoJSON-compliant Location object.
        // MongoDB validator requires: {type: "Point", coordinates: [lng, lat], address: "..."}
        // We don't have GPS coordinates from the form, so default to [0, 0].
        Post.Location location = new Post.Location();
        location.setType("Point");
        location.setCoordinates(Arrays.asList(0.0, 0.0));
        location.setAddress(etLocation.getText().toString().trim());
        post.setLocation(location);

        Map<String, Object> metadata = new HashMap<>();
        metadata.put("color", etColor.getText().toString().trim());
        metadata.put("brand", etBrand.getText().toString().trim());
        metadata.put("distinctive_marks", etDistinctiveMarks.getText().toString().trim());
        metadata.put("lost_found_date", etDate.getText().toString().trim());
        post.setMetadata(metadata);
        
        post.setImageUrls(uploadedImageUrls);
        post.setStatus("PENDING_SYSTEM");

        RadioButton rbSelected = findViewById(rgPostType.getCheckedRadioButtonId());
        String type = rbSelected.getText().toString().contains("LOST") ? "LOST" : "FOUND";
        post.setType(type);

        ApiClient.getService().createPost(post).enqueue(new Callback<Post>() {
            @Override
            public void onResponse(Call<Post> call, Response<Post> response) {
                if (response.isSuccessful()) {
                    Toast.makeText(CreatePostActivity.this, R.string.create_success, Toast.LENGTH_LONG).show();
                    finish(); // Navigate back to Feed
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
        btnSubmit.setText(R.string.create_submit);
        Toast.makeText(this, R.string.create_error_generic, Toast.LENGTH_SHORT).show();
    }
}
