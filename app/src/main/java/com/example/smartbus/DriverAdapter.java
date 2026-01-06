package com.example.smartbus;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

public class DriverAdapter extends RecyclerView.Adapter<DriverAdapter.DriverViewHolder> {

    private List<DriverModel> driverList;

    public DriverAdapter(List<DriverModel> driverList) {
        this.driverList = driverList;
    }

    @NonNull
    @Override
    public DriverViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_driver, parent, false);
        return new DriverViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull DriverViewHolder holder, int position) {
        DriverModel driver = driverList.get(position);

        holder.tvName.setText("Driver Name: " + driver.getDriverName());
        holder.tvBus.setText("Bus Number: " + driver.getBusNo());
        holder.tvDriverId.setText("Driver ID: " + driver.getDriverId());
        holder.tvPassword.setText("Password: ********");
    }

    @Override
    public int getItemCount() {
        return driverList.size();
    }

    public static class DriverViewHolder extends RecyclerView.ViewHolder {

        TextView tvName, tvBus, tvDriverId, tvPassword;

        public DriverViewHolder(@NonNull View itemView) {
            super(itemView);
            tvName = itemView.findViewById(R.id.tvName);
            tvBus = itemView.findViewById(R.id.tvBus);
            tvDriverId = itemView.findViewById(R.id.tvDriverId);
            tvPassword = itemView.findViewById(R.id.tvPassword);
        }
    }
}
