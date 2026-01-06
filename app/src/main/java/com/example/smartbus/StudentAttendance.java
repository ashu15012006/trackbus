package com.example.smartbus;

import android.os.Bundle;
import android.widget.CalendarView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import java.text.SimpleDateFormat;
import java.util.*;

public class StudentAttendance extends BaseActivity {

    CalendarView calendarView;
    TextView tvStatus;

    // Simulated present dates (driver logout dates)
    Set<String> presentDates = new HashSet<>(Arrays.asList(
            "03-07-2025", "01-07-2025", "30-06-2025"
    ));

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_student_attendance);

        calendarView = findViewById(R.id.calendarView);
        tvStatus = findViewById(R.id.tvAttendanceStatus);

        calendarView.setOnDateChangeListener((view, year, month, dayOfMonth) -> {
            String selectedDateStr = formatDate(dayOfMonth, month + 1, year);

            // Check if selected date is in the future
            if (isFutureDate(selectedDateStr)) {
                Toast.makeText(this, "Future date selected. Attendance not available.", Toast.LENGTH_SHORT).show();
                tvStatus.setText("Status on " + selectedDateStr + ": ❌ Not Available");
                tvStatus.setTextColor(getResources().getColor(android.R.color.darker_gray));
                return;
            }

            // Show attendance status
            if (presentDates.contains(selectedDateStr)) {
                tvStatus.setText("Status on " + selectedDateStr + ": Present ✅");
                tvStatus.setTextColor(getResources().getColor(android.R.color.holo_green_dark));
            } else {
                tvStatus.setText("Status on " + selectedDateStr + ": Absent ❌");
                tvStatus.setTextColor(getResources().getColor(android.R.color.holo_red_dark));
            }
        });
    }

    private String formatDate(int day, int month, int year) {
        return String.format(Locale.getDefault(), "%02d-%02d-%d", day, month, year);
    }

    private boolean isFutureDate(String selectedDateStr) {
        try {
            SimpleDateFormat sdf = new SimpleDateFormat("dd-MM-yyyy", Locale.getDefault());
            Date selectedDate = sdf.parse(selectedDateStr);
            Date today = new Date();

            return selectedDate != null && selectedDate.after(today);
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }
}
