package com.example.vaccination.model;

import com.google.firebase.Timestamp;
import com.google.firebase.firestore.PropertyName;
import java.io.Serializable;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class Appointment implements Serializable {


    @PropertyName("AppointmentID")
    private String appointmentID;

    @PropertyName("CitizenID")
    private String citizenID;

    public String getPaymentStatus() {
        return paymentStatus;
    }

    public void setPaymentStatus(String paymentStatus) {
        this.paymentStatus = paymentStatus;
    }

    @PropertyName("paymentStatus")
    private String paymentStatus;

    @PropertyName("CitizenName")
    private String citizenName;

    @PropertyName("ClinicID")
    private String clinicID;

    @PropertyName("ClinicName")
    private String clinicName;

    @PropertyName("VaccineName")
    private String vaccineName;

    @PropertyName("AppointmentDate")
    private Timestamp appointmentDate;

    @PropertyName("appointmentTimeString")
    private String appointmentTimeString;

    // ⭐️ ĐÃ CẬP NHẬT: Chuẩn hóa thành "status" (chữ s thường) để khớp với Firebase mới
    @PropertyName("status")
    private String status;

    // ⭐️ ĐÃ CẬP NHẬT: Chuẩn hóa thành "shift" (chữ s thường) để khớp với Firebase mới
    @PropertyName("shift")
    private String shift;

    @PropertyName("slotNumber")
    private int slotNumber;

    @PropertyName("TotalDoses") // Sửa lại nếu trong Firebase là "Total Doses" (có khoảng trắng)
    private int totalDoses;

    @PropertyName("doseNumber")
    private int doseNumber;



    // --- Constructors ---

    // Constructor mặc định (Cần cho Firebase Firestore)
    public Appointment() {}

    // Constructor đầy đủ
    public Appointment(String appointmentID, String citizenID, String citizenName,
                       String clinicID, String clinicName, String vaccineName,
                       Timestamp appointmentDate, String appointmentTimeString,
                       String status, String shift, int slotNumber,
                       int totalDoses, int doseNumber) {

        this.appointmentID = appointmentID;
        this.citizenID = citizenID;
        this.citizenName = citizenName;
        this.clinicID = clinicID;
        this.clinicName = clinicName;
        this.vaccineName = vaccineName;
        this.appointmentDate = appointmentDate;
        this.appointmentTimeString = appointmentTimeString;
        this.status = status;
        this.shift = shift;
        this.slotNumber = slotNumber;
        this.totalDoses = totalDoses;
        this.doseNumber = doseNumber;
    }

    // --- Phương thức tiện ích (Date/Time) ---

    public String getAppointmentDateString() {
        if (appointmentDate == null) return "";
        Date d = appointmentDate.toDate();
        SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault());
        return sdf.format(d);
    }

    // --- Getters và Setters cho tất cả các trường ---

    public String getAppointmentID() { return appointmentID; }
    public void setAppointmentID(String appointmentID) { this.appointmentID = appointmentID; }

    public String getCitizenID() { return citizenID; }
    public void setCitizenID(String citizenID) { this.citizenID = citizenID; }

    public String getCitizenName() { return citizenName; }
    public void setCitizenName(String citizenName) { this.citizenName = citizenName; }

    public String getClinicID() { return clinicID; }
    public void setClinicID(String clinicID) { this.clinicID = clinicID; }

    public String getClinicName() { return clinicName; }
    public void setClinicName(String clinicName) { this.clinicName = clinicName; }

    public String getVaccineName() { return vaccineName; }
    public void setVaccineName(String vaccineName) { this.vaccineName = vaccineName; }

    public Timestamp getAppointmentDate() { return appointmentDate; }
    public void setAppointmentDate(Timestamp appointmentDate) { this.appointmentDate = appointmentDate; }

    public String getAppointmentTimeString() { return appointmentTimeString; }
    public void setAppointmentTimeString(String appointmentTimeString) { this.appointmentTimeString = appointmentTimeString; }

    // ⭐️ Getter/Setter cho status
    @PropertyName("status")
    public String getStatus() { return status; }
    @PropertyName("status")
    public void setStatus(String status) { this.status = status; }

    // ⭐️ Getter/Setter cho shift
    @PropertyName("shift")
    public String getShift() { return shift; }
    @PropertyName("shift")
    public void setShift(String shift) { this.shift = shift; }

    public int getSlotNumber() { return slotNumber; }
    public void setSlotNumber(int slotNumber) { this.slotNumber = slotNumber; }

    public int getTotalDoses() { return totalDoses; }
    public void setTotalDoses(int totalDoses) { this.totalDoses = totalDoses; }


    public int getDoseNumber() { return doseNumber; }
    public void setDoseNumber(int doseNumber) { this.doseNumber = doseNumber; }
}
