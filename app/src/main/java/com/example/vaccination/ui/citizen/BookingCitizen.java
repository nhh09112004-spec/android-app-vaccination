package com.example.vaccination.ui.citizen;

import androidx.appcompat.app.AppCompatActivity;
import android.app.DatePickerDialog;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.*;
import com.example.vaccination.R;
import com.example.vaccination.model.VaccineInventory1;
import com.example.vaccination.model.Clinic;
import com.example.vaccination.model.Appointment;
import com.google.android.gms.tasks.Tasks;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.Timestamp;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import java.util.*;

public class BookingCitizen extends AppCompatActivity {

    private static final String TAG = "BookingCitizen";
    private Spinner spinnerVaccine, spinnerClinic, spinnerShift;
    private EditText etDate;
    private Button btnBook;
    private FirebaseFirestore db;
    private final List<VaccineInventory1> inventoryList = new ArrayList<>();
    private final List<Clinic> clinicList = new ArrayList<>();
    private String selectedDate;
    private String citizenId;
    private String citizenName;
    private static final String PREF_NAME = "UserSession";
    private static final String SESSION_KEY_ID = "UserID";
    // 🔥 THÊM KEY ĐẾM VÀ LƯU NỘI DUNG
    private static final String SESSION_KEY_NOTIFICATION = "LastBookingNotification";
    private static final String SESSION_KEY_NEW_NOTIFICATION_COUNT = "NewNotificationCount";
    private static final String TAG_TOTAL_DOSE = "TOTAL_DOSE_CHECK";


