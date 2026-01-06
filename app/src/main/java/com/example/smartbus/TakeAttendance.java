package com.example.smartbus;

import android.content.Intent;
import android.os.Bundle;
import android.app.DatePickerDialog;
import android.view.View;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

public class TakeAttendance extends BaseActivity {

    ImageButton back;
    TextView route;  //show bus number

    RecyclerView recycler_students;
    Button submitAttendance;
    String busId, date;
    List<AttendanceModel> attendanceModelList;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_take_attendance);

        back=findViewById(R.id.back);
        route=findViewById(R.id.route);
        submitAttendance=findViewById(R.id.submitAttendance);
        recycler_students=findViewById(R.id.recycler_students);

        back.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String driverId = getIntent().getStringExtra("driverId");
                if (driverId != null) {
                    DriverDashboard.launchDashboard(TakeAttendance.this, driverId);
                } else {
                    finish();
                }
            }
        });

        //route k data fetch krke aaega kon si bus assigned hai will do it later

        busId = getIntent().getStringExtra("busId");
        date = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(new Date());

        // Show the correct bus number at the top
        if (busId != null) {
            route.setText("Bus No: " + busId);
        } else {
            route.setText("Bus No: -");
        }

        submitAttendance.setOnClickListener(v -> {
            Map<String, String> attendanceMap = getAttendanceMapFromUI();
            GlobalData.db.child("Colleges")
                .child(GlobalData.adminUID)
                .child("Attendance")
                .child(busId)
                .child(date)
                .setValue(attendanceMap)
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        Toast.makeText(this, "Attendance submitted", Toast.LENGTH_SHORT).show();
                        finish();
                    } else {
                        Toast.makeText(this, "Failed to submit attendance", Toast.LENGTH_SHORT).show();
                    }
                });
        });

        //for date
        LinearLayout datePickerContainer = findViewById(R.id.datePickerContainer);
        TextView dateText = findViewById(R.id.date);

        Calendar calendar = Calendar.getInstance();

// Set current date initially
        SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault());
        dateText.setText("Date: " + sdf.format(calendar.getTime()));

        datePickerContainer.setOnClickListener(v -> {
            int year = calendar.get(Calendar.YEAR);
            int month = calendar.get(Calendar.MONTH);
            int day = calendar.get(Calendar.DAY_OF_MONTH);

            DatePickerDialog datePickerDialog = new DatePickerDialog(
                    TakeAttendance.this,
                    (view, year1, month1, dayOfMonth) -> {
                        calendar.set(Calendar.YEAR, year1);
                        calendar.set(Calendar.MONTH, month1);
                        calendar.set(Calendar.DAY_OF_MONTH, dayOfMonth);

                        String selectedDate = sdf.format(calendar.getTime());
                        dateText.setText("Date: " + selectedDate);
                    },
                    year, month, day
            );
            datePickerDialog.show();
        });

        // Initialize attendanceModelList and adapter at the top of onCreate
        attendanceModelList = new ArrayList<>();
        AttendanceAdapter adapter = new AttendanceAdapter(attendanceModelList);
        recycler_students.setLayoutManager(new LinearLayoutManager(this));
        recycler_students.setAdapter(adapter);

        // Fetch students from Firebase for this bus
        com.google.firebase.database.DatabaseReference studentsRef = com.google.firebase.database.FirebaseDatabase.getInstance()
                .getReference("Colleges")
                .child(GlobalData.adminUID)
                .child("Students");
        studentsRef.addListenerForSingleValueEvent(new com.google.firebase.database.ValueEventListener() {
            @Override
            public void onDataChange(@androidx.annotation.NonNull com.google.firebase.database.DataSnapshot snapshot) {
                attendanceModelList.clear();
                android.util.Log.d("DEBUG", "busId: " + busId);
                for (com.google.firebase.database.DataSnapshot ds : snapshot.getChildren()) {
                    StudentModel student = ds.getValue(StudentModel.class);
                    String assignedBus = null;
                    if (student != null) {
                        assignedBus = student.getAssignedBus();
                        // Try to get busNo if assignedBus is empty
                        if ((assignedBus == null || assignedBus.isEmpty()) && ds.child("busNo").exists()) {
                            assignedBus = ds.child("busNo").getValue(String.class);
                        }
                    }
                    android.util.Log.d("DEBUG", "Student: " + (student != null ? student.getName() : "null") + ", assignedBus: " + assignedBus);
                    if (student != null && busId != null && busId.equals(assignedBus)) {
                        attendanceModelList.add(new AttendanceModel(
                            student.getRollNo(),
                            student.getName(),
                            false
                        ));
                    }
                }
                android.util.Log.d("DEBUG", "attendanceModelList size: " + attendanceModelList.size());
                adapter.notifyDataSetChanged();
                if (attendanceModelList.size() == 0) {
                    Toast.makeText(TakeAttendance.this, "No students found for this bus.", Toast.LENGTH_LONG).show();
                }
            }
            @Override
            public void onCancelled(@androidx.annotation.NonNull com.google.firebase.database.DatabaseError error) {
                android.widget.Toast.makeText(TakeAttendance.this, "Failed to load students", android.widget.Toast.LENGTH_SHORT).show();
            }
        });
    }

    private Map<String, String> getAttendanceMapFromUI() {
        Map<String, String> map = new HashMap<>();
        for (AttendanceModel model : attendanceModelList) {
            map.put(model.getStudentId(), model.isPresent() ? "Present" : "Absent");
        }
        return map;
    }
}