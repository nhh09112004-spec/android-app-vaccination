package com.example.vaccination.ui.citizen;


import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.ListView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.vaccination.R;
import com.example.vaccination.model.Campaign;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.util.ArrayList;
import java.util.List;

public class CampaignFragment extends Fragment {

    private ListView listCampaigns;
    private FirebaseFirestore db;
    private List<Campaign> campaignList;
    private ArrayAdapter<Campaign> adapter;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.activity_campaign_list, container, false);

        listCampaigns = view.findViewById(R.id.listCampaigns);
        db = FirebaseFirestore.getInstance();
        campaignList = new ArrayList<>();

        adapter = new ArrayAdapter<>(requireContext(), android.R.layout.simple_list_item_1, campaignList);
        listCampaigns.setAdapter(adapter);

        loadCampaigns();

        listCampaigns.setOnItemClickListener((parent, v, position, id) -> {
            Campaign c = campaignList.get(position);
            Intent i = new Intent(requireContext(), CampaignDetailActivity.class);

            i.putExtra("name", c.getName());
            i.putExtra("type", c.getType());
            i.putExtra("desc", c.getDescription());
            i.putExtra("image", c.getImage());

            if (c.getStartDate() != null) {
                i.putExtra("startMillis", c.getStartDate().toDate().getTime());
            }
            if (c.getEndDate() != null) {
                i.putExtra("endMillis", c.getEndDate().toDate().getTime());
            }

            startActivity(i);
        });

        return view;
    }

    private void loadCampaigns() {
        db.collection("Campaign").get()
                .addOnSuccessListener(snapshots -> {
                    campaignList.clear();
                    for (QueryDocumentSnapshot doc : snapshots) {
                        Campaign c = doc.toObject(Campaign.class);
                        campaignList.add(c);
                    }
                    adapter.notifyDataSetChanged();
                })
                .addOnFailureListener(e ->
                        Toast.makeText(requireContext(),
                                "Error loading campaigns: " + e.getMessage(),
                                Toast.LENGTH_SHORT).show()
                );
    }
}
