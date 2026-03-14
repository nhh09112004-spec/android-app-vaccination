package com.example.vaccination.model;

import com.google.firebase.Timestamp;
import com.google.firebase.firestore.PropertyName;
import java.io.Serializable;

public class VaccinationReceipt implements Serializable {

    @PropertyName("Vaccination Receipt ID")
    private String receiptId;

    @PropertyName("Citizen ID")
    private String citizenId;

    @PropertyName("Citizen Name")
    private String citizenName;

    @PropertyName("Citizen Phone Number")
    private String citizenPhone;

    @PropertyName("Citizen Address")
    private String citizenAddress;

    @PropertyName("Clinic ID")
    private String clinicId;

    @PropertyName("Clinic Name")
    private String clinicName;

    @PropertyName("Gender")
    private String gender;

    @PropertyName("Vaccine Inventory ID")
    private String vaccineInventoryId;

    @PropertyName("Vaccine Name")
    private String vaccineName;

    @PropertyName("Quantity")
    private int quantity;

    @PropertyName("price")
    private long price;

    @PropertyName("Payment Method")
    private String paymentMethod;

    @PropertyName("Payment Status")
    private String paymentStatus;

    @PropertyName("Vaccination Receipt Status")
    private String receiptStatus;

    @PropertyName("Order Date")
    private Timestamp orderDate;

    @PropertyName("Vaccination Receipt Detail ID")
    private String receiptDetailId;

    public VaccinationReceipt() {}

    @PropertyName("Vaccination Receipt ID")
    public String getReceiptId() { return receiptId; }
    @PropertyName("Vaccination Receipt ID")
    public void setReceiptId(String receiptId) { this.receiptId = receiptId; }

    @PropertyName("Citizen ID")
    public String getCitizenId() { return citizenId; }
    @PropertyName("Citizen ID")
    public void setCitizenId(String citizenId) { this.citizenId = citizenId; }

    @PropertyName("Citizen Name")
    public String getCitizenName() { return citizenName; }
    @PropertyName("Citizen Name")
    public void setCitizenName(String citizenName) { this.citizenName = citizenName; }

    @PropertyName("Citizen Phone Number")
    public String getCitizenPhone() { return citizenPhone; }
    @PropertyName("Citizen Phone Number")
    public void setCitizenPhone(String citizenPhone) { this.citizenPhone = citizenPhone; }

    @PropertyName("Citizen Address")
    public String getCitizenAddress() { return citizenAddress; }
    @PropertyName("Citizen Address")
    public void setCitizenAddress(String citizenAddress) { this.citizenAddress = citizenAddress; }

    @PropertyName("Clinic ID")
    public String getClinicId() { return clinicId; }
    @PropertyName("Clinic ID")
    public void setClinicId(String clinicId) { this.clinicId = clinicId; }

    @PropertyName("Clinic Name")
    public String getClinicName() { return clinicName; }
    @PropertyName("Clinic Name")
    public void setClinicName(String clinicName) { this.clinicName = clinicName; }

    @PropertyName("Gender")
    public String getGender() { return gender; }
    @PropertyName("Gender")
    public void setGender(String gender) { this.gender = gender; }

    @PropertyName("Vaccine Inventory ID")
    public String getVaccineInventoryId() { return vaccineInventoryId; }
    @PropertyName("Vaccine Inventory ID")
    public void setVaccineInventoryId(String vaccineInventoryId) { this.vaccineInventoryId = vaccineInventoryId; }

    @PropertyName("Vaccine Name")
    public String getVaccineName() { return vaccineName; }
    @PropertyName("Vaccine Name")
    public void setVaccineName(String vaccineName) { this.vaccineName = vaccineName; }

    @PropertyName("Quantity")
    public int getQuantity() { return quantity; }
    @PropertyName("Quantity")
    public void setQuantity(int quantity) { this.quantity = quantity; }

    @PropertyName("price")
    public long getPrice() { return price; }
    @PropertyName("price")
    public void setPrice(long price) { this.price = price; }

    @PropertyName("Payment Method")
    public String getPaymentMethod() { return paymentMethod; }
    @PropertyName("Payment Method")
    public void setPaymentMethod(String paymentMethod) { this.paymentMethod = paymentMethod; }

    @PropertyName("Payment Status")
    public String getPaymentStatus() { return paymentStatus; }
    @PropertyName("Payment Status")
    public void setPaymentStatus(String paymentStatus) { this.paymentStatus = paymentStatus; }

    @PropertyName("Vaccination Receipt Status")
    public String getReceiptStatus() { return receiptStatus; }
    @PropertyName("Vaccination Receipt Status")
    public void setReceiptStatus(String receiptStatus) { this.receiptStatus = receiptStatus; }

    @PropertyName("Order Date")
    public Timestamp getOrderDate() { return orderDate; }
    @PropertyName("Order Date")
    public void setOrderDate(Timestamp orderDate) { this.orderDate = orderDate; }

    @PropertyName("Vaccination Receipt Detail ID")
    public String getReceiptDetailId() { return receiptDetailId; }
    @PropertyName("Vaccination Receipt Detail ID")
    public void setReceiptDetailId(String receiptDetailId) { this.receiptDetailId = receiptDetailId; }
}