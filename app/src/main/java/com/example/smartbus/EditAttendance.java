package com.example.smartbus;

import android.app.DatePickerDialog;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import java.text.SimpleDateFormat;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

import com.google.firebase.database.DatabaseReference;

public class EditAttendance extends BaseActivity {

    ImageButton back;
    TextView route;  //show bus number

    RecyclerView recycler_students;
    Button savechanges;
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_edit_attendance);
        back=findViewById(R.id.back);
        route=findViewById(R.id.route);
        savechanges=findViewById(R.id.savechanges);
        recycler_students=findViewById(R.id.recycler_students);

        back.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String driverId = getIntent().getStringExtra("driverId");
                if (driverId != null) {
                    DriverDashboard.launchDashboard(EditAttendance.this, driverId);
                } else {
                    finish();
                }
            }
        });

        // Get busId from intent (passed from DriverDashboard)
        String busId = getIntent().getStringExtra("busId");
        route.setText("Bus No: " + (busId != null ? busId : "-"));

        // Prepare attendance list and adapter
        List<AttendanceModel> attendanceList = new ArrayList<>();
        AttendanceAdapter adapter = new AttendanceAdapter(attendanceList);
        recycler_students.setLayoutManager(new androidx.recyclerview.widget.LinearLayoutManager(EditAttendance.this));
        recycler_students.setAdapter(adapter);
        recycler_students.setVisibility(View.GONE);
        savechanges.setVisibility(View.GONE);

        LinearLayout datePickerContainer = findViewById(R.id.datePickerContainer);
        TextView dateText = findViewById(R.id.date);
        Calendar calendar = Calendar.getInstance();
        datePickerContainer.setOnClickListener(v -> {
            int year = calendar.get(Calendar.YEAR);
            int month = calendar.get(Calendar.MONTH);
            int day = calendar.get(Calendar.DAY_OF_MONTH);

            SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault());
            DatePickerDialog datePickerDialog = new DatePickerDialog(
                    EditAttendance.this,
                    (view, year1, month1, dayOfMonth) -> {
                        calendar.set(Calendar.YEAR, year1);
                        calendar.set(Calendar.MONTH, month1);
                        calendar.set(Calendar.DAY_OF_MONTH, dayOfMonth);
                        String selectedDate = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(calendar.getTime());
                        dateText.setText("Date: " + sdf.format(calendar.getTime()));

                        // Debug logs
                        android.util.Log.d("DEBUG", "busId: " + busId + ", selectedDate: " + selectedDate);

                        // Fetch attendance for this bus and date
                        com.google.firebase.database.DatabaseReference attendanceRef = com.google.firebase.database.FirebaseDatabase.getInstance()
                                .getReference("Colleges")
                                .child(GlobalData.adminUID)
                                .child("Attendance")
                                .child(busId)
                                .child(selectedDate);
                        attendanceRef.addListenerForSingleValueEvent(new com.google.firebase.database.ValueEventListener() {
                            @Override
                            public void onDataChange(@androidx.annotation.NonNull com.google.firebase.database.DataSnapshot attendanceSnapshot) {
                                android.util.Log.d("DEBUG", "Attendance snapshot exists: " + attendanceSnapshot.exists());
                                for (com.google.firebase.database.DataSnapshot child : attendanceSnapshot.getChildren()) {
                                    android.util.Log.d("DEBUG", "Key: " + child.getKey() + ", Value: " + child.getValue(String.class));
                                }
                                if (!attendanceSnapshot.exists()) {
                                    recycler_students.setVisibility(View.GONE);
                                    savechanges.setVisibility(View.GONE);
                                    Toast.makeText(EditAttendance.this, "Attendance not taken for this date.", Toast.LENGTH_LONG).show();
                                    return;
                                }
                                // Attendance exists, fetch students for this bus
                                com.google.firebase.database.DatabaseReference studentsRef = com.google.firebase.database.FirebaseDatabase.getInstance()
                                        .getReference("Colleges")
                                        .child(GlobalData.adminUID)
                                        .child("Students");
                        studentsRef.addListenerForSingleValueEvent(new com.google.firebase.database.ValueEventListener() {
                            @Override
                            public void onDataChange(@androidx.annotation.NonNull com.google.firebase.database.DataSnapshot snapshot) {
                                attendanceList.clear();
                                for (com.google.firebase.database.DataSnapshot ds : snapshot.getChildren()) {
                                    StudentModel student = ds.getValue(StudentModel.class);
                                            android.util.Log.d("DEBUG", "Student: " + (student != null ? student.getName() : "null") + ", assignedBus: " + (student != null ? student.getAssignedBus() : "null"));
                                            if (student != null && busId != null && busId.equals(student.getAssignedBus())) {
                                                // Attendance status for this student
                                                String status = attendanceSnapshot.child(student.getRollNo()).getValue(String.class);
                                                boolean present = "Present".equalsIgnoreCase(status);
                                                attendanceList.add(new AttendanceModel(student.getRollNo(), student.getName(), present));
                                            }
                                        }
                                        android.util.Log.d("DEBUG", "attendanceList size: " + attendanceList.size());
                                        adapter.notifyDataSetChanged();
                                        recycler_students.setVisibility(View.VISIBLE);
                                savechanges.setVisibility(View.VISIBLE);
                                    }
                                    @Override
                                    public void onCancelled(@androidx.annotation.NonNull com.google.firebase.database.DatabaseError error) {
                                        android.widget.Toast.makeText(EditAttendance.this, "Failed to load students", android.widget.Toast.LENGTH_SHORT).show();
                                    }
                                });
                            }
                            @Override
                            public void onCancelled(@androidx.annotation.NonNull com.google.firebase.database.DatabaseError error) {
                                android.widget.Toast.makeText(EditAttendance.this, "Failed to load attendance", android.widget.Toast.LENGTH_SHORT).show();
                            }
                        });
                    },
                    year, month, day
            );
            datePickerDialog.show();
        });

        savechanges.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                // Get selected date from dateText
                String dateStr = dateText.getText().toString();
                // Extract date in yyyy-MM-dd format
                String selectedDate = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(calendar.getTime());
                if (busId == null || busId.isEmpty()) {
                    Toast.makeText(EditAttendance.this, "Bus ID missing", Toast.LENGTH_SHORT).show();
                    return;
                }
                if (attendanceList.isEmpty()) {
                    Toast.makeText(EditAttendance.this, "No students to save", Toast.LENGTH_SHORT).show();
                    return;
                }
                // Prepare map to save
                java.util.Map<String, String> attendanceMap = new java.util.HashMap<>();
                for (AttendanceModel model : attendanceList) {
                    attendanceMap.put(model.getStudentId(), model.isPresent() ? "Present" : "Absent");
                }
                com.google.firebase.database.DatabaseReference attendanceRef = com.google.firebase.database.FirebaseDatabase.getInstance()
                        .getReference("Colleges")
                        .child(GlobalData.adminUID)
                        .child("Attendance")
                        .child(busId)
                        .child(selectedDate);
                attendanceRef.setValue(attendanceMap)
                        .addOnCompleteListener(task -> {
                            if (task.isSuccessful()) {
                                Toast.makeText(EditAttendance.this, "Attendance updated successfully", Toast.LENGTH_SHORT).show();
                                finish();
                            } else {
                                Toast.makeText(EditAttendance.this, "Failed to update attendance", Toast.LENGTH_SHORT).show();
                            }
                        });
            }
        });
    }
}