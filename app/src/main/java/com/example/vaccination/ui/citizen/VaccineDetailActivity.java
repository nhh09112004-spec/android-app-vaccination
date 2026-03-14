package com.example.vaccination.ui.citizen;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.vaccination.R;

public class VaccineDetailActivity extends AppCompatActivity {

    private static final String TAG = "VACCINE_DETAIL";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_vaccine_detail);

        try {
            Log.d(TAG, "✅ VaccineDetailActivity started");

            Intent i = getIntent();
            if (i == null) {
                Log.e(TAG, "❌ Intent is null!");
                return;
            }

            // 🧩 Lấy dữ liệu từ Intent
            String id = i.getStringExtra("VaccineID");
            String name = i.getStringExtra("VaccineName");
            String manufacturer = i.getStringExtra("Manufacturer");
            String productionDate = i.getStringExtra("ProductionDate");
            String expiryDate = i.getStringExtra("ExpiryDate");
            long price = i.getLongExtra("Price", -1);
            String description = i.getStringExtra("Description");
            String imageName = i.getStringExtra("ImageUrl");


            Log.d(TAG, "Intent data: VaccineID=" + id +
                    ", VaccineName=" + name +
                    ", Manufacturer=" + manufacturer +
                    ", ProductionDate=" + productionDate +
                    ", ExpiryDate=" + expiryDate +
                    ", Price=" + price +
                    ", Description=" + description +
                    ", ImageUrl=" + imageName);


            // 🧩 Ánh xạ view
            TextView txtName = findViewById(R.id.txtVaccineName);
            TextView txtManufacturer = findViewById(R.id.txtManufacturer);
            TextView txtProduction = findViewById(R.id.txtProductionDate);
            TextView txtExpiry = findViewById(R.id.txtExpiryDate);
            TextView txtPrice = findViewById(R.id.txtPrice);
            TextView txtDescription = findViewById(R.id.txtDescription);
            ImageView imgVaccine = findViewById(R.id.imgVaccine);
            Button btnViewClinics = findViewById(R.id.btnViewClinics);
            txtDescription.setMovementMethod(new android.text.method.ScrollingMovementMethod());


            // 🧩 Gán dữ liệu
            txtName.setText("💉 " + (name != null ? name : "Unknown"));
            txtManufacturer.setText("🏭 " + (manufacturer != null ? manufacturer : "Unknown"));
            txtProduction.setText("📦 Production Date: " + (productionDate != null ? productionDate : "N/A"));
            txtExpiry.setText("⏳ Expiry Date: " + (expiryDate != null ? expiryDate : "N/A"));
            txtPrice.setText("💰 Price: " + (price >= 0 ? price + " VND" : "N/A"));
            txtDescription.setText(description != null ? description : "No description available");

            // 🧩 Hiển thị ảnh từ drawable/images/
            if (imageName != null && !imageName.isEmpty()) {
                // Xử lý tên ảnh (bỏ phần mở rộng nếu có)
                String resourceName = imageName
                        .toLowerCase()
                        .replace(".png", "")
                        .replace(".jpg", "")
                        .replace(".jpeg", "");

                // ⚠️ Lưu ý: ảnh nằm trong "drawable/images"
                // → tên resource khi build vẫn là "images_tênảnh"
                int resId = getResources().getIdentifier(imageName.toLowerCase(), "drawable", getPackageName());


                if (resId != 0) {
                    imgVaccine.setImageResource(resId);
                    Log.d(TAG, "✅ Loaded image: " + resourceName);
                } else {
                    imgVaccine.setImageResource(R.drawable.syringe_24px);
                    Log.w(TAG, "⚠️ Image not found: " + resourceName);
                }
            } else {
                imgVaccine.setImageResource(R.drawable.syringe_24px);
                Log.w(TAG, "⚠️ No image name provided");
            }

            // 🧩 Nút xem danh sách clinic
            btnViewClinics.setOnClickListener(v -> {
                if (name != null && !name.isEmpty()) {
                    Intent intent = new Intent(VaccineDetailActivity.this, ClinicListActivity.class);
                    intent.putExtra("vaccineName", name);
                    intent.putExtra("source", "vaccine");
                    startActivity(intent);
                } else {
                    Toast.makeText(VaccineDetailActivity.this, "Vaccine name not available", Toast.LENGTH_SHORT).show();
                }
            });

        } catch (Exception e) {
            Log.e(TAG, "❌ Crash in VaccineDetailActivity: " + e.getMessage(), e);
        }
    }
}