package com.group3.lostnfoundapplication.adapters;

import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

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
        private final TextView tvTitle, tvStatus, tvMessage, tvDate;

        ClaimViewHolder(@NonNull View itemView) {
            super(itemView);
            tvTitle   = itemView.findViewById(R.id.tvClaimPostTitle);
            tvStatus  = itemView.findViewById(R.id.tvClaimStatus);
            tvMessage = itemView.findViewById(R.id.tvClaimMessage);
            tvDate    = itemView.findViewById(R.id.tvClaimDate);
        }

        void bind(Claim claim, OnClaimClickListener listener) {
            // Post title — the /claims/my endpoint returns postId as a plain ObjectId string.
            // Show it shortened as "Post #abc123…" until populate is added.
            String postId = claim.getPostId();
            if (postId != null && postId.length() > 8) {
                tvTitle.setText("Post #" + postId.substring(postId.length() - 8).toUpperCase());
            } else {
                tvTitle.setText(postId != null ? postId : "—");
            }

            // Claim message
            String msg = claim.getMessage();
            tvMessage.setText((msg != null && !msg.isEmpty()) ? msg : "—");

            // Date
            String date = claim.getCreatedAt();
            tvDate.setText(date != null
                    ? PostUiHelper.relativeTime(itemView.getContext(), date)
                    : "—");

            // Status badge
            String status = claim.getStatus() != null ? claim.getStatus().toUpperCase() : "";
            tvStatus.setText(status);
            tvStatus.setTextColor(Color.WHITE);
            int badgeColor;
            switch (status) {
                case "SUCCESSFUL":         badgeColor = 0xFF388E3C; break; // green
                case "UNDER_VERIFICATION": badgeColor = 0xFF1976D2; break; // blue
                case "REJECTED":           badgeColor = 0xFFD32F2F; break; // red
                case "CANCELLED":          badgeColor = 0xFF757575; break; // grey
                default:                   badgeColor = 0xFFFF9800; break; // orange (PENDING)
            }
            tvStatus.getBackground().setTint(badgeColor);

            itemView.setOnClickListener(v -> {
                if (listener != null) listener.onClaimClick(claim);
            });
        }
    }
}
