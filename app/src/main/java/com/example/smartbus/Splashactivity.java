package com.example.smartbus;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.airbnb.lottie.LottieAnimationView;

public class Splashactivity extends BaseActivity {

    private static final int SPLASH_DURATION = 3000; // total splash time (3 seconds)
    private static final String TYPEWRITER_TEXT = "Welcome to SmartBus Tracker";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        // ✅ Disable dark mode for entire app
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO);

        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_splashactivity);

        // Get views
        LottieAnimationView lottieBusAnimation = findViewById(R.id.lottie_bus_animation);
        TextView footerTextView = findViewById(R.id.footer_text);

        // Initially hide footer text
        footerTextView.setVisibility(View.INVISIBLE);

        // Start Lottie animation
        lottieBusAnimation.playAnimation();

        // Typewriter effect starts immediately
        footerTextView.setVisibility(View.VISIBLE);
        int delayPerChar = SPLASH_DURATION / TYPEWRITER_TEXT.length(); // dynamic per character speed
        startTypewriterEffect(footerTextView, TYPEWRITER_TEXT, delayPerChar);

        // Navigate to MainActivity after splash delay
        new Handler(Looper.getMainLooper()).postDelayed(() -> {
            // Auto-login logic
            android.content.SharedPreferences prefs = getSharedPreferences("StudentData", MODE_PRIVATE);
            String studentName = prefs.getString("name", null);
            String studentRoll = prefs.getString("rollNo", null);
            if (studentName != null && studentRoll != null) {
                Intent intent = new Intent(Splashactivity.this, Student_Dashboard.class);
                startActivity(intent);
                finish();
                return;
            }
            android.content.SharedPreferences driverPrefs = getSharedPreferences("DriverData", MODE_PRIVATE);
            String driverId = driverPrefs.getString("driverId", null);
            if (driverId != null) {
                Intent intent = new Intent(Splashactivity.this, DriverDashboard.class);
                intent.putExtra("driverId", driverId);
                startActivity(intent);
                finish();
                return;
            }
            android.content.SharedPreferences adminPrefs = getSharedPreferences("AdminData", MODE_PRIVATE);
            String admin = adminPrefs.getString("admin", null);
            if (admin != null) {
                Intent intent = new Intent(Splashactivity.this, AdminDashboardActivity.class);
                startActivity(intent);
                finish();
                return;
            }
            startActivity(new Intent(Splashactivity.this, RoleActivity.class));
            finish();
        }, SPLASH_DURATION);

        // Edge-to-edge safe insets
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });
    }

    // Shows the text letter by letter like typewriter
    private void startTypewriterEffect(TextView textView, String text, int delayPerChar) {
        Handler handler = new Handler(Looper.getMainLooper());
        textView.setText(""); // clear any existing text

        for (int i = 0; i < text.length(); i++) {
            int finalI = i;
            handler.postDelayed(() -> {
                textView.append(String.valueOf(text.charAt(finalI)));
            }, i * delayPerChar);
        }
    }
}
