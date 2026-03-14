package com.example.vaccination.ui.clinic;

import android.content.Intent; // <-- Import
import android.os.Bundle;
import android.util.Log;
import android.widget.ListView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.example.vaccination.R;
import com.example.vaccination.adapter.VaccinationRecordAdapter;
import com.example.vaccination.model.VaccinationRecord;

import com.google.android.gms.tasks.Task;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import com.google.firebase.firestore.QuerySnapshot;
import com.google.firebase.Timestamp;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class CLinic_certificate extends AppCompatActivity {

    private static final String TAG = "CLinic_certificate";
    private ListView listView;
    private FirebaseFirestore db;
    private List<VaccinationRecord> recordsList;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.clinic_certificate);

        listView = findViewById(R.id.recycler_view_vaccination_records);
        db = FirebaseFirestore.getInstance();
        recordsList = new ArrayList<>();


        loadVaccinationRecords();


        listView.setOnItemClickListener((parent, view, position, id) -> {
            VaccinationRecord selectedRecord = recordsList.get(position);

            // Mở Activity chi tiết
            Intent intent = new Intent(CLinic_certificate.this, VaccinationRecordDetailActivity.class);

            // Truyền đối tượng Parcelable
            intent.putExtra("RECORD_DETAIL", selectedRecord);
            startActivity(intent);
        });
    }


    private void loadVaccinationRecords() {
        db.collection("Vaccination records")
                .get()
                .addOnCompleteListener(this::handleFirestoreResponse);

    }

    private void handleFirestoreResponse(@NonNull Task<QuerySnapshot> task) {
        if (task.isSuccessful()) {
            recordsList.clear();

            // 3. CHUYỂN DỮ LIỆU TỪ FIRESTORE SANG MODEL
            for (QueryDocumentSnapshot document : task.getResult()) {
                try {
                    Map<String, Object> data = document.getData();
                    VaccinationRecord record = new VaccinationRecord();


                    record.setVaccinationRecordID(document.getId());

                    record.setCitizenName((String) data.get("Citizen Name"));
                    record.setCitizenID((String) data.get("Citizen ID"));
                    record.setClinicName((String) data.get("Clinic Name"));
                    record.setVaccineName((String) data.get("Vaccine Name"));
                    record.setGender((String) data.get("Gender"));
                    record.setCitizenAddress((String) data.get("Citizen Address"));
                    record.setCitizenPhoneNumber((String) data.get("Citizen Phone Number"));
                    record.setVaccinationRecordStatus((String) data.get("Vaccination Record Status"));
                    record.setClinicID((String) data.get("Clinic ID"));
                    record.setCitizenAddress((String) data.get("Citizen Address"));

                    // ⚠️ Xử lý trường Vaccination Date
                    Object vaccinationDateObject = data.get("Vaccination Date");
                    Map<String, Object> dateMapForAdapter = new HashMap<>();

                    if (vaccinationDateObject instanceof Map) {

                        record.setVaccinationDate((Map<String, Object>) vaccinationDateObject);
                    } else if (vaccinationDateObject instanceof Timestamp) {

                        dateMapForAdapter.put("__time__", vaccinationDateObject);
                        record.setVaccinationDate(dateMapForAdapter);
                    } else {
                        // Dữ liệu không đúng định dạng
                        record.setVaccinationDate(null);
                        Log.w(TAG, "Dữ liệu Vaccination Date không hợp lệ cho document: " + document.getId());
                    }

                    recordsList.add(record);

                } catch (Exception e) {
                    Log.e(TAG, "Lỗi chuyển đổi dữ liệu cho document: " + document.getId(), e);
                }
            }

            // 4. THIẾT LẬP ADAPTER
            VaccinationRecordAdapter adapter = new VaccinationRecordAdapter(CLinic_certificate.this, recordsList);
            listView.setAdapter(adapter);

        } else {
            Log.w(TAG, "Lỗi khi lấy documents.", task.getException());
            Toast.makeText(CLinic_certificate.this,
                    "Data loading error: " + task.getException().getMessage(),
                    Toast.LENGTH_LONG).show();
        }
    }
}