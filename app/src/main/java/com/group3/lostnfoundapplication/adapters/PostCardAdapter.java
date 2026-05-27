package com.group3.lostnfoundapplication.adapters;

import android.content.res.ColorStateList;
import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.resource.bitmap.CenterCrop;
import com.bumptech.glide.load.resource.bitmap.RoundedCorners;
import com.group3.lostnfoundapplication.R;
import com.group3.lostnfoundapplication.models.Post;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * Reusable RecyclerView Adapter for displaying lost & found posts.
 * This adapter is designed to be shared across Home, Search, and My Posts screens.
 */
public class PostCardAdapter extends RecyclerView.Adapter<PostCardAdapter.PostViewHolder> {

    private final List<Post> postsList = new ArrayList<>();
    private final OnPostClickListener clickListener;

    /**
     * Interface to handle tap interactions on the Post Card.
     */
    public interface OnPostClickListener {
        void onPostClick(Post post);
    }

    public PostCardAdapter(OnPostClickListener clickListener) {
        this.clickListener = clickListener;
    }

    @NonNull
    @Override
    public PostViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        // [EXTENSION POINT 1: ALTERNATIVE LAYOUTS]
        // If displaying a grid layout, you could check 'viewType' and inflate a 'post_card_grid_item.xml' here instead.
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.post_card_item, parent, false);
        return new PostViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull PostViewHolder holder, int position) {
        Post post = postsList.get(position);
        holder.bind(post, clickListener);
    }

    @Override
    public int getItemCount() {
        return postsList.size();
    }

    /**
     * Clears all existing posts and sets new list.
     */
    public void setPosts(List<Post> posts) {
        this.postsList.clear();
        if (posts != null) {
            this.postsList.addAll(posts);
        }
        notifyDataSetChanged();
    }

    /**
     * Appends a batch of posts (useful for paginated loading).
     */
    public void appendPosts(List<Post> posts) {
        if (posts != null && !posts.isEmpty()) {
            int startPos = this.postsList.size();
            this.postsList.addAll(posts);
            notifyItemRangeInserted(startPos, posts.size());
        }
    }

    /**
     * Helper to clear the list (e.g. for pull-to-refresh).
     */
    public void clear() {
        int size = this.postsList.size();
        this.postsList.clear();
        notifyItemRangeRemoved(0, size);
    }

    static class PostViewHolder extends RecyclerView.ViewHolder {

        private final ImageView ivThumbnail;
        private final TextView tvTypeBadge;
        private final TextView tvStatusBadge;
        private final TextView tvTitle;
        private final TextView tvCategory;
        private final TextView tvAuthor;
        private final TextView tvPostTime;
        private final View cardPost;

        public PostViewHolder(@NonNull View itemView) {
            super(itemView);
            ivThumbnail   = itemView.findViewById(R.id.ivThumbnail);
            tvTypeBadge   = itemView.findViewById(R.id.tvTypeBadge);
            tvStatusBadge = itemView.findViewById(R.id.tvStatusBadge);
            tvTitle       = itemView.findViewById(R.id.tvTitle);
            tvCategory    = itemView.findViewById(R.id.tvCategory);
            tvAuthor      = itemView.findViewById(R.id.tvAuthor);
            tvPostTime    = itemView.findViewById(R.id.tvPostTime);
            cardPost      = itemView.findViewById(R.id.cardPost);
        }

        public void bind(Post post, OnPostClickListener listener) {
            // ── Set Title & Category ──
            // [EXTENSION POINT 2: SEARCH QUERY HIGHLIGHTING]
            // You can parse and style tvTitle with SpannableStrings to highlight searched keywords.
            tvTitle.setText(post.getTitle());
            tvCategory.setText(String.format("Danh mục: %s", getCategoryDisplayName(post.getCategory())));

            // ── Load Thumbnail (Glide) ──
            // [EXTENSION POINT 3: GLIDE IMAGE CACHING & PLACEHOLDERS]
            // We use rounded corner transformations for premium aesthetics. You can configure custom diskCacheStrategy here.
            String imageUrl = null;
            if (post.getImageUrls() != null && !post.getImageUrls().isEmpty()) {
                imageUrl = post.getImageUrls().get(0);
            }

            Glide.with(itemView.getContext())
                    .load(imageUrl)
                    .transform(new CenterCrop(), new RoundedCorners(20))
                    .placeholder(android.R.drawable.ic_menu_gallery)
                    .error(android.R.drawable.stat_notify_error)
                    .into(ivThumbnail);

            // ── Apply Type Badge (LOST: Red, FOUND: Green) ──
            String type = post.getType() != null ? post.getType().toLowerCase().trim() : "";
            if ("lost".equals(type)) {
                tvTypeBadge.setText("LOST");
                tvTypeBadge.setBackgroundTintList(ColorStateList.valueOf(Color.parseColor("#E53935"))); // Vibrant Red
            } else if ("found".equals(type)) {
                tvTypeBadge.setText("FOUND");
                tvTypeBadge.setBackgroundTintList(ColorStateList.valueOf(Color.parseColor("#4CAF50"))); // Emerald Green
            } else {
                tvTypeBadge.setText(type.toUpperCase());
                tvTypeBadge.setBackgroundTintList(ColorStateList.valueOf(Color.parseColor("#757575"))); // Default Grey
            }

            // ── Apply Status Badge (Open: Yellow/Blue, Matched: Cyan, Claimed/Closed: Grey) ──
            String status = post.getStatus() != null ? post.getStatus().toLowerCase().trim() : "";
            tvStatusBadge.setText(status.toUpperCase());
            switch (status) {
                case "open":
                    tvStatusBadge.setBackgroundTintList(ColorStateList.valueOf(Color.parseColor("#FF9800"))); // Orange-Yellow
                    tvStatusBadge.setTextColor(Color.WHITE);
                    break;
                case "matched":
                    tvStatusBadge.setBackgroundTintList(ColorStateList.valueOf(Color.parseColor("#00ACC1"))); // Teal-Cyan
                    tvStatusBadge.setTextColor(Color.WHITE);
                    break;
                case "claimed":
                    tvStatusBadge.setBackgroundTintList(ColorStateList.valueOf(Color.parseColor("#8E24AA"))); // Violet-Purple
                    tvStatusBadge.setTextColor(Color.WHITE);
                    break;
                case "closed":
                default:
                    tvStatusBadge.setBackgroundTintList(ColorStateList.valueOf(Color.parseColor("#757575"))); // Cool Gray
                    tvStatusBadge.setTextColor(Color.WHITE);
                    break;
            }

            // ── Display Author ──
            // If backend populates user object, display displayName, else construct generic layout
            if (post.getAuthor() != null && post.getAuthor().getDisplayName() != null) {
                tvAuthor.setText(post.getAuthor().getDisplayName());
            } else if (post.getAuthorId() != null && post.getAuthorId().length() > 5) {
                // Friendly fallback
                tvAuthor.setText(String.format("User_%s", post.getAuthorId().substring(0, 5)));
            } else {
                tvAuthor.setText("Ẩn danh");
            }

            // ── Display Relative Time ──
            tvPostTime.setText(getRelativeTime(post.getCreatedAt()));

            // ── Click Listener for detail page navigation ──
            cardPost.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onPostClick(post);
                }
            });

            // [EXTENSION POINT 4: QUICK ACTION BUTTONS]
            // Add onLongClickListener here or add icon click listeners inside post card for features like 'Quick Claim' or 'Bookmark'.
        }

        /**
         * Translates technical category keys to user-friendly display labels.
         */
        private String getCategoryDisplayName(String category) {
            if (category == null) return "Khác";
            switch (category.toLowerCase().trim()) {
                case "electronics": return "Thiết bị Điện tử";
                case "clothing": return "Quần áo & Phụ kiện";
                case "documents": return "Giấy tờ tùy thân";
                case "keys": return "Chìa khóa";
                case "pets": return "Thú cưng";
                case "wallets": return "Ví & Bóp tiền";
                default:
                    // Capitalize first letter
                    return category.substring(0, 1).toUpperCase() + category.substring(1);
            }
        }

        /**
         * Parses ISO-8601 date to a beautiful relative time string.
         */
        private String getRelativeTime(String isoString) {
            if (isoString == null || isoString.isEmpty()) return "vài giây trước";
            try {
                Instant instant = Instant.parse(isoString);
                long timeMs = instant.toEpochMilli();
                long now = System.currentTimeMillis();
                long diff = now - timeMs;

                if (diff < 0) diff = 0;

                long diffMinutes = diff / (60 * 1000);
                long diffHours = diff / (60 * 60 * 1000);
                long diffDays = diff / (24 * 60 * 60 * 1000);

                if (diffMinutes < 1) {
                    return "Vừa xong";
                } else if (diffMinutes < 60) {
                    return diffMinutes + " phút trước";
                } else if (diffHours < 24) {
                    return diffHours + " giờ trước";
                } else if (diffDays < 7) {
                    return diffDays + " ngày trước";
                } else {
                    DateTimeFormatter formatter = DateTimeFormatter
                            .ofPattern("dd/MM/yyyy")
                            .withZone(ZoneId.systemDefault());
                    return formatter.format(instant);
                }
            } catch (Exception e) {
                // If it fails to parse, return the date part YYYY-MM-DD
                try {
                    return isoString.split("T")[0];
                } catch (Exception ex) {
                    return "vài ngày trước";
                }
            }
        }
    }
}
