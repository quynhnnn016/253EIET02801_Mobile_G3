package com.group3.lostnfoundapplication.activities;

import android.net.Uri;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Log;
import android.view.View;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.PickVisualMediaRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.bumptech.glide.Glide;
import com.bumptech.glide.request.RequestOptions;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.group3.lostnfoundapplication.R;
import com.group3.lostnfoundapplication.models.MeResponse;
import com.group3.lostnfoundapplication.models.UpdateProfileRequest;
import com.group3.lostnfoundapplication.models.UploadResponse;
import com.group3.lostnfoundapplication.models.User;
import com.group3.lostnfoundapplication.network.ApiClient;
import com.group3.lostnfoundapplication.utils.SessionManager;

import java.io.InputStream;
import java.util.UUID;

import okhttp3.MediaType;
import okhttp3.MultipartBody;
import okhttp3.RequestBody;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * Edit Profile screen — lets the user update their display name, phone number,
 * and avatar photo.
 *
 * <p>Flow:
 * <ol>
 *   <li>On open: pre-fill fields with current values passed via Intent extras.
 *       Email is shown read-only (locked) — it cannot be edited here.</li>
 *   <li>"Change photo": Photo Picker → upload to Cloudinary
 *       ({@code POST /items/upload-image}) → preview shows instantly and the
 *       returned URL is held for the save.</li>
 *   <li>"Save": validate (name required, phone length) →
 *       {@code PATCH /users/profile} (name, phone, photoUrl) → cache the fresh
 *       values → finish with RESULT_OK so {@link ManageProfileActivity} reloads.</li>
 * </ol>
 */
public class EditProfileActivity extends AppCompatActivity {

    private static final String TAG = "EditProfileActivity";

    /** Intent extra keys for pre-filling the form. */
    public static final String EXTRA_NAME  = "com.group3.lostnfoundapplication.EDIT_NAME";
    public static final String EXTRA_PHONE = "com.group3.lostnfoundapplication.EDIT_PHONE";
    public static final String EXTRA_EMAIL = "com.group3.lostnfoundapplication.EDIT_EMAIL";
    public static final String EXTRA_PHOTO = "com.group3.lostnfoundapplication.EDIT_PHOTO";

    /** Phone is optional, but if present must fall within this digit range. */
    private static final int PHONE_MIN_DIGITS = 9;
    private static final int PHONE_MAX_DIGITS = 11;

    private TextInputLayout tilName;
    private TextInputLayout tilPhone;
    private TextInputEditText etName;
    private TextInputEditText etPhone;
    private TextInputEditText etEmail;
    private ImageView ivAvatar;
    private ProgressBar avatarProgress;
    private MaterialButton btnChangePhoto;
    private ProgressBar progressBar;

    /** Cloudinary URL of a newly-uploaded avatar; null until the user picks one. */
    private String uploadedPhotoUrl = null;
    /** Whether an avatar upload is currently in flight — blocks Save until done. */
    private boolean avatarUploading = false;

