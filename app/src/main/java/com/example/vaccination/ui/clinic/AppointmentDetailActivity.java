package com.example.vaccination.ui.clinic;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.vaccination.R;
import com.example.vaccination.model.Appointment;
import com.example.vaccination.model.Citizen;
import com.example.vaccination.model.VaccinationReceipt;
import com.example.vaccination.ui.payment.VNPayPaymentActivity;
import com.google.firebase.Timestamp;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.gson.Gson;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public class AppointmentDetailActivity extends AppCompatActivity {

    private final FirebaseFirestore db = FirebaseFirestore.getInstance();
    private Appointment ap;
    private Button btnPayCash, btnVNPay;
    private static final String TAG = "ApptDetailActivity";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.clinic_appointment_detail);

        String json = getIntent().getStringExtra("appointment_json");
        ap = new Gson().fromJson(json, Appointment.class);

        if (ap == null) {
            Toast.makeText(this, "Did not receive appointment data!", Toast.LENGTH_LONG).show();
            finish();
            return;
        }

        // --- Hiển thị thông tin lịch hẹn ---
        setupUI();

        btnPayCash = findViewById(R.id.btnPayCash);
        btnVNPay = findViewById(R.id.btnPayVNPay);

        // *** LOGIC MỚI: KIỂM TRA TRẠNG THÁI THANH TOÁN ĐỂ ẨN/HIỆN NÚT ***
        // Giả định: Class Appointment đã có getter cho paymentStatus.
        String paymentStatus = safe(ap.getPaymentStatus());

        if (paymentStatus.equalsIgnoreCase("Paid")) {
            // Lịch hẹn đã thanh toán -> ẨN nút
            btnPayCash.setVisibility(View.GONE);
            btnVNPay.setVisibility(View.GONE);
            Toast.makeText(this, "This appointment has been paid for.", Toast.LENGTH_LONG).show();
            Log.d(TAG, "Payment status is Paid. Buttons hidden.");

        } else {
            // Lịch hẹn chưa thanh toán -> HIỆN nút và gán sự kiện click
            btnPayCash.setVisibility(View.VISIBLE);
            btnVNPay.setVisibility(View.VISIBLE);

            btnPayCash.setOnClickListener(v -> startPayment("Cash"));
            btnVNPay.setOnClickListener(v -> startVNPayPayment());
            Log.d(TAG, "Payment status is not Paid. Buttons active.");
        }
        // ***************************************************************
    }

    // --- HÀM HỖ TRỢ HIỂN THỊ VÀ THANH TOÁN ---

    private void setupUI() {
        ((TextView) findViewById(R.id.tvCitizenName)).setText("Name: " + safe(ap.getCitizenName()));
        ((TextView) findViewById(R.id.tvClinicName)).setText("Clinic: " + safe(ap.getClinicName()));
        ((TextView) findViewById(R.id.tvVaccine)).setText("Vaccine: " + safe(ap.getVaccineName()));
        ((TextView) findViewById(R.id.tvShift)).setText("Shift: " + safe(ap.getShift()));
        ((TextView) findViewById(R.id.tvDate)).setText("Appointment Date: " + ap.getAppointmentDateString());
        ((TextView) findViewById(R.id.tvTime)).setText("time: " + safe(ap.getAppointmentTimeString()));
        // Có thể hiển thị thêm trạng thái thanh toán nếu muốn
        ((TextView) findViewById(R.id.tvStatus)).setText("Status: " + safe(ap.getStatus()));
        ((TextView) findViewById(R.id.tvPaymentStatus)).setText("Paymemt Status: " + ap.getPaymentStatus());
    }

    private String safe(String s) {
        return s == null ? "" : s;
    }

    private void startPayment(String method) {
        final String vaccineName = safe(ap.getVaccineName());
        final String citizenId = safe(ap.getCitizenID());

        if (vaccineName.isEmpty() || citizenId.isEmpty()) {
            Toast.makeText(this, "Missing vaccine or citizen information!", Toast.LENGTH_LONG).show();
            return;
        }

        Log.d(TAG, "StartPayment | Vaccine=" + vaccineName + " | CitizenID=" + citizenId);

        db.collection("Vaccine")
                .whereEqualTo("Vaccine Name", ap.getVaccineName())
                .limit(1)
                .get()
                .addOnSuccessListener(vaccineSnap -> {
                    if (vaccineSnap.isEmpty()) {
                        Toast.makeText(this, "Không tìm thấy vaccine: " + ap.getVaccineName(), Toast.LENGTH_SHORT).show();
                        return;
                    }

                    DocumentSnapshot vDoc = vaccineSnap.getDocuments().get(0);

                    Long priceLong = vDoc.getLong("Price");
                    final long price = priceLong != null ? priceLong : 0L;

                    // 2. Lấy thông tin Citizen
                    db.collection("Citizen")
                            .whereEqualTo("CitizenID", ap.getCitizenID())
                            .limit(1)
                            .get()
                            .addOnSuccessListener(citizenSnap -> {
                                if (citizenSnap.isEmpty()) {
                                    Toast.makeText(this, "Citizen not found.", Toast.LENGTH_SHORT).show();
                                    return;
                                }

                                Citizen citizen = citizenSnap.getDocuments().get(0).toObject(Citizen.class);

                                // 3. Bắt đầu Transaction để lấy ID tuần tự và lưu hóa đơn
                                fetchReceiptIdAndSaveReceipt(method, citizen, vaccineName, price);

                            })
                            .addOnFailureListener(e -> Log.e(TAG, "Lỗi truy vấn Citizen:", e));
                })
                .addOnFailureListener(e -> Log.e(TAG, "Lỗi truy vấn Vaccine:", e));
    }


    /**
     * Chỉ ghi hóa đơn vào Firestore (KHÔNG cập nhật tồn kho).
     * Đảm bảo Document ID, ReceiptId, và ReceiptDetailId dùng chung 1 mã.
     * Thêm logic CẬP NHẬT PAYMENT STATUS trong Appointment.
     */
    private void saveReceiptOnly(String method, Citizen citizen, String vaccineName, long price, String receiptId) {
        if (citizen == null || vaccineName == null || ap.getClinicID() == null) {
            Toast.makeText(this, "Missing vaccine or clinic information!", Toast.LENGTH_LONG).show();
            return;
        }

        int quantityToUse = ap.getTotalDoses() > 0 ? ap.getTotalDoses() : 1;

        VaccinationReceipt receipt = new VaccinationReceipt();
        receipt.setReceiptId(receiptId);
        receipt.setCitizenId(citizen.getCitizenId());
        receipt.setCitizenName(citizen.getName());
        receipt.setCitizenPhone(citizen.getPhoneNumber());
        receipt.setCitizenAddress(citizen.getAddress());
        receipt.setClinicId(ap.getClinicID());
        receipt.setClinicName(ap.getClinicName());
        receipt.setGender(citizen.getGender());
        receipt.setVaccineInventoryId(null);
        receipt.setVaccineName(vaccineName);
        receipt.setQuantity(quantityToUse);
        receipt.setPrice(price * quantityToUse);
        receipt.setPaymentMethod(method);
        receipt.setPaymentStatus("Paid");
        receipt.setReceiptStatus("Approved");
        receipt.setOrderDate(new Timestamp(new Date()));

        receipt.setReceiptDetailId(receiptId);

        db.collection("Vaccination_Receipt").document(receiptId).set(receipt)
                .addOnSuccessListener(aVoid -> {
                    Toast.makeText(this, "Payment " + method + " Successful. Invoice ID: " + receiptId, Toast.LENGTH_LONG).show();

                    // *** BƯỚC CẬP NHẬT PAYMENT STATUS MỚI ***
                    final String appointmentDocId = ap.getAppointmentID();

                    if (appointmentDocId != null && !appointmentDocId.isEmpty()) {
                        // Cập nhật trường paymentStatus trong tài liệu Appointment
                        db.collection("Appointment").document(appointmentDocId)
                                .update("paymentStatus", "Paid")
                                .addOnSuccessListener(v -> {
                                    Log.d(TAG, "Cập nhật paymentStatus lịch hẹn thành công.");

                                    // Sau khi cập nhật thành công, kết thúc activity
                                    // hoặc làm mới để logic trong onCreate được áp dụng.
                                    // Trong trường hợp này, kết thúc Activity để buộc làm mới dữ liệu khi mở lại.
                                    finish();
                                })
                                .addOnFailureListener(e -> Log.e(TAG, "Lỗi cập nhật paymentStatus lịch hẹn", e));
                    } else {
                        Log.e(TAG, "Appointment ID is missing, cannot update payment status.");
                    }
                    // ***************************************
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Lỗi lưu hóa đơn:", e);
                    Toast.makeText(this, "Invoice saving error: " + e.getMessage(), Toast.LENGTH_LONG).show();
                });
    }

    /**
     * Thanh toán VNPay
     */
    private void startVNPayPayment() {
        Intent intent = new Intent(this, VNPayPaymentActivity.class);
        intent.putExtra("appointment_json", new Gson().toJson(ap));
        startActivity(intent);
    }

    // --- HÀM HỖ TRỢ TẠO MÃ ID VÀ TRANSACTION ---

    /**
     * Hàm hỗ trợ lấy ID Document Counter: ddMM + A/M
     */
    private String getCounterDocumentId() {
        Date now = new Date();
        Calendar cal = Calendar.getInstance();
        cal.setTime(now);
        SimpleDateFormat dateFormat = new SimpleDateFormat("ddMM", Locale.getDefault());
        String datePart = dateFormat.format(now);
        int hourOfDay = cal.get(Calendar.HOUR_OF_DAY);
        String shiftCode = (hourOfDay < 12) ? "M" : "A";
        return datePart + shiftCode;
    }

    /**
     * Tạo Mã Hóa đơn theo định dạng: VR[citizenID][ddMM][A/M][000]
     */
    private String generateReceiptId(String citizenId, int sequence) {
        Date now = new Date();
        Calendar cal = Calendar.getInstance();
        cal.setTime(now);

        SimpleDateFormat dateFormat = new SimpleDateFormat("ddMM", Locale.getDefault());
        String datePart = dateFormat.format(now);

        int hourOfDay = cal.get(Calendar.HOUR_OF_DAY);
        String shiftCode = (hourOfDay < 12) ? "M" : "A";

        String sequencePart = String.format(Locale.getDefault(), "%03d", sequence);

        return "VR" + citizenId + datePart + shiftCode + sequencePart;
    }

    /**
     * Thực hiện Transaction để lấy số thứ tự (sequence) và sau đó lưu hóa đơn (Receipt).
     */
    private void fetchReceiptIdAndSaveReceipt(String method, Citizen citizen, String vaccineName, long price) {

        String counterDocumentId = getCounterDocumentId();
        final DocumentReference counterRef = db.collection("ReceiptCounters").document(counterDocumentId);

        db.runTransaction(transaction -> {
            DocumentSnapshot counterDoc = transaction.get(counterRef);
            int nextSequence;

            if (counterDoc.exists()) {
                Long currentSequence = counterDoc.getLong("lastSequence");
                nextSequence = (currentSequence != null) ? currentSequence.intValue() + 1 : 1;
            } else {
                nextSequence = 1;
            }

            Map<String, Object> data = new HashMap<>();
            data.put("lastSequence", nextSequence);
            transaction.set(counterRef, data);

            String receiptId = generateReceiptId(citizen.getCitizenId(), nextSequence);
            return receiptId;

        }).addOnSuccessListener(receiptId -> {
            // Sau khi có ID, tiến hành lưu hóa đơn
            saveReceiptOnly(method, citizen, vaccineName, price, receiptId);
        }).addOnFailureListener(e -> {
            Log.e(TAG, "Lỗi Transaction lấy Receipt ID: ", e);
            Toast.makeText(this, "System Error: Cannot create sequential invoice ID.", Toast.LENGTH_LONG).show();
        });
    }
}