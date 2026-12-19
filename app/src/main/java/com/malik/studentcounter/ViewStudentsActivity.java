package com.malik.studentcounter;

import android.content.Context;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.ListView;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.util.ArrayList;
import java.util.List;

/**
 * Display screen: retrieves every document from the "students" collection
 * in Cloud Firestore and shows its document ID, name and section.
 */
public class ViewStudentsActivity extends AppCompatActivity {

    private ListView listViewStudents;
    private TextView tvEmptyMessage;
    private ProgressBar progressBar;
    private StudentAdapter adapter;
    private final List<Student> studentList = new ArrayList<>();

    private FirebaseFirestore db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_view_students);

        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        listViewStudents = findViewById(R.id.listViewStudents);
        tvEmptyMessage = findViewById(R.id.tvEmptyMessage);
        progressBar = findViewById(R.id.progressBar);
        Button btnRefresh = findViewById(R.id.btnRefresh);

        adapter = new StudentAdapter(this, studentList);
        listViewStudents.setAdapter(adapter);

        db = FirebaseFirestore.getInstance();
        btnRefresh.setOnClickListener(v -> loadStudents());
        loadStudents();
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }

    private void loadStudents() {
        progressBar.setVisibility(View.VISIBLE);
        tvEmptyMessage.setVisibility(View.GONE);

        db.collection("students")
                .get()
                .addOnSuccessListener(querySnapshot -> {
                    progressBar.setVisibility(View.GONE);
                    studentList.clear();

                    for (QueryDocumentSnapshot document : querySnapshot) {
                        String name = document.getString("name");
                        String section = document.getString("section");
                        studentList.add(new Student(
                                document.getId(),
                                name != null ? name : "-",
                                section != null ? section : "-"));
                    }

                    // Sort by the numeric part of the ID so Student-02 comes
                    // before Student-10.
                    studentList.sort((a, b) ->
                            Integer.compare(numericPart(a.getId()), numericPart(b.getId())));
                    adapter.notifyDataSetChanged();

                    if (studentList.isEmpty()) {
                        tvEmptyMessage.setText(
                                "No student records found. Save a student first.");
                        tvEmptyMessage.setVisibility(View.VISIBLE);
                        listViewStudents.setVisibility(View.GONE);
                    } else {
                        listViewStudents.setVisibility(View.VISIBLE);
                    }
                })
                .addOnFailureListener(e -> {
                    progressBar.setVisibility(View.GONE);
                    tvEmptyMessage.setText("Could not load student records. "
                            + "Check your internet connection and try again.");
                    tvEmptyMessage.setVisibility(View.VISIBLE);
                    listViewStudents.setVisibility(View.GONE);
                    Toast.makeText(this, "Failed to load students.",
                            Toast.LENGTH_LONG).show();
                });
    }

    private int numericPart(String documentId) {
        try {
            return Integer.parseInt(documentId.replaceAll("[^0-9]", ""));
        } catch (NumberFormatException e) {
            return Integer.MAX_VALUE;
        }
    }

    /** Adapter that renders one student record per row of the ListView. */
    private static class StudentAdapter extends ArrayAdapter<Student> {

        StudentAdapter(Context context, List<Student> students) {
            super(context, 0, students);
        }

        @NonNull
        @Override
        public View getView(int position, @Nullable View convertView,
                            @NonNull ViewGroup parent) {
            View row = convertView;
            if (row == null) {
                row = LayoutInflater.from(getContext())
                        .inflate(R.layout.item_student, parent, false);
            }

            Student student = getItem(position);
            TextView tvStudentId = row.findViewById(R.id.tvStudentId);
            TextView tvStudentName = row.findViewById(R.id.tvStudentName);
            TextView tvStudentSection = row.findViewById(R.id.tvStudentSection);

            if (student != null) {
                tvStudentId.setText(student.getId());
                tvStudentName.setText("Name: " + student.getName());
                tvStudentSection.setText("Section: " + student.getSection());
            }
            return row;
        }
    }
}
