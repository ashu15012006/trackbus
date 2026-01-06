package com.example.smartbus;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.view.animation.AlphaAnimation;
import android.view.animation.Animation;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.google.firebase.database.*;
import android.os.Handler;
import com.google.android.gms.location.*;
import com.google.android.gms.common.api.ResolvableApiException;
import android.content.IntentSender;

public class AdminDashboardActivity extends BaseActivity {

    LinearLayout cardAddBus, cardAddStudent, cardTrackBus, cardViewAttendance, cardEditDelete, cardAddDriver;
    String collegeId;  // ✅ will be passed from login

    private Handler locationCheckHandler = new Handler();
    private Runnable locationCheckRunnable;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin_dashboard);

        // ✅ Receive collegeId from Intent
        collegeId = getIntent().getStringExtra("collegeId");

        // 🧩 Find Views
        cardAddBus = findViewById(R.id.cardAddBus);
        cardAddStudent = findViewById(R.id.cardAddStudent);
        cardTrackBus = findViewById(R.id.cardTrackBus);
        cardViewAttendance = findViewById(R.id.cardViewAttendance);
        cardEditDelete = findViewById(R.id.cardEditDelete);
        cardAddDriver = findViewById(R.id.cardAddDriver);
        TextView tvBusLive = findViewById(R.id.tvBusLive);
        ImageButton logoutBtn = findViewById(R.id.logout_btn);

        // 🔴 Dynamic live bus count logic
        DatabaseReference trackingRef = FirebaseDatabase.getInstance()
            .getReference("Colleges")
            .child(collegeId != null ? collegeId : GlobalData.adminUID)
            .child("Tracking");
        trackingRef.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(DataSnapshot snapshot) {
                int liveCount = 0;
                for (DataSnapshot busSnap : snapshot.getChildren()) {
                    String status = busSnap.child("status").getValue(String.class);
                    android.util.Log.d("DEBUG", "Bus: " + busSnap.getKey() + ", status: " + status);
                    if (status != null && "on".equalsIgnoreCase(status.trim())) {
                        liveCount++;
                    }
                }
                android.util.Log.d("DEBUG", "Final liveCount: " + liveCount);
                if (liveCount > 0) {
                    tvBusLive.setText(liveCount + (liveCount == 1 ? " bus live" : " buses live"));
                    Animation blink = new AlphaAnimation(0.0f, 1.0f);
                    blink.setDuration(500);
                    blink.setStartOffset(20);
                    blink.setRepeatMode(Animation.REVERSE);
                    blink.setRepeatCount(Animation.INFINITE);
                    tvBusLive.startAnimation(blink);
                } else {
                    tvBusLive.setText("No bus live");
                    tvBusLive.clearAnimation();
                }
            }
            @Override
            public void onCancelled(DatabaseError error) {}
        });

        // 🧭 Set onClickListeners

        cardAddBus.setOnClickListener(view -> {
            Intent i = new Intent(this, AddBusActivity.class);
            i.putExtra("collegeId", collegeId);
            startActivity(i);
        });

        cardAddStudent.setOnClickListener(view -> {
            Intent i = new Intent(this, AddStudentActivity.class);
            i.putExtra("collegeId", collegeId);
            startActivity(i);
        });

        cardTrackBus.setOnClickListener(view -> {
            // Use a different variable name to avoid conflict
            DatabaseReference trackingRefForClick = FirebaseDatabase.getInstance()
                .getReference("Colleges")
                .child(collegeId != null ? collegeId : GlobalData.adminUID)
                .child("Tracking");

            trackingRefForClick.addListenerForSingleValueEvent(new ValueEventListener() {
                @Override
                public void onDataChange(DataSnapshot snapshot) {
                    boolean anyLive = false;
                    for (DataSnapshot busSnap : snapshot.getChildren()) {
                        String status = busSnap.child("status").getValue(String.class);
                        if (status != null && "on".equalsIgnoreCase(status.trim())) {
                            anyLive = true;
                            break;
                        }
                    }
                    if (anyLive) {
                        Intent i = new Intent(AdminDashboardActivity.this, TrackBusActivity.class);
            i.putExtra("collegeId", collegeId);
            startActivity(i);
                    } else {
                        Toast.makeText(AdminDashboardActivity.this, "No bus live. Please wait for a driver to start tracking.", Toast.LENGTH_LONG).show();
                    }
                }
                @Override
                public void onCancelled(DatabaseError error) {}
            });
        });

        cardViewAttendance.setOnClickListener(view -> {
            Intent i = new Intent(this, ViewAttendanceActivity.class);
            i.putExtra("collegeId", collegeId);
            startActivity(i);
        });

        cardEditDelete.setOnClickListener(view -> {
            Intent i = new Intent(this, ManageDataActivity.class);
            i.putExtra("collegeId", collegeId);
            startActivity(i);
        });

        cardAddDriver.setOnClickListener(view -> {
            Intent i = new Intent(this, AddDriverActivity.class);
            i.putExtra("collegeId", collegeId);
            startActivity(i);
        });

        logoutBtn.setOnClickListener(v -> {
            Intent intent = new Intent(AdminDashboardActivity.this, RoleActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(intent);
            finish();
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
