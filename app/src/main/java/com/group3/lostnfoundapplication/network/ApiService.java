package com.group3.lostnfoundapplication.network;

import com.group3.lostnfoundapplication.models.AffiliateProduct;
import com.group3.lostnfoundapplication.models.Claim;
import com.group3.lostnfoundapplication.models.ConfirmHandoverRequest;
import com.group3.lostnfoundapplication.models.ConfirmReturnedRequest;
import com.group3.lostnfoundapplication.models.CreateClaimRequest;
import com.group3.lostnfoundapplication.models.GenerateQrResponse;
import com.group3.lostnfoundapplication.models.LoginRequest;
import com.group3.lostnfoundapplication.models.LoginResponse;
import com.group3.lostnfoundapplication.models.MeResponse;
import com.group3.lostnfoundapplication.models.Notification;
import com.group3.lostnfoundapplication.models.UnreadCountResponse;
import com.group3.lostnfoundapplication.models.Match;
import com.group3.lostnfoundapplication.models.Post;
import com.group3.lostnfoundapplication.models.ReviewClaimRequest;
import com.group3.lostnfoundapplication.models.UpdateProfileRequest;
import com.group3.lostnfoundapplication.models.UploadResponse;
import com.group3.lostnfoundapplication.models.User;

import java.util.List;
import java.util.Map;

import okhttp3.MultipartBody;
import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.GET;
import retrofit2.http.Multipart;
import retrofit2.http.PATCH;
import retrofit2.http.POST;
import retrofit2.http.Part;
import retrofit2.http.Path;
import retrofit2.http.Query;
import retrofit2.http.QueryMap;

/**
 * Declares REST API endpoints for lost and found posts.
 * Mapped to align perfectly with your NestJS /api/posts routing structure.
 */
public interface ApiService {

    // ── Auth ──────────────────────────────────────────────────────────────────

    /** POST /auth/login — get NestJS JWT */
    @POST("auth/login")
    Call<LoginResponse> login(@Body Map<String, String> body);

    /** POST /auth/register — register new user */
    @POST("auth/register")
    Call<LoginResponse> register(@Body Map<String, String> body);

    /** POST /auth/forgot-password — request password reset */
    @POST("auth/forgot-password")
    Call<Map<String, Object>> forgotPassword(@Body Map<String, String> body);

    // ── Users ─────────────────────────────────────────────────────────────────

    /**
     * Get the profile of the currently authenticated user.
     * Endpoint: GET /me — returns { message, user: { … } } (see {@link MeResponse}).
     * NOTE: the old "users/profile" path does not exist on the backend (404).
     */
    @GET("me")
    Call<MeResponse> getProfile();

    /**
     * Update the profile of the currently authenticated user.
     * Writable fields: name, phone. Email changes require re-verification.
     * Endpoint: PATCH /me — returns { message, user: { … } } (see {@link MeResponse}).
     */
    @PATCH("me")
    Call<MeResponse> updateProfile(@Body UpdateProfileRequest request);

    // ── Posts ─────────────────────────────────────────────────────────────────

    /**
     * Get all posts. NOTE: the backend (NestJS @Controller("items")) returns the
     * full APPROVED result set in a single JSON array — there is NO server-side
     * pagination, so page/limit are sent only for forward-compatibility and are
     * currently ignored by the server.
     * Endpoint: GET /items
     */
    @GET("items")
    Call<List<Post>> getPosts(
            @Query("page") Integer page,
            @Query("limit") Integer limit
    );

    /**
     * Get a list of filtered posts using generic query filter parameters.
     * Supported keys: type (LOST|FOUND), category, location, status, q.
     * Endpoint: GET /items?type=LOST&category=electronics
     */
    @GET("items")
    Call<List<Post>> getFilteredPosts(
            @QueryMap Map<String, String> filters
    );

    /**
     * Search posts with keyword and active filters.
     * The keyword filter uses the "q" query param on the backend.
     * Endpoint: GET /items?q=wallet&type=LOST
     */
    @GET("items")
    Call<List<Post>> searchPosts(
            @QueryMap Map<String, String> filters
    );

    /**
     * Get details of a specific post by ID.
     * Endpoint: GET /items/:id
     */
    @GET("items/{id}")
    Call<Post> getPostById(
            @Path("id") String id
    );

    /**
     * Create a new post.
     * Endpoint: POST /items
     */
    @POST("items")
    Call<Map<String, Object>> createPost(
            @Body Map<String, Object> body
    );

    /**
     * Update an existing post.
     * Endpoint: PATCH /items/:id
     */
    @PATCH("items/{id}")
    Call<Post> updatePost(
            @Path("id") String id,
            @Body Map<String, Object> updates
    );

    /**
     * Get all posts created by the currently authenticated user.
     * Endpoint: GET /items/my
     */
    @GET("items/my")
    Call<List<Post>> getMyPosts();

