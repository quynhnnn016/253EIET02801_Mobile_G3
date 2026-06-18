package com.group3.lostnfoundapplication.activities;

import android.content.Intent;
import android.os.Bundle;
import android.view.animation.AnimationUtils;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.group3.lostnfoundapplication.MainActivity;
import com.group3.lostnfoundapplication.R;

/**
 * Full-screen success screen shown after the owner confirms the QR handover.
 * Animates a checkmark and displays the Finder's name.
 * "Done" navigates back to the home/manage screen.
 */
public class HandoverSuccessActivity extends AppCompatActivity {

    public static final String EXTRA_FINDER_NAME = "handover_success_finder_name";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_handover_success);

        String finderName = getIntent().getStringExtra(EXTRA_FINDER_NAME);

        ImageView ivCheck    = findViewById(R.id.ivSuccessCheck);
        TextView  tvSubtitle = findViewById(R.id.tvSuccessSubtitle);
        MaterialButton btnDone = findViewById(R.id.btnSuccessDone);

        // Bounce-in animation for the checkmark
        ivCheck.startAnimation(AnimationUtils.loadAnimation(this, R.anim.scale_bounce_in));

        if (finderName != null && !finderName.trim().isEmpty()) {
            tvSubtitle.setText(getString(R.string.handover_success_subtitle_named, finderName));
        } else {
            tvSubtitle.setText(R.string.handover_success_subtitle);
        }

        btnDone.setOnClickListener(v -> {
            // Return all the way to MainActivity
            Intent intent = new Intent(this, MainActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            startActivity(intent);
            finish();
        });
    }

    @Override
    public void onBackPressed() {
        // Same as Done
        Intent intent = new Intent(this, MainActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        startActivity(intent);
        finish();
    }
}
