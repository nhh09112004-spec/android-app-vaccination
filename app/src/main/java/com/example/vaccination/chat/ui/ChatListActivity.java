package com.example.vaccination.chat.ui;
//nguyen huu hiep
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.ImageButton;
import android.widget.ProgressBar;
import android.widget.Toast;

import com.example.vaccination.chat.adapter.ChatListAdapter;
import com.example.vaccination.chat.model.Chat;
import com.example.vaccination.chat.utils.Constants;
import com.example.vaccination.chat.utils.PreferenceManager;
import com.example.vaccination.model.Citizen;
import com.example.vaccination.model.ClinicAccount;
import com.example.vaccination.R;
import com.google.android.material.floatingactionbutton.FloatingActionButton;

import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.util.ArrayList;
import java.util.List;

public class ChatListActivity extends AppCompatActivity {

    private static final String TAG = "ChatListActivity";
    private FirebaseFirestore db;
    private RecyclerView recyclerView;
    private ChatListAdapter adapter;
    private List<Chat> chatList;
    private ListenerRegistration chatListener;

    private String currentUserId;
    private String currentUserRole;

    private PreferenceManager preferenceManager;
    private FloatingActionButton fabDoctorChat;
    private ProgressBar progressBar;
    private ImageButton btnBack;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_chat_list);

        db = FirebaseFirestore.getInstance();
        preferenceManager = new PreferenceManager(getApplicationContext());


        currentUserId = preferenceManager.getCurrentUserId();
        currentUserRole = preferenceManager.getCurrentUserRole();


        Log.d("CHAT_DEBUG", "CurrentUserID: " + currentUserId + " | Role: " + currentUserRole);

        setupViews();

        if (currentUserId == null || currentUserRole == null) {
            Toast.makeText(this, "Error: Please log in again.", Toast.LENGTH_LONG).show();
            finish();
            return;
        }

        chatList = new ArrayList<>();
        adapter = new ChatListAdapter(this, chatList, currentUserId);

        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setAdapter(adapter);

        handleFloatingActionButton();
        loadChatList();

        if (btnBack != null) {
            btnBack.setOnClickListener(v -> onBackPressed());
        }
    }

    private void setupViews() {
        recyclerView = findViewById(R.id.recycler_chat_list);
        fabDoctorChat = findViewById(R.id.fab_doctor_chat);
        progressBar = findViewById(R.id.progress_bar);
        btnBack = findViewById(R.id.btn_back);
    }

    private void handleFloatingActionButton() {
        if (fabDoctorChat != null) {
            if ("Citizen".equals(currentUserRole)) {
                fabDoctorChat.setVisibility(View.VISIBLE);
                fabDoctorChat.setOnClickListener(v -> {
                    Intent intent = new Intent(ChatListActivity.this, DoctorListActivity.class);
                    startActivity(intent);
                });
            } else {
                fabDoctorChat.setVisibility(View.GONE);
            }
        }
    }

    private void loadChatList() {
        showLoading(true);

        Log.d("CHAT_DEBUG", "🔹 loadChatList() called with currentUserId = " + currentUserId);

        Query query = db.collection(Constants.KEY_COLLECTION_CHATS)
                .whereArrayContains(Constants.KEY_PARTICIPANTS, currentUserId)
                .orderBy("lastMessageTime", Query.Direction.DESCENDING);

        chatListener = query.addSnapshotListener((value, error) -> {
            showLoading(false);

            if (error != null) {
                Log.e("CHAT_DEBUG", "❌ Firestore error: " + error.getMessage());
                return;
            }

            if (value == null || value.isEmpty()) {
                Log.d("CHAT_DEBUG", "📭 No chats found for user: " + currentUserId);
                return;
            }

            Log.d("CHAT_DEBUG", "🔥 Chat snapshot triggered! Found " + value.size() + " chats.");

            List<Chat> newChatList = new ArrayList<>();
            for (QueryDocumentSnapshot doc : value) {
                Chat chat = doc.toObject(Chat.class);
                chat.setChatId(doc.getId());

                Log.d("CHAT_DEBUG", "📄 Chat ID: " + doc.getId() +
                        " | Participants: " + chat.getParticipants());

                String partnerId = getPartnerId(chat.getParticipants(), currentUserId);
                Log.d("CHAT_DEBUG", "👥 Found partnerId: " + partnerId + " for currentUser: " + currentUserId);

                fetchPartnerDetails(chat, partnerId);
                newChatList.add(chat);
            }

            chatList.clear();
            chatList.addAll(newChatList);
            adapter.notifyDataSetChanged();
        });
    }


    private String getPartnerId(List<String> participants, String currentId) {
        if (participants == null || participants.isEmpty()) {
            Log.e("CHAT_DEBUG", "⚠️ participants list is null or empty!");
            return null;
        }

        Log.d("CHAT_DEBUG", "👥 Participants in chat: " + participants.toString());
        Log.d("CHAT_DEBUG", "👤 Current user ID: " + currentId);

        for (String id : participants) {
            Log.d("CHAT_DEBUG", "➡️ Checking participant: " + id);
            if (!id.equals(currentId)) {
                Log.d("CHAT_DEBUG", "✅ Found partnerId: " + id);
                return id;
            }
        }

        Log.e("CHAT_DEBUG", "❌ No partnerId found! Maybe participants only contain current user?");
        return null;
    }


    private void showLoading(boolean isLoading) {
        if (progressBar != null) {
            progressBar.setVisibility(isLoading ? View.VISIBLE : View.GONE);
        }
    }

    private void fetchPartnerDetails(Chat chat, String partnerId) {
        if (partnerId == null) return;

        // Xác định collection cần truy vấn (giữ nguyên logic cũ)
        String collectionName = "Staff".equals(currentUserRole) ?
                Constants.KEY_COLLECTION_CITIZEN :
                Constants.KEY_COLLECTION_CLINIC_ACCOUNT;

        db.collection(collectionName).document(partnerId)
                .get()
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful() && task.getResult() != null) {
                        DocumentSnapshot doc = task.getResult();
                        String partnerName = "User not found";

                        if ("Staff".equals(currentUserRole)) {
                            Citizen citizen = doc.toObject(Citizen.class);
                            if (citizen != null) {
                                partnerName = citizen.getName();
                            }
                        } else {
                            ClinicAccount account = doc.toObject(ClinicAccount.class);
                            if (account != null) {
                                partnerName = account.getFullName() + " (" + account.getPosition() + ")";
                            }
                        }

                        // 1. Cập nhật tên đối tác trong đối tượng Chat
                        chat.setPartnerName(partnerName);

                        // 2. Tìm vị trí dựa trên Chat ID (Giá trị đã được gán)
                        int index = findChatIndexByChatId(chat.getChatId());

                        // 3. Chỉ cập nhật mục đó để đảm bảo tên hiển thị sau khi tải xong
                        if (index != -1) {
                            adapter.notifyItemChanged(index);
                        }
                    } else {
                        Log.w(TAG, "Lỗi tìm thông tin đối tác: ", task.getException());
                    }
                });
    }



    private int findChatIndexByChatId(String chatId) {
        for (int i = 0; i < chatList.size(); i++) {
            if (chatList.get(i).getChatId() != null && chatList.get(i).getChatId().equals(chatId)) {
                return i;
            }
        }
        return -1;
    }


    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (chatListener != null) {
            chatListener.remove();
        }
    }
}