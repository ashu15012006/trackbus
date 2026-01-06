package com.example.smartbus;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.view.MenuItem;
import android.view.View;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.navigation.NavigationBarView;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.ValueEventListener;
import android.Manifest;
import android.content.pm.PackageManager;
import android.location.Location;
import android.os.Looper;
import androidx.core.app.ActivityCompat;
import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.Marker;
import com.google.android.gms.maps.model.MarkerOptions;
import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationCallback;
import com.google.android.gms.location.LocationRequest;
import com.google.android.gms.location.Priority;
import com.google.android.gms.location.LocationResult;
import com.google.android.gms.location.LocationServices;
import android.net.ConnectivityManager;
import android.net.NetworkInfo;
import android.location.LocationManager;
import android.provider.Settings;
import com.google.android.gms.location.*;
import com.google.android.gms.common.api.ResolvableApiException;
import android.content.IntentSender;
import android.os.Build;
import androidx.core.content.ContextCompat;

public class DriverDashboard extends BaseActivity implements OnMapReadyCallback {
    TextView driver_name;
    TextView bus_num;
    ImageButton profileIcon;

    TextView tracking_off;
    TextView tracking_on;
    CardView start_tracking;
    CardView stop_tracking;
    CardView take_attendance;
    CardView edit_attendance;

    private FusedLocationProviderClient fusedLocationClient;
    private LocationCallback locationCallback;
    private GoogleMap mMap;
    private String currentBusNo = null;
    private boolean isTracking = false;
    private static final int PERMISSION_REQUEST_CODE = 1001;

    private Handler mapRefreshHandler = new Handler();
    private Runnable mapRefreshRunnable;

    private Handler locationCheckHandler = new Handler();
    private Runnable locationCheckRunnable;

