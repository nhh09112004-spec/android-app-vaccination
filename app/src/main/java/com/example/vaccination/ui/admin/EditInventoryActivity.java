package com.example.vaccination.ui.admin;

import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.vaccination.R;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.HashMap;
import java.util.Map;

public class EditInventoryActivity extends AppCompatActivity {

    private EditText edtVaccineInventoryId, edtVaccineId, edtVaccineName,
            edtManufacturer, edtProductionDate, edtExpiryDate, edtReceivedDate,
            edtQuantity, edtRemaining, edtUsed, edtWasted, edtBatchStatus;
    private Button btnSaveChanges;

    private FirebaseFirestore db;
    private String inventoryId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_edit_inventory);

        db = FirebaseFirestore.getInstance();

        // 🔹 Ánh xạ view

        edtVaccineId = findViewById(R.id.edtVaccineId);
        edtVaccineName = findViewById(R.id.edtVaccineName);
        edtManufacturer = findViewById(R.id.edtManufacturer);
        edtProductionDate = findViewById(R.id.edtProductionDate);
        edtExpiryDate = findViewById(R.id.edtExpiryDate);
        edtReceivedDate = findViewById(R.id.edtReceivedDate);
        edtQuantity = findViewById(R.id.edtQuantity);
        edtRemaining = findViewById(R.id.edtRemaining);
        edtUsed = findViewById(R.id.edtUsed);
        edtWasted = findViewById(R.id.edtWasted);
        edtBatchStatus = findViewById(R.id.edtBatchStatus);
        btnSaveChanges = findViewById(R.id.btnSaveChanges);

        // 🔹 Lấy ID từ Intent
        inventoryId = getIntent().getStringExtra("inventoryId");

        if (inventoryId != null) {
            loadInventoryData(inventoryId);
        }

        btnSaveChanges.setOnClickListener(v -> saveChanges());
    }

    private void loadInventoryData(String id) {
        db.collection("vaccine inventory").document(id)
                .get()
                .addOnSuccessListener(doc -> {
                    if (doc.exists()) {
                        edtVaccineId.setText(doc.getString("Vaccine ID"));
                        edtVaccineName.setText(doc.getString("VaccineName"));
                        edtManufacturer.setText(doc.getString("Manufacturer"));
                        edtProductionDate.setText(doc.getString("Production date"));
                        edtExpiryDate.setText(doc.getString("Expiry date"));
                        edtReceivedDate.setText(doc.getString("Received date"));
                        edtQuantity.setText(String.valueOf(doc.getLong("Quantity")));
                        edtRemaining.setText(String.valueOf(doc.getLong("Remaining")));
                        edtUsed.setText(String.valueOf(doc.getLong("Used")));
                        edtWasted.setText(String.valueOf(doc.getLong("Wasted")));
                        edtBatchStatus.setText(doc.getString("Batch status"));
                    } else {
                        Toast.makeText(this, "❌ Data not found", Toast.LENGTH_SHORT).show();
                    }
                })
                .addOnFailureListener(e ->
                        Toast.makeText(this, "❌ Data loading error: " + e.getMessage(), Toast.LENGTH_SHORT).show());
    }

    private void saveChanges() {
        String manufacturer = edtManufacturer.getText().toString().trim();
        String prodDate = edtProductionDate.getText().toString().trim();
        String expiryDate = edtExpiryDate.getText().toString().trim();
        String receivedDate = edtReceivedDate.getText().toString().trim();
        String batchStatus = edtBatchStatus.getText().toString().trim();

        int quantity = parseIntSafe(edtQuantity.getText().toString());
        int remaining = parseIntSafe(edtRemaining.getText().toString());
        int used = parseIntSafe(edtUsed.getText().toString());
        int wasted = parseIntSafe(edtWasted.getText().toString());

        Map<String, Object> updateData = new HashMap<>();
        updateData.put("Manufacturer", manufacturer);
        updateData.put("Production date", prodDate);
        updateData.put("Expiry date", expiryDate);
        updateData.put("Received date", receivedDate);
        updateData.put("Batch status", batchStatus);
        updateData.put("Quantity", quantity);
        updateData.put("Remaining", remaining);
        updateData.put("Used", used);
        updateData.put("Wasted", wasted);

        db.collection("vaccine inventory").document(inventoryId)
                .update(updateData)
                .addOnSuccessListener(aVoid -> {
                    Toast.makeText(this, "✅Update successful!", Toast.LENGTH_SHORT).show();
                    finish();
                })
                .addOnFailureListener(e ->
                        Toast.makeText(this, "❌Update Error: " + e.getMessage(), Toast.LENGTH_SHORT).show());
    }

    private int parseIntSafe(String value) {
        try {
            return Integer.parseInt(value);
        } catch (Exception e) {
            return 0;
        }
    }
}
