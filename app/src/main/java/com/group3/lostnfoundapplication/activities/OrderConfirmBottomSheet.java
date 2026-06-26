package com.group3.lostnfoundapplication.activities;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.resource.bitmap.CenterCrop;
import com.bumptech.glide.load.resource.bitmap.RoundedCorners;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import com.google.android.material.button.MaterialButton;
import com.group3.lostnfoundapplication.R;
import com.group3.lostnfoundapplication.models.AffiliateProduct;
import com.group3.lostnfoundapplication.models.MockOrder;
import com.group3.lostnfoundapplication.utils.OrderStore;

/**
 * Confirmation sheet shown before leaving the app for an affiliate store. It
 * previews the product, records a {@link MockOrder} locally via
 * {@link OrderStore}, then hands control back to the host (through
 * {@link OnOrderConfirmedListener}) to open the external affiliate URL.
 */
public class OrderConfirmBottomSheet extends BottomSheetDialogFragment {

    /** Implemented by the host to open the affiliate URL once the order is saved. */
    public interface OnOrderConfirmedListener {
        void onProceedToBuy(AffiliateProduct product);
    }

    private static final String ARG_PRODUCT = "arg_product";

    public static OrderConfirmBottomSheet newInstance(AffiliateProduct product) {
        OrderConfirmBottomSheet f = new OrderConfirmBottomSheet();
        Bundle b = new Bundle();
        b.putSerializable(ARG_PRODUCT, product);
        f.setArguments(b);
        return f;
    }

    private AffiliateProduct product;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.bottomsheet_order_confirm, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        Bundle args = getArguments();
        if (args != null) {
            product = (AffiliateProduct) args.getSerializable(ARG_PRODUCT);
        }
        if (product == null) {
            dismissAllowingStateLoss();
            return;
        }

        ImageView ivProduct  = view.findViewById(R.id.ivOrderProduct);
        TextView tvName      = view.findViewById(R.id.tvOrderProductName);
        TextView tvPrice     = view.findViewById(R.id.tvOrderProductPrice);
        MaterialButton btnConfirm = view.findViewById(R.id.btnOrderConfirm);
        MaterialButton btnCancel  = view.findViewById(R.id.btnOrderCancel);

        tvName.setText(product.getName());

        String price = product.getPriceDisplay();
        tvPrice.setText(price != null && !price.trim().isEmpty()
                ? price
                : getString(R.string.affiliate_price_unknown));

        Glide.with(this)
                .load(product.getImageUrl())
                .transform(new CenterCrop(), new RoundedCorners(12))
                .placeholder(android.R.drawable.ic_menu_gallery)
                .error(android.R.drawable.ic_menu_report_image)
                .into(ivProduct);

        btnCancel.setOnClickListener(v -> dismissAllowingStateLoss());
        btnConfirm.setOnClickListener(v -> confirmOrder());
    }

    private void confirmOrder() {
        if (getContext() != null) {
            OrderStore.saveOrder(getContext(), MockOrder.fromProduct(product));
        }
        if (getActivity() instanceof OnOrderConfirmedListener) {
            ((OnOrderConfirmedListener) getActivity()).onProceedToBuy(product);
        }
        dismissAllowingStateLoss();
    }
}
