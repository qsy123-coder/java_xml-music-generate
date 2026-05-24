package com.example.wenxin;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

public class ChatAdapter extends RecyclerView.Adapter<ChatAdapter.ChatViewHolder> {

    private final List<ChatMessage> messages;
    private OnMessageLongClickListener longClickListener;

    public interface OnMessageLongClickListener {
        void onMessageLongClick(int position, ChatMessage message);
    }

    public ChatAdapter(List<ChatMessage> messages) {
        this.messages = messages;
    }

    public void setOnMessageLongClickListener(OnMessageLongClickListener listener) {
        this.longClickListener = listener;
    }

    @NonNull
    @Override
    public ChatViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_chat_message, parent, false);
        return new ChatViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ChatViewHolder holder, int position) {
        holder.bind(messages.get(position));
        holder.itemView.setOnLongClickListener(v -> {
            int adapterPosition = holder.getBindingAdapterPosition();
            if (longClickListener != null && adapterPosition != RecyclerView.NO_POSITION) {
                longClickListener.onMessageLongClick(adapterPosition, messages.get(adapterPosition));
            }
            return true;
        });
    }

    @Override
    public int getItemCount() {
        return messages.size();
    }

    public void addMessage(ChatMessage message) {
        messages.add(message);
        notifyItemInserted(messages.size() - 1);
    }

    public void updateMessage(int position, String content) {
        if (position < 0 || position >= messages.size()) {
            return;
        }
        messages.get(position).setContent(content);
        notifyItemChanged(position);
    }

    public void removeMessage(int position) {
        if (position < 0 || position >= messages.size()) {
            return;
        }
        messages.remove(position);
        notifyItemRemoved(position);
    }

    static class ChatViewHolder extends RecyclerView.ViewHolder {

        private final TextView leftMessage;
        private final TextView rightMessage;

        public ChatViewHolder(@NonNull View itemView) {
            super(itemView);
            leftMessage = itemView.findViewById(R.id.tvAssistantMessage);
            rightMessage = itemView.findViewById(R.id.tvUserMessage);
        }

        void bind(ChatMessage message) {
            if (message.isUser()) {
                rightMessage.setVisibility(View.VISIBLE);
                rightMessage.setText(message.getContent());
                leftMessage.setVisibility(View.GONE);
            } else {
                leftMessage.setVisibility(View.VISIBLE);
                leftMessage.setText(message.getContent());
                rightMessage.setVisibility(View.GONE);
            }
        }
    }
}
