package com.group3.lostnfoundapplication.activities;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Log;
import android.util.Patterns;
import android.view.View;
import android.view.WindowManager;
import android.view.animation.AnimationUtils;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.group3.lostnfoundapplication.MainActivity;
import com.group3.lostnfoundapplication.R;

/**
 * LoginActivity — email/password + Google sign-in screen.
 *
 * UI design:
 *   • Gradient hero (top 300 dp) with logo + tagline
 *   • White rounded-corner card (bottom) holding all form fields
 *
 * Auth flow:
 *   • FirebaseAuth.signInWithEmailAndPassword
 *   • Google One-Tap (wire up later via Credential Manager)
 */
public class LoginActivity extends AppCompatActivity {

    // ── Views ────────────────────────────────────────────────────────────────
    private TextInputLayout tilEmail, tilPassword;
    private TextInputEditText etEmail, etPassword;
    private MaterialButton btnLogin, btnGoogleSignIn;
    private TextView tvForgotPassword, tvRegister;
    private ProgressBar progressBar;

    // ── Firebase ─────────────────────────────────────────────────────────────
    private FirebaseAuth mAuth;

    // ─────────────────────────────────────────────────────────────────────────
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Transparent status-bar so gradient shows through
        getWindow().setFlags(
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS);

        setContentView(R.layout.activity_login);

        mAuth = FirebaseAuth.getInstance();

        bindViews();
        setupClickListeners();
        runEntranceAnimation();
    }

    /** Skip login screen if user is already signed in. */
    @Override
    protected void onStart() {
        super.onStart();
        FirebaseUser currentUser = mAuth.getCurrentUser();
        if (currentUser != null) {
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
            Toast.makeText(this, "Google sign-in — coming soon!", Toast.LENGTH_SHORT).show();
        });

        tvForgotPassword.setOnClickListener(v -> {
            // TODO: Navigate to ForgotPasswordActivity
            Toast.makeText(this, "Password reset — coming soon!", Toast.LENGTH_SHORT).show();
        });

        tvRegister.setOnClickListener(v -> {
            // TODO: Navigate to RegisterActivity
            Toast.makeText(this, "Register — coming soon!", Toast.LENGTH_SHORT).show();
        });
    }

    // ─────────────────────────────────────────────────────────────────────────
    //  Email / Password login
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

        // ── Firebase Auth ──
        setLoading(true);

        // Developer Backdoor Credentials for Offline UI/UX Testing
        if ("admin@test.com".equals(email) && "123456".equals(password)) {
            Log.d("LoginActivity", "Bypassing Firebase Auth via developer backdoor credentials.");
            setLoading(false);
            navigateToMain();
            return;
        }

        mAuth.signInWithEmailAndPassword(email, password)
                .addOnCompleteListener(this, task -> {
                    setLoading(false);
                    if (task.isSuccessful()) {
                        navigateToMain();
                    } else {
                        String msg = task.getException() != null
                                ? task.getException().getLocalizedMessage()
                                : getString(R.string.error_login_failed);
                        Toast.makeText(LoginActivity.this, msg, Toast.LENGTH_LONG).show();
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
        // overridePendingTransition is deprecated in API 34+ — use the new API when available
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
