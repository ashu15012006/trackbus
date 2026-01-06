package com.example.smartbus;

import android.widget.Toast;
import com.google.android.gms.maps.model.BitmapDescriptor;
import com.google.android.gms.maps.model.BitmapDescriptorFactory;

public class BusModel {
    public String busId, busNumber, route;
    public int capacity;
    public String status; // Added status field

    public BusModel() {} // Default constructor for Firebase

    public BusModel(String busId, String busNumber, String route, int capacity, String status) {
        this.busId = busId;
        this.busNumber = busNumber;
        this.route = route;
        this.capacity = capacity;
        this.status = status;
    }

    public void setId(String id) {
        this.busId = id;
    }

    public String getBusNo() {
        return busNumber;
    }

    public String getId() {
        return busId;
    }

    public int getCapacity() {
        return capacity;
    }

    public void setCapacity(int capacity) {
        this.capacity = capacity;
    }

    public String getRoute() {
        return route;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public void showBusIdToast(TakeAttendance activity) {
        Toast.makeText(activity, "busId: " + busId, Toast.LENGTH_LONG).show();
    }
}