    private ActivityResultLauncher<PickVisualMediaRequest> pickAvatar;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_edit_profile);

        tilName        = findViewById(R.id.tilName);
        tilPhone       = findViewById(R.id.tilPhone);
        etName         = findViewById(R.id.etName);
        etPhone        = findViewById(R.id.etPhone);
        etEmail        = findViewById(R.id.etEmail);
        ivAvatar       = findViewById(R.id.ivAvatar);
        avatarProgress = findViewById(R.id.avatarProgress);
        btnChangePhoto = findViewById(R.id.btnChangePhoto);
        progressBar    = findViewById(R.id.progressBar);

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        findViewById(R.id.btnSaveProfile).setOnClickListener(v -> onSaveClicked());

        setupPhotoPicker();

        // Pre-fill with current values
        String currentName  = getIntent().getStringExtra(EXTRA_NAME);
        String currentPhone = getIntent().getStringExtra(EXTRA_PHONE);
        String currentEmail = getIntent().getStringExtra(EXTRA_EMAIL);
        String currentPhoto = getIntent().getStringExtra(EXTRA_PHOTO);

        if (currentName  != null) etName.setText(currentName);
        if (currentPhone != null) etPhone.setText(currentPhone);
        if (currentEmail != null) etEmail.setText(currentEmail);
        loadAvatar(currentPhoto);
    }

    // -------------------------------------------------------------------------
    // Avatar — Photo Picker + Cloudinary upload
    // -------------------------------------------------------------------------

    private void setupPhotoPicker() {
        pickAvatar = registerForActivityResult(
                new ActivityResultContracts.PickVisualMedia(), uri -> {
                    if (uri != null) {
                        // Show the chosen image instantly, then upload in background.
                        loadAvatar(uri.toString());
                        uploadAvatar(uri);
                    }
                });

        btnChangePhoto.setOnClickListener(v ->
                pickAvatar.launch(new PickVisualMediaRequest.Builder()
                        .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE)
                        .build()));
    }

    /** Loads any image source (local Uri string or remote URL) into the circular avatar. */
    private void loadAvatar(String source) {
        if (source == null || source.isEmpty()) return;
        Glide.with(this)
                .load(source)
                .apply(RequestOptions.circleCropTransform())
                .placeholder(android.R.drawable.ic_menu_myplaces)
                .into(ivAvatar);
    }

    private void uploadAvatar(Uri uri) {
        MultipartBody.Part part;
        try {
            InputStream is = getContentResolver().openInputStream(uri);
            if (is == null) {
                onAvatarUploadError();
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
            Log.e(TAG, "Failed to read avatar image for upload: " + e.getMessage(), e);
            onAvatarUploadError();
            return;
        }

        setAvatarUploading(true);

        ApiClient.getService().uploadImage(part).enqueue(new Callback<UploadResponse>() {
            @Override
            public void onResponse(@NonNull Call<UploadResponse> call,
                                   @NonNull Response<UploadResponse> response) {
                if (isFinishing()) return;
                setAvatarUploading(false);
                if (response.isSuccessful() && response.body() != null
                        && response.body().getUrl() != null) {
                    uploadedPhotoUrl = response.body().getUrl();
                    Log.d(TAG, "✅ Avatar uploaded: " + uploadedPhotoUrl);
                    // Swap the local preview for the canonical Cloudinary URL.
                    loadAvatar(uploadedPhotoUrl);
                    Toast.makeText(EditProfileActivity.this,
                            R.string.profile_avatar_upload_success, Toast.LENGTH_SHORT).show();
                } else {
                    Log.e(TAG, "Avatar upload failed, code: " + response.code());
                    onAvatarUploadError();
                }
            }

            @Override
            public void onFailure(@NonNull Call<UploadResponse> call, @NonNull Throwable t) {
                if (isFinishing()) return;
                setAvatarUploading(false);
                Log.e(TAG, "Avatar upload network error", t);
                onAvatarUploadError();
            }
        });
    }

    private void onAvatarUploadError() {
        Toast.makeText(this, R.string.profile_avatar_upload_error, Toast.LENGTH_SHORT).show();
    }

    private void setAvatarUploading(boolean uploading) {
        avatarUploading = uploading;
        avatarProgress.setVisibility(uploading ? View.VISIBLE : View.GONE);
        btnChangePhoto.setEnabled(!uploading);
        // Keep Save disabled while the photo is still uploading.
        findViewById(R.id.btnSaveProfile).setEnabled(!uploading);
    }

    // -------------------------------------------------------------------------
    // Save — validate + PATCH /users/profile
    // -------------------------------------------------------------------------

    private void onSaveClicked() {
        // Clear previous errors
        tilName.setError(null);
        tilPhone.setError(null);

        String name  = etName.getText()  != null ? etName.getText().toString().trim()  : "";
        String phone = etPhone.getText() != null ? etPhone.getText().toString().trim() : "";

        // Validate: name required
        if (TextUtils.isEmpty(name)) {
            tilName.setError(getString(R.string.error_name_empty));
            etName.requestFocus();
            return;
        }

        // Validate: phone length (optional, but must be valid when provided)
        if (!phone.isEmpty()) {
            String digits = phone.replaceAll("\\D", "");
            if (digits.length() < PHONE_MIN_DIGITS || digits.length() > PHONE_MAX_DIGITS) {
                tilPhone.setError(getString(R.string.error_phone_invalid));
                etPhone.requestFocus();
                return;
            }
        }

        // Guard: don't save mid-upload (button is normally disabled, but be safe).
        if (avatarUploading) {
            Toast.makeText(this, R.string.profile_uploading_avatar, Toast.LENGTH_SHORT).show();
            return;
        }

        setLoading(true);

        final String finalName  = name;
        final String finalPhone = phone;
        ApiClient.getService()
                .updateProfile(new UpdateProfileRequest(finalName, finalPhone, uploadedPhotoUrl))
                .enqueue(new Callback<MeResponse>() {
                    @Override
                    public void onResponse(@NonNull Call<MeResponse> call,
                                           @NonNull Response<MeResponse> response) {
                        setLoading(false);
                        if (response.isSuccessful()) {
                            // Persist fresh values to the cache so the Profile header
                            // updates without waiting for the next GET to come back.
                            User updated = response.body() != null ? response.body().getUser() : null;
                            SessionManager.saveUserProfile(
                                    EditProfileActivity.this,
                                    updated != null ? updated.getDisplayName() : finalName,
                                    null, // email unchanged
                                    updated != null ? updated.getPhone() : finalPhone,
                                    updated != null && updated.getPhotoUrl() != null
                                            ? updated.getPhotoUrl() : uploadedPhotoUrl);

                            Toast.makeText(EditProfileActivity.this,
                                    R.string.profile_update_success, Toast.LENGTH_SHORT).show();
                            setResult(RESULT_OK);
                            finish();
                        } else {
                            Log.e(TAG, "PATCH /users/profile failed. Code: " + response.code());
                            String msg = response.code() == 401
                                    ? getString(R.string.myposts_need_login)
                                    : getString(R.string.profile_update_error, response.code());
                            Toast.makeText(EditProfileActivity.this, msg, Toast.LENGTH_SHORT).show();
                        }
                    }

                    @Override
                    public void onFailure(@NonNull Call<MeResponse> call, @NonNull Throwable t) {
                        setLoading(false);
                        Log.e(TAG, "PATCH /me network failure", t);
                        Toast.makeText(EditProfileActivity.this,
                                R.string.myposts_connect_error, Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void setLoading(boolean loading) {
        progressBar.setVisibility(loading ? View.VISIBLE : View.GONE);
        findViewById(R.id.btnSaveProfile).setEnabled(!loading);
        btnChangePhoto.setEnabled(!loading);
    }
}
