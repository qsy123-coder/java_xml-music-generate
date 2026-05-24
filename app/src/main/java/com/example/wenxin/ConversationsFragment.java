package com.example.wenxin;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.wenxin.data.AppDatabase;
import com.example.wenxin.data.ConversationDao;
import com.example.wenxin.data.ConversationEntity;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class ConversationsFragment extends Fragment {

    private final List<ConversationEntity> conversations = new ArrayList<>();
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private ConversationAdapter adapter;
    private ConversationDao conversationDao;
    private TextView tvEmptyHint;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_conversations, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        conversationDao = AppDatabase.getInstance(requireContext()).conversationDao();

        RecyclerView rvConversations = view.findViewById(R.id.rvConversations);
        tvEmptyHint = view.findViewById(R.id.tvEmptyHint);

        adapter = new ConversationAdapter(conversations);
        adapter.setOnConversationClickListener(conversation -> {
            Intent intent = new Intent(requireContext(), ChatActivity.class);
            intent.putExtra(ChatActivity.EXTRA_CONVERSATION_ID, conversation.getId());
            startActivity(intent);
        });

        rvConversations.setLayoutManager(new LinearLayoutManager(requireContext()));
        rvConversations.setAdapter(adapter);

        view.findViewById(R.id.btnNewChat).setOnClickListener(v -> {
            Intent intent = new Intent(requireContext(), ChatActivity.class);
            startActivity(intent);
        });

        loadConversations();
    }

    @Override
    public void onResume() {
        super.onResume();
        loadConversations();
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        executor.shutdown();
    }

    private void loadConversations() {
        executor.execute(() -> {
            List<ConversationEntity> list = conversationDao.getAllConversations();
            requireActivity().runOnUiThread(() -> {
                conversations.clear();
                conversations.addAll(list);
                adapter.notifyDataSetChanged();
                tvEmptyHint.setVisibility(conversations.isEmpty() ? View.VISIBLE : View.GONE);
            });
        });
    }
}
