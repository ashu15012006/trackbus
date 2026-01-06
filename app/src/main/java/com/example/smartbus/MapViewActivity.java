package com.example.smartbus;

import android.Manifest;
import android.content.pm.PackageManager;
import android.location.Location;
import android.os.Bundle;
import android.os.Handler;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.core.app.ActivityCompat;
import androidx.fragment.app.FragmentActivity;

import com.google.android.gms.location.*;
import com.google.android.gms.maps.*;
import com.google.android.gms.maps.model.*;
import com.google.firebase.database.*;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import androidx.core.app.NotificationCompat;
import android.view.View;
import androidx.core.widget.ContentLoadingProgressBar;
import com.google.android.gms.common.api.ResolvableApiException;
import android.content.IntentSender;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.widget.TextView;
import com.google.android.gms.maps.model.BitmapDescriptor;
import com.google.android.gms.maps.model.BitmapDescriptorFactory;
import com.google.android.gms.maps.model.Polyline;
import com.google.android.gms.maps.model.PolylineOptions;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import org.json.JSONArray;
import org.json.JSONObject;
import java.util.ArrayList;
import java.util.List;

public class MapViewActivity extends BaseActivity implements OnMapReadyCallback {

    private GoogleMap mMap;
    private FusedLocationProviderClient locationClient;
    private Location studentLocation;
    private static final int LOCATION_PERMISSION_CODE = 1001;

    private DatabaseReference busLocationRef;
    private String busNo = null;
    private Marker busMarker = null;
    private Polyline routeLine = null;
    private TextView distanceTextView;
    private Handler refreshHandler = new Handler();
    private Runnable refreshRunnable;
    private boolean notifiedBusNearby = false;

    private Handler locationCheckHandler = new Handler();
    private Runnable locationCheckRunnable;

    private ValueEventListener busLocationListener;

