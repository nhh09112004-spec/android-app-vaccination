package com.example.vaccination.ui.clinic;

import android.content.Context;
import android.util.Log;
import android.widget.Toast;
import com.example.vaccination.model.Appointment;
import com.example.vaccination.model.Citizen;
import com.example.vaccination.model.Clinic;
import com.example.vaccination.model.VaccinationRecord;
import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;
import com.google.firebase.Timestamp;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.WriteBatch;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.TimeUnit; // Import mới

public class ClinicCheckinManager {

    private FirebaseFirestore db = FirebaseFirestore.getInstance();
    private static final String TAG = "ClinicCheckinManager";
    private final Context context;

    /**
     * Interface để trả dữ liệu truy vấn về Fragment trước khi lưu.
     */
    public interface CheckinDataCallback {
        void onSuccess(Appointment appointment, Citizen citizen, Clinic clinic, String recordID);
        void onFailure(String message);
    }

    public ClinicCheckinManager(Context context) {
        this.context = context;
    }

    // --- PHƯƠNG THỨC XỬ LÝ CHECK-IN BAN ĐẦU (GIỮ NGUYÊN) ---

    public void processVaccinationCheckin(String appointmentID, CheckinDataCallback callback) {
        // ... (GIỮ NGUYÊN LOGIC CŨ) ...
        // 1. Truy vấn Appointment
        db.collection("Appointment").document(appointmentID).get()
                .addOnSuccessListener(appointmentDoc -> {
                    if (!appointmentDoc.exists()) {
                        callback.onFailure("Error: Appointment does not exist.");
                        return;
                    }

                    Appointment appointment = appointmentDoc.toObject(Appointment.class);

                    // Kiểm tra trạng thái: chỉ Check-in khi là "Booked" hoặc "Pending"
                    String status = appointment.getStatus();
                    if (!"Booked".equals(status) && !"Pending".equals(status)) {
                        callback.onFailure("The appointment was " + status + ". Unable to Check-in.");
                        return;
                    }

                    String citizenID = appointment.getCitizenID();
                    String clinicID = appointment.getClinicID();

                    fetchNextRecordIDAndContinue(appointment, citizenID, clinicID, callback);

                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Lỗi truy vấn lịch hẹn:", e);
                    callback.onFailure("Lỗi kết nối Server.");
                });
    }

    // --- PHƯƠNG THỨC PERFORM BATCH WRITE CŨ ĐÃ BỊ LOẠI BỎ/THAY THẾ ---
    /*
    public void performBatchWrite(Appointment appointment, Citizen citizen, Clinic clinic, String recordID) {
        // ... Logic cũ ...
    }
    */

    // ----------------------------------------------------------------------------------
    // 🔥 PHƯƠNG THỨC MỚI: XỬ LÝ LƯU RECORDS, KIỂM TRA SỐ MŨI & ĐẶT LỊCH TỰ ĐỘNG
    // ----------------------------------------------------------------------------------

