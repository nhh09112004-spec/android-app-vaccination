package com.example.vaccination.ui.citizen;

import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.ImageButton;
import android.widget.ListView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.vaccination.R;

import java.util.ArrayList;
import java.util.List;

public class NotificationsActivity extends AppCompatActivity {

    private static final String PREF_NAME = "UserSession";
    private static final String SESSION_KEY_NOTIFICATION = "LastBookingNotification";
    private ListView notificationsListView;
    private ImageButton btnBack;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        // Đảm bảo R.layout.notifications_activity là tên layout XML bạn cung cấp
        setContentView(R.layout.activity_notifications);

        notificationsListView = findViewById(R.id.notifications_list_view);
        btnBack = findViewById(R.id.btn_back);

        btnBack.setOnClickListener(v -> finish());

        loadNotifications();
    }

    private void loadNotifications() {
        SharedPreferences prefs = getSharedPreferences(PREF_NAME, MODE_PRIVATE);

        // Lấy thông báo gần nhất đã được lưu từ BookingCitizen
        String lastNotification = prefs.getString(SESSION_KEY_NOTIFICATION, null);

        List<String> notificationList = new ArrayList<>();

        if (lastNotification != null && !lastNotification.isEmpty()) {
            notificationList.add(lastNotification);
            // Có thể thêm các thông báo mẫu khác hoặc thông báo hệ thống nếu cần
            notificationList.add("System: Please double-check your appointment information.");
        } else {
            notificationList.add("There are no new notifications.");
        }

        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_list_item_1, // Sử dụng layout đơn giản mặc định
                notificationList
        );
        notificationsListView.setAdapter(adapter);
    }
}