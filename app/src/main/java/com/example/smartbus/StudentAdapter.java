package com.example.smartbus;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

public class StudentAdapter extends RecyclerView.Adapter<StudentAdapter.ViewHolder> {

    private List<StudentModel> studentList;

    public StudentAdapter(List<StudentModel> studentList) {
        this.studentList = studentList;
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvStudentName, tvRoll, tvStudentPassword, tvStudentBus;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvStudentName = itemView.findViewById(R.id.tvStudentName);
            tvRoll = itemView.findViewById(R.id.tvRoll);
            tvStudentPassword = itemView.findViewById(R.id.tvStudentPassword);
            tvStudentBus = itemView.findViewById(R.id.tvStudentBus);
        }
    }

    @NonNull
    @Override
    public StudentAdapter.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_student, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull StudentAdapter.ViewHolder holder, int position) {
        StudentModel student = studentList.get(position);
        holder.tvStudentName.setText("Name: " + student.getName());
        holder.tvRoll.setText("Roll No: " + student.getRoll());
        holder.tvStudentPassword.setText("Password: " + student.getPassword());
        holder.tvStudentBus.setText("Bus No: " + student.getBusNo());
    }

    @Override
    public int getItemCount() {
        return studentList.size();
    }
}
