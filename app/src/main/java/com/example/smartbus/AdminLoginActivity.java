package com.example.smartbus;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.RelativeLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;

public class AdminLoginActivity extends BaseActivity {

    EditText emailInput, passwordInput;
    Button loginButton;
    FirebaseAuth mAuth;
    
    // Loader components
    RelativeLayout loaderOverlay;
    TextView tvLoaderText;

    
    private final String manualEmail = "admin";
    private final String manualPass = "123";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin_login);

        emailInput = findViewById(R.id.emailInput);
        passwordInput = findViewById(R.id.passwordInput);
        loginButton = findViewById(R.id.loginButton);

        // Initialize loader
        loaderOverlay = findViewById(R.id.loaderOverlay);
        tvLoaderText = findViewById(R.id.tvLoaderText);

        mAuth = FirebaseAuth.getInstance();

        loginButton.setOnClickListener(v -> {
            String email = emailInput.getText().toString();
            String password = passwordInput.getText().toString();

            if (email.isEmpty() || password.isEmpty()) {
                Toast.makeText(this, "Please fill all fields", Toast.LENGTH_SHORT).show();
                return;
            }

            // Show loader
            showLoader("Logging in...");

            // Manual login check
            if (email.equals("admin@.com") && password.equals("123")) {
                GlobalData.adminUID = "kingstone_001";
                Toast.makeText(this, "Login successful", Toast.LENGTH_SHORT).show();
                // Save admin login in SharedPreferences
                android.content.SharedPreferences adminPrefs = getSharedPreferences("AdminData", MODE_PRIVATE);
                adminPrefs.edit().putString("admin", "kingstone_001").apply();
                // Clear other logins
                getSharedPreferences("StudentData", MODE_PRIVATE).edit().clear().apply();
                getSharedPreferences("DriverData", MODE_PRIVATE).edit().clear().apply();
                hideLoader();
                startActivity(new Intent(this, AdminDashboardActivity.class));
                finish();
                return; // Firebase login skip karo
            }

            // Firebase login
            GlobalData.auth.signInWithEmailAndPassword(email, password)
                .addOnCompleteListener(task -> {
                    hideLoader();
                    if (task.isSuccessful()) {
                        // Save admin login in SharedPreferences
                        android.content.SharedPreferences adminPrefs = getSharedPreferences("AdminData", MODE_PRIVATE);
                        adminPrefs.edit().putString("admin", "kingstone_001").apply();
                        // Clear other logins
                        getSharedPreferences("StudentData", MODE_PRIVATE).edit().clear().apply();
                        getSharedPreferences("DriverData", MODE_PRIVATE).edit().clear().apply();
                        startActivity(new Intent(this, AdminDashboardActivity.class));
                        finish();
                    } else {
                        Toast.makeText(this, "Login failed", Toast.LENGTH_SHORT).show();
                    }
                });
        });
    }

    // Loader methods
    private void showLoader(String message) {
        if (tvLoaderText != null) {
            tvLoaderText.setText(message);
        }
        if (loaderOverlay != null) {
            loaderOverlay.setVisibility(View.VISIBLE);
        }
    }

    private void hideLoader() {
        if (loaderOverlay != null) {
            loaderOverlay.setVisibility(View.GONE);
        }
    }
}
