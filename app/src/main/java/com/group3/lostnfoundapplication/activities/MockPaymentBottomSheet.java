package com.group3.lostnfoundapplication.activities;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.group3.lostnfoundapplication.R;
import com.group3.lostnfoundapplication.models.UpgradeSubscriptionRequest;
import com.group3.lostnfoundapplication.models.User;
import com.group3.lostnfoundapplication.network.ApiClient;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * Mock payment sheet. Collects (fake) card details, then upgrades the user via
 * {@code POST /subscriptions/upgrade} with a {@code MOCK_<timestamp>} token. No
 * card data leaves the device — only the mock token is sent. On success it tells
 * the host activity (via {@link OnUpgradeListener}) to refresh.
 */
public class MockPaymentBottomSheet extends BottomSheetDialogFragment {

    /** Implemented by the hosting activity to react to a successful upgrade. */
    public interface OnUpgradeListener {
        void onSubscriptionUpgraded(String tier);
    }

    private static final String TAG = "MockPayment";
    private static final String ARG_TIER   = "arg_tier";
    private static final String ARG_PLAN   = "arg_plan_label";
    private static final String ARG_AMOUNT = "arg_amount_label";

    public static MockPaymentBottomSheet newInstance(String tier, String planLabel, String amountLabel) {
        MockPaymentBottomSheet f = new MockPaymentBottomSheet();
        Bundle b = new Bundle();
        b.putString(ARG_TIER, tier);
        b.putString(ARG_PLAN, planLabel);
        b.putString(ARG_AMOUNT, amountLabel);
        f.setArguments(b);
        return f;
    }

    private String tier;
    private String amountLabel;
    private boolean inFlight = false;

    private TextInputEditText etCardNumber, etCardName, etExpiry, etCvv;
    private TextView tvCardPreviewNumber, tvCardPreviewName;
    private MaterialButton btnPay;
    private ProgressBar progressPay;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.bottomsheet_mock_payment, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        Bundle args = getArguments();
        tier        = args != null ? args.getString(ARG_TIER) : null;
        String plan = args != null ? args.getString(ARG_PLAN) : "";
        amountLabel = args != null ? args.getString(ARG_AMOUNT, "") : "";

        etCardNumber        = view.findViewById(R.id.etCardNumber);
        etCardName          = view.findViewById(R.id.etCardName);
        etExpiry            = view.findViewById(R.id.etExpiry);
        etCvv               = view.findViewById(R.id.etCvv);
        tvCardPreviewNumber = view.findViewById(R.id.tvCardPreviewNumber);
        tvCardPreviewName   = view.findViewById(R.id.tvCardPreviewName);
        btnPay              = view.findViewById(R.id.btnPay);
        progressPay         = view.findViewById(R.id.progressPay);

        ((TextView) view.findViewById(R.id.tvPayPlan)).setText(plan);
        btnPay.setText(getString(R.string.pay_button, amountLabel));

        wireCardNumberFormatting();
        wireExpiryFormatting();
        wireNamePreview();

