package com.example.smartbus;

import android.content.SharedPreferences;
import android.os.Bundle;
import android.widget.TextView;
import android.widget.Toast;
import android.view.View;
import android.content.Intent;
import android.widget.ImageButton;
import android.location.LocationManager;
import android.provider.Settings;
import android.os.Handler;
import com.google.android.gms.location.*;
import com.google.android.gms.common.api.ResolvableApiException;
import android.content.IntentSender;
import com.google.firebase.database.*;
import android.location.Location;
import android.Manifest;
import android.content.pm.PackageManager;
import androidx.core.app.ActivityCompat;

import androidx.appcompat.app.AppCompatActivity;

public class Student_Dashboard extends BaseActivity {

    TextView studentGreeting, busAssignedText, crnText, distanceText;

    private Handler locationCheckHandler = new Handler();
    private Runnable locationCheckRunnable;
    private FusedLocationProviderClient fusedLocationClient;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_student_dashboard);

        // 🆔 Find views
        studentGreeting = findViewById(R.id.studentGreeting);
        busAssignedText = findViewById(R.id.busAssignedText);
        crnText = findViewById(R.id.crnText);
        distanceText = findViewById(R.id.distanceText);
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this);

        // 🔄 Fetch student info from SharedPreferences
        SharedPreferences prefs = getSharedPreferences("StudentData", MODE_PRIVATE);
        String name = prefs.getString("name", "Student");
        String busNo = prefs.getString("busNo", "N/A");
        String rollNo = prefs.getString("rollNo", "N/A");

        // Fix: define collegeId before using it
        String collegeId = GlobalData.adminUID.isEmpty() ? "kingstone_001" : GlobalData.adminUID;

        // 🔤 Set data to TextViews
        studentGreeting.setText("Hello, " + name);
        busAssignedText.setText("Bus Assigned: Bus No. " + busNo);
        crnText.setText("Roll No: " + rollNo);

        // Optional: Toast if not found
        if (name.equals("Student")) {
            Toast.makeText(this, "No student data found!", Toast.LENGTH_SHORT).show();
        }

        // 👉 Click listeners for action cards
        findViewById(R.id.viewBusCard).setOnClickListener(v -> {
            if (busNo.equals("N/A")) {
                Toast.makeText(this, "No bus assigned!", Toast.LENGTH_SHORT).show();
                return;
            }
            DatabaseReference busLocRef = FirebaseDatabase.getInstance().getReference("Colleges")
                .child(collegeId)
                .child("BusLocations")
                .child(busNo);
            busLocRef.addListenerForSingleValueEvent(new ValueEventListener() {
                @Override
                public void onDataChange(DataSnapshot snapshot) {
                    Double lat = snapshot.child("latitude").getValue(Double.class);
                    Double lng = snapshot.child("longitude").getValue(Double.class);
                    if (lat != null && lng != null) {
                        Intent intent = new Intent(Student_Dashboard.this, MapViewActivity.class);
                        intent.putExtra("busNo", busNo);
                        intent.putExtra("collegeId", collegeId);
                        startActivity(intent);
                    } else {
                        new android.app.AlertDialog.Builder(Student_Dashboard.this)
                            .setTitle("No bus is live")
                            .setMessage("Currently, no bus is live. Please try again later.")
                            .setCancelable(false)
                            .setPositiveButton("OK", null)
                            .show();
                    }
                }
                @Override
                public void onCancelled(DatabaseError error) {
                    Toast.makeText(Student_Dashboard.this, "Error checking bus status", Toast.LENGTH_SHORT).show();
                }
            });
        });

        findViewById(R.id.attendanceCard).setOnClickListener(v -> {
            Intent intent = new Intent(this, ViewAttendanceActivity.class);
            startActivity(intent);
        });

        ImageButton logoutBtn = findViewById(R.id.logout_btn);
        logoutBtn.setOnClickListener(v -> {
            GlobalData.loggedStudent = null;
            Intent intent = new Intent(Student_Dashboard.this, RoleActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(intent);
            finish();
        });

        updateDistanceToBus(busNo, collegeId);
    }

    private void updateDistanceToBus(String busNo, String collegeId) {
        if (busNo == null || busNo.equals("N/A")) {
            distanceText.setText("No bus live");
            return;
        }
        DatabaseReference busLocRef = FirebaseDatabase.getInstance().getReference("Colleges")
                .child(collegeId)
                .child("BusLocations")
                .child(busNo);
        busLocRef.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(DataSnapshot snapshot) {
                Double busLat = snapshot.child("latitude").getValue(Double.class);
                Double busLng = snapshot.child("longitude").getValue(Double.class);
                if (busLat != null && busLng != null && !(busLat == 0.0 && busLng == 0.0)) {
                    fetchStudentLocationAndShowDistance(busLat, busLng);
                } else {
                    distanceText.setText("No bus live");
                }
            }
            @Override
            public void onCancelled(DatabaseError error) {
                distanceText.setText("No bus live");
            }
        });
    }

    private void fetchStudentLocationAndShowDistance(double busLat, double busLng) {
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED &&
                ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            distanceText.setText("Distance: Location permission needed");
            return;
        }
        fusedLocationClient.getLastLocation().addOnSuccessListener(location -> {
            if (location != null) {
                float[] results = new float[1];
                Location.distanceBetween(location.getLatitude(), location.getLongitude(), busLat, busLng, results);
                float distanceInMeters = results[0];
                float distanceInKm = distanceInMeters / 1000f;
                distanceText.setText(String.format("Distance: %.2f km", distanceInKm));
            } else {
                distanceText.setText("Distance: Unable to get location");
            }
        }).addOnFailureListener(e -> {
            distanceText.setText("Distance: Error");
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        startLocationCheckLoop();
    }

    @Override
    protected void onPause() {
        super.onPause();
        stopLocationCheckLoop();
    }

    private void startLocationCheckLoop() {
        locationCheckRunnable = new Runnable() {
            @Override
            public void run() {
                checkLocationSettings();
                locationCheckHandler.postDelayed(this, 1000); // check every 1 second
            }
        };
        locationCheckHandler.post(locationCheckRunnable);
    }

    private void stopLocationCheckLoop() {
        locationCheckHandler.removeCallbacksAndMessages(null);
    }

    private void checkLocationSettings() {
        LocationRequest locationRequest = LocationRequest.create()
            .setPriority(LocationRequest.PRIORITY_HIGH_ACCURACY);

        LocationSettingsRequest.Builder builder = new LocationSettingsRequest.Builder()
            .addLocationRequest(locationRequest);

        SettingsClient client = LocationServices.getSettingsClient(this);
        client.checkLocationSettings(builder.build())
            .addOnSuccessListener(locationSettingsResponse -> {
                // Location is ON, do nothing
            })
            .addOnFailureListener(e -> {
                if (e instanceof ResolvableApiException) {
                    try {
                        ((ResolvableApiException) e).startResolutionForResult(this, 1001);
                    } catch (IntentSender.SendIntentException sendEx) {
                        finish(); // Could not resolve, close app
                    }
                } else {
                    finish(); // Not resolvable, close app
                }
            });
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == 1001) {
            if (resultCode != RESULT_OK) {
                finish(); // User refused to enable location, close app
            }
        }
    }
}
