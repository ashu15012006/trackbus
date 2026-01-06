package com.example.smartbus;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.*;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.database.*;

public class DriverLoginActivity extends BaseActivity {

    EditText emailInput, passwordInput;
    Button loginButton;
    
    // Loader components
    RelativeLayout loaderOverlay;
    TextView tvLoaderText;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_driver_login);

        emailInput = findViewById(R.id.emailInput);
        passwordInput = findViewById(R.id.passwordInput);
        loginButton = findViewById(R.id.loginButton);

        // Initialize loader
        loaderOverlay = findViewById(R.id.loaderOverlay);
        tvLoaderText = findViewById(R.id.tvLoaderText);

        loginButton.setOnClickListener(v -> {
            String driverId = emailInput.getText().toString().trim();
            String password = passwordInput.getText().toString().trim();
            if (driverId.isEmpty() || password.isEmpty()) {
                Toast.makeText(this, "Please enter Driver ID and password.", Toast.LENGTH_SHORT).show();
                return;
            }
            
            // Show loader
            showLoader("Logging in...");
            
            DatabaseReference driversRef = FirebaseDatabase.getInstance().getReference()
                .child("Colleges")
                .child("kingstone_001")
                .child("Drivers");
            driversRef.orderByChild("driverId").equalTo(driverId)
                .addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        hideLoader();
                        boolean found = false;
                        for (DataSnapshot ds : snapshot.getChildren()) {
                            String dbPassword = ds.child("password").getValue(String.class);
                            if (dbPassword != null && dbPassword.equals(password)) {
                                found = true;
                                GlobalData.adminUID = "kingstone_001";
                                // Save driverId in SharedPreferences for auto-login
                                android.content.SharedPreferences driverPrefs = getSharedPreferences("DriverData", MODE_PRIVATE);
                                driverPrefs.edit().putString("driverId", driverId).apply();
                                // Clear student login if any
                                android.content.SharedPreferences studentPrefs = getSharedPreferences("StudentData", MODE_PRIVATE);
                                studentPrefs.edit().clear().apply();
                                Intent intent = new Intent(DriverLoginActivity.this, DriverDashboard.class);
                                intent.putExtra("driverId", driverId);
                                startActivity(intent);
                                finish();
                                break;
                            }
                        }
                        if (!found) {
                            Toast.makeText(DriverLoginActivity.this, "Invalid credentials", Toast.LENGTH_SHORT).show();
                        }
                    }
                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {
                        hideLoader();
                        Toast.makeText(DriverLoginActivity.this, "Login failed", Toast.LENGTH_SHORT).show();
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
