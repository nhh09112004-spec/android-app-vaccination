package com.example.vaccination;

import androidx.appcompat.app.AppCompatActivity;

import android.os.Bundle;
import android.text.TextUtils;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.DocumentSnapshot;

// NOTE: Cần đảm bảo bạn đã tạo file layout (res/layout/activity_change_password.xml)
// với các ID tương ứng: etOldPassword, etNewPassword, etConfirmNewPassword, btnChangePassword.

public class ChangePasswordActivity extends AppCompatActivity {

    private static final String TAG = "ChangePasswordActivity";
    private static final String COLLECTION_NAME = "Citizen";

    // Key để nhận ID của người dùng hiện tại (documentId hoặc citizenId)
    public static final String EXTRA_DOCUMENT_ID = "user_document_id";

    private EditText etOldPassword;
    private EditText etNewPassword;
    private EditText etConfirmNewPassword;
    private Button btnChangePassword;

    private FirebaseFirestore db;
    private String userDocumentId;
    private String currentStoredPassword; // Biến lưu mật khẩu hiện tại (dùng để so sánh)

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_change_password);

        // Khởi tạo Firebase
        db = FirebaseFirestore.getInstance();

        // Lấy Document ID (DocumentId hoặc CitizenId)
        userDocumentId = getIntent().getStringExtra(EXTRA_DOCUMENT_ID);

        // Ánh xạ View
        etOldPassword = findViewById(R.id.etOldPassword);
        etNewPassword = findViewById(R.id.etNewPassword);
        etConfirmNewPassword = findViewById(R.id.etConfirmNewPassword);
        btnChangePassword = findViewById(R.id.btnChangePassword);

        btnChangePassword.setOnClickListener(v -> handleChangePassword());

        // Kiểm tra và lấy mật khẩu hiện tại
        if (TextUtils.isEmpty(userDocumentId)) {
            Toast.makeText(this, "❌ Lỗi: Không tìm thấy ID người dùng để cập nhật.", Toast.LENGTH_LONG).show();
            finish();
        } else {
            fetchCurrentPassword();
        }
    }

    //---------------------------------------------------------

    /**
     * Lấy mật khẩu hiện tại của người dùng từ Firestore để so sánh.
     */
    private void fetchCurrentPassword() {
        DocumentReference docRef = db.collection(COLLECTION_NAME).document(userDocumentId);

        docRef.get().addOnCompleteListener(task -> {
            if (task.isSuccessful()) {
                DocumentSnapshot document = task.getResult();
                if (document.exists()) {
                    // CẢNH BÁO BẢO MẬT: Mật khẩu được tải về dưới dạng Plain Text.
                    currentStoredPassword = document.getString("Password");

                    if (currentStoredPassword == null) {
                        // Cho phép người dùng tiếp tục mà không cần nhập mật khẩu cũ
                        currentStoredPassword = "";
                    }

                } else {
                    Toast.makeText(this, "❌ Lỗi: Không tìm thấy tài khoản người dùng trong Firestore.", Toast.LENGTH_LONG).show();
                    finish();
                }
            } else {
                Log.e(TAG, "Lỗi tải tài khoản: ", task.getException());
                Toast.makeText(this, "❌ Lỗi kết nối Firebase. Vui lòng thử lại.", Toast.LENGTH_LONG).show();
                finish();
            }
        });
    }

    //---------------------------------------------------------

    /**
     * Xử lý logic đổi mật khẩu: kiểm tra đầu vào và cập nhật Firestore (KHÔNG MÃ HÓA).
     */
    private void handleChangePassword() {
        final String oldPassword = etOldPassword.getText().toString().trim();
        final String newPassword = etNewPassword.getText().toString().trim();
        final String confirmPassword = etConfirmNewPassword.getText().toString().trim();

        // 1. Kiểm tra dữ liệu mật khẩu cũ đã được tải chưa
        if (currentStoredPassword == null) {
            Toast.makeText(this, "Vui lòng đợi hệ thống tải thông tin người dùng.", Toast.LENGTH_SHORT).show();
            return;
        }

        // 2. Kiểm tra trường trống
        if (TextUtils.isEmpty(newPassword) || TextUtils.isEmpty(confirmPassword) ||
                (currentStoredPassword.length() > 0 && TextUtils.isEmpty(oldPassword))) {

            Toast.makeText(this, "Vui lòng điền đầy đủ các trường cần thiết.", Toast.LENGTH_SHORT).show();
            return;
        }

        // 3. Kiểm tra mật khẩu cũ (Chỉ kiểm tra nếu có mật khẩu cũ được lưu)
        if (currentStoredPassword.length() > 0 && !oldPassword.equals(currentStoredPassword)) {
            Toast.makeText(this, "❌ Mật khẩu cũ không chính xác.", Toast.LENGTH_SHORT).show();
            return;
        }

        // 4. Kiểm tra mật khẩu mới và xác nhận
        if (!newPassword.equals(confirmPassword)) {
            Toast.makeText(this, "❌ Mật khẩu mới và xác nhận mật khẩu không khớp.", Toast.LENGTH_SHORT).show();
            return;
        }

        // 5. Kiểm tra độ dài mật khẩu mới (Ví dụ: tối thiểu 6 ký tự)
        if (newPassword.length() < 6) {
            Toast.makeText(this, "⚠️ Mật khẩu mới phải có ít nhất 6 ký tự.", Toast.LENGTH_SHORT).show();
            return;
        }

        // 6. Cập nhật mật khẩu trong Firestore
        DocumentReference docRef = db.collection(COLLECTION_NAME).document(userDocumentId);

        // **QUYẾT ĐỊNH CỦA BẠN:** Cập nhật trực tiếp mật khẩu mới (Plain Text)
        docRef.update("Password", newPassword)
                .addOnSuccessListener(aVoid -> {
                    // Cập nhật biến cục bộ sau khi thành công
                    currentStoredPassword = newPassword;

                    Toast.makeText(ChangePasswordActivity.this, "✅ Đổi mật khẩu thành công!", Toast.LENGTH_LONG).show();

                    // Xóa các trường sau khi đổi thành công
                    etOldPassword.setText("");
                    etNewPassword.setText("");
                    etConfirmNewPassword.setText("");

                    // Có thể đóng Activity: finish();
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(ChangePasswordActivity.this, "❌ Lỗi khi cập nhật Firestore: " + e.getMessage(), Toast.LENGTH_LONG).show();
                    Log.e(TAG, "Lỗi cập nhật mật khẩu", e);
                });
    }
}