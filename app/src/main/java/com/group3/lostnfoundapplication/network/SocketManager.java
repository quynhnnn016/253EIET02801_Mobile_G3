package com.group3.lostnfoundapplication.network;

import android.content.Context;
import android.util.Log;

import com.google.gson.Gson;
import com.group3.lostnfoundapplication.models.ChatMessage;
import com.group3.lostnfoundapplication.utils.SessionManager;

import org.json.JSONException;
import org.json.JSONObject;

import java.net.URISyntaxException;
import java.util.HashMap;
import java.util.Map;

import io.socket.client.IO;
import io.socket.client.Socket;
import io.socket.emitter.Emitter;

/**
 * Singleton wrapper around the Socket.IO client connecting to the backend's
 * "/chat" namespace (see {@code src/chat/chat.gateway.ts}). Handles auth via
 * the same JWT used for REST calls, and exposes typed helpers for the events
 * the gateway supports: joinRoom, sendMessage, markAsRead, and the inbound
 * newMessage / conversationRead / userStatusChanged events.
 */
public final class SocketManager {

    private static final String TAG = "SocketManager";
    private static final String NAMESPACE = "/chat";

    private static SocketManager instance;

    private final Gson gson = new Gson();
    private Socket socket;

    private SocketManager() { }

    public static synchronized SocketManager getInstance() {
        if (instance == null) instance = new SocketManager();
        return instance;
    }

    /** Opens the socket connection (no-op if already connected). Requires a signed-in session. */
    public synchronized void connect(Context context) {
        if (socket != null && socket.connected()) return;

        String token = SessionManager.getAuthToken(context.getApplicationContext());
        if (token == null || token.isEmpty()) {
            Log.w(TAG, "No auth token — skipping socket connection.");
            return;
        }

        try {
            String url = ApiClient.getServerBaseUrl() + "chat";
            IO.Options options = new IO.Options();
            options.forceNew = false;
            options.reconnection = true;
            Map<String, String> auth = new HashMap<>();
            auth.put("token", token);
            options.auth = auth;

            socket = IO.socket(url, options);
            socket.on(Socket.EVENT_CONNECT, args -> Log.d(TAG, "Connected: " + socket.id()));
            socket.on(Socket.EVENT_DISCONNECT, args -> Log.d(TAG, "Disconnected"));
            socket.on(Socket.EVENT_CONNECT_ERROR, args ->
                    Log.e(TAG, "Connect error: " + (args.length > 0 ? args[0] : "unknown")));
            socket.on("chatError", args ->
                    Log.e(TAG, "Chat error: " + (args.length > 0 ? args[0] : "unknown")));
            socket.connect();
        } catch (URISyntaxException e) {
            Log.e(TAG, "Invalid socket URL", e);
        }
    }

    public synchronized void disconnect() {
        if (socket != null) {
            socket.disconnect();
            socket.off();
            socket = null;
        }
    }

    public boolean isConnected() {
        return socket != null && socket.connected();
    }

    /** Joins the Socket.IO room for a conversation so this client receives its events. */
    public void joinRoom(String conversationId) {
        if (socket == null) return;
        try {
            JSONObject payload = new JSONObject();
            payload.put("conversationId", conversationId);
            socket.emit("joinRoom", payload);
        } catch (JSONException e) {
            Log.e(TAG, "JSON Error in joinRoom", e);
        }
    }

    /** Sends a text message; delivery/echo comes back via the "newMessage" listener. */
    public void sendTextMessage(String conversationId, String receiverId, String content) {
        if (socket == null) {
            Log.w(TAG, "sendTextMessage called while disconnected.");
            return;
        }
        try {
            JSONObject payload = new JSONObject();
            if (conversationId != null) payload.put("conversationId", conversationId);
            if (receiverId != null) payload.put("receiverId", receiverId);
            payload.put("messageType", "TEXT");
            payload.put("content", content);
            socket.emit("sendMessage", payload);
        } catch (JSONException e) {
            Log.e(TAG, "JSON Error in sendTextMessage", e);
        }
    }

    public void markAsRead(String conversationId) {
        if (socket == null) return;
        try {
            JSONObject payload = new JSONObject();
            payload.put("conversationId", conversationId);
            socket.emit("markAsRead", payload);
        } catch (JSONException e) {
            Log.e(TAG, "JSON Error in markAsRead", e);
        }
    }

    /** Registers a listener for incoming messages. Callback runs on the socket's own thread. */
    public void onNewMessage(Emitter.Listener listener) {
        if (socket != null) socket.on("newMessage", listener);
    }

    public void offNewMessage(Emitter.Listener listener) {
        if (socket != null) socket.off("newMessage", listener);
    }

    /** Convenience parse helper for the raw JSON payload delivered by socket.io-client. */
    public ChatMessage parseMessage(Object rawJsonObject) {
        return gson.fromJson(rawJsonObject.toString(), ChatMessage.class);
    }
}
