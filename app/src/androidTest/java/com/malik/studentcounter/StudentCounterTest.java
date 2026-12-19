package com.malik.studentcounter;

import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.action.ViewActions.closeSoftKeyboard;
import static androidx.test.espresso.action.ViewActions.replaceText;
import static androidx.test.espresso.action.ViewActions.scrollTo;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.ViewMatchers.isDisplayed;
import static androidx.test.espresso.matcher.ViewMatchers.withId;
import static androidx.test.espresso.matcher.ViewMatchers.withText;

import static org.hamcrest.Matchers.containsString;

import android.graphics.Bitmap;
import android.os.Bundle;

import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import androidx.test.runner.screenshot.ScreenCaptureProcessor;
import androidx.test.runner.screenshot.ScreenCapture;
import androidx.test.runner.screenshot.Screenshot;

import com.google.android.gms.tasks.Tasks;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import com.google.firebase.firestore.QuerySnapshot;

import org.junit.Test;
import org.junit.runner.RunWith;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.Collections;
import java.util.concurrent.TimeUnit;

/**
 * Instrumented test that runs the four required Assignment 04 test cases
 * against the real Cloud Firestore database, in order, in a single flow
 * (the sequential IDs depend on execution order):
 *
 *   Test 4 - empty-field validation prevents the save
 *   Test 1 - saving three students creates Student-01, Student-02, Student-03
 *   Test 2 - after closing and reopening the app, the next save is Student-04
 *   Test 3 - the display screen lists all saved records
 *
 * Screenshots of the input screen, the validation message and the saved
 * students list are captured for the implementation report.
 */
@RunWith(AndroidJUnit4.class)
public class StudentCounterTest {

    private static final long TIMEOUT_MS = 60_000;

    @Test
    public void assignment04_allFourTestCases() throws Exception {
        clearPreviousTestData();

        ActivityScenario<MainActivity> scenario =
                ActivityScenario.launch(MainActivity.class);

        // ---- Test 4: empty-field validation -------------------------------
        onView(withId(R.id.btnSaveStudent)).perform(scrollTo(), click());
        waitForStatus("Please enter the student name");
        takeScreenshot("validation-screen");

        // ---- Test 1: save three students ----------------------------------
        saveStudent("Malik Ali Hassan", "W", "Student-01", true);
        saveStudent("Ali Raza", "W", "Student-02", false);
        saveStudent("Ahmed Khan", "W", "Student-03", false);

        // ---- Test 2: close and reopen the app, sequence continues ---------
        scenario.close();
        Thread.sleep(2_000);
        scenario = ActivityScenario.launch(MainActivity.class);
        saveStudent("Fatima Noor", "W", "Student-04", false);

        // ---- Test 3: display all saved records ----------------------------
        onView(withId(R.id.btnViewStudents)).perform(scrollTo(), click());
        waitForText("Student-04");
        onView(withText("Student-01")).check(matches(isDisplayed()));
        onView(withText("Student-02")).check(matches(isDisplayed()));
        onView(withText("Student-03")).check(matches(isDisplayed()));
        onView(withText(containsString("Malik Ali Hassan")))
                .check(matches(isDisplayed()));
        Thread.sleep(1_000);
        takeScreenshot("students-screen");

        scenario.close();
    }

    /**
     * Removes records left by a previous CI run so the sequence always
     * starts at Student-01. The records created by this run are kept.
     */
    private void clearPreviousTestData() throws Exception {
        FirebaseFirestore db = FirebaseFirestore.getInstance();
        QuerySnapshot existing = Tasks.await(
                db.collection("students").get(), 30, TimeUnit.SECONDS);
        for (QueryDocumentSnapshot document : existing) {
            Tasks.await(document.getReference().delete(),
                    30, TimeUnit.SECONDS);
        }
        Tasks.await(db.collection("counters").document("studentCounter")
                .delete(), 30, TimeUnit.SECONDS);
    }

    private void saveStudent(String name, String section, String expectedId,
                             boolean screenshotInput) throws Exception {
        onView(withId(R.id.etStudentName))
                .perform(scrollTo(), replaceText(name), closeSoftKeyboard());
        onView(withId(R.id.etSection))
                .perform(scrollTo(), replaceText(section), closeSoftKeyboard());
        if (screenshotInput) {
            Thread.sleep(500);
            takeScreenshot("input-screen");
        }
        onView(withId(R.id.btnSaveStudent)).perform(scrollTo(), click());
        waitForStatus("Saved successfully as " + expectedId);
    }

    /** Polls the status TextView until it contains the expected text. */
    private void waitForStatus(String expected) throws Exception {
        long deadline = System.currentTimeMillis() + TIMEOUT_MS;
        Throwable lastError = null;
        while (System.currentTimeMillis() < deadline) {
            try {
                onView(withId(R.id.tvStatus))
                        .check(matches(withText(containsString(expected))));
                return;
            } catch (AssertionError | RuntimeException e) {
                lastError = e;
                Thread.sleep(1_000);
            }
        }
        throw new AssertionError(
                "Status never showed '" + expected + "'", lastError);
    }

    /** Polls until a view with the exact text is displayed. */
    private void waitForText(String text) throws Exception {
        long deadline = System.currentTimeMillis() + TIMEOUT_MS;
        Throwable lastError = null;
        while (System.currentTimeMillis() < deadline) {
            try {
                onView(withText(text)).check(matches(isDisplayed()));
                return;
            } catch (AssertionError | RuntimeException e) {
                lastError = e;
                Thread.sleep(1_000);
            }
        }
        throw new AssertionError("Text never displayed: " + text, lastError);
    }

    private void takeScreenshot(String name) {
        try {
            Bundle args = InstrumentationRegistry.getArguments();
            String outputDir = args.getString("additionalTestOutputDir");
            File dir = outputDir != null
                    ? new File(outputDir)
                    : InstrumentationRegistry.getInstrumentation()
                            .getTargetContext().getExternalFilesDir(null);
            if (dir != null && !dir.exists()) {
                dir.mkdirs();
            }
            ScreenCapture capture = Screenshot.capture();
            capture.setName(name);
            capture.setFormat(Bitmap.CompressFormat.PNG);
            File screenshotFile = new File(dir, name + ".png");
            ScreenCaptureProcessor processor = screenCapture -> {
                try (FileOutputStream out =
                             new FileOutputStream(screenshotFile)) {
                    screenCapture.getBitmap()
                            .compress(Bitmap.CompressFormat.PNG, 100, out);
                }
                return screenshotFile.getAbsolutePath();
            };
            capture.process(Collections.singleton(processor));
        } catch (IOException e) {
            throw new AssertionError("Screenshot failed: " + name, e);
        }
    }
}
