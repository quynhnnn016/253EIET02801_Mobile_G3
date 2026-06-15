package com.group3.lostnfoundapplication.adapters;

import android.content.Context;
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
import com.group3.lostnfoundapplication.models.Match;
import com.group3.lostnfoundapplication.models.Post;
import com.group3.lostnfoundapplication.utils.PostUiHelper;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * RecyclerView adapter for the "Suggested matches" screen. Each card shows the
 * match score, the signed-in user's post, and the opposite-type post the
 * algorithm (or a manual link) paired it with. Tapping a card opens the matched
 * post's detail.
 *
 * <p>The two post rows reuse {@code item_match_mini_post} via {@code <include>};
 * because both includes share the same child IDs, child views are looked up
 * relative to each include's root ({@code rowMyPost} / {@code rowMatchedPost}).</p>
 */
public class MatchAdapter extends RecyclerView.Adapter<MatchAdapter.MatchViewHolder> {

    private final List<Match> items = new ArrayList<>();
    private final OnMatchClickListener clickListener;

    public interface OnMatchClickListener {
        void onMatchClick(Match match);
    }

    public MatchAdapter(OnMatchClickListener clickListener) {
        this.clickListener = clickListener;
    }

    @NonNull
    @Override
    public MatchViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_match_card, parent, false);
        return new MatchViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull MatchViewHolder holder, int position) {
        holder.bind(items.get(position), clickListener);
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    /** Clears all existing suggestions and sets a new list. */
    public void setMatches(List<Match> matches) {
        this.items.clear();
        if (matches != null) {
            this.items.addAll(matches);
        }
        notifyDataSetChanged();
    }

    static class MatchViewHolder extends RecyclerView.ViewHolder {

        private final View cardMatch;
        private final TextView tvScore;
        private final TextView tvMatchMeta;
        private final TextView tvSourceBadge;

        // "Your post" row (children of the rowMyPost include)
        private final ImageView ivMyThumb;
        private final TextView tvMyTypeBadge;
        private final TextView tvMyTitle;
        private final TextView tvMyCategory;

        // "Matched post" row (children of the rowMatchedPost include)
        private final ImageView ivMatchedThumb;
        private final TextView tvMatchedTypeBadge;
        private final TextView tvMatchedTitle;
        private final TextView tvMatchedCategory;

        MatchViewHolder(@NonNull View itemView) {
            super(itemView);
            cardMatch     = itemView.findViewById(R.id.cardMatch);
            tvScore       = itemView.findViewById(R.id.tvScore);
            tvMatchMeta   = itemView.findViewById(R.id.tvMatchMeta);
            tvSourceBadge = itemView.findViewById(R.id.tvSourceBadge);

            View rowMyPost = itemView.findViewById(R.id.rowMyPost);
            ivMyThumb     = rowMyPost.findViewById(R.id.ivMiniThumb);
            tvMyTypeBadge = rowMyPost.findViewById(R.id.tvMiniTypeBadge);
            tvMyTitle     = rowMyPost.findViewById(R.id.tvMiniTitle);
            tvMyCategory  = rowMyPost.findViewById(R.id.tvMiniCategory);

            View rowMatchedPost = itemView.findViewById(R.id.rowMatchedPost);
            ivMatchedThumb     = rowMatchedPost.findViewById(R.id.ivMiniThumb);
            tvMatchedTypeBadge = rowMatchedPost.findViewById(R.id.tvMiniTypeBadge);
            tvMatchedTitle     = rowMatchedPost.findViewById(R.id.tvMiniTitle);
            tvMatchedCategory  = rowMatchedPost.findViewById(R.id.tvMiniCategory);
        }

        void bind(Match match, OnMatchClickListener listener) {
            Context ctx = itemView.getContext();

            int score = match.getScore();
            tvScore.setText(ctx.getString(R.string.match_score_percent, score));
            tvScore.setTextColor(scoreColor(score));

            tvMatchMeta.setText(buildMeta(ctx, match));

            // Source chip
            if (match.isManual()) {
                tvSourceBadge.setText(ctx.getString(R.string.match_source_manual));
                tvSourceBadge.setBackgroundTintList(
                        ColorStateList.valueOf(Color.parseColor("#8E24AA")));
            } else {
                tvSourceBadge.setText(ctx.getString(R.string.match_source_auto));
                tvSourceBadge.setBackgroundTintList(
                        ColorStateList.valueOf(Color.parseColor("#00ACC1")));
            }

            bindMiniPost(match.getMyPost(), ivMyThumb, tvMyTypeBadge, tvMyTitle, tvMyCategory);
            bindMiniPost(match.getMatchedPost(), ivMatchedThumb, tvMatchedTypeBadge,
                    tvMatchedTitle, tvMatchedCategory);

            cardMatch.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onMatchClick(match);
                }
            });
        }

        private void bindMiniPost(Post post, ImageView thumb, TextView typeBadge,
                                  TextView title, TextView category) {
            Context ctx = itemView.getContext();
            if (post == null) {
                typeBadge.setVisibility(View.GONE);
                title.setText(R.string.detail_no_title);
                category.setText("");
                Glide.with(ctx).load((String) null)
                        .placeholder(android.R.drawable.ic_menu_gallery)
                        .into(thumb);
                return;
            }

            typeBadge.setVisibility(View.VISIBLE);
            PostUiHelper.applyTypeBadge(typeBadge, post.getType());

            title.setText(post.getTitle() != null && !post.getTitle().isEmpty()
                    ? post.getTitle()
                    : ctx.getString(R.string.detail_no_title));
            category.setText(ctx.getString(R.string.card_category,
                    PostUiHelper.categoryDisplayName(ctx, post.getCategory())));

            String imageUrl = null;
            if (post.getImageUrls() != null && !post.getImageUrls().isEmpty()) {
                imageUrl = post.getImageUrls().get(0);
            }
            Glide.with(ctx)
                    .load(imageUrl)
                    .transform(new CenterCrop(), new RoundedCorners(16))
                    .placeholder(android.R.drawable.ic_menu_gallery)
                    .error(android.R.drawable.stat_notify_error)
                    .into(thumb);
        }

        /** Builds the "{distance} · {relative time}" sub-line, omitting absent parts. */
        private String buildMeta(Context ctx, Match match) {
            StringBuilder sb = new StringBuilder();
            if (match.getDistanceKm() != null) {
                String km = String.format(Locale.getDefault(), "%.1f", match.getDistanceKm());
                sb.append(ctx.getString(R.string.match_distance, km));
            }
            String time = PostUiHelper.relativeTime(ctx, match.getCreatedAt());
            if (time != null && !time.isEmpty()) {
                if (sb.length() > 0) sb.append(" · ");
                sb.append(time);
            }
            return sb.toString();
        }

        /** Color-codes the score: high = green, medium = blue, lower = orange. */
        private int scoreColor(int score) {
            if (score >= 80) return Color.parseColor("#2E7D32");
            if (score >= 70) return Color.parseColor("#1976D2");
            return Color.parseColor("#F57C00");
        }
    }
}
