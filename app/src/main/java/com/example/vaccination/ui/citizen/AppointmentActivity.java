package com.example.vaccination.ui.citizen;

import android.app.DatePickerDialog;
import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.vaccination.R;
import com.example.vaccination.adapter.AppointmentAdapter;
import com.example.vaccination.model.Appointment;
import com.google.firebase.Timestamp;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import com.google.firebase.firestore.FieldValue; // Quan trọng cho Transaction

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.Date; // Quan trọng cho kiểm tra ngày
import java.util.List;
import java.util.Locale;


public class AppointmentActivity extends AppCompatActivity
        implements AppointmentAdapter.OnEditClickListener,
        AppointmentAdapter.OnItemClickListener,
        AppointmentAdapter.OnCancelClickListener {


    private static final String TAG = "AppointmentActivity";
    private RecyclerView recyclerView;
    private AppointmentAdapter adapter;
    private List<Appointment> appointmentList;
    private FirebaseFirestore db;
    private ProgressBar progressBar;
    private TextView tvEmpty;

    // ✨ Đã chuyển tất cả Hằng số trạng thái sang chữ thường
    private static final List<String> EDITABLE_STATUSES = Arrays.asList("booked", "pending");
    private static final String STATUS_CANCELED = "canceled";
    private static final String STATUS_EXPIRED = "expired";
    private static final String STATUS_CONFIRMED = "confirmed";
    private static final int MAX_SLOTS_PER_SHIFT = 20;


    // Constructor mẫu (Sử dụng trạng thái chữ thường)
    private Appointment createDummyAppointment(String id, String clinicName, String vaccineName, String status, String shift, int slotNumber, int totalDoses, int doseNumber) {
        Calendar future = Calendar.getInstance();
        if (status.equals(STATUS_CANCELED) || status.equals(STATUS_EXPIRED)) {
            future.add(Calendar.DAY_OF_YEAR, -5); // Ngày quá khứ
        } else {
            future.add(Calendar.DAY_OF_YEAR, 5); // Ngày tương lai
        }

        future.set(Calendar.HOUR_OF_DAY, 0);
        future.set(Calendar.MINUTE, 0);
        future.set(Calendar.SECOND, 0);
        future.set(Calendar.MILLISECOND, 0);

        String timeString = "morning".equals(shift) ? "07:00" : "13:00";

        return new Appointment(
                id,
                "DEBUG_ID",
                "Nguyễn Văn A (Mẫu)",
                "CN_Mẫu",
                clinicName,
                vaccineName,
                new Timestamp(future.getTime()),
                timeString,
                status, // Trạng thái mẫu là chữ thường
                shift,
                slotNumber,
                totalDoses,
                doseNumber
        );
    }


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.citizen_showappointment);

        db = FirebaseFirestore.getInstance();

        // 1. Khởi tạo Views
        recyclerView = findViewById(R.id.recyclerAppointments);
        progressBar = findViewById(R.id.progressBarAppointment);
        tvEmpty = findViewById(R.id.tvEmptyAppointments);


        // 2. Cài đặt RecyclerView và Adapter
        appointmentList = new ArrayList<>();
        adapter = new AppointmentAdapter(this, appointmentList, this, this, this);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setAdapter(adapter);

        // 3. Tải dữ liệu
        String citizenID = getIntent().getStringExtra("CitizenID");

        if (citizenID != null && !citizenID.isEmpty() && !citizenID.equals("DEBUG_ID")) {
            loadAppointmentsData(citizenID);
        } else {
            Log.e(TAG, "Error: Citizen ID not found. Displaying sample data.");
            loadDummyData();
            showEmptyView(false, null);
        }

        // 4. Xử lý nút Back
        com.google.android.material.appbar.MaterialToolbar topAppBar = findViewById(R.id.topAppBar);
        topAppBar.setNavigationOnClickListener(v -> finish());

    }

    /**
     * Tải dữ liệu mẫu khi không có CitizenID
     */
    private void loadDummyData() {
        appointmentList.clear();

        // DUMMY1 (pending)
        appointmentList.add(createDummyAppointment(
                "DUMMY1", "Bệnh viện Từ Dũ (Mẫu)", "Gardasil 9 (HPV)",
                "pending", "afternoon", 1, 1, 1));

        // DUMMY2 (canceled)
        appointmentList.add(createDummyAppointment(
                "DUMMY2", "Bệnh viện Chợ Rẫy (Mẫu)", "Covaxin",
                STATUS_CANCELED, "morning", 2, 2, 1));

        // DUMMY3 (confirmed)
        appointmentList.add(createDummyAppointment(
                "DUMMY3", "Bệnh viện Từ Dũ (Mẫu)", "Pfizer-BioNTech",
                STATUS_CONFIRMED, "afternoon", 3, 1, 1));


        adapter.notifyDataSetChanged();
        if (appointmentList.isEmpty()) {
            showEmptyView(true, "Không tìm thấy dữ liệu mẫu.");
        } else {
            showEmptyView(false, null);
        }
        Toast.makeText(this, "Đã hiển thị dữ liệu mẫu.", Toast.LENGTH_LONG).show();
    }

    /**
     * Tải dữ liệu lịch hẹn từ Firestore và kiểm tra hết hạn
     */
    private void loadAppointmentsData(String citizenID) {
        progressBar.setVisibility(View.VISIBLE);
        showEmptyView(false, null);

        db.collection("Appointment")
                .whereEqualTo("citizenID", citizenID)
                .get()
                .addOnSuccessListener(query -> {
                    progressBar.setVisibility(View.GONE);
                    appointmentList.clear();

                    for (QueryDocumentSnapshot doc : query) {
                        try {
                            Appointment appointment = doc.toObject(Appointment.class);
                            appointment.setAppointmentID(doc.getId());

                            // ⭐ KIỂM TRA VÀ CẬP NHẬT TỰ ĐỘNG THÀNH EXPIRED
                            // Kiểm tra bằng cách chuyển trạng thái model sang chữ thường
                            if (EDITABLE_STATUSES.contains(appointment.getStatus().toLowerCase())) {
                                if (isAppointmentExpired(appointment)) {
                                    // Cập nhật lên Firestore thành EXPIRED (không hoàn kho)
                                    updateAppointmentStatusExpired(appointment, doc.getReference());
                                    appointment.setStatus(STATUS_EXPIRED); // Cập nhật trên list
                                }
                            }

                            appointmentList.add(appointment);
                        } catch (Exception e) {
                            Log.e(TAG, "Lỗi chuyển đổi dữ liệu cho ID: " + doc.getId(), e);
                        }
                    }

                    if (appointmentList.isEmpty()) {
                        showEmptyView(true, "You do not have any appointments yet.");
                    } else {
                        adapter.notifyDataSetChanged();
                        showEmptyView(false, null);
                    }
                })
                .addOnFailureListener(e -> {
                    progressBar.setVisibility(View.GONE);
                    Toast.makeText(this, "Data loading error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                    showEmptyView(true, "Cannot connect to the server.");
                });
    }

    // --- LOGIC KIỂM TRA NGÀY HẾT HẠN ---

    /**
     * Kiểm tra lịch hẹn đã quá ngày tiêm chưa
     */
    private boolean isAppointmentExpired(Appointment model) {
        if (model.getAppointmentDate() == null) return false;

        Date appointmentDate = model.getAppointmentDate().toDate();

        // Chuẩn hóa ngày hiện tại về 00:00:00
        Calendar calToday = Calendar.getInstance();
        calToday.set(Calendar.HOUR_OF_DAY, 0);
        calToday.set(Calendar.MINUTE, 0);
        calToday.set(Calendar.SECOND, 0);
        calToday.set(Calendar.MILLISECOND, 0);

        // Hết hạn nếu ngày tiêm < ngày hiện tại
        return appointmentDate.before(calToday.getTime());
    }

    /**
     * Cập nhật trạng thái thành EXPIRED trên Firestore (Sử dụng chữ thường)
     */
    private void updateAppointmentStatusExpired(Appointment model, DocumentReference appointmentRef) {
        appointmentRef.update("status", STATUS_EXPIRED)
                .addOnSuccessListener(aVoid -> {
                    Log.d(TAG, "Appointment ID " + model.getAppointmentID() + "Automatically switch to EXPIRED");
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Lỗi cập nhật EXPIRED: " + e.getMessage());
                });
    }


    // --- TRIỂN KHAI INTERFACE TỪ ADAPTER (Sửa/Hủy) ---


    @Override
    public void onEditClick(Appointment model) {
        // ⭐ B1: KIỂM TRA TRẠNG THÁI (BOOKED/PENDING) - Chuyển sang chữ thường trước khi so sánh
        if (!EDITABLE_STATUSES.contains(model.getStatus().toLowerCase())) {
            Toast.makeText(this, "Cannot edit an appointment that has been" + model.getStatus() + ".", Toast.LENGTH_SHORT).show();
            return;
        }

        // ⭐ B2: KIỂM TRA QUÁ HẠN NGÀY
        if (isAppointmentExpired(model)) {
            Toast.makeText(this, "The appointment is past its date and cannot be edited. Please check again", Toast.LENGTH_LONG).show();
            return;
        }

        showDatePickerOnly(model);
    }


    @Override
    public void onCancelClick(Appointment model) {
        // ⭐ B1: KIỂM TRA TRẠNG THÁI (BOOKED/PENDING) - Chuyển sang chữ thường trước khi so sánh
        if (!EDITABLE_STATUSES.contains(model.getStatus().toLowerCase())) {
            Toast.makeText(this, "Cannot cancel an appointment that has been " + model.getStatus() + ".", Toast.LENGTH_SHORT).show();
            return;
        }

        // ⭐ B2: KIỂM TRA QUÁ HẠN NGÀY
        if (isAppointmentExpired(model)) {
            Toast.makeText(this, "The appointment is past its date and cannot be canceled. Please check again.", Toast.LENGTH_LONG).show();
            return;
        }

        showCancelConfirmation(model);
    }


    @Override
    public void onItemClick(Appointment model) {
        String status = model.getStatus().toLowerCase(); // Chuyển sang chữ thường để so sánh

        if (STATUS_CANCELED.equals(status) || STATUS_EXPIRED.equals(status)) {
            Toast.makeText(this, "Cannot display QR code for an appointment that has been " + status.toUpperCase() + ".", Toast.LENGTH_SHORT).show();
            return;
        }

        try {
            // Hiển thị QrCodeDialog
            com.example.vaccination.dialog.QrCodeDialog dialog =
                    new com.example.vaccination.dialog.QrCodeDialog(this, model);
            dialog.show();

            if (dialog.getWindow() != null) {
                dialog.getWindow().setLayout(
                        android.view.ViewGroup.LayoutParams.WRAP_CONTENT,
                        android.view.ViewGroup.LayoutParams.WRAP_CONTENT
                );
            }
        } catch (NoClassDefFoundError e) {
            Log.e(TAG, "Lỗi: QrCodeDialog class not found.", e);
            Toast.makeText(this, "QR display error: Missing application component.", Toast.LENGTH_LONG).show();
        }
    }


    // --- LOGIC HIỂN THỊ HỘP THOẠI VÀ UPDATE FIREBASE (SỬA) ---


    /**
     * Chỉ cho phép chọn NGÀY, giữ nguyên Ca tiêm/Giờ tiêm đã đặt.
     */
    private void showDatePickerOnly(Appointment model) {
        final Calendar calendar = Calendar.getInstance();

        if (model.getAppointmentDate() != null) {
            calendar.setTime(model.getAppointmentDate().toDate());
        }

        new DatePickerDialog(this, (view, year, month, dayOfMonth) -> {

            Calendar newCal = Calendar.getInstance();
            newCal.set(year, month, dayOfMonth);

            if (newCal.get(Calendar.DAY_OF_WEEK) == Calendar.SUNDAY) {
                Toast.makeText(AppointmentActivity.this, "⚠️ Appointments can only be booked from Monday to Saturday.", Toast.LENGTH_LONG).show();
                return;
            }

            // Chuẩn hóa Timestamp mới về 00:00:00
            newCal.set(Calendar.HOUR_OF_DAY, 0);
            newCal.set(Calendar.MINUTE, 0);
            newCal.set(Calendar.SECOND, 0);
            newCal.set(Calendar.MILLISECOND, 0);

            Timestamp newTimestamp = new Timestamp(newCal.getTime());

            showEditConfirmation(model, newTimestamp);

        }, calendar.get(Calendar.YEAR), calendar.get(Calendar.MONTH), calendar.get(Calendar.DAY_OF_MONTH)).show();
    }

    /**
     * Hiển thị hộp thoại xác nhận chỉnh sửa
     */
    private void showEditConfirmation(Appointment model, Timestamp newTimestamp) {
        Appointment tempApp = new Appointment();
        tempApp.setAppointmentDate(newTimestamp);
        tempApp.setAppointmentTimeString(model.getAppointmentTimeString());

        String newDate = tempApp.getAppointmentDateString();
        String newTime = tempApp.getAppointmentTimeString();

        new AlertDialog.Builder(this)
                .setTitle("Confirm Appointment Date Change")
                .setMessage(String.format("Are you sure you want to change the appointment for vaccine %s to %s at %s (Keeping shift %s)?",
                        model.getVaccineName(), newDate, newTime, model.getShift()))
                .setPositiveButton("Confirm", (dialog, which) -> {
                    checkSlotAvailabilityAndUpdate(model, newTimestamp, model.getShift(), model.getClinicID());
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    /**
     * Kiểm tra slot trống trước khi Cập nhật
     */
    private void checkSlotAvailabilityAndUpdate(Appointment oldModel, Timestamp newTimestamp, String shift, String clinicID) {
        db.collection("Appointment")
                .whereEqualTo("appointmentDate", newTimestamp)
                .whereEqualTo("shift", shift)
                .whereEqualTo("clinicID", clinicID)
                .get()
                .addOnSuccessListener(querySnapshot -> {
                    int bookedSlots = 0;
                    for (QueryDocumentSnapshot doc : querySnapshot) {
                        String status = doc.getString("status");
                        // Chỉ đếm các cuộc hẹn đang hoạt động VÀ không phải cuộc hẹn HIỆN TẠI
                        if (status != null && !STATUS_CANCELED.equals(status) && !STATUS_EXPIRED.equals(status) && !doc.getId().equals(oldModel.getAppointmentID())) {
                            bookedSlots++;
                        }
                    }

                    if (bookedSlots >= MAX_SLOTS_PER_SHIFT) {
                        Toast.makeText(this, "❌The new date is full for shift " + shift + ". Please select another date.", Toast.LENGTH_LONG).show();
                        return;
                    }

                    int newSlotNumber = bookedSlots + 1;
                    updateAppointment(oldModel, newTimestamp, newSlotNumber);

                })
                .addOnFailureListener(e -> {
                    Toast.makeText(this, "Slot check error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                    Log.e(TAG, "Lỗi kiểm tra slot Firestore", e);
                });
    }

    /**
     * Cập nhật thời gian và số thứ tự lịch hẹn lên Firestore
     */
    private void updateAppointment(Appointment model, Timestamp newTimestamp, int newSlotNumber) {
        db.collection("Appointment").document(model.getAppointmentID())
                .update(
                        "appointmentDate", newTimestamp,
                        "slotNumber", newSlotNumber
                )
                .addOnSuccessListener(aVoid -> {
                    Toast.makeText(this, "The appointment has been moved to the new date, Sequence number: " + newSlotNumber + "!", Toast.LENGTH_LONG).show();
                    model.setAppointmentDate(newTimestamp);
                    model.setSlotNumber(newSlotNumber);
                    adapter.notifyDataSetChanged();
                })
                .addOnFailureListener(e ->
                        Toast.makeText(this, "Update Error: " + e.getMessage(), Toast.LENGTH_SHORT).show());
    }


    // --- LOGIC HỦY VỚI TRANSACTION (HOÀN KHO) ---


    /**
     * Hiển thị hộp thoại xác nhận hủy
     */
    private void showCancelConfirmation(Appointment model) {
        new AlertDialog.Builder(this)
                .setTitle("Confirm Appointment Cancellation")
                .setMessage("Are you sure you want to cancel this vaccination appointment? This will return the vaccine to stock.")
                .setPositiveButton("Yes", (dialog, which) -> cancelAppointmentTransaction(model))
                .setNegativeButton("Yes", null)
                .show();
    }

    /**
     * BƯỚC 1: Tìm Inventory Document ID
     */
    private void cancelAppointmentTransaction(Appointment model) {
        db.collection("VaccineInventory")
                .whereEqualTo("Clinic ID", model.getClinicID())
                .whereEqualTo("VaccineName", model.getVaccineName())
                .limit(1)
                .get()
                .addOnSuccessListener(querySnapshot -> {
                    if (querySnapshot.isEmpty()) {
                        Toast.makeText(this, "Warning: Vaccine inventory not found for refund.", Toast.LENGTH_LONG).show();
                        updateAppointmentStatusOnly(model);
                        return;
                    }

                    DocumentReference inventoryRef = querySnapshot.getDocuments().get(0).getReference();
                    // BƯỚC 2: THỰC HIỆN TRANSACTION
                    performCancelAndInventoryUpdate(model, inventoryRef);

                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Lỗi tìm kiếm Inventory để hủy: " + e.getMessage(), e);
                    Toast.makeText(this, "Lỗi khi tìm kho: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                    updateAppointmentStatusOnly(model);
                });
    }

    /**
     * BƯỚC 2: Thực hiện Transaction (Hủy lịch hẹn và Hoàn trả tồn kho)
     */
    private void performCancelAndInventoryUpdate(Appointment model, DocumentReference inventoryRef) {
        DocumentReference appointmentRef = db.collection("Appointment").document(model.getAppointmentID());

        db.runTransaction(transaction -> {

            // 1. Cập nhật tồn kho: Remaining + 1, Used - 1
            transaction.update(inventoryRef,
                    "Remaining", FieldValue.increment(1),
                    "Used", FieldValue.increment(-1)
            );

            // 2. Cập nhật trạng thái lịch hẹn (Sử dụng chữ thường)
            transaction.update(appointmentRef, "status", STATUS_CANCELED);

            return null;
        }).addOnSuccessListener(aVoid -> {
            Toast.makeText(this, "The appointment has been successfully canceled and the vaccine has been returned to stock.", Toast.LENGTH_LONG).show();
            model.setStatus(STATUS_CANCELED);
            adapter.notifyDataSetChanged();
        }).addOnFailureListener(e -> {
            Toast.makeText(this, "❌ Lỗi hủy (Transaction): " + e.getMessage(), Toast.LENGTH_LONG).show();
            Log.e(TAG, "Lỗi Transaction khi hủy", e);
        });
    }

    /**
     * Cập nhật trạng thái Hủy nếu không thể tìm thấy/cập nhật tồn kho (Sử dụng chữ thường)
     */
    private void updateAppointmentStatusOnly(Appointment model) {
        db.collection("Appointment").document(model.getAppointmentID())
                .update("status", STATUS_CANCELED)
                .addOnSuccessListener(aVoid -> {
                    Toast.makeText(this, "The appointment has been successfully canceled (No stock refunded).", Toast.LENGTH_SHORT).show();
                    model.setStatus(STATUS_CANCELED);
                    adapter.notifyDataSetChanged();
                })
                .addOnFailureListener(e ->
                        Toast.makeText(this, "Lỗi khi hủy lịch hẹn: " + e.getMessage(), Toast.LENGTH_SHORT).show());
    }

    // --- UI UTILITIES ---

    /**
     * Hiển thị hoặc ẩn thông báo rỗng
     */
    private void showEmptyView(boolean show, String message) {
        if (tvEmpty != null && recyclerView != null) {
            if (show) {
                tvEmpty.setText(message);
                tvEmpty.setVisibility(View.VISIBLE);
                recyclerView.setVisibility(View.GONE);
            } else {
                tvEmpty.setVisibility(View.GONE);
                recyclerView.setVisibility(View.VISIBLE);
            }
        }
    }
}