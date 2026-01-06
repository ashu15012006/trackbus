package com.example.smartbus;

public class AttendanceModel {
    public String studentId, status;
    public String name;

    public AttendanceModel() {}

    public AttendanceModel(String studentId, String status) {
        this.studentId = studentId;
        this.status = status;
    }

    public AttendanceModel(String studentId, String name, boolean present) {
        this.studentId = studentId;
        this.name = name;
        this.status = present ? "Present" : "Absent";
    }

    public AttendanceModel(String studentId, String name, String status) {
        this.studentId = studentId;
        this.name = name;
        this.status = status;
    }

    public String getStudentId() {
        return studentId;
    }

    public String getName() {
        return name != null ? name : "";
    }

    public boolean isPresent() {
        return status != null && status.equalsIgnoreCase("Present");
    }

    public void setPresent(boolean present) {
        this.status = present ? "Present" : "Absent";
    }
}
