package com.group3.lostnfoundapplication.models;

import com.google.gson.annotations.SerializedName;

/**
 * A potential match (suggestion) between the signed-in user's post and an
 * opposite-type post, as returned by {@code GET /api/matches/my-suggestions}.
 *
 * <p>The backend (MatchesService.findSuggestionsByUser) returns, per suggestion:
 * <pre>{ _id, score, text_score, distance_km, source, created_at, my_post, matched_post }</pre>
 * where {@code score} / {@code text_score} are <b>integer percentages 0-100</b>
 * (already multiplied by 100 and rounded server-side), and {@code my_post} /
 * {@code matched_post} are trimmed {@link Post} objects selecting
 * {@code _id, title, post_type, category, images, location, status, metadata}.</p>
 *
 * <p>NOTE: this model was rewritten to match the real response. The earlier shape
 * (lostPostId/foundPostId/lostUserId, score as a 0..1 double) was never emitted by
 * the backend and is gone.</p>
 */
public class Match {

    /** MongoDB ObjectId string of the match document. */
    @SerializedName("_id")
    private String id;

    /** Composite match score as an integer percentage 0-100 (already ×100 server-side). */
    @SerializedName("score")
    private int score;

    /** Text-similarity sub-score as an integer percentage 0-100, or null if not computed. */
    @SerializedName("text_score")
    private Integer textScore;

    /** Distance between the two posts in km, or null when unknown / out of range (&gt;50km). */
    @SerializedName("distance_km")
    private Double distanceKm;

    /** Origin of the suggestion: "auto" (matching algorithm) or "manual" (a finder linked it). */
    @SerializedName("source")
    private String source;

    /** ISO-8601 creation timestamp. */
    @SerializedName("created_at")
    private String createdAt;

    /** The signed-in user's own post in this pairing. */
    @SerializedName("my_post")
    private Post myPost;

    /** The opposite-type post matched to {@link #myPost}. */
    @SerializedName("matched_post")
    private Post matchedPost;

    // -------------------------------------------------------------------------
    // Constructors
    // -------------------------------------------------------------------------

    public Match() { /* Required by Gson */ }

    // -------------------------------------------------------------------------
    // Getters & Setters
    // -------------------------------------------------------------------------

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public int getScore() { return score; }
    public void setScore(int score) { this.score = score; }

    public Integer getTextScore() { return textScore; }
    public void setTextScore(Integer textScore) { this.textScore = textScore; }

    public Double getDistanceKm() { return distanceKm; }
    public void setDistanceKm(Double distanceKm) { this.distanceKm = distanceKm; }

    public String getSource() { return source; }
    public void setSource(String source) { this.source = source; }

    public String getCreatedAt() { return createdAt; }
    public void setCreatedAt(String createdAt) { this.createdAt = createdAt; }

    public Post getMyPost() { return myPost; }
    public void setMyPost(Post myPost) { this.myPost = myPost; }

    public Post getMatchedPost() { return matchedPost; }
    public void setMatchedPost(Post matchedPost) { this.matchedPost = matchedPost; }

    /** True when this suggestion was created manually by a finder ({@code source == "manual"}). */
    public boolean isManual() {
        return "manual".equalsIgnoreCase(source);
    }
}
