package com.example.vaccination.chat.adapter;
//nguyen huu hiep
import android.content.Context;
import android.content.Intent;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.vaccination.R;
import com.example.vaccination.chat.model.Chat;
import com.example.vaccination.chat.ui.ChatDetailActivity;
import com.example.vaccination.chat.utils.Constants;
import com.google.firebase.firestore.FirebaseFirestore;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class ChatListAdapter extends RecyclerView.Adapter<ChatListAdapter.ChatViewHolder> {

    private static final String TAG = "ChatListAdapter";
    private final Context context;
    private final List<Chat> chatList;
    private final String currentUserId;
    private final FirebaseFirestore db;
    private final SimpleDateFormat dateFormat = new SimpleDateFormat("HH:mm", Locale.getDefault());


    public ChatListAdapter(Context context, List<Chat> chatList, String currentUserId) {
        this.context = context;
        this.chatList = chatList;
        this.currentUserId = currentUserId;
        this.db = FirebaseFirestore.getInstance();
    }

    // --- Phương thức Adapter cơ bản ---

    @NonNull
    @Override
    public ChatViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_container_recent_chat, parent, false);
        return new ChatViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ChatViewHolder holder, int position) {
        Chat chat = chatList.get(position);

        String partnerId = getPartnerId(chat);

        // Lưu trữ ID đối tác hiện tại vào ViewHolder để tránh lỗi tái sử dụng (Recycling)
        holder.currentPartnerId = partnerId;

        // 1. Tải chi tiết đối tác và đặt tên
        loadPartnerDetails(partnerId, holder);

        // 2. Đặt Tin nhắn cuối cùng
        holder.tvLastMessage.setText(chat.getLastMessage());

        // 3. Đặt Dấu thời gian
        if (chat.getLastMessageTime() != null) {
            Date lastTime = chat.getLastMessageTime();
            String formattedTime = dateFormat.format(lastTime);
            holder.tvTimestamp.setText(formattedTime);
        } else {
            holder.tvTimestamp.setText("");
        }

        // 4. Đặt Sự kiện Click
        holder.itemView.setOnClickListener(v -> {
            if (partnerId != null) {
                Intent intent = new Intent(context, ChatDetailActivity.class);
                intent.putExtra("partnerId", partnerId);
                // Truyền tên đối tác hiện tại đang hiển thị
                intent.putExtra("partnerName", holder.tvPartnerName.getText().toString());
                context.startActivity(intent);
            } else {
                Log.w(TAG, "Không thể mở chat: partnerId bị NULL.");
            }
        });
    }

    @Override
    public int getItemCount() {
        return chatList.size();
    }

    // --- Logic Tùy chỉnh ---

    /**
     * Lấy ID của người tham gia không phải là người dùng hiện tại.
     * Lưu ý: Chỉ hoạt động đúng cho chat 1-1. Đối với Group chat, cần logic khác.
     */
    private String getPartnerId(Chat chat) {
        if (chat.getParticipants() == null || chat.getParticipants().isEmpty()) {
            return null;
        }
        for (String participantId : chat.getParticipants()) {
            if (!participantId.equals(currentUserId)) {
                return participantId;
            }
        }
        return null;
    }

    /**
     * Tải tên đối tác từ Firestore (Ưu tiên Citizen, sau đó đến Clinic/Partner)
     */
    private void loadPartnerDetails(String partnerId, ChatViewHolder holder) {
        if (partnerId == null) {
            holder.tvPartnerName.setText("ID không hợp lệ");
            return;
        }

        holder.tvPartnerName.setText("Đang tải...");

        // 1. Kiểm tra trong Collection Citizen
        db.collection(Constants.KEY_COLLECTION_CITIZEN)
                .document(partnerId)
                .get()
                .addOnSuccessListener(documentSnapshot -> {
                    // Kiểm tra xem View Holder này có còn hiển thị đúng partnerId không
                    if (!holder.currentPartnerId.equals(partnerId)) return;

                    if (documentSnapshot.exists()) {
                        String name = documentSnapshot.getString("Name");
                        holder.tvPartnerName.setText(name != null ? name : "Client");
                    } else {
                        // 2. Nếu không phải Citizen, kiểm tra trong Collection Clinic/Partner
                        loadClinicPartner(partnerId, holder);
                    }
                })
                .addOnFailureListener(e -> {
                    // Kiểm tra xem View Holder này có còn hiển thị đúng partnerId không
                    if (!holder.currentPartnerId.equals(partnerId)) return;

                    Log.e(TAG, "Lỗi tìm Citizen: " + e.getMessage());
                    holder.tvPartnerName.setText("Lỗi: " + partnerId);
                });
    }

    /**
     * Tải tên đối tác từ Collection Clinic/Partner
     */
    private void loadClinicPartner(String partnerId, ChatViewHolder holder) {
        db.collection(Constants.KEY_COLLECTION_CLINIC_ACCOUNT)
                .document(partnerId)
                .get()
                .addOnSuccessListener(doc -> {
                    // Kiểm tra xem View Holder này có còn hiển thị đúng partnerId không
                    if (!holder.currentPartnerId.equals(partnerId)) return;

                    String name = doc.getString("Full_Name");
                    holder.tvPartnerName.setText(name != null ? name : "Clinic Partner");
                })
                .addOnFailureListener(e -> {
                    // Kiểm tra xem View Holder này có còn hiển thị đúng partnerId không
                    if (!holder.currentPartnerId.equals(partnerId)) return;

                    Log.e(TAG, "Lỗi tìm Clinic/Partner: " + e.getMessage());
                    holder.tvPartnerName.setText("Lỗi: " + partnerId);
                });
    }

    // --- ViewHolder ---

    public static class ChatViewHolder extends RecyclerView.ViewHolder {

        TextView tvPartnerName;
        TextView tvLastMessage;
        TextView tvTimestamp;
        ImageView imageProfile;

        // Trường này để lưu ID của đối tác mà ViewHolder này đang hiển thị
        public String currentPartnerId;

        public ChatViewHolder(@NonNull View itemView) {
            super(itemView);

            tvPartnerName = itemView.findViewById(R.id.tv_partner_name);
            tvLastMessage = itemView.findViewById(R.id.tv_last_message);
            tvTimestamp = itemView.findViewById(R.id.tv_timestamp);
            imageProfile = itemView.findViewById(R.id.image_profile);
        }
    }
}