package com.example.vaccination.ui.admin;

import android.os.Bundle;
import android.text.TextUtils;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.example.vaccination.R;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;

public class AddClinicActivity extends AppCompatActivity {

    private EditText etClinicName, etAddress, etPhone, etEmail, etImage, etLatitude, etLongitude;
    private Button btnSave, btnCancel;
    private FirebaseFirestore db;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_clinic);
        setTitle("Add New Clinic");

        db = FirebaseFirestore.getInstance();

        etClinicName = findViewById(R.id.etClinicName);
        etAddress = findViewById(R.id.etAddress);
        etPhone = findViewById(R.id.etPhone);
        etEmail = findViewById(R.id.etEmail);
        etImage = findViewById(R.id.etImage);
        etLatitude = findViewById(R.id.etLatitude);
        etLongitude = findViewById(R.id.etLongitude);
        btnSave = findViewById(R.id.btnSaveClinic);
        btnCancel = findViewById(R.id.btnCancelClinic);

        btnSave.setOnClickListener(v -> addClinic());
        btnCancel.setOnClickListener(v -> finish());
    }

    private void addClinic() {
        String name = etClinicName.getText().toString().trim();
        String address = etAddress.getText().toString().trim();
        String phone = etPhone.getText().toString().trim();
        String email = etEmail.getText().toString().trim();
        String image = etImage.getText().toString().trim();
        String latStr = etLatitude.getText().toString().trim();
        String lngStr = etLongitude.getText().toString().trim();

        if (TextUtils.isEmpty(name) || TextUtils.isEmpty(address) ||
                TextUtils.isEmpty(phone) || TextUtils.isEmpty(email)) {
            Toast.makeText(this, "Please fill all required fields", Toast.LENGTH_SHORT).show();
            return;
        }

        double latitude, longitude;
        try {
            latitude = Double.parseDouble(latStr);
            longitude = Double.parseDouble(lngStr);
        } catch (Exception e) {
            Toast.makeText(this, "Invalid latitude/longitude", Toast.LENGTH_SHORT).show();
            return;
        }

        // 🔹 Lấy ClinicID lớn nhất hiện có
        db.collection("Clinic")
                .get()
                .addOnSuccessListener(snapshot -> {
                    String nextId = "CN1-000"; // default

                    if (!snapshot.isEmpty()) {
                        String maxId = snapshot.getDocuments().stream()
                                .map(doc -> doc.getString("ClinicID"))
                                .filter(id -> id != null && id.startsWith("CN"))
                                .max(Comparator.comparingInt(id -> {
                                    try {
                                        return Integer.parseInt(id.substring(2, id.indexOf('-')));
                                    } catch (Exception e) {
                                        return 0;
                                    }
                                }))
                                .orElse("CN0-000");

                        int nextNumber = Integer.parseInt(maxId.substring(2, maxId.indexOf('-'))) + 1;
                        nextId = "CN" + nextNumber + "-000";
                    }

                    // ✅ Dùng Map để đảm bảo field name đúng với Firestore
                    Map<String, Object> clinicData = new HashMap<>();
                    clinicData.put("ClinicID", nextId);
                    clinicData.put("Clinic_Name", name);
                    clinicData.put("Address", address);
                    clinicData.put("Phone_Number", phone);
                    clinicData.put("Clinic_Email", email);
                    clinicData.put("image", image);
                    clinicData.put("latitude", latitude);
                    clinicData.put("longitude", longitude);

                    // 🔹 Lưu lên Firestore
                    db.collection("Clinic").document(nextId)
                            .set(clinicData)
                            .addOnSuccessListener(aVoid -> {
                                Toast.makeText(this, "Clinic added successfully!", Toast.LENGTH_SHORT).show();
                                setResult(RESULT_OK); // ✅ để ClinicFragment refresh
                                finish();
                            })
                            .addOnFailureListener(e ->
                                    Toast.makeText(this, "Error: " + e.getMessage(), Toast.LENGTH_SHORT).show());
                })
                .addOnFailureListener(e ->
                        Toast.makeText(this, "Failed to load clinics: " + e.getMessage(), Toast.LENGTH_SHORT).show());
    }
}
