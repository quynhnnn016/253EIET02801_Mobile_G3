package com.group3.lostnfoundapplication.activities;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Log;
import android.util.Patterns;
import android.view.View;
import android.view.WindowManager;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.group3.lostnfoundapplication.MainActivity;
import com.group3.lostnfoundapplication.R;
import com.group3.lostnfoundapplication.models.LoginResponse;
import com.group3.lostnfoundapplication.network.ApiClient;
import com.group3.lostnfoundapplication.utils.LocaleUtils;
import com.group3.lostnfoundapplication.utils.SessionManager;

import java.util.HashMap;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class LoginActivity extends AppCompatActivity {

    private static final String TAG = "LoginActivity";

    private TextInputLayout tilEmail, tilPassword;
    private TextInputEditText etEmail, etPassword;
    private MaterialButton btnLogin, btnGoogleSignIn;
    private TextView tvForgotPassword, tvRegister, tvGuest;
    private TextView tvLangEn, tvLangVi;
    private ProgressBar progressBar;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().setFlags(
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS);
        setContentView(R.layout.activity_login);

        ApiClient.init(this);

        String token = SessionManager.getAuthToken(this);
        if (token != null && !token.isEmpty()) {
            navigateToMain();
            return;
        }

        bindViews();
        setupClickListeners();
        setupLanguageToggle();
        runEntranceAnimation();
    }

    private void bindViews() {
        tilEmail         = findViewById(R.id.tilEmail);
        tilPassword      = findViewById(R.id.tilPassword);
        etEmail          = findViewById(R.id.etEmail);
        etPassword       = findViewById(R.id.etPassword);
        btnLogin         = findViewById(R.id.btnLogin);
        btnGoogleSignIn  = findViewById(R.id.btnGoogleSignIn);
        tvForgotPassword = findViewById(R.id.tvForgotPassword);
        tvRegister       = findViewById(R.id.tvRegister);
        tvGuest          = findViewById(R.id.tvGuest);
        tvLangEn         = findViewById(R.id.tvLangEn);
        tvLangVi         = findViewById(R.id.tvLangVi);
        progressBar      = findViewById(R.id.progressBar);
    }

    // ── EN/VI language toggle ───────────────────────────────────────────────

    private void setupLanguageToggle() {
        applyLanguageHighlight();
        tvLangEn.setOnClickListener(v -> {
            if (!LocaleUtils.isEnglish()) LocaleUtils.setLanguage(LocaleUtils.LANG_EN);
        });
        tvLangVi.setOnClickListener(v -> {
            if (LocaleUtils.isEnglish()) LocaleUtils.setLanguage(LocaleUtils.LANG_VI);
        });
    }

    /** Highlights whichever segment matches the active language. */
    private void applyLanguageHighlight() {
        boolean english = LocaleUtils.isEnglish();
        tvLangEn.setBackground(english
                ? androidx.core.content.ContextCompat.getDrawable(this, R.drawable.bg_lang_segment_selected)
                : null);
        tvLangVi.setBackground(!english
                ? androidx.core.content.ContextCompat.getDrawable(this, R.drawable.bg_lang_segment_selected)
                : null);
        tvLangEn.setTextColor(english ? 0xFF1565C0 : 0xFFFFFFFF);
        tvLangVi.setTextColor(!english ? 0xFF1565C0 : 0xFFFFFFFF);
    }

    private void setupClickListeners() {
        btnLogin.setOnClickListener(v -> attemptLogin());

        btnGoogleSignIn.setOnClickListener(v ->
                Toast.makeText(this, R.string.login_google_soon, Toast.LENGTH_SHORT).show());

        tvForgotPassword.setOnClickListener(v ->
                startActivity(new Intent(this, ForgotPasswordActivity.class)));

        tvRegister.setOnClickListener(v ->
                startActivity(new Intent(this, RegisterActivity.class)));

        tvGuest.setOnClickListener(v -> navigateToMain());
    }

    private void attemptLogin() {
        tilEmail.setError(null);
        tilPassword.setError(null);

        String email    = textOf(etEmail);
        String password = textOf(etPassword);

        if (TextUtils.isEmpty(email)) {
            tilEmail.setError(getString(R.string.error_email_empty));
            etEmail.requestFocus();
            return;
        }
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            tilEmail.setError(getString(R.string.error_email_invalid));
            etEmail.requestFocus();
            return;
        }
        if (TextUtils.isEmpty(password)) {
            tilPassword.setError(getString(R.string.error_password_empty));
            etPassword.requestFocus();
            return;
        }
        if (password.length() < 6) {
            tilPassword.setError(getString(R.string.error_password_short));
            etPassword.requestFocus();
            return;
        }

        setLoading(true);

        Map<String, String> body = new HashMap<>();
        body.put("email", email);
        body.put("password", password);

        ApiClient.getService().login(body).enqueue(new Callback<LoginResponse>() {
            @Override
            public void onResponse(@NonNull Call<LoginResponse> call,
                                   @NonNull Response<LoginResponse> response) {
                setLoading(false);
                if (response.isSuccessful() && response.body() != null) {
                    LoginResponse lr = response.body();
                    String token = lr.getAccessToken();
                    Log.d(TAG, "✅ Login OK — token: " + (token != null ? token.substring(0, Math.min(30, token.length())) + "..." : "NULL"));
                    if (token == null || token.isEmpty()) {
                        Toast.makeText(LoginActivity.this, R.string.login_no_token_error, Toast.LENGTH_LONG).show();
                        return;
                    }
                    String userId = (lr.getUser() != null) ? lr.getUser().getUid() : null;
                    SessionManager.saveSession(LoginActivity.this, token, userId);
                    // Cache profile fields so the Profile screen shows them instantly
                    if (lr.getUser() != null) {
                        SessionManager.saveUserProfile(LoginActivity.this,
                                lr.getUser().getDisplayName(),
                                lr.getUser().getEmail(),
                                lr.getUser().getPhone(),
                                lr.getUser().getPhotoUrl());
                        // Role gates the ADMIN-only Broadcast screen
                        SessionManager.setUserRole(LoginActivity.this, lr.getUser().getRole());
                    }
                    // Register this device's FCM token for the signed-in user
                    // (no-op when the build has no google-services.json)
                    com.group3.lostnfoundapplication.utils.FcmUtils
                            .registerDeviceToken(LoginActivity.this);
                    navigateToMain();
                } else {
                    String msg = response.code() == 401
                            ? getString(R.string.login_invalid_credentials)
                            : getString(R.string.error_login_failed, response.code());
                    Toast.makeText(LoginActivity.this, msg, Toast.LENGTH_LONG).show();
                }
            }

            @Override
            public void onFailure(@NonNull Call<LoginResponse> call, @NonNull Throwable t) {
                setLoading(false);
                Log.e(TAG, "Login network error", t);
                Toast.makeText(LoginActivity.this,
                        getString(R.string.error_connection_with_detail, t.getMessage()), Toast.LENGTH_LONG).show();
            }
        });
    }

    private void navigateToMain() {
        if (getIntent().getBooleanExtra("is_from_protected_action", false)) {
            finish();
            return;
        }

        startActivity(new Intent(this, MainActivity.class));
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            overrideActivityTransition(OVERRIDE_TRANSITION_OPEN,
                    android.R.anim.fade_in, android.R.anim.fade_out);
        } else {
            //noinspection deprecation
            overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
        }
        finish();
    }

    private void setLoading(boolean loading) {
        progressBar.setVisibility(loading ? View.VISIBLE : View.GONE);
        btnLogin.setEnabled(!loading);
        btnGoogleSignIn.setEnabled(!loading);
        btnLogin.setText(loading ? "" : getString(R.string.btn_login));
    }

    private String textOf(TextInputEditText et) {
        return et.getText() != null ? et.getText().toString().trim() : "";
    }

    private void runEntranceAnimation() {
        View card = findViewById(R.id.tilEmail);
        if (card != null) {
            card.setAlpha(0f);
            card.animate().alpha(1f).translationYBy(-30f)
                    .setDuration(500).setStartDelay(200).start();
        }
    }
}