    private ValueEventListener busLocationListener;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_driver_dashboard);

        // Request all required permissions before anything else
        if (!hasAllPermissions()) {
            ActivityCompat.requestPermissions(this, new String[]{
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION,
                    Manifest.permission.INTERNET
            }, PERMISSION_REQUEST_CODE);
            // Optionally, show rationale or a Toast
            Toast.makeText(this, "Please grant all permissions for the app to work correctly.", Toast.LENGTH_LONG).show();
            return;
        }
        // Request ACCESS_BACKGROUND_LOCATION for Android 10+
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
            if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_BACKGROUND_LOCATION) != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.ACCESS_BACKGROUND_LOCATION}, 1002);
            }
        }
        // Request notification permission for Android 13+
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, android.Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(this, new String[]{android.Manifest.permission.POST_NOTIFICATIONS}, 2001);
            }
        }
        if (!isInternetAvailable()) {
            Toast.makeText(this, "Internet connection required!", Toast.LENGTH_LONG).show();
            return;
        }

        driver_name=findViewById(R.id.driver_name);
        bus_num=findViewById(R.id.bus_num);
        profileIcon=findViewById(R.id.profileIcon);
        tracking_off=findViewById(R.id.tracking_off);
        tracking_on=findViewById(R.id.tracking_on);
        start_tracking=findViewById(R.id.start_tracking);
        stop_tracking=findViewById(R.id.stop_tracking);
        take_attendance=findViewById(R.id.take_attendance);
        edit_attendance=findViewById(R.id.edit_attendance);

        // Disable cards until data loads
        start_tracking.setEnabled(false);
        stop_tracking.setEnabled(false);
        take_attendance.setEnabled(false);
        edit_attendance.setEnabled(false);

        // Fetch driverId from Intent
        String driverId = getIntent().getStringExtra("driverId");
        final String[] busNoHolder = {null};
        if (driverId != null && !driverId.isEmpty()) {
            FirebaseDatabase.getInstance().getReference()
                    .child("Colleges")
                    .child("kingstone_001")
                    .child("Drivers")
                    .orderByChild("driverId")
                    .equalTo(driverId)
                    .addListenerForSingleValueEvent(new ValueEventListener() {
                        @Override
                        public void onDataChange(@NonNull DataSnapshot snapshot) {
                            for (DataSnapshot ds : snapshot.getChildren()) {
                                String name = ds.child("name").getValue(String.class);
                                String busNo = ds.child("assignedBus").getValue(String.class);
                                driver_name.setText(name != null ? ("Welcome, " + name) : "Welcome");
                                bus_num.setText(busNo != null ? ("Bus No: " + busNo) : "Bus No: ");
                                busNoHolder[0] = busNo;
                                currentBusNo = busNo;
                                // Enable cards after data loads
                                start_tracking.setEnabled(true);
                                stop_tracking.setEnabled(true);
                                take_attendance.setEnabled(true);
                                edit_attendance.setEnabled(true);
                                updateTrackingStatus(busNo);
                                // Show bus location on map
                                showBusLocationOnMap(busNo);
                                break;
                            }
                        }
                        @Override
                        public void onCancelled(@NonNull DatabaseError error) {}
                    });
        }

        // Tracking status UI logic
        tracking_on.setVisibility(View.GONE);
        tracking_off.setVisibility(View.VISIBLE);

        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this);

        // Setup MapView
        SupportMapFragment mapFragment = (SupportMapFragment) getSupportFragmentManager().findFragmentById(R.id.mapView);
        if (mapFragment != null) {
            mapFragment.getMapAsync(this);
        }

        start_tracking.setOnClickListener(v -> {
            if (busNoHolder[0] == null) {
                android.widget.Toast.makeText(this, "Driver's bus not set. Contact admin.", android.widget.Toast.LENGTH_SHORT).show();
                return;
            }
            setTrackingStatus(busNoHolder[0], true);
            tracking_on.setVisibility(View.VISIBLE);
            tracking_off.setVisibility(View.GONE);
            startBlinking(tracking_on);
            // Start foreground service for persistent notification
            Intent serviceIntent = new Intent(this, DriverTrackingService.class);
            serviceIntent.putExtra("busNo", busNoHolder[0]);
            serviceIntent.putExtra("collegeId", GlobalData.adminUID.isEmpty() ? "kingstone_001" : GlobalData.adminUID);
            Toast.makeText(this, "Tracking ON", Toast.LENGTH_SHORT).show();
            startForegroundService(serviceIntent);
        });
        stop_tracking.setOnClickListener(v -> {
            if (busNoHolder[0] == null) {
                android.widget.Toast.makeText(this, "Driver's bus not set. Contact admin.", android.widget.Toast.LENGTH_SHORT).show();
                return;
            }
            setTrackingStatus(busNoHolder[0], false);
            // Remove bus location from Firebase
            FirebaseDatabase.getInstance().getReference()
                .child("Colleges")
                .child("kingstone_001")
                .child("BusLocations")
                .child(busNoHolder[0])
                .removeValue();
            tracking_on.setVisibility(View.GONE);
            tracking_off.setVisibility(View.VISIBLE);
            stopBlinking(tracking_on);
            // Stop foreground service
            Intent serviceIntent = new Intent(this, DriverTrackingService.class);
            stopService(serviceIntent);
            Toast.makeText(this, "Tracking OFF", Toast.LENGTH_SHORT).show();
        });

        // Attendance
        take_attendance.setOnClickListener(v -> {
            if (busNoHolder[0] == null) {
                android.widget.Toast.makeText(this, "Driver's bus not set. Contact admin.", android.widget.Toast.LENGTH_SHORT).show();
                return;
            }
            Intent intent = new Intent(DriverDashboard.this, TakeAttendance.class);
            intent.putExtra("busId", busNoHolder[0]);
            intent.putExtra("driverId", getIntent().getStringExtra("driverId"));
            startActivity(intent);
        });
        edit_attendance.setOnClickListener(v -> {
            if (busNoHolder[0] == null) {
                android.widget.Toast.makeText(this, "Driver's bus not set. Contact admin.", android.widget.Toast.LENGTH_SHORT).show();
                return;
            }
            Intent intent = new Intent(DriverDashboard.this, EditAttendance.class);
            intent.putExtra("busId", busNoHolder[0]);
            startActivity(intent);
        });

        //icon redirects to profile page
         profileIcon.setOnClickListener(v -> {
             Intent intent= new Intent(DriverDashboard.this , DriverProfile.class);
             startActivity(intent);
         });

        ImageButton logoutBtn = findViewById(R.id.logout_btn);
        logoutBtn.setOnClickListener(v -> {
            GlobalData.loggedDriver = null;
            Intent intent = new Intent(DriverDashboard.this, RoleActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(intent);
            finish();
        });
    }

    private boolean hasAllPermissions() {
        return ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED &&
                ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED;
    }

    private boolean isInternetAvailable() {
        ConnectivityManager cm = (ConnectivityManager) getSystemService(CONNECTIVITY_SERVICE);
        if (cm != null) {
            NetworkInfo activeNetwork = cm.getActiveNetworkInfo();
            return activeNetwork != null && activeNetwork.isConnected();
        }
        return false;
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == PERMISSION_REQUEST_CODE) {
            if (hasAllPermissions()) {
                recreate(); // Restart activity to proceed with logic
            } else {
                Toast.makeText(this, "Permissions denied. App cannot function.", Toast.LENGTH_LONG).show();
                finish();
            }
        }
    }

    private void setTrackingStatus(String busNo, boolean isOn) {
        FirebaseDatabase.getInstance().getReference()
                .child("Colleges")
                .child("kingstone_001")
                .child("Tracking")
                .child(busNo)
                .child("status")
                .setValue(isOn ? "on" : "off");
    }

    private void updateTrackingStatus(String busNo) {
        FirebaseDatabase.getInstance().getReference()
                .child("Colleges")
                .child("kingstone_001")
                .child("Tracking")
                .child(busNo)
                .child("status")
                .addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        String status = snapshot.getValue(String.class);
                        if ("on".equals(status)) {
                            tracking_on.setVisibility(View.VISIBLE);
                            tracking_off.setVisibility(View.GONE);
                            startBlinking(tracking_on);
                        } else {
                            tracking_on.setVisibility(View.GONE);
                            tracking_off.setVisibility(View.VISIBLE);
                            stopBlinking(tracking_on);
                        }
                    }
                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {}
                });
    }

    private Handler blinkHandler = new Handler();
    private boolean isBlinking = false;
    private void startBlinking(TextView textView) {
        isBlinking = true;
        blink(textView);
    }
    private void stopBlinking(TextView textView) {
        isBlinking = false;
        textView.setAlpha(1f);
    }
    private void blink(TextView textView) {
        if (!isBlinking) return;
        textView.animate().alpha(0f).setDuration(500).withEndAction(() -> {
            textView.animate().alpha(1f).setDuration(500).withEndAction(() -> {
                if (isBlinking) blink(textView);
            });
        });
    }

    // Location sharing logic
    private void showBusLocationOnMap(String busNo) {
        if (busLocationListener != null) {
            FirebaseDatabase.getInstance().getReference()
                .child("Colleges")
                .child("kingstone_001")
                .child("BusLocations")
                .child(busNo)
                .removeEventListener(busLocationListener);
        }
        busLocationListener = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                Double lat = snapshot.child("latitude").getValue(Double.class);
                Double lng = snapshot.child("longitude").getValue(Double.class);
                if (lat != null && lng != null) {
                    updateMapLocation(lat, lng);
                }
            }
            @Override
            public void onCancelled(@NonNull DatabaseError error) {}
        };
        FirebaseDatabase.getInstance().getReference()
            .child("Colleges")
            .child("kingstone_001")
            .child("BusLocations")
            .child(busNo)
            .addValueEventListener(busLocationListener);
    }

    private Marker busMarker = null;
    private void updateMapLocation(double lat, double lng) {
        if (mMap != null) {
            LatLng busLocation = new LatLng(lat, lng);
            if (busMarker != null) busMarker.remove();
            busMarker = mMap.addMarker(new MarkerOptions().position(busLocation).title("Bus Location"));
            mMap.animateCamera(CameraUpdateFactory.newLatLngZoom(busLocation, 16));
        }
    }

    @Override
    public void onMapReady(GoogleMap googleMap) {
        mMap = googleMap;
        if (currentBusNo != null) {
            showBusLocationOnMap(currentBusNo);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        startLocationCheckLoop();
        // Location enabled check
        LocationManager lm = (LocationManager) getSystemService(LOCATION_SERVICE);
        boolean gps_enabled = false;
        boolean network_enabled = false;
        try {
            gps_enabled = lm.isProviderEnabled(LocationManager.GPS_PROVIDER);
        } catch(Exception ignored) {}
        try {
            network_enabled = lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER);
        } catch(Exception ignored) {}
        if (!gps_enabled && !network_enabled) {
            Toast.makeText(this, "Please enable location services to use this app!", Toast.LENGTH_LONG).show();
            startActivity(new Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS));
        }
        // Only update map location if bus is set and map is ready
        if (currentBusNo != null && mMap != null) {
            showBusLocationOnMap(currentBusNo);
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        stopLocationCheckLoop();
        // Stop auto-refresh when not visible
        mapRefreshHandler.removeCallbacksAndMessages(null);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        mapRefreshHandler.removeCallbacksAndMessages(null);
        if (busLocationListener != null && currentBusNo != null) {
            FirebaseDatabase.getInstance().getReference()
                .child("Colleges")
                .child("kingstone_001")
                .child("BusLocations")
                .child(currentBusNo)
                .removeEventListener(busLocationListener);
        }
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

    // Add this static method for navigation
    public static void launchDashboard(android.content.Context context, String driverId) {
        Intent intent = new Intent(context, DriverDashboard.class);
        intent.putExtra("driverId", driverId);
        intent.addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT);
        context.startActivity(intent);
    }
}