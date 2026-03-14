package com.example.vaccination.ui.clinic;

import static android.content.ContentValues.TAG;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import com.example.vaccination.R;
import com.example.vaccination.chat.ui.ChatListActivity;
import com.example.vaccination.chat.utils.PreferenceManager; // ⭐ IMPORT CẦN THIẾT ⭐
import com.google.android.material.card.MaterialCardView;

public class ClinicHomeFragment extends Fragment {

    private static final String PREF_NAME = "UserSession";
    private TextView tvWelcomeTitle;
    private MaterialCardView cardChat;

    private PreferenceManager preferenceManager;
    private String currentUserId;


    public ClinicHomeFragment() {
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.clinic_home, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        if (getActivity() != null) {
            preferenceManager = new PreferenceManager(getActivity().getApplicationContext());
            currentUserId = preferenceManager.getCurrentUserId();
        }

        tvWelcomeTitle = view.findViewById(R.id.tv_welcome_title);

        loadEmployeeName();

        // 1. Ánh xạ tất cả các Cards
        MaterialCardView cardAppointments = view.findViewById(R.id.card_appointments);
        MaterialCardView cardPayments = view.findViewById(R.id.card_certificate);
        cardChat = view.findViewById(R.id.card_chat);



        if (cardChat != null) {
            cardChat.setOnClickListener(v -> {

                if (currentUserId == null || currentUserId.isEmpty()) {
                    Toast.makeText(getContext(), "Error: Please log in again to use Chat.", Toast.LENGTH_LONG).show();
                    Log.w(TAG, "Chat Box clicked, but currentUserId is null/empty.");
                    return;
                }

                Log.d(TAG, "Card Chat được nhấn, mở ChatListActivity. User ID: " + currentUserId);


                // Mở màn hình danh sách chat
                Intent intent = new Intent(requireContext(), ChatListActivity.class);
                startActivity(intent);
            });
        } else {
            Log.e(TAG, "Lỗi ánh xạ: Không tìm thấy card_chat trong layout!");
        }


        // nút xem toàn bộ lịch hẹn
        if (cardAppointments != null) {
            cardAppointments.setOnClickListener(v -> {
                // Kiểm tra Intent target: AllAppointmentsActivity
                Intent intent = new Intent(getActivity(), AllAppointmentsActivity.class);
                startActivity(intent);
            });
        }


        // nút xem toan bộ danh sách đã tiêm  CLinic_certificate
        if (cardPayments != null) {
            cardPayments.setOnClickListener(v -> {
                // Kiểm tra Intent target: CLinic_certificate
                Intent intent = new Intent(getActivity(), CLinic_certificate.class);
                startActivity(intent);
            });
        }
    }

    /**
     * Tải tên nhân viên từ SharedPreferences và cập nhật TextView
     */
    private void loadEmployeeName() {
        if (getActivity() == null) return;

        SharedPreferences prefs = getActivity().getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        String employeeName = prefs.getString("FullName", "Staff");
        String welcomeText = "Welcome, " + employeeName + "!";

        if (tvWelcomeTitle != null) {
            tvWelcomeTitle.setText(welcomeText);
        }
    }
}