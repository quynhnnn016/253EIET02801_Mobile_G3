package com.group3.lostnfoundapplication.network;

import com.group3.lostnfoundapplication.models.Post;

import java.util.List;
import java.util.Map;

import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.GET;
import retrofit2.http.PATCH;
import retrofit2.http.POST;
import retrofit2.http.Path;
import retrofit2.http.Query;
import retrofit2.http.QueryMap;

/**
 * Declares REST API endpoints for lost and found posts (items in NestJS backend).
 * Mapped to align perfectly with the NestJS /api/items routing structure.
 */
public interface ApiService {

    /**
     * Get a list of all posts, supporting pagination parameters.
     * Endpoint: GET /items?page=1&limit=10
     */
    @GET("items")
    Call<List<Post>> getPosts(
            @Query("page") Integer page,
            @Query("limit") Integer limit
    );

    /**
     * Get a list of filtered posts using generic query filter parameters.
     * Endpoint: GET /items?type=lost&category=electronics
     */
    @GET("items")
    Call<List<Post>> getFilteredPosts(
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
     * Create a new post (wrapped response { message: string, data: Post }).
     * Endpoint: POST /items
     */
    @POST("items")
    Call<ApiResponse<Post>> createPost(
            @Body Post post
    );

    /**
     * Update an existing post.
     * Endpoint: PATCH /items/:id
     */
    @PATCH("items/{id}")
    Call<Post> updatePost(
            @Path("id") String id,
            @Body Post post
    );

    /**
     * Get all posts created by the currently authenticated user.
     * Endpoint: GET /items/my
     */
    @GET("items/my")
    Call<List<Post>> getMyPosts();
}
