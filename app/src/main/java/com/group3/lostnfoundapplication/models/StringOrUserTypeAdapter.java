package com.group3.lostnfoundapplication.models;

import com.google.gson.TypeAdapter;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonToken;
import com.google.gson.stream.JsonWriter;

import java.io.IOException;

/**
 * Tolerant Gson adapter for the backend's {@code claimant_user_id} field.
 *
 * <p>The same JSON key carries two different shapes depending on the endpoint:
 * <ul>
 *     <li>a plain ObjectId <b>string</b> in {@code POST /claims} and
 *         {@code GET /claims/my}; and</li>
 *     <li>a <b>populated object</b> {@code { _id, username, name, email, phone }}
 *         in {@code GET /claims?post_id=} (the poster-review endpoint).</li>
 * </ul>
 *
 * <p>Mapping that key to a {@code String} (as the model previously did) makes Gson
 * throw the moment it meets the object form, breaking the whole claim-list parse.
 * This adapter folds both shapes into a single {@link User} so {@link Claim} can
 * keep one reusable field and expose the claimant's name when it's available.</p>
 */
public class StringOrUserTypeAdapter extends TypeAdapter<User> {

    @Override
    public void write(JsonWriter out, User value) throws IOException {
        // Claim is a response-only model. We never send a claimant back to the
        // server, but emit the id (or null) so serialization stays lossless.
        if (value == null || value.getUid() == null) {
            out.nullValue();
        } else {
            out.value(value.getUid());
        }
    }

    @Override
    public User read(JsonReader in) throws IOException {
        JsonToken token = in.peek();
        switch (token) {
            case NULL:
                in.nextNull();
                return null;

            case STRING: {
                // Plain ObjectId string → a User carrying only its id.
                User user = new User();
                user.setUid(in.nextString());
                return user;
            }

            case BEGIN_OBJECT: {
                User user = new User();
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
                            user.setUid(in.nextString());
                            break;
                        case "name":
                            // Prefer the real display name when present.
                            user.setDisplayName(in.nextString());
                            break;
                        case "username":
                            // Fallback only — keep "name" if we already have it.
                            String username = in.nextString();
                            if (user.getDisplayName() == null) {
                                user.setDisplayName(username);
                            }
                            break;
                        case "email":
                            user.setEmail(in.nextString());
                            break;
                        case "phone":
                            user.setPhone(in.nextString());
                            break;
                        default:
                            in.skipValue();
                    }
                }
                in.endObject();
                return user;
            }

            default:
                // Unexpected shape — skip it rather than crash the list parse.
                in.skipValue();
                return null;
        }
    }
}
