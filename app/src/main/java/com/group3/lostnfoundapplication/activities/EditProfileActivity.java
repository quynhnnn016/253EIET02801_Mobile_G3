package com.group3.lostnfoundapplication.activities;

import android.os.Bundle;
import android.text.TextUtils;
import android.util.Log;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.group3.lostnfoundapplication.R;
import com.group3.lostnfoundapplication.models.UpdateProfileRequest;
import com.group3.lostnfoundapplication.models.User;
import com.group3.lostnfoundapplication.network.ApiClient;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * Edit Profile screen — lets the user update their display name and phone number.
 *
 * <p>Flow:
 * <ol>
 *   <li>On open: pre-fill fields with current values passed via Intent extras.</li>
 *   <li>On "Save": validate → {@code PATCH /users/profile} → finish with RESULT_OK.</li>
 * </ol>
 *
 * <p>The caller ({@link ManageProfileActivity}) should call
 * {@code startActivityForResult} and reload profile data on {@code RESULT_OK}.
 */
public class EditProfileActivity extends AppCompatActivity {

    private static final String TAG = "EditProfileActivity";

    /** Intent extra keys for pre-filling the form. */
    public static final String EXTRA_NAME  = "com.group3.lostnfoundapplication.EDIT_NAME";
    public static final String EXTRA_PHONE = "com.group3.lostnfoundapplication.EDIT_PHONE";

    private TextInputLayout tilName;
    private TextInputLayout tilPhone;
    private TextInputEditText etName;
    private TextInputEditText etPhone;
    private ProgressBar progressBar;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_edit_profile);

        tilName     = findViewById(R.id.tilName);
        tilPhone    = findViewById(R.id.tilPhone);
        etName      = findViewById(R.id.etName);
        etPhone     = findViewById(R.id.etPhone);
        progressBar = findViewById(R.id.progressBar);

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        findViewById(R.id.btnSaveProfile).setOnClickListener(v -> onSaveClicked());

        // Pre-fill with current values
        String currentName  = getIntent().getStringExtra(EXTRA_NAME);
        String currentPhone = getIntent().getStringExtra(EXTRA_PHONE);
        if (currentName  != null) etName.setText(currentName);
        if (currentPhone != null) etPhone.setText(currentPhone);
    }

    private void onSaveClicked() {
        // Clear previous errors
        tilName.setError(null);
        tilPhone.setError(null);

        String name  = etName.getText() != null ? etName.getText().toString().trim() : "";
        String phone = etPhone.getText() != null ? etPhone.getText().toString().trim() : "";

        // Validate
        if (TextUtils.isEmpty(name)) {
            tilName.setError(getString(R.string.error_name_empty));
            return;
        }

        setLoading(true);

        ApiClient.getService()
                .updateProfile(new UpdateProfileRequest(name, phone))
                .enqueue(new Callback<User>() {
                    @Override
                    public void onResponse(@NonNull Call<User> call,
                                           @NonNull Response<User> response) {
                        setLoading(false);
                        if (response.isSuccessful()) {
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
                    public void onFailure(@NonNull Call<User> call, @NonNull Throwable t) {
                        setLoading(false);
                        Log.e(TAG, "PATCH /users/profile network failure", t);
                        Toast.makeText(EditProfileActivity.this,
                                R.string.myposts_connect_error, Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void setLoading(boolean loading) {
        progressBar.setVisibility(loading ? View.VISIBLE : View.GONE);
        findViewById(R.id.btnSaveProfile).setEnabled(!loading);
    }
}
