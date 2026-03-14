package com.example.vaccination.ui.citizen;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ListView;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.vaccination.MainActivity;
import com.example.vaccination.R;
// QUAN TRỌNG: Import Activity chat mới
import com.example.vaccination.chat.ui.DoctorListActivity;
import com.example.vaccination.model.Citizen;
import com.example.vaccination.model.Vaccine;
import com.example.vaccination.model.Campaign;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.firebase.Timestamp;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class HomeFragment extends Fragment {
    private static final String TAG = "CitizenHomeFragment";
    private static final String PREF_NAME = "UserSession";
    private static final String DATE_FORMAT = "dd/MM/yyyy";
    private static final String FIRESTORE_COLLECTION = "Citizen";
    private static final String SESSION_KEY_ID = "UserID";
    private static final String SESSION_KEY_FULLNAME = "FullName";
    private static final String SESSION_KEY_NOTIFICATION = "LastBookingNotification"; // 🔥 Dùng key này để lấy nội dung
    private static final String SESSION_KEY_NEW_NOTIFICATION_COUNT = "NewNotificationCount"; // 🔥 Dùng key này để đếm số thông báo mới

    private TextView tvWelcome;
    private Button btnShowVaccinationRecord, btnBooking, btnShowAppointment;
    private ProgressBar progressBar;
    private ImageButton notificationButton;
    private FloatingActionButton fabDoctorChat;
    private ImageButton btnSwitchMode;
    private EditText searchBox;
    private TextView txtMode;
    private ListView listResults;
    private FirebaseFirestore db;
    private SharedPreferences prefs;

    private ArrayAdapter<String> adapter;
    private List<Vaccine> resultVaccines = new ArrayList<>();
    private List<String> resultNames = new ArrayList<>();
    private List<String> searchResults = new ArrayList<>();
    private boolean searchVaccine = true;
    private ListView listCampaignsHome;
    private List<Campaign> campaignList;
    private ArrayAdapter<Campaign> campaignAdapter;
    private TextView tvNotificationBadge; // 🔥 KHAI BÁO BADGE

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        db = FirebaseFirestore.getInstance();
        prefs = requireActivity().getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.home_citizen, container, false);
    }

    // 🔥 THÊM onResume để cập nhật badge mỗi khi Fragment hiển thị
    @Override
    public void onResume() {
        super.onResume();
        updateNotificationBadge();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        setupViews(view);

        setupNotificationButton();
        setupSearchLogic();
        setupCampaignList();

        if (!checkSessionValidity()) {
            return;
        }

        displayLocalCitizenInfo();

        // Gán sự kiện cho các nút chức năng
        btnShowVaccinationRecord.setOnClickListener(v -> handleShowVaccinationRecord());
        btnBooking.setOnClickListener(v -> handleBooking());
        btnShowAppointment.setOnClickListener(v -> handleShowAppointment());

        if (fabDoctorChat != null) {
            fabDoctorChat.setOnClickListener(v -> {
                Intent intent = new Intent(requireContext(), DoctorListActivity.class);
                startActivity(intent);
            });
        } else {
            Log.e(TAG, "⚠️ Lỗi ánh xạ: Không tìm thấy nút fab_doctor_chat trong layout!");
        }
    }

    private void setupViews(@NonNull View view) {
        tvWelcome = view.findViewById(R.id.tv_welcome);
        notificationButton = view.findViewById(R.id.btn_notification);
        btnShowVaccinationRecord = view.findViewById(R.id.btn_show_vaccination_record);
        btnBooking = view.findViewById(R.id.btn_booking);
        btnShowAppointment = view.findViewById(R.id.btn_ShowAppointment);
        progressBar = view.findViewById(R.id.loading_indicator);

        fabDoctorChat = view.findViewById(R.id.fab_doctor_chat);

        btnSwitchMode = view.findViewById(R.id.btnSwitchMode);
        txtMode = view.findViewById(R.id.txtMode);
        searchBox = view.findViewById(R.id.searchBox);
        listResults = view.findViewById(R.id.search_results_list_view);
        listCampaignsHome = view.findViewById(R.id.listCampaignsHome);
    }

    private void setupNotificationButton() {
        if (notificationButton != null) {
            notificationButton.setElevation(30f);
            notificationButton.setTranslationZ(30f);
            notificationButton.bringToFront();

            notificationButton.setOnClickListener(v -> {
                Log.d(TAG, "Nút chuông được nhấn, mở NotificationsActivity");

                // 1. Reset số đếm thông báo mới về 0 (đã đọc)
                SharedPreferences.Editor editor = prefs.edit();
                editor.putInt(SESSION_KEY_NEW_NOTIFICATION_COUNT, 0);
                editor.apply();

                // 2. Cập nhật giao diện (ẩn badge đi)
                updateNotificationBadge();

                // 🔥 THỰC HIỆN: Mở Activity hiển thị thông báo
                Intent intent = new Intent(requireContext(), NotificationsActivity.class);
                startActivity(intent);

            });
        } else {
            Log.e(TAG, "⚠️ Không tìm thấy nút btn_notification trong layout!");
        }
    }

    // 🔥 PHƯƠNG THỨC CẬP NHẬT BADGE THÔNG BÁO
    private void updateNotificationBadge() {
        if (!isAdded() || tvNotificationBadge == null) return;

        // Đọc số đếm từ SharedPreferences
        int newCount = prefs.getInt(SESSION_KEY_NEW_NOTIFICATION_COUNT, 0);

        if (newCount > 0) {
            tvNotificationBadge.setVisibility(View.VISIBLE);
            // Hiển thị số lượng thông báo mới (Nếu > 9, hiển thị "9+")
            tvNotificationBadge.setText(newCount > 9 ? "9+" : String.valueOf(newCount));
        } else {
            tvNotificationBadge.setVisibility(View.GONE);
        }
        Log.d(TAG, "Notification Badge updated. Count: " + newCount);
    }

    // ------------------- LOGIC TÌM KIẾM -------------------

    private void setupSearchLogic() {
        adapter = new ArrayAdapter<>(requireContext(), android.R.layout.simple_list_item_1, searchResults);
        listResults.setAdapter(adapter);

        updateModeDisplay();

        btnSwitchMode.setOnClickListener(v -> {
            searchVaccine = !searchVaccine;
            updateModeDisplay();
            searchBox.setText("");
            clearResults();
            listResults.setVisibility(View.GONE);
        });

        searchBox.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void afterTextChanged(Editable s) {}
            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                String keyword = s.toString().trim();
                if (!keyword.isEmpty()) {
                    listResults.setVisibility(View.VISIBLE);
                    performSearch(keyword);
                }
                else {
                    listResults.setVisibility(View.GONE);
                    clearResults();
                }
            }
        });


        listResults.setOnItemClickListener(this::handleItemClick);
    }

    private void handleShowVaccinationRecord() {
        String citizenID = prefs.getString(SESSION_KEY_ID, null);

        if (citizenID == null) {
            Toast.makeText(requireContext(), "Unable to load citizen ID. Please log in again.", Toast.LENGTH_SHORT).show();
            return;
        }

        Intent intent = new Intent(requireContext(), VaccinationHistoryActivity.class);
        intent.putExtra("CitizenID", citizenID);
        startActivity(intent);
    }

    private void handleItemClick(AdapterView<?> parent, View v, int position, long id) {
        if (position >= resultNames.size()) return;

        String name = resultNames.get(position);
        if (searchVaccine) {
            handleVaccineClick(position);
        } else {
            handleCampaignClick(name);
        }
    }

    private void handleVaccineClick(int position) {
        if (position >= resultVaccines.size()) return;

        Vaccine selected = resultVaccines.get(position);
        Log.d(TAG, "Selected vaccine: " + selected.getVaccineName());

        Intent intent = new Intent(requireContext(), VaccineDetailActivity.class);
        intent.putExtra("VaccineName", selected.getVaccineName());
        intent.putExtra("VaccineID", selected.getVaccineId());
        intent.putExtra("Manufacturer", selected.getManufacturer());
        intent.putExtra("ProductionDate", selected.getProductionDate());
        intent.putExtra("ExpiryDate", selected.getExpiryDate());
        intent.putExtra("Price", selected.getPrice());
        intent.putExtra("ImageUrl", selected.getImageUrl());
        intent.putExtra("Description", selected.getDescription());
        startActivity(intent);
    }

    private void handleCampaignClick(String name) {
        db.collection("Campaign")
                .whereEqualTo("name", name)
                .get()
                .addOnSuccessListener(snapshots -> {
                    if (isAdded() && !snapshots.isEmpty()) {
                        DocumentSnapshot doc = snapshots.getDocuments().get(0);
                        Campaign c = doc.toObject(Campaign.class);

                        if (c != null) {
                            Intent i = new Intent(requireContext(), CampaignDetailActivity.class);
                            i.putExtra("name", c.getName());
                            i.putExtra("type", c.getType());
                            i.putExtra("desc", c.getDescription());
                            i.putExtra("image", c.getImage());

                            if (c.getStartDate() != null) {
                                i.putExtra("startMillis", c.getStartDate().toDate().getTime());
                            }
                            if (c.getEndDate() != null) {
                                i.putExtra("endMillis", c.getEndDate().toDate().getTime());
                            }

                            startActivity(i);
                        } else {
                            Toast.makeText(requireContext(), "Campaign data not found", Toast.LENGTH_SHORT).show();
                        }
                    } else if (isAdded()) {
                        Toast.makeText(requireContext(), "No campaign found with that name", Toast.LENGTH_SHORT).show();
                    }
                })
                .addOnFailureListener(e -> {
                    if (isAdded()) {
                        Toast.makeText(requireContext(), "Error loading campaign: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void updateModeDisplay() {
        if (searchVaccine) {
            txtMode.setText("🔍 Search Vaccine");
            txtMode.setTextColor(getResources().getColor(android.R.color.holo_blue_light, requireContext().getTheme()));
        } else {
            txtMode.setText("🎯 Search Campaign");
            txtMode.setTextColor(getResources().getColor(android.R.color.holo_orange_light, requireContext().getTheme()));
        }
    }

    private void clearResults() {
        searchResults.clear();
        resultNames.clear();
        resultVaccines.clear();
        adapter.notifyDataSetChanged();
    }

    private void performSearch(String keyword) {
        clearResults();

        if (searchVaccine) {
            db.collection("Vaccine").get()
                    .addOnSuccessListener(snapshots -> {
                        if (!isAdded()) return; // Thoát nếu Fragment không còn gắn
                        for (QueryDocumentSnapshot doc : snapshots) {
                            String name = doc.getString("Vaccine Name");
                            if (name != null && name.toLowerCase().contains(keyword.toLowerCase())) {
                                Vaccine v = doc.toObject(Vaccine.class);
                                v.setVaccineName(name);
                                v.setVaccineId(doc.getString("Vaccine ID"));
                                Double priceDouble = doc.getDouble("Price");
                                long priceLong = 0;

                                if (priceDouble != null) {
                                    priceLong = priceDouble.longValue();
                                }


                                v.setPrice(priceLong);

                                resultVaccines.add(v);
                                searchResults.add("💉 " + name);
                                resultNames.add(name);
                            }
                        }
                        adapter.notifyDataSetChanged();
                    })
                    .addOnFailureListener(e -> {
                        if (isAdded()) {
                            Toast.makeText(requireContext(), "Error searching vaccines: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                        }
                    });
        } else {
            db.collection("Campaign").get()
                    .addOnSuccessListener(snapshots -> {
                        if (!isAdded()) return; // Thoát nếu Fragment không còn gắn
                        for (QueryDocumentSnapshot doc : snapshots) {
                            String name = doc.getString("name");
                            if (name != null && name.toLowerCase().contains(keyword.toLowerCase())) {
                                searchResults.add("🎯 " + name);
                                resultNames.add(name);
                            }
                        }
                        adapter.notifyDataSetChanged();
                    })
                    .addOnFailureListener(e -> {
                        if (isAdded()) {
                            Toast.makeText(requireContext(), "Error searching campaigns: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                        }
                    });
        }
    }

    private long extractLongValue(QueryDocumentSnapshot doc, String fieldName) {
        Object value = doc.get(fieldName);
        if (value == null) return 0;

        if (value instanceof Number) {
            return ((Number) value).longValue();
        } else if (value instanceof String) {
            try {
                return Long.parseLong((String) value);
            } catch (NumberFormatException e) {
                Log.e(TAG, "Lỗi chuyển đổi String thành số cho trường " + fieldName + ": " + value, e);
                return 0;
            }
        }
        return 0;
    }

    // ------------------- LOGIC HỆ THỐNG/SỰ KIỆN NÚT -------------------

    private boolean checkSessionValidity() {
        String citizenId = prefs.getString(SESSION_KEY_ID, null);
        String role = prefs.getString("Role", null);

        if (citizenId == null || !("Citizen").equals(role)) {
            Toast.makeText(requireContext(), "Invalid login session or loss of permissions. Logging out...", Toast.LENGTH_LONG).show();
            handleLogout();
            return false;
        }
        return true;
    }

    private void displayLocalCitizenInfo() {
        String name = prefs.getString(SESSION_KEY_FULLNAME, "Citizen");
        tvWelcome.setText("Hello, " + name + "!");
    }

    private void handleLogout() {
        SharedPreferences.Editor editor = prefs.edit();
        editor.clear();
        editor.apply();

        Toast.makeText(requireContext(), "Logged Out!", Toast.LENGTH_SHORT).show();
        redirectToLogin();
    }

    private void handleBooking() {
        String citizenID = prefs.getString(SESSION_KEY_ID, null);
        if (citizenID == null) {
            Toast.makeText(requireContext(), "User ID not found. Please log in again.", Toast.LENGTH_SHORT).show();
            return;
        }
        Intent intent = new Intent(requireContext(), BookingCitizen.class);
        startActivity(intent);
    }

    // Gỡ bỏ hàm saveNotification cũ không còn dùng trong HomeFragment

    private void handleShowAppointment() {
        String citizenID = prefs.getString(SESSION_KEY_ID, null);

        if (citizenID == null) {
            Toast.makeText(requireContext(), "User ID not found. Please log in again..", Toast.LENGTH_SHORT).show();
            return;
        }

        Intent intent = new Intent(requireContext(), AppointmentActivity.class);
        intent.putExtra("CitizenID", citizenID);
        startActivity(intent);
    }


    private void redirectToLogin() {
        Intent intent = new Intent(requireActivity(), MainActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
        startActivity(intent);
        requireActivity().finish();
    }

    private void showLoading(boolean isLoading) {
        if (progressBar != null) {
            progressBar.setVisibility(isLoading ? View.VISIBLE : View.GONE);
        }
        if (btnShowVaccinationRecord != null) btnShowVaccinationRecord.setEnabled(!isLoading);
        if (btnBooking != null) btnBooking.setEnabled(!isLoading);
        if (btnShowAppointment != null) btnShowAppointment.setEnabled(!isLoading);
    }

    // ------------------- LOGIC CAMPAIGN -------------------

    private void setupCampaignList() {
        campaignList = new ArrayList<>();
        campaignAdapter = new ArrayAdapter<>(requireContext(),
                android.R.layout.simple_list_item_1, campaignList);
        listCampaignsHome.setAdapter(campaignAdapter);

        loadCampaignsData();

        listCampaignsHome.setOnItemClickListener((parent, v, position, id) -> {
            Campaign c = campaignList.get(position);
            handleCampaignClick(c.getName());
        });
    }

    private void loadCampaignsData() {
        db.collection("Campaign").get()
                .addOnSuccessListener(snapshots -> {
                    if (!isAdded()) return;
                    campaignList.clear();
                    for (QueryDocumentSnapshot doc : snapshots) {
                        Campaign c = doc.toObject(Campaign.class);
                        campaignList.add(c);

                    }
                    if (campaignList.isEmpty()) {
                        Campaign emptyCampaign = new Campaign();
                        emptyCampaign.setName("No vaccination campaigns yet.");
                        campaignList.add(emptyCampaign);
                    }
                    campaignAdapter.notifyDataSetChanged();
                })
                .addOnFailureListener(e -> {
                    if (isAdded()) {
                        Toast.makeText(requireContext(),
                                "Lỗi tải danh sách Campaign: " + e.getMessage(),
                                Toast.LENGTH_SHORT).show();
                    }
                });
    }
}