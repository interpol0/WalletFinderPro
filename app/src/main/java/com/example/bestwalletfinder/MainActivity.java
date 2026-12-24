package com.example.bestwalletfinder;

import android.content.Intent;
import android.os.Bundle;
import androidx.appcompat.app.AppCompatActivity;
import com.google.android.material.button.MaterialButton;

public class MainActivity extends AppCompatActivity {
    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        MaterialButton button = findViewById(R.id.openResearch);
        button.setOnClickListener(v -> startActivity(
                new Intent(this, ResearchActivity.class)));
    }
}
