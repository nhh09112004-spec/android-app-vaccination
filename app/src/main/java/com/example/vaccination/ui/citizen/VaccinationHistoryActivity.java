package com.example.vaccination.ui.citizen;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.ListView;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.example.vaccination.R;
import com.example.vaccination.adapter.VaccinationRecordAdapter;
import com.example.vaccination.model.VaccinationRecord;
import com.example.vaccination.ui.clinic.VaccinationRecordDetailActivity; // ⭐ Giữ nguyên import để mở màn hình chi tiết
import com.google.android.gms.tasks.Task;
import com.google.firebase.Timestamp;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import com.google.firebase.firestore.QuerySnapshot;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class VaccinationHistoryActivity extends AppCompatActivity {

    private static final String TAG = "VaccinationHistoryAct";
    private ListView listView;
    private ProgressBar progressBar;
    private TextView tvNoData;

    private FirebaseFirestore db;
    private List<VaccinationRecord> recordList;
    private VaccinationRecordAdapter adapter;
    private String citizenID;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_vaccination_history);

        listView = findViewById(R.id.list_vaccination_history);
        progressBar = findViewById(R.id.progress_bar);
        tvNoData = findViewById(R.id.tv_no_data);

        db = FirebaseFirestore.getInstance();
        recordList = new ArrayList<>();
        adapter = new VaccinationRecordAdapter(this, recordList);
        listView.setAdapter(adapter);
        listView.setOnItemClickListener((parent, view, position, id) -> {
            VaccinationRecord selectedRecord = recordList.get(position);

            if (selectedRecord != null) {
                // ⭐ SỬ DỤNG LẠI VaccinationRecordDetailActivity TỪ GÓI CLINIC
                Intent intent = new Intent(VaccinationHistoryActivity.this, VaccinationRecordDetailActivity.class);
                intent.putExtra("RECORD_DETAIL", selectedRecord);
                startActivity(intent);
            } else {
                Toast.makeText(VaccinationHistoryActivity.this, "Unable to open record details!", Toast.LENGTH_SHORT).show();
            }
        });

        // Lấy ID người dùng từ SharedPreferences
        SharedPreferences sharedPreferences = getSharedPreferences("UserSession", MODE_PRIVATE);
        citizenID = sharedPreferences.getString("UserID", null);

        if (citizenID == null) {
            Toast.makeText(this, "User information not found!", Toast.LENGTH_SHORT).show();
            Log.e(TAG, "CitizenID null!");
            tvNoData.setVisibility(View.VISIBLE);
            return;
        }

        Log.d(TAG, "CitizenID now: " + citizenID);
        loadVaccinationRecords();
    }

    private void loadVaccinationRecords() {
        progressBar.setVisibility(View.VISIBLE);
        tvNoData.setVisibility(View.GONE);

        db.collection("Vaccination records")
                .whereEqualTo("Citizen ID", citizenID)
                .get()
                .addOnCompleteListener(this::handleFirestoreResponse);
    }

    private void handleFirestoreResponse(@NonNull Task<QuerySnapshot> task) {
        progressBar.setVisibility(View.GONE);

        if (task.isSuccessful() && task.getResult() != null) {
            recordList.clear();

            for (QueryDocumentSnapshot document : task.getResult()) {
                try {
                    Map<String, Object> data = document.getData();
                    VaccinationRecord record = new VaccinationRecord();

                    record.setVaccinationRecordID(document.getId());
                    record.setCitizenName((String) data.get("Citizen Name"));
                    record.setCitizenID((String) data.get("Citizen ID"));
                    record.setClinicName((String) data.get("Clinic Name"));
                    record.setVaccineName((String) data.get("Vaccine Name"));
                    record.setVaccinationRecordStatus((String) data.get("Vaccination Record Status"));
                    record.setClinicID((String) data.get("Clinic ID"));

                    // ⭐ THÊM CÁC TRƯỜNG DỮ LIỆU CẦN THIẾT CHO MÀN HÌNH CHI TIẾT VÀ PDF
                    record.setGender((String) data.get("Gender"));
                    record.setCitizenAddress((String) data.get("Citizen Address"));
                    record.setCitizenPhoneNumber((String) data.get("Citizen Phone Number"));
                    // ⭐ Nếu có các trường khác cần hiển thị (ví dụ: Batch ID, Injection Type) thì thêm vào đây.

                    Object vaccinationDateObj = data.get("Vaccination Date");
                    if (vaccinationDateObj instanceof Map) {
                        record.setVaccinationDate((Map<String, Object>) vaccinationDateObj);
                    } else if (vaccinationDateObj instanceof Timestamp) {
                        // Chuyển đổi Timestamp Firestore sang Map để tương thích với hàm getFormattedDate ở màn hình detail
                        Map<String, Object> dateMap = new HashMap<>();
                        // Lấy seconds để hàm detail có thể parse
                        dateMap.put("seconds", ((Timestamp) vaccinationDateObj).getSeconds());
                        record.setVaccinationDate(dateMap);
                    } else {
                        // Xử lý trường hợp không phải Map/Timestamp hoặc null
                        record.setVaccinationDate(null);
                    }

                    recordList.add(record);

                } catch (Exception e) {
                    Log.e(TAG, "Lỗi khi parse document: " + document.getId(), e);
                }
            }

            if (recordList.isEmpty()) {
                tvNoData.setVisibility(View.VISIBLE);
                tvNoData.setText("No vaccination data available.");
            }
            adapter.notifyDataSetChanged();
            Log.d(TAG, "Download successful " + recordList.size() + " records for " + citizenID);

        } else {
            tvNoData.setVisibility(View.VISIBLE);
            tvNoData.setText("Error while loading data!");
            Log.e(TAG, "Lỗi Firestore: ", task.getException());
            Toast.makeText(this, "Unable to load data!", Toast.LENGTH_SHORT).show();
        }
    }
}