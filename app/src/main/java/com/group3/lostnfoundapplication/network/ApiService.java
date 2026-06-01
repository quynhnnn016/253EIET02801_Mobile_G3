package com.group3.lostnfoundapplication.network;

import com.group3.lostnfoundapplication.models.LoginRequest;
import com.group3.lostnfoundapplication.models.LoginResponse;
import com.group3.lostnfoundapplication.models.Post;

import java.util.List;
import java.util.Map;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.GET;
import retrofit2.http.PATCH;
import retrofit2.http.POST;
import retrofit2.http.Path;
import retrofit2.http.Query;
import retrofit2.http.QueryMap;

/**
 * Declares REST API endpoints for lost and found posts.
 * Mapped to align perfectly with your NestJS /api/posts routing structure.
 */
public interface ApiService {

    /**
     * Authenticate user.
     * Endpoint: POST /auth/login
     */
    @POST("auth/login")
    Call<LoginResponse> login(@Body LoginRequest request);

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
    Call<Post> createPost(
            @Body Post post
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
}
