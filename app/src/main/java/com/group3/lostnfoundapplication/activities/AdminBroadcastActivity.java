package com.group3.lostnfoundapplication.activities;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.group3.lostnfoundapplication.R;
import com.group3.lostnfoundapplication.adapters.BroadcastCustomerAdapter;
import com.group3.lostnfoundapplication.models.BroadcastCustomersResponse;
import com.group3.lostnfoundapplication.models.BroadcastRequest;
import com.group3.lostnfoundapplication.models.BroadcastSendResponse;
import com.group3.lostnfoundapplication.network.ApiClient;
import com.group3.lostnfoundapplication.utils.SessionManager;

import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * Compose & send an FCM broadcast — ADMIN (leader/CEO) only.
 *
 * <p>Target "All customers" is delivered via the {@code all-customers} FCM
 * topic; "Selected customers" is multicast to the chosen users' registered
 * device tokens. Both go through {@code POST /admin/broadcast} on the backend,
 * the same endpoint the Admin Website uses.</p>
 */
public class AdminBroadcastActivity extends AppCompatActivity {

    private TextInputLayout tilTitle, tilMessage;
    private TextInputEditText etTitle, etMessage;
    private RadioGroup rgTarget;
    private TextView tvRecipientHint;
    private RecyclerView rvCustomers;
    private View spacer;
    private ProgressBar progressBar;
    private MaterialButton btnSend;

