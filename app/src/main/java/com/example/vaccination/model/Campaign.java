package com.example.vaccination.model;



import com.google.firebase.Timestamp;
import com.google.firebase.firestore.PropertyName;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class Campaign {

    private String CampaignID;
    private String name;
    private String type;
    private String Description;

    @PropertyName("start_date")
    private Timestamp startDate;

    @PropertyName("end_date")
    private Timestamp endDate;




    @PropertyName("image")
    private String image;

    // Bắt buộc phải có constructor rỗng để Firestore mapping được
    public Campaign() {}

    public Campaign(String campaignID, String name, String type, String description,
                    Timestamp startDate, Timestamp endDate) {
        this.CampaignID = campaignID;
        this.name = name;
        this.type = type;
        this.Description = description;
        this.startDate = startDate;
        this.endDate = endDate;
    }

    public String getCampaignID() { return CampaignID; }

    public void setCampaignID(String campaignID) {
        CampaignID = campaignID;
    }

    public void setName(String name) { this.name = name; }
    public String getName() { return name; }
    public String getType() { return type; }
    public String getDescription() { return Description; }

    @PropertyName("start_date")
    public Timestamp getStartDate() { return startDate; }

    @PropertyName("end_date")
    public Timestamp getEndDate() { return endDate; }

    // Format ngày hiển thị
    public String getFormattedStartDate() {
        return formatDate(startDate);
    }

    public String getFormattedEndDate() {
        return formatDate(endDate);
    }


    @PropertyName("image")
    public String getImage() {
        return image;
    }

    @PropertyName("image")
    public void setImage(String image) {
        this.image = image;
    }


    private String formatDate(Timestamp timestamp) {
        if (timestamp == null) return "N/A";
        Date date = timestamp.toDate();
        return new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(date);
    }

    @Override
    public String toString() {
        return name + " (" + getFormattedStartDate() + " - " + getFormattedEndDate() + ")";
    }
}