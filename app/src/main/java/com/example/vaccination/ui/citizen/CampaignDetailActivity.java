package com.example.vaccination.ui.citizen;

import androidx.appcompat.app.AppCompatActivity;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.preference.PreferenceManager;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;

import com.example.vaccination.R;
import com.google.firebase.Timestamp;

public class CampaignDetailActivity extends AppCompatActivity {

    private TextView tvName, tvType, tvDates, tvDescription;
    private Button btnViewClinics, btnBooking;
    private ImageView imgCampaign;

    private static final String PREF_NAME = "UserSession"; // trùng với file MainActivity
    private static final String ROLE_ADMIN = "Admin";
    private static final String ROLE_STAFF = "Staff";
    private static final String ROLE_CITIZEN = "Citizen";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_campaign_detail);
        setTitle("Campaign Details");

        // Liên kết view
        tvName = findViewById(R.id.tvName);
        tvType = findViewById(R.id.tvType);
        tvDates = findViewById(R.id.tvDates);
        tvDescription = findViewById(R.id.tvDescription);
        btnViewClinics = findViewById(R.id.btnViewClinics);
        imgCampaign = findViewById(R.id.imgCampaign);
        btnBooking = findViewById(R.id.btnBooking);

        // Lấy dữ liệu từ Intent
        Intent intent = getIntent();
        String campaignID = intent.getStringExtra("id");
        String name = intent.getStringExtra("name");
        String type = intent.getStringExtra("type");
        String desc = intent.getStringExtra("desc");
        String imageName = intent.getStringExtra("image");

        long startMillis = intent.getLongExtra("startMillis", 0);
        long endMillis = intent.getLongExtra("endMillis", 0);
        Timestamp start = new Timestamp(new java.util.Date(startMillis));
        Timestamp end = new Timestamp(new java.util.Date(endMillis));

        // Hiển thị thông tin
        tvName.setText(name);
        tvType.setText("Type: " + type);
        tvDates.setText("From " + formatTimestamp(start) + " to " + formatTimestamp(end));
        tvDescription.setText(desc);

        // Hiển thị ảnh
        if (imageName != null && !imageName.isEmpty()) {
            int resId = getResources().getIdentifier(imageName, "drawable", getPackageName());
            if (resId != 0) {
                imgCampaign.setImageResource(resId);
            } else {
                imgCampaign.setImageResource(R.drawable.campaign_24px);
            }
        } else {
            imgCampaign.setImageResource(R.drawable.campaign_24px);
        }

        // 🔹 Lấy Role từ SharedPreferences (được lưu trong MainActivity)
        SharedPreferences prefs = getSharedPreferences(PREF_NAME, MODE_PRIVATE);
        String userRole = prefs.getString("Role", "");

        // ✅ Ẩn nút "Book Now" nếu không phải Citizen
        if (!ROLE_CITIZEN.equalsIgnoreCase(userRole)) {
            btnBooking.setVisibility(View.GONE);
        } else {
            btnBooking.setVisibility(View.VISIBLE);
        }

        // Nút xem danh sách cơ sở tiêm
        btnViewClinics.setOnClickListener(v -> {
            Intent i = new Intent(this, ClinicListActivity.class);
            i.putExtra("vaccineName", type);
            i.putExtra("source", "campaign");
            startActivity(i);
        });

        // Nút "Book Now" (chỉ Citizen mới thấy)
        btnBooking.setOnClickListener(v -> handleBooking(campaignID, type));
    }

    private void handleBooking(String campaignID, String vaccineType) {
        Intent intent = new Intent(CampaignDetailActivity.this, BookingCitizen.class);
        intent.putExtra("campaignID", campaignID);
        intent.putExtra("vaccineType", vaccineType);
        startActivity(intent);
    }

    private String formatTimestamp(Timestamp timestamp) {
        if (timestamp == null) return "N/A";
        java.text.SimpleDateFormat sdf = new java.text.SimpleDateFormat("dd/MM/yyyy");
        return sdf.format(timestamp.toDate());
    }
}
