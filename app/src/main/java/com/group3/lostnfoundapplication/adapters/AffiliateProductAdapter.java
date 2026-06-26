package com.group3.lostnfoundapplication.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.LayoutRes;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.resource.bitmap.CenterCrop;
import com.bumptech.glide.load.resource.bitmap.RoundedCorners;
import com.group3.lostnfoundapplication.R;
import com.group3.lostnfoundapplication.models.AffiliateProduct;

import java.util.ArrayList;
import java.util.List;

/**
 * Renders affiliate product cards. The same adapter backs both the horizontal
 * "Gợi ý mua lại" strip on the post-detail screen and the 2-column grid on the
 * LNF Shop screen — the caller passes the per-item layout (which only differ in
 * size and CTA label) while the bound view ids stay identical:
 * {@code ivAffiliateImage}, {@code tvAffiliateName}, {@code tvAffiliatePrice},
 * {@code btnAffiliateAction}.
 */
public class AffiliateProductAdapter
        extends RecyclerView.Adapter<AffiliateProductAdapter.ProductViewHolder> {

    /** Fired when the user taps a card or its CTA ("Xem ngay" / "Mua ngay"). */
    public interface OnProductClickListener {
        void onProductClick(AffiliateProduct product);
    }

    @LayoutRes
    private final int itemLayoutRes;
    private final OnProductClickListener listener;
    private final List<AffiliateProduct> products = new ArrayList<>();

    public AffiliateProductAdapter(@LayoutRes int itemLayoutRes, OnProductClickListener listener) {
        this.itemLayoutRes = itemLayoutRes;
        this.listener = listener;
    }

    /** Replaces the list contents. */
    public void setProducts(List<AffiliateProduct> newProducts) {
        products.clear();
        if (newProducts != null) products.addAll(newProducts);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ProductViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(itemLayoutRes, parent, false);
        return new ProductViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ProductViewHolder holder, int position) {
        holder.bind(products.get(position), listener);
    }

    @Override
    public int getItemCount() {
        return products.size();
    }

    static class ProductViewHolder extends RecyclerView.ViewHolder {

        private final ImageView ivImage;
        private final TextView tvName;
        private final TextView tvPrice;
        private final View btnAction;

        ProductViewHolder(@NonNull View itemView) {
            super(itemView);
            ivImage   = itemView.findViewById(R.id.ivAffiliateImage);
            tvName    = itemView.findViewById(R.id.tvAffiliateName);
            tvPrice   = itemView.findViewById(R.id.tvAffiliatePrice);
            btnAction = itemView.findViewById(R.id.btnAffiliateAction);
        }

        void bind(AffiliateProduct product, OnProductClickListener listener) {
            tvName.setText(product.getName());

            String price = product.getPriceDisplay();
            tvPrice.setText(price != null && !price.trim().isEmpty()
                    ? price
                    : itemView.getContext().getString(R.string.affiliate_price_unknown));

            Glide.with(itemView.getContext())
                    .load(product.getImageUrl())
                    .transform(new CenterCrop(), new RoundedCorners(16))
                    .placeholder(android.R.drawable.ic_menu_gallery)
                    .error(android.R.drawable.ic_menu_report_image)
                    .into(ivImage);

            View.OnClickListener click = v -> {
                if (listener != null) listener.onProductClick(product);
            };
            itemView.setOnClickListener(click);
            if (btnAction != null) btnAction.setOnClickListener(click);
        }
    }
}
