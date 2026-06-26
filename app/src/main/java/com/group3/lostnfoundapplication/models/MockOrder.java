package com.group3.lostnfoundapplication.models;

import com.google.gson.annotations.SerializedName;

import java.io.Serializable;
import java.util.UUID;

/**
 * A locally-simulated (mock) purchase created when the user proceeds to buy an
 * affiliate product. There is no real order backend — these are stored on-device
 * (see {@link com.group3.lostnfoundapplication.utils.OrderStore}) purely to give
 * the demo a believable "my orders" history.
 *
 * <p>The order status is not persisted as a fixed value; it is derived from how
 * much time has passed since {@link #timestamp} via {@link #getComputedStatus()}
 * so an order visibly moves PENDING → PROCESSING → DELIVERED on its own.</p>
 */
public class MockOrder implements Serializable {

    private static final long serialVersionUID = 1L;

    // ── Computed status values ────────────────────────────────────────────────
    public static final String STATUS_PENDING    = "PENDING";
    public static final String STATUS_PROCESSING = "PROCESSING";
    public static final String STATUS_DELIVERED  = "DELIVERED";

    /** Order moves to PROCESSING after this many ms. */
    private static final long PROCESSING_AFTER_MS = 30_000L;       // 30s
    /** Order moves to DELIVERED after this many ms. */
    private static final long DELIVERED_AFTER_MS  = 2 * 60_000L;   // 2 min

    @SerializedName("order_id")
    private String orderId;

    @SerializedName("product_id")
    private String productId;

    @SerializedName("product_name")
    private String productName;

    @SerializedName("image_url")
    private String imageUrl;

    @SerializedName("price_display")
    private String priceDisplay;

    @SerializedName("affiliate_url")
    private String affiliateUrl;

    @SerializedName("category")
    private String category;

    @SerializedName("timestamp")
    private long timestamp;

    /** Reserved for forward-compat (e.g. a cancelled/refunded flag); 0 = normal. */
    @SerializedName("status_code")
    private int statusCode;

    public MockOrder() { /* Required by Gson */ }

    /** Builds a fresh order (new UUID + current time) from an affiliate product. */
    public static MockOrder fromProduct(AffiliateProduct p) {
        MockOrder o = new MockOrder();
        o.orderId      = UUID.randomUUID().toString();
        o.productId    = p != null ? p.getId() : null;
        o.productName  = p != null ? p.getName() : null;
        o.imageUrl     = p != null ? p.getImageUrl() : null;
        o.priceDisplay = p != null ? p.getPriceDisplay() : null;
        o.affiliateUrl = p != null ? p.getAffiliateUrl() : null;
        o.category     = p != null ? p.getCategory() : null;
        o.timestamp    = System.currentTimeMillis();
        o.statusCode   = 0;
        return o;
    }

    /**
     * Derives the order status from elapsed time since creation:
     * &lt;30s → PENDING, 30s–2min → PROCESSING, &gt;2min → DELIVERED.
     */
    public String getComputedStatus() {
        long elapsed = System.currentTimeMillis() - timestamp;
        if (elapsed < PROCESSING_AFTER_MS) return STATUS_PENDING;
        if (elapsed < DELIVERED_AFTER_MS)  return STATUS_PROCESSING;
        return STATUS_DELIVERED;
    }

    public String getOrderId() { return orderId; }
    public void setOrderId(String orderId) { this.orderId = orderId; }

    public String getProductId() { return productId; }
    public void setProductId(String productId) { this.productId = productId; }

    public String getProductName() { return productName; }
    public void setProductName(String productName) { this.productName = productName; }

    public String getImageUrl() { return imageUrl; }
    public void setImageUrl(String imageUrl) { this.imageUrl = imageUrl; }

    public String getPriceDisplay() { return priceDisplay; }
    public void setPriceDisplay(String priceDisplay) { this.priceDisplay = priceDisplay; }

    public String getAffiliateUrl() { return affiliateUrl; }
    public void setAffiliateUrl(String affiliateUrl) { this.affiliateUrl = affiliateUrl; }

    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }

    public long getTimestamp() { return timestamp; }
    public void setTimestamp(long timestamp) { this.timestamp = timestamp; }

    public int getStatusCode() { return statusCode; }
    public void setStatusCode(int statusCode) { this.statusCode = statusCode; }
}