    /**
     * Thực hiện toàn bộ quy trình lưu hồ sơ, kiểm tra số mũi và đặt lịch tự động.
     * Phương thức này thay thế cho performBatchWrite cũ.
     */
    public void performFinalVaccinationProcess(
            Appointment currentAppointment, Citizen citizen, Clinic clinic,
            String recordID, Date actualInjectionDate) {

        int currentDose = currentAppointment.getDoseNumber();
        int totalDoses = currentAppointment.getTotalDoses();

        // 1. Tạo đối tượng VaccinationRecord hoàn chỉnh
        VaccinationRecord newRecord = createVaccinationRecord(
                currentAppointment, citizen, clinic, recordID, actualInjectionDate);

        // Bắt đầu WriteBatch
        WriteBatch batch = db.batch();

        // A. Ghi bản ghi vào collection "Vaccination records"
        batch.set(db.collection("Vaccination records").document(recordID), newRecord);

        // B. Cập nhật trạng thái Appointment hiện tại sang "Injected"
        batch.update(db.collection("Appointment").document(currentAppointment.getAppointmentID()),
                "status", "Injected");

        // 2. Kiểm tra số mũi và xử lý
        if (currentDose < totalDoses) {
            // Trường hợp 1: CHƯA ĐỦ MŨI (Ví dụ: 1/2)

            // C. Tạo lịch hẹn tiếp theo sau 60 ngày
            Appointment nextAppointment = createNextAppointment(
                    currentAppointment, citizen, clinic, actualInjectionDate, currentDose + 1);

            // D. Ghi lịch hẹn mới vào collection "Appointment"
            batch.set(db.collection("Appointment").document(nextAppointment.getAppointmentID()), nextAppointment);

            Log.d(TAG, "Đã tạo lịch hẹn mũi tiếp theo: " + nextAppointment.getAppointmentID());

        } else {
            // Trường hợp 2: ĐÃ ĐỦ MŨI (Ví dụ: 2/2)

            // C. Cập nhật trạng thái tiêm chủng của công dân thành "Fully Vaccinated"
            DocumentReference citizenRef = db.collection("Citizen").document(citizen.getCitizenId());
            batch.update(citizenRef, "VaccinationStatus", "Fully Vaccinated");

            Log.d(TAG, "Công dân đã tiêm đủ. Đã cập nhật trạng thái.");
        }

        // 3. Thực hiện giao dịch Batch
        batch.commit()
                .addOnSuccessListener(aVoid -> {
                    String message = (currentDose < totalDoses)
                            ? "✅ Vaccination record saved. Next dose scheduled in 60 days!"
                            : "✅ Vaccination record saved. The citizen is fully vaccinated.";
                    Toast.makeText(context, message, Toast.LENGTH_LONG).show();
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "❌ Lỗi giao dịch tiêm chủng cuối cùng:", e);
                    Toast.makeText(context, "❌ Lỗi: Không thể hoàn tất hồ sơ tiêm chủng.", Toast.LENGTH_LONG).show();
                });
    }

    /**
     * Hàm hỗ trợ tạo đối tượng lịch hẹn tiếp theo sau 60 ngày.
     */
    private Appointment createNextAppointment(
            Appointment current, Citizen citizen, Clinic clinic, Date previousDate, int nextDoseNumber) {

        // 1. Tính ngày hẹn mới (Sau 60 ngày)
        Calendar nextDateCal = Calendar.getInstance();
        nextDateCal.setTime(previousDate);
        nextDateCal.add(Calendar.DAY_OF_YEAR, 60);

        // Đảm bảo chỉ lấy phần Ngày/Tháng/Năm (00:00:00) cho trường appointmentDate
        nextDateCal.set(Calendar.HOUR_OF_DAY, 0);
        nextDateCal.set(Calendar.MINUTE, 0);
        nextDateCal.set(Calendar.SECOND, 0);
        nextDateCal.set(Calendar.MILLISECOND, 0);

        Timestamp nextAppointmentDate = new Timestamp(nextDateCal.getTime());

        // 2. Tạo Appointment ID mới (Sử dụng logic tương tự BookingCitizen)
        // Lưu ý: Cần một logic tạo ID mới, không phụ thuộc vào SlotNumber của ngày tiêm hiện tại.
        // Tạm thời tạo một ID cơ bản, trong ứng dụng thật cần ID tuần tự/độc nhất.
        String newAppointmentId = "AP" + System.currentTimeMillis();

        // 3. Tạo đối tượng Appointment mới
        Appointment nextAppointment = new Appointment(
                newAppointmentId,
                citizen.getCitizenId(),
                citizen.getName(),
                current.getClinicID(), // Giữ nguyên Clinic
                clinic.getClinicName(), // Giữ nguyên Clinic Name
                current.getVaccineName(),
                nextAppointmentDate,
                current.getAppointmentTimeString(), // Giữ nguyên Giờ hẹn
                "Scheduled", // Trạng thái đặt lịch tự động
                current.getShift(), // Giữ nguyên Ca tiêm
                0, // SlotNumber tạm thời là 0 (để công dân chọn sau nếu cần)
                current.getTotalDoses(),
                nextDoseNumber
        );

        return nextAppointment;
    }

    // --- PHẦN HÀM HỖ TRỢ CHUNG (GIỮ NGUYÊN HOẶC ĐÃ SỬA NHỎ) ---

    // Hàm này được sửa để chấp nhận ngày tiêm thực tế
    private VaccinationRecord createVaccinationRecord(
            Appointment appointment, Citizen citizen, Clinic clinic, String recordID, Date actualInjectionDate) {

        VaccinationRecord record = new VaccinationRecord();

        // --- Thiết lập ID và Trạng thái ---
        record.setVaccinationReceiptID(recordID.replace("VR", "RC"));
        record.setVaccinationRecordID(recordID);
        record.setVaccinationRecordStatus("Injected");

        // --- Thiết lập ngày tiêm chủng (Sử dụng ngày tiêm thực tế) ---
        Map<String, Object> dateMap = new HashMap<>();
        dateMap.put("time", new Timestamp(actualInjectionDate));
        record.setVaccinationDate(dateMap);
        // -----------------------------------------------------------------------

        // Dữ liệu từ CITIZEN Model
        record.setCitizenID(citizen.getCitizenId());
        record.setCitizenName(citizen.getName());
        record.setCitizenAddress(citizen.getAddress());
        record.setCitizenPhoneNumber(citizen.getPhoneNumber());
        record.setGender(citizen.getGender());

        // Dữ liệu từ CLINIC Model
        record.setClinicID(clinic.getClinicID());
        record.setClinicName(clinic.getClinicName());
        record.setVaccineName(appointment.getVaccineName());

        // Thêm thông tin mũi tiêm vào record
        record.setDoseNumber(appointment.getDoseNumber());
        record.setTotalDoses(appointment.getTotalDoses());

        return record;
    }

    // ... (GIỮ NGUYÊN các hàm fetchNextRecordIDAndContinue, continueCheckinWithRecordID, generateRecordId, getCounterDocumentId)

    /**
     * Bước 1: Lấy số thứ tự tiếp theo và tạo recordID trong Transaction.
     * Transaction đảm bảo tính tuần tự của số 000.
     */
    private void fetchNextRecordIDAndContinue(
            Appointment appointment, String citizenID, String clinicID, CheckinDataCallback callback) {

        String counterDocumentId = getCounterDocumentId(); // Ví dụ: 24102025S
        final DocumentReference counterRef = db.collection("VaccinationCounters").document(counterDocumentId);

        db.runTransaction(transaction -> {
            DocumentSnapshot counterDoc = transaction.get(counterRef);
            int nextSequence;

            if (counterDoc.exists()) {
                Long currentSequence = counterDoc.getLong("lastSequence");
                nextSequence = (currentSequence != null) ? currentSequence.intValue() + 1 : 1;
            } else {
                nextSequence = 1; // Khởi tạo số thứ tự cho ca/ngày mới
            }

            // Ghi lại số thứ tự mới vào bộ đếm
            Map<String, Object> data = new HashMap<>();
            data.put("lastSequence", nextSequence);
            transaction.set(counterRef, data);

            // Tạo mã ID hoàn chỉnh
            String recordID = generateRecordId(nextSequence);

            // Truyền tất cả dữ liệu cần thiết để tiếp tục
            Map<String, Object> result = new HashMap<>();
            result.put("recordID", recordID);
            result.put("citizenID", citizenID);
            result.put("clinicID", clinicID);

            return result;
        }).addOnSuccessListener(resultMap -> {
            String recordID = (String) resultMap.get("recordID");

            // Bước 2: Tiếp tục quy trình truy vấn Citizen và Clinic
            continueCheckinWithRecordID(appointment, citizenID, clinicID, recordID, callback);
        }).addOnFailureListener(e -> {
            Log.e(TAG, "Lỗi Transaction lấy Record ID: ", e);
            callback.onFailure("System Error: Cannot retrieve vaccination sequence number.");
        });
    }

    private void continueCheckinWithRecordID(
            Appointment appointment, String citizenID, String clinicID, String recordID,
            CheckinDataCallback callback) {

        Task<DocumentSnapshot> citizenTask = db.collection("Citizen").document(citizenID).get();
        Task<DocumentSnapshot> clinicTask = db.collection("Clinic").document(clinicID).get();

        Tasks.whenAllSuccess(citizenTask, clinicTask)
                .addOnSuccessListener(results -> {
                    DocumentSnapshot citizenDoc = (DocumentSnapshot) results.get(0);
                    DocumentSnapshot clinicDoc = (DocumentSnapshot) results.get(1);

                    if (!citizenDoc.exists() || !clinicDoc.exists()) {
                        callback.onFailure("Error: Citizen or Medical Facility information not found.");
                        return;
                    }

                    Citizen citizen = citizenDoc.toObject(Citizen.class);
                    Clinic clinic = clinicDoc.toObject(Clinic.class);

                    if (citizen != null && clinic != null) {
                        callback.onSuccess(appointment, citizen, clinic, recordID);
                    } else {
                        callback.onFailure("Error converting Citizen/Clinic data.");
                    }
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Lỗi truy vấn đa bảng: ", e);
                    callback.onFailure("Error: Cannot retrieve necessary data.");
                });
    }

    /**
     * Tạo Mã Hồ sơ Tiêm chủng theo định dạng: VR[ddMMyyyy][S/A][000]
     * VR: Cố định | ddMMyyyy: Ngày hiện tại | S/A: Ca tiêm | 000: Số thứ tự
     */
    private String generateRecordId(int sequence) {
        // Lấy ngày giờ hiện tại
        Date now = new Date();
        Calendar cal = Calendar.getInstance();
        cal.setTime(now);

        // Định dạng ngày (ddMMyyyy)
        SimpleDateFormat dateFormat = new SimpleDateFormat("ddMMyyyy", Locale.getDefault());
        String datePart = dateFormat.format(now);

        // Xác định mã ca tiêm (S: Sáng < 12h, A: Chiều >= 12h)
        int hourOfDay = cal.get(Calendar.HOUR_OF_DAY);
        String shiftCode = (hourOfDay < 12) ? "S" : "A";

        // Định dạng số thứ tự thành chuỗi 3 chữ số, có đệm số 0 ở đầu
        String sequencePart = String.format(Locale.getDefault(), "%03d", sequence);

        // Kết hợp: VRddMMyyyyS/A000
        return "VR" + datePart + shiftCode + sequencePart;
    }

    /**
     * Hàm hỗ trợ lấy ID Document Counter: ddMMyyyyS hoặc ddMMyyyyA
     * Dùng làm Document ID trong collection "VaccinationCounters".
     */
    private String getCounterDocumentId() {
        Date now = new Date();
        Calendar cal = Calendar.getInstance();
        cal.setTime(now);
        SimpleDateFormat dateFormat = new SimpleDateFormat("ddMMyyyy", Locale.getDefault());
        String datePart = dateFormat.format(now);
        int hourOfDay = cal.get(Calendar.HOUR_OF_DAY);
        String shiftCode = (hourOfDay < 12) ? "S" : "A";
        return datePart + shiftCode; // Ví dụ: 24102025S
    }
}