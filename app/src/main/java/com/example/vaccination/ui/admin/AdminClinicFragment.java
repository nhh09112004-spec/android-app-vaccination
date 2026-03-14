package com.example.vaccination.ui.admin;


import android.Manifest;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.location.Location;
import android.os.Bundle;
import android.util.Log;
import android.view.*;
import android.widget.*;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import com.example.vaccination.R;
import com.example.vaccination.model.Clinic;
import com.example.vaccination.ui.admin.EditClinicActivity;
import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import com.example.vaccination.ui.citizen.ClinicMapActivity;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import android.app.Activity;


public class AdminClinicFragment extends Fragment {

    private FirebaseFirestore db;
    private FusedLocationProviderClient fusedLocationClient;
    private double userLat = 0, userLng = 0;
    private boolean locationLoaded = false;
    private boolean isAdmin = false;



    private static final int LOCATION_REQUEST_CODE = 100;
    private static final String PREF_NAME = "UserSession";




    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {

        View view = inflater.inflate(R.layout.fragment_clinic, container, false);
        Button btnAddClinic = view.findViewById(R.id.btnAddClinic);

// Kiểm tra role
        SharedPreferences prefs = requireContext().getSharedPreferences(PREF_NAME, requireContext().MODE_PRIVATE);
        String role = prefs.getString("Role", "");
        isAdmin = role.equals("Admin");

// 🔹 Hiển thị nút Add nếu là Admin
        if (isAdmin) {
            btnAddClinic.setVisibility(View.VISIBLE);
            btnAddClinic.setOnClickListener(v -> {
                Intent intent = new Intent(getContext(), AddClinicActivity.class);
                startActivity(intent);
            });
        }



        db = FirebaseFirestore.getInstance();
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(requireActivity());

        checkLocationPermission();

        return view;
    }


