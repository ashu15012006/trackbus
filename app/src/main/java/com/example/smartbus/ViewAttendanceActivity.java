package com.example.smartbus;

import android.app.DatePickerDialog;
import android.os.Bundle;
import android.view.View;
import android.widget.*;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.database.*;

import java.util.*;

public class ViewAttendanceActivity extends BaseActivity {

    Spinner spinnerBus;
    EditText etDate;
    Button btnViewAttendance;
    TextView tvResult;
    RecyclerView recyclerAttendance;

    ArrayList<AttendanceModel> attendanceList;
    AttendanceAdapter adapter;

    ArrayList<String> busNames;
    ArrayAdapter<String> spinnerAdapter;

    String selectedBus = "";
    String selectedDate = "";

    // Loader components
    RelativeLayout loaderOverlay;
    TextView tvLoaderText;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_view_attendance);

        spinnerBus = findViewById(R.id.spinnerBus);
        etDate = findViewById(R.id.etDate);
        btnViewAttendance = findViewById(R.id.btnViewAttendance);
        recyclerAttendance = findViewById(R.id.recyclerAttendance);
        tvResult = findViewById(R.id.tvResult);

        // Initialize loader
        loaderOverlay = findViewById(R.id.loaderOverlay);
        tvLoaderText = findViewById(R.id.tvLoaderText);

        attendanceList = new ArrayList<>();
        adapter = new AttendanceAdapter(attendanceList, false);
        recyclerAttendance.setLayoutManager(new LinearLayoutManager(this));
        recyclerAttendance.setAdapter(adapter);

        busNames = new ArrayList<>();
        spinnerAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, busNames);
        spinnerAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerBus.setAdapter(spinnerAdapter);

        // 🗓 Date picker
        etDate.setOnClickListener(v -> {
            Calendar c = Calendar.getInstance();
            int y = c.get(Calendar.YEAR);
            int m = c.get(Calendar.MONTH);
            int d = c.get(Calendar.DAY_OF_MONTH);

            DatePickerDialog dp = new DatePickerDialog(this, (view, year, month, day) -> {
                Calendar cal = Calendar.getInstance();
                cal.set(year, month, day);
                java.text.SimpleDateFormat sdf = new java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault());
                selectedDate = sdf.format(cal.getTime());
                etDate.setText(selectedDate);
            }, y, m, d);
            dp.show();
        });

        // 🎓 If student is logged in
        if (GlobalData.loggedStudent != null) {
            selectedBus = GlobalData.loggedStudent.getBusNo();
            spinnerBus.setVisibility(View.GONE); // Hide spinner
        } else {
            // 🔥 Load Bus List (for admin)
            String collegeId = GlobalData.adminUID.isEmpty() ? "kingstone_001" : GlobalData.adminUID;
            DatabaseReference busRef = FirebaseDatabase.getInstance().getReference("Colleges")
                    .child(collegeId)
                    .child("Buses");

            busRef.addListenerForSingleValueEvent(new ValueEventListener() {
                @Override
                public void onDataChange(@NonNull DataSnapshot snapshot) {
                    busNames.clear();
                    System.out.println("Debug: Loading buses from college: " + collegeId);
                    System.out.println("Debug: Number of buses found: " + snapshot.getChildrenCount());
                    
                    for (DataSnapshot snap : snapshot.getChildren()) {
                        BusModel b = snap.getValue(BusModel.class);
                        if (b != null) {
                            busNames.add(b.getBusNo());
                            System.out.println("Debug: Added bus: " + b.getBusNo());
                        }
                    }
                    spinnerAdapter.notifyDataSetChanged();
                    System.out.println("Debug: Total buses loaded: " + busNames.size());
                }

                @Override
                public void onCancelled(@NonNull DatabaseError error) {
                    hideLoader();
                    System.out.println("Debug: Failed to load buses - " + error.getMessage());
                    Toast.makeText(ViewAttendanceActivity.this, "Failed to load buses", Toast.LENGTH_SHORT).show();
                }
            });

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
        }

        // 📥 View Attendance
        btnViewAttendance.setOnClickListener(v -> {
            if (selectedBus.isEmpty() || selectedDate.isEmpty()) {
                Toast.makeText(this, "Please select bus and date", Toast.LENGTH_SHORT).show();
                return;
            }

            // Show loader
            showLoader("Loading attendance data...");

            // Debug: Check college ID
            String collegeId = GlobalData.adminUID.isEmpty() ? "kingstone_001" : GlobalData.adminUID;
            System.out.println("Debug: Using college ID: " + collegeId);
            System.out.println("Debug: Selected Bus: " + selectedBus);
            System.out.println("Debug: Selected Date: " + selectedDate);

            // Check if selected date is in the future
            Calendar today = Calendar.getInstance();
            Calendar selectedCal = Calendar.getInstance();
            try {
                java.text.SimpleDateFormat sdf = new java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault());
                selectedCal.setTime(sdf.parse(selectedDate));
                
                // Reset time to compare only dates
                today.set(Calendar.HOUR_OF_DAY, 0);
                today.set(Calendar.MINUTE, 0);
                today.set(Calendar.SECOND, 0);
                today.set(Calendar.MILLISECOND, 0);
                selectedCal.set(Calendar.HOUR_OF_DAY, 0);
                selectedCal.set(Calendar.MINUTE, 0);
                selectedCal.set(Calendar.SECOND, 0);
                selectedCal.set(Calendar.MILLISECOND, 0);
                
                if (selectedCal.after(today)) {
                    // Future date selected
                    attendanceList.clear();
                    adapter.notifyDataSetChanged();
                    hideLoader();
                    tvResult.setText("⚠️ This date hasn't come yet.");
                    return;
                }
            } catch (Exception e) {
                hideLoader();
                Toast.makeText(this, "Invalid date format", Toast.LENGTH_SHORT).show();
                return;
            }

            attendanceList.clear();

            DatabaseReference studentsRef = FirebaseDatabase.getInstance().getReference("Colleges")
                    .child(collegeId)
                    .child("Students");
            studentsRef.addListenerForSingleValueEvent(new ValueEventListener() {
                @Override
                public void onDataChange(@NonNull DataSnapshot studentsSnapshot) {
                    Map<String, StudentModel> studentMap = new HashMap<>();
                    System.out.println("Debug: Loading students for bus: " + selectedBus);
                    
                    for (DataSnapshot ds : studentsSnapshot.getChildren()) {
                        StudentModel s = ds.getValue(StudentModel.class);
                        if (s != null) {
                            System.out.println("Debug: Student - Roll: " + s.getRollNo() + ", Bus: " + s.getBusNo() + ", Name: " + s.getName());
                            if (s.getBusNo().equals(selectedBus)) {
                                studentMap.put(s.getRollNo(), s);
                                System.out.println("Debug: Added student to map: " + s.getRollNo());
                            }
                        }
                    }
                    
                    System.out.println("Debug: Total students found for bus " + selectedBus + ": " + studentMap.size());

            DatabaseReference dateRef = FirebaseDatabase.getInstance().getReference("Colleges")
                    .child(collegeId)
                    .child("Attendance")
                    .child(selectedBus)
                    .child(selectedDate);

            dateRef.addListenerForSingleValueEvent(new ValueEventListener() {
                @Override
                public void onDataChange(@NonNull DataSnapshot snapshot) {
                    attendanceList.clear();
                    System.out.println("Debug: Checking attendance for date: " + selectedDate);
                    System.out.println("Debug: Attendance data exists: " + snapshot.exists());
                    System.out.println("Debug: Number of attendance records: " + snapshot.getChildrenCount());

                    if (GlobalData.loggedStudent != null) {
                        // Student view - show only their attendance
                        String roll = GlobalData.loggedStudent.getRoll();
                        String status = snapshot.child(roll).getValue(String.class);
                        StudentModel s = studentMap.get(roll);
                        String name = (s != null) ? s.getName() : "";
                        
                        System.out.println("Debug: Student roll: " + roll + ", Status: " + status);

                        if (status == null) {
                            attendanceList.clear();
                            adapter.notifyDataSetChanged();
                            tvResult.setText("");
                            Toast.makeText(ViewAttendanceActivity.this, "No attendance was taken on this date.", Toast.LENGTH_SHORT).show();
                            hideLoader();
                            return;
                        }
                        attendanceList.add(new AttendanceModel(roll, name, status));
                        tvResult.setText("✅ Your attendance on " + selectedDate + " : " + status);
                    } else {
                        // Admin view - show all students for the bus
                        boolean attendanceFound = false;
                        
                        for (DataSnapshot child : snapshot.getChildren()) {
                            String roll = child.getKey();
                            String status = child.getValue(String.class);
                            StudentModel s = studentMap.get(roll);
                            String name = (s != null) ? s.getName() : "";
                            
                            System.out.println("Debug: Attendance record - Roll: " + roll + ", Status: " + status);
                            
                            if (status != null) {
                                attendanceList.add(new AttendanceModel(roll, name, status));
                                attendanceFound = true;
                            }
                        }
                        
                        if (attendanceFound) {
                            tvResult.setText("✅ Attendance for Bus " + selectedBus + " on " + selectedDate);
                        } else {
                            attendanceList.clear();
                            adapter.notifyDataSetChanged();
                            tvResult.setText("");
                            Toast.makeText(ViewAttendanceActivity.this, "No attendance was taken on this date.", Toast.LENGTH_SHORT).show();
                            hideLoader();
                            return;
                        }
                    }
                    adapter.notifyDataSetChanged();
                    hideLoader();
                }
                        @Override
                        public void onCancelled(@NonNull DatabaseError error) {
                            hideLoader();
                            System.out.println("Debug: Failed to load attendance - " + error.getMessage());
                            Toast.makeText(ViewAttendanceActivity.this, "Error loading attendance", Toast.LENGTH_SHORT).show();
                        }
                    });
                }
                @Override
                public void onCancelled(@NonNull DatabaseError error) {
                    hideLoader();
                    System.out.println("Debug: Failed to load students - " + error.getMessage());
                    Toast.makeText(ViewAttendanceActivity.this, "Error loading students", Toast.LENGTH_SHORT).show();
                }
            });
        });
    }

    // Loader methods
    private void showLoader(String message) {
        if (tvLoaderText != null) {
            tvLoaderText.setText(message);
        }
        if (loaderOverlay != null) {
            loaderOverlay.setVisibility(View.VISIBLE);
        }
    }

    private void hideLoader() {
        if (loaderOverlay != null) {
            loaderOverlay.setVisibility(View.GONE);
        }
    }
}
