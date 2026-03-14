package com.example.vaccination.ui.admin;

import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.vaccination.R;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

public class AddInventoryActivity extends AppCompatActivity {

    private TextView tvClinicId;
    private Spinner spinnerVaccine;
    private EditText edtVaccineId, edtVaccineName, edtManufacturer,
            edtProductionDate, edtExpiryDate, edtReceivedDate, edtQuantity;
    private Button btnSaveInventory;

    private FirebaseFirestore db;
    private ArrayList<String> vaccineNames = new ArrayList<>();
    private Map<String, Map<String, Object>> vaccineData = new HashMap<>();

    private String selectedClinicId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_inventory);

        db = FirebaseFirestore.getInstance();

        // 🔹 Ánh xạ view
        tvClinicId = findViewById(R.id.tvClinicId);
        spinnerVaccine = findViewById(R.id.spinnerVaccine);
        edtVaccineId = findViewById(R.id.edtVaccineId);
        edtVaccineName = findViewById(R.id.edtVaccineName);
        edtManufacturer = findViewById(R.id.edtManufacturer);
        edtProductionDate = findViewById(R.id.edtProductionDate);
        edtExpiryDate = findViewById(R.id.edtExpiryDate);
        edtReceivedDate = findViewById(R.id.edtReceivedDate);
        edtQuantity = findViewById(R.id.edtQuantity);
        btnSaveInventory = findViewById(R.id.btnSaveInventory);

        // 🔹 Lấy Clinic ID được truyền qua Intent
        selectedClinicId = getIntent().getStringExtra("clinicId");
        tvClinicId.setText("Clinic ID: " + selectedClinicId);

        // 🔹 Load danh sách vaccine từ Firestore
        loadVaccineList();

        // 🔹 Sự kiện lưu
        btnSaveInventory.setOnClickListener(v -> saveInventory());
    }

    private void loadVaccineList() {
        db.collection("Vaccine")
                .get()
                .addOnSuccessListener(querySnapshot -> {
                    vaccineNames.clear();
                    for (DocumentSnapshot doc : querySnapshot.getDocuments()) {
                        String name = doc.getString("Vaccine Name");
                        if (name != null) {
                            vaccineNames.add(name);
                            vaccineData.put(name, doc.getData());
                        }
                    }

                    ArrayAdapter<String> adapter = new ArrayAdapter<>(this,
                            android.R.layout.simple_spinner_item, vaccineNames);
                    adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
                    spinnerVaccine.setAdapter(adapter);

                    spinnerVaccine.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener() {
                        @Override
                        public void onItemSelected(android.widget.AdapterView<?> parent,
                                                   android.view.View view, int position, long id) {
                            String selectedVaccine = vaccineNames.get(position);
                            Map<String, Object> data = vaccineData.get(selectedVaccine);
                            if (data != null) {
                                edtVaccineId.setText((String) data.get("Vaccine ID"));
                                edtVaccineName.setText((String) data.get("Vaccine Name"));
                                edtManufacturer.setText((String) data.get("Manufacturer"));
                            }
                        }

                        @Override
                        public void onNothingSelected(android.widget.AdapterView<?> parent) { }
                    });
                })
                .addOnFailureListener(e ->
                        Toast.makeText(this, "❌ Lỗi tải vaccine: " + e.getMessage(), Toast.LENGTH_SHORT).show());
    }

    private void saveInventory() {
        String vaccineName = spinnerVaccine.getSelectedItem().toString();
        String vaccineId = edtVaccineId.getText().toString().trim();
        String manufacturer = edtManufacturer.getText().toString().trim();
        String production = edtProductionDate.getText().toString().trim();
        String expiry = edtExpiryDate.getText().toString().trim();
        String received = edtReceivedDate.getText().toString().trim();
        String quantityStr = edtQuantity.getText().toString().trim();

        if (vaccineName.isEmpty() || vaccineId.isEmpty() || manufacturer.isEmpty()
                || production.isEmpty() || expiry.isEmpty() || received.isEmpty() || quantityStr.isEmpty()) {
            Toast.makeText(this, "⚠️Please enter all required information.", Toast.LENGTH_SHORT).show();
            return;
        }

        int quantity = Integer.parseInt(quantityStr);

        // 🔢 Tự tạo ID kiểu IV250000
        db.collection("vaccine inventory").get()
                .addOnSuccessListener(snapshot -> {
                    int max = 250000;
                    for (DocumentSnapshot doc : snapshot.getDocuments()) {
                        String id = doc.getId();
                        if (id.startsWith("IV")) {
                            try {
                                int num = Integer.parseInt(id.substring(2));
                                if (num > max) max = num;
                            } catch (Exception ignored) {}
                        }
                    }
                    String newId = "IV" + (max + 1);
                    Map<String, Object> data = new HashMap<>();
                    data.put("Vaccine Inventory ID", newId);
                    data.put("Clinic ID", selectedClinicId);
                    data.put("VaccineName", vaccineName);
                    data.put("Vaccine ID", vaccineId);
                    data.put("Manufacturer", manufacturer);
                    data.put("Production date", production);
                    data.put("Expiry date", expiry);
                    data.put("Received date", received);
                    data.put("Quantity", quantity);
                    data.put("Remaining", quantity);
                    data.put("Used", 0);
                    data.put("Wasted", 0);
                    data.put("Batch status", "Available");

                    db.collection("vaccine inventory").document(newId)
                            .set(data)
                            .addOnSuccessListener(aVoid -> {
                                    Toast.makeText(this, "✅ Vaccine inventory added!", Toast.LENGTH_SHORT).show();
                                finish();
                            })
                            .addOnFailureListener(e ->
                                    Toast.makeText(this, "❌ Lỗi thêm: " + e.getMessage(), Toast.LENGTH_SHORT).show());
                });
    }
}
