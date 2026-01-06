package com.example.smartbus;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.RelativeLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

public class StudentLoginActivity extends BaseActivity {
    EditText etStudentRoll, etStudentPassword;
    Button btnStudentLogin;
    
    // Loader components
    RelativeLayout loaderOverlay;
    TextView tvLoaderText;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_student_login);

        etStudentRoll = findViewById(R.id.etStudentRoll);
        etStudentPassword = findViewById(R.id.etStudentPassword);
        btnStudentLogin = findViewById(R.id.btnStudentLogin);

        // Initialize loader
        loaderOverlay = findViewById(R.id.loaderOverlay);
        tvLoaderText = findViewById(R.id.tvLoaderText);

        btnStudentLogin.setOnClickListener(v -> {
            String crn = etStudentRoll.getText().toString().trim();
            String password = etStudentPassword.getText().toString().trim();
            if (crn.isEmpty() || password.isEmpty()) {
                Toast.makeText(this, "Please enter roll number and password.", Toast.LENGTH_SHORT).show();
                return;
            }
            
            // Show loader
            showLoader("Logging in...");
            
            DatabaseReference studentsRef = FirebaseDatabase.getInstance().getReference()
                .child("Colleges")
                .child("kingstone_001")
                .child("Students");
            studentsRef.orderByChild("crn").equalTo(crn)
                .addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        hideLoader();
                        boolean found = false;
                        for (DataSnapshot ds : snapshot.getChildren()) {
                            String dbPassword = ds.child("password").getValue(String.class);
                            if (dbPassword != null && dbPassword.equals(password)) {
                                found = true;
                                // Save student info in SharedPreferences
                                String name = ds.child("name").getValue(String.class);
                                String busNo = ds.child("assignedBus").getValue(String.class);
                                String rollNo = ds.child("rollNo").getValue(String.class);
                                SharedPreferences prefs = getSharedPreferences("StudentData", MODE_PRIVATE);
                                SharedPreferences.Editor editor = prefs.edit();
                                editor.putString("name", name != null ? name : "Student");
                                editor.putString("busNo", busNo != null ? busNo : "N/A");
                                editor.putString("rollNo", rollNo != null ? rollNo : crn);
                                editor.apply();
                                // Clear driver login if any
                                SharedPreferences driverPrefs = getSharedPreferences("DriverData", MODE_PRIVATE);
                                driverPrefs.edit().clear().apply();
                                // Set GlobalData.loggedStudent
                                GlobalData.loggedStudent = new StudentModel(crn, name, rollNo, dbPassword, busNo);
                                startActivity(new Intent(StudentLoginActivity.this, Student_Dashboard.class));
                                finish();
                                break;
                            }
                        }
                        if (!found) {
                            Toast.makeText(StudentLoginActivity.this, "Invalid credentials", Toast.LENGTH_SHORT).show();
                        }
                    }
                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {
                        hideLoader();
                        Toast.makeText(StudentLoginActivity.this, "Login failed", Toast.LENGTH_SHORT).show();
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
