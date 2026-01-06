package com.example.smartbus;

import java.util.ArrayList;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;

public class GlobalData {
    public static String adminUID = ""; // Set this after login

    public static ArrayList<BusModel> busModels = new ArrayList<>();
    public static ArrayList<String> busList = new ArrayList<>(); // only bus numbers
    public static ArrayList<StudentModel> studentModels = new ArrayList<>();
    public static ArrayList<DriverModel> driverModels = new ArrayList<>();
    public static DriverModel loggedDriver;
    public static StudentModel loggedStudent;

    public static FirebaseAuth auth = FirebaseAuth.getInstance();
    public static DatabaseReference db = FirebaseDatabase.getInstance().getReference();
}
