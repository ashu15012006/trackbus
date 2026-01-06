package com.example.smartbus;

import android.app.AlertDialog;
import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.*;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.database.FirebaseDatabase;

import java.util.List;

public class DriverManageAdapter extends RecyclerView.Adapter<DriverManageAdapter.ViewHolder> {

    private static String COLLEGE_ID = GlobalData.adminUID;

    private Context context;
    private List<DriverModel> list;

    public DriverManageAdapter(Context context, List<DriverModel> list) {
        this.context = context;
        this.list = list;
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvLine1, tvLine2, tvLine3, tvLine4;
        Button btnEdit, btnDelete;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvLine1 = itemView.findViewById(R.id.tvLine1);
            tvLine2 = itemView.findViewById(R.id.tvLine2);
            tvLine3 = itemView.findViewById(R.id.tvLine3);
            tvLine4 = itemView.findViewById(R.id.tvLine4);
            btnEdit = itemView.findViewById(R.id.btnEdit);
            btnDelete = itemView.findViewById(R.id.btnDelete);
        }
    }

    @NonNull
    @Override
    public DriverManageAdapter.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_manage_card, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull DriverManageAdapter.ViewHolder h, int position) {
        DriverModel m = list.get(position);

        h.tvLine1.setText("Name: " + m.getName());
        h.tvLine2.setText("ID: " + m.getDriverId());
        h.tvLine3.setText("Bus: " + m.getBusNo());
        h.tvLine4.setText("Password: " + m.getPassword());

        // Delete Button
        h.btnDelete.setOnClickListener(v -> {
            new AlertDialog.Builder(context)
                    .setTitle("Delete Driver")
                    .setMessage("Are you sure you want to delete this driver?")
                    .setPositiveButton("Yes", (dialog, which) -> {
                        FirebaseDatabase.getInstance().getReference()
                                .child("Colleges")
                                .child(COLLEGE_ID)
                                .child("Drivers")
                                .child(m.getFirebaseKey())
                                .removeValue()
                                .addOnSuccessListener(unused -> {
                                    list.remove(position);
                                    notifyItemRemoved(position);
                                    notifyItemRangeChanged(position, list.size());
                                    Toast.makeText(context, "Driver deleted", Toast.LENGTH_SHORT).show();
                                })
                                .addOnFailureListener(e -> {
                                    Toast.makeText(context, "Failed to delete driver", Toast.LENGTH_SHORT).show();
                                });
                    })
                    .setNegativeButton("No", null)
                    .show();
        });

        // Edit Button
        h.btnEdit.setOnClickListener(v -> {
            View dialogView = LayoutInflater.from(context).inflate(R.layout.dialog_edit_driver, null);
            EditText etName = dialogView.findViewById(R.id.etEditDriverName);
            EditText etId = dialogView.findViewById(R.id.etEditDriverId);
            EditText etPassword = dialogView.findViewById(R.id.etEditDriverPassword);
            EditText etBus = dialogView.findViewById(R.id.etEditDriverBus);

            etName.setText(m.getName());
            etId.setText(m.getDriverId());
            etPassword.setText(m.getPassword());
            etBus.setText(m.getBusNo());

            new AlertDialog.Builder(context)
                    .setTitle("Edit Driver")
                    .setView(dialogView)
                    .setPositiveButton("Update", (dialog, which) -> {
                        String newName = etName.getText().toString().trim();
                        String newId = etId.getText().toString().trim();
                        String newPassword = etPassword.getText().toString().trim();
                        String newBus = etBus.getText().toString().trim();

                        if (!newName.isEmpty() && !newId.isEmpty() && !newPassword.isEmpty() && !newBus.isEmpty()) {
                            // Agar driver ID change hua to purana delete karna hoga firebase se
                            if (!newId.equals(m.getDriverId())) {
                                FirebaseDatabase.getInstance().getReference()
                                        .child("Colleges")
                                        .child(COLLEGE_ID)
                                        .child("Drivers")
                                        .child(m.getFirebaseKey())
                                        .removeValue();
                            }

                            // Fix: Use correct order for DriverModel constructor
                            DriverModel updated = new DriverModel(newId, newName, newPassword, newBus);
                            updated.setFirebaseKey(newId); // Set the new Firebase key
                            android.util.Log.d("DEBUG", "Updating driver: id=" + newId + ", name=" + newName + ", password=" + newPassword + ", bus=" + newBus);
                            Toast.makeText(context, "Updating: " + newName + ", id: " + newId, Toast.LENGTH_SHORT).show();
                            FirebaseDatabase.getInstance().getReference()
                                    .child("Colleges")
                                    .child(COLLEGE_ID)
                                    .child("Drivers")
                                    .child(newId)
                                    .setValue(updated)
                                    .addOnSuccessListener(unused -> {
                                        list.set(position, updated);
                                        notifyItemChanged(position);
                                        Toast.makeText(context, "Driver updated", Toast.LENGTH_SHORT).show();
                                    })
                                    .addOnFailureListener(e -> {
                                        Toast.makeText(context, "Failed to update driver", Toast.LENGTH_SHORT).show();
                                    });
                        } else {
                            Toast.makeText(context, "Please fill all fields", Toast.LENGTH_SHORT).show();
                        }
                    })
                    .setNegativeButton("Cancel", null)
                    .show();
        });
    }

    @Override
    public int getItemCount() {
        return list.size();
    }
}
