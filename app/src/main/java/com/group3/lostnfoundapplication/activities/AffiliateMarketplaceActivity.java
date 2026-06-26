package com.group3.lostnfoundapplication.activities;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Log;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.group3.lostnfoundapplication.R;
import com.group3.lostnfoundapplication.adapters.AffiliateProductAdapter;
import com.group3.lostnfoundapplication.models.AffiliateProduct;
import com.group3.lostnfoundapplication.network.ApiClient;
import com.group3.lostnfoundapplication.utils.PostUiHelper;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * "LNF Shop" — a mini-marketplace of sponsored buy-it-again products for a lost
 * item's category. Reuses the product list already fetched by the post-detail
 * widget (passed via Intent), so no extra round-trip is needed to render the grid.
 *
 * <p>Tapping "Mua ngay" records the click ({@code POST /affiliate-products/:id/click},
 * for revenue tracking) and then opens the product's affiliate URL in an external
 * app/browser (Shopee/Tiki/…). The external link is opened even if the tracking
 * call fails, so the user always reaches the store.</p>
 */
public class AffiliateMarketplaceActivity extends AppCompatActivity
        implements AffiliateProductAdapter.OnProductClickListener,
        OrderConfirmBottomSheet.OnOrderConfirmedListener {

    public static final String EXTRA_CATEGORY = "affiliate_shop_category";
    /** Serializable {@code ArrayList<AffiliateProduct>} handed over from the widget. */
    public static final String EXTRA_PRODUCTS = "affiliate_shop_products";

    private static final String TAG = "AffiliateMarketplace";

    private TextView tvShopEmpty;
    private AffiliateProductAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_affiliate_marketplace);

        String category = getIntent().getStringExtra(EXTRA_CATEGORY);
        List<AffiliateProduct> products = extractProducts();

        TextView tvSubtitle      = findViewById(R.id.tvShopSubtitle);
        TextView tvBannerCategory = findViewById(R.id.tvBannerCategory);
        RecyclerView rvProducts  = findViewById(R.id.rvShopProducts);
        tvShopEmpty              = findViewById(R.id.tvShopEmpty);

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        String categoryLabel = PostUiHelper.categoryDisplayName(this, category);
        tvSubtitle.setText(getString(R.string.affiliate_shop_subtitle, categoryLabel));
        tvBannerCategory.setText(getString(R.string.affiliate_banner_category, categoryLabel));

        adapter = new AffiliateProductAdapter(R.layout.item_affiliate_product_grid, this);
        rvProducts.setLayoutManager(new GridLayoutManager(this, 2));
        rvProducts.setAdapter(adapter);

        adapter.setProducts(products);
        tvShopEmpty.setVisibility(products.isEmpty() ? View.VISIBLE : View.GONE);
    }

    @SuppressWarnings("unchecked")
    private List<AffiliateProduct> extractProducts() {
        try {
            Object extra = getIntent().getSerializableExtra(EXTRA_PRODUCTS);
            if (extra instanceof ArrayList) {
                return (ArrayList<AffiliateProduct>) extra;
            }
        } catch (ClassCastException e) {
            Log.e(TAG, "Bad products extra", e);
        }
        return new ArrayList<>();
    }

    // ── "Mua ngay" — confirm via bottom sheet, then track + open the URL ──────

    /**
     * Tapping a product opens a confirmation sheet. The actual click tracking and
     * external navigation happen in {@link #onProceedToBuy(AffiliateProduct)} once
     * the user confirms (which also records a local mock order).
     */
    @Override
    public void onProductClick(AffiliateProduct product) {
        if (product == null) return;
        OrderConfirmBottomSheet.newInstance(product)
                .show(getSupportFragmentManager(), "order_confirm");
    }

    @Override
    public void onProceedToBuy(AffiliateProduct product) {
        if (product == null) return;
        final String fallbackUrl = product.getAffiliateUrl();

        String id = product.getId();
        if (id == null || id.isEmpty()) {
            openAffiliateUrl(fallbackUrl);
            return;
        }

        ApiClient.getService().trackAffiliateClick(id).enqueue(new Callback<Map<String, Object>>() {
            @Override
            public void onResponse(@NonNull Call<Map<String, Object>> call,
                                   @NonNull Response<Map<String, Object>> response) {
                String url = fallbackUrl;
                if (response.isSuccessful() && response.body() != null) {
                    Object fromServer = response.body().get("affiliate_url");
                    if (fromServer instanceof String && !((String) fromServer).isEmpty()) {
                        url = (String) fromServer;
                    }
                } else {
                    Log.w(TAG, "track click returned " + response.code() + ", opening fallback url");
                }
                openAffiliateUrl(url);
            }

            @Override
            public void onFailure(@NonNull Call<Map<String, Object>> call, @NonNull Throwable t) {
                Log.w(TAG, "track click failed, opening fallback url", t);
                openAffiliateUrl(fallbackUrl);
            }
        });
    }

    /** Opens an external store/browser for the given affiliate URL. */
    private void openAffiliateUrl(String url) {
        if (TextUtils.isEmpty(url)) {
            Toast.makeText(this, R.string.affiliate_no_url, Toast.LENGTH_SHORT).show();
            return;
        }
        try {
            Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
            startActivity(intent);
        } catch (android.content.ActivityNotFoundException e) {
            Log.e(TAG, "No app to open " + url, e);
            Toast.makeText(this, R.string.affiliate_no_browser, Toast.LENGTH_SHORT).show();
        }
    }
}
