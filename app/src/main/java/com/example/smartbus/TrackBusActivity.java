package com.example.smartbus;

import android.content.Intent;
import android.os.Bundle;
import android.widget.*;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.MarkerOptions;
import com.google.firebase.database.*;

import java.util.ArrayList;

public class TrackBusActivity extends BaseActivity implements OnMapReadyCallback {

    Spinner spinnerBus;
    Button btnCheckTracking;
    TextView tvResult;
    Button btnShowAllLiveBuses;

    ArrayList<String> busList;
    ArrayAdapter<String> spinnerAdapter;

    DatabaseReference dbRef;
    String selectedBus;
    String busId;
    GoogleMap mMap;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_track_bus); // Use your XML layout filename here

        // 🔗 Firebase root reference
        dbRef = FirebaseDatabase.getInstance().getReference("Colleges")
                .child("kingstone_001")
                .child("Buses");

        // 🔍 Find views
        spinnerBus = findViewById(R.id.spinnerBus);
        btnCheckTracking = findViewById(R.id.btnCheckTracking);
        tvResult = findViewById(R.id.tvResult);
        btnShowAllLiveBuses = findViewById(R.id.btnShowAllLiveBuses);

        // 🧾 Setup spinner
        busList = new ArrayList<>();
        spinnerAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, busList);
        spinnerAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerBus.setAdapter(spinnerAdapter);

        // 🔁 Load bus list from Firebase
        dbRef.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                busList.clear();
                for (DataSnapshot ds : snapshot.getChildren()) {
                    BusModel bus = ds.getValue(BusModel.class);
                    if (bus != null) {
                        busList.add(bus.getBusNo());
                    }
                }
                spinnerAdapter.notifyDataSetChanged();
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Toast.makeText(TrackBusActivity.this, "Failed to load buses", Toast.LENGTH_SHORT).show();
            }
        });

        // 📍 On button click: Check bus tracking
        btnCheckTracking.setOnClickListener(v -> {
            selectedBus = spinnerBus.getSelectedItem() != null ? spinnerBus.getSelectedItem().toString() : null;

            if (selectedBus == null || selectedBus.isEmpty()) {
                Toast.makeText(this, "Select a bus", Toast.LENGTH_SHORT).show();
                return;
            }

            // 🔥 Get live location
            DatabaseReference locationRef = FirebaseDatabase.getInstance().getReference("Colleges")
                    .child("kingstone_001")
                    .child("BusLocations")
                    .child(selectedBus);

            locationRef.addListenerForSingleValueEvent(new ValueEventListener() {
                @Override
                public void onDataChange(@NonNull DataSnapshot snapshot) {
                    Double lat = snapshot.child("latitude").getValue(Double.class);
                    Double lng = snapshot.child("longitude").getValue(Double.class);

                    if (lat != null && lng != null) {
                        // ✅ Location available
                        tvResult.setText("Bus Location Found!\n\nLat: " + lat + "\nLng: " + lng);

                        // 🧭 Launch map tracking screen if needed
                        Intent intent = new Intent(TrackBusActivity.this, MapViewActivity.class);
                        intent.putExtra("lat", lat);
                        intent.putExtra("lng", lng);
                        intent.putExtra("busNumber", selectedBus);
                        startActivity(intent);

                    } else {
                        tvResult.setText("Location not available for this bus.");
                    }
                }

                @Override
                public void onCancelled(@NonNull DatabaseError error) {
                    tvResult.setText("Error fetching location.");
                }
            });
        });

        btnShowAllLiveBuses.setOnClickListener(v -> {
            // Show all live buses (status == "on")
            DatabaseReference busesRef = FirebaseDatabase.getInstance().getReference("Colleges")
                    .child("kingstone_001")
                    .child("Buses");
            busesRef.addListenerForSingleValueEvent(new ValueEventListener() {
                @Override
                public void onDataChange(@NonNull DataSnapshot snapshot) {
                    ArrayList<String> liveBusNos = new ArrayList<>();
                    for (DataSnapshot ds : snapshot.getChildren()) {
                        BusModel bus = ds.getValue(BusModel.class);
                        if (bus != null && "on".equalsIgnoreCase(bus.getStatus())) {
                            liveBusNos.add(bus.getBusNo());
                        }
                    }
                    if (liveBusNos.isEmpty()) {
                        Toast.makeText(TrackBusActivity.this, "No live buses found.", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    // Now fetch locations for all live buses
                    DatabaseReference locationsRef = FirebaseDatabase.getInstance().getReference("Colleges")
                            .child("kingstone_001")
                            .child("BusLocations");
                    locationsRef.addListenerForSingleValueEvent(new ValueEventListener() {
                        @Override
                        public void onDataChange(@NonNull DataSnapshot snapshot) {
                            if (mMap == null) {
                                SupportMapFragment mapFragment = (SupportMapFragment) getSupportFragmentManager()
                                        .findFragmentById(R.id.mapTrackBus);
                                if (mapFragment != null) {
                                    mapFragment.getMapAsync(googleMap -> {
                                        mMap = googleMap;
                                        showLiveBusMarkers(snapshot, liveBusNos);
                                    });
                                }
                            } else {
                                showLiveBusMarkers(snapshot, liveBusNos);
                            }
                        }
                        @Override
                        public void onCancelled(@NonNull DatabaseError error) {
                            Toast.makeText(TrackBusActivity.this, "Error loading bus locations.", Toast.LENGTH_SHORT).show();
                        }
                    });
                }
                @Override
                public void onCancelled(@NonNull DatabaseError error) {
                    Toast.makeText(TrackBusActivity.this, "Error loading buses.", Toast.LENGTH_SHORT).show();
                }
            });
        });

        busId = getIntent().getStringExtra("busId");
        if (busId != null && !busId.isEmpty()) {
            SupportMapFragment mapFragment = (SupportMapFragment) getSupportFragmentManager()
                    .findFragmentById(R.id.mapTrackBus);
            if (mapFragment != null) {
                mapFragment.getMapAsync(this);
            }
        }
    }

    @Override
    public void onMapReady(GoogleMap googleMap) {
        mMap = googleMap;
        GlobalData.db.child("Tracking").child(busId)
            .addValueEventListener(new ValueEventListener() {
                @Override
                public void onDataChange(@NonNull DataSnapshot snapshot) {
                    Double lat = snapshot.child("lat").getValue(Double.class);
                    Double lng = snapshot.child("lng").getValue(Double.class);
                    if (lat != null && lng != null) {
                        LatLng busLocation = new LatLng(lat, lng);
                        mMap.clear();
                        mMap.addMarker(new MarkerOptions().position(busLocation).title("Bus Location"));
                        mMap.moveCamera(CameraUpdateFactory.newLatLngZoom(busLocation, 15));
                    }
                }
                @Override
                public void onCancelled(@NonNull DatabaseError error) {}
            });
    }

    // Helper to show all live bus markers
    private void showLiveBusMarkers(DataSnapshot locationsSnapshot, ArrayList<String> liveBusNos) {
        mMap.clear();
        boolean anyMarker = false;
        for (String busNo : liveBusNos) {
            DataSnapshot busLocSnap = locationsSnapshot.child(busNo);
            Double lat = busLocSnap.child("latitude").getValue(Double.class);
            Double lng = busLocSnap.child("longitude").getValue(Double.class);
            if (lat != null && lng != null) {
                LatLng pos = new LatLng(lat, lng);
                mMap.addMarker(new MarkerOptions().position(pos).title("Bus: " + busNo));
                if (!anyMarker) {
                    mMap.moveCamera(CameraUpdateFactory.newLatLngZoom(pos, 14));
                    anyMarker = true;
                }
            }
        }
        if (!anyMarker) {
            Toast.makeText(this, "No live bus locations available.", Toast.LENGTH_SHORT).show();
        }
    }
}
