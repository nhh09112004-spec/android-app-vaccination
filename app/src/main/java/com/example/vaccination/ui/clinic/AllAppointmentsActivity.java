package com.example.vaccination.ui.clinic;

import android.app.DatePickerDialog;
import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.*;
import androidx.annotation.NonNull;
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
import com.google.firebase.firestore.FieldValue;
import com.google.gson.Gson;

import java.util.*;
import java.util.Date; // Quan trọng cho kiểm tra ngày

// ⭐ TRIỂN KHAI 3 INTERFACE: Item, Edit, Cancel
public class AllAppointmentsActivity extends AppCompatActivity implements
        AppointmentAdapter.OnItemClickListener,
        AppointmentAdapter.OnEditClickListener,
        AppointmentAdapter.OnCancelClickListener {

    private static final String TAG = "AllApptsActivity";

    private RecyclerView recyclerView;
    private AppointmentAdapter adapter;
    private List<Appointment> appointmentList = new ArrayList<>();
    private FirebaseFirestore db;
    private ProgressBar progressBar;
    private TextView tvEmpty;
    private Button btnFilterDate, btnRefresh;
    private Spinner spStatusFilter;

    // ⭐ Hằng số cần thiết cho logic Edit/Cancel
    private static final List<String> EDITABLE_STATUSES = Arrays.asList("booked", "pending");
    private static final String STATUS_CANCELED = "canceled";
    private static final String STATUS_EXPIRED = "expired";
    private static final int MAX_SLOTS_PER_SHIFT = 20; // Giả định hằng số này có giá trị (hoặc bạn tự định nghĩa)


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.clinic_all_appointments);

        db = FirebaseFirestore.getInstance();

        recyclerView = findViewById(R.id.recyclerAllAppointments);
        progressBar = findViewById(R.id.progressBarAll);
        tvEmpty = findViewById(R.id.tvEmptyAll);
        btnFilterDate = findViewById(R.id.btnFilterDate);
        btnRefresh = findViewById(R.id.btnRefresh);
        spStatusFilter = findViewById(R.id.spStatusFilter);

        recyclerView.setLayoutManager(new LinearLayoutManager(this));

        // ⭐ TRUYỀN 'this' cho cả 3 Listener: Item, Edit, Cancel
        adapter = new AppointmentAdapter(this, appointmentList, this, this, this);
        recyclerView.setAdapter(adapter);

        // Spinner lọc trạng thái
        ArrayAdapter<String> statusAdapter = new ArrayAdapter<>(
                this, android.R.layout.simple_spinner_item,
                Arrays.asList("All", "Pending", "Confirmed", "Injected", "Canceled", "Expired") // Cập nhật để khớp với Firestore
        );
        statusAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spStatusFilter.setAdapter(statusAdapter);

        btnRefresh.setOnClickListener(v -> {
            spStatusFilter.setSelection(0); // Đặt lại về "All"
            loadAllAppointments(null, null);
        });
        btnFilterDate.setOnClickListener(v -> pickDate());

        spStatusFilter.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                String selected = spStatusFilter.getSelectedItem().toString();
                if (selected.equals("All")) {
                    loadAllAppointments(null, null);
                } else {
                    // Lọc theo trạng thái đã chọn
                    loadAllAppointments(selected.toLowerCase(), null);
                }
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        });

        // Tải dữ liệu lần đầu
        loadAllAppointments(null, null);
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Tải lại dữ liệu mỗi khi Activity trở lại foreground
        String currentStatusFilter = spStatusFilter.getSelectedItem() != null
                ? spStatusFilter.getSelectedItem().toString().toLowerCase()
                : null;
        loadAllAppointments(currentStatusFilter, null);
        Log.d(TAG, "Dữ liệu lịch hẹn đã được tải lại trong onResume.");
    }

    private void pickDate() {
        final Calendar calendar = Calendar.getInstance();
        new DatePickerDialog(this, (view, year, month, dayOfMonth) -> {
            calendar.set(year, month, dayOfMonth, 0, 0, 0);
            String currentStatusFilter = spStatusFilter.getSelectedItem() != null
                    ? spStatusFilter.getSelectedItem().toString().toLowerCase()
                    : null;
            loadAllAppointments(currentStatusFilter, calendar.getTime());
        }, calendar.get(Calendar.YEAR), calendar.get(Calendar.MONTH), calendar.get(Calendar.DAY_OF_MONTH)).show();
    }

    private void loadAllAppointments(String statusFilter, Date dateFilter) {
        progressBar.setVisibility(View.VISIBLE);
        appointmentList.clear();

        db.collection("Appointment")
                .get()
                .addOnSuccessListener(query -> {
                    for (QueryDocumentSnapshot doc : query) {
                        Appointment ap = doc.toObject(Appointment.class);
                        ap.setAppointmentID(doc.getId());

                        // Lọc trạng thái (so sánh chữ thường)
                        if (statusFilter != null && !"all".equals(statusFilter)
                                && !statusFilter.equals(ap.getStatus().toLowerCase()))
                            continue;

                        // Lọc ngày
                        if (dateFilter != null && ap.getAppointmentDate() != null) {
                            Calendar c1 = Calendar.getInstance();
                            c1.setTime(ap.getAppointmentDate().toDate());
                            Calendar c2 = Calendar.getInstance();
                            c2.setTime(dateFilter);

                            if (c1.get(Calendar.YEAR) != c2.get(Calendar.YEAR)
                                    || c1.get(Calendar.DAY_OF_YEAR) != c2.get(Calendar.DAY_OF_YEAR))
                                continue;
                        }

                        appointmentList.add(ap);
                    }

                    adapter.updateList(appointmentList);
                    progressBar.setVisibility(View.GONE);
                    showEmptyView(appointmentList.isEmpty());
                })
                .addOnFailureListener(e -> {
                    progressBar.setVisibility(View.GONE);
                    Toast.makeText(this, "Data loading error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                    showEmptyView(true);
                });
    }

    private void showEmptyView(boolean show) {
        tvEmpty.setVisibility(show ? View.VISIBLE : View.GONE);
        recyclerView.setVisibility(show ? View.GONE : View.VISIBLE);
    }

    // --- TRIỂN KHAI LISTENER ---

    @Override
    public void onItemClick(@NonNull Appointment model) {
        Log.d(TAG, "Item Clicked: Appointment ID=" + model.getAppointmentID() + ", Clinic=" + model.getClinicName());

        // Chuyển sang AppointmentDetailActivity
        Gson gson = new Gson();
        String appointmentJson = gson.toJson(model);

        Intent intent = new Intent(this, AppointmentDetailActivity.class);
        intent.putExtra("appointment_json", appointmentJson);
        startActivity(intent);
    }

    // ⭐ LOGIC SAO CHÉP TỪ AppointmentActivity.java (Citizen) - SỬA BỎ CHỮ 'Citizen' nếu cần

    @Override
    public void onEditClick(Appointment model) {
        Log.d(TAG, "ON EDIT CLICK called for ID: " + model.getAppointmentID() + ", Status: " + model.getStatus());

        // B1: KIỂM TRA TRẠNG THÁI (BOOKED/PENDING)
        if (!EDITABLE_STATUSES.contains(model.getStatus().toLowerCase())) {
            Toast.makeText(this, "Không thể chỉnh sửa lịch hẹn đã " + model.getStatus() + ".", Toast.LENGTH_SHORT).show();
            return;
        }

        // B2: KIỂM TRA QUÁ HẠN NGÀY
        if (isAppointmentExpired(model)) {
            Toast.makeText(this, "Lịch hẹn đã quá ngày và không thể chỉnh sửa. Vui lòng kiểm tra lại.", Toast.LENGTH_LONG).show();
            return;
        }

        showDatePickerOnly(model);
    }


    @Override
    public void onCancelClick(Appointment model) {
        Log.d(TAG, "ON CANCEL CLICK called for ID: " + model.getAppointmentID() + ", Status: " + model.getStatus());

        // B1: KIỂM TRA TRẠNG THÁI (BOOKED/PENDING)
        if (!EDITABLE_STATUSES.contains(model.getStatus().toLowerCase())) {
            Toast.makeText(this, "Không thể hủy lịch hẹn đã " + model.getStatus() + ".", Toast.LENGTH_SHORT).show();
            return;
        }

        // B2: KIỂM TRA QUÁ HẠN NGÀY
        if (isAppointmentExpired(model)) {
            Toast.makeText(this, "Lịch hẹn đã quá ngày và không thể hủy. Vui lòng kiểm tra lại.", Toast.LENGTH_LONG).show();
            return;
        }

        showCancelConfirmation(model);
    }

    // --- LOGIC HỖ TRỢ (SAO CHÉP NGUYÊN BẢN) ---

    private boolean isAppointmentExpired(Appointment model) {
        if (model.getAppointmentDate() == null) return false;

        Date appointmentDate = model.getAppointmentDate().toDate();

        Calendar calToday = Calendar.getInstance();
        calToday.set(Calendar.HOUR_OF_DAY, 0);
        calToday.set(Calendar.MINUTE, 0);
        calToday.set(Calendar.SECOND, 0);
        calToday.set(Calendar.MILLISECOND, 0);

        return appointmentDate.before(calToday.getTime());
    }

    private void showDatePickerOnly(Appointment model) {
        final Calendar calendar = Calendar.getInstance();

        if (model.getAppointmentDate() != null) {
            calendar.setTime(model.getAppointmentDate().toDate());
        }

        new DatePickerDialog(this, (view, year, month, dayOfMonth) -> {

            Calendar newCal = Calendar.getInstance();
            newCal.set(year, month, dayOfMonth);

            if (newCal.get(Calendar.DAY_OF_WEEK) == Calendar.SUNDAY) {
                Toast.makeText(AllAppointmentsActivity.this, "⚠️ Chỉ có thể đặt lịch từ Thứ Hai đến Thứ Bảy.", Toast.LENGTH_LONG).show();
                return;
            }

            newCal.set(Calendar.HOUR_OF_DAY, 0);
            newCal.set(Calendar.MINUTE, 0);
            newCal.set(Calendar.SECOND, 0);
            newCal.set(Calendar.MILLISECOND, 0);

            Timestamp newTimestamp = new Timestamp(newCal.getTime());

            showEditConfirmation(model, newTimestamp);

        }, calendar.get(Calendar.YEAR), calendar.get(Calendar.MONTH), calendar.get(Calendar.DAY_OF_MONTH)).show();
    }

    private void showEditConfirmation(Appointment model, Timestamp newTimestamp) {
        Appointment tempApp = new Appointment();
        tempApp.setAppointmentDate(newTimestamp);
        tempApp.setAppointmentTimeString(model.getAppointmentTimeString());

        String newDate = tempApp.getAppointmentDateString();
        String newTime = tempApp.getAppointmentTimeString();

        new AlertDialog.Builder(this)
                .setTitle("Xác nhận thay đổi ngày lịch hẹn")
                .setMessage(String.format("Bạn có chắc chắn muốn chuyển lịch hẹn tiêm vắc xin %s sang ngày %s lúc %s (Giữ nguyên ca %s)?",
                        model.getVaccineName(), newDate, newTime, model.getShift()))
                .setPositiveButton("Xác nhận", (dialog, which) -> {
                    checkSlotAvailabilityAndUpdate(model, newTimestamp, model.getShift(), model.getClinicID());
                })
                .setNegativeButton("Hủy bỏ", null)
                .show();
    }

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
                        if (status != null && !STATUS_CANCELED.equals(status) && !STATUS_EXPIRED.equals(status) && !doc.getId().equals(oldModel.getAppointmentID())) {
                            bookedSlots++;
                        }
                    }

                    if (bookedSlots >= MAX_SLOTS_PER_SHIFT) {
                        Toast.makeText(this, "❌ Ngày mới đã đầy slot cho ca " + shift + ". Vui lòng chọn ngày khác.", Toast.LENGTH_LONG).show();
                        return;
                    }

                    int newSlotNumber = bookedSlots + 1;
                    updateAppointment(oldModel, newTimestamp, newSlotNumber);

                })
                .addOnFailureListener(e -> {
                    Toast.makeText(this, "Lỗi kiểm tra slot: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                    Log.e(TAG, "Lỗi kiểm tra slot Firestore", e);
                });
    }

    private void updateAppointment(Appointment model, Timestamp newTimestamp, int newSlotNumber) {
        db.collection("Appointment").document(model.getAppointmentID())
                .update(
                        "appointmentDate", newTimestamp,
                        "slotNumber", newSlotNumber
                )
                .addOnSuccessListener(aVoid -> {
                    Toast.makeText(this, "Lịch hẹn đã được chuyển sang ngày mới, Số thứ tự: " + newSlotNumber + "!", Toast.LENGTH_LONG).show();
                    model.setAppointmentDate(newTimestamp);
                    model.setSlotNumber(newSlotNumber);
                    adapter.notifyDataSetChanged();
                })
                .addOnFailureListener(e ->
                        Toast.makeText(this, "Lỗi cập nhật: " + e.getMessage(), Toast.LENGTH_SHORT).show());
    }

    private void showCancelConfirmation(Appointment model) {
        new AlertDialog.Builder(this)
                .setTitle("Xác nhận Hủy lịch hẹn")
                .setMessage("Bạn có chắc chắn muốn hủy lịch hẹn tiêm chủng này không? Việc này sẽ hoàn trả vắc xin vào kho.")
                .setPositiveButton("Có", (dialog, which) -> cancelAppointmentTransaction(model))
                .setNegativeButton("Không", null)
                .show();
    }

    private void cancelAppointmentTransaction(Appointment model) {
        db.collection("VaccineInventory")
                .whereEqualTo("Clinic ID", model.getClinicID())
                .whereEqualTo("VaccineName", model.getVaccineName())
                .limit(1)
                .get()
                .addOnSuccessListener(querySnapshot -> {
                    if (querySnapshot.isEmpty()) {
                        Toast.makeText(this, "Cảnh báo: Không tìm thấy tồn kho vaccine để hoàn trả.", Toast.LENGTH_LONG).show();
                        updateAppointmentStatusOnly(model);
                        return;
                    }

                    DocumentReference inventoryRef = querySnapshot.getDocuments().get(0).getReference();
                    performCancelAndInventoryUpdate(model, inventoryRef);

                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Lỗi tìm kiếm Inventory để hủy: " + e.getMessage(), e);
                    Toast.makeText(this, "Lỗi khi tìm kho: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                    updateAppointmentStatusOnly(model);
                });
    }

    private void performCancelAndInventoryUpdate(Appointment model, DocumentReference inventoryRef) {
        DocumentReference appointmentRef = db.collection("Appointment").document(model.getAppointmentID());

        db.runTransaction(transaction -> {

            transaction.update(inventoryRef,
                    "Remaining", FieldValue.increment(1),
                    "Used", FieldValue.increment(-1)
            );

            transaction.update(appointmentRef, "status", STATUS_CANCELED);

            return null;
        }).addOnSuccessListener(aVoid -> {
            Toast.makeText(this, "Lịch hẹn đã được hủy thành công và vaccine đã được hoàn kho.", Toast.LENGTH_LONG).show();
            // Cập nhật lại danh sách trên giao diện
            model.setStatus(STATUS_CANCELED);
            adapter.notifyDataSetChanged();
            // CÓ THỂ GỌI loadAllAppointments(null, null); ĐỂ TẢI LẠI TOÀN BỘ DỮ LIỆU
        }).addOnFailureListener(e -> {
            Toast.makeText(this, "❌ Lỗi hủy (Transaction): " + e.getMessage(), Toast.LENGTH_LONG).show();
            Log.e(TAG, "Lỗi Transaction khi hủy", e);
        });
    }

    private void updateAppointmentStatusOnly(Appointment model) {
        db.collection("Appointment").document(model.getAppointmentID())
                .update("status", STATUS_CANCELED)
                .addOnSuccessListener(aVoid -> {
                    Toast.makeText(this, "Lịch hẹn đã được hủy thành công (Không hoàn kho).", Toast.LENGTH_SHORT).show();
                    model.setStatus(STATUS_CANCELED);
                    adapter.notifyDataSetChanged();
                })
                .addOnFailureListener(e ->
                        Toast.makeText(this, "Lỗi khi hủy lịch hẹn: " + e.getMessage(), Toast.LENGTH_SHORT).show());
    }
}