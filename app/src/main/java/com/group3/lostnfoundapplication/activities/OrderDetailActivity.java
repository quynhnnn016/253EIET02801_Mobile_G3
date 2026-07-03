package com.group3.lostnfoundapplication.activities;

import android.content.Context;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.net.Uri;
import android.os.Bundle;
import android.text.TextUtils;
import android.text.format.DateUtils;
import android.util.Log;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.resource.bitmap.CenterCrop;
import com.bumptech.glide.load.resource.bitmap.RoundedCorners;
import com.group3.lostnfoundapplication.R;
import com.group3.lostnfoundapplication.models.MockOrder;

/**
 * Read-only detail screen for a single locally-stored {@link MockOrder}. Shows the
 * product summary plus a 4-step horizontal timeline (Placed → Confirmed → Shipping
 * → Completed). The active step is derived from {@link MockOrder#getComputedStatus()}
 * so it matches whatever stage the Orders list currently shows.
 *
 * <p>The order is passed in via {@link #EXTRA_ORDER} — {@code MockOrder} is
 * {@link java.io.Serializable}, so no lookup by id is required.</p>
 */
public class OrderDetailActivity extends AppCompatActivity {

    private static final String TAG = "OrderDetailActivity";

    /** Intent extra key for the serialized {@link MockOrder} to display. */
    public static final String EXTRA_ORDER = "extra_order";

    // Reached (active) vs. not-yet-reached colours for the stepper.
    private static final int COLOR_ACTIVE   = 0xFF1565C0; // brand blue
    private static final int COLOR_INACTIVE = 0xFFBDBDBD; // light gray
    private static final int TEXT_ACTIVE    = 0xFF222222;
    private static final int TEXT_INACTIVE  = 0xFF999999;

    // Status-badge colours (kept consistent with MockOrderAdapter).
    private static final int BADGE_PENDING    = 0xFF9E9E9E;
    private static final int BADGE_PROCESSING = 0xFFF9A825;
    private static final int BADGE_DELIVERED  = 0xFF2E7D32;

