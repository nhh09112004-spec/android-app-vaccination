package com.example.vaccination.model;

import com.google.firebase.firestore.PropertyName;

public class Vaccine {

    @PropertyName("Vaccine ID")
    private String vaccineId;

    @PropertyName("Vaccine Name")
    private String vaccineName;

    @PropertyName("Manufacturer")
    private String manufacturer;

    @PropertyName("Production date")
    private String productionDate;

    @PropertyName("Expiry date")
    private String expiryDate;

    @PropertyName("Price")
    private long price;



    @PropertyName("imageUrl")
    private String imageUrl;

    @PropertyName("description")
    private String description;


    @PropertyName("Total Doses")
    private String totalDoses;


    public Vaccine() {}


    public Vaccine(String vaccineId, String vaccineName) {
        this.vaccineId = vaccineId;
        this.vaccineName = vaccineName;
    }


    public Vaccine(String vaccineId, String vaccineName, String manufacturer, String productionDate, String expiryDate, long price, String totalDoses) {
        this.vaccineId = vaccineId;
        this.vaccineName = vaccineName;
        this.manufacturer = manufacturer;
        this.productionDate = productionDate;
        this.expiryDate = expiryDate;
        this.price = price;
        this.totalDoses = totalDoses;
    }


    public String getVaccineId() {
        if (vaccineId != null && vaccineId.contains("\uFEFF")) {
            vaccineId = vaccineId.replace("\uFEFF", "");
        }
        return vaccineId;
    }

    public void setVaccineId(String vaccineId) {
        if (vaccineId != null && vaccineId.contains("\uFEFF")) {
            vaccineId = vaccineId.replace("\uFEFF", "");
        }
        this.vaccineId = vaccineId;
    }

    public String getVaccineName() { return vaccineName; }
    public void setVaccineName(String vaccineName) { this.vaccineName = vaccineName; }

    public String getManufacturer() { return manufacturer; }

    // 3. SỬA LỖI CÚ PHÁP: Setter phải là void và chỉ gán giá trị
    public void setManufacturer(String manufacturer) {
        this.manufacturer = manufacturer;
    }

    public String getProductionDate() { return productionDate; }
    public void setProductionDate(String productionDate) { this.productionDate = productionDate; }

    public String getExpiryDate() { return expiryDate; }
    public void setExpiryDate(String expiryDate) { this.expiryDate = expiryDate; }

    public long getPrice() { return price; }
    public void setPrice(long price) { this.price = price; }

    public String getTotalDoses() { return totalDoses; }
    public void setTotalDoses(String totalDoses) { this.totalDoses = totalDoses; }


    @Override
    public String toString() {
        return vaccineName != null ? vaccineName : "Không rõ tên vaccine";
    }

    @PropertyName("imageUrl")
    public String getImageUrl() {
        return imageUrl;
    }
    @PropertyName("imageUrl")
    public void setImageUrl(String imageUrl) {
        this.imageUrl = imageUrl;
    }
    @PropertyName("description")
    public String getDescription() {
        return description;
    }
    @PropertyName("description")
    public void setDescription(String description) {
        this.description = description;
    }
}