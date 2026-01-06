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

public class ManageDataActivity extends BaseActivity {

    Spinner spinnerType;
    RecyclerView recyclerView;
    String selectedType = "";

    ArrayList<DriverModel> driverList;
    DriverManageAdapter driverAdapter;

    ArrayList<StudentModel> studentList;
    StudentManageAdapter studentAdapter;

    ArrayList<BusModel> busList;
    BusManageAdapter busAdapter;

    DatabaseReference dbRef;
    String collegeId = GlobalData.adminUID.isEmpty() ? "kingstone_001" : GlobalData.adminUID;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_manage_data);

        spinnerType = findViewById(R.id.spinnerType);
        recyclerView = findViewById(R.id.recyclerViewManage);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));

        // 🟦 Spinner Setup
        String[] types = {"Select", "Driver", "Student", "Bus"};
        ArrayAdapter<String> spinnerAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, types);
        spinnerAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerType.setAdapter(spinnerAdapter);

        spinnerType.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                selectedType = types[position];
                switch (selectedType) {
                    case "Driver":
                        loadDrivers();
                        break;
                    case "Student":
                        loadStudents();
                        break;
                    case "Bus":
                        loadBuses();
                        break;
                    default:
                        recyclerView.setAdapter(null);
                }
            }

            public void onNothingSelected(AdapterView<?> parent) {}
        });
    }

    private void loadDrivers() {
        dbRef = FirebaseDatabase.getInstance().getReference()
                .child("Colleges")
                .child(collegeId)
                .child("Drivers");

        driverList = new ArrayList<>();
        driverAdapter = new DriverManageAdapter(this, driverList);
        recyclerView.setAdapter(driverAdapter);

        dbRef.addValueEventListener(new ValueEventListener() {
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                driverList.clear();
                StringBuilder names = new StringBuilder();
                for (DataSnapshot ds : snapshot.getChildren()) {
                    // Try automatic mapping first
                    DriverModel d = ds.getValue(DriverModel.class);
                    
                    if (d != null) {
                        // Set the Firebase key separately for proper deletion
                        d.setFirebaseKey(ds.getKey());
                        driverList.add(d);
                        names.append(d.getName()).append(", ");
                    } else {
                        // If automatic mapping failed, try manual mapping with different field name possibilities
                        String name = "";
                        String driverId = "";
                        String password = "";
                        String assignedBus = "";
                        
                        for (DataSnapshot field : ds.getChildren()) {
                            String fieldName = field.getKey();
                            String fieldValue = field.getValue(String.class);
                            
                            // Handle different possible field names
                            if (fieldName.equals("name") || fieldName.equals("driverName") || fieldName.equals("driver_name")) {
                                name = fieldValue;
                            } else if (fieldName.equals("driverId") || fieldName.equals("id") || fieldName.equals("driver_id")) {
                                driverId = fieldValue;
                            } else if (fieldName.equals("password")) {
                                password = fieldValue;
                            } else if (fieldName.equals("assignedBus") || fieldName.equals("busNo") || fieldName.equals("bus_no") || fieldName.equals("assigned_bus")) {
                                assignedBus = fieldValue;
                            }
                        }
                        
                        // Create driver model with manually mapped data
                        d = new DriverModel(driverId, name, password, assignedBus);
                        d.setFirebaseKey(ds.getKey());
                        driverList.add(d);
                        names.append(name).append(", ");
                    }
                }
                driverAdapter.notifyDataSetChanged();
                android.util.Log.d("DEBUG", "Loaded driver names: " + names.toString());
                Toast.makeText(ManageDataActivity.this, "Drivers: " + names.toString(), Toast.LENGTH_LONG).show();
            }

            public void onCancelled(@NonNull DatabaseError error) {
                Toast.makeText(ManageDataActivity.this, "Failed to load drivers", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void loadStudents() {
        dbRef = FirebaseDatabase.getInstance().getReference()
                .child("Colleges")
                .child(collegeId)
                .child("Students");

        studentList = new ArrayList<>();
        studentAdapter = new StudentManageAdapter(this, studentList);
        recyclerView.setAdapter(studentAdapter);

        dbRef.addValueEventListener(new ValueEventListener() {
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                studentList.clear();
                for (DataSnapshot ds : snapshot.getChildren()) {
                    // Try automatic mapping first
                    StudentModel s = ds.getValue(StudentModel.class);
                    
                    if (s != null) {
                        // Set the Firebase key separately for proper deletion
                        s.setFirebaseKey(ds.getKey());
                        studentList.add(s);
                    } else {
                        // If automatic mapping failed, try manual mapping with different field name possibilities
                        String crn = "";
                        String name = "";
                        String rollNo = "";
                        String password = "";
                        String assignedBus = "";
                        
                        for (DataSnapshot field : ds.getChildren()) {
                            String fieldName = field.getKey();
                            String fieldValue = field.getValue(String.class);
                            
                            // Handle different possible field names
                            if (fieldName.equals("crn") || fieldName.equals("id")) {
                                crn = fieldValue;
                            } else if (fieldName.equals("name") || fieldName.equals("studentName")) {
                                name = fieldValue;
                            } else if (fieldName.equals("rollNo") || fieldName.equals("roll") || fieldName.equals("roll_no")) {
                                rollNo = fieldValue;
                            } else if (fieldName.equals("password")) {
                                password = fieldValue;
                            } else if (fieldName.equals("assignedBus") || fieldName.equals("busNo") || fieldName.equals("bus_no")) {
                                assignedBus = fieldValue;
                            }
                        }
                        
                        // Create student model with manually mapped data
                        s = new StudentModel(crn, name, rollNo, password, assignedBus);
                        s.setFirebaseKey(ds.getKey());
                        studentList.add(s);
                    }
                }
                studentAdapter.notifyDataSetChanged();
            }

            public void onCancelled(@NonNull DatabaseError error) {
                Toast.makeText(ManageDataActivity.this, "Failed to load students", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void loadBuses() {
        dbRef = FirebaseDatabase.getInstance().getReference()
                .child("Colleges")
                .child(collegeId)
                .child("Buses");

        busList = new ArrayList<>();
        busAdapter = new BusManageAdapter(this, busList);
        recyclerView.setAdapter(busAdapter);

        dbRef.addValueEventListener(new ValueEventListener() {
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                busList.clear();
                for (DataSnapshot ds : snapshot.getChildren()) {
                    BusModel b = ds.getValue(BusModel.class);
                    if (b != null) {
                        // Set the Firebase key as busId for proper deletion
                        b.setId(ds.getKey());
                        busList.add(b);
                    }
                }
                busAdapter.notifyDataSetChanged();
            }

            public void onCancelled(@NonNull DatabaseError error) {
                Toast.makeText(ManageDataActivity.this, "Failed to load buses", Toast.LENGTH_SHORT).show();
            }
        });
    }
}
