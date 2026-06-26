package com.group3.lostnfoundapplication.adapters;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;
import com.group3.lostnfoundapplication.R;
import com.group3.lostnfoundapplication.models.Claim;
import com.group3.lostnfoundapplication.utils.PostUiHelper;

import java.util.ArrayList;
import java.util.List;

/**
 * Adapter for displaying the current user's submitted claims in ProfileClaimsFragment.
 * Shows: post title (via populated post), claim status badge, message, and submitted date.
 */
public class MyClaimAdapter extends RecyclerView.Adapter<MyClaimAdapter.ClaimViewHolder> {

    public interface OnClaimClickListener {
        void onClaimClick(Claim claim);
        void onShowQr(Claim claim);
        void onCancel(Claim claim);
    }

    private final List<Claim> claims = new ArrayList<>();
    private final OnClaimClickListener listener;

    public MyClaimAdapter(OnClaimClickListener listener) {
        this.listener = listener;
    }

    public void setClaims(List<Claim> data) {
        claims.clear();
        if (data != null) claims.addAll(data);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ClaimViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_my_claim_card, parent, false);
        return new ClaimViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ClaimViewHolder holder, int position) {
        holder.bind(claims.get(position), listener);
    }

    @Override
    public int getItemCount() { return claims.size(); }

    static class ClaimViewHolder extends RecyclerView.ViewHolder {
        private final TextView      tvTitle, tvStatus, tvMessage, tvDate;
        private final MaterialButton btnShowQr, btnCancel;

        ClaimViewHolder(@NonNull View itemView) {
            super(itemView);
            tvTitle    = itemView.findViewById(R.id.tvClaimPostTitle);
            tvStatus   = itemView.findViewById(R.id.tvClaimStatus);
            tvMessage  = itemView.findViewById(R.id.tvClaimMessage);
            tvDate     = itemView.findViewById(R.id.tvClaimDate);
            btnShowQr  = itemView.findViewById(R.id.btnShowQr);
            btnCancel  = itemView.findViewById(R.id.btnCancelClaim);
        }

        void bind(Claim claim, OnClaimClickListener listener) {
            Context ctx = itemView.getContext();

            // Post title — GET /claims/my populates target_post_id → { _id, title, status }.
            // Fall back to a short id reference if a non-populating endpoint is used.
            String title = claim.getPostTitle();
            if (title != null && !title.isEmpty()) {
                tvTitle.setText(title);
            } else {
                String postId = claim.getPostId();
                if (postId != null && postId.length() > 8) {
                    tvTitle.setText(ctx.getString(R.string.claim_post_ref,
                            postId.substring(postId.length() - 8).toUpperCase()));
                } else {
                    tvTitle.setText(postId != null ? postId : "—");
                }
            }

            // Claim message
            String msg = claim.getMessage();
            tvMessage.setText((msg != null && !msg.isEmpty()) ? msg : "—");

            // Date
            String date = claim.getCreatedAt();
            tvDate.setText(date != null
                    ? PostUiHelper.relativeTime(ctx, date)
                    : "—");

            // Status badge — localized label + color by status.
            String status = claim.getStatus() != null ? claim.getStatus().toUpperCase() : "";
            tvStatus.setText(claimStatusLabel(ctx, status));
            tvStatus.setTextColor(Color.WHITE);
            int badgeColor;
            switch (status) {
                case "SUCCESSFUL":         badgeColor = 0xFF388E3C; break; // green
                case "UNDER_VERIFICATION": badgeColor = 0xFF1976D2; break; // blue
                case "REJECTED":           badgeColor = 0xFFD32F2F; break; // red
                case "CANCELLED":          badgeColor = 0xFF757575; break; // grey
                default:                   badgeColor = 0xFFFF9800; break; // orange (PENDING)
            }
            tvStatus.setBackgroundTintList(ColorStateList.valueOf(badgeColor));

            // Show QR button only for SUCCESSFUL claims (Finder can display QR to Owner)
            if ("SUCCESSFUL".equals(status)) {
                btnShowQr.setVisibility(View.VISIBLE);
                btnShowQr.setOnClickListener(v -> {
                    if (listener != null) listener.onShowQr(claim);
                });
            } else {
                btnShowQr.setVisibility(View.GONE);
            }

            // Cancel is allowed by the claimant only while the claim is still live
            // (PENDING / UNDER_VERIFICATION) — matches the backend review() guard.
            if ("PENDING".equals(status) || "UNDER_VERIFICATION".equals(status)) {
                btnCancel.setVisibility(View.VISIBLE);
                btnCancel.setOnClickListener(v -> {
                    if (listener != null) listener.onCancel(claim);
                });
            } else {
                btnCancel.setVisibility(View.GONE);
                btnCancel.setOnClickListener(null);
            }

            itemView.setOnClickListener(v -> {
                if (listener != null) listener.onClaimClick(claim);
            });
        }

        /** Maps a backend claim status to a localized label, falling back to the raw value. */
        private String claimStatusLabel(Context ctx, String status) {
            switch (status) {
                case "PENDING":            return ctx.getString(R.string.claim_status_pending);
                case "UNDER_VERIFICATION": return ctx.getString(R.string.claim_status_under_verification);
                case "SUCCESSFUL":         return ctx.getString(R.string.claim_status_successful);
                case "REJECTED":           return ctx.getString(R.string.claim_status_rejected);
                case "CANCELLED":          return ctx.getString(R.string.claim_status_cancelled);
                default:                   return status;
            }
        }
    }
}
