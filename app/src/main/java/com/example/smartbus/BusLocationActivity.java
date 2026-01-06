package com.example.smartbus;

import android.content.Intent;
import android.os.Bundle;
import androidx.appcompat.app.AppCompatActivity;
// import android.widget.Button;
// import android.widget.Toast;
// import com.google.android.gms.location.FusedLocationProviderClient;
// import com.google.android.gms.location.LocationServices;
// import java.util.HashMap;
// import java.util.Map;
import android.view.View;
import android.widget.Toast;
import androidx.core.widget.ContentLoadingProgressBar;
import android.os.Handler;
import com.google.android.gms.location.*;
import com.google.android.gms.common.api.ResolvableApiException;
import android.content.IntentSender;

public class BusLocationActivity extends BaseActivity {
    String busId;

    private Handler locationCheckHandler = new Handler();
    private Runnable locationCheckRunnable;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_bus_location);

        busId = getIntent().getStringExtra("busId");
        // No updateLocationBtn in XML. If you want to add location update, add a button in XML and handle here.

        androidx.core.widget.ContentLoadingProgressBar loader = new androidx.core.widget.ContentLoadingProgressBar(this);
        loader.setIndeterminate(true);
        loader.setVisibility(View.GONE);
        addContentView(loader, new android.widget.RelativeLayout.LayoutParams(120, 120));

        findViewById(R.id.btnRefreshMap).setOnClickListener(v -> {
            loader.show();
            // TODO: Add your map reload logic here (e.g., re-fetch bus location and update the map)
            // For now, just show a Toast
            Toast.makeText(this, "Refreshing map...", Toast.LENGTH_SHORT).show();
            v.postDelayed(loader::hide, 1200);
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
