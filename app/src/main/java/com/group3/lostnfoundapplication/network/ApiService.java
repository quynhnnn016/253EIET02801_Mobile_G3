package com.group3.lostnfoundapplication.network;

import com.group3.lostnfoundapplication.models.AffiliateProduct;
import com.group3.lostnfoundapplication.models.BroadcastCustomersResponse;
import com.group3.lostnfoundapplication.models.BroadcastRequest;
import com.group3.lostnfoundapplication.models.BroadcastSendResponse;
import com.group3.lostnfoundapplication.models.Claim;
import com.group3.lostnfoundapplication.models.ConversationsResponse;
import com.group3.lostnfoundapplication.models.DirectConversationResponse;
import com.group3.lostnfoundapplication.models.MarkReadResponse;
import com.group3.lostnfoundapplication.models.MessagesPageResponse;
import com.group3.lostnfoundapplication.models.SendMessageResponse;
import com.group3.lostnfoundapplication.models.CreateClaimRequest;
import com.group3.lostnfoundapplication.models.GenerateQrResponse;
import com.group3.lostnfoundapplication.models.LoginRequest;
import com.group3.lostnfoundapplication.models.LoginResponse;
import com.group3.lostnfoundapplication.models.Notification;
import com.group3.lostnfoundapplication.models.NotificationResponse;
import com.group3.lostnfoundapplication.models.UnreadCountResponse;
import com.group3.lostnfoundapplication.models.Match;
import com.group3.lostnfoundapplication.models.Post;
import com.group3.lostnfoundapplication.models.ReviewClaimRequest;
import com.group3.lostnfoundapplication.models.UpdateProfileRequest;
import com.group3.lostnfoundapplication.models.UpgradeSubscriptionRequest;
import com.group3.lostnfoundapplication.models.UploadResponse;
import com.group3.lostnfoundapplication.models.User;

import java.util.List;
import java.util.Map;

