package com.example.vaccination.ui.admin;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.Spinner;
import android.widget.Toast;

import com.example.vaccination.R;
import com.example.vaccination.model.VaccineInventory;
import com.example.vaccination.adapter.InventoryAdapter;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.util.ArrayList;

public class InventoryActivity extends AppCompatActivity {

    private FirebaseFirestore db;
    private RecyclerView recyclerView;
    private InventoryAdapter adapter;
    private ArrayList<VaccineInventory> inventoryList = new ArrayList<>();
    private Spinner spinnerClinic;
    private Button btnViewStock, btnAddInventory;

    // 🔹 Danh sách ClinicID để hiển thị trong Spinner
    private ArrayList<String> clinicList = new ArrayList<>();
    private ArrayAdapter<String> spinnerAdapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_inventory);

        db = FirebaseFirestore.getInstance();
        recyclerView = findViewById(R.id.recyclerInventory);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        adapter = new InventoryAdapter(inventoryList);
        recyclerView.setAdapter(adapter);

        spinnerClinic = findViewById(R.id.spinnerClinic);
        btnViewStock = findViewById(R.id.btnViewStock);

        // 🔸 Khởi tạo Adapter cho Spinner (ban đầu rỗng)
        spinnerAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, clinicList);
        spinnerAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerClinic.setAdapter(spinnerAdapter);

        // 🔸 Gọi hàm load danh sách Clinic từ Firestore
        loadClinicList();

        btnViewStock.setOnClickListener(v -> {
            if (spinnerClinic.getSelectedItem() == null) {
                Toast.makeText(this, "⚠️Please select a clinic", Toast.LENGTH_SHORT).show();
                return;
            }
            String selectedClinic = spinnerClinic.getSelectedItem().toString();
            loadInventoryData(selectedClinic);
        });

        btnAddInventory = findViewById(R.id.btnAddInventory);

        btnAddInventory.setOnClickListener(v -> {
            String selectedClinic = spinnerClinic.getSelectedItem().toString();
            Intent intent = new Intent(InventoryActivity.this, AddInventoryActivity.class);
            intent.putExtra("clinicId", selectedClinic);
            startActivity(intent);
        });


    }
    // 🔹 Lấy danh sách ClinicID từ Firestore
    private void loadClinicList() {
        db.collection("Clinic")
                .get()
                .addOnSuccessListener(querySnapshot -> {
                    clinicList.clear();
                    for (QueryDocumentSnapshot doc : querySnapshot) {
                        String clinicId = doc.getString("ClinicID");
                        if (clinicId != null && !clinicId.isEmpty()) {
                            clinicList.add(clinicId);
                        }
                    }
                    if (clinicList.isEmpty()) {
                        Toast.makeText(this, "⚠️ There are no clinics in the system", Toast.LENGTH_SHORT).show();
                    } else {
                        Toast.makeText(this, "✅ Loaded" + clinicList.size() + " Clinic", Toast.LENGTH_SHORT).show();
                    }
                    spinnerAdapter.notifyDataSetChanged();
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(this, "❌ Error loading Clinic list:" + e.getMessage(), Toast.LENGTH_SHORT).show();
                    Log.e("INVENTORY", "Load clinic list error: ", e);
                });
    }

    // 🔹 Lấy dữ liệu tồn kho theo Clinic ID
    private void loadInventoryData(String clinicId) {
        db.collection("vaccine inventory")
                .whereEqualTo("Clinic ID", clinicId)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    inventoryList.clear();

                    for (QueryDocumentSnapshot doc : queryDocumentSnapshots) {
                        try {
                            VaccineInventory item = doc.toObject(VaccineInventory.class);
                            item.setVaccineInventoryId(doc.getId());

                            if (item.getVaccineName() == null) {
                                Log.w("INVENTORY_DATA", "VaccineName is null for Doc ID: " + doc.getId());
                                continue;
                            }

                            Log.d("INVENTORY_DATA", "✅ Loaded: " + item.getVaccineName());
                            inventoryList.add(item);
                        } catch (Exception e) {
                            Log.e("INVENTORY_DATA", "❌ Mapping error for: " + doc.getId(), e);
                            Toast.makeText(this, "Lỗi dữ liệu: " + doc.getId(), Toast.LENGTH_SHORT).show();
                        }
                    }

                    if (inventoryList.isEmpty()) {
                        Toast.makeText(this, "No inventory data for " + clinicId, Toast.LENGTH_SHORT).show();
                    }

                    adapter.notifyDataSetChanged();
                })
                .addOnFailureListener(e -> {
                    Log.e("INVENTORY_DATA", "❌ Lỗi tải dữ liệu Firestore: " + e.getMessage(), e);
                    Toast.makeText(this, "Lỗi tải dữ liệu: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }
}