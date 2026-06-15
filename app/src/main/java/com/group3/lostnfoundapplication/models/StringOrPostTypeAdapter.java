package com.group3.lostnfoundapplication.models;

import com.google.gson.TypeAdapter;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonToken;
import com.google.gson.stream.JsonWriter;

import java.io.IOException;

/**
 * Tolerant Gson adapter for the backend's {@code target_post_id} field on a claim.
 *
 * <p>Like {@code claimant_user_id} (see {@link StringOrUserTypeAdapter}), the same
 * JSON key carries two shapes depending on the endpoint:
 * <ul>
 *     <li>a plain ObjectId <b>string</b> in {@code POST /claims}, {@code GET /claims?post_id=},
 *         {@code GET /claims/:id} and the review response; and</li>
 *     <li>a <b>populated object</b> {@code { _id, title, status }} in
 *         {@code GET /claims/my} (the service does {@code .populate("target_post_id", "title status")}).</li>
 * </ul>
 *
 * <p>Mapping that key to a {@code String} (as the model previously did) makes Gson
 * throw the moment it meets the object form, breaking the whole claim-list parse on
 * the "My Claims" screen. This adapter folds both shapes into a single {@link Post}
 * so {@link Claim#getPostId()} keeps returning the id (for navigation) while
 * {@link Claim#getPostTitle()} exposes the title when the endpoint populated it.</p>
 */
public class StringOrPostTypeAdapter extends TypeAdapter<Post> {

    @Override
    public void write(JsonWriter out, Post value) throws IOException {
        // Claim is a response-only model (requests use CreateClaimRequest, etc.).
        // Emit the id (or null) so serialization stays lossless if ever invoked.
        if (value == null || value.getId() == null) {
            out.nullValue();
        } else {
            out.value(value.getId());
        }
    }

    @Override
    public Post read(JsonReader in) throws IOException {
        JsonToken token = in.peek();
        switch (token) {
            case NULL:
                in.nextNull();
                return null;

            case STRING: {
                // Plain ObjectId string → a Post carrying only its id.
                Post post = new Post();
                post.setId(in.nextString());
                return post;
            }

            case BEGIN_OBJECT: {
                Post post = new Post();
                in.beginObject();
                while (in.hasNext()) {
                    String name = in.nextName();
                    // Defensive: tolerate explicit nulls on any key.
                    if (in.peek() == JsonToken.NULL) {
                        in.nextNull();
                        continue;
                    }
                    switch (name) {
                        case "_id":
                        case "id":
                            post.setId(in.nextString());
                            break;
                        case "title":
                            post.setTitle(in.nextString());
                            break;
                        case "status":
                            post.setStatus(in.nextString());
                            break;
                        default:
                            in.skipValue();
                    }
                }
                in.endObject();
                return post;
            }

            default:
                // Unexpected shape — skip it rather than crash the list parse.
                in.skipValue();
                return null;
        }
    }
}
