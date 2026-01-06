package com.example.smartbus;

public class DriverModel {
    public String driverId, name, password, assignedBus;
    public String firebaseKey; // Add this field to store Firebase key separately

    public DriverModel() {}

    public DriverModel(String driverId, String name, String password, String assignedBus) {
        this.driverId = driverId;
        this.name = name;
        this.password = password;
        this.assignedBus = assignedBus;
    }

    public String getName() {
        return name;
    }

    public String getDriverName() {
        return name;
    }

    public String getPassword() {
        return password;
    }

    public String getAssignedBus() {
        return assignedBus;
    }

    public String getDriverId() {
        return driverId;
    }

    public void setDriverId(String driverId) {
        this.driverId = driverId;
    }

    public String getFirebaseKey() {
        return firebaseKey;
    }

    public void setFirebaseKey(String firebaseKey) {
        this.firebaseKey = firebaseKey;
    }

    public String getBusNo() {
        return assignedBus;
    }
}
