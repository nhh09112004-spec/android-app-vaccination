package com.example.vaccination.ui.admin;

import android.graphics.Color;
import android.os.Bundle;
import android.util.Log;

import androidx.appcompat.app.AppCompatActivity;

import com.example.vaccination.R;
import com.github.mikephil.charting.charts.PieChart;
import com.github.mikephil.charting.components.Description;
import com.github.mikephil.charting.components.Legend;
import com.github.mikephil.charting.data.PieData;
import com.github.mikephil.charting.data.PieDataSet;
import com.github.mikephil.charting.data.PieEntry;
import com.github.mikephil.charting.formatter.PercentFormatter;
import com.github.mikephil.charting.utils.ColorTemplate;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.Map;
import java.util.HashMap;

public class AnalyticsActivity extends AppCompatActivity {

    private FirebaseFirestore db;
    private PieChart pieChartVaccine, pieChartCancel, pieChartStock;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_analytics);

        db = FirebaseFirestore.getInstance();
        pieChartVaccine = findViewById(R.id.pieChartVaccine);
        pieChartCancel = findViewById(R.id.pieChartCancel);
        pieChartStock = findViewById(R.id.pieChartStock);

        loadVaccinationRate();
        loadCancelRate();
        loadInventoryByClinic();
    }

    // --- Hàm chung để cấu hình Chú thích (Legend) ---
    private void setupLegend(PieChart chart) {
        Legend l = chart.getLegend();
        l.setVerticalAlignment(Legend.LegendVerticalAlignment.BOTTOM);
        l.setHorizontalAlignment(Legend.LegendHorizontalAlignment.CENTER);
        l.setOrientation(Legend.LegendOrientation.HORIZONTAL);
        l.setDrawInside(false);
        l.setWordWrapEnabled(true);
        l.setXEntrySpace(7f);
        l.setYEntrySpace(0f);
        l.setYOffset(10f);
    }

    // --- Hàm cấu hình chung cho biểu đồ ---
    private void setupPieChartStyle(PieChart chart, String desc) {
        chart.setUsePercentValues(true);
        chart.setHoleRadius(55f);
        chart.setTransparentCircleRadius(58f);
        chart.setEntryLabelColor(Color.TRANSPARENT); // Ẩn nhãn bên trong lát
        chart.setEntryLabelTextSize(0f);

        Description d = new Description();
        d.setText(desc);
        chart.setDescription(d);

        setupLegend(chart);
    }

    // --- Biểu đồ 1: Tình trạng Lịch hẹn ---
    private void loadVaccinationRate() {
        db.collection("Appointment")
                .get()
                .addOnSuccessListener(query -> {
                    int injectedCount = 0;
                    int canceledCount = 0;
                    int pendingCount = 0;
                    int total = query.size();

                    if (total == 0) {
                        setupEmptyChart(pieChartVaccine, "No appointment data yet.");
                        return;
                    }

                    for (DocumentSnapshot doc : query) {
                        String status = doc.getString("status");
                        if ("Injected".equalsIgnoreCase(status) || "Completed".equalsIgnoreCase(status)) {
                            injectedCount++;
                        } else if ("Canceled".equalsIgnoreCase(status) || "Cancel".equalsIgnoreCase(status)) {
                            canceledCount++;
                        } else {
                            pendingCount++;
                        }
                    }

                    ArrayList<PieEntry> entries = new ArrayList<>();
                    if (injectedCount > 0)
                        entries.add(new PieEntry(injectedCount, "Injected"));
                    if (canceledCount > 0)
                        entries.add(new PieEntry(canceledCount, "Canceled"));
                    if (pendingCount > 0)
                        entries.add(new PieEntry(pendingCount, "Pending"));

                    PieDataSet dataSet = new PieDataSet(entries, "");
                    final int[] CUSTOM_COLORS = {
                            Color.parseColor("#4CAF50"),
                            Color.parseColor("#F44336"),
                            Color.parseColor("#FFC107")
                    };
                    dataSet.setColors(CUSTOM_COLORS);

                    // Hiển thị giá trị phần trăm trong lát
                    PieData data = new PieData(dataSet);
                    data.setValueFormatter(new PercentFormatter(pieChartVaccine));
                    data.setValueTextSize(12f);
                    data.setValueTextColor(Color.WHITE);

                    setupPieChartStyle(pieChartVaccine, "Overall Appointment Status");
                    pieChartVaccine.setData(data);
                    pieChartVaccine.invalidate();
                })
                .addOnFailureListener(e -> Log.e("ANALYTICS", "Lỗi tải trạng thái lịch hẹn", e));
    }

    // --- Biểu đồ 2: Tỷ lệ hủy lịch ---
    private void loadCancelRate() {
        db.collection("Appointment")
                .get()
                .addOnSuccessListener(query -> {
                    int cancelled = 0;
                    int total = query.size();

                    for (DocumentSnapshot doc : query) {
                        String status = doc.getString("status");
                        if ("Canceled".equalsIgnoreCase(status) || "Cancel".equalsIgnoreCase(status))
                            cancelled++;
                    }

                    float cancelRate = total == 0 ? 0 : (cancelled * 100f / total);
                    float activeRate = 100f - cancelRate;

                    ArrayList<PieEntry> entries = new ArrayList<>();
                    entries.add(new PieEntry(cancelRate, "Canceled"));
                    entries.add(new PieEntry(activeRate, "Active"));

                    PieDataSet dataSet = new PieDataSet(entries, "Cancellation Rate");
                    dataSet.setColors(ColorTemplate.COLORFUL_COLORS);

                    PieData data = new PieData(dataSet);
                    data.setValueFormatter(new PercentFormatter(pieChartCancel));
                    data.setValueTextSize(12f);
                    data.setValueTextColor(Color.WHITE);

                    setupPieChartStyle(pieChartCancel, "Cancel Rate vs Active");
                    pieChartCancel.setData(data);
                    pieChartCancel.invalidate();
                })
                .addOnFailureListener(e -> Log.e("ANALYTICS", "Lỗi tải tỷ lệ hủy", e));
    }

    // --- Biểu đồ 3: Tồn kho theo trung tâm ---
    private void loadInventoryByClinic() {
        db.collection("vaccine inventory")
                .get()
                .addOnSuccessListener(query -> {
                    Map<String, Integer> map = new HashMap<>();

                    for (DocumentSnapshot doc : query) {
                        String clinic = doc.getString("Clinic ID");
                        Long remaining = doc.getLong("Remaining");
                        int remain = remaining != null ? remaining.intValue() : 0;
                        map.put(clinic, map.getOrDefault(clinic, 0) + remain);
                    }

                    ArrayList<PieEntry> entries = new ArrayList<>();
                    for (String clinic : map.keySet()) {
                        entries.add(new PieEntry(map.get(clinic), clinic));
                    }

                    PieDataSet dataSet = new PieDataSet(entries, "Inventory by Clinic");
                    dataSet.setColors(ColorTemplate.VORDIPLOM_COLORS);

                    PieData data = new PieData(dataSet);
                    data.setValueTextSize(12f);
                    data.setValueTextColor(Color.WHITE);

                    setupPieChartStyle(pieChartStock, "Vaccine Inventory Distribution");
                    pieChartStock.setData(data);
                    pieChartStock.invalidate();
                })
                .addOnFailureListener(e -> Log.e("ANALYTICS", "Lỗi tải tồn kho", e));
    }

    private void setupEmptyChart(PieChart chart, String message) {
        chart.clear();
        chart.setNoDataText(message);
        chart.invalidate();
    }
}
