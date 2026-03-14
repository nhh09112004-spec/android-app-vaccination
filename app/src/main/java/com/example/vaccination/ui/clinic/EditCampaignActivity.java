package com.example.vaccination.ui.clinic;

import android.app.Activity;
import android.app.DatePickerDialog;
import android.os.Bundle;
import android.widget.*;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.example.vaccination.R;
import com.google.firebase.Timestamp;
import com.google.firebase.firestore.FirebaseFirestore;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.HashMap;
import java.util.Map;

public class EditCampaignActivity extends AppCompatActivity {

    private EditText edtName, edtType, edtImage, edtDescription;
    private Button btnStartDate, btnEndDate, btnUpdate, btnCancel;
    private FirebaseFirestore db;

    private Calendar startCal = Calendar.getInstance();
    private Calendar endCal = Calendar.getInstance();

    private String campaignId;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_edit_campaign);

        edtName = findViewById(R.id.edtName);
        edtType = findViewById(R.id.edtType);
        edtImage = findViewById(R.id.edtImage);
        edtDescription = findViewById(R.id.edtDescription);
        btnStartDate = findViewById(R.id.btnStartDate);
        btnEndDate = findViewById(R.id.btnEndDate);
        btnUpdate = findViewById(R.id.btnUpdate);
        btnCancel = findViewById(R.id.btnCancel);

        db = FirebaseFirestore.getInstance();

        // Nhận dữ liệu từ CampaignFragment
        campaignId = getIntent().getStringExtra("campaignId");
        String name = getIntent().getStringExtra("name");
        String type = getIntent().getStringExtra("type");
        String image = getIntent().getStringExtra("image");
        String desc = getIntent().getStringExtra("desc");
        long startMillis = getIntent().getLongExtra("startMillis", 0);
        long endMillis = getIntent().getLongExtra("endMillis", 0);

        // Hiển thị dữ liệu sẵn
        edtName.setText(name);
        edtType.setText(type);
        edtImage.setText(image);
        edtDescription.setText(desc);

        SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy");
        if (startMillis > 0) {
            startCal.setTimeInMillis(startMillis);
            btnStartDate.setText("Start: " + sdf.format(startCal.getTime()));
        }
        if (endMillis > 0) {
            endCal.setTimeInMillis(endMillis);
            btnEndDate.setText("End: " + sdf.format(endCal.getTime()));
        }

        // Chọn ngày
        btnStartDate.setOnClickListener(v -> pickDate(true));
        btnEndDate.setOnClickListener(v -> pickDate(false));

        btnUpdate.setOnClickListener(v -> updateCampaign());
        btnCancel.setOnClickListener(v -> finish());
    }

    private void pickDate(boolean isStart) {
        final Calendar cal = isStart ? startCal : endCal;
        new DatePickerDialog(
                this,
                (view, year, month, dayOfMonth) -> {
                    cal.set(year, month, dayOfMonth);
                    String text = new SimpleDateFormat("dd/MM/yyyy").format(cal.getTime());
                    if (isStart) btnStartDate.setText("Start: " + text);
                    else btnEndDate.setText("End: " + text);
                },
                cal.get(Calendar.YEAR),
                cal.get(Calendar.MONTH),
                cal.get(Calendar.DAY_OF_MONTH)
        ).show();
    }

    private void updateCampaign() {
        String name = edtName.getText().toString().trim();
        String type = edtType.getText().toString().trim();
        String image = edtImage.getText().toString().trim();
        String desc = edtDescription.getText().toString().trim();

        if (name.isEmpty() || type.isEmpty() || desc.isEmpty()) {
            Toast.makeText(this, "Please fill all required fields", Toast.LENGTH_SHORT).show();
            return;
        }

        Map<String, Object> updatedData = new HashMap<>();
        updatedData.put("name", name);
        updatedData.put("type", type);
        updatedData.put("image", image);
        updatedData.put("Description", desc);
        updatedData.put("start_date", new Timestamp(startCal.getTime()));
        updatedData.put("end_date", new Timestamp(endCal.getTime()));

        db.collection("Campaign").document(campaignId)
                .update(updatedData)
                .addOnSuccessListener(aVoid -> {
                    Toast.makeText(this, "✅ Campaign updated successfully!", Toast.LENGTH_SHORT).show();
                    setResult(Activity.RESULT_OK);
                    finish();
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(this, "❌ Update failed: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }
}
