package com.example.smartbus;

public class StudentModel {

    public String crn, name, rollNo, password, assignedBus;
    public String firebaseKey; // Add this field to store Firebase key separately

    // Default constructor Firebase ke liye
    public StudentModel() {
    }

    // 4-argument constructor — abhi isme fields set karne hain
    public StudentModel(String crn, String name, String rollNo, String password, String assignedBus) {
        this.crn = crn;
        this.name = name;
        this.rollNo = rollNo;
        this.password = password;
        this.assignedBus = assignedBus;
    }

    // Getters
    public String getCrn() {
        return crn;
    }
    public String getName() {
        return name;
    }
    public String getRollNo() {
        return rollNo;
    }
    public String getPassword() {
        return password;
    }
    public String getAssignedBus() {
        return assignedBus;
    }
    public String getBusNo() {
        return assignedBus;
    }
    public String getRoll() {
        return rollNo;
    }
    public String getId() {
        return crn;
    }

    // Setters
    public void setCrn(String crn) {
        this.crn = crn;
    }
    public void setName(String name) {
        this.name = name;
    }
    public void setRollNo(String rollNo) {
        this.rollNo = rollNo;
    }
    public void setPassword(String password) {
        this.password = password;
    }
    public void setAssignedBus(String assignedBus) {
        this.assignedBus = assignedBus;
    }

    public String getFirebaseKey() {
        return firebaseKey;
    }

    public void setFirebaseKey(String firebaseKey) {
        this.firebaseKey = firebaseKey;
    }
}