    private TextView[] stepCircles;
    private TextView[] stepLabels;
    private View[] linesBefore; // connector entering step i (index 1..3 used)

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_order_detail);

        MockOrder order = (MockOrder) getIntent().getSerializableExtra(EXTRA_ORDER);
        if (order == null) {
            Log.e(TAG, "No order passed via EXTRA_ORDER — finishing.");
            Toast.makeText(this, R.string.order_detail_missing, Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        bindStepperViews();
        bindProduct(order);

        String status = order.getComputedStatus();
        applyStatusBadge(status);
        highlightStep(currentStepFor(status));
        bindStatusDescription(status);

        findViewById(R.id.btnRebuy).setOnClickListener(
                v -> openAffiliateUrl(this, order.getAffiliateUrl()));
    }

    private void bindStepperViews() {
        stepCircles = new TextView[]{
                findViewById(R.id.stepCircle1),
                findViewById(R.id.stepCircle2),
                findViewById(R.id.stepCircle3),
                findViewById(R.id.stepCircle4)
        };
        stepLabels = new TextView[]{
                findViewById(R.id.stepLabel1),
                findViewById(R.id.stepLabel2),
                findViewById(R.id.stepLabel3),
                findViewById(R.id.stepLabel4)
        };
        // linesBefore[i] is the connector leading INTO step i (steps 1..3).
        linesBefore = new View[]{
                null,
                findViewById(R.id.lineLeft2),
                findViewById(R.id.lineLeft3),
                findViewById(R.id.lineLeft4)
        };
    }

    private void bindProduct(MockOrder order) {
        ImageView ivImage = findViewById(R.id.ivOrderImage);
        TextView tvName   = findViewById(R.id.tvOrderName);
        TextView tvPrice  = findViewById(R.id.tvOrderPrice);
        TextView tvTime   = findViewById(R.id.tvOrderTime);
        TextView tvId     = findViewById(R.id.tvOrderId);

        tvName.setText(order.getProductName());

        String price = order.getPriceDisplay();
        tvPrice.setText(price != null && !price.trim().isEmpty()
                ? price
                : getString(R.string.affiliate_price_unknown));

        tvTime.setText(DateUtils.getRelativeTimeSpanString(
                order.getTimestamp(),
                System.currentTimeMillis(),
                DateUtils.MINUTE_IN_MILLIS));

        String id = order.getOrderId();
        tvId.setText(getString(R.string.order_detail_id,
                id != null ? id : getString(R.string.affiliate_price_unknown)));

        Glide.with(this)
                .load(order.getImageUrl())
                .transform(new CenterCrop(), new RoundedCorners(12))
                .placeholder(android.R.drawable.ic_menu_gallery)
                .error(android.R.drawable.ic_menu_report_image)
                .into(ivImage);
    }

    /**
     * Maps the 3 computed statuses onto the 4-step timeline. The order always
     * exists, so step 0 ("Placed") is always complete:
     * PENDING → step 1 (Confirmed), PROCESSING → step 2 (Shipping),
     * DELIVERED → step 3 (Completed).
     */
    private int currentStepFor(String status) {
        switch (status) {
            case MockOrder.STATUS_PENDING:    return 1;
            case MockOrder.STATUS_PROCESSING: return 2;
            case MockOrder.STATUS_DELIVERED:  return 3;
            default:                          return 0;
        }
    }

    /** Colours every step/connector up to and including {@code currentStep} as active. */
    private void highlightStep(int currentStep) {
        for (int i = 0; i < stepCircles.length; i++) {
            boolean reached = i <= currentStep;

            stepCircles[i].setBackgroundTintList(
                    ColorStateList.valueOf(reached ? COLOR_ACTIVE : COLOR_INACTIVE));
            stepLabels[i].setTextColor(reached ? TEXT_ACTIVE : TEXT_INACTIVE);
            // Emphasise the label of the step the order is currently at.
            stepLabels[i].setTypeface(null, i == currentStep
                    ? android.graphics.Typeface.BOLD : android.graphics.Typeface.NORMAL);

            // The connector entering step i is active once step i is reached.
            if (linesBefore[i] != null) {
                linesBefore[i].setBackgroundColor(reached ? COLOR_ACTIVE : COLOR_INACTIVE);
            }
        }
    }

    private void bindStatusDescription(String status) {
        TextView tvDesc = findViewById(R.id.tvStatusDescription);
        int descRes;
        switch (status) {
            case MockOrder.STATUS_PENDING:
                descRes = R.string.order_detail_desc_pending;
                break;
            case MockOrder.STATUS_PROCESSING:
                descRes = R.string.order_detail_desc_processing;
                break;
            default:
                descRes = R.string.order_detail_desc_delivered;
                break;
        }
        tvDesc.setText(descRes);
    }

    private void applyStatusBadge(String status) {
        TextView tvStatus = findViewById(R.id.tvOrderStatus);
        int labelRes;
        int color;
        switch (status) {
            case MockOrder.STATUS_PENDING:
                labelRes = R.string.order_status_pending;
                color = BADGE_PENDING;
                break;
            case MockOrder.STATUS_PROCESSING:
                labelRes = R.string.order_status_processing;
                color = BADGE_PROCESSING;
                break;
            default:
                labelRes = R.string.order_status_delivered;
                color = BADGE_DELIVERED;
                break;
        }
        tvStatus.setText(labelRes);
        tvStatus.setBackgroundTintList(ColorStateList.valueOf(color));
    }

    private void openAffiliateUrl(Context ctx, String url) {
        if (TextUtils.isEmpty(url)) {
            Toast.makeText(ctx, R.string.affiliate_no_url, Toast.LENGTH_SHORT).show();
            return;
        }
        try {
            ctx.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
        } catch (android.content.ActivityNotFoundException e) {
            Log.e(TAG, "No app to open " + url, e);
            Toast.makeText(ctx, R.string.affiliate_no_browser, Toast.LENGTH_SHORT).show();
        }
    }
}
