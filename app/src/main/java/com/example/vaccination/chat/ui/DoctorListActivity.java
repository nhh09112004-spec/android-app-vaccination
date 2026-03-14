package com.example.vaccination.chat.ui;
//nguyen huu hiep
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.ImageButton;
import android.widget.ProgressBar;
import android.widget.Toast;

import com.example.vaccination.chat.adapter.DoctorListAdapter;
import com.example.vaccination.chat.model.UserLite;
import com.example.vaccination.chat.utils.Constants;
import com.example.vaccination.chat.utils.PreferenceManager;
import com.example.vaccination.model.ClinicAccount;
import com.example.vaccination.R;

import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.util.ArrayList;
import java.util.List;

public class DoctorListActivity extends AppCompatActivity implements DoctorListAdapter.OnDoctorClickListener {

    private static final String TAG = "DoctorListActivity";
    private FirebaseFirestore db;
    private PreferenceManager preferenceManager;

    private RecyclerView recyclerView;
    private DoctorListAdapter adapter;
    private List<UserLite> doctorList;
    private ProgressBar progressBar;
    private ImageButton btnBack;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_doctor_list);

        db = FirebaseFirestore.getInstance();
        preferenceManager = new PreferenceManager(getApplicationContext());

        setupViews();
        loadDoctors();
    }

    private void setupViews() {
        recyclerView = findViewById(R.id.recycler_doctor_list);
        progressBar = findViewById(R.id.progress_bar_doctor_list);
        btnBack = findViewById(R.id.btn_back_doctor_list);

        doctorList = new ArrayList<>();
        adapter = new DoctorListAdapter(this, doctorList, this);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setAdapter(adapter);

        btnBack.setOnClickListener(v -> onBackPressed());
    }

    private void loadDoctors() {
        showLoading(true);

        db.collection(Constants.KEY_COLLECTION_CLINIC_ACCOUNT)
                .whereEqualTo("Account_Status", "Valid")

                .get()
                .addOnCompleteListener(task -> {
                    showLoading(false);
                    if (task.isSuccessful()) {
                        doctorList.clear();
                        for (QueryDocumentSnapshot doc : task.getResult()) {
                            ClinicAccount clinicAccount = doc.toObject(ClinicAccount.class);

                            UserLite doctor = new UserLite(
                                    clinicAccount.getAccountId(),
                                    clinicAccount.getFullName(),
                                    clinicAccount.getRole(),
                                    clinicAccount.getPosition()
                            );
                            doctorList.add(doctor);
                        }
                        adapter.notifyDataSetChanged();
                        if (doctorList.isEmpty()) {
                            Toast.makeText(this, "No doctors found in the system.", Toast.LENGTH_SHORT).show();
                        }
                    } else {
                        Log.e(TAG, "Lỗi khi tải danh sách bác sĩ: ", task.getException());
                        Toast.makeText(this, "Error loading doctor list.", Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void showLoading(boolean isLoading) {
        progressBar.setVisibility(isLoading ? View.VISIBLE : View.GONE);
        recyclerView.setVisibility(isLoading ? View.GONE : View.VISIBLE);
    }

    @Override
    public void onDoctorClick(UserLite doctor) {
        String currentUserId = preferenceManager.getCurrentUserId();
        if (currentUserId == null) {
            Toast.makeText(this, "Error: Please log in to chat.", Toast.LENGTH_SHORT).show();
            return;
        }

        Intent intent = new Intent(this, ChatDetailActivity.class);
        intent.putExtra("partnerId", doctor.getId());
        intent.putExtra("partnerName", doctor.getName() + " (" + doctor.getPosition() + ")");
        startActivity(intent);
        finish();
    }
}