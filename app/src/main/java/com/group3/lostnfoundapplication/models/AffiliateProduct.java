package com.group3.lostnfoundapplication.models;

import com.google.gson.annotations.SerializedName;

import java.io.Serializable;

/**
 * A sponsored "buy-it-again" product surfaced by the Affiliate Suggest feature.
 *
 * <p>Backed by the real backend collection served at {@code GET /affiliate-products}
 * (owned by T3). JSON keys follow this project's snake_case convention
 * ({@code image_url}, {@code affiliate_url}, …); the Mongo id arrives as
 * {@code _id} on list endpoints and {@code id} on some responses, so both are
 * accepted.</p>
 *
 * <p>Implements {@link Serializable} so an already-loaded list can be handed to
 * {@code AffiliateMarketplaceActivity} through an Intent extra without re-fetching.</p>
 */
public class AffiliateProduct implements Serializable {

    private static final long serialVersionUID = 1L;

    @SerializedName(value = "_id", alternate = {"id"})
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
