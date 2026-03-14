package com.example.vaccination.model;

import com.google.firebase.firestore.PropertyName;
import java.io.Serializable;

public class Clinic implements Serializable {

    @PropertyName("ClinicID")
    private String clinicID;

    @PropertyName("Clinic_Name")
    private String clinicName;

    @PropertyName("Clinic_Email")
    private String clinicEmail;

    @PropertyName("Address")
    private String address;

    @PropertyName("Phone_Number")
    private String phoneNumber;

    @PropertyName("latitude")
    private double latitude;

    @PropertyName("longitude")
    private double longitude;



    @PropertyName("image")
    private String image;

    public Clinic() {}


    public Clinic(String clinicID, String clinicName) {
        this.clinicID = clinicID;
        this.clinicName = clinicName;
    }

    public Clinic(String clinicID, String clinicName, String clinicEmail, String address,
                  String phoneNumber, double latitude, double longitude) {
        this.clinicID = clinicID;
        this.clinicName = clinicName;
        this.clinicEmail = clinicEmail;
        this.address = address;
        this.phoneNumber = phoneNumber;
        this.latitude = latitude;
        this.longitude = longitude;
    }



    @PropertyName("ClinicID")
    public String getClinicID() {
        return clinicID;
    }

    @PropertyName("ClinicID")
    public void setClinicID(String clinicID) {
        this.clinicID = clinicID;
    }

    @PropertyName("Clinic_Name")
    public String getClinicName() {
        return clinicName;
    }

    @PropertyName("Clinic_Name")
    public void setClinicName(String clinicName) {
        this.clinicName = clinicName;
    }

    @PropertyName("Clinic_Email")
    public String getClinicEmail() {
        return clinicEmail;
    }

    @PropertyName("Clinic_Email")
    public void setClinicEmail(String clinicEmail) {
        this.clinicEmail = clinicEmail;
    }

    @PropertyName("Address")
    public String getAddress() {
        return address;
    }

    @PropertyName("Address")
    public void setAddress(String address) {
        this.address = address;
    }

    @PropertyName("Phone_Number")
    public String getPhoneNumber() {
        return phoneNumber;
    }

    @PropertyName("Phone_Number")
    public void setPhoneNumber(String phoneNumber) {
        this.phoneNumber = phoneNumber;
    }

    @PropertyName("latitude")
    public double getLatitude() {
        return latitude;
    }

    @PropertyName("latitude")
    public void setLatitude(double latitude) {
        this.latitude = latitude;
    }

    @PropertyName("longitude")
    public double getLongitude() {
        return longitude;
    }

    @PropertyName("longitude")
    public void setLongitude(double longitude) {
        this.longitude = longitude;
    }

    @PropertyName("image")
    public String getImage() {
        return image;
    }
    @PropertyName("image")
    public void setImage(String image) {
        this.image = image;
    }

    // --- Debug tiện ích ---
    @Override

    public String toString() {
        // Trả về một chuỗi thân thiện, chỉ bao gồm các thông tin quan trọng
        // Có thể thêm emoji để đẹp mắt hơn
        return "🏥 " + this.clinicName + "\n"
                + "📍 " + this.address + "\n"
                + "📞 " + this.phoneNumber;
    }
}
