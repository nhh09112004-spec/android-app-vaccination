package com.example.vaccination.ui.admin;


import android.os.Bundle;
import android.util.Log;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.vaccination.R;
import com.example.vaccination.model.Citizen;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.example.vaccination.adapter.CitizenAdapter;

import java.util.ArrayList;


public class UserManagementActivity extends AppCompatActivity {

    private RecyclerView recyclerView;
    private CitizenAdapter adapter;
    private ArrayList<Citizen> userList;
    private FirebaseFirestore db;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_user_management);

        recyclerView = findViewById(R.id.recyclerUserList);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        userList = new ArrayList<>();
        adapter = new CitizenAdapter(userList);
        recyclerView.setAdapter(adapter);

        db = FirebaseFirestore.getInstance();

        loadCitizens();
    }

    private void loadCitizens() {
        db.collection("Citizen")
                .get()
                .addOnSuccessListener(query -> {
                    userList.clear();
                    for (DocumentSnapshot doc : query) {
                        Citizen citizen = doc.toObject(Citizen.class);
                        if (citizen != null) {
                            citizen.setDocumentId(doc.getId());
                            citizen.setAccountStatus(doc.getString("Account_Status"));
                            userList.add(citizen);
                        }
                    }
                    adapter.notifyDataSetChanged();
                    Log.d("USER_MGMT", "✅ Loaded " + userList.size() + " users.");
                })
                .addOnFailureListener(e -> {
                    Log.e("USER_MGMT", "❌ Error loading users", e);
                    Toast.makeText(this, "Lỗi tải danh sách người dùng!", Toast.LENGTH_SHORT).show();
                });
    }
}

