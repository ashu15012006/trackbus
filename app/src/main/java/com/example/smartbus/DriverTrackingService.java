package com.example.smartbus;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Intent;
import android.os.Build;
import android.os.IBinder;
import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;
import android.Manifest;
import android.content.pm.PackageManager;
import android.location.Location;
import android.os.Looper;
import androidx.core.app.ActivityCompat;
import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationCallback;
import com.google.android.gms.location.LocationRequest;
import com.google.android.gms.location.LocationResult;
import com.google.android.gms.location.LocationServices;
import com.google.firebase.database.FirebaseDatabase;
import android.widget.Toast;

public class DriverTrackingService extends Service {
    public static final String CHANNEL_ID = "driver_tracking_channel_v2"; // changed for testing
    public static final int NOTIF_ID = 1001;

    private FusedLocationProviderClient fusedLocationClient;
    private LocationCallback locationCallback;
    private String busNo;
    private String collegeId;

    @Override
    public void onCreate() {
        super.onCreate();
        createNotificationChannel();
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        try {
            Notification notification = new NotificationCompat.Builder(this, CHANNEL_ID)
                    .setContentTitle("SmartBus")
                    .setContentText("Location is ON (Tracking)")
                    .setSmallIcon(R.drawable.ic_app)
                    .setOngoing(true)
                    .build();
            startForeground(NOTIF_ID, notification);

            // Hardcode collegeId and busNo
            String hardcodedCollegeId = "kingstone_001";
            String hardcodedBusNo = "1";
            android.util.Log.d("DEBUG", "Service started with hardcoded busNo: " + hardcodedBusNo + ", collegeId: " + hardcodedCollegeId);
            // Remove all Toasts from onStartCommand
            // android.widget.Toast.makeText(getApplicationContext(), "Tracking service started\nbusNo: " + hardcodedBusNo + "\ncollegeId: " + hardcodedCollegeId, android.widget.Toast.LENGTH_LONG).show();

            fusedLocationClient = LocationServices.getFusedLocationProviderClient(this);
            LocationRequest locationRequest = new LocationRequest.Builder(1000)
                    .setMinUpdateIntervalMillis(2000)
                    .setPriority(LocationRequest.PRIORITY_HIGH_ACCURACY)
                    .build();
            locationCallback = new LocationCallback() {
                @Override
                public void onLocationResult(LocationResult locationResult) {
                    try {
                        if (locationResult == null) return;
                        for (Location location : locationResult.getLocations()) {
                            if (location != null) {
                                double lat = location.getLatitude();
                                double lng = location.getLongitude();
                                android.util.Log.d("DEBUG", "Updating Firebase for busNo: " + hardcodedBusNo + ", collegeId: " + hardcodedCollegeId + ", lat: " + lat + ", lng: " + lng);
                                FirebaseDatabase.getInstance().getReference()
                                    .child("Colleges")
                                    .child(hardcodedCollegeId)
                                    .child("BusLocations")
                                    .child(hardcodedBusNo)
                                    .child("latitude").setValue(lat);
                                FirebaseDatabase.getInstance().getReference()
                                    .child("Colleges")
                                    .child(hardcodedCollegeId)
                                    .child("BusLocations")
                                    .child(hardcodedBusNo)
                                    .child("longitude").setValue(lng);
                            }
                        }
                    } catch (Exception e) {
                        android.util.Log.e("TrackingService", "Error in onLocationResult", e);
                        // android.widget.Toast.makeText(getApplicationContext(), "Error in onLocationResult: " + e.getMessage(), android.widget.Toast.LENGTH_LONG).show();
                    }
                }
            };
            if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
                android.util.Log.d("DEBUG", "Permission granted, requesting location updates");
                // android.widget.Toast.makeText(getApplicationContext(), "Permission granted, requesting location", android.widget.Toast.LENGTH_SHORT).show();
                fusedLocationClient.requestLocationUpdates(locationRequest, locationCallback, Looper.getMainLooper());
            } else {
                android.util.Log.d("DEBUG", "Permission NOT granted for location");
                // android.widget.Toast.makeText(getApplicationContext(), "Location permission NOT granted", android.widget.Toast.LENGTH_LONG).show();
            }
        } catch (Exception e) {
            android.util.Log.e("TrackingService", "Error in onStartCommand", e);
            // android.widget.Toast.makeText(getApplicationContext(), "Error in onStartCommand: " + e.getMessage(), android.widget.Toast.LENGTH_LONG).show();
        }
        return START_STICKY;
    }

    @Override
    public void onDestroy() {
        if (fusedLocationClient != null && locationCallback != null) {
            fusedLocationClient.removeLocationUpdates(locationCallback);
        }
        stopForeground(true);
        super.onDestroy();
    }

    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    "Driver Tracking",
                    NotificationManager.IMPORTANCE_LOW
            );
            channel.setDescription("Shows when driver location tracking is active");
            NotificationManager manager = getSystemService(NotificationManager.class);
            if (manager != null) {
                manager.createNotificationChannel(channel);
            }
        }
    }
} 