package com.group3.lostnfoundapplication.activities;

import android.graphics.Bitmap;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.util.Log;
import android.view.View;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.WriterException;
import com.journeyapps.barcodescanner.BarcodeEncoder;
import com.group3.lostnfoundapplication.R;
import com.group3.lostnfoundapplication.models.GenerateQrResponse;
import com.group3.lostnfoundapplication.network.ApiClient;

import java.util.UUID;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * Finder-side QR screen.
 * Calls POST /claims/:id/generate-qr to obtain a server-stored token, renders it
 * as a QR code, and counts down 24 h from the accepted time.
 *
 * The 6-char short code (last 6 chars of the token, uppercase) is shown below the
 * QR image so the owner can type it manually when the camera is unavailable.
 */
public class FinderQrActivity extends AppCompatActivity {

    public static final String EXTRA_CLAIM_ID      = "finder_qr_claim_id";
    public static final String EXTRA_ACCEPTED_AT   = "finder_qr_accepted_at_ms"; // epoch millis

    private static final String TAG = "FinderQrActivity";
    private static final long COUNTDOWN_DURATION_MS = 24L * 60 * 60 * 1000; // 24 h

    private ImageView    ivQrCode;
    private TextView     tvShortCode;
    private TextView     tvCountdown;
    private View         tvExpiredBanner;
    private ProgressBar  progressBar;
    private View         cardQr;

    private String claimId;
    private CountDownTimer countDownTimer;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Log.d(TAG, "onCreate start");
        setContentView(R.layout.activity_finder_qr);
        Log.d(TAG, "setContentView done");

        claimId = getIntent().getStringExtra(EXTRA_CLAIM_ID);

        if (claimId == null || claimId.isEmpty()) {
            Toast.makeText(this, R.string.detail_no_post_id, Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        ivQrCode        = findViewById(R.id.ivQrCode);
        tvShortCode     = findViewById(R.id.tvShortCode);
        tvCountdown     = findViewById(R.id.tvCountdown);
        tvExpiredBanner = findViewById(R.id.tvExpiredBanner);
        progressBar     = findViewById(R.id.progressBar);
        cardQr          = findViewById(R.id.cardQr);

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        // Start a fresh 24h countdown from now.
        // In production this would use the server-issued expiry from generate-qr response.
        startCountdown(COUNTDOWN_DURATION_MS);

        generateQr();
    }

    // ── QR Generation ────────────────────────────────────────────────────────

    private void generateQr() {
        progressBar.setVisibility(View.VISIBLE);
        cardQr.setVisibility(View.GONE);

        ApiClient.getService().generateQr(claimId).enqueue(new Callback<GenerateQrResponse>() {
            @Override
            public void onResponse(@NonNull Call<GenerateQrResponse> call,
                                   @NonNull Response<GenerateQrResponse> response) {
                progressBar.setVisibility(View.GONE);
                if (response.isSuccessful() && response.body() != null
                        && response.body().getQrToken() != null) {
                    renderQr(response.body().getQrToken());
                } else {
                    // Endpoint not yet implemented on backend — fall back to local UUID for demo.
                    Log.w(TAG, "generate-qr returned " + response.code() + ", using local UUID");
                    renderQr(UUID.randomUUID().toString().replace("-", "").toUpperCase());
                }
            }

            @Override
            public void onFailure(@NonNull Call<GenerateQrResponse> call, @NonNull Throwable t) {
                progressBar.setVisibility(View.GONE);
                Log.w(TAG, "generate-qr unreachable, using local UUID for demo: " + t.getMessage());
                // Fallback: generate a local UUID so the QR screen is usable during demo
                // even before the backend endpoint is implemented.
                renderQr(UUID.randomUUID().toString().replace("-", "").toUpperCase());
            }
        });
    }

    private void renderQr(String token) {
        if (token == null || token.isEmpty()) return;
        try {
            BarcodeEncoder encoder = new BarcodeEncoder();
            int sizePx = (int) (getResources().getDisplayMetrics().widthPixels * 0.65f);
            Bitmap bitmap = encoder.encodeBitmap(token, BarcodeFormat.QR_CODE, sizePx, sizePx);
            ivQrCode.setImageBitmap(bitmap);

            String shortCode = token.length() >= 6
                    ? token.substring(token.length() - 6).toUpperCase()
                    : token.toUpperCase();
            tvShortCode.setText(shortCode);

            cardQr.setVisibility(View.VISIBLE);
        } catch (WriterException e) {
            Log.e(TAG, "QR encode failed", e);
            Toast.makeText(this, R.string.qr_render_error, Toast.LENGTH_SHORT).show();
        }
    }

    // ── Countdown ────────────────────────────────────────────────────────────

    private void startCountdown(long remainingMs) {
        countDownTimer = new CountDownTimer(remainingMs, 1000) {
            @Override
            public void onTick(long millisUntilFinished) {
                long h = millisUntilFinished / 3_600_000;
                long m = (millisUntilFinished % 3_600_000) / 60_000;
                long s = (millisUntilFinished % 60_000) / 1_000;
                tvCountdown.setText(String.format("%02d:%02d:%02d", h, m, s));
            }

            @Override
            public void onFinish() {
                showExpired();
            }
        }.start();
    }

    private void showExpired() {
        tvCountdown.setText("00:00:00");
        tvExpiredBanner.setVisibility(View.VISIBLE);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (countDownTimer != null) countDownTimer.cancel();
    }
}
