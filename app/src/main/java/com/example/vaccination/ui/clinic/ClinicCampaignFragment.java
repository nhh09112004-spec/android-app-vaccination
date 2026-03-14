package com.example.vaccination.ui.clinic;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.*;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import com.example.vaccination.R;
import com.example.vaccination.model.Campaign;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import java.util.ArrayList;
import java.util.List;
import com.example.vaccination.ui.citizen.CampaignDetailActivity;

public class ClinicCampaignFragment extends Fragment {

    private ListView listCampaigns;
    private FirebaseFirestore db;
    private List<Campaign> campaignList;
    private ArrayAdapter<String> adapter;
    private FloatingActionButton fabAdd;

    private String role = "clinic"; // TODO: lấy role thực tế từ người dùng

    private ActivityResultLauncher<Intent> addEditLauncher;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // --- Đăng ký launcher trong onCreate ---
        addEditLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                result -> {
                    if (result.getResultCode() == Activity.RESULT_OK && isAdded()) {
                        // Reload danh sách khi quay về từ Add/Edit
                        loadCampaigns();
                    }
                });
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {

        View view = inflater.inflate(R.layout.activity_campaign_list, container, false);

        listCampaigns = view.findViewById(R.id.listCampaigns);
        fabAdd = view.findViewById(R.id.fabAddCampaign);

        // Hiển thị FAB chỉ khi là clinic
        if ("clinic".equals(role)) {
            fabAdd.setVisibility(View.VISIBLE);
            fabAdd.setOnClickListener(v -> {
                if (isAdded()) {
                    Intent intent = new Intent(requireContext(), AddCampaignActivity.class);
                    addEditLauncher.launch(intent);
                }
            });
        } else {
            fabAdd.setVisibility(View.GONE);
        }

        db = FirebaseFirestore.getInstance();
        campaignList = new ArrayList<>();
        adapter = new ArrayAdapter<>(requireContext(), android.R.layout.simple_list_item_1, new ArrayList<>());
        listCampaigns.setAdapter(adapter);

        loadCampaigns();

        listCampaigns.setOnItemClickListener((parent, v, position, id) -> {
            Campaign selected = campaignList.get(position);
            showOptionsDialog(selected);
        });

        return view;
    }

    private void loadCampaigns() {
        db.collection("Campaign").get()
                .addOnSuccessListener(snapshots -> {
                    if (!isAdded()) return;

                    campaignList.clear();
                    List<String> campaignNames = new ArrayList<>();
                    for (QueryDocumentSnapshot doc : snapshots) {
                        Campaign c = doc.toObject(Campaign.class);
                        c.setCampaignID(doc.getId());
                        campaignList.add(c);
                        campaignNames.add(c.getName());
                    }
                    adapter.clear();
                    adapter.addAll(campaignNames);
                    adapter.notifyDataSetChanged();
                })
                .addOnFailureListener(e -> {
                    if (isAdded()) {
                        Toast.makeText(requireContext(),
                                "❌ Error loading campaigns: " + e.getMessage(),
                                Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void showOptionsDialog(Campaign c) {
        String[] options = "clinic".equals(role)
                ? new String[]{"View details", "Edit", "Delete"}
                : new String[]{"View details"};

        new AlertDialog.Builder(requireContext())
                .setTitle("Campaign: " + c.getName())
                .setItems(options, (dialog, which) -> {
                    switch (which) {
                        case 0: // Xem chi tiết
                            Intent detailIntent = new Intent(requireContext(), CampaignDetailActivity.class);
                            detailIntent.putExtra("name", c.getName());
                            detailIntent.putExtra("type", c.getType());
                            detailIntent.putExtra("desc", c.getDescription());
                            detailIntent.putExtra("image", c.getImage());
                            if (c.getStartDate() != null)
                                detailIntent.putExtra("startMillis", c.getStartDate().toDate().getTime());
                            if (c.getEndDate() != null)
                                detailIntent.putExtra("endMillis", c.getEndDate().toDate().getTime());
                            startActivity(detailIntent);
                            break;

                        case 1: // Sửa
                            if (!"clinic".equals(role)) return;
                            Intent editIntent = new Intent(requireContext(), EditCampaignActivity.class);
                            editIntent.putExtra("campaignId", c.getCampaignID());
                            editIntent.putExtra("name", c.getName());
                            editIntent.putExtra("type", c.getType());
                            editIntent.putExtra("desc", c.getDescription());
                            editIntent.putExtra("image", c.getImage());
                            if (c.getStartDate() != null)
                                editIntent.putExtra("startMillis", c.getStartDate().toDate().getTime());
                            if (c.getEndDate() != null)
                                editIntent.putExtra("endMillis", c.getEndDate().toDate().getTime());
                            addEditLauncher.launch(editIntent);
                            break;

                        case 2: // Xóa
                            if (!"clinic".equals(role)) return;
                            new AlertDialog.Builder(requireContext())
                                    .setTitle("Confirm Deletion")
                                    .setMessage("Are you sure you want to delete the campaign? " + c.getName() + "\" ?")
                                    .setPositiveButton("Delete", (d, w) -> {
                                        db.collection("Campaign").document(c.getCampaignID())
                                                .delete()
                                                .addOnSuccessListener(aVoid -> {
                                                    if (isAdded()) {
                                                        Toast.makeText(requireContext(), "✅ Deleted successfully!", Toast.LENGTH_SHORT).show();
                                                        loadCampaigns();
                                                    }
                                                })
                                                .addOnFailureListener(e ->
                                                        Toast.makeText(requireContext(),
                                                                "❌ Lỗi khi xóa: " + e.getMessage(),
                                                                Toast.LENGTH_SHORT).show());
                                    })
                                    .setNegativeButton("Cancel", null)
                                    .show();
                            break;
                    }
                })
                .show();
    }
}
