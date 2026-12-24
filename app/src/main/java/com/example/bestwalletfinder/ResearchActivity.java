package com.example.bestwalletfinder;

import android.os.Bundle;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Locale;

public class ResearchActivity extends AppCompatActivity {
    private TextInputEditText targetInput;
    private TextView resultText;
    private final SecureRandom random = new SecureRandom();

    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_research);
        targetInput = findViewById(R.id.targetInput);
        resultText = findViewById(R.id.resultText);

        ((MaterialButton)findViewById(R.id.runSequential))
                .setOnClickListener(v -> runSequential());
        ((MaterialButton)findViewById(R.id.runRandom))
                .setOnClickListener(v -> runRandom());
        ((MaterialButton)findViewById(R.id.hashButton))
                .setOnClickListener(v -> runHash());
    }

    private int readTarget() {
        String value = targetInput.getText() == null ? "" :
                targetInput.getText().toString().trim();
        if (!value.matches("(?i)[0-9a-f]{1,4}")) {
            throw new IllegalArgumentException("Enter 1–4 hexadecimal characters (0000–ffff).");
        }
        return Integer.parseInt(value, 16);
    }

    private void runSequential() {
        try {
            int target = readTarget();
            long start = System.nanoTime();
            int attempts = 0;
            boolean found = false;
            for (int candidate = 0; candidate < 65536; candidate++) {
                attempts++;
                if (candidate == target) { found = true; break; }
            }
            showResult("Sequential search (synthetic 16-bit domain)\n" +
                    "Found: " + found + "\nAttempts: " + attempts +
                    "\nElapsed: " + ((System.nanoTime() - start) / 1_000_000.0) + " ms" +
                    "\nSearch-space coverage: " + percent(attempts, 65536) + "%");
        } catch (IllegalArgumentException e) { toast(e.getMessage()); }
    }

    private void runRandom() {
        try {
            int target = readTarget();
            boolean[] visited = new boolean[65536];
            int attempts = 0;
            boolean found = false;
            long start = System.nanoTime();
            while (attempts < 65536) {
                int candidate = random.nextInt(65536);
                if (visited[candidate]) continue;
                visited[candidate] = true;
                attempts++;
                if (candidate == target) { found = true; break; }
            }
            showResult("Random search without replacement (synthetic 16-bit domain)\n" +
                    "Found: " + found + "\nAttempts: " + attempts +
                    "\nElapsed: " + ((System.nanoTime() - start) / 1_000_000.0) + " ms" +
                    "\nSearch-space coverage: " + percent(attempts, 65536) + "%");
        } catch (IllegalArgumentException e) { toast(e.getMessage()); }
    }

    private void runHash() {
        try {
            int target = readTarget();
            String input = String.format(Locale.ROOT, "%04x", target);
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(input.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            StringBuilder hex = new StringBuilder();
            for (byte b : digest) hex.append(String.format(Locale.ROOT, "%02x", b & 0xff));
            showResult("SHA-256 of synthetic key " + input + "\n" + hex);
        } catch (Exception e) { toast("Unable to calculate hash."); }
    }

    private double percent(long a, long b) {
        return Math.round((a * 10000.0 / b)) / 100.0;
    }
    private void showResult(String text) { resultText.setText(text); }
    private void toast(String text) { Toast.makeText(this, text, Toast.LENGTH_LONG).show(); }
}
