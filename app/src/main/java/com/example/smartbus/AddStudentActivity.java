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

public class AddStudentActivity extends BaseActivity {

    Spinner spinnerBus;
    EditText etStudentName, etRollNo, etPassword;
    Button btnAddStudent;
    RecyclerView recyclerStudent;

    ArrayList<StudentModel> studentList;
    StudentAdapter adapter;

    ArrayList<String> busNames;
    ArrayAdapter<String> spinnerAdapter;

    DatabaseReference dbRef;
    String collegeId = GlobalData.adminUID.isEmpty() ? "kingstone_001" : GlobalData.adminUID;
    String selectedBus;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_student);

        spinnerBus = findViewById(R.id.spinnerBus);
        etStudentName = findViewById(R.id.etStudentName);
        etRollNo = findViewById(R.id.etRollNo);
        etPassword = findViewById(R.id.etPassword);
        btnAddStudent = findViewById(R.id.btnAddStudent);
        recyclerStudent = findViewById(R.id.recyclerStudent);

        // Spinner setup for buses
        busNames = new ArrayList<>();
        spinnerAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, busNames);
        spinnerAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerBus.setAdapter(spinnerAdapter);

        spinnerBus.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                selectedBus = busNames.get(position);
            }
            @Override
            public void onNothingSelected(AdapterView<?> parent) {
                selectedBus = "";
            }
        });

        // Firebase se buses load karo
        DatabaseReference busRef = FirebaseDatabase.getInstance().getReference()
                .child("Colleges")
                .child(collegeId)
                .child("Buses");

        busRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                busNames.clear();
                for (DataSnapshot ds : snapshot.getChildren()) {
                    BusModel bus = ds.getValue(BusModel.class);
                    if (bus != null) {
                        busNames.add(bus.getBusNo());
                    }
                }
                spinnerAdapter.notifyDataSetChanged();
            }
            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Toast.makeText(AddStudentActivity.this, "Failed to load buses", Toast.LENGTH_SHORT).show();
            }
        });

        // RecyclerView setup
        recyclerStudent.setLayoutManager(new LinearLayoutManager(this));
        studentList = new ArrayList<>();
        adapter = new StudentAdapter(studentList);
        recyclerStudent.setAdapter(adapter);

        // Firebase se students load karo
        dbRef = FirebaseDatabase.getInstance().getReference()
                .child("Colleges")
                .child(collegeId)
                .child("Students");

        dbRef.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                studentList.clear();
                for (DataSnapshot ds : snapshot.getChildren()) {
                    StudentModel s = ds.getValue(StudentModel.class);
                    if (s != null) {
                        studentList.add(s);
                    }
                }
                adapter.notifyDataSetChanged();
            }
            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Toast.makeText(AddStudentActivity.this, "Failed to load students", Toast.LENGTH_SHORT).show();
            }
        });

        // Add student button listener
        btnAddStudent.setOnClickListener(v -> {
            String name = etStudentName.getText().toString().trim();
            String roll = etRollNo.getText().toString().trim();
            String password = etPassword.getText().toString().trim();

            if (name.isEmpty() || roll.isEmpty() || password.isEmpty() || selectedBus.isEmpty()) {
                Toast.makeText(this, "Please fill all fields", Toast.LENGTH_SHORT).show();
                return;
            }

            // Check for duplicate roll number
            boolean duplicate = false;
            for (StudentModel s : studentList) {
                if (s.getRollNo() != null && s.getRollNo().equalsIgnoreCase(roll)) {
                    duplicate = true;
                    break;
                }
            }
            if (duplicate) {
                Toast.makeText(this, "Student with this roll number already exists!", Toast.LENGTH_SHORT).show();
                return;
            }

            // StudentModel object banayein
            StudentModel student = new StudentModel(roll, name, roll, password, selectedBus);

            // Firebase me add karo student
            dbRef.child(roll).setValue(student)
                    .addOnSuccessListener(unused -> {
                        Toast.makeText(this, "Student added successfully", Toast.LENGTH_SHORT).show();
                        etStudentName.setText("");
                        etRollNo.setText("");
                        etPassword.setText("");
                        // Firebase listener automatically list update karega
                    })
                    .addOnFailureListener(e -> {
                        Toast.makeText(this, "Failed to add student", Toast.LENGTH_SHORT).show();
                    });
        });
    }
}