import okhttp3.MultipartBody;
import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.GET;
import retrofit2.http.HTTP;
import retrofit2.http.Header;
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
     * Endpoint: GET /users/profile
     */
    @GET("users/profile")
    Call<User> getProfile();

    /**
     * Update the profile of the currently authenticated user.
     * Writable fields: name, phone. Email changes require re-verification.
     * Endpoint: PATCH /users/profile
     */
    @PATCH("users/profile")
    Call<User> updateProfile(@Body UpdateProfileRequest request);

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
     * PATCH /claims/:id/review — advance a claim along its lifecycle. Pass one of
     * {@link ReviewClaimRequest#ACTION_UNDER_VERIFICATION} (owner selects this
     * claimant; others auto-rejected), {@link ReviewClaimRequest#ACTION_SUCCESSFUL}
     * (owner completes handover → post RETURNED), {@link ReviewClaimRequest#ACTION_REJECTED}
     * (owner), or {@link ReviewClaimRequest#ACTION_CANCELLED} (claimant).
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

    // NOTE: handover/return is completed via reviewClaim(id, action="SUCCESSFUL")
    // above — the backend's review() sets the claim SUCCESSFUL and the post
    // RETURNED in one step. There is no separate confirm-handover/confirm-return
    // endpoint, so none is declared here.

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
    Call<NotificationResponse> getNotifications();

    /** GET /notifications/unread-count — returns { count: N }. */
    @GET("notifications/unread-count")
    Call<UnreadCountResponse> getUnreadCount();

    /** PATCH /notifications/:id/read — mark a single notification as read. */
    @PATCH("notifications/{id}/read")
    Call<Notification> markNotificationRead(@Path("id") String id);

    /** PATCH /notifications/mark-all-read — mark all notifications as read. */
    @PATCH("notifications/mark-all-read")
    Call<Map<String, Object>> markAllRead();

    // ── Affiliate products (Affiliate Suggest) ───────────────────────────────

    /**
     * GET /affiliate-products?category=… — sponsored "buy-it-again" products that
     * match a lost item's category. Returned only for the post owner's LOST detail
     * widget and the LNF Shop screen. Backend owned by T3.
     */
    @GET("affiliate-products")
    Call<List<AffiliateProduct>> getAffiliateProducts(@Query("category") String category);

    /**
     * GET /affiliate-products?category=…&keyword=… — sponsored products matching
     * category and keyword (search on name).
     */
    @GET("affiliate-products")
    Call<List<AffiliateProduct>> getAffiliateProductsWithKeyword(
            @Query("category") String category,
            @Query("keyword") String keyword
    );

    /**
     * POST /affiliate-products/:id/click — record an affiliate click (revenue
     * tracking) and return the product, including the {@code affiliate_url} to open.
     */
    @POST("affiliate-products/{id}/click")
    Call<Map<String, Object>> trackAffiliateClick(@Path("id") String productId);

    // ── Subscription (mock payment) ──────────────────────────────────────────

    /**
     * POST /subscriptions/upgrade — upgrade the signed-in user to a paid tier with
     * a mock payment token. Returns the updated {@link User} (incl.
     * {@code subscription_tier}). Backend owned by T3 (Phase 3); the current tier
     * itself is read from {@code subscription_tier} on {@code GET /users/profile}.
     */
    @POST("subscriptions/upgrade")
    Call<User> upgradeSubscription(@Body UpgradeSubscriptionRequest request);

    // ── Chat (see backend src/chat/chat.controller.ts) ──────────────────────
    //
    // Messages can be created two ways: this REST endpoint, or the
    // "sendMessage" Socket.IO event in chat.gateway.ts. Both persist via the
    // same ChatService.sendMessage() and both broadcast "newMessage" to the
    // sender's and receiver's socket rooms, so ChatDetailActivity sends over
    // REST and relies on the SocketManager "newMessage" listener (deduped by
    // messageId) to render it — no separate optimistic UI path needed.

    /** GET /chat/conversations — list the signed-in user's conversations. */
    @GET("chat/conversations")
    Call<ConversationsResponse> getConversations();

    /**
     * POST /chat/conversations/direct — get (or lazily create) the 1:1
     * conversation with {@code targetUserId}. Returns {@code conversationId}.
     */
    @POST("chat/conversations/direct")
    Call<DirectConversationResponse> getOrCreateDirectConversation(@Body Map<String, String> body);

    /** GET /chat/conversations/:id/messages?page&limit — paginated message history. */
    @GET("chat/conversations/{id}/messages")
    Call<MessagesPageResponse> getMessages(
            @Path("id") String conversationId,
            @Query("page") Integer page,
            @Query("limit") Integer limit
    );

    /** POST /chat/conversations/:id/messages — send a message; body: { messageType, content, imageUrl }. */
    @POST("chat/conversations/{id}/messages")
    Call<SendMessageResponse> sendMessage(
            @Path("id") String conversationId,
            @Body Map<String, String> body
    );

    /** PATCH /chat/conversations/:id/read — mark all unread messages in the conversation as read. */
    @PATCH("chat/conversations/{id}/read")
    Call<MarkReadResponse> markConversationRead(@Path("id") String conversationId);

    /** POST /chat/upload-image — upload a chat image to Cloudinary, returns { url, publicId }. */
    @Multipart
    @POST("chat/upload-image")
    Call<UploadResponse> uploadChatImage(@Part MultipartBody.Part file);

    /** POST /chat/n8n-chatbot — ask the support chatbot a question. */
    @POST("chat/n8n-chatbot")
    Call<Map<String, Object>> askChatbot(@Body Map<String, String> body);

    // ── FCM device token (push notifications) ────────────────────────────────

    /** POST /me/device-token — register this device's FCM token for the signed-in user. */
    @POST("me/device-token")
    Call<Map<String, Object>> registerDeviceToken(@Body Map<String, String> body);

    /**
     * DELETE /me/device-token — remove this device's FCM token on logout.
     * The Authorization header is passed explicitly because SessionManager may
     * already be cleared by the time this async call executes.
     */
    @HTTP(method = "DELETE", path = "me/device-token", hasBody = true)
    Call<Map<String, Object>> unregisterDeviceToken(
            @Header("Authorization") String bearerToken,
            @Body Map<String, String> body
    );

    // ── Broadcast (ADMIN only — leader/CEO sends marketing/notification push) ─

    /** POST /admin/broadcast — send push to ALL customers or SELECTED userIds. */
    @POST("admin/broadcast")
    Call<BroadcastSendResponse> sendBroadcast(@Body BroadcastRequest request);

    /** GET /admin/broadcast/users — customers (role USER) selectable as recipients. */
    @GET("admin/broadcast/users")
    Call<BroadcastCustomersResponse> getBroadcastCustomers();
}
