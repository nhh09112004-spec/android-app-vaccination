package com.example.vaccination.adapter;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.vaccination.R;
import com.example.vaccination.model.Vaccine;

import java.util.List;

public class VaccineAdapter extends ArrayAdapter<Vaccine> {

    private boolean isAdmin = false;
    private OnVaccineActionListener listener;

    public VaccineAdapter(@NonNull Context context, @NonNull List<Vaccine> vaccines) {
        super(context, 0, vaccines);
    }

    public VaccineAdapter(@NonNull Context context, @NonNull List<Vaccine> vaccines,
                          boolean isAdmin, OnVaccineActionListener listener) {
        super(context, 0, vaccines);
        this.isAdmin = isAdmin;
        this.listener = listener;
    }

    @NonNull
    @Override
    public View getView(int position, @Nullable View convertView, @NonNull ViewGroup parent) {
        if (convertView == null) {
            convertView = LayoutInflater.from(getContext()).inflate(R.layout.vaccine_item, parent, false);
        }

        Vaccine vaccine = getItem(position);

        TextView name = convertView.findViewById(R.id.vaccineName);
        TextView manufacturer = convertView.findViewById(R.id.vaccineManufacturer);
        ImageView icon = convertView.findViewById(R.id.vaccineIcon);

        if (vaccine != null) {
            name.setText("💉 " + vaccine.getVaccineName());
            manufacturer.setText("🏭 " + vaccine.getManufacturer());

            String imageName = vaccine.getImageUrl();
            if (imageName != null && !imageName.isEmpty()) {
                int resId = getContext().getResources().getIdentifier(
                        imageName, "drawable", getContext().getPackageName());
                icon.setImageResource(resId != 0 ? resId : R.drawable.syringe_24px);
            } else {
                icon.setImageResource(R.drawable.syringe_24px);
            }
        }

        // Nút Edit/Delete
        ImageView btnEdit = convertView.findViewById(R.id.btnEdit);
        ImageView btnDelete = convertView.findViewById(R.id.btnDelete);

        if (isAdmin && btnEdit != null && btnDelete != null) {
            btnEdit.setVisibility(View.VISIBLE);
            btnDelete.setVisibility(View.VISIBLE);

            btnEdit.setOnClickListener(v -> {
                if (listener != null) listener.onEdit(vaccine);
            });

            btnDelete.setOnClickListener(v -> {
                if (listener != null) listener.onDelete(vaccine);
            });
        } else {
            if (btnEdit != null) btnEdit.setVisibility(View.GONE);
            if (btnDelete != null) btnDelete.setVisibility(View.GONE);
        }

        return convertView;
    }
    public interface OnVaccineActionListener {
        void onEdit(Vaccine vaccine);
        void onDelete(Vaccine vaccine);
    }
}