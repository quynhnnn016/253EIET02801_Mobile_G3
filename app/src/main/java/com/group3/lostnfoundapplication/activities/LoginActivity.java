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

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.group3.lostnfoundapplication.MainActivity;
import com.group3.lostnfoundapplication.R;
import com.group3.lostnfoundapplication.models.LoginRequest;
import com.group3.lostnfoundapplication.models.LoginResponse;
import com.group3.lostnfoundapplication.network.ApiClient;
import com.group3.lostnfoundapplication.utils.SessionManager;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * LoginActivity — email/password sign-in screen.
 *
 * Auth flow:
 *   • Calls POST /api/auth/login on the NestJS backend
 *   • On success: stores JWT token + MongoDB userId in SessionManager
 *   • Navigates to MainActivity
 */
public class LoginActivity extends AppCompatActivity {

    private static final String TAG = "LOGIN";

    // ── Views ────────────────────────────────────────────────────────────────
    private TextInputLayout tilEmail, tilPassword;
    private TextInputEditText etEmail, etPassword;
    private MaterialButton btnLogin, btnGoogleSignIn;
    private TextView tvForgotPassword, tvRegister;
    private ProgressBar progressBar;

    // ─────────────────────────────────────────────────────────────────────────
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Transparent status-bar so gradient shows through
        getWindow().setFlags(
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS);

        setContentView(R.layout.activity_login);

        bindViews();
        setupClickListeners();
        runEntranceAnimation();
    }

    /** Skip login screen if user already has a valid session token. */
    @Override
    protected void onStart() {
        super.onStart();
        String token = SessionManager.getAuthToken(this);
        if (token != null && !token.isEmpty()) {
            navigateToMain();
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    //  View binding
    // ─────────────────────────────────────────────────────────────────────────

    private void bindViews() {
        tilEmail         = findViewById(R.id.tilEmail);
        tilPassword      = findViewById(R.id.tilPassword);
        etEmail          = findViewById(R.id.etEmail);
        etPassword       = findViewById(R.id.etPassword);
        btnLogin         = findViewById(R.id.btnLogin);
        btnGoogleSignIn  = findViewById(R.id.btnGoogleSignIn);
        tvForgotPassword = findViewById(R.id.tvForgotPassword);
        tvRegister       = findViewById(R.id.tvRegister);
        progressBar      = findViewById(R.id.progressBar);
    }

    // ─────────────────────────────────────────────────────────────────────────
    //  Click listeners
    // ─────────────────────────────────────────────────────────────────────────

    private void setupClickListeners() {

        btnLogin.setOnClickListener(v -> attemptEmailLogin());

        btnGoogleSignIn.setOnClickListener(v -> {
            // TODO: Wire Google Credential Manager sign-in here
            Toast.makeText(this, R.string.login_google_soon, Toast.LENGTH_SHORT).show();
        });

        tvForgotPassword.setOnClickListener(v -> {
            // TODO: Navigate to ForgotPasswordActivity
            Toast.makeText(this, R.string.login_reset_soon, Toast.LENGTH_SHORT).show();
        });

        tvRegister.setOnClickListener(v -> {
            // TODO: Navigate to RegisterActivity
            Toast.makeText(this, R.string.login_register_soon, Toast.LENGTH_SHORT).show();
        });
    }

    // ─────────────────────────────────────────────────────────────────────────
    //  JWT Login (NestJS backend)
    // ─────────────────────────────────────────────────────────────────────────

    private void attemptEmailLogin() {
        // Clear previous errors
        tilEmail.setError(null);
        tilPassword.setError(null);

        String email    = getTextOf(etEmail);
        String password = getTextOf(etPassword);

        // ── Validation ──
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

        LoginRequest request = new LoginRequest(email, password);
        ApiClient.getService().login(request).enqueue(new Callback<LoginResponse>() {
            @Override
            public void onResponse(Call<LoginResponse> call, Response<LoginResponse> response) {
                setLoading(false);
                if (response.isSuccessful() && response.body() != null) {
                    LoginResponse body = response.body();

                    // Persist JWT token for subsequent API requests
                    SessionManager.setAuthToken(LoginActivity.this, body.getAccessToken());

                    // Persist MongoDB user _id for ownership checks (e.g. Edit button)
                    if (body.getUser() != null && body.getUser().getUid() != null) {
                        SessionManager.setUserId(LoginActivity.this, body.getUser().getUid());
                        Log.d(TAG, "Logged in as userId: " + body.getUser().getUid());
                    }

                    navigateToMain();
                } else {
                    // HTTP 401 / 400 from server
                    int code = response.code();
                    String msg = (code == 401 || code == 400)
                            ? getString(R.string.error_login_failed)
                            : "Lỗi máy chủ (" + code + "). Vui lòng thử lại.";
                    Log.w(TAG, "Login failed HTTP " + code);
                    tilPassword.setError(msg);
                }
            }

            @Override
            public void onFailure(Call<LoginResponse> call, Throwable t) {
                setLoading(false);
                Log.e(TAG, "Login network error", t);
                Toast.makeText(LoginActivity.this,
                        "Không thể kết nối máy chủ. Kiểm tra mạng và thử lại.",
                        Toast.LENGTH_LONG).show();
            }
        });
    }

    // ─────────────────────────────────────────────────────────────────────────
    //  Helpers
    // ─────────────────────────────────────────────────────────────────────────

    private String getTextOf(TextInputEditText editText) {
        return editText.getText() != null ? editText.getText().toString().trim() : "";
    }

    private void setLoading(boolean loading) {
        progressBar.setVisibility(loading ? View.VISIBLE : View.GONE);
        btnLogin.setEnabled(!loading);
        btnGoogleSignIn.setEnabled(!loading);
        btnLogin.setText(loading ? "" : getString(R.string.btn_login));
    }

    private void navigateToMain() {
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

    /** Slide-up entrance animation for the form card. */
    private void runEntranceAnimation() {
        View card = findViewById(R.id.tilEmail);
        if (card != null) {
            card.setAlpha(0f);
            card.animate()
                    .alpha(1f)
                    .translationYBy(-30f)
                    .setDuration(500)
                    .setStartDelay(200)
                    .start();
        }
    }
}

