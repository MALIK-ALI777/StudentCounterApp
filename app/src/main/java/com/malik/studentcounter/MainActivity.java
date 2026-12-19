package com.malik.studentcounter;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Transaction;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Input screen of the Student Counter application.
 *
 * Each saved student is stored in the "students" collection of Cloud
 * Firestore with a sequential document ID: Student-01, Student-02, ...
 *
 * Counter persistence approach:
 * The next counter value is stored in Firestore itself, in the document
 * "counters/studentCounter" (field: nextId). Saving a student runs inside
 * a Firestore transaction that (1) reads the counter, (2) creates the
 * student document and (3) updates the counter. Because all three steps
 * succeed or fail together, the counter only ever moves forward after a
 * successful write, and the sequence continues correctly after the app is
 * closed and reopened (or even reinstalled, or used on another device).
 */
public class MainActivity extends AppCompatActivity {

    private EditText etStudentName;
    private EditText etSection;
    private Button btnSaveStudent;
    private Button btnViewStudents;
    private ProgressBar progressBar;
    private TextView tvStatus;

    private FirebaseFirestore db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        etStudentName = findViewById(R.id.etStudentName);
        etSection = findViewById(R.id.etSection);
        btnSaveStudent = findViewById(R.id.btnSaveStudent);
        btnViewStudents = findViewById(R.id.btnViewStudents);
        progressBar = findViewById(R.id.progressBar);
        tvStatus = findViewById(R.id.tvStatus);

        db = FirebaseFirestore.getInstance();

        // Clear any validation error as soon as the user starts correcting
        // the input, so a stale error never stays on screen.
        TextWatcher clearErrorWatcher = new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start,
                                          int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start,
                                      int before, int count) {
                etStudentName.setError(null);
                etSection.setError(null);
                if (tvStatus.getText().toString().startsWith("Please enter")) {
                    tvStatus.setText(R.string.status_ready);
                }
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        };
        etStudentName.addTextChangedListener(clearErrorWatcher);
        etSection.addTextChangedListener(clearErrorWatcher);

        btnSaveStudent.setOnClickListener(v -> saveStudent());
        btnViewStudents.setOnClickListener(v ->
                startActivity(new Intent(MainActivity.this, ViewStudentsActivity.class)));
    }

    private void saveStudent() {
        String name = etStudentName.getText().toString().trim();
        String section = etSection.getText().toString().trim();

        // Validation: do not save if either field is empty.
        if (TextUtils.isEmpty(name)) {
            etStudentName.setError("Student name is required");
            etStudentName.requestFocus();
            showMessage("Please enter the student name.");
            return;
        }
        if (TextUtils.isEmpty(section)) {
            etSection.setError("Section is required");
            etSection.requestFocus();
            showMessage("Please enter the section.");
            return;
        }

        setSaving(true);

        DocumentReference counterRef =
                db.collection("counters").document("studentCounter");

        db.runTransaction((Transaction.Function<String>) transaction -> {
                    // 1. Read the persistent counter from Firestore.
                    DocumentSnapshot counterSnapshot = transaction.get(counterRef);
                    long nextId = 1;
                    if (counterSnapshot.exists()) {
                        Long storedNextId = counterSnapshot.getLong("nextId");
                        if (storedNextId != null && storedNextId >= 1) {
                            nextId = storedNextId;
                        }
                    }

                    // 2. Build the sequential document ID. The existence check
                    //    protects records that were created manually in the
                    //    Firebase Console from ever being overwritten.
                    String studentId;
                    DocumentReference studentRef;
                    do {
                        studentId = String.format(Locale.US, "Student-%02d", nextId);
                        studentRef = db.collection("students").document(studentId);
                        nextId++;
                    } while (transaction.get(studentRef).exists());

                    // 3. Create the student document.
                    Map<String, Object> student = new HashMap<>();
                    student.put("name", name);
                    student.put("section", section);
                    student.put("createdAt", FieldValue.serverTimestamp());
                    transaction.set(studentRef, student);

                    // 4. Store the next counter value in the same transaction,
                    //    so it only advances when the student write succeeds.
                    Map<String, Object> counter = new HashMap<>();
                    counter.put("nextId", nextId);
                    transaction.set(counterRef, counter);

                    return studentId;
                })
                .addOnSuccessListener(studentId -> {
                    setSaving(false);
                    etStudentName.setText("");
                    etSection.setText("");
                    etStudentName.requestFocus();
                    showMessage("Saved successfully as " + studentId + ".");
                })
                .addOnFailureListener(e -> {
                    setSaving(false);
                    showMessage("Failed to save student. Check your internet "
                            + "connection and Firestore rules, then try again.");
                });
    }

    /** Disables the form while saving so a double tap cannot create duplicates. */
    private void setSaving(boolean saving) {
        progressBar.setVisibility(saving ? View.VISIBLE : View.GONE);
        btnSaveStudent.setEnabled(!saving);
        btnViewStudents.setEnabled(!saving);
        etStudentName.setEnabled(!saving);
        etSection.setEnabled(!saving);
        if (saving) {
            tvStatus.setText("Saving...");
        }
    }

    private void showMessage(String message) {
        tvStatus.setText(message);
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
    }
}