    // ── Upload ───────────────────────────────────────────────────────────────

    /** POST /items/upload-image — upload 1 ảnh lên Cloudinary, trả về { url, publicId } */
    @Multipart
    @POST("items/upload-image")
    Call<UploadResponse> uploadImage(@Part MultipartBody.Part file);

    // ── Claims ────────────────────────────────────────────────────────────────

    /** POST /claims — Submit a new claim for a post */
    @POST("claims")
    Call<Claim> createClaim(@Body CreateClaimRequest request);

    /** GET /claims?post_id={postId} — Fetch all claims for a specific post */
    @GET("claims")
    Call<List<Claim>> getClaimsByPost(@Query("post_id") String postId);

    /**
     * GET /claims/my — Fetch all claims submitted by the currently authenticated user.
     * Used in the Profile → My Claims tab.
     */
    @GET("claims/my")
    Call<List<Claim>> getMyClaims();

    /**
     * PATCH /claims/:id/review — Accept / reject / cancel a claim.
     * Use {@link ReviewClaimRequest#ACTION_ACCEPT}, _REJECT, or _CANCEL as the action value.
     * On ACCEPT the returned Claim includes a populated "claimant_user" object
     * with email and phone for the handover contact card (Task 6 UI).
     */
    @PATCH("claims/{id}/review")
    Call<Claim> reviewClaim(@Path("id") String id, @Body ReviewClaimRequest request);

    /**
     * POST /claims/:id/generate-qr — Finder generates a QR token (stored server-side).
     * Returns { qr_token, expires_at }. The token is displayed as a QR code by the Finder
     * and manually entered (last 6 chars) or bypassed by the Owner during handover.
     */
    @POST("claims/{id}/generate-qr")
    Call<GenerateQrResponse> generateQr(@Path("id") String claimId);

    /**
     * POST /claims/:id/confirm-handover — Owner submits the QR token to confirm handover.
     * Backend validates token, sets Claim → RETURNED, Post → "returned".
     * For demo bypass, pass token = "BYPASS_DEMO".
     */
    @POST("claims/{id}/confirm-handover")
    Call<Claim> confirmHandover(@Path("id") String claimId, @Body ConfirmHandoverRequest request);

    /**
     * PATCH /claims/:id/confirm-return — Owner confirms the item was physically returned.
     * Sets Claim status → RETURNED and Post status → "returned".
     * If the backend uses a different path (e.g. PATCH /items/:id), call updatePost() instead
     * with {"status": "returned"} and remove this declaration.
     */
    @PATCH("claims/{id}/confirm-return")
    Call<Claim> confirmReturn(@Path("id") String claimId, @Body ConfirmReturnedRequest request);

    /**
     * GET /claims/:id — Fetch a single claim by ID with full claimant_user populated.
     * Used after Accept to refresh contact info if the PATCH response doesn't include it.
     */
    @GET("claims/{id}")
    Call<Claim> getClaimById(@Path("id") String claimId);

    // ── Matches (suggestions) ───────────────────────────────────────────────

    /**
     * GET /matches/my-suggestions — potential LOST&#8596;FOUND matches for the
     * signed-in user's APPROVED posts. The backend already filters to score &gt;= 60
     * and sorts by score descending; each item carries {@code my_post} +
     * {@code matched_post} (see {@link com.group3.lostnfoundapplication.models.Match}).
     */
    @GET("matches/my-suggestions")
    Call<List<Match>> getMySuggestions();

    // ── Notifications ────────────────────────────────────────────────────────

    /** GET /notifications — list all notifications for the current user. */
    @GET("notifications")
    Call<List<Notification>> getNotifications();

    /** GET /notifications/unread-count — returns { count: N }. */
    @GET("notifications/unread-count")
    Call<UnreadCountResponse> getUnreadCount();

    /** PATCH /notifications/:id/read — mark a single notification as read. */
    @PATCH("notifications/{id}/read")
    Call<Notification> markNotificationRead(@Path("id") String id);

    /** PATCH /notifications/mark-all-read — mark all notifications as read. */
    @PATCH("notifications/mark-all-read")
    Call<Map<String, Object>> markAllRead();

    // ── Affiliate products ─────────────────────────────────────────────────────

    /**
     * GET /affiliate-products?category=… — sponsored product suggestions read from
     * the backend's {@code affiliate_products} collection, filtered by item category
     * (wallets, electronics, keys, bags, documents, pets …). Shown as a horizontal
     * carousel on the post-detail screen. If the collection has no rows for the
     * category, the app falls back to a local hard-coded list (see
     * {@code PostDetailActivity#getMockAffiliateProducts}).
     */
    @GET("affiliate-products")
    Call<List<AffiliateProduct>> getAffiliateProducts(@Query("category") String category);
}
