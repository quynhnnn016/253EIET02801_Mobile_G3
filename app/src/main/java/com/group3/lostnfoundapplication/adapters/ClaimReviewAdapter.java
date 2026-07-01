package com.group3.lostnfoundapplication.adapters;

import android.content.res.ColorStateList;
import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.resource.bitmap.CenterCrop;
import com.bumptech.glide.load.resource.bitmap.RoundedCorners;
import com.google.android.material.button.MaterialButton;
import com.group3.lostnfoundapplication.R;
import com.group3.lostnfoundapplication.models.Claim;
import com.group3.lostnfoundapplication.utils.PostUiHelper;

import java.util.ArrayList;
import java.util.List;

/**
 * RecyclerView adapter for the poster's claim-review list (one card per claim
 * submitted against a post). Renders the claimant name, evidence message and
 * proof photo, and exposes Accept / Reject callbacks.
 *
 * <p>Action buttons are only shown for <i>actionable</i> claims (PENDING /
 * UNDER_VERIFICATION). Terminal claims (SUCCESSFUL / REJECTED / CANCELLED) just
 * display their final status badge.</p>
 */
public class ClaimReviewAdapter extends RecyclerView.Adapter<ClaimReviewAdapter.ClaimViewHolder> {

    /** Callbacks fired when the poster taps an action on a specific claim. */
    public interface OnClaimActionListener {
        void onAccept(Claim claim);
        void onReject(Claim claim);
    }

    /** Callback fired when the poster taps the claim card body (navigate to the post). */
    public interface OnClaimItemClickListener {
        void onClaimClick(Claim claim);
    }

    private final List<Claim> claims = new ArrayList<>();
    private final OnClaimActionListener listener;
    private OnClaimItemClickListener itemClickListener;

    public ClaimReviewAdapter(OnClaimActionListener listener) {
        this.listener = listener;
    }

    /** Optional: set to enable tapping a claim card to open the linked post. */
    public void setOnClaimItemClickListener(OnClaimItemClickListener itemClickListener) {
        this.itemClickListener = itemClickListener;
    }

    @NonNull
    @Override
    public ClaimViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_claim_card, parent, false);
        return new ClaimViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ClaimViewHolder holder, int position) {
        holder.bind(claims.get(position), listener, itemClickListener);
    }

    @Override
    public int getItemCount() {
        return claims.size();
    }

    /** Replaces the list contents. */
    public void setClaims(List<Claim> newClaims) {
        claims.clear();
        if (newClaims != null) {
            claims.addAll(newClaims);
        }
        notifyDataSetChanged();
    }

    static class ClaimViewHolder extends RecyclerView.ViewHolder {

        private final TextView tvClaimantName;
        private final TextView tvStatusBadge;
        private final TextView tvMessage;
        private final TextView tvTime;
        private final View cardProofImage;
        private final ImageView ivProof;
        private final LinearLayout layoutActions;
        private final MaterialButton btnAccept;
        private final MaterialButton btnReject;

        ClaimViewHolder(@NonNull View itemView) {
            super(itemView);
            tvClaimantName = itemView.findViewById(R.id.tvClaimantName);
            tvStatusBadge  = itemView.findViewById(R.id.tvClaimStatusBadge);
            tvMessage      = itemView.findViewById(R.id.tvClaimMessage);
            tvTime         = itemView.findViewById(R.id.tvClaimTime);
            cardProofImage = itemView.findViewById(R.id.cardProofImage);
            ivProof        = itemView.findViewById(R.id.ivClaimProof);
            layoutActions  = itemView.findViewById(R.id.layoutClaimActions);
            btnAccept      = itemView.findViewById(R.id.btnAcceptClaim);
            btnReject      = itemView.findViewById(R.id.btnRejectClaim);
        }

        void bind(Claim claim, OnClaimActionListener listener,
                   OnClaimItemClickListener itemClickListener) {
            // Tapping the card body navigates to the linked post (if postId is available).
            if (itemClickListener != null) {
                itemView.setOnClickListener(v -> itemClickListener.onClaimClick(claim));
            } else {
                itemView.setOnClickListener(null);
            }

            // Claimant name — falls back gracefully if the backend didn't populate it.
            String name = claim.getClaimantName();
            tvClaimantName.setText(name != null && !name.trim().isEmpty()
                    ? name
                    : itemView.getContext().getString(R.string.detail_author_anonymous));

            // Evidence message / description.
            String message = claim.getMessage();
            if (message != null && !message.trim().isEmpty()) {
                tvMessage.setVisibility(View.VISIBLE);
                tvMessage.setText(message);
            } else {
                tvMessage.setVisibility(View.GONE);
            }

            // Proof photo — hidden entirely when the claim has no image.
            String proofUrl = claim.getImageProofUrl();
            if (proofUrl != null && !proofUrl.trim().isEmpty()) {
                cardProofImage.setVisibility(View.VISIBLE);
                Glide.with(itemView.getContext())
                        .load(proofUrl)
                        .transform(new CenterCrop(), new RoundedCorners(20))
                        .placeholder(android.R.drawable.ic_menu_gallery)
                        .error(android.R.drawable.stat_notify_error)
                        .into(ivProof);
            } else {
                cardProofImage.setVisibility(View.GONE);
            }

            tvTime.setText(PostUiHelper.relativeTime(itemView.getContext(), claim.getCreatedAt()));

            applyStatusBadge(claim.getStatus());

            // Only PENDING / UNDER_VERIFICATION claims can be acted upon.
            if (isActionable(claim.getStatus())) {
                layoutActions.setVisibility(View.VISIBLE);
                btnAccept.setOnClickListener(v -> {
                    if (listener != null) listener.onAccept(claim);
                });
                btnReject.setOnClickListener(v -> {
                    if (listener != null) listener.onReject(claim);
                });
            } else {
                layoutActions.setVisibility(View.GONE);
                btnAccept.setOnClickListener(null);
                btnReject.setOnClickListener(null);
            }
        }

        private boolean isActionable(String status) {
            String s = status != null ? status.toUpperCase().trim() : "";
            return "PENDING".equals(s) || "UNDER_VERIFICATION".equals(s);
        }

        /** Maps a claim status to a localized label + color on the badge. */
        private void applyStatusBadge(String status) {
            String s = status != null ? status.toUpperCase().trim() : "";
            tvStatusBadge.setTextColor(Color.WHITE);

            String label;
            String color;
            switch (s) {
                case "PENDING":
                    label = itemView.getContext().getString(R.string.claim_status_pending);
                    color = "#00ACC1";
                    break;
                case "UNDER_VERIFICATION":
                    label = itemView.getContext().getString(R.string.claim_status_under_verification);
                    color = "#FF9800";
                    break;
                case "SUCCESSFUL":
                    label = itemView.getContext().getString(R.string.claim_status_successful);
                    color = "#43A047";
                    break;
                case "REJECTED":
                    label = itemView.getContext().getString(R.string.claim_status_rejected);
                    color = "#E53935";
                    break;
                case "CANCELLED":
                    label = itemView.getContext().getString(R.string.claim_status_cancelled);
                    color = "#757575";
                    break;
                default:
                    label = s.isEmpty() ? "—" : s;
                    color = "#757575";
            }
            tvStatusBadge.setText(label);
            tvStatusBadge.setBackgroundTintList(ColorStateList.valueOf(Color.parseColor(color)));
        }
    }
}
