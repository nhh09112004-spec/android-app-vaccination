package com.example.vaccination.ui.citizen;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.ListView;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.example.vaccination.MainActivity;
import com.example.vaccination.R;
import com.example.vaccination.model.Citizen;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.UUID;

public class CitizenHomeActivity extends AppCompatActivity {

    private static final String TAG = "CitizenHomeActivity";
    private static final String PREF_NAME = "UserSession";
    private static final String NOTIFICATIONS_KEY = "Notifications";
    private static final String DATE_FORMAT = "dd/MM/yyyy";
    private static final String FIRESTORE_COLLECTION = "Citizen";
    private static final String SESSION_KEY_ID = "UserID";
    private static final String SESSION_KEY_FULLNAME = "FullName";

    private ImageButton notificationButton;
    private TextView tvWelcome;
    private ListView listCampaignsHome, searchResultsListView;
    private Button btnShowVaccinationRecord, btnBooking, btnShowAppointment;
    private ProgressBar progressBar;
    private FirebaseFirestore db;
    private SharedPreferences prefs;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.home_citizen);

        db = FirebaseFirestore.getInstance();
        prefs = getSharedPreferences(PREF_NAME, MODE_PRIVATE);

        setupViews();

        if (!checkSessionValidity()) {
            return;
        }

        displayLocalCitizenInfo();
        loadCitizenDataFromFirestore();

        // Thiết lập các nút chức năng
        btnShowVaccinationRecord.setOnClickListener(v -> handleShowVaccinationRecord());
        btnBooking.setOnClickListener(v -> handleBooking());
        btnShowAppointment.setOnClickListener(v -> handleShowAppointment());
    }

    private void setupViews() {
        tvWelcome = findViewById(R.id.tv_welcome);
        btnShowVaccinationRecord = findViewById(R.id.btn_show_vaccination_record);
        btnBooking = findViewById(R.id.btn_booking);
        btnShowAppointment = findViewById(R.id.btn_ShowAppointment);
        progressBar = findViewById(R.id.loading_indicator);
        notificationButton = findViewById(R.id.btn_notification);
        listCampaignsHome = findViewById(R.id.listCampaignsHome);
        searchResultsListView = findViewById(R.id.search_results_list_view);

        View headerLayout = findViewById(R.id.header_layout);
        if (headerLayout != null) {
            headerLayout.setElevation(4f);
            headerLayout.setTranslationZ(0f);
        }

        if (notificationButton != null) {
            Log.d(TAG, "✅ Nút thông báo ĐÃ được tìm thấy. Đang thiết lập OnClickListener.");

            notificationButton.setElevation(30f);
            notificationButton.setTranslationZ(30f);
            notificationButton.bringToFront();

            notificationButton.setOnClickListener(v -> {
                Log.d(TAG, "🔔 SỰ KIỆN CLICK ĐÃ KÍCH HOẠT! Chuyển sang NotificationsActivity.");
                Toast.makeText(this, "Opening Notification page...", Toast.LENGTH_SHORT).show();

                try {
                    Intent intent = new Intent(this, NotificationsActivity.class);
                    startActivity(intent);
                } catch (Exception e) {
                    Log.e(TAG, "Lỗi khi mở NotificationsActivity: ", e);
                    Toast.makeText(this, "Unable to open the notification page!", Toast.LENGTH_SHORT).show();
                }
            });
        } else {
            Log.e(TAG, "❌ Lỗi: Không tìm thấy nút btn_notification trong layout!");
            Toast.makeText(this, "Lỗi: Không tìm thấy nút thông báo!", Toast.LENGTH_LONG).show();
        }
    }

    private boolean checkSessionValidity() {
        String citizenId = prefs.getString(SESSION_KEY_ID, null);
        String role = prefs.getString("Role", null);

        if (citizenId == null || role == null || !role.equals("Citizen")) {
            Toast.makeText(this, "Invalid login session. Logging out...", Toast.LENGTH_LONG).show();
            handleLogout();
            return false;
        }
        return true;
    }

    private void displayLocalCitizenInfo() {
        String id = prefs.getString(SESSION_KEY_ID, "N/A");
        String name = prefs.getString(SESSION_KEY_FULLNAME, "Citizen");
        tvWelcome.setText("Hello, " + name + "!");
    }

    private void loadCitizenDataFromFirestore() {
        String citizenId = prefs.getString(SESSION_KEY_ID, null);
        if (citizenId == null) return;

        showLoading(true);

        db.collection(FIRESTORE_COLLECTION)
                .whereEqualTo("CitizenID", citizenId)
                .get()
                .addOnCompleteListener(task -> {
                    showLoading(false);
                    if (task.isSuccessful() && task.getResult() != null && !task.getResult().isEmpty()) {
                        QueryDocumentSnapshot doc = (QueryDocumentSnapshot) task.getResult().getDocuments().get(0);
                        Citizen citizen = doc.toObject(Citizen.class);
                        if (citizen != null) {
                            updateCitizenUI(citizen);
                            updateSessionFromFirestore(citizen);
                        } else {
                            Log.e(TAG, "Citizen object null sau khi ánh xạ từ Firestore.");
                        }
                    } else {
                        Toast.makeText(this, "Không tìm thấy dữ liệu công dân!", Toast.LENGTH_SHORT).show();
                        Log.e(TAG, "Firestore empty hoặc lỗi cho ID: " + citizenId, task.getException());
                    }
                });
    }

    private void updateSessionFromFirestore(@NonNull Citizen citizen) {
        SharedPreferences.Editor editor = prefs.edit();
        editor.putString(SESSION_KEY_FULLNAME, citizen.getName());
        editor.putString("Email", citizen.getEmail());
        editor.putString("Phone", citizen.getPhoneNumber());
        editor.putString("Address", citizen.getAddress());
        editor.apply();
        displayLocalCitizenInfo();
    }

    private void updateCitizenUI(@NonNull Citizen citizen) {
        tvWelcome.setText("Hello, " + citizen.getName() + "!");
    }


    private void handleShowVaccinationRecord() {
        String citizenID = prefs.getString(SESSION_KEY_ID, null);

        if (citizenID == null) {
            Toast.makeText(this, "Không thể tải ID công dân. Vui lòng đăng nhập lại.", Toast.LENGTH_SHORT).show();
            return;
        }
        

        Intent intent = new Intent(CitizenHomeActivity.this, VaccinationHistoryActivity.class);
        intent.putExtra("CitizenID", citizenID);
        startActivity(intent);

        Toast.makeText(this, "Loading Vaccination History...", Toast.LENGTH_SHORT).show();
    }
    private void handleLogout() {
        SharedPreferences.Editor editor = prefs.edit();
        editor.clear();
        editor.apply();
        Toast.makeText(this, "Logged out!", Toast.LENGTH_SHORT).show();
        redirectToLogin();
    }

    private void handleBooking() {
        String citizenName = prefs.getString(SESSION_KEY_FULLNAME, "Người dùng");

    }


    private void handleShowAppointment() {
        String citizenID = prefs.getString(SESSION_KEY_ID, null);
        if (citizenID == null) {
            Toast.makeText(this, "Không thể tải ID công dân. Vui lòng đăng nhập lại.", Toast.LENGTH_SHORT).show();
            return;
        }

        Intent intent = new Intent(CitizenHomeActivity.this, AppointmentActivity.class);
        intent.putExtra("CitizenID", citizenID);
        startActivity(intent);

    }

    private void redirectToLogin() {
        Intent intent = new Intent(CitizenHomeActivity.this, MainActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
        startActivity(intent);

        finish();
    }

    private void showLoading(boolean isLoading) {
        if (progressBar != null)
            progressBar.setVisibility(isLoading ? View.VISIBLE : View.GONE);

        btnShowVaccinationRecord.setEnabled(!isLoading);
        btnBooking.setEnabled(!isLoading);
        btnShowAppointment.setEnabled(!isLoading);
    }
}
