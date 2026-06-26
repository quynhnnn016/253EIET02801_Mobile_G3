package com.group3.lostnfoundapplication.models;

import com.google.gson.annotations.SerializedName;

/**
 * A single affiliate product suggestion shown on the post-detail screen.
 * Mapped to the backend's {@code affiliate_products} MongoDB collection
 * (GET /api/affiliate-products?category=…). Field names use @SerializedName
 * to match the snake_case JSON keys produced by the seed script.
 */
public class AffiliateProduct {

    @SerializedName("_id")
    private String id;

    @SerializedName("name")
    private String name;

    @SerializedName("category")
    private String category;

    @SerializedName("image_url")
    private String imageUrl;

    @SerializedName("affiliate_url")
    private String affiliateUrl;

    @SerializedName("price_display")
    private String priceDisplay;

    @SerializedName("click_count")
    private int clickCount;

    public AffiliateProduct() { /* Required by Gson */ }

    /** Convenience constructor used by the local mock fallback. */
    public AffiliateProduct(String name, String category, String imageUrl,
                            String affiliateUrl, String priceDisplay) {
        this.name = name;
        this.category = category;
        this.imageUrl = imageUrl;
        this.affiliateUrl = affiliateUrl;
        this.priceDisplay = priceDisplay;
        this.clickCount = 0;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }

    public String getImageUrl() { return imageUrl; }
    public void setImageUrl(String imageUrl) { this.imageUrl = imageUrl; }

    public String getAffiliateUrl() { return affiliateUrl; }
    public void setAffiliateUrl(String affiliateUrl) { this.affiliateUrl = affiliateUrl; }

    public String getPriceDisplay() { return priceDisplay; }
    public void setPriceDisplay(String priceDisplay) { this.priceDisplay = priceDisplay; }

    public int getClickCount() { return clickCount; }
    public void setClickCount(int clickCount) { this.clickCount = clickCount; }
}