    private static final String DIRECTIONS_API_KEY = "YOUR_DIRECTIONS_API_KEY_HERE"; // TODO: Replace with your actual key

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_map_view);

        locationClient = LocationServices.getFusedLocationProviderClient(this);

        String collegeId = getIntent().getStringExtra("collegeId");
        if (collegeId == null || collegeId.isEmpty()) {
            collegeId = GlobalData.adminUID.isEmpty() ? "kingstone_001" : GlobalData.adminUID;
        }
        busLocationRef = FirebaseDatabase.getInstance().getReference("Colleges")
                .child(collegeId)
                .child("BusLocations");

        // Get busNo from intent
        busNo = getIntent().getStringExtra("busNo");

        SupportMapFragment mapFragment = (SupportMapFragment) getSupportFragmentManager()
                .findFragmentById(R.id.map);
        if (mapFragment != null) {
            mapFragment.getMapAsync(this);
        }

        // Add a TextView to show distance
        distanceTextView = new TextView(this);
        distanceTextView.setTextSize(18);
        distanceTextView.setPadding(32, 32, 32, 16);
        distanceTextView.setText("Distance: --");
        addContentView(distanceTextView, new android.widget.RelativeLayout.LayoutParams(
                android.widget.RelativeLayout.LayoutParams.WRAP_CONTENT,
                android.widget.RelativeLayout.LayoutParams.WRAP_CONTENT));

        androidx.core.widget.ContentLoadingProgressBar loader = new androidx.core.widget.ContentLoadingProgressBar(this);
        loader.setIndeterminate(true);
        loader.setVisibility(View.GONE);
        addContentView(loader, new android.widget.RelativeLayout.LayoutParams(120, 120));

        findViewById(R.id.btnRefreshMap).setOnClickListener(v -> {
            loader.show();
            if (mMap != null) mMap.clear();
            fetchStudentLocation();
            v.postDelayed(loader::hide, 1200); // Hide loader after 1.2s (or when data is loaded)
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

    @Override
    public void onMapReady(@NonNull GoogleMap googleMap) {
        mMap = googleMap;
        mMap.getUiSettings().setZoomControlsEnabled(true);

        // 🔒 Check permissions
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED &&
                ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {

            ActivityCompat.requestPermissions(this, new String[]{
                    Manifest.permission.ACCESS_FINE_LOCATION
            }, LOCATION_PERMISSION_CODE);
            return;
        }

        mMap.setMyLocationEnabled(true);
        fetchStudentLocation();
    }

    private void fetchStudentLocation() {
        locationClient.getLastLocation().addOnSuccessListener(location -> {
            if (location != null) {
                studentLocation = location;

                LatLng studentLatLng = new LatLng(location.getLatitude(), location.getLongitude());
                mMap.addMarker(new MarkerOptions()
                        .position(studentLatLng)
                        .title("You (Student)")
                        .icon(BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_BLUE)));

                mMap.moveCamera(CameraUpdateFactory.newLatLngZoom(studentLatLng, 14));
                loadBusLocations();
            } else {
                Toast.makeText(this, "Unable to get your location", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private BitmapDescriptor getBusIcon() {
        // Use custom ic_buslocation.png drawable
        try {
            Bitmap bitmap = BitmapFactory.decodeResource(getResources(), R.drawable.ic_buslocation);
            Bitmap smallMarker = Bitmap.createScaledBitmap(bitmap, 100, 100, false);
            return BitmapDescriptorFactory.fromBitmap(smallMarker);
        } catch (Exception e) {
            // Fallback to default marker if custom icon fails
            Bitmap bitmap = BitmapFactory.decodeResource(getResources(), android.R.drawable.ic_menu_directions);
            Bitmap smallMarker = Bitmap.createScaledBitmap(bitmap, 100, 100, false);
            return BitmapDescriptorFactory.fromBitmap(smallMarker);
        }
    }

    private void loadBusLocations() {
        if (busNo == null) return;
        if (busLocationListener != null) {
            busLocationRef.child(busNo).removeEventListener(busLocationListener);
        }
        busLocationListener = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot busSnap) {
                    Double lat = busSnap.child("latitude").getValue(Double.class);
                    Double lng = busSnap.child("longitude").getValue(Double.class);
                    if (lat != null && lng != null) {
                        LatLng busLatLng = new LatLng(lat, lng);
                    // Remove old marker
                    if (busMarker != null) busMarker.remove();
                    // 🚌 Bus marker with custom icon
                    busMarker = mMap.addMarker(new MarkerOptions()
                                .position(busLatLng)
                                .title("Bus: " + busNo)
                            .icon(getBusIcon()));
                        // ➖ Direction line (polyline) from student to bus
                        if (studentLocation != null) {
                            LatLng studentLatLng = new LatLng(studentLocation.getLatitude(), studentLocation.getLongitude());
                        if (routeLine != null) routeLine.remove();
                        // Call Directions API for actual route
                        fetchAndDrawRoute(studentLatLng, busLatLng);
                        // Calculate and show distance (straight line)
                        float[] results = new float[1];
                        android.location.Location.distanceBetween(
                                studentLatLng.latitude, studentLatLng.longitude,
                                busLatLng.latitude, busLatLng.longitude,
                                results);
                        float distance = results[0];
                        String distanceStr = distance < 1000 ? String.format("Distance: %.0f m", distance) : String.format("Distance: %.2f km", distance / 1000);
                        distanceTextView.setText(distanceStr);
                    }
                } else {
                    distanceTextView.setText("Distance: --");
                    // Show alert and close map if bus is not live
                    new android.app.AlertDialog.Builder(MapViewActivity.this)
                        .setTitle("Bus is not live")
                        .setMessage("The bus is currently not live. Please try again later.")
                        .setCancelable(false)
                        .setPositiveButton("OK", (dialog, which) -> finish())
                        .show();
                        }
                    }
            @Override
            public void onCancelled(@NonNull DatabaseError error) {}
        };
        busLocationRef.child(busNo).addValueEventListener(busLocationListener);
    }

    // Fetch route from Directions API and draw polyline
    private void fetchAndDrawRoute(LatLng origin, LatLng dest) {
        new Thread(() -> {
            try {
                String urlStr = "https://maps.googleapis.com/maps/api/directions/json?origin="
                        + origin.latitude + "," + origin.longitude
                        + "&destination=" + dest.latitude + "," + dest.longitude
                        + "&key=" + DIRECTIONS_API_KEY;
                URL url = new URL(urlStr);
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("GET");
                BufferedReader reader = new BufferedReader(new InputStreamReader(conn.getInputStream()));
                StringBuilder sb = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) sb.append(line);
                reader.close();
                JSONObject json = new JSONObject(sb.toString());
                JSONArray routes = json.getJSONArray("routes");
                if (routes.length() > 0) {
                    JSONObject route = routes.getJSONObject(0);
                    JSONArray legs = route.getJSONArray("legs");
                    JSONObject leg = legs.getJSONObject(0);
                    final String distanceText = leg.getJSONObject("distance").getString("text");
                    JSONObject overviewPolyline = route.getJSONObject("overview_polyline");
                    final List<LatLng> points = decodePoly(overviewPolyline.getString("points"));
                    runOnUiThread(() -> {
                        if (routeLine != null) routeLine.remove();
                        routeLine = mMap.addPolyline(new PolylineOptions()
                                .addAll(points)
                                .width(8f)
                                .color(0xFF2196F3));
                        distanceTextView.setText("Route: " + distanceText);
                    });
                }
            } catch (Exception e) {
                runOnUiThread(() -> Toast.makeText(MapViewActivity.this, "Failed to get route", Toast.LENGTH_SHORT).show());
            }
        }).start();
    }

    // Polyline decoder
    private List<LatLng> decodePoly(String encoded) {
        List<LatLng> poly = new ArrayList<>();
        int index = 0, len = encoded.length();
        int lat = 0, lng = 0;
        while (index < len) {
            int b, shift = 0, result = 0;
            do {
                b = encoded.charAt(index++) - 63;
                result |= (b & 0x1f) << shift;
                shift += 5;
            } while (b >= 0x20);
            int dlat = ((result & 1) != 0 ? ~(result >> 1) : (result >> 1));
            lat += dlat;
            shift = 0;
            result = 0;
            do {
                b = encoded.charAt(index++) - 63;
                result |= (b & 0x1f) << shift;
                shift += 5;
            } while (b >= 0x20);
            int dlng = ((result & 1) != 0 ? ~(result >> 1) : (result >> 1));
            lng += dlng;
            LatLng p = new LatLng(((double) lat / 1E5), ((double) lng / 1E5));
            poly.add(p);
        }
        return poly;
    }

    // 🔐 Permission result
    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions,
                                           @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == LOCATION_PERMISSION_CODE &&
                grantResults.length > 0 &&
                grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            fetchStudentLocation();
        } else {
            Toast.makeText(this, "Location permission is required", Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        refreshHandler.removeCallbacksAndMessages(null);
        if (busLocationListener != null && busNo != null) {
            busLocationRef.child(busNo).removeEventListener(busLocationListener);
        }
    }

    private void showBusNearbyNotification() {
        String channelId = "bus_nearby_channel";
        String channelName = "Bus Nearby Alerts";
        NotificationManager notificationManager = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);

        // Create channel if needed (Android 8+)
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(channelId, channelName, NotificationManager.IMPORTANCE_HIGH);
            notificationManager.createNotificationChannel(channel);
        }

        // Intent to open app when notification is tapped
        Intent intent = new Intent(this, MapViewActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        PendingIntent pendingIntent = PendingIntent.getActivity(this, 0, intent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        NotificationCompat.Builder builder = new NotificationCompat.Builder(this, channelId)
                .setSmallIcon(R.drawable.app_logo)
                .setContentTitle("SmartBus: Bus is Nearby!")
                .setContentText("Your bus is within 2 km of your location.")
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setContentIntent(pendingIntent)
                .setAutoCancel(true);

        notificationManager.notify(1001, builder.build());
    }
}
