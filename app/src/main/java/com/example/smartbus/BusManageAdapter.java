package com.example.smartbus;

import android.app.AlertDialog;
import android.view.*;
import android.widget.*;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.database.*;

import java.util.List;

public class BusManageAdapter extends RecyclerView.Adapter<BusManageAdapter.ViewHolder> {

    private List<BusModel> list;

    public BusManageAdapter(ManageDataActivity manageDataActivity, List<BusModel> list) {
        this.list = list;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_manage_card, parent, false);
        return new ViewHolder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder h, int pos) {
        BusModel m = list.get(pos);
        h.tvLine1.setText("Bus No: " + m.getBusNo());
        h.tvLine2.setText("Route: " + m.getRoute());
        h.tvLine3.setText("Capacity: " + m.getCapacity());
        h.tvLine4.setVisibility(View.GONE);

        h.btnEdit.setOnClickListener(v -> showEditDialog(h.itemView, pos));
        h.btnDelete.setOnClickListener(v -> {
            new AlertDialog.Builder(v.getContext())
                    .setTitle("Delete Bus")
                    .setMessage("Are you sure you want to delete this bus?")
                    .setPositiveButton("Delete", (dialog, which) -> {
                        // Firebase delete
                        FirebaseDatabase.getInstance().getReference("Colleges")
                                .child(GlobalData.adminUID)
                                .child("Buses")
                                .child(m.getId())
                                .removeValue();
                        // Also delete Tracking node for this bus
                        FirebaseDatabase.getInstance().getReference("Colleges")
                                .child(GlobalData.adminUID)
                                .child("Tracking")
                                .child(m.getBusNo())
                                .removeValue();

                        // Remove from GlobalData
                        GlobalData.busModels.removeIf(b -> b.getBusNo().equals(m.getBusNo()));
                        GlobalData.busList.removeIf(b -> b.equals(m.getBusNo()));
                        list.remove(pos);
                        notifyItemRemoved(pos);
                        notifyItemRangeChanged(pos, list.size());

                        Toast.makeText(v.getContext(), "Bus deleted", Toast.LENGTH_SHORT).show();
                    })
                    .setNegativeButton("Cancel", null)
                    .show();
        });
    }

    private void showEditDialog(View contextView, int position) {
        BusModel model = list.get(position);
        View dialogView = LayoutInflater.from(contextView.getContext()).inflate(R.layout.dialog_edit_bus, null);

        EditText etBusNo = dialogView.findViewById(R.id.etEditBusNo);
        EditText etRoute = dialogView.findViewById(R.id.etEditRoute);
        EditText etCapacity = dialogView.findViewById(R.id.etEditCapacity);

        etBusNo.setText(model.getBusNo());
        etRoute.setText(model.getRoute());
        etCapacity.setText(String.valueOf(model.getCapacity()));

        new AlertDialog.Builder(contextView.getContext())
                .setTitle("Edit Bus")
                .setView(dialogView)
                .setPositiveButton("Update", (dialog, which) -> {
                    String newNo = etBusNo.getText().toString().trim();
                    String newRoute = etRoute.getText().toString().trim();
                    int newCap = Integer.parseInt(etCapacity.getText().toString().trim());

                    BusModel updated = new BusModel(model.getId(), newNo, newRoute, newCap, model.getStatus());

                    // Firebase update
                    FirebaseDatabase.getInstance().getReference("Colleges")
                            .child(GlobalData.adminUID)
                            .child("Buses")
                            .child(model.getId())
                            .setValue(updated);

                    // Update local lists
                    list.set(position, updated);
                    for (int i = 0; i < GlobalData.busModels.size(); i++) {
                        if (GlobalData.busModels.get(i).getId().equals(model.getId())) {
                            GlobalData.busModels.set(i, updated);
                            break;
                        }
                    }
                    GlobalData.busList.remove(model.getBusNo());
                    GlobalData.busList.add(newNo);

                    notifyItemChanged(position);
                    Toast.makeText(contextView.getContext(), "Updated", Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    @Override
    public int getItemCount() {
        return list.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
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
}
