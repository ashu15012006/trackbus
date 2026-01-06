package com.example.smartbus;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.ProgressBar;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;

public class RoleActivity extends BaseActivity {

    Button btnAdmin, btnDriver, btnStudent;
    ProgressBar progressBar;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.role_dashboard);

        // Buttons initialization
        btnAdmin = findViewById(R.id.btn_admin);
        btnDriver = findViewById(R.id.btn_driver);
        btnStudent = findViewById(R.id.btn_student);
        progressBar = findViewById(R.id.progress_indicator);

        // Admin Button Click
        btnAdmin.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                progressBar.setVisibility(View.VISIBLE);
                Intent intent = new Intent(RoleActivity.this, AdminLoginActivity.class);
                startActivity(intent);
                progressBar.setVisibility(View.GONE);
            }
        });

        // Driver Button Click
        btnDriver.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                progressBar.setVisibility(View.VISIBLE);
                Intent intent = new Intent(RoleActivity.this, DriverLoginActivity.class);
                startActivity(intent);
                progressBar.setVisibility(View.GONE);
            }
        });

        // Student Button Click
        btnStudent.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                progressBar.setVisibility(View.VISIBLE);
                Intent intent = new Intent(RoleActivity.this, StudentLoginActivity.class);
                startActivity(intent);
                progressBar.setVisibility(View.GONE);
            }
        });
    }
}