    private BroadcastCustomerAdapter adapter;
    private boolean customersLoaded = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin_broadcast);
        ApiClient.init(this);

        // Route guard: chỉ ADMIN được vào màn này
        if (!SessionManager.isAdmin(this)) {
            Toast.makeText(this, R.string.auth_guard_message, Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        bindViews();

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        btnSend.setOnClickListener(v -> attemptSend());

        adapter = new BroadcastCustomerAdapter();
        rvCustomers.setLayoutManager(new LinearLayoutManager(this));
        rvCustomers.setAdapter(adapter);

        rgTarget.setOnCheckedChangeListener((group, checkedId) -> {
            boolean selected = checkedId == R.id.rbTargetSelected;
            tvRecipientHint.setVisibility(selected ? View.VISIBLE : View.GONE);
            rvCustomers.setVisibility(selected ? View.VISIBLE : View.GONE);
            spacer.setVisibility(selected ? View.GONE : View.VISIBLE);
            if (selected && !customersLoaded) loadCustomers();
        });
    }

    private void bindViews() {
        tilTitle        = findViewById(R.id.tilBroadcastTitle);
        tilMessage      = findViewById(R.id.tilBroadcastMessage);
        etTitle         = findViewById(R.id.etBroadcastTitle);
        etMessage       = findViewById(R.id.etBroadcastMessage);
        rgTarget        = findViewById(R.id.rgTarget);
        tvRecipientHint = findViewById(R.id.tvRecipientHint);
        rvCustomers     = findViewById(R.id.rvCustomers);
        spacer          = findViewById(R.id.spacer);
        progressBar     = findViewById(R.id.progressBroadcast);
        btnSend         = findViewById(R.id.btnSendBroadcast);
    }

    // ── Recipient list ───────────────────────────────────────────────────────

    private void loadCustomers() {
        setLoading(true);
        ApiClient.getService().getBroadcastCustomers()
                .enqueue(new Callback<BroadcastCustomersResponse>() {
                    @Override
                    public void onResponse(@NonNull Call<BroadcastCustomersResponse> call,
                                           @NonNull Response<BroadcastCustomersResponse> response) {
                        setLoading(false);
                        if (isFinishing()) return;
                        if (response.isSuccessful() && response.body() != null
                                && response.body().getData() != null) {
                            customersLoaded = true;
                            adapter.setCustomers(response.body().getData());
                        } else {
                            Toast.makeText(AdminBroadcastActivity.this,
                                    R.string.broadcast_load_customers_failed, Toast.LENGTH_LONG).show();
                        }
                    }

                    @Override
                    public void onFailure(@NonNull Call<BroadcastCustomersResponse> call,
                                          @NonNull Throwable t) {
                        setLoading(false);
                        if (isFinishing()) return;
                        Toast.makeText(AdminBroadcastActivity.this,
                                R.string.broadcast_load_customers_failed, Toast.LENGTH_LONG).show();
                    }
                });
    }

    // ── Send flow ────────────────────────────────────────────────────────────

    private void attemptSend() {
        tilTitle.setError(null);
        tilMessage.setError(null);

        String title = textOf(etTitle);
        String message = textOf(etMessage);

        if (TextUtils.isEmpty(title)) {
            tilTitle.setError(getString(R.string.broadcast_error_title_empty));
            etTitle.requestFocus();
            return;
        }
        if (TextUtils.isEmpty(message)) {
            tilMessage.setError(getString(R.string.broadcast_error_message_empty));
            etMessage.requestFocus();
            return;
        }

        boolean toAll = rgTarget.getCheckedRadioButtonId() == R.id.rbTargetAll;
        if (toAll) {
            new AlertDialog.Builder(this)
                    .setTitle(R.string.broadcast_confirm_all_title)
                    .setMessage(R.string.broadcast_confirm_all_message)
                    .setNegativeButton(R.string.action_cancel, null)
                    .setPositiveButton(R.string.action_send,
                            (d, w) -> send(BroadcastRequest.toAll(title, message)))
                    .show();
        } else {
            List<String> ids = adapter.getSelectedIds();
            if (ids.isEmpty()) {
                Toast.makeText(this, R.string.broadcast_error_no_recipient, Toast.LENGTH_SHORT).show();
                return;
            }
            new AlertDialog.Builder(this)
                    .setTitle(getString(R.string.broadcast_confirm_selected_title, ids.size()))
                    .setNegativeButton(R.string.action_cancel, null)
                    .setPositiveButton(R.string.action_send,
                            (d, w) -> send(BroadcastRequest.toSelected(title, message, ids)))
                    .show();
        }
    }

    private void send(BroadcastRequest request) {
        setLoading(true);
        btnSend.setEnabled(false);

        ApiClient.getService().sendBroadcast(request)
                .enqueue(new Callback<BroadcastSendResponse>() {
                    @Override
                    public void onResponse(@NonNull Call<BroadcastSendResponse> call,
                                           @NonNull Response<BroadcastSendResponse> response) {
                        setLoading(false);
                        btnSend.setEnabled(true);
                        if (isFinishing()) return;

                        if (response.isSuccessful() && response.body() != null
                                && response.body().isSuccess()) {
                            BroadcastSendResponse.Data data = response.body().getData();
                            String msg = (data != null && data.isFcmEnabled())
                                    ? getString(R.string.broadcast_sent_ok,
                                            data.getSuccessCount(), data.getFailureCount())
                                    : getString(R.string.broadcast_sent_fcm_disabled);
                            Toast.makeText(AdminBroadcastActivity.this, msg, Toast.LENGTH_LONG).show();
                            finish();
                        } else {
                            Toast.makeText(AdminBroadcastActivity.this,
                                    getString(R.string.broadcast_send_failed, "HTTP " + response.code()),
                                    Toast.LENGTH_LONG).show();
                        }
                    }

                    @Override
                    public void onFailure(@NonNull Call<BroadcastSendResponse> call,
                                          @NonNull Throwable t) {
                        setLoading(false);
                        btnSend.setEnabled(true);
                        if (isFinishing()) return;
                        Toast.makeText(AdminBroadcastActivity.this,
                                getString(R.string.broadcast_send_failed, t.getMessage()),
                                Toast.LENGTH_LONG).show();
                    }
                });
    }

    private void setLoading(boolean loading) {
        progressBar.setVisibility(loading ? View.VISIBLE : View.GONE);
    }

    private String textOf(TextInputEditText et) {
        return et.getText() != null ? et.getText().toString().trim() : "";
    }
}
