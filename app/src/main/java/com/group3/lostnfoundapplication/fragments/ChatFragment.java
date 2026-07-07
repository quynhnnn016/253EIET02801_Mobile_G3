package com.group3.lostnfoundapplication.fragments;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.group3.lostnfoundapplication.R;
import com.group3.lostnfoundapplication.activities.ChatDetailActivity;
import com.group3.lostnfoundapplication.activities.LoginActivity;
import com.group3.lostnfoundapplication.adapters.ConversationAdapter;
import com.group3.lostnfoundapplication.models.Conversation;
import com.group3.lostnfoundapplication.models.ConversationsResponse;
import com.group3.lostnfoundapplication.network.ApiClient;
import com.group3.lostnfoundapplication.utils.SessionManager;

import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/** Conversation list tab. Loads {@code GET /chat/conversations} and opens {@link ChatDetailActivity}. */
public class ChatFragment extends Fragment {

    private static final String TAG = "ChatFragment";

    private RecyclerView rvConversations;
    private LinearLayout llEmptyState;
    private LinearLayout layoutLoginPrompt;
    private ProgressBar progressBar;
    private ConversationAdapter adapter;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_chat, container, false);

        rvConversations   = view.findViewById(R.id.rvConversations);
        llEmptyState      = view.findViewById(R.id.llEmptyState);
        layoutLoginPrompt = view.findViewById(R.id.layoutLoginPrompt);
        progressBar       = view.findViewById(R.id.progressBar);

        view.findViewById(R.id.btnLoginPrompt).setOnClickListener(v -> {
            Intent intent = new Intent(requireContext(), LoginActivity.class);
            intent.putExtra("is_from_protected_action", true);
            startActivity(intent);
        });

        adapter = new ConversationAdapter(conversation -> {
            Intent intent = new Intent(requireContext(), ChatDetailActivity.class);
            intent.putExtra(ChatDetailActivity.EXTRA_CONVERSATION_ID, conversation.getConversationId());
            if (conversation.getOtherUser() != null) {
                intent.putExtra(ChatDetailActivity.EXTRA_OTHER_USER_ID, conversation.getOtherUser().getUserId());
                intent.putExtra(ChatDetailActivity.EXTRA_OTHER_USER_NAME, conversation.getOtherUser().getName());
            }
            startActivity(intent);
        });
        rvConversations.setLayoutManager(new LinearLayoutManager(requireContext()));
        rvConversations.setAdapter(adapter);

        updateLoginState();

        return view;
    }

    @Override
    public void onResume() {
        super.onResume();
        // Refresh login state (and unread counts / previews) whenever the tab regains focus.
        updateLoginState();
    }

    private void updateLoginState() {
        if (!SessionManager.isLoggedIn(requireContext())) {
            layoutLoginPrompt.setVisibility(View.VISIBLE);
            rvConversations.setVisibility(View.GONE);
            llEmptyState.setVisibility(View.GONE);
            progressBar.setVisibility(View.GONE);
            return;
        }
        layoutLoginPrompt.setVisibility(View.GONE);
        rvConversations.setVisibility(View.VISIBLE);
        loadConversations();
    }

    private void loadConversations() {
        progressBar.setVisibility(View.VISIBLE);
        llEmptyState.setVisibility(View.GONE);

        ApiClient.getService().getConversations().enqueue(new Callback<ConversationsResponse>() {
            @Override
            public void onResponse(@NonNull Call<ConversationsResponse> call,
                                    @NonNull Response<ConversationsResponse> response) {
                if (!isAdded()) return;
                progressBar.setVisibility(View.GONE);

                if (response.isSuccessful() && response.body() != null) {
                    List<Conversation> conversations = response.body().getData();
                    adapter.setConversations(conversations);
                    llEmptyState.setVisibility(
                            conversations == null || conversations.isEmpty() ? View.VISIBLE : View.GONE);
                } else {
                    Log.e(TAG, "getConversations failed. Code: " + response.code());
                    Toast.makeText(requireContext(), R.string.chat_load_error, Toast.LENGTH_SHORT).show();
                    llEmptyState.setVisibility(adapter.getItemCount() == 0 ? View.VISIBLE : View.GONE);
                }
            }

            @Override
            public void onFailure(@NonNull Call<ConversationsResponse> call, @NonNull Throwable t) {
                if (!isAdded()) return;
                progressBar.setVisibility(View.GONE);
                Log.e(TAG, "Network call failed: " + t.getMessage(), t);
                Toast.makeText(requireContext(), R.string.chat_load_error, Toast.LENGTH_SHORT).show();
                llEmptyState.setVisibility(adapter.getItemCount() == 0 ? View.VISIBLE : View.GONE);
            }
        });
    }
}
