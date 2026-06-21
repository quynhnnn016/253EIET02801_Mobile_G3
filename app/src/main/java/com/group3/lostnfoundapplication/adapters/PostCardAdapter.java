package com.group3.lostnfoundapplication.adapters;

import android.content.res.ColorStateList;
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
import com.group3.lostnfoundapplication.utils.PostUiHelper;
import com.group3.lostnfoundapplication.utils.SubscriptionUtils;

import java.util.ArrayList;
import java.util.List;

/**
 * Reusable RecyclerView Adapter for displaying lost &amp; found posts.
 * Shared across Home, Search, and My Posts screens.
 *
 * <p>Cards intentionally do NOT show the poster name (list endpoints don't return
 * it; it's shown on the detail screen) and hide the status badge for APPROVED
 * posts (an "Open" badge in a feed of approved posts is redundant).</p>
 */
public class PostCardAdapter extends RecyclerView.Adapter<PostCardAdapter.PostViewHolder> {

    private final List<Post> postsList = new ArrayList<>();
    private final OnPostClickListener clickListener;

    public interface OnPostClickListener {
        void onPostClick(Post post);
    }

    public PostCardAdapter(OnPostClickListener clickListener) {
        this.clickListener = clickListener;
    }

    @NonNull
    @Override
    public PostViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.post_card_item, parent, false);
        return new PostViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull PostViewHolder holder, int position) {
        holder.bind(postsList.get(position), clickListener);
    }

    @Override
    public int getItemCount() {
        return postsList.size();
    }

    /** Clears all existing posts and sets a new list. */
    public void setPosts(List<Post> posts) {
        this.postsList.clear();
        if (posts != null) {
            this.postsList.addAll(posts);
        }
        notifyDataSetChanged();
    }

    /** Appends a batch of posts (useful for paginated loading). */
    public void appendPosts(List<Post> posts) {
        if (posts != null && !posts.isEmpty()) {
            int startPos = this.postsList.size();
            this.postsList.addAll(posts);
            notifyItemRangeInserted(startPos, posts.size());
        }
    }

    /** Clears the list (e.g. for pull-to-refresh). */
    public void clear() {
        int size = this.postsList.size();
        this.postsList.clear();
        notifyItemRangeRemoved(0, size);
    }

    static class PostViewHolder extends RecyclerView.ViewHolder {

        private final ImageView ivThumbnail;
        private final TextView tvTypeBadge;
        private final TextView tvStatusBadge;
        private final TextView tvAuthorTierBadge;
        private final TextView tvTitle;
        private final TextView tvCategory;
        private final TextView tvPostTime;
        private final View cardPost;

        public PostViewHolder(@NonNull View itemView) {
            super(itemView);
            ivThumbnail       = itemView.findViewById(R.id.ivThumbnail);
            tvTypeBadge       = itemView.findViewById(R.id.tvTypeBadge);
            tvStatusBadge     = itemView.findViewById(R.id.tvStatusBadge);
            tvAuthorTierBadge = itemView.findViewById(R.id.tvAuthorTierBadge);
            tvTitle           = itemView.findViewById(R.id.tvTitle);
            tvCategory        = itemView.findViewById(R.id.tvCategory);
            tvPostTime        = itemView.findViewById(R.id.tvPostTime);
            cardPost          = itemView.findViewById(R.id.cardPost);
        }

        public void bind(Post post, OnPostClickListener listener) {
            tvTitle.setText(post.getTitle());
            tvCategory.setText(itemView.getContext()
                    .getString(R.string.card_category,
                            PostUiHelper.categoryDisplayName(itemView.getContext(), post.getCategory())));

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

            PostUiHelper.applyTypeBadge(tvTypeBadge, post.getType());
            // Hide the status badge for APPROVED posts (redundant in the feed).
            PostUiHelper.applyStatusBadge(tvStatusBadge, post.getStatus(), true);

            // Poster tier badge (PRO/PREMIUM) — only when the author is populated
            // with a paid subscription_tier (needs T3 to include it in the list).
            String authorTier = post.getAuthor() != null
                    ? post.getAuthor().getSubscriptionTier() : null;
            if (SubscriptionUtils.isPaid(authorTier)) {
                String norm = SubscriptionUtils.normalize(authorTier);
                tvAuthorTierBadge.setVisibility(View.VISIBLE);
                tvAuthorTierBadge.setText("★ " + norm);
                tvAuthorTierBadge.setBackgroundTintList(
                        ColorStateList.valueOf(SubscriptionUtils.badgeColor(norm)));
            } else {
                tvAuthorTierBadge.setVisibility(View.GONE);
            }

            tvPostTime.setText(PostUiHelper.relativeTime(itemView.getContext(), post.getCreatedAt()));

            cardPost.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onPostClick(post);
                }
            });
        }
    }
}
