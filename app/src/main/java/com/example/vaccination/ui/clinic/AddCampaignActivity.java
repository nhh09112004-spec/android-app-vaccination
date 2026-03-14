package com.example.vaccination.ui.clinic;

import android.app.Activity;
import android.os.Bundle;
import android.text.TextUtils;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.example.vaccination.R;
import com.example.vaccination.model.Campaign;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;

public class AddCampaignActivity extends AppCompatActivity {

    private EditText edtName, edtType, edtDescription, edtImage, edtStartDate, edtEndDate;
    private Button btnSave;
    private FirebaseFirestore db;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_campaign);

        db = FirebaseFirestore.getInstance();

        edtName = findViewById(R.id.edtName);
        edtType = findViewById(R.id.edtType);
        edtDescription = findViewById(R.id.edtDescription);
        edtImage = findViewById(R.id.edtImage);
        edtStartDate = findViewById(R.id.edtStartDate);
        edtEndDate = findViewById(R.id.edtEndDate);
        btnSave = findViewById(R.id.btnSave);

        btnSave.setOnClickListener(v -> saveCampaign());
    }

    private void saveCampaign() {
        String name = edtName.getText().toString().trim();
        String type = edtType.getText().toString().trim();
        String desc = edtDescription.getText().toString().trim();
        String image = edtImage.getText().toString().trim();
        String startStr = edtStartDate.getText().toString().trim();
        String endStr = edtEndDate.getText().toString().trim();

        if (TextUtils.isEmpty(name) || TextUtils.isEmpty(type)
                || TextUtils.isEmpty(desc) || TextUtils.isEmpty(startStr)
                || TextUtils.isEmpty(endStr)) {
            Toast.makeText(this, "⚠️Please enter all the necessary information.", Toast.LENGTH_SHORT).show();
            return;
        }

        SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy");
        Date startDate, endDate;
        try {
            startDate = sdf.parse(startStr);
            endDate = sdf.parse(endStr);
        } catch (ParseException e) {
            Toast.makeText(this, "❌ Định dạng ngày không hợp lệ", Toast.LENGTH_SHORT).show();
            return;
        }

        db.collection("Campaign").get()
                .addOnSuccessListener(snapshot -> {
                    int max = 0;
                    for (DocumentSnapshot doc : snapshot.getDocuments()) {
                        String id = doc.getId(); // lấy ID document
                        if (id.startsWith("C")) {
                            try {
                                int num = Integer.parseInt(id.substring(1));
                                if (num > max) max = num;
                            } catch (Exception ignored) {}
                        }
                    }
                    String newId = "C" + String.format("%03d", max + 1);

                    Map<String, Object> data = new HashMap<>();
                    data.put("name", name);
                    data.put("type", type);
                    data.put("Description", desc);
                    data.put("image", image);
                    data.put("start_date", startDate);
                    data.put("end_date", endDate);

                    db.collection("Campaign").document(newId)
                            .set(data)
                            .addOnSuccessListener(aVoid -> {
                                Toast.makeText(this, "Campaign successfully added!", Toast.LENGTH_SHORT).show();
                                setResult(Activity.RESULT_OK);
                                finish();
                            })
                            .addOnFailureListener(e ->
                                    Toast.makeText(this, "❌ Lỗi khi thêm: " + e.getMessage(), Toast.LENGTH_SHORT).show());
                });

    }
}