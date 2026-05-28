package com.group3.lostnfoundapplication.network;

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
 * Mapped to align with the NestJS /posts routing structure.
 */
public interface ApiService {

    /**
     * Get a list of all posts, supporting pagination parameters.
     * Endpoint: GET /posts?page=1&limit=10
     */
    @GET("posts")
    Call<List<Post>> getPosts(
            @Query("page") Integer page,
            @Query("limit") Integer limit
    );

    /**
     * Search and filter posts.
     * Endpoint: GET /posts?keyword=abc&post_type=LOST&category=pets
     */
    @GET("posts")
    Call<List<Post>> searchPosts(
            @QueryMap Map<String, String> filters
    );

    /**
     * Get details of a specific post by ID.
     * Endpoint: GET /posts/:id
     */
    @GET("posts/{id}")
    Call<Post> getPostById(
            @Path("id") String id
    );

    /**
     * Create a new post.
     * Endpoint: POST /posts
     */
    @POST("posts")
    Call<ApiResponse<Post>> createPost(
            @Body Post post
    );

    /**
     * Update an existing post.
     * Endpoint: PATCH /posts/:id
     */
    @PATCH("posts/{id}")
    Call<Post> updatePost(
            @Path("id") String id,
            @Body Post post
    );

    /**
     * Get all posts created by the currently authenticated user.
     * Endpoint: GET /posts/my
     */
    @GET("posts/my")
    Call<List<Post>> getMyPosts();
}
