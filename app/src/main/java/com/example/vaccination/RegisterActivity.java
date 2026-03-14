package com.example.vaccination;


import android.app.DatePickerDialog;
import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.util.Patterns;
import android.view.View;
import android.widget.*;
import androidx.appcompat.app.AppCompatActivity;
import com.example.vaccination.MainActivity;
import com.example.vaccination.R;
import com.example.vaccination.model.Citizen;
import com.google.firebase.firestore.FirebaseFirestore;
import java.util.Calendar;
import java.util.Date;
import java.util.UUID;

public class RegisterActivity extends AppCompatActivity {

    private static final String TAG = "RegisterActivity";
    private static final String COL_CITIZEN = "Citizen";

    // UI elements
    private EditText edtName, edtCitizenId, edtEmail, edtPassword, edtPhone, edtAddress;
    private TextView tvDateOfBirth;
    private RadioGroup rgGender;
    private Button btnRegister;
    private ProgressBar progressBar;
    private Date selectedDateOfBirth;

    private FirebaseFirestore db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);

        db = FirebaseFirestore.getInstance();
        setupViews();

        btnRegister.setOnClickListener(v -> attemptRegistration());
        tvDateOfBirth.setOnClickListener(v -> showDatePicker());

        // Thêm nút Quay lại nếu cần thiết
        // findViewById(R.id.btn_back).setOnClickListener(v -> finish());
    }

    private void setupViews() {
        // Giả định các ID cơ bản cho layout activity_register.xml
        edtName = findViewById(R.id.edt_reg_name);
        edtCitizenId = findViewById(R.id.edt_reg_citizen_id);
        edtEmail = findViewById(R.id.edt_reg_email);
        edtPassword = findViewById(R.id.edt_reg_password);
        edtPhone = findViewById(R.id.edt_reg_phone);
        edtAddress = findViewById(R.id.edt_reg_address);
        tvDateOfBirth = findViewById(R.id.tv_reg_dob);
        rgGender = findViewById(R.id.rg_reg_gender);
        btnRegister = findViewById(R.id.btn_register);
        progressBar = findViewById(R.id.progress_bar);
    }

    private void showDatePicker() {
        final Calendar c = Calendar.getInstance();
        // Mặc định lùi lại 18 năm để hợp lý cho người đăng ký tiêm chủng
        c.add(Calendar.YEAR, -18);
        int year = c.get(Calendar.YEAR);
        int month = c.get(Calendar.MONTH);
        int day = c.get(Calendar.DAY_OF_MONTH);

        DatePickerDialog datePickerDialog = new DatePickerDialog(this,
                (view, year1, monthOfYear, dayOfMonth) -> {
                    Calendar date = Calendar.getInstance();
                    date.set(year1, monthOfYear, dayOfMonth);
                    selectedDateOfBirth = date.getTime();
                    tvDateOfBirth.setText(dayOfMonth + "/" + (monthOfYear + 1) + "/" + year1);
                }, year, month, day);
        datePickerDialog.getDatePicker().setMaxDate(System.currentTimeMillis()); // Không cho chọn ngày trong tương lai
        datePickerDialog.show();
    }

    private void attemptRegistration() {
        String name = edtName.getText().toString().trim();
        String citizenId = edtCitizenId.getText().toString().trim();
        String email = edtEmail.getText().toString().trim();
        String password = edtPassword.getText().toString();
        String phone = edtPhone.getText().toString().trim();
        String address = edtAddress.getText().toString().trim();

        String gender = getSelectedGender();

        if (!validateForm(name, citizenId, email, password, phone, address, gender)) {
            return;
        }

        showLoading(true);

        // 1. Kiểm tra Email đã tồn tại chưa
        db.collection(COL_CITIZEN)
                .whereEqualTo("Email", email)
                .get()
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful() && !task.getResult().isEmpty()) {
                        showLoading(false);
                        Toast.makeText(RegisterActivity.this, "Email này đã được đăng ký.", Toast.LENGTH_LONG).show();
                    } else {
                        // 2. Email chưa tồn tại, tiến hành đăng ký
                        registerNewCitizen(name, citizenId, email, password, phone, address, gender);
                    }
                });
    }

    private boolean validateForm(String name, String citizenId, String email, String password, String phone, String address, String gender) {
        // Tên
        if (name.isEmpty()) {
            edtName.setError("Không được để trống");
            return false;
        }
        // Citizen ID
        if (citizenId.isEmpty() || citizenId.length() < 9) {
            edtCitizenId.setError("Vui lòng nhập CMND/CCCD hợp lệ (tối thiểu 9 số)");
            return false;
        }
        // Email
        if (email.isEmpty() || !Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            edtEmail.setError("Vui lòng nhập Email hợp lệ");
            return false;
        }
        // Password
        if (password.length() < 6) {
            edtPassword.setError("Mật khẩu phải từ 6 ký tự trở lên");
            return false;
        }
        // Số điện thoại
        if (phone.isEmpty() || !Patterns.PHONE.matcher(phone).matches()) {
            edtPhone.setError("Vui lòng nhập Số điện thoại hợp lệ");
            return false;
        }
        // Địa chỉ
        if (address.isEmpty()) {
            edtAddress.setError("Không được để trống Địa chỉ");
            return false;
        }
        // Ngày sinh
        if (selectedDateOfBirth == null) {
            Toast.makeText(this, "Vui lòng chọn Ngày sinh", Toast.LENGTH_LONG).show();
            return false;
        }
        // Giới tính
        if (gender == null) {
            Toast.makeText(this, "Vui lòng chọn Giới tính", Toast.LENGTH_LONG).show();
            return false;
        }
        return true;
    }

    private String getSelectedGender() {
        int selectedId = rgGender.getCheckedRadioButtonId();
        if (selectedId == -1) {
            return null;
        } else {
            RadioButton radioButton = findViewById(selectedId);
            return radioButton.getText().toString(); // Giả định text là "Nam" hoặc "Nữ"
        }
    }

    private void registerNewCitizen(String name, String citizenId, String email, String password, String phone, String address, String gender) {
        // Tạo một đối tượng Citizen mới
        Citizen newCitizen = new Citizen();

        // Sử dụng CitizenID làm ID document trong Firestore để dễ dàng tìm kiếm
        // hoặc sử dụng UUID nếu không muốn dùng CitizenID làm khóa
        String docId = citizenId;

        newCitizen.setName(name);
        newCitizen.setCitizenId(citizenId);
        newCitizen.setEmail(email);
        newCitizen.setPassword(password); // Trong thực tế, cần mã hóa (hashing)
        newCitizen.setPhoneNumber(phone);
        newCitizen.setAddress(address);
        newCitizen.setDateOfBirth(selectedDateOfBirth);
        newCitizen.setGender(gender);
        newCitizen.setRole("Citizen");
        newCitizen.setAccountStatus("Active"); // Mặc định là Active

        // Lưu đối tượng vào Firestore
        db.collection(COL_CITIZEN)
                .document(docId)
                .set(newCitizen)
                .addOnSuccessListener(aVoid -> {
                    showLoading(false);
                    Log.d(TAG, "Đăng ký thành công cho Citizen ID: " + citizenId);
                    Toast.makeText(RegisterActivity.this, "✅ Đăng ký thành công! Vui lòng Đăng nhập.", Toast.LENGTH_LONG).show();

                    // Chuyển về MainActivity (trang đăng nhập)
                    Intent intent = new Intent(RegisterActivity.this, MainActivity.class);
                    intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
                    startActivity(intent);
                    finish();
                })
                .addOnFailureListener(e -> {
                    showLoading(false);
                    Log.e(TAG, "Lỗi đăng ký Citizen", e);
                    Toast.makeText(RegisterActivity.this, "❌ Đăng ký thất bại: " + e.getMessage(), Toast.LENGTH_LONG).show();
                });
    }

    private void showLoading(boolean isLoading) {
        progressBar.setVisibility(isLoading ? View.VISIBLE : View.GONE);
        btnRegister.setEnabled(!isLoading);
    }
}

