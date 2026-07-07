package com.group3.lostnfoundapplication.activities;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.group3.lostnfoundapplication.MainActivity;
import com.group3.lostnfoundapplication.R;
import com.group3.lostnfoundapplication.adapters.MessageAdapter;
import com.group3.lostnfoundapplication.models.ChatMessage;
import com.group3.lostnfoundapplication.models.DirectConversationResponse;
import com.group3.lostnfoundapplication.models.MessagesPageResponse;
import com.group3.lostnfoundapplication.network.ApiClient;
import com.group3.lostnfoundapplication.network.SocketManager;
import com.group3.lostnfoundapplication.utils.SessionManager;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import io.socket.emitter.Emitter;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * The 1:1 chat window. Message history loads over REST
 * ({@code GET /chat/conversations/:id/messages}); sending a message also goes
 * over REST ({@code POST /chat/conversations/:id/messages}), which broadcasts
 * "newMessage" to both users' Socket.IO rooms server-side. Live delivery is
 * handled purely by the {@code newMessage} listener on the "/chat" namespace
 * (see backend {@code chat.gateway.ts} / {@code chat.controller.ts}) — the UI
 * never reloads the REST history to show a new message, and duplicate
 * delivery (REST response + socket echo) is deduped by messageId in
 * {@link MessageAdapter#appendMessageIfAbsent}.
 */
public class ChatDetailActivity extends AppCompatActivity {

    private static final String TAG = "ChatDetailActivity";

    public static final String EXTRA_CONVERSATION_ID = "extra_conversation_id";
    public static final String EXTRA_OTHER_USER_ID = "extra_other_user_id";
    public static final String EXTRA_OTHER_USER_NAME = "extra_other_user_name";
    /** Optional: when opened from PostDetailActivity's "Text with the poster" button,
     *  auto-shares this post into the conversation (see {@link #maybeSendPostContextMessage}). */
    public static final String EXTRA_SHARE_POST_ID = "extra_share_post_id";
    public static final String EXTRA_SHARE_POST_TITLE = "extra_share_post_title";

    private RecyclerView rvMessages;
    private ProgressBar progressBar;
    private EditText etMessage;
    private ImageButton btnSend;
    private TextView tvOtherUserName;
    private TextView tvOnlineStatus;
    private TextView tvAvatarInitial;

    private MessageAdapter adapter;
    private final SocketManager socketManager = SocketManager.getInstance();

    private String conversationId;
    private String otherUserId;
    private String otherUserName;
    private String currentUserId;
    private String sharePostId;
    private String sharePostTitle;

    private final Emitter.Listener onNewMessageListener = args -> {
        if (args.length == 0) return;
        ChatMessage message = socketManager.parseMessage(args[0]);
        if (message == null || conversationId == null || !conversationId.equals(message.getConversationId())) {
            return;
        }
        runOnUiThread(() -> {
            int position = adapter.appendMessageIfAbsent(message);
            if (position >= 0) rvMessages.scrollToPosition(position);
        });
    };

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_chat_detail);

        conversationId = getIntent().getStringExtra(EXTRA_CONVERSATION_ID);
        otherUserId    = getIntent().getStringExtra(EXTRA_OTHER_USER_ID);
        otherUserName  = getIntent().getStringExtra(EXTRA_OTHER_USER_NAME);
        sharePostId    = getIntent().getStringExtra(EXTRA_SHARE_POST_ID);
        sharePostTitle = getIntent().getStringExtra(EXTRA_SHARE_POST_TITLE);
        currentUserId  = SessionManager.getUserId(this);

        bindViews();
        setupToolbar();
        setupMessageList();
        setupSendBar();
        setupBackNavigation();

        if (conversationId != null) {
            loadMessages();
        } else if (otherUserId != null) {
            resolveDirectConversation();
        } else {
            Toast.makeText(this, R.string.chat_load_error, Toast.LENGTH_SHORT).show();
            finish();
        }
    }

    private void bindViews() {
        ImageView btnBack   = findViewById(R.id.btnBack);
        tvAvatarInitial      = findViewById(R.id.tvAvatarInitial);
        tvOtherUserName      = findViewById(R.id.tvOtherUserName);
        tvOnlineStatus       = findViewById(R.id.tvOnlineStatus);
        rvMessages           = findViewById(R.id.rvMessages);
        progressBar          = findViewById(R.id.progressBar);
        etMessage            = findViewById(R.id.etMessage);
        btnSend              = findViewById(R.id.btnSend);

        btnBack.setOnClickListener(v -> goToChatList());
    }

    /**
     * Chat is often opened from a post ("Text with the poster"), so a plain
     * {@code finish()} would return to that post instead of the conversation
     * list — surprising for a messaging screen. Both the toolbar back arrow and
     * the system back gesture instead land on the Chat tab, like a normal
     * chat app's "back to inbox" behavior.
     */
    private void goToChatList() {
        Intent intent = new Intent(this, MainActivity.class);
        intent.putExtra(MainActivity.EXTRA_OPEN_TAB, R.id.nav_chat);
        intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        startActivity(intent);
        finish();
    }

    private void setupBackNavigation() {
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                goToChatList();
            }
        });
    }

    private void setupToolbar() {
        String name = (otherUserName != null && !otherUserName.trim().isEmpty())
                ? otherUserName.trim() : "?";
        tvOtherUserName.setText(name);
        tvAvatarInitial.setText(name.substring(0, 1).toUpperCase(Locale.getDefault()));
        tvOnlineStatus.setText(""); // Populated once userStatusChanged support is added, if needed.
    }

    private void setupMessageList() {
        adapter = new MessageAdapter(currentUserId);
        LinearLayoutManager layoutManager = new LinearLayoutManager(this);
        rvMessages.setLayoutManager(layoutManager);
        rvMessages.setAdapter(adapter);
    }

    private void setupSendBar() {
        btnSend.setOnClickListener(v -> sendMessage());
    }

    private void sendMessage() {
        String content = etMessage.getText().toString().trim();
        if (content.isEmpty()) return;
        etMessage.setText("");
        sendMessageContent(content);
    }

    private void sendMessageContent(String content) {
        if (conversationId == null) {
            Toast.makeText(this, R.string.chat_send_failed, Toast.LENGTH_SHORT).show();
            return;
        }

        Map<String, String> body = new HashMap<>();
        body.put("messageType", ChatMessage.TYPE_TEXT);
        body.put("content", content);

        ApiClient.getService().sendMessage(conversationId, body)
                .enqueue(new Callback<com.group3.lostnfoundapplication.models.SendMessageResponse>() {
                    @Override
                    public void onResponse(Call<com.group3.lostnfoundapplication.models.SendMessageResponse> call,
                                            Response<com.group3.lostnfoundapplication.models.SendMessageResponse> response) {
                        if (isFinishing()) return;
                        if (response.isSuccessful()) {
                            if (response.body() != null && response.body().getData() != null) {
                                // Usually already rendered by the "newMessage" socket echo;
                                // this covers the case where the socket delivers it late (or not at all).
                                int position = adapter.appendMessageIfAbsent(response.body().getData());
                                if (position >= 0) rvMessages.scrollToPosition(position);
                            }
                            // If getData() is null, the backend might have returned the unwrapped ChatMessage directly.
                            // We still consider the send successful and rely on the socket echo.
                        } else {
                            Log.e(TAG, "sendMessage failed. Code: " + response.code());
                            trySendOverSocketFallback(content);
                        }
                    }

                    @Override
                    public void onFailure(Call<com.group3.lostnfoundapplication.models.SendMessageResponse> call,
                                          Throwable t) {
                        if (isFinishing()) return;
                        Log.e(TAG, "sendMessage network failure: " + t.getMessage(), t);
                        trySendOverSocketFallback(content);
                    }
                });
    }

    /** If the REST send failed (e.g. transient network blip) but the socket is still up, try that instead. */
    private void trySendOverSocketFallback(String content) {
        if (socketManager.isConnected()) {
            socketManager.sendTextMessage(conversationId, otherUserId, content);
        } else {
            Toast.makeText(this, R.string.chat_send_failed, Toast.LENGTH_SHORT).show();
        }
    }

    private void resolveDirectConversation() {
        progressBar.setVisibility(View.VISIBLE);
        Map<String, String> body = new HashMap<>();
        body.put("targetUserId", otherUserId);

        ApiClient.getService().getOrCreateDirectConversation(body)
                .enqueue(new Callback<DirectConversationResponse>() {
                    @Override
                    public void onResponse(Call<DirectConversationResponse> call,
                                            Response<DirectConversationResponse> response) {
                        if (isFinishing()) return;
                        if (response.isSuccessful() && response.body() != null
                                && response.body().getData() != null) {
                            conversationId = response.body().getData().getConversationId();
                            loadMessages();
                        } else {
                            progressBar.setVisibility(View.GONE);
                            Toast.makeText(ChatDetailActivity.this, R.string.chat_load_error, Toast.LENGTH_SHORT).show();
                        }
                    }

                    @Override
                    public void onFailure(Call<DirectConversationResponse> call, Throwable t) {
                        if (isFinishing()) return;
                        progressBar.setVisibility(View.GONE);
                        Log.e(TAG, "getOrCreateDirectConversation failed: " + t.getMessage(), t);
                        Toast.makeText(ChatDetailActivity.this, R.string.chat_load_error, Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void loadMessages() {
        progressBar.setVisibility(View.VISIBLE);

        ApiClient.getService().getMessages(conversationId, 1, 20).enqueue(new Callback<MessagesPageResponse>() {
            @Override
            public void onResponse(Call<MessagesPageResponse> call, Response<MessagesPageResponse> response) {
                if (isFinishing()) return;
                progressBar.setVisibility(View.GONE);

                if (response.isSuccessful() && response.body() != null) {
                    List<ChatMessage> messages = response.body().getData();
                    adapter.setMessages(messages);
                    if (messages != null && !messages.isEmpty()) {
                        rvMessages.scrollToPosition(messages.size() - 1);
                    }
                    connectRealtime();
                    ApiClient.getService().markConversationRead(conversationId).enqueue(new NoopCallback());
                    maybeSendPostContextMessage(messages);
                } else {
                    Log.e(TAG, "getMessages failed. Code: " + response.code());
                    Toast.makeText(ChatDetailActivity.this, R.string.chat_messages_load_error, Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(Call<MessagesPageResponse> call, Throwable t) {
                if (isFinishing()) return;
                progressBar.setVisibility(View.GONE);
                Log.e(TAG, "Network call failed: " + t.getMessage(), t);
                Toast.makeText(ChatDetailActivity.this, R.string.chat_messages_load_error, Toast.LENGTH_SHORT).show();
            }
        });
    }

    /**
     * Mirrors the web client's {@code maybeSendPostContextMessage()}: when this
     * chat was opened from a post's "Text with the poster" button, auto-sends
     * a "[Bài đang trao đổi] {title}: {url}" message once per post — skipped if
     * the just-loaded history already mentions this post (e.g. reopening the
     * same chat/post pair) so it isn't spammed on every visit.
     */
    private void maybeSendPostContextMessage(@Nullable List<ChatMessage> existingMessages) {
        if (sharePostId == null || sharePostId.trim().isEmpty()) return;

        String marker = "/items/" + sharePostId;
        if (existingMessages != null) {
            for (ChatMessage m : existingMessages) {
                if (ChatMessage.TYPE_TEXT.equals(m.getMessageType())
                        && m.getContent() != null && m.getContent().contains(marker)) {
                    return;
                }
            }
        }

        String title = (sharePostTitle != null && !sharePostTitle.trim().isEmpty())
                ? sharePostTitle.trim()
                : getString(R.string.chat_post_share_fallback_title);
        String url = ApiClient.getServerBaseUrl() + "items/" + sharePostId;
        sendMessageContent("[Bài đang trao đổi] " + title + ": " + url);
    }

    private void connectRealtime() {
        socketManager.connect(this);
        socketManager.onNewMessage(onNewMessageListener);
        // joinRoom needs an authenticated, already-open socket; a short delay via the
        // connect callback isn't exposed here, so we simply attempt it — the gateway
        // validates membership and this is idempotent if called again on reconnect.
        socketManager.joinRoom(conversationId);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        socketManager.offNewMessage(onNewMessageListener);
    }

    /** Fire-and-forget callback for the mark-as-read call — failures are non-critical. */
    private static class NoopCallback implements Callback<com.group3.lostnfoundapplication.models.MarkReadResponse> {
        @Override
        public void onResponse(Call<com.group3.lostnfoundapplication.models.MarkReadResponse> call,
                                Response<com.group3.lostnfoundapplication.models.MarkReadResponse> response) { }

        @Override
        public void onFailure(Call<com.group3.lostnfoundapplication.models.MarkReadResponse> call, Throwable t) { }
    }
}
