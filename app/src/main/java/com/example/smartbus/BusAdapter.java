package com.example.smartbus;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import java.util.List;

public class BusAdapter extends RecyclerView.Adapter<BusAdapter.BusViewHolder> {

    Context context;
    List<BusModel> busList;

    public BusAdapter(Context context, List<BusModel> busList) {
        this.context = context;
        this.busList = busList;
    }

    @NonNull
    @Override
    public BusViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_bus, parent, false);
        return new BusViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull BusViewHolder holder, int position) {
        BusModel bus = busList.get(position);
        holder.tvBusNo.setText("Bus Number: " + bus.getBusNo());
        holder.tvRoute.setText("Route: " + bus.getRoute());
        holder.tvCapacity.setText("Capacity: " + bus.getCapacity());
    }

    @Override
    public int getItemCount() {
        return busList.size();
    }

    public static class BusViewHolder extends RecyclerView.ViewHolder {

        TextView tvBusNo, tvRoute, tvCapacity;

        public BusViewHolder(@NonNull View itemView) {
            super(itemView);
            tvBusNo = itemView.findViewById(R.id.tvBusNo);
            tvRoute = itemView.findViewById(R.id.tvRoute);
            tvCapacity = itemView.findViewById(R.id.tvCapacity);
        }
    }
}
