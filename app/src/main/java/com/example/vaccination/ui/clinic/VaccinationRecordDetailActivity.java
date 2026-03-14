package com.example.vaccination.ui.clinic;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.pdf.PdfDocument;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment; // Vẫn cần import Environment
import android.util.Log;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;

import com.example.vaccination.R;
import com.example.vaccination.model.VaccinationRecord;
import com.google.firebase.Timestamp;

import java.io.File;
import java.io.FileOutputStream;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.Map;

/**
 * Màn hình hiển thị chi tiết hồ sơ tiêm chủng cho phòng khám.
 * Có chức năng xuất PDF.
 */
public class VaccinationRecordDetailActivity extends AppCompatActivity {

    private VaccinationRecord currentRecord;
    // Gỡ bỏ REQUEST_WRITE_PERMISSION nếu bạn loại bỏ hẳn phần xin quyền

    private static final SimpleDateFormat DISPLAY_DATE_FORMAT =
            new SimpleDateFormat("HH:mm:ss - dd/MM/yyyy", Locale.getDefault());

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_vaccination_record_detail);

        // Nhận dữ liệu từ Intent
        currentRecord = getIntent().getParcelableExtra("RECORD_DETAIL");

        if (currentRecord != null) {
            setupViews(currentRecord);
        } else {
            Toast.makeText(this, "No vaccination record found", Toast.LENGTH_LONG).show();
            finish();
        }
    }

    private void setupViews(VaccinationRecord record) {
        // Gán dữ liệu cơ bản
        ((TextView) findViewById(R.id.tv_detail_record_id))
                .setText(nonNull(record.getVaccinationRecordID()));
        // ... (Giữ nguyên các đoạn code setup View khác) ...
        ((TextView) findViewById(R.id.tv_detail_name))
                .setText(nonNull(record.getCitizenName()));
        ((TextView) findViewById(R.id.tv_detail_id))
                .setText(nonNull(record.getCitizenID()));
        ((TextView) findViewById(R.id.tv_detail_gender))
                .setText(nonNull(record.getGender()));
        ((TextView) findViewById(R.id.tv_detail_address))
                .setText(nonNull(record.getCitizenAddress()));
        ((TextView) findViewById(R.id.tv_detail_phone))
                .setText(nonNull(record.getCitizenPhoneNumber()));

        String clinic = (record.getClinicName() != null ? record.getClinicName() : "") +
                (record.getClinicID() != null ? " (" + record.getClinicID() + ")" : "");
        ((TextView) findViewById(R.id.tv_detail_clinic)).setText(clinic.isEmpty() ? "N/A" : clinic);

        ((TextView) findViewById(R.id.tv_detail_vaccine))
                .setText(nonNull(record.getVaccineName()));
        ((TextView) findViewById(R.id.tv_detail_status))
                .setText(nonNull(record.getVaccinationRecordStatus()));

        TextView tvDate = findViewById(R.id.tv_detail_date);
        tvDate.setText(getFormattedDate(record.getVaccinationDate()));

        Button btnExport = findViewById(R.id.btn_export_file);
        btnExport.setOnClickListener(v -> exportFile(record));
    }

    private String nonNull(String value) {
        return value != null && !value.isEmpty() ? value : "N/A";
    }

    private String getFormattedDate(Map<String, Object> dateMap) {
        if (dateMap == null) return "";
        try {
            if (dateMap.containsKey("seconds")) {
                long seconds = ((Number) dateMap.get("seconds")).longValue();
                Date date = new Date(seconds * 1000);
                return DISPLAY_DATE_FORMAT.format(date);
            }
        } catch (Exception e) {
            Log.e("RecordDetail", "Lỗi parse ngày", e);
        }
        return "";
    }




    private void exportFile(VaccinationRecord record) {
        final int PAGE_WIDTH = 595;
        final int PAGE_HEIGHT = 842;
        final int LEFT_MARGIN = 60;
        final int RIGHT_MARGIN = 535;
        final int LINE_SPACING = 28;

        try {
            String fileName = "VaccinationRecord_" + record.getVaccinationRecordID() + ".pdf";
            File downloadsDir = getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS);

            if (downloadsDir == null) {
                throw new Exception("Cannot access external storage directory.");
            }
            if (!downloadsDir.exists()) downloadsDir.mkdirs();

            File file = new File(downloadsDir, fileName);

            PdfDocument pdfDocument = new PdfDocument();
            Paint paint = new Paint();
            PdfDocument.PageInfo pageInfo = new PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 1).create();
            PdfDocument.Page page = pdfDocument.startPage(pageInfo);
            Canvas canvas = page.getCanvas();

            int y = 50;


            paint.setTextSize(10f);
            paint.setFakeBoldText(true);
            canvas.drawText("F4 Vaccination Management System", LEFT_MARGIN, y, paint);
            y += 15;
            paint.setFakeBoldText(false);
            canvas.drawText(nonNull(record.getClinicName()), LEFT_MARGIN, y, paint);
            y += 40;

            paint.setTextSize(20f);
            paint.setFakeBoldText(true);
            String title = "Personal Vaccination Record";
            float titleWidth = paint.measureText(title);
            float startX_Title = (PAGE_WIDTH - titleWidth) / 2;
            canvas.drawText(title, startX_Title, y, paint);
            y += 40;

            paint.setTextSize(12f);
            paint.setFakeBoldText(false);
            paint.setColor(Color.BLACK);

            // Dòng 1: Mã Hồ Sơ
            y = drawLabelValue(canvas, paint, y, LEFT_MARGIN, LINE_SPACING, "Record ID:", nonNull(record.getVaccinationRecordID()));

            // Dòng 2: Tên Công Dân
            y = drawLabelValue(canvas, paint, y, LEFT_MARGIN, LINE_SPACING, "Citizen Name:", nonNull(record.getCitizenName()));

            // Dòng 3: ID Công Dân
            y = drawLabelValue(canvas, paint, y, LEFT_MARGIN, LINE_SPACING, "ID/CIC:", nonNull(record.getCitizenID()));

            // Dòng 4: Giới Tính
            y = drawLabelValue(canvas, paint, y, LEFT_MARGIN, LINE_SPACING, "Gender:", nonNull(record.getGender()));

            // Dòng 5: SĐT
            y = drawLabelValue(canvas, paint, y, LEFT_MARGIN, LINE_SPACING, "Phone Number:", nonNull(record.getCitizenPhoneNumber()));

            // Dòng 6: Địa Chỉ
            y = drawLabelValue(canvas, paint, y, LEFT_MARGIN, LINE_SPACING, "Address:", nonNull(record.getCitizenAddress()));

            y += 2 * LINE_SPACING; // Thêm khoảng trắng lớn

            // Dòng 7: Tên Vaccine
            y = drawLabelValue(canvas, paint, y, LEFT_MARGIN, LINE_SPACING, "Vaccine Name:", nonNull(record.getVaccineName()));

            // Dòng 8: Cơ Sở Tiêm
            y = drawLabelValue(canvas, paint, y, LEFT_MARGIN, LINE_SPACING, "Vaccination Facility:", nonNull(record.getClinicName()) + " (" + nonNull(record.getClinicID()) + ")");

            // Dòng 9: Ngày Tiêm
            y = drawLabelValue(canvas, paint, y, LEFT_MARGIN, LINE_SPACING, "Injection Date and Time", getFormattedDate(record.getVaccinationDate()));

            // Dòng 10: Trạng Thái
            y = drawLabelValue(canvas, paint, y, LEFT_MARGIN, LINE_SPACING, "Record Status:", nonNull(record.getVaccinationRecordStatus()));


            y += 4 * LINE_SPACING;

            // Ngày/Tháng/Năm (Căn phải)
            paint.setTextSize(12f);
            String currentDate = DISPLAY_DATE_FORMAT.format(new Date());
            String dateLine = "..., Day " + currentDate.substring(11, 13) + " Month " + currentDate.substring(14, 16) + " Year " + currentDate.substring(17, 21);

            float dateLineWidth = paint.measureText(dateLine);
            float startX_Date = PAGE_WIDTH - RIGHT_MARGIN;

            canvas.drawText(dateLine, startX_Date, y, paint);
            y += LINE_SPACING;

            paint.setFakeBoldText(true);
            String signatureTitle = "Record Creator";
            float signatureWidth = paint.measureText(signatureTitle);
            float startX_Signature = PAGE_WIDTH - RIGHT_MARGIN - (dateLineWidth - signatureWidth) / 2;

            canvas.drawText(signatureTitle, startX_Date, y, paint);

            pdfDocument.finishPage(page);

            // 3️⃣ Ghi file
            FileOutputStream fos = new FileOutputStream(file);
            pdfDocument.writeTo(fos);
            pdfDocument.close();
            fos.close();

            Toast.makeText(this, "File exported successfully: " + fileName + "\nPath: " + file.getAbsolutePath(), Toast.LENGTH_LONG).show();

            // 4️⃣ Mở file PDF
            Uri uri = FileProvider.getUriForFile(
                    this,
                    getApplicationContext().getPackageName() + ".provider",
                    file
            );
            Intent openIntent = new Intent(Intent.ACTION_VIEW);
            openIntent.setDataAndType(uri, "application/pdf");
            openIntent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(Intent.createChooser(openIntent, "Open PDF file with..."));

        } catch (Exception e) {
            Log.e("PDF_EXPORT", "Lỗi xuất file", e);
            Toast.makeText(this, "File export error:" + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    private int drawLabelValue(Canvas canvas, Paint paint, int y, int leftMargin, int lineSpacing, String label, String value) {
        float labelWidth = paint.measureText(label);

        paint.setFakeBoldText(true);
        canvas.drawText(label, leftMargin, y, paint);

        paint.setFakeBoldText(false);

        canvas.drawText(value, leftMargin + labelWidth + 10, y, paint);

        return y + lineSpacing;
    }
}