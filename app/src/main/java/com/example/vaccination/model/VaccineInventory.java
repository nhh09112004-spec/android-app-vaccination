package com.example.vaccination.model;

import com.google.firebase.firestore.PropertyName;

public class VaccineInventory {

    // Khai báo biến thành viên cho trường "Remaining" và sửa tên mapping cho Inventory ID.

    @PropertyName("\ufeffVaccine Inventory ID")
    private String vaccineInventoryId;

    @PropertyName("Clinic ID")
    private String clinicId;

    @PropertyName("Vaccine ID")
    private String vaccineId;

    @PropertyName("VaccineName")
    private String vaccineName;

    @PropertyName("Manufacturer")
    private String manufacturer;

    @PropertyName("Quantity") // Số lượng ban đầu
    private int quantity;

    @PropertyName("Remaining")
    private int remaining;

    @PropertyName("Used")
    private int used;

    @PropertyName("Wasted")
    private int wasted;

    @PropertyName("Received date")
    private String receivedDate;

    @PropertyName("Expiry date")
    private String expiryDate;

    @PropertyName("Production date") // Thêm trường bị thiếu
    private String productionDate;

    @PropertyName("Batch status")
    private String batchStatus;

    // Constructor mặc định cần thiết cho Firestore
    public VaccineInventory() {}

    // --- GETTERS ---

    @PropertyName("\ufeffVaccine Inventory ID")
    public String getVaccineInventoryId() { return vaccineInventoryId; }

    @PropertyName("Clinic ID")
    public String getClinicId() { return clinicId; }

    @PropertyName("Vaccine ID")
    public String getVaccineId() { return vaccineId; }

    @PropertyName("VaccineName")
    public String getVaccineName() { return vaccineName; }

    @PropertyName("Manufacturer")
    public String getManufacturer() { return manufacturer; }

    @PropertyName("Quantity")
    public int getQuantity() { return quantity; }

    @PropertyName("Remaining")
    public int getRemaining() { return remaining; } // 🔥 Getter cho Remaining

    @PropertyName("Used")
    public int getUsed() { return used; }

    @PropertyName("Wasted")
    public int getWasted() { return wasted; }

    @PropertyName("Received date")
    public String getReceivedDate() { return receivedDate; }

    @PropertyName("Expiry date")
    public String getExpiryDate() { return expiryDate; }

    @PropertyName("Production date")
    public String getProductionDate() { return productionDate; }

    @PropertyName("Batch status")
    public String getBatchStatus() { return batchStatus; }

    // Phương thức tính toán tồn kho còn lại (Nếu trường Remaining không tồn tại trong DB, ta dùng cái này)
    // Tuy nhiên, vì DB của bạn đã có trường Remaining, ta ưu tiên sử dụng nó.
    public int calculateRemaining() {
        return quantity - used - wasted;
    }

    public String getReadableStatus() {
        // Sử dụng trường 'remaining' đã được ánh xạ/cập nhật
        if (remaining <= 0) return "❌ Hết hàng";
        if (remaining < 5) return "⚠ Sắp hết hàng";
        return batchStatus != null ? batchStatus : "Available";
    }

    // --- SETTERS ---

    @PropertyName("\ufeffVaccine Inventory ID")
    public void setVaccineInventoryId(String vaccineInventoryId) {
        this.vaccineInventoryId = vaccineInventoryId;
    }

    @PropertyName("Used")
    public void setUsed(int used) { this.used = used; }
    @PropertyName("Wasted")
    public void setWasted(int wasted) { this.wasted = wasted; }

    // Setter cho Remaining để cập nhật giá trị sau khi thao tác
    @PropertyName("Remaining")
    public void setRemaining(int remaining) { this.remaining = remaining; }

    // Dù Quantity là hằng số, vẫn giữ setter nếu cần cho mục đích cục bộ
    @PropertyName("Quantity")
    public void setQuantity(int quantity) { this.quantity = quantity; }

    // Thêm các setters khác cần thiết cho Firestore (toObject)
    @PropertyName("Clinic ID")
    public void setClinicId(String clinicId) { this.clinicId = clinicId; }
    @PropertyName("Vaccine ID")
    public void setVaccineId(String vaccineId) { this.vaccineId = vaccineId; }
    @PropertyName("VaccineName")
    public void setVaccineName(String vaccineName) { this.vaccineName = vaccineName; }
    @PropertyName("Manufacturer")
    public void setManufacturer(String manufacturer) { this.manufacturer = manufacturer; }
    @PropertyName("Received date")
    public void setReceivedDate(String receivedDate) { this.receivedDate = receivedDate; }
    @PropertyName("Expiry date")
    public void setExpiryDate(String expiryDate) { this.expiryDate = expiryDate; }
    @PropertyName("Production date")
    public void setProductionDate(String productionDate) { this.productionDate = productionDate; }
    @PropertyName("Batch status")
    public void setBatchStatus(String batchStatus) { this.batchStatus = batchStatus; }
}