    private void checkLocationPermission() {
        if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.ACCESS_FINE_LOCATION)
                != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.ACCESS_FINE_LOCATION}, LOCATION_REQUEST_CODE);
        } else {
            getUserLocation();
        }
    }


    private void getUserLocation() {
        if (ActivityCompat.checkSelfPermission(requireContext(), Manifest.permission.ACCESS_FINE_LOCATION)
                != PackageManager.PERMISSION_GRANTED) return;

        fusedLocationClient.getLastLocation()
                .addOnSuccessListener(location -> {
                    if (location != null) {
                        userLat = location.getLatitude();
                        userLng = location.getLongitude();
                        locationLoaded = true;
                        Log.d("CLINIC_FRAGMENT", "User location: " + userLat + ", " + userLng);
                    }
                    //loadAllClinics();
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(requireContext(), "Unable to retrieve current location", Toast.LENGTH_SHORT).show();
                    //loadAllClinics();
                });
    }


    private void loadAllClinics() {
        LinearLayout layoutClinics = requireView().findViewById(R.id.layoutClinics);
        layoutClinics.removeAllViews();

        db.collection("Clinic")
                .get()
                .addOnSuccessListener(snapshots -> {
                    for (QueryDocumentSnapshot doc : snapshots) {
                        Clinic clinic = doc.toObject(Clinic.class);

                        // 🩺 Card hiển thị thông tin
                        LinearLayout card = new LinearLayout(requireContext());
                        card.setOrientation(LinearLayout.VERTICAL);
                        card.setPadding(16, 16, 16, 16);
                        card.setBackgroundResource(R.drawable.spinner_background);

                        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.WRAP_CONTENT
                        );
                        params.setMargins(0, 0, 0, 24);
                        card.setLayoutParams(params);

                        // 🖼 Ảnh phòng khám
                        ImageView img = new ImageView(requireContext());
                        img.setLayoutParams(new LinearLayout.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                700
                        ));
                        img.setScaleType(ImageView.ScaleType.CENTER_CROP);

                        int resId = getResources().getIdentifier(
                                clinic.getImage(), "drawable", requireContext().getPackageName());
                        img.setImageResource(resId != 0 ? resId : R.drawable.home_health_24px);
                        card.addView(img);

                        // 🏥 Tên
                        TextView name = new TextView(requireContext());
                        name.setText("🏥 " + clinic.getClinicName());
                        name.setTextSize(20);
                        name.setPadding(0, 12, 0, 4);
                        name.setTextColor(0xFF000000);
                        card.addView(name);

                        // 📍 Địa chỉ
                        TextView address = new TextView(requireContext());
                        address.setText("📍 " + clinic.getAddress());
                        address.setTextSize(16);
                        card.addView(address);

                        // 📞 SĐT
                        TextView phone = new TextView(requireContext());
                        phone.setText("📞 " + clinic.getPhoneNumber());
                        phone.setTextSize(16);
                        card.addView(phone);

                        // ✉️ Email
                        TextView email = new TextView(requireContext());
                        email.setText("✉️ " + clinic.getClinicEmail());
                        email.setTextSize(16);
                        card.addView(email);

                        // 🌐 Khoảng cách (nếu có vị trí)
                        if (locationLoaded && clinic.getLatitude() != 0 && clinic.getLongitude() != 0) {
                            float[] results = new float[1];
                            Location.distanceBetween(userLat, userLng, clinic.getLatitude(), clinic.getLongitude(), results);
                            float distanceKm = results[0] / 1000;
                            TextView distance = new TextView(requireContext());
                            distance.setText(String.format("📏 %.2f km từ vị trí của bạn", distanceKm));
                            distance.setTextSize(15);
                            distance.setPadding(0, 6, 0, 0);
                            card.addView(distance);
                        }

                        // 🔹 Nếu là admin → thêm 2 nút Sửa / Xóa
                        if (isAdmin) {
                            LinearLayout btnLayout = new LinearLayout(requireContext());
                            btnLayout.setOrientation(LinearLayout.HORIZONTAL);
                            btnLayout.setGravity(Gravity.END);
                            btnLayout.setPadding(0, 12, 0, 0);

                            Button btnEdit = new Button(requireContext());
                            btnEdit.setText("✏️ Edit");
                            btnEdit.setBackgroundColor(0xFF2196F3);
                            btnEdit.setTextColor(0xFFFFFFFF);
                            btnEdit.setOnClickListener(v -> {
                                Intent editIntent = new Intent(getContext(), EditClinicActivity.class);
                                editIntent.putExtra("clinicId", doc.getId());
                                editIntent.putExtra("clinicName", clinic.getClinicName());
                                editIntent.putExtra("address", clinic.getAddress());
                                editIntent.putExtra("phone", clinic.getPhoneNumber());
                                editIntent.putExtra("email", clinic.getClinicEmail());
                                editIntent.putExtra("image", clinic.getImage());
                                editIntent.putExtra("latitude", clinic.getLatitude());
                                editIntent.putExtra("longitude", clinic.getLongitude());
                                startActivity(editIntent);
                            });

                            Button btnDelete = new Button(requireContext());
                            btnDelete.setText("🗑️ Delete");
                            btnDelete.setBackgroundColor(0xFFE53935);
                            btnDelete.setTextColor(0xFFFFFFFF);
                            btnDelete.setOnClickListener(v -> {
                                new androidx.appcompat.app.AlertDialog.Builder(requireContext())
                                        .setTitle("Confirm Deletio")
                                        .setMessage("Are you sure you want to delete this clinic?\" This action cannot be undone.")
                                        .setIcon(android.R.drawable.ic_dialog_alert)
                                        .setPositiveButton("Delete", (dialog, which) -> {
                                            db.collection("Clinic").document(doc.getId())
                                                    .delete()
                                                    .addOnSuccessListener(aVoid -> {
                                                        Toast.makeText(requireContext(), "Clinic deleted", Toast.LENGTH_SHORT).show();
                                                        loadAllClinics(); // refresh danh sách
                                                    })
                                                    .addOnFailureListener(e ->
                                                            Toast.makeText(requireContext(), "Deletion Error: " + e.getMessage(), Toast.LENGTH_SHORT).show());
                                        })
                                        .setNegativeButton("Cancel", (dialog, which) -> dialog.dismiss())
                                        .show();
                            });


                            btnLayout.addView(btnEdit);
                            btnLayout.addView(btnDelete);
                            card.addView(btnLayout);
                        }

                        // 🧭 Click mở map (Citizen hoặc Admin đều được)
                        card.setOnClickListener(v -> {
                            Intent i = new Intent(getContext(), ClinicMapActivity.class);
                            i.putExtra("name", clinic.getClinicName());
                            i.putExtra("address", clinic.getAddress());
                            i.putExtra("phone", clinic.getPhoneNumber());
                            i.putExtra("email", clinic.getClinicEmail());
                            i.putExtra("lat", clinic.getLatitude());
                            i.putExtra("lng", clinic.getLongitude());
                            i.putExtra("userLat", userLat);
                            i.putExtra("userLng", userLng);
                            startActivity(i);
                        });

                        // ➕ Thêm card vào layout
                        layoutClinics.addView(card);
                    }
                })
                .addOnFailureListener(e -> Toast.makeText(requireContext(),
                        "❌ Error loading list: " + e.getMessage(),
                        Toast.LENGTH_SHORT).show());
    }

    /** 📋 Kết quả xin quyền vị trí **/
    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions,
                                           @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == LOCATION_REQUEST_CODE) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                getUserLocation();
            } else {
                Toast.makeText(requireContext(), "The application requires location permission to calculate the distance.", Toast.LENGTH_SHORT).show();
                loadAllClinics();
            }
        }
    }
    @Override
    public void onResume() {
        super.onResume();
        loadAllClinics();
    }



}