    private static final int MAX_SLOTS_PER_SHIFT = 20;
    private VaccineInventory1 selectedInventory;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.citizen_booking);
        spinnerVaccine = findViewById(R.id.spinner_vaccine);
        spinnerClinic = findViewById(R.id.spinner_clinic);
        spinnerShift = findViewById(R.id.spinner_shift);
        etDate = findViewById(R.id.et_date);
        btnBook = findViewById(R.id.btn_book);
        db = FirebaseFirestore.getInstance();

        btnBook.setEnabled(false);
        spinnerVaccine.setEnabled(false);

        SharedPreferences prefs = getSharedPreferences(PREF_NAME, MODE_PRIVATE);
        citizenId = prefs.getString(SESSION_KEY_ID, null);

        if (citizenId == null) {
            Toast.makeText(this, "Không tìm thấy ID người dùng!", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        fetchCitizenNameAndLoadData(citizenId);
        setupShiftSpinner();
        etDate.setOnClickListener(v -> showDatePicker());
        btnBook.setOnClickListener(v -> makeBooking());
        setupClinicSelectionListener();
    }

    private void fetchCitizenNameAndLoadData(String id) {
        db.collection("Citizen")
                .whereEqualTo("CitizenID", id)
                .limit(1)
                .get()
                .addOnSuccessListener(querySnapshot -> {
                    if (!querySnapshot.isEmpty()) {
                        com.google.firebase.firestore.DocumentSnapshot documentSnapshot = querySnapshot.getDocuments().get(0);
                        citizenName = documentSnapshot.getString("Name");
                        if (citizenName == null || citizenName.isEmpty()) {
                            citizenName = "Người dùng ẩn danh";
                        }
                        Log.d(TAG, "✅ Username loaded: " + citizenName);
                        loadClinicList();
                    } else {
                        Toast.makeText(this, "Hồ sơ công dân không tồn tại! ID: " + id, Toast.LENGTH_LONG).show();
                        finish();
                    }
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(this, "Lỗi truy vấn hồ sơ người dùng: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                    finish();
                });
    }

    private void loadClinicList() {
        db.collection("Clinic").get().addOnSuccessListener(query -> {
            clinicList.clear();
            List<String> clinicNames = new ArrayList<>();
            for (QueryDocumentSnapshot doc : query) {
                try {
                    Clinic clinic = new Clinic(
                            doc.getString("ClinicID"),
                            doc.getString("Clinic_Name")
                    );
                    if (clinic.getClinicID() != null && clinic.getClinicName() != null) {
                        clinicList.add(clinic);
                        clinicNames.add(clinic.getClinicName());
                    }
                } catch (Exception e) {
                    Log.e("CLINIC_PARSE", "❌ Lỗi parse Clinic", e);
                }
            }

            if (clinicNames.isEmpty()) {
                clinicNames.add("⚠️ Không có cơ sở tiêm khả dụng");
            }

            ArrayAdapter<String> adapter = new ArrayAdapter<>(
                    this,
                    android.R.layout.simple_spinner_dropdown_item,
                    clinicNames
            );
            spinnerClinic.setAdapter(adapter);

            if (!clinicList.isEmpty()) {
                spinnerClinic.setSelection(0);
                Log.d(TAG, "🔍 Clinic selected automatically: " + clinicList.get(0).getClinicName());
            }

            checkDataReady();
        }).addOnFailureListener(e -> {
            Toast.makeText(this, "Lỗi tải cơ sở tiêm: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            Log.e("CLINIC_ERROR", "Firestore error", e);
        });
    }


    private void setupClinicSelectionListener() {
        spinnerClinic.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                Log.d(TAG, "🔄 Clinic Spinner item selected at position: " + position);
                if (position >= 0 && position < clinicList.size()) {
                    Clinic selectedClinic = clinicList.get(position);
                    loadVaccineInventory(selectedClinic.getClinicID());
                } else {
                    inventoryList.clear();
                    spinnerVaccine.setAdapter(new ArrayAdapter<>(BookingCitizen.this, android.R.layout.simple_spinner_dropdown_item, new String[]{"⚠️ Chưa chọn hoặc không có tồn kho"}));
                    spinnerVaccine.setEnabled(false);
                    btnBook.setEnabled(false);
                }
            }
            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        });

        spinnerVaccine.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                Log.d(TAG, "🔄 Vaccine Spinner item selected at position: " + position);
                if (position >= 0 && position < inventoryList.size()) {
                    selectedInventory = inventoryList.get(position);
                    btnBook.setEnabled(true);
                    Log.d(TAG, "✅ Selected Inventory ID: " + selectedInventory.getVaccineInventoryId());
                } else {
                    selectedInventory = null;
                    btnBook.setEnabled(false);
                }
            }
            @Override
            public void onNothingSelected(AdapterView<?> parent) {
                selectedInventory = null;
                btnBook.setEnabled(false);
            }
        });
    }

    private void loadVaccineInventory(String clinicId) {
        db.collection("vaccine inventory")
                .whereEqualTo("Clinic ID", clinicId)
                .get()
                .addOnSuccessListener(query -> {
                    inventoryList.clear();
                    List<String> vaccineNames = new ArrayList<>();
                    Log.d(TAG, "🔍 Tải tồn kho cho Clinic ID: " + clinicId + " | Documents found: " + query.size());

                    for (QueryDocumentSnapshot doc : query) {
                        try {
                            VaccineInventory1 inventory = doc.toObject(VaccineInventory1.class);

                            // 🔥 GHI ĐÈ ID BẰNG DOCUMENT ID CỦA FIRESTORE (Fix lỗi ID null)
                            inventory.setVaccineInventoryId(doc.getId());

                            if (inventory.getRemaining() > 0) {
                                inventoryList.add(inventory);
                                vaccineNames.add(inventory.getVaccineName() + " (Remaining: " + inventory.getRemaining() + ")");
                                Log.d(TAG, "✅ Loaded Vaccine: " + inventory.getVaccineName() + " | Inventory ID (Cleaned): " + inventory.getVaccineInventoryId());
                            }

                        } catch (Exception e) {
                            Log.e("INVENTORY_PARSE_FINAL", "❌ Lỗi khi xây dựng đối tượng VaccineInventory1: " + doc.getId(), e);
                        }
                    }

                    if (vaccineNames.isEmpty()) {
                        vaccineNames.add("⚠️ Không có vaccine khả dụng");
                        spinnerVaccine.setEnabled(false);
                        btnBook.setEnabled(false);
                    } else {
                        spinnerVaccine.setEnabled(true);
                    }

                    ArrayAdapter<String> adapter = new ArrayAdapter<>(
                            this,
                            android.R.layout.simple_spinner_dropdown_item,
                            vaccineNames
                    );
                    spinnerVaccine.setAdapter(adapter);
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(this, "Lỗi tải Tồn kho Vaccine: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                    Log.e("INVENTORY_ERROR", "Firestore error", e);
                });
    }


    private void checkDataReady() {
        if (!clinicList.isEmpty() && citizenName != null) {
            Log.d(TAG, "✅ Initial data (Clinic list, Citizen Name) is ready!");
        } else {
            Log.d(TAG, "⏳Loading data...");
        }
    }

    private void showDatePicker() {
        Calendar c = Calendar.getInstance();
        DatePickerDialog datePickerDialog = new DatePickerDialog(this, (view, year, month, dayOfMonth) -> {
            Calendar selectedCal = Calendar.getInstance();
            selectedCal.set(year, month, dayOfMonth);
            if (selectedCal.get(Calendar.DAY_OF_WEEK) == Calendar.SUNDAY) {
                Toast.makeText(BookingCitizen.this, "⚠️Appointments can only be booked from Monday to Saturday.", Toast.LENGTH_LONG).show();
                return;
            }
            selectedDate = String.format(Locale.getDefault(), "%02d/%02d/%d", dayOfMonth, month + 1, year);
            etDate.setText(selectedDate);
            Log.d(TAG, "🗓 Date selected: " + selectedDate);
        }, c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH));
        datePickerDialog.getDatePicker().setMinDate(System.currentTimeMillis() - 1000);
        datePickerDialog.show();
    }

    private void makeBooking() {
        Log.d(TAG, "▶️ Button Book clicked. Starting validation...");

        if (selectedInventory == null || citizenName == null || etDate.getText().toString().isEmpty()) {
            Toast.makeText(this, "Vui lòng chọn Vaccine và Ngày tiêm.", Toast.LENGTH_SHORT).show();
            Log.w(TAG, "Validation Failed: Inventory, Name, or Date is missing.");
            return;
        }

        if (spinnerClinic.getSelectedItemPosition() < 0 || clinicList.isEmpty() || spinnerClinic.getSelectedItemPosition() >= clinicList.size()) {
            Toast.makeText(this, "Vui lòng chọn Cơ sở tiêm hợp lệ.", Toast.LENGTH_SHORT).show();
            Log.w(TAG, "Validation Failed: Clinic selection is invalid.");
            return;
        }

        if (selectedInventory.getRemaining() <= 0) {
            Toast.makeText(this, "❌ Vaccine đã hết hàng.", Toast.LENGTH_SHORT).show();
            Log.w(TAG, "Validation Failed: Vaccine out of stock.");
            return;
        }

        final Clinic selectedClinic = clinicList.get(spinnerClinic.getSelectedItemPosition());
        Log.d(TAG, "Clinic Selected: " + selectedClinic.getClinicName() + " | ID: " + selectedClinic.getClinicID());

        final String selectedShiftName = spinnerShift.getSelectedItem().toString();
        final String shift = selectedShiftName.contains("morning") ? "morning" : "afternoon";
        final String appointmentTimeString = "morning".equals(shift) ? "07:00" : "13:00";

        final Calendar cal = Calendar.getInstance();
        try {
            String[] d = selectedDate.split("/");
            cal.set(Integer.parseInt(d[2]), Integer.parseInt(d[1]) - 1, Integer.parseInt(d[0]));
            cal.set(Calendar.HOUR_OF_DAY, 0); cal.set(Calendar.MINUTE, 0); cal.set(Calendar.SECOND, 0); cal.set(Calendar.MILLISECOND, 0);
        } catch (Exception e) {
            Log.e("DATE_PARSE", "❌ Lỗi parse ngày giờ", e);
            Toast.makeText(this, "Lỗi định dạng ngày giờ.", Toast.LENGTH_SHORT).show();
            return;
        }
        final Timestamp appointmentDateOnlyTimestamp = new Timestamp(cal.getTime());

        db.collection("Appointment")
                .whereEqualTo("appointmentDate", appointmentDateOnlyTimestamp)
                .whereEqualTo("shift", shift)
                .whereEqualTo("clinicID", selectedClinic.getClinicID())
                .get()
                .addOnSuccessListener(querySnapshot -> {
                    int bookedSlots = 0;
                    for (QueryDocumentSnapshot doc : querySnapshot) {
                        String status = doc.getString("status");
                        if (status != null && !"Đã Hủy".equals(status)) {
                            bookedSlots++;
                        }
                    }

                    if (bookedSlots >= MAX_SLOTS_PER_SHIFT) {
                        Toast.makeText(BookingCitizen.this, "❌ Ca tiêm " + selectedShiftName + " ngày " + selectedDate + " đã đầy (" + bookedSlots + "/" + MAX_SLOTS_PER_SHIFT + "). Vui lòng chọn ca hoặc ngày khác.", Toast.LENGTH_LONG).show();
                        return;
                    }
                    int slotNumber = bookedSlots + 1;
                    performBookingTransaction(selectedClinic, slotNumber, appointmentDateOnlyTimestamp, appointmentTimeString, shift);
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(BookingCitizen.this, "Lỗi truy vấn slot: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                    Log.e(TAG, "Lỗi truy vấn slot Firestore", e);
                });
    }

    private void performBookingTransaction(Clinic selectedClinic, int slotNumber, Timestamp appointmentDateOnlyTimestamp, String appointmentTimeString, String shift) {


        final String clinicID = selectedClinic.getClinicID();
        final String appointmentId = generateAppointmentId(slotNumber, shift);
        Log.d(TAG, "✅ Generated new Appointment ID: " + appointmentId);


        final int doseNumber = 1;

        final String cleanInventoryId = selectedInventory.getVaccineInventoryId();
        Log.d(TAG, "🔍 Final Inventory ID used in DocumentRef: " + cleanInventoryId);

        // 🔹 Đặt Tag riêng cho log total dose
        final String TAG_TOTAL_DOSE = "TOTAL_DOSE_CHECK";

        final String vaccineId = selectedInventory.getVaccineId();
        Log.d(TAG_TOTAL_DOSE, "🧩 Vaccine ID from inventory: " + vaccineId);

        // 🔹 Chạy trên luồng phụ để tránh crash UI thread
        new Thread(() -> {
            final int[] totalDosesHolder = {1}; // mặc định 1 nếu lỗi

            try {
                DocumentSnapshot snapshot = Tasks.await(db.collection("Vaccine").document(vaccineId).get());
                if (snapshot.exists()) {
                    Log.d(TAG_TOTAL_DOSE, "📘 Vaccine document found: " + vaccineId);
                    Log.d(TAG_TOTAL_DOSE, "📋 Fields: " + snapshot.getData());

                    // ✅ Lấy kiểu String (vì bạn đổi trong Firestore)
                    String totalDosesStr = snapshot.getString("Total Doses");
                    if (totalDosesStr != null && !totalDosesStr.isEmpty()) {
                        try {
                            totalDosesHolder[0] = Integer.parseInt(totalDosesStr);
                            Log.d(TAG_TOTAL_DOSE, "✅ Total Doses value: " + totalDosesHolder[0]);
                        } catch (NumberFormatException e) {
                            Log.w(TAG_TOTAL_DOSE, "⚠️ 'Total Doses' không phải số hợp lệ: " + totalDosesStr);
                        }
                    } else {
                        Log.w(TAG_TOTAL_DOSE, "⚠️ 'Total Doses' field missing or empty for vaccine: " + vaccineId);
                    }
                } else {
                    Log.w(TAG_TOTAL_DOSE, "⚠️ Vaccine document not found for ID: " + vaccineId);
                }
            } catch (Exception e) {
                Log.e(TAG_TOTAL_DOSE, "❌ Error fetching totalDoses from Vaccine collection", e);
            }

            final int totalDoses = totalDosesHolder[0];
            Log.d(TAG_TOTAL_DOSE, "📊 Final totalDoses used for booking: " + totalDoses);

            // 🔹 Quay lại UI Thread để chạy transaction như cũ
            runOnUiThread(() -> {


        DocumentReference inventoryRef = db.collection("vaccine inventory").document(cleanInventoryId);

        db.runTransaction(transaction -> {
            Log.d(TAG, "➡️ Starting Transaction...");

            VaccineInventory1 currentInventory = transaction.get(inventoryRef).toObject(VaccineInventory1.class);

            if (currentInventory == null) {
                Log.e(TAG, "❌ ERROR: Inventory document not found in Transaction for ID: " + cleanInventoryId);
                throw new RuntimeException("Lỗi: Vaccine không tìm thấy hoặc đã hết hàng.");
            }
            if (currentInventory.getRemaining() <= 0) {
                Log.e(TAG, "❌ ERROR: Inventory out of stock in Transaction. Remaining: " + currentInventory.getRemaining());
                throw new RuntimeException("Lỗi: Vaccine đã hết hàng. Vui lòng thử lại.");
            }

            transaction.update(inventoryRef,
                    "Remaining", FieldValue.increment(-1),
                    "Used", FieldValue.increment(1)
            );

            Log.d(TAG, "✅ Inventory updated in Transaction.");

            Appointment appointment = new Appointment(
                    appointmentId,
                    citizenId,
                    citizenName,
                    selectedClinic.getClinicID(),
                    selectedClinic.getClinicName(),
                    selectedInventory.getVaccineName(),
                    appointmentDateOnlyTimestamp,
                    appointmentTimeString,
                    "Pending",
                    shift,
                    slotNumber,
                    totalDoses,
                    doseNumber
            );
            transaction.set(db.collection("Appointment").document(appointmentId), appointment);
            Log.d(TAG, "✅ Appointment created in Transaction.");
            return appointment;
        }).addOnSuccessListener(appointment -> {

            Toast.makeText(BookingCitizen.this, "✅ Appointment successfully booked! Order number: " + slotNumber + ", Ca: " + shift, Toast.LENGTH_LONG).show();
            String vaccineName = selectedInventory.getVaccineName();
            String notificationMessage = "You have booked a vaccine appointment" + vaccineName + " on the date " + selectedDate + ".Please arrive on time!";
            saveNotification(notificationMessage);
            Log.d("APPOINTMENT_SAVE", "Appointment and Inventory updated successfully. Slot: " + slotNumber);
            finish();

        }).addOnFailureListener(e -> {
            Toast.makeText(BookingCitizen.this, "❌ Lỗi đặt lịch: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            Log.e("TRANSACTION_ERROR", "❌ Lỗi Transaction (Check inventory ID format/existence): ", e);
        });
            });
        }).start();
    }

    // 🔥 CẬP NHẬT: LƯU NỘI DUNG VÀ TĂNG SỐ ĐẾM THÔNG BÁO MỚI
    private void saveNotification(String message) {
        SharedPreferences prefs = getSharedPreferences(PREF_NAME, MODE_PRIVATE);
        SharedPreferences.Editor editor = prefs.edit();

        // 1. Lưu nội dung thông báo
        editor.putString(SESSION_KEY_NOTIFICATION, message);

        // 2. Tăng số đếm thông báo mới lên 1
        int currentCount = prefs.getInt(SESSION_KEY_NEW_NOTIFICATION_COUNT, 0);
        editor.putInt(SESSION_KEY_NEW_NOTIFICATION_COUNT, currentCount + 1);

        editor.apply();
        Log.d(TAG, "Notification saved to SharedPreferences: " + message + ", New count: " + (currentCount + 1));
    }

    private void setupShiftSpinner() {
        String[] shifts = new String[]{"morning (7:00 - 11:00)", "afternoon (13:00 - 17:00)"};
        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_dropdown_item,
                shifts
        );
        spinnerShift.setAdapter(adapter);
    }

    private String generateAppointmentId(int slotNumber, String shift) {
        String sequenceNumber = String.format(Locale.getDefault(), "%05d", slotNumber);

        String shiftCode;
        if ("morning".equals(shift)) {
            shiftCode = "M";
        } else if ("afternoon".equals(shift)) {
            shiftCode = "A";
        } else {
            shiftCode = "X";
        }

        return "AP" + sequenceNumber + shiftCode;
    }
}