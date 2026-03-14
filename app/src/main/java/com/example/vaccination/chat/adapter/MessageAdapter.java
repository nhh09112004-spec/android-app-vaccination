package com.example.vaccination.chat.adapter;
//nguyen huu hiep
import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.vaccination.R;
import com.example.vaccination.chat.model.Message;

import java.text.SimpleDateFormat;
import java.util.List;
import java.util.Locale;

public class MessageAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {

    private final Context context;
    private final List<Message> messageList;
    private final String currentUserId;

    private static final int MSG_TYPE_SENT = 1;
    private static final int MSG_TYPE_RECEIVED = 2;
    private final SimpleDateFormat timeFormat = new SimpleDateFormat("HH:mm", Locale.getDefault());


    public MessageAdapter(Context context, List<Message> messageList, String currentUserId) {
        this.context = context;
        this.messageList = messageList;
        this.currentUserId = currentUserId;
    }

    @Override
    public int getItemViewType(int position) {
        Message message = messageList.get(position);
        if (message.getSenderId().equals(currentUserId)) {
            return MSG_TYPE_SENT;
        } else {
            return MSG_TYPE_RECEIVED;
        }
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        if (viewType == MSG_TYPE_SENT) {
            View view = LayoutInflater.from(context).inflate(R.layout.item_message_sent, parent, false);
            return new SentMessageHolder(view);
        } else {
            View view = LayoutInflater.from(context).inflate(R.layout.item_message_received, parent, false);
            return new ReceivedMessageHolder(view);
        }
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        Message message = messageList.get(position);

        if (holder.getItemViewType() == MSG_TYPE_SENT) {
            ((SentMessageHolder) holder).bind(message);
        } else {
            ((ReceivedMessageHolder) holder).bind(message);
        }
    }

    @Override
    public int getItemCount() {
        return messageList.size();
    }

    class SentMessageHolder extends RecyclerView.ViewHolder {
        TextView tvContent, tvTime, tvSeenStatus;

        public SentMessageHolder(@NonNull View itemView) {
            super(itemView);
            tvContent = itemView.findViewById(R.id.tv_sent_content);
            tvTime = itemView.findViewById(R.id.tv_sent_time);
            tvSeenStatus = itemView.findViewById(R.id.tv_seen_status);
        }

        void bind(Message message) {
            tvContent.setText(message.getContent());
            if (message.getTimestamp() != null) {
                tvTime.setText(timeFormat.format(message.getTimestamp()));
            }
            if (message.isSeen()) {
                tvSeenStatus.setVisibility(View.VISIBLE);
                tvSeenStatus.setText("Seen");
            } else {
                tvSeenStatus.setVisibility(View.GONE);
            }
        }
    }

    class ReceivedMessageHolder extends RecyclerView.ViewHolder {
        TextView tvContent, tvTime;

        public ReceivedMessageHolder(@NonNull View itemView) {
            super(itemView);
            tvContent = itemView.findViewById(R.id.tv_received_content);
            tvTime = itemView.findViewById(R.id.tv_received_time);
        }

        void bind(Message message) {
            tvContent.setText(message.getContent());
            if (message.getTimestamp() != null) {
                tvTime.setText(timeFormat.format(message.getTimestamp()));
            }
        }
    }
}