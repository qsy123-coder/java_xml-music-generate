package com.example.wenxin;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.wenxin.data.ConversationEntity;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class ConversationAdapter extends RecyclerView.Adapter<ConversationAdapter.ConversationViewHolder> {

    private final List<ConversationEntity> conversations;
    private OnConversationClickListener listener;

    public interface OnConversationClickListener {
        void onConversationClick(ConversationEntity conversation);
    }

    public ConversationAdapter(List<ConversationEntity> conversations) {
        this.conversations = conversations;
    }

    public void setOnConversationClickListener(OnConversationClickListener listener) {
        this.listener = listener;
    }

    @NonNull
    @Override
    public ConversationViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_conversation, parent, false);
        return new ConversationViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ConversationViewHolder holder, int position) {
        holder.bind(conversations.get(position));
    }

    @Override
    public int getItemCount() {
        return conversations.size();
    }

    class ConversationViewHolder extends RecyclerView.ViewHolder {

        private final TextView tvTitle;
        private final TextView tvTime;
        private final TextView tvLastMessage;

        public ConversationViewHolder(@NonNull View itemView) {
            super(itemView);
            tvTitle = itemView.findViewById(R.id.tvConversationTitle);
            tvTime = itemView.findViewById(R.id.tvConversationTime);
            tvLastMessage = itemView.findViewById(R.id.tvLastMessage);
        }

        void bind(ConversationEntity conversation) {
            tvTitle.setText(conversation.getTitle());
            tvLastMessage.setText(conversation.getLastMessage());
            tvTime.setText(formatTime(conversation.getLastMessageTime()));

            itemView.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onConversationClick(conversation);
                }
            });
        }

        private String formatTime(long timestamp) {
            long now = System.currentTimeMillis();
            long diff = now - timestamp;

            if (diff < 60000) {
                return "刚刚";
            } else if (diff < 3600000) {
                return (diff / 60000) + "分钟前";
            } else if (diff < 86400000) {
                return (diff / 3600000) + "小时前";
            } else if (diff < 604800000) {
                return (diff / 86400000) + "天前";
            } else {
                SimpleDateFormat sdf = new SimpleDateFormat("MM-dd", Locale.getDefault());
                return sdf.format(new Date(timestamp));
            }
        }
    }
}
