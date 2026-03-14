package com.example.vaccination.ui.admin;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ListView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.vaccination.R;
import com.example.vaccination.adapter.VaccineAdapter;
import com.example.vaccination.model.Vaccine;
import com.example.vaccination.ui.citizen.VaccineDetailActivity;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;


import java.util.ArrayList;

public class AdminVaccineFragment extends Fragment {

    private ListView listVaccines;
    private FirebaseFirestore db;
    private ArrayList<Vaccine> vaccineObjects;
    private static final String TAG = "ADMIN_VACCINE_FRAGMENT";
    private static final String PREF_NAME = "UserSession";
    private VaccineAdapter adapter;
    private boolean isAdmin = false;
    private Button btnAddVaccine;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {

        View root = inflater.inflate(R.layout.fragment_vaccine, container, false);

        listVaccines = root.findViewById(R.id.listVaccines);
        btnAddVaccine = root.findViewById(R.id.btnAddVaccine);

        SharedPreferences prefs = requireContext().getSharedPreferences(PREF_NAME, requireContext().MODE_PRIVATE);
        String role = prefs.getString("Role", "");
        isAdmin = role.equals("Admin");

        // 2️⃣ Hiển thị nút Add nếu là Admin
        if (isAdmin) {
            btnAddVaccine.setVisibility(View.VISIBLE);
            btnAddVaccine.setOnClickListener(v -> {
                Intent intent = new Intent(getContext(), AddVaccineActivity.class);
                startActivity(intent);
            });
        } else {
            btnAddVaccine.setVisibility(View.GONE);
        }

        // 3️⃣ Khởi tạo Firestore và danh sách vaccine
        db = FirebaseFirestore.getInstance();
        vaccineObjects = new ArrayList<>();

        // 4️⃣ Khởi tạo Adapter
        adapter = new VaccineAdapter(requireContext(), vaccineObjects, isAdmin, new VaccineAdapter.OnVaccineActionListener() {
            @Override
            public void onEdit(Vaccine vaccine) {
                    Intent intent = new Intent(getContext(),EditVaccineActivity.class);
                intent.putExtra("VaccineID", vaccine.getVaccineId());
                intent.putExtra("VaccineName", vaccine.getVaccineName());
                intent.putExtra("Manufacturer", vaccine.getManufacturer());
                intent.putExtra("ProductionDate", vaccine.getProductionDate());
                intent.putExtra("ExpiryDate", vaccine.getExpiryDate());
                intent.putExtra("Price", vaccine.getPrice());
                intent.putExtra("Description", vaccine.getDescription());
                intent.putExtra("ImageUrl", vaccine.getImageUrl());
                startActivity(intent);
            }

            @Override
            public void onDelete(Vaccine vaccine) {
                new androidx.appcompat.app.AlertDialog.Builder(requireContext())
                        .setTitle("Confirm Vaccine Deletion")
                        .setMessage("Are you sure you want to delete vaccine \"" + vaccine.getVaccineName() + "\" không?")
                        .setPositiveButton("Delete", (dialog, which) -> {
                            db.collection("Vaccine")
                                    .document(vaccine.getVaccineId()) // ✅ vì docID = VaccineID
                                    .delete()
                                    .addOnSuccessListener(aVoid -> {
                                        vaccineObjects.remove(vaccine);
                                        adapter.notifyDataSetChanged();
                                        Toast.makeText(getContext(), "Vaccine deleted", Toast.LENGTH_SHORT).show();
                                    })
                                    .addOnFailureListener(e ->
                                            Toast.makeText(getContext(), "Deletion failed: " + e.getMessage(), Toast.LENGTH_SHORT).show());
                        })
                        .setNegativeButton("Hủy", (dialog, which) -> dialog.dismiss())
                        .show();
            }

        });

        listVaccines.setAdapter(adapter);

        // 5️⃣ Click vào item để mở VaccineDetailActivity
        listVaccines.setOnItemClickListener((parent, itemView, position, id) -> {
            Vaccine selected = vaccineObjects.get(position);

            Intent intent = new Intent(getContext(), VaccineDetailActivity.class);
            intent.putExtra("VaccineID", selected.getVaccineId());
            intent.putExtra("VaccineName", selected.getVaccineName());
            intent.putExtra("Manufacturer", selected.getManufacturer());
            intent.putExtra("ProductionDate", selected.getProductionDate());
            intent.putExtra("ExpiryDate", selected.getExpiryDate());
            intent.putExtra("Description", selected.getDescription());
            intent.putExtra("ImageUrl", selected.getImageUrl());
            intent.putExtra("Price", selected.getPrice());

            startActivity(intent);
        });

        // 6️⃣ Load dữ liệu vaccine
        loadVaccines();

        return root;
    }

    private void loadVaccines() {
        Log.d(TAG, "🔄 Loading vaccines from Firestore...");
        db.collection("Vaccine")
                .get()
                .addOnSuccessListener(snapshots -> {
                    vaccineObjects.clear();

                    for (QueryDocumentSnapshot doc : snapshots) {
                        Vaccine vaccine = new Vaccine();
                        vaccine.setVaccineId(doc.getString("Vaccine ID"));
                        vaccine.setVaccineName(doc.getString("Vaccine Name"));
                        vaccine.setManufacturer(doc.getString("Manufacturer"));
                        vaccine.setProductionDate(doc.getString("Production date"));
                        vaccine.setExpiryDate(doc.getString("Expiry date"));
                        vaccine.setPrice(doc.getLong("Price") != null ? doc.getLong("Price") : 0);
                        vaccine.setDescription(doc.getString("description"));
                        vaccine.setImageUrl(doc.getString("imageUrl"));

                        if (vaccine.getVaccineName() != null) {
                            vaccineObjects.add(vaccine);
                        }
                    }

                    adapter.notifyDataSetChanged();
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "❌ Error loading vaccines: " + e.getMessage(), e);
                    Toast.makeText(requireContext(), "Error loading vaccines: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }

    @Override
    public void onResume() {
        super.onResume();
        loadVaccines(); //load realtime
    }

}