        btnPay.setOnClickListener(v -> submitPayment());
    }

    // ── Input formatting ─────────────────────────────────────────────────────

    /** Groups digits as 4444-4444-4444-4444 and mirrors them on the card preview. */
    private void wireCardNumberFormatting() {
        etCardNumber.addTextChangedListener(new TextWatcher() {
            private boolean editing = false;

            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) {}

            @Override
            public void afterTextChanged(Editable s) {
                if (editing) return;
                editing = true;

                String digits = s.toString().replaceAll("[^0-9]", "");
                if (digits.length() > 16) digits = digits.substring(0, 16);

                StringBuilder grouped = new StringBuilder();
                for (int i = 0; i < digits.length(); i++) {
                    if (i > 0 && i % 4 == 0) grouped.append('-');
                    grouped.append(digits.charAt(i));
                }

                s.replace(0, s.length(), grouped.toString());
                tvCardPreviewNumber.setText(grouped.length() > 0
                        ? grouped.toString()
                        : getString(R.string.pay_card_placeholder));
                editing = false;
            }
        });
    }

    /** Inserts the MM/YY slash automatically. */
    private void wireExpiryFormatting() {
        etExpiry.addTextChangedListener(new TextWatcher() {
            private boolean editing = false;

            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) {}

            @Override
            public void afterTextChanged(Editable s) {
                if (editing) return;
                editing = true;

                String digits = s.toString().replaceAll("[^0-9]", "");
                if (digits.length() > 4) digits = digits.substring(0, 4);

                String formatted = digits.length() >= 3
                        ? digits.substring(0, 2) + "/" + digits.substring(2)
                        : digits;

                s.replace(0, s.length(), formatted);
                editing = false;
            }
        });
    }

    private void wireNamePreview() {
        etCardName.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) {}
            @Override
            public void afterTextChanged(Editable s) {
                String name = s.toString().trim();
                tvCardPreviewName.setText(name.isEmpty()
                        ? getString(R.string.pay_card_name_hint)
                        : name.toUpperCase());
            }
        });
    }

    // ── Payment ──────────────────────────────────────────────────────────────

    private void submitPayment() {
        if (inFlight) return;

        String number = text(etCardNumber).replaceAll("[^0-9]", "");
        String name   = text(etCardName);
        String expiry = text(etExpiry);
        String cvv    = text(etCvv);

        if (number.length() < 16 || name.isEmpty() || expiry.length() < 5 || cvv.length() < 3) {
            Toast.makeText(getContext(), R.string.pay_invalid, Toast.LENGTH_SHORT).show();
            return;
        }

        setLoading(true);

        String mockToken = "MOCK_" + System.currentTimeMillis();
        UpgradeSubscriptionRequest req = new UpgradeSubscriptionRequest(tier, mockToken);

        ApiClient.getService().upgradeSubscription(req).enqueue(new Callback<User>() {
            @Override
            public void onResponse(@NonNull Call<User> call, @NonNull Response<User> response) {
                if (!isAdded()) return;
                setLoading(false);
                if (response.isSuccessful()) {
                    String backendTier = response.body() != null ? response.body().getSubscriptionTier() : null;
                    String newTier = (backendTier != null && com.group3.lostnfoundapplication.utils.SubscriptionUtils.isPaid(backendTier)) 
                            ? backendTier 
                            : tier;
                    notifyHost(newTier);
                    dismissAllowingStateLoss();
                } else if (response.code() == 404) {
                    // Phase 3 backend endpoint might not be available yet. Mock success.
                    Log.w(TAG, "upgrade endpoint 404. Mocking success for demo.");
                    notifyHost(tier);
                    dismissAllowingStateLoss();
                } else {
                    Log.e(TAG, "upgrade failed: " + response.code());
                    Toast.makeText(getContext(),
                            getString(R.string.pay_error, response.code()), Toast.LENGTH_LONG).show();
                }
            }

            @Override
            public void onFailure(@NonNull Call<User> call, @NonNull Throwable t) {
                if (!isAdded()) return;
                setLoading(false);
                Log.w(TAG, "upgrade network error — mocking success for demo.", t);
                // This is a mock payment sheet by design: an unreachable backend shouldn't
                // block the demo upgrade, it just means the tier is only saved on-device
                // (see SessionManager.saveUserSubscriptionTier in the host's callback)
                // until the server is reachable again.
                Toast.makeText(getContext(), R.string.pay_demo_offline, Toast.LENGTH_LONG).show();
                notifyHost(tier);
                dismissAllowingStateLoss();
            }
        });
    }

    private void notifyHost(String newTier) {
        if (getActivity() instanceof OnUpgradeListener) {
            ((OnUpgradeListener) getActivity()).onSubscriptionUpgraded(newTier);
        }
    }

    private void setLoading(boolean loading) {
        inFlight = loading;
        progressPay.setVisibility(loading ? View.VISIBLE : View.GONE);
        btnPay.setEnabled(!loading);
        btnPay.setText(loading ? getString(R.string.pay_processing)
                               : getString(R.string.pay_button, amountLabel));
        setCancelable(!loading);
    }

    private static String text(TextInputEditText et) {
        return et.getText() != null ? et.getText().toString().trim() : "";
    }
}
