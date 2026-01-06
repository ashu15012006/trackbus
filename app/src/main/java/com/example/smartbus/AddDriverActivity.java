package com.example.smartbus;

import android.os.Bundle;
import android.view.View;
import android.widget.*;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.database.*;

import java.util.ArrayList;

public class AddDriverActivity extends BaseActivity {

    Spinner spinnerBus;
    EditText etDriverName, etDriverId, etPassword;
    Button btnAddDriver;
    RecyclerView recyclerDriver;

    ArrayList<DriverModel> driverList;
    DriverListAdapter adapter;

    ArrayList<String> busList;
    ArrayAdapter<String> spinnerAdapter;

    DatabaseReference dbRef;
    String collegeId = GlobalData.adminUID.isEmpty() ? "kingstone_001" : GlobalData.adminUID;
    String selectedBus = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_driver);

        // 🔗 Find Views
        spinnerBus = findViewById(R.id.spinnerBus);
        etDriverName = findViewById(R.id.etDriverName);
        etDriverId = findViewById(R.id.etDriverId);
        etPassword = findViewById(R.id.etPassword);
        btnAddDriver = findViewById(R.id.btnAddDriver);
        recyclerDriver = findViewById(R.id.recyclerDriver);

        // 🎡 Setup Spinner
        busList = new ArrayList<>();

        spinnerAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, busList);
        spinnerAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerBus.setAdapter(spinnerAdapter);

        spinnerBus.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                selectedBus = busList.get(position);
            }
            public void onNothingSelected(AdapterView<?> parent) { selectedBus = ""; }
        });

        // 🚍 Load Bus List
        DatabaseReference busRef = FirebaseDatabase.getInstance().getReference()
                .child("Colleges")
                .child(collegeId)
                .child("Buses");

        busRef.addListenerForSingleValueEvent(new ValueEventListener() {
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                busList.clear();
                for (DataSnapshot ds : snapshot.getChildren()) {
                    BusModel bus = ds.getValue(BusModel.class);
                    if (bus != null) {
                        busList.add(bus.getBusNo());
                    }
                }
                spinnerAdapter.notifyDataSetChanged();
            }

            public void onCancelled(@NonNull DatabaseError error) {
                Toast.makeText(AddDriverActivity.this, "Failed to load buses", Toast.LENGTH_SHORT).show();
            }
        });

        // 🧾 Setup RecyclerView
        recyclerDriver.setLayoutManager(new LinearLayoutManager(this));
        driverList = new ArrayList<>();
        adapter = new DriverListAdapter(driverList);
        recyclerDriver.setAdapter(adapter);

        dbRef = FirebaseDatabase.getInstance().getReference()
                .child("Colleges")
                .child(collegeId)
                .child("Drivers");

        // 🔄 Load existing drivers
        dbRef.addValueEventListener(new ValueEventListener() {
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                driverList.clear();
                for (DataSnapshot ds : snapshot.getChildren()) {
                    DriverModel driver = ds.getValue(DriverModel.class);
                    if (driver != null) {
                        driverList.add(driver);
                    }
                }
                adapter.notifyDataSetChanged();
            }

            public void onCancelled(@NonNull DatabaseError error) {
                Toast.makeText(AddDriverActivity.this, "Failed to load drivers", Toast.LENGTH_SHORT).show();
            }
        });

        // ➕ Add Driver
        btnAddDriver.setOnClickListener(view -> {
            String name = etDriverName.getText().toString().trim();
            String id = etDriverId.getText().toString().trim();
            String password = etPassword.getText().toString().trim();

            if (name.isEmpty() || id.isEmpty() || password.isEmpty() || selectedBus.isEmpty()) {
                Toast.makeText(this, "Please fill all fields", Toast.LENGTH_SHORT).show();
                return;
            }

            DriverModel driver = new DriverModel(id, name, password, selectedBus);
            dbRef.child(id).setValue(driver).addOnSuccessListener(unused -> {
                Toast.makeText(this, "Driver added", Toast.LENGTH_SHORT).show();
                etDriverName.setText("");
                etDriverId.setText("");
                etPassword.setText("");
            }).addOnFailureListener(e -> {
                Toast.makeText(this, "Failed to add driver", Toast.LENGTH_SHORT).show();
            });
        });
    }
}
