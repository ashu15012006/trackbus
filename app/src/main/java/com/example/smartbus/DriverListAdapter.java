package com.example.smartbus;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import java.util.List;

public class DriverListAdapter extends RecyclerView.Adapter<DriverListAdapter.ViewHolder> {
    private List<DriverModel> list;

    public DriverListAdapter(List<DriverModel> list) {
        this.list = list;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_driver_list, parent, false);
        return new ViewHolder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        DriverModel d = list.get(position);
        holder.tvName.setText("Name: " + d.getName());
        holder.tvId.setText("ID: " + d.getDriverId());
        holder.tvBus.setText("Bus: " + d.getBusNo());
        holder.tvPassword.setText("Password: " + d.getPassword());
    }

    @Override
    public int getItemCount() {
        return list.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvName, tvId, tvBus, tvPassword;
        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvName = itemView.findViewById(R.id.tvName);
            tvId = itemView.findViewById(R.id.tvId);
            tvBus = itemView.findViewById(R.id.tvBus);
            tvPassword = itemView.findViewById(R.id.tvPassword);
        }
    }
} 