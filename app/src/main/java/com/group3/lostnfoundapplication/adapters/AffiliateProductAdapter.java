package com.group3.lostnfoundapplication.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.group3.lostnfoundapplication.R;
import com.group3.lostnfoundapplication.models.AffiliateProduct;

import java.util.ArrayList;
import java.util.List;

/**
 * Horizontal RecyclerView adapter for affiliate-product suggestions on the
 * post-detail screen. Tapping a card hands the product back to the activity
 * (which opens its affiliate URL).
 */
public class AffiliateProductAdapter
        extends RecyclerView.Adapter<AffiliateProductAdapter.ProductViewHolder> {

    private final List<AffiliateProduct> products = new ArrayList<>();
    private final OnProductClickListener clickListener;

    public interface OnProductClickListener {
        void onProductClick(AffiliateProduct product);
    }

    public AffiliateProductAdapter(OnProductClickListener clickListener) {
        this.clickListener = clickListener;
    }

    @NonNull
    @Override
    public ProductViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_affiliate_product, parent, false);
        return new ProductViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ProductViewHolder holder, int position) {
        holder.bind(products.get(position), clickListener);
    }

    @Override
    public int getItemCount() {
        return products.size();
    }

    /** Replaces the full product list. */
    public void setProducts(List<AffiliateProduct> list) {
        this.products.clear();
        if (list != null) {
            this.products.addAll(list);
        }
        notifyDataSetChanged();
    }

    static class ProductViewHolder extends RecyclerView.ViewHolder {

        private final ImageView ivImage;
        private final TextView tvName;
        private final TextView tvPrice;

        ProductViewHolder(@NonNull View itemView) {
            super(itemView);
            ivImage = itemView.findViewById(R.id.ivAffiliateImage);
            tvName  = itemView.findViewById(R.id.tvAffiliateName);
            tvPrice = itemView.findViewById(R.id.tvAffiliatePrice);
        }

        void bind(AffiliateProduct product, OnProductClickListener listener) {
            tvName.setText(product.getName() != null ? product.getName() : "");
            tvPrice.setText(product.getPriceDisplay() != null ? product.getPriceDisplay() : "");

            String imageUrl = product.getImageUrl();
            if (imageUrl != null && !imageUrl.trim().isEmpty()) {
                Glide.with(itemView.getContext())
                        .load(imageUrl)
                        .placeholder(android.R.drawable.ic_menu_gallery)
                        .error(android.R.drawable.ic_menu_gallery)
                        .into(ivImage);
            } else {
                ivImage.setImageResource(android.R.drawable.ic_menu_gallery);
            }

            itemView.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onProductClick(product);
                }
            });
        }
    }
}
