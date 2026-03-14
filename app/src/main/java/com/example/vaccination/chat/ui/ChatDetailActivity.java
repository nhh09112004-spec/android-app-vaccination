package com.example.vaccination.chat.ui;
//nguyen huu hiep
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import com.example.vaccination.R;
import com.example.vaccination.chat.adapter.MessageAdapter;
import com.example.vaccination.chat.model.Chat;
import com.example.vaccination.chat.model.Message;
import com.example.vaccination.chat.utils.Constants;
import com.example.vaccination.chat.utils.PreferenceManager;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;

public class ChatDetailActivity extends AppCompatActivity {

    private static final String TAG = "ChatDetailActivity";
    private FirebaseFirestore db;
    private String chatId;
    private String currentUserId;
    private String partnerId;
    private String partnerName;

    private TextView tvPartnerName;
    private ImageButton btnBack;

    private RecyclerView recyclerView;
    private EditText inputMessage;
    private ImageButton btnSend;
    private MessageAdapter messageAdapter;
    private List<Message> messageList;
    private ListenerRegistration messageListener;
    private PreferenceManager preferenceManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_chat_detail);

        db = FirebaseFirestore.getInstance();
        preferenceManager = new PreferenceManager(getApplicationContext());


        currentUserId = preferenceManager.getCurrentUserId();

        if (currentUserId == null) {
            Toast.makeText(this, "Error: Chat user ID not found. Please log in again.", Toast.LENGTH_LONG).show();
            finish();
            return;
        }

        Intent intent = getIntent();
        partnerId = intent.getStringExtra("partnerId");
        partnerName = intent.getStringExtra("partnerName");

        if (partnerId == null || partnerName == null) {
            Toast.makeText(this, "Error: Missing chat partner information.", Toast.LENGTH_LONG).show();
            finish();
            return;
        }

        chatId = createChatId(currentUserId, partnerId);


        setupViews();
        setupRecyclerView();

        loadMessages();

        if (btnSend != null) {
            btnSend.setOnClickListener(v -> sendMessage());
        } else {
            Log.e(TAG, "Lỗi: btnSend là NULL. Kiểm tra activity_chat_detail.xml!");
        }

        if (btnBack != null) {
            btnBack.setOnClickListener(v -> onBackPressed());
        } else {
            Log.e(TAG, "Lỗi: btnBack là NULL. Kiểm tra activity_chat_detail.xml!");
        }
    }

    private void setupViews() {

        tvPartnerName = findViewById(R.id.tv_chat_partner_name);

        btnBack = findViewById(R.id.btn_back);

        recyclerView = findViewById(R.id.recycler_chat_messages);
        inputMessage = findViewById(R.id.input_message);
        btnSend = findViewById(R.id.btn_send);


        if (tvPartnerName != null) {
            tvPartnerName.setText(partnerName);
        }
    }

    private void setupRecyclerView() {
        messageList = new ArrayList<>();

        messageAdapter = new MessageAdapter(this, messageList, currentUserId);

        LinearLayoutManager layoutManager = new LinearLayoutManager(this);
        layoutManager.setStackFromEnd(true);

        if (recyclerView != null) {
            recyclerView.setLayoutManager(layoutManager);
            recyclerView.setAdapter(messageAdapter);
        } else {
            Log.e(TAG, "Error: RecyclerView là NULL!");
        }
    }


    private String createChatId(String id1, String id2) {
        String[] ids = {id1, id2};
        Arrays.sort(ids);
        return ids[0].toLowerCase(Locale.ROOT) + "_" + ids[1].toLowerCase(Locale.ROOT);
    }

    private void loadMessages() {
        DocumentReference chatRef = db.collection(Constants.KEY_COLLECTION_CHATS).document(chatId);

        messageListener = chatRef.collection(Constants.KEY_SUB_COLLECTION_MESSAGES)
                .orderBy(Constants.KEY_TIMESTAMP, Query.Direction.ASCENDING)
                .addSnapshotListener((value, error) -> {
                    if (error != null) {
                        Log.e(TAG, "Lỗi khi lắng nghe tin nhắn: ", error);
                        return;
                    }

                    if (value != null) {
                        messageList.clear();
                        for (QueryDocumentSnapshot doc : value) {
                            Message message = doc.toObject(Message.class);
                            messageList.add(message);
                            // Cập nhật trạng thái 'seen'
                            updateMessageSeenStatus(doc);
                        }
                        messageAdapter.notifyDataSetChanged();
                        if (!messageList.isEmpty() && recyclerView != null) {
                            recyclerView.smoothScrollToPosition(messageList.size() - 1);
                        }
                    }
                });
    }

    private void updateMessageSeenStatus(QueryDocumentSnapshot doc) {
        Message message = doc.toObject(Message.class);

        if (!message.isSeen() && message.getReceiverId().equals(currentUserId)) {
            doc.getReference().update(Constants.KEY_SEEN, true)
                    .addOnFailureListener(e -> Log.e(TAG, "Lỗi cập nhật trạng thái đã xem: ", e));
        }
    }

    private void sendMessage() {
        String content = inputMessage.getText().toString().trim();
        if (content.isEmpty()) {
            return;
        }


        if(inputMessage == null) {
            Log.e(TAG, "Lỗi: inputMessage là NULL khi cố gắng gửi tin!");
            Toast.makeText(this, "Internal Error: Could not send message.", Toast.LENGTH_SHORT).show();
            return;
        }


        Message message = new Message(content, currentUserId, partnerId, "text");

        db.collection(Constants.KEY_COLLECTION_CHATS)
                .document(chatId)
                .collection(Constants.KEY_SUB_COLLECTION_MESSAGES)
                .add(message)
                .addOnSuccessListener(documentReference -> {
                    inputMessage.setText(""); // Xóa nội dung input
                    updateChatSummary(message);
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Lỗi gửi tin nhắn: ", e);
                    Toast.makeText(this, "Failed to send message.", Toast.LENGTH_SHORT).show();
                });
    }

    private void updateChatSummary(Message message) {
        DocumentReference chatDocRef = db.collection(Constants.KEY_COLLECTION_CHATS).document(chatId);

        HashMap<String, Object> updates = new HashMap<>();
        updates.put("lastMessage", message.getContent());
        updates.put("lastSenderId", message.getSenderId());
        updates.put("lastMessageTime", message.getTimestamp());

        chatDocRef.get().addOnSuccessListener(documentSnapshot -> {
            if (!documentSnapshot.exists()) {
                Chat newChat = new Chat();
                newChat.setParticipants(Arrays.asList(currentUserId, partnerId));

                chatDocRef.set(newChat)
                        .addOnSuccessListener(aVoid -> chatDocRef.update(updates))
                        .addOnFailureListener(e -> Log.e(TAG, "Error creating new Chat: ", e));
            } else {
                chatDocRef.update(updates)
                        .addOnFailureListener(e -> Log.e(TAG, "Error updating Chat Summary: ", e));
            }
        });
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (messageListener != null) {
            messageListener.remove();
        }
    }
}