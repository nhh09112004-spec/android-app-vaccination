package com.example.vaccination.ui.citizen;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.location.Location;
import android.os.Bundle;
import android.util.Log;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import com.example.vaccination.R;
import com.example.vaccination.model.Clinic;
import com.example.vaccination.model.VaccineInventory;
import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class ClinicListActivity extends AppCompatActivity {

    private LinearLayout clinicContainer;
    private FirebaseFirestore db;
    private List<Clinic> clinicList;
    private String vaccineName;
    private String sourceType;

    private FusedLocationProviderClient fusedLocationClient;
    private double userLat = 0, userLng = 0;
    private static final int LOCATION_REQUEST_CODE = 99;
    private boolean locationLoaded = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_clinic_list);
        setTitle("Clinics");

        clinicContainer = findViewById(R.id.clinicContainer);
        db = FirebaseFirestore.getInstance();
        clinicList = new ArrayList<>();

        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this);

        // Nhận dữ liệu từ intent
        Intent intent = getIntent();
        if (intent != null) {
            vaccineName = intent.getStringExtra("vaccineName");
            sourceType = intent.getStringExtra("source"); // "campaign" hoặc "vaccine"
        }

        // Xin quyền truy cập vị trí
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.ACCESS_FINE_LOCATION},
                    LOCATION_REQUEST_CODE);
        } else {
            getUserLocationAndLoadClinics();
        }
    }

    private void getUserLocationAndLoadClinics() {
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                != PackageManager.PERMISSION_GRANTED) return;

        fusedLocationClient.getLastLocation()
                .addOnSuccessListener(location -> {
                    if (location != null) {
                        userLat = location.getLatitude();
                        userLng = location.getLongitude();
                        locationLoaded = true;
                        Log.d("CLINIC_LIST", "User location: " + userLat + ", " + userLng);
                    } else {
                        Log.e("CLINIC_LIST", "Không lấy được vị trí");
                    }
                    loadClinicsByLogic();
                })
                .addOnFailureListener(e -> {
                    Log.e("CLINIC_LIST", "Lỗi lấy vị trí", e);
                    loadClinicsByLogic();
                });
    }

    private void loadClinicsByLogic() {
        if (vaccineName != null && !vaccineName.isEmpty()) {
            if ("vaccine".equals(sourceType)) {
                loadClinicsBySelectedVaccine(vaccineName);
            } else {
                loadClinicsByVaccine(vaccineName);
            }
        } else {
            Toast.makeText(this, "Vaccine name not found", Toast.LENGTH_SHORT).show();
        }
    }

    private void loadClinicsByVaccine(String vaccineName) {
        db.collection("vaccine inventory")
                .whereEqualTo("VaccineName", vaccineName)
                .get()
                .addOnSuccessListener(inventorySnapshots -> {
                    Set<String> clinicIDs = new HashSet<>();
                    for (QueryDocumentSnapshot doc : inventorySnapshots) {
                        VaccineInventory inv = doc.toObject(VaccineInventory.class);
                        if (inv.getClinicId() != null) clinicIDs.add(inv.getClinicId());
                    }
                    if (!clinicIDs.isEmpty()) loadClinicDetails(clinicIDs);
                })
                .addOnFailureListener(e ->
                        Toast.makeText(this, "Error loading vaccine data: " + e.getMessage(), Toast.LENGTH_SHORT).show()
                );
    }

    private void loadClinicsBySelectedVaccine(String vaccineName) {
        db.collection("vaccine inventory")
                .whereEqualTo("VaccineName", vaccineName)
                .get()
                .addOnSuccessListener(inventorySnapshots -> {
                    Set<String> clinicIDs = new HashSet<>();
                    for (QueryDocumentSnapshot doc : inventorySnapshots) {
                        VaccineInventory inv = doc.toObject(VaccineInventory.class);
                        if (inv.getClinicId() != null) clinicIDs.add(inv.getClinicId());
                    }
                    if (!clinicIDs.isEmpty()) loadClinicDetails(clinicIDs);
                })
                .addOnFailureListener(e ->
                        Toast.makeText(this, "Error loading clinics: " + e.getMessage(), Toast.LENGTH_SHORT).show()
                );
    }

    private void loadClinicDetails(Set<String> clinicIDs) {
        db.collection("Clinic")
                .whereIn("ClinicID", new ArrayList<>(clinicIDs))
                .get()
                .addOnSuccessListener(clinicSnapshots -> {
                    clinicList.clear();
                    clinicContainer.removeAllViews();

                    for (QueryDocumentSnapshot doc : clinicSnapshots) {
                        Clinic clinic = doc.toObject(Clinic.class);
                        clinicList.add(clinic);

                        // 🔹 Lấy tên ảnh từ Firestore
                        String imageName = doc.getString("image"); // ví dụ "clinic1"
                        int imageResId = R.drawable.home_health_24px;
                        if (imageName != null && !imageName.isEmpty()) {
                            int resId = getResources().getIdentifier(
                                    imageName.toLowerCase(), "drawable", getPackageName());
                            if (resId != 0) imageResId = resId;
                        }

                        // 👉 Tính khoảng cách
                        String distanceText = "";
                        if (locationLoaded && clinic.getLatitude() != 0 && clinic.getLongitude() != 0) {
                            float[] result = new float[1];
                            Location.distanceBetween(userLat, userLng,
                                    clinic.getLatitude(), clinic.getLongitude(), result);
                            double distanceKm = result[0] / 1000.0;
                            distanceText = String.format("📏 from you: %.2f km", distanceKm);
                        }

                        // 👉 Tạo layout cho mỗi clinic
                        LinearLayout itemLayout = new LinearLayout(this);
                        itemLayout.setOrientation(LinearLayout.VERTICAL);
                        itemLayout.setPadding(20, 20, 20, 20);
                        itemLayout.setBackgroundResource(android.R.drawable.dialog_holo_light_frame);
                        itemLayout.setLayoutParams(new LinearLayout.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.WRAP_CONTENT
                        ));
                        itemLayout.setOnClickListener(v -> openClinicMap(clinic));

                        // 🖼 Hình ảnh phòng khám
                        ImageView img = new ImageView(this);
                        img.setLayoutParams(new LinearLayout.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                dpToPx(200)
                        ));
                        img.setScaleType(ImageView.ScaleType.CENTER_CROP);
                        img.setImageResource(imageResId); // dùng ảnh trong drawable
                        itemLayout.addView(img);

                        // 🏥 Tên
                        TextView name = new TextView(this);
                        name.setText("🏥 " + clinic.getClinicName());
                        name.setTextSize(18);
                        name.setPadding(0, 10, 0, 5);
                        itemLayout.addView(name);

                        // 📍 Địa chỉ
                        TextView address = new TextView(this);
                        address.setText("📍 " + clinic.getAddress());
                        itemLayout.addView(address);

                        // 📞 Số điện thoại
                        TextView phone = new TextView(this);
                        phone.setText("📞 " + clinic.getPhoneNumber());
                        itemLayout.addView(phone);

                        // ✉️ Email
                        TextView email = new TextView(this);
                        email.setText("✉️ " + clinic.getClinicEmail());
                        itemLayout.addView(email);

                        // 📏 Khoảng cách
                        if (!distanceText.isEmpty()) {
                            TextView distance = new TextView(this);
                            distance.setText(distanceText);
                            distance.setPadding(0, 5, 0, 10);
                            itemLayout.addView(distance);
                        }

                        clinicContainer.addView(itemLayout);
                    }
                })
                .addOnFailureListener(e ->
                        Toast.makeText(this, "Error loading clinic details: " + e.getMessage(), Toast.LENGTH_SHORT).show()
                );
    }

    private void openClinicMap(Clinic clinic) {
        Intent i = new Intent(this, ClinicMapActivity.class);
        i.putExtra("name", clinic.getClinicName());
        i.putExtra("address", clinic.getAddress());
        i.putExtra("phone", clinic.getPhoneNumber());
        i.putExtra("email", clinic.getClinicEmail());
        i.putExtra("lat", clinic.getLatitude());
        i.putExtra("lng", clinic.getLongitude());
        i.putExtra("userLat", userLat);
        i.putExtra("userLng", userLng);
        startActivity(i);
    }

    private int dpToPx(int dp) {
        float density = getResources().getDisplayMetrics().density;
        return Math.round(dp * density);
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions,
                                           @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == LOCATION_REQUEST_CODE) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                getUserLocationAndLoadClinics();
            } else {
                Toast.makeText(this, "The application requires location permission to display the distance.", Toast.LENGTH_SHORT).show();
                loadClinicsByLogic();
            }
        }
    }
}