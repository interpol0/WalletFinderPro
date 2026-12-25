package com.example.bestwalletfinder;

import android.content.Intent;
import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;
import androidx.work.Constraints;
import androidx.work.ExistingPeriodicWorkPolicy;
import androidx.work.NetworkType;
import androidx.work.PeriodicWorkRequest;
import androidx.work.WorkManager;

import com.google.android.material.button.MaterialButton;

import java.util.concurrent.TimeUnit;

public class MainActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        MaterialButton button = findViewById(R.id.openResearch);
        button.setOnClickListener(v -> startActivity(
                new Intent(this, ResearchActivity.class)));

        MaterialButton monitorButton =
                findViewById(R.id.openWalletMonitor);

        monitorButton.setOnClickListener(v -> startActivity(
                new Intent(this, WalletMonitorActivity.class)));

        startWalletMonitoring();
    }

    private void startWalletMonitoring() {
        Constraints constraints = new Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build();

        PeriodicWorkRequest monitorRequest =
                new PeriodicWorkRequest.Builder(
                        WalletMonitorWorker.class,
                        15,
                        TimeUnit.MINUTES
                )
                .setConstraints(constraints)
                .build();

        WorkManager.getInstance(getApplicationContext())
                .enqueueUniquePeriodicWork(
                        "wallet_monitor_periodic",
                        ExistingPeriodicWorkPolicy.KEEP,
                        monitorRequest
                );
    }
}
