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

public class EditVaccineActivity extends AppCompatActivity {

    private static final String TAG = "EDIT_VACCINE";

    private EditText etName, etManufacturer, etProduction, etExpiry, etPrice, etDescription, etImageUrl;
    private Button btnSave, btnCancel;

    private String vaccineId;

    private FirebaseFirestore db;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_edit_vaccine);
        setTitle("Edit Vaccine");

        // 🔗 Liên kết view
        etName = findViewById(R.id.etName);
        etManufacturer = findViewById(R.id.etManufacturer);
        etProduction = findViewById(R.id.etProductionDate);
        etExpiry = findViewById(R.id.etExpiryDate);
        etPrice = findViewById(R.id.etPrice);
        etDescription = findViewById(R.id.etDescription);
        etImageUrl = findViewById(R.id.etImageUrl);

        btnSave = findViewById(R.id.btnSave);
        btnCancel = findViewById(R.id.btnCancel);

        db = FirebaseFirestore.getInstance();

        // 🔍 Lấy dữ liệu từ intent
        if (getIntent() != null) {
            vaccineId = getIntent().getStringExtra("VaccineID");
            etName.setText(getIntent().getStringExtra("VaccineName"));
            etManufacturer.setText(getIntent().getStringExtra("Manufacturer"));
            etProduction.setText(getIntent().getStringExtra("ProductionDate"));
            etExpiry.setText(getIntent().getStringExtra("ExpiryDate"));
            etPrice.setText(String.valueOf(getIntent().getLongExtra("Price", 0)));
            etDescription.setText(getIntent().getStringExtra("Description"));
            etImageUrl.setText(getIntent().getStringExtra("ImageUrl"));
        }

        btnSave.setOnClickListener(v -> saveVaccine());
        btnCancel.setOnClickListener(v -> finish());
    }

    private void saveVaccine() {
        if (vaccineId == null || vaccineId.isEmpty()) {
            Toast.makeText(this, "Invalid vaccine ID", Toast.LENGTH_SHORT).show();
            return;
        }

        String name = etName.getText().toString().trim();
        String manufacturer = etManufacturer.getText().toString().trim();
        String production = etProduction.getText().toString().trim();
        String expiry = etExpiry.getText().toString().trim();
        String description = etDescription.getText().toString().trim();
        String imageUrl = etImageUrl.getText().toString().trim();
        long price = 0;

        try {
            price = Long.parseLong(etPrice.getText().toString().trim());
        } catch (NumberFormatException e) {
            Toast.makeText(this, "Invalid price value", Toast.LENGTH_SHORT).show();
            return;
        }

        // 🔄 Cập nhật Firestore
        db.collection("Vaccine").document(vaccineId)
                .update(
                        "Vaccine Name", name,
                        "Manufacturer", manufacturer,
                        "Production date", production,
                        "Expiry date", expiry,
                        "Price", price,
                        "description", description,
                        "imageUrl", imageUrl
                )
                .addOnSuccessListener(aVoid -> {
                    Toast.makeText(this, "Updated successfully", Toast.LENGTH_SHORT).show();
                    finish();
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Update failed: " + e.getMessage(), e);
                    Toast.makeText(this, "Update failed: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }
}