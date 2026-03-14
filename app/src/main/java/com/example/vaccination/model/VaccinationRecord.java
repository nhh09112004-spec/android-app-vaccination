package com.example.vaccination.model;

import android.os.Parcel;
import android.os.Parcelable;
import com.google.firebase.firestore.PropertyName;
import java.util.HashMap;
import java.util.Map;

public class VaccinationRecord implements Parcelable {

    public int getDoseNumber() {
        return doseNumber;
    }

    public void setDoseNumber(int doseNumber) {
        this.doseNumber = doseNumber;
    }

    public int getTotalDoses() {
        return totalDoses;
    }

    public void setTotalDoses(int totalDoses) {
        this.totalDoses = totalDoses;
    }

    private int doseNumber;     // Thêm trường này
    private int totalDoses;

    @PropertyName("Citizen Address")
    private String citizenAddress;

    @PropertyName("Citizen ID")
    private String citizenID;

    @PropertyName("Citizen Name")
    private String citizenName;

    @PropertyName("Citizen Phone Number")
    private String citizenPhoneNumber;

    @PropertyName("Clinic ID")
    private String clinicID;

    @PropertyName("Clinic Name")
    private String clinicName;

    @PropertyName("Gender")
    private String gender;

    @PropertyName("Vaccine Name")
    private String vaccineName;

    @PropertyName("Vaccination Date")
    private Map<String, Object> vaccinationDate;

    @PropertyName("Vaccination Receipt ID")
    private String vaccinationReceiptID;

    @PropertyName("Vaccination Record Status")
    private String vaccinationRecordStatus;

    // Xử lý Ký tự BOM (\ufeff) nếu tồn tại
    @PropertyName("\ufeffVaccination Record ID")
    private String vaccinationRecordID;

    public VaccinationRecord() {
    }

    // --- Bổ sung Parcelable Implementation ---

    protected VaccinationRecord(Parcel in) {
        citizenAddress = in.readString();
        citizenID = in.readString();
        citizenName = in.readString();
        citizenPhoneNumber = in.readString();
        clinicID = in.readString();
        clinicName = in.readString();
        gender = in.readString();
        vaccineName = in.readString();
        vaccinationReceiptID = in.readString();
        vaccinationRecordStatus = in.readString();
        vaccinationRecordID = in.readString();

        // Đọc Map<String, Object>
        int size = in.readInt();
        vaccinationDate = new HashMap<>(size);
        for(int i = 0; i < size; i++){
            String key = in.readString();
            Object value = in.readValue(getClass().getClassLoader());
            vaccinationDate.put(key, value);
        }
    }

    public static final Creator<VaccinationRecord> CREATOR = new Creator<VaccinationRecord>() {
        @Override
        public VaccinationRecord createFromParcel(Parcel in) {
            return new VaccinationRecord(in);
        }

        @Override
        public VaccinationRecord[] newArray(int size) {
            return new VaccinationRecord[size];
        }
    };

    @Override
    public int describeContents() {
        return 0;
    }

    @Override
    public void writeToParcel(Parcel dest, int flags) {
        dest.writeString(citizenAddress);
        dest.writeString(citizenID);
        dest.writeString(citizenName);
        dest.writeString(citizenPhoneNumber);
        dest.writeString(clinicID);
        dest.writeString(clinicName);
        dest.writeString(gender);
        dest.writeString(vaccineName);
        dest.writeString(vaccinationReceiptID);
        dest.writeString(vaccinationRecordStatus);
        dest.writeString(vaccinationRecordID);

        // Ghi Map<String, Object>
        dest.writeInt(vaccinationDate == null ? 0 : vaccinationDate.size());
        if(vaccinationDate != null){
            for (Map.Entry<String, Object> entry : vaccinationDate.entrySet()) {
                dest.writeString(entry.getKey());
                dest.writeValue(entry.getValue());
            }
        }
    }

    // --- Getters and Setters (Giữ nguyên như code bạn đã cung cấp) ---
    @PropertyName("Citizen Address")
    public String getCitizenAddress() {
        return citizenAddress;
    }

    @PropertyName("Citizen Address")
    public void setCitizenAddress(String citizenAddress) {
        this.citizenAddress = citizenAddress;
    }

    @PropertyName("Citizen ID")
    public String getCitizenID() {
        return citizenID;
    }

    @PropertyName("Citizen ID")
    public void setCitizenID(String citizenID) {
        this.citizenID = citizenID;
    }

    @PropertyName("Citizen Name")
    public String getCitizenName() {
        return citizenName;
    }

    @PropertyName("Citizen Name")
    public void setCitizenName(String citizenName) {
        this.citizenName = citizenName;
    }

    @PropertyName("Citizen Phone Number")
    public String getCitizenPhoneNumber() {
        return citizenPhoneNumber;
    }

    @PropertyName("Citizen Phone Number")
    public void setCitizenPhoneNumber(String citizenPhoneNumber) {
        this.citizenPhoneNumber = citizenPhoneNumber;
    }

    @PropertyName("Clinic ID")
    public String getClinicID() {
        return clinicID;
    }

    @PropertyName("Clinic ID")
    public void setClinicID(String clinicID) {
        this.clinicID = clinicID;
    }

    @PropertyName("Clinic Name")
    public String getClinicName() {
        return clinicName;
    }

    @PropertyName("Clinic Name")
    public void setClinicName(String clinicName) {
        this.clinicName = clinicName;
    }

    @PropertyName("Gender")
    public String getGender() {
        return gender;
    }

    @PropertyName("Gender")
    public void setGender(String gender) {
        this.gender = gender;
    }

    @PropertyName("Vaccine Name")
    public String getVaccineName() {
        return vaccineName;
    }

    @PropertyName("Vaccine Name")
    public void setVaccineName(String vaccineName) {
        this.vaccineName = vaccineName;
    }

    @PropertyName("Vaccination Date")
    public Map<String, Object> getVaccinationDate() {
        return vaccinationDate;
    }

    public void setVaccinationDate(Map<String, Object> vaccinationDate) {
        this.vaccinationDate = vaccinationDate;
    }

    @PropertyName("Vaccination Receipt ID")
    public String getVaccinationReceiptID() {
        return vaccinationReceiptID;
    }

    @PropertyName("Vaccination Receipt ID")
    public void setVaccinationReceiptID(String vaccinationReceiptID) {
        this.vaccinationReceiptID = vaccinationReceiptID;
    }

    @PropertyName("Vaccination Record Status")
    public String getVaccinationRecordStatus() {
        return vaccinationRecordStatus;
    }

    @PropertyName("Vaccination Record Status")
    public void setVaccinationRecordStatus(String vaccinationRecordStatus) {
        this.vaccinationRecordStatus = vaccinationRecordStatus;
    }

    @PropertyName("\ufeffVaccination Record ID")
    public String getVaccinationRecordID() {
        return vaccinationRecordID;
    }

    @PropertyName("\ufeffVaccination Record ID")
    public void setVaccinationRecordID(String vaccinationRecordID) {
        this.vaccinationRecordID = vaccinationRecordID;
    }
}