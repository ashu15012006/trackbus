package com.example.smartbus;

import android.os.Bundle;
import android.widget.*;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.database.*;

import java.util.ArrayList;

public class AddBusActivity extends BaseActivity {

    EditText etBusNo, etRoute, etCapacity;
    Button btnAddBus;
    RecyclerView recyclerBus;

    ArrayList<BusModel> busList;
    BusAdapter adapter;

    DatabaseReference busRef;

    // ✅ FIXED college ID
    String collegeId = GlobalData.adminUID.isEmpty() ? "kingstone_001" : GlobalData.adminUID;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_bus);

        // 🔎 Find Views
        etBusNo = findViewById(R.id.etBusNo);
        etRoute = findViewById(R.id.etRoute);
        etCapacity = findViewById(R.id.etCapacity);
        btnAddBus = findViewById(R.id.btnAddBus);
        recyclerBus = findViewById(R.id.recyclerBus);

        // 🗂️ Setup RecyclerView
        recyclerBus.setLayoutManager(new LinearLayoutManager(this));
        busList = new ArrayList<>();
        adapter = new BusAdapter(this, busList);
        recyclerBus.setAdapter(adapter);

        // 🔥 Firebase path
        busRef = FirebaseDatabase.getInstance().getReference()
                .child("Colleges")
                .child(collegeId)
                .child("Buses");

        // 📥 Fetch existing buses
        busRef.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                busList.clear();
                for (DataSnapshot ds : snapshot.getChildren()) {
                    BusModel bus = ds.getValue(BusModel.class);
                    if (bus != null) {
                        bus.setId(ds.getKey()); // ✅ Required for delete/edit
                        busList.add(bus);
                    }
                }
                adapter.notifyDataSetChanged();
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Toast.makeText(AddBusActivity.this, "Failed to load buses", Toast.LENGTH_SHORT).show();
            }
        });

        // ➕ Add Bus Button
        btnAddBus.setOnClickListener(v -> {
            String busNo = etBusNo.getText().toString().trim();
            String route = etRoute.getText().toString().trim();
            String capacityStr = etCapacity.getText().toString().trim();

            if (busNo.isEmpty() || route.isEmpty() || capacityStr.isEmpty()) {
                Toast.makeText(this, "Please fill all fields", Toast.LENGTH_SHORT).show();
                return;
            }

            // 🚫 Duplicate bus number check
            for (BusModel existingBus : busList) {
                if (existingBus.getBusNo().equalsIgnoreCase(busNo)) {
                    Toast.makeText(this, "Bus number already exists", Toast.LENGTH_SHORT).show();
                    return;
                }
            }

            int capacity;
            try {
                capacity = Integer.parseInt(capacityStr);
            } catch (NumberFormatException e) {
                Toast.makeText(this, "Invalid capacity", Toast.LENGTH_SHORT).show();
                return;
            }

            String busId = busRef.push().getKey();
            BusModel newBus = new BusModel(busId, busNo, route, capacity, "off");

            // 🔄 Push to Firebase
            busRef.child(busId).setValue(newBus).addOnCompleteListener(task -> {
                if (task.isSuccessful()) {
                    Toast.makeText(this, "Bus added successfully", Toast.LENGTH_SHORT).show();
                    etBusNo.setText("");
                    etRoute.setText("");
                    etCapacity.setText("");
                } else {
                    Toast.makeText(this, "Failed to add bus", Toast.LENGTH_SHORT).show();
                }
            });
        });
    }
}
