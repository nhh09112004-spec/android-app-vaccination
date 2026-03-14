package com.example.vaccination.ui.admin;

import androidx.appcompat.app.AppCompatActivity;
import android.app.ProgressDialog;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;
import com.example.vaccination.R;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import java.util.HashMap;
import java.util.Map;

public class AddVaccineActivity extends AppCompatActivity {

    private EditText etName, etDescription, etExpiry, etProduction, etManufacturer, etPrice, etTotalDoses, etImageUrl;
    private Button btnAdd;
    private FirebaseFirestore db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_vaccine);
        setTitle("Add Vaccine");

        db = FirebaseFirestore.getInstance();

        etName = findViewById(R.id.etName);
        etDescription = findViewById(R.id.etDescription);
        etExpiry = findViewById(R.id.etExpiry);
        etProduction = findViewById(R.id.etProduction);
        etManufacturer = findViewById(R.id.etManufacturer);
        etPrice = findViewById(R.id.etPrice);
        etTotalDoses = findViewById(R.id.etTotalDoses);
        etImageUrl = findViewById(R.id.etImageUrl);
        btnAdd = findViewById(R.id.btnUpload);

        btnAdd.setOnClickListener(v -> addVaccine());
    }

    private void addVaccine() {
        String name = etName.getText().toString().trim();
        String desc = etDescription.getText().toString().trim();
        String expiry = etExpiry.getText().toString().trim();
        String production = etProduction.getText().toString().trim();
        String manufacturer = etManufacturer.getText().toString().trim();
        String priceStr = etPrice.getText().toString().trim();
        String totalDoses = etTotalDoses.getText().toString().trim();
        String imageUrl = etImageUrl.getText().toString().trim();

        if (name.isEmpty() || desc.isEmpty() || expiry.isEmpty() || production.isEmpty()
                || manufacturer.isEmpty() || priceStr.isEmpty() || totalDoses.isEmpty() || imageUrl.isEmpty()) {
            Toast.makeText(this, "Please fill all fields", Toast.LENGTH_SHORT).show();
            return;
        }

        double price;
        try {
            price = Double.parseDouble(priceStr);
        } catch (NumberFormatException e) {
            Toast.makeText(this, "Price must be a number", Toast.LENGTH_SHORT).show();
            return;
        }

        ProgressDialog progressDialog = new ProgressDialog(this);
        progressDialog.setTitle("Adding Vaccine...");
        progressDialog.setCancelable(false);
        progressDialog.show();

        db.collection("Vaccine")
                .orderBy("Vaccine ID", Query.Direction.DESCENDING)
                .limit(1)
                .get()
                .addOnSuccessListener(snapshot -> {

                    final String[] newID = {"V250001"}; // default nếu chưa có

                    if (!snapshot.isEmpty()) {
                        for (QueryDocumentSnapshot doc : snapshot) {
                            String lastID = doc.getString("Vaccine ID");
                            if (lastID != null && lastID.startsWith("V25")) {
                                try {
                                    int num = Integer.parseInt(lastID.substring(3));
                                    num++;
                                    newID[0] = "V25" + String.format("%04d", num);
                                } catch (NumberFormatException e) {
                                    e.printStackTrace();
                                }
                            }
                        }
                    }

                    Map<String, Object> vaccine = new HashMap<>();
                    vaccine.put("Vaccine ID", newID[0]);
                    vaccine.put("Vaccine Name", name);
                    vaccine.put("description", desc);
                    vaccine.put("Expiry Date", expiry);
                    vaccine.put("Production Date", production);
                    vaccine.put("Manufacturer", manufacturer);
                    vaccine.put("Price", price);
                    vaccine.put("Total Doses", totalDoses);
                    vaccine.put("imageUrl", imageUrl);

                    db.collection("Vaccine")
                            .document(newID[0])
                            .set(vaccine)
                            .addOnSuccessListener(docRef -> {
                                progressDialog.dismiss();
                                Toast.makeText(this, "✅ Vaccine added: " + newID[0], Toast.LENGTH_SHORT).show();
                                finish();
                            })
                            .addOnFailureListener(e -> {
                                progressDialog.dismiss();
                                Toast.makeText(this, "❌ Failed to add vaccine: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                            });
                })
                .addOnFailureListener(e -> {
                    progressDialog.dismiss();
                    Toast.makeText(this, "❌ Failed to check last VaccineID: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }
}
