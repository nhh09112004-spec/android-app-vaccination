package com.example.vaccination.ui.admin;

import android.os.Bundle;
import android.util.Log;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.example.vaccination.R;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.HashMap;
import java.util.Map;

public class EditClinicActivity extends AppCompatActivity {

    private static final String TAG = "EDIT_CLINIC";

    private EditText etClinicName, etAddress, etEmail, etPhone, etImage, etLatitude, etLongitude;
    private Button btnSave, btnCancel;

    private String clinicId;
    private FirebaseFirestore db;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_edit_clinic);
        setTitle("Edit Clinic");

        db = FirebaseFirestore.getInstance();

        // 🔗 Ánh xạ view
        etClinicName = findViewById(R.id.etClinicName);
        etAddress = findViewById(R.id.etAddress);
        etEmail = findViewById(R.id.etEmail);
        etPhone = findViewById(R.id.etPhone);
        etImage = findViewById(R.id.etImage);
        etLatitude = findViewById(R.id.etLatitude);
        etLongitude = findViewById(R.id.etLongitude);
        btnSave = findViewById(R.id.btnSave);
        btnCancel = findViewById(R.id.btnCancel);

        // 📥 Lấy dữ liệu từ intent gửi qua
        if (getIntent() != null) {
            clinicId = getIntent().getStringExtra("clinicId");
            etClinicName.setText(getIntent().getStringExtra("clinicName"));
            etAddress.setText(getIntent().getStringExtra("address"));
            etEmail.setText(getIntent().getStringExtra("email"));
            etPhone.setText(getIntent().getStringExtra("phone"));
            etImage.setText(getIntent().getStringExtra("image"));
            etLatitude.setText(String.valueOf(getIntent().getDoubleExtra("latitude", 0)));
            etLongitude.setText(String.valueOf(getIntent().getDoubleExtra("longitude", 0)));
        }

        btnSave.setOnClickListener(v -> saveClinic());
        btnCancel.setOnClickListener(v -> finish());
    }

    private void saveClinic() {
        if (clinicId == null || clinicId.isEmpty()) {
            Toast.makeText(this, "Invalid clinic ID", Toast.LENGTH_SHORT).show();
            return;
        }

        String name = etClinicName.getText().toString().trim();
        String address = etAddress.getText().toString().trim();
        String email = etEmail.getText().toString().trim();
        String phone = etPhone.getText().toString().trim();
        String image = etImage.getText().toString().trim();
        double latitude, longitude;

        try {
            latitude = Double.parseDouble(etLatitude.getText().toString().trim());
            longitude = Double.parseDouble(etLongitude.getText().toString().trim());
        } catch (NumberFormatException e) {
            Toast.makeText(this, "Invalid coordinates", Toast.LENGTH_SHORT).show();
            return;
        }

        Map<String, Object> clinicUpdate = new HashMap<>();
        clinicUpdate.put("Clinic_Name", name);
        clinicUpdate.put("Address", address);
        clinicUpdate.put("Clinic_Email", email);
        clinicUpdate.put("Phone_Number", phone);
        clinicUpdate.put("image", image);
        clinicUpdate.put("latitude", latitude);
        clinicUpdate.put("longitude", longitude);

        // 🔄 Cập nhật dữ liệu lên Firestore
        db.collection("Clinic").document(clinicId)
                .update(clinicUpdate)
                .addOnSuccessListener(aVoid -> {
                    Toast.makeText(this, "Clinic updated successfully", Toast.LENGTH_SHORT).show();
                    finish();
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Update failed: " + e.getMessage(), e);
                    Toast.makeText(this, "Failed to update clinic", Toast.LENGTH_SHORT).show();
                });
    }
}
