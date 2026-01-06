package com.example.smartbus;

import android.app.AlertDialog;
import android.view.*;
import android.widget.*;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.google.firebase.database.FirebaseDatabase;
import java.util.List;

public class StudentManageAdapter extends RecyclerView.Adapter<StudentManageAdapter.ViewHolder> {

    private List<StudentModel> list;

    public StudentManageAdapter(ManageDataActivity activity, List<StudentModel> list) {
        this.list = list;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_manage_card, parent, false);
        return new ViewHolder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        StudentModel s = list.get(position);

        holder.tvLine1.setText("Name: " + s.getName());
        holder.tvLine2.setText("Roll No: " + s.getRoll());       
        holder.tvLine3.setText("Bus No: " + s.getBusNo());
        holder.tvLine4.setText("Password: " + s.getPassword());

        holder.btnEdit.setVisibility(View.VISIBLE);
        holder.btnDelete.setVisibility(View.VISIBLE);

        holder.btnEdit.setOnClickListener(v -> {
            View dialogView = LayoutInflater.from(v.getContext()).inflate(R.layout.dialog_edit_student, null);
            EditText etName = dialogView.findViewById(R.id.etStudentName);
            EditText etRoll = dialogView.findViewById(R.id.etStudentRoll);
            EditText etPassword = dialogView.findViewById(R.id.etStudentPassword);
            EditText etBus = dialogView.findViewById(R.id.etStudentBusNo);

            // Prefill fields
            etName.setText(s.getName());
            etRoll.setText(s.getRoll());
            etPassword.setText(s.getPassword());
            etBus.setText(s.getBusNo());

            new AlertDialog.Builder(v.getContext())
                .setTitle("Edit Student")
                .setView(dialogView)
                .setPositiveButton("Update", (dialog, which) -> {
                    String newName = etName.getText().toString().trim();
                    String newRoll = etRoll.getText().toString().trim();
                    String newPassword = etPassword.getText().toString().trim();
                    String newBus = etBus.getText().toString().trim();

                    // Update in Firebase
                    FirebaseDatabase.getInstance().getReference("Colleges")
                        .child(GlobalData.adminUID)
                        .child("Students")
                        .child(s.getFirebaseKey())
                        .child("name").setValue(newName);
                    FirebaseDatabase.getInstance().getReference("Colleges")
                        .child(GlobalData.adminUID)
                        .child("Students")
                        .child(s.getFirebaseKey())
                        .child("rollNo").setValue(newRoll);
                    FirebaseDatabase.getInstance().getReference("Colleges")
                        .child(GlobalData.adminUID)
                        .child("Students")
                        .child(s.getFirebaseKey())
                        .child("password").setValue(newPassword);
                    FirebaseDatabase.getInstance().getReference("Colleges")
                        .child(GlobalData.adminUID)
                        .child("Students")
                        .child(s.getFirebaseKey())
                        .child("assignedBus").setValue(newBus);

                    // Update local list
                    s.setName(newName);
                    s.setRollNo(newRoll);
                    s.setPassword(newPassword);
                    s.setAssignedBus(newBus);
                    notifyItemChanged(position);

                    Toast.makeText(v.getContext(), "Student updated", Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton("Cancel", null)
                .show();
        });

        holder.btnDelete.setOnClickListener(v -> {
            new AlertDialog.Builder(v.getContext())
                    .setTitle("Delete Student")
                    .setMessage("Are you sure you want to delete this student?")
                    .setPositiveButton("Delete", (dialog, which) -> {
                        FirebaseDatabase.getInstance().getReference("Colleges")
                                .child(GlobalData.adminUID)
                                .child("Students")
                                .child(s.getFirebaseKey())
                                .removeValue();

                        GlobalData.studentModels.removeIf(std -> std.getId().equals(s.getId()));
                        list.remove(position);
                        notifyItemRemoved(position);
                        notifyItemRangeChanged(position, list.size());

                        Toast.makeText(v.getContext(), "Student deleted", Toast.LENGTH_SHORT).show();
                    })
                    .setNegativeButton("Cancel", null)
                    .show();
        });
    }

    @Override
    public int getItemCount() {
        return list.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvLine1, tvLine2, tvLine3, tvLine4;
        Button btnEdit, btnDelete;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvLine1 = itemView.findViewById(R.id.tvLine1);
            tvLine2 = itemView.findViewById(R.id.tvLine2);
            tvLine3 = itemView.findViewById(R.id.tvLine3);
            tvLine4 = itemView.findViewById(R.id.tvLine4);
            btnEdit = itemView.findViewById(R.id.btnEdit);
            btnDelete = itemView.findViewById(R.id.btnDelete);
        }
    }
}

