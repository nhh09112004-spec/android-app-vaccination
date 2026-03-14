package com.example.vaccination.ui.citizen;

import android.content.Intent;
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
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.util.ArrayList;

public class VaccineFragment extends Fragment {

    private ListView listVaccines;
    private FirebaseFirestore db;
    private ArrayList<Vaccine> vaccineObjects;
    private static final String TAG = "DEBUG_VACCINE_FRAGMENT";
    private VaccineAdapter adapter;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {

        View view = inflater.inflate(R.layout.fragment_vaccine, container, false);
        listVaccines = view.findViewById(R.id.listVaccines);
        Button btnAddVaccine = view.findViewById(R.id.btnAddVaccine);
        btnAddVaccine.setVisibility(View.GONE);

        db = FirebaseFirestore.getInstance();
        vaccineObjects = new ArrayList<>();

        adapter = new VaccineAdapter(requireContext(), vaccineObjects);
        listVaccines.setAdapter(adapter);

        loadVaccines();

        listVaccines.setOnItemClickListener((parent, v, position, id) -> {
            Vaccine selected = vaccineObjects.get(position);
            Log.d(TAG, "🧭 Selected vaccine: " + selected.getVaccineName());

            Intent intent = new Intent(getContext(), VaccineDetailActivity.class);
            intent.putExtra("VaccineID", selected.getVaccineId());
            intent.putExtra("VaccineName", selected.getVaccineName());
            intent.putExtra("Manufacturer", selected.getManufacturer());
            intent.putExtra("ProductionDate", selected.getProductionDate());
            intent.putExtra("ExpiryDate", selected.getExpiryDate());
            intent.putExtra("Description", selected.getDescription());
            intent.putExtra("ImageUrl", selected.getImageUrl());

            if (selected.getPrice() > 0) {
                intent.putExtra("Price", selected.getPrice());
            }

            startActivity(intent);
        });

        return view;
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
}