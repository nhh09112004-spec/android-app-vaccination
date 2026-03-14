package com.example.vaccination.model;

import com.google.firebase.firestore.PropertyName;

public class VaccineInventory1 {

    // Sử dụng tên trường không có ký tự ẩn để ánh xạ tự động
    private String rawInventoryId;

    @PropertyName("Clinic ID")
    private String clinicId;

    @PropertyName("Vaccine ID")
    private String vaccineId;

    @PropertyName("VaccineName")
    private String vaccineName;

    @PropertyName("Manufacturer")
    private String manufacturer;

    // ✨ Thay đổi tất cả các trường số sang Long để tương thích với Firestore
    @PropertyName("Quantity")
    private Long quantity;

    @PropertyName("Remaining")
    private Long remaining;

    @PropertyName("Used")
    private Long used;

    @PropertyName("Wasted")
    private Long wasted;

    @PropertyName("Received date")
    private String receivedDate;

    @PropertyName("Expiry date")
    private String expiryDate;

    @PropertyName("Production date")
    private String productionDate;

    @PropertyName("Batch status")
    private String batchStatus;

    // Constructor mặc định cần thiết cho Firestore
    public VaccineInventory1() {}


    // --- GETTERS & SETTERS cho Vaccine Inventory ID (Xử lý ký tự ẩn) ---

    // Getter này trả về giá trị đã được ánh xạ vào rawInventoryId
    public String getVaccineInventoryId() {
        return rawInventoryId;
    }

    // Setter ĐẶC BIỆT sử dụng PropertyName có ký tự ẩn để đảm bảo ánh xạ
    @PropertyName("\ufeffVaccine Inventory ID")
    public void setVaccineInventoryId(String vaccineInventoryId) {
        this.rawInventoryId = vaccineInventoryId;
    }


    // --- GETTERS BÌNH THƯỜNG (Trả về int và kiểm tra null an toàn) ---

    // ✨ Sử dụng an toàn Long.intValue()
    @PropertyName("Quantity")
    public int getQuantity() { return quantity != null ? quantity.intValue() : 0; }

    // ✨ Sử dụng an toàn Long.intValue() - QUAN TRỌNG NHẤT
    @PropertyName("Remaining")
    public int getRemaining() { return remaining != null ? remaining.intValue() : 0; }

    @PropertyName("Used")
    public int getUsed() { return used != null ? used.intValue() : 0; }

    @PropertyName("Wasted")
    public int getWasted() { return wasted != null ? wasted.intValue() : 0; }


    // --- SETTERS BÌNH THƯỜNG (Chấp nhận Long) ---

    // Dù Quantity là hằng số, vẫn giữ setter nếu cần cho mục đích cục bộ
    @PropertyName("Quantity")
    public void setQuantity(Long quantity) { this.quantity = quantity; }

    @PropertyName("Remaining")
    public void setRemaining(Long remaining) { this.remaining = remaining; }

    @PropertyName("Used")
    public void setUsed(Long used) { this.used = used; }

    @PropertyName("Wasted")
    public void setWasted(Long wasted) { this.wasted = wasted; }


    // --- GETTERS & SETTERS cho các trường String (Giữ nguyên) ---

    @PropertyName("Clinic ID")
    public String getClinicId() { return clinicId; }
    @PropertyName("Clinic ID")
    public void setClinicId(String clinicId) { this.clinicId = clinicId; }

    @PropertyName("Vaccine ID")
    public String getVaccineId() { return vaccineId; }
    @PropertyName("Vaccine ID")
    public void setVaccineId(String vaccineId) { this.vaccineId = vaccineId; }

    @PropertyName("VaccineName")
    public String getVaccineName() { return vaccineName; }
    @PropertyName("VaccineName")
    public void setVaccineName(String vaccineName) { this.vaccineName = vaccineName; }

    @PropertyName("Manufacturer")
    public String getManufacturer() { return manufacturer; }
    @PropertyName("Manufacturer")
    public void setManufacturer(String manufacturer) { this.manufacturer = manufacturer; }

    @PropertyName("Received date")
    public String getReceivedDate() { return receivedDate; }
    @PropertyName("Received date")
    public void setReceivedDate(String receivedDate) { this.receivedDate = receivedDate; }

    @PropertyName("Expiry date")
    public String getExpiryDate() { return expiryDate; }
    @PropertyName("Expiry date")
    public void setExpiryDate(String expiryDate) { this.expiryDate = expiryDate; }

    @PropertyName("Production date")
    public String getProductionDate() { return productionDate; }
    @PropertyName("Production date")
    public void setProductionDate(String productionDate) { this.productionDate = productionDate; }

    @PropertyName("Batch status")
    public String getBatchStatus() { return batchStatus; }
    @PropertyName("Batch status")
    public void setBatchStatus(String batchStatus) { this.batchStatus = batchStatus; }


    // --- Logic bổ sung (Sử dụng getter an toàn) ---

    public String getReadableStatus() {
        if (getRemaining() <= 0) return "❌ Hết hàng";
        if (getRemaining() < 5) return "⚠ Sắp hết hàng";
        return batchStatus != null ? batchStatus : "Available";
    }
}