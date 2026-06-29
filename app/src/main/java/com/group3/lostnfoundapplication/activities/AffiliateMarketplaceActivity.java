package com.group3.lostnfoundapplication.activities;

import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.util.Log;
import android.view.View;
import android.view.animation.LinearInterpolator;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.browser.customtabs.CustomTabColorSchemeParams;
import androidx.browser.customtabs.CustomTabsIntent;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.group3.lostnfoundapplication.R;
import com.group3.lostnfoundapplication.adapters.AffiliateProductAdapter;
import com.group3.lostnfoundapplication.models.AffiliateProduct;
import com.group3.lostnfoundapplication.network.ApiClient;
import com.group3.lostnfoundapplication.utils.AffiliateUtils;
import com.group3.lostnfoundapplication.utils.PostUiHelper;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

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
    /** Keyword for relevance ranking (Smart Suggest), carried over from the post. */
    public static final String EXTRA_KEYWORD = "affiliate_shop_keyword";

    private static final String TAG = "AffiliateMarketplace";

    /** How long the skeleton placeholder is shown before revealing the grid. */
    private static final long SKELETON_DURATION_MS = 700L;

    private AffiliateProductAdapter adapter;

    private RecyclerView rvProducts;
    private View skeletonShop;
    private View emptyShop;
    private TextView tvShopEmpty;
    private View btnResetFilter;
    private EditText etSearch;
    private ChipGroup chipGroup;

    /** Full, unfiltered list — the source of truth for client-side filtering. */
    private final List<AffiliateProduct> originalList = new ArrayList<>();
    /** Selected category chip tag ("all" + backend category keys). */
    private String selectedCategory = "all";
    private String searchText = "";
    /** Base keyword from the originating post; used for relevance when search is empty. */
    private String baseKeyword = "";

    private ObjectAnimator skeletonAnimator;
    private final Handler handler = new Handler(Looper.getMainLooper());

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_affiliate_marketplace);

        String category = getIntent().getStringExtra(EXTRA_CATEGORY);
        baseKeyword = getIntent().getStringExtra(EXTRA_KEYWORD);
        if (baseKeyword == null) baseKeyword = "";
        List<AffiliateProduct> products = extractProducts();

        TextView tvSubtitle      = findViewById(R.id.tvShopSubtitle);
        TextView tvBannerCategory = findViewById(R.id.tvBannerCategory);
        rvProducts    = findViewById(R.id.rvShopProducts);
        skeletonShop  = findViewById(R.id.skeletonShop);
        emptyShop     = findViewById(R.id.emptyShop);
        tvShopEmpty   = findViewById(R.id.tvShopEmpty);
        btnResetFilter = findViewById(R.id.btnResetFilter);
        etSearch      = findViewById(R.id.etShopSearch);
        chipGroup     = findViewById(R.id.chipGroupCategory);

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        String categoryLabel = PostUiHelper.categoryDisplayName(this, category);
        tvSubtitle.setText(getString(R.string.affiliate_shop_subtitle, categoryLabel));
        tvBannerCategory.setText(getString(R.string.affiliate_banner_category, categoryLabel));

        adapter = new AffiliateProductAdapter(R.layout.item_affiliate_product_grid, this);
        rvProducts.setLayoutManager(new GridLayoutManager(this, 2));
        rvProducts.setAdapter(adapter);

        originalList.clear();
        originalList.addAll(products);

        setupFilters();

        // Brief skeleton loading state, then reveal the (already-loaded) grid.
        showSkeleton();
        handler.postDelayed(() -> {
            hideSkeleton();
            applyFilter();
        }, SKELETON_DURATION_MS);
    }

    // ── Filtering (search text + category chip, client-side) ──────────────────

    private void setupFilters() {
        etSearch.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) { }
            @Override public void afterTextChanged(Editable s) {
                searchText = s.toString().trim().toLowerCase(Locale.getDefault());
                applyFilter();
            }
        });

        chipGroup.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds.isEmpty()) {
                // Keep "All" selected so a category is always active.
                ((Chip) findViewById(R.id.chipAll)).setChecked(true);
                return;
            }
            Chip checked = findViewById(checkedIds.get(0));
            Object tag = checked != null ? checked.getTag() : null;
            selectedCategory = tag != null ? tag.toString() : "all";
            applyFilter();
        });

        btnResetFilter.setOnClickListener(v -> resetFilters());
    }

    private void resetFilters() {
        etSearch.setText("");
        searchText = "";
        selectedCategory = "all";
        ((Chip) findViewById(R.id.chipAll)).setChecked(true);
        applyFilter();
    }

    /** Applies the current category chip + search text against {@link #originalList}. */
    private void applyFilter() {
        List<AffiliateProduct> filtered = new ArrayList<>();
        for (AffiliateProduct p : originalList) {
            if (!matchesCategory(p)) continue;
            if (!matchesSearch(p)) continue;
            filtered.add(p);
        }

        // Rank by relevance: the search box (when typed) takes priority as the
        // keyword, otherwise fall back to the post's keyword. Top 2 get the badge.
        String keyword = !searchText.isEmpty() ? searchText : baseKeyword;
        List<AffiliateProduct> ranked = AffiliateUtils.sortByRelevance(filtered, keyword);
        Set<String> topIds = AffiliateUtils.topProductIds(ranked, 2);

        adapter.setProducts(ranked, topIds);
        updateEmptyState(ranked.isEmpty());
    }

    private boolean matchesCategory(AffiliateProduct p) {
        if ("all".equals(selectedCategory)) return true;
        String cat = p.getCategory();
        return cat != null && selectedCategory.equalsIgnoreCase(cat.trim());
    }

    private boolean matchesSearch(AffiliateProduct p) {
        if (searchText.isEmpty()) return true;
        String name = p.getName();
        return name != null && name.toLowerCase(Locale.getDefault()).contains(searchText);
    }

    private void updateEmptyState(boolean isEmpty) {
        if (!isEmpty) {
            emptyShop.setVisibility(View.GONE);
            rvProducts.setVisibility(View.VISIBLE);
            return;
        }
        rvProducts.setVisibility(View.GONE);
        emptyShop.setVisibility(View.VISIBLE);

        boolean filterActive = !searchText.isEmpty() || !"all".equals(selectedCategory);
        tvShopEmpty.setText(filterActive ? R.string.affiliate_empty_search : R.string.affiliate_empty);
        // The reset button only helps when a filter is hiding results.
        btnResetFilter.setVisibility(filterActive ? View.VISIBLE : View.GONE);
    }

    // ── Skeleton loading (animated alpha placeholder) ─────────────────────────

    private void showSkeleton() {
        rvProducts.setVisibility(View.GONE);
        emptyShop.setVisibility(View.GONE);
        skeletonShop.setVisibility(View.VISIBLE);

        skeletonAnimator = ObjectAnimator.ofFloat(skeletonShop, "alpha", 1f, 0.4f);
        skeletonAnimator.setDuration(650L);
        skeletonAnimator.setRepeatMode(ValueAnimator.REVERSE);
        skeletonAnimator.setRepeatCount(ValueAnimator.INFINITE);
        skeletonAnimator.setInterpolator(new LinearInterpolator());
        skeletonAnimator.start();
    }

    private void hideSkeleton() {
        if (skeletonAnimator != null) {
            skeletonAnimator.cancel();
            skeletonAnimator = null;
        }
        skeletonShop.setAlpha(1f);
        skeletonShop.setVisibility(View.GONE);
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        if (skeletonAnimator != null) {
            skeletonAnimator.cancel();
            skeletonAnimator = null;
        }
        super.onDestroy();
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
            CustomTabsIntent.Builder builder = new CustomTabsIntent.Builder();
            CustomTabColorSchemeParams params = new CustomTabColorSchemeParams.Builder()
                    .setToolbarColor(ContextCompat.getColor(this, R.color.primary))
                    .build();
            builder.setDefaultColorSchemeParams(params);
            builder.setShowTitle(true);
            
            CustomTabsIntent customTabsIntent = builder.build();
            customTabsIntent.launchUrl(this, Uri.parse(url));
        } catch (Exception e) {
            Log.e(TAG, "Failed to open Custom Tabs for " + url, e);
            // Fallback to standard browser
            try {
                Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
                startActivity(intent);
            } catch (android.content.ActivityNotFoundException ex) {
                Log.e(TAG, "No app to open " + url, ex);
                Toast.makeText(this, R.string.affiliate_no_browser, Toast.LENGTH_SHORT).show();
            }
        }
    }
}
