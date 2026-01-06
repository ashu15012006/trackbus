package com.example.smartbus;

import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;

import java.util.ArrayList;
import java.util.List;

public class StudentNotification extends BaseActivity {

    TextView emptyStateText;
    RecyclerView notificationsRecyclerView;
    BottomNavigationView bottomNavigation;
    NotificationAdapter adapter;
    List<NotificationModel> list;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_student_notification);

        // Initialize Views
        notificationsRecyclerView = findViewById(R.id.notificationsRecyclerView);
        bottomNavigation = findViewById(R.id.bottomNavigation);
        emptyStateText = findViewById(R.id.emptyStateText);

        // Initialize list and adapter
        list = new ArrayList<>();
        adapter = new NotificationAdapter(list);
        notificationsRecyclerView.setLayoutManager(new LinearLayoutManager(this));
        notificationsRecyclerView.setAdapter(adapter);

        // Fetch data from Firestore
        FirebaseFirestore db = FirebaseFirestore.getInstance();
        db.collection("driver_notifications")
                .orderBy("timestamp", Query.Direction.DESCENDING)
                .addSnapshotListener((value, error) -> {
                    if (value != null) {
                        list.clear();
                        for (DocumentSnapshot doc : value.getDocuments()) {
                            NotificationModel model = doc.toObject(NotificationModel.class);
                            list.add(model);
                        }
                        adapter.notifyDataSetChanged();

                        // Toggle visibility
                        if (list.isEmpty()) {
                            notificationsRecyclerView.setVisibility(View.GONE);
                            emptyStateText.setVisibility(View.VISIBLE);
                        } else {
                            notificationsRecyclerView.setVisibility(View.VISIBLE);
                            emptyStateText.setVisibility(View.GONE);
                        }
                    }
                });

        // Swipe to delete from Firestore
        ItemTouchHelper.SimpleCallback simpleCallback = new ItemTouchHelper.SimpleCallback(0, ItemTouchHelper.LEFT | ItemTouchHelper.RIGHT) {
            @Override
            public boolean onMove(@NonNull RecyclerView recyclerView, @NonNull RecyclerView.ViewHolder viewHolder, @NonNull RecyclerView.ViewHolder target) {
                return false; // Not needed
            }

            @Override
            public void onSwiped(@NonNull RecyclerView.ViewHolder viewHolder, int direction) {
                int position = viewHolder.getAdapterPosition();
                NotificationModel model = list.get(position);

                // Delete from Firestore
                FirebaseFirestore.getInstance()
                        .collection("driver_notifications")
                        .whereEqualTo("title", model.getTitle())
                        .whereEqualTo("message", model.getMessage())
                        .whereEqualTo("timestamp", model.getTimestamp())
                        .get()
                        .addOnSuccessListener(queryDocumentSnapshots -> {
                            for (DocumentSnapshot doc : queryDocumentSnapshots.getDocuments()) {
                                doc.getReference().delete();
                            }
                        });

                // Remove from list and update adapter
                list.remove(position);
                adapter.notifyItemRemoved(position);
            }
        };

        new ItemTouchHelper(simpleCallback).attachToRecyclerView(notificationsRecyclerView);
    }
}
