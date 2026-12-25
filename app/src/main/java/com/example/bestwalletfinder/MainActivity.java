package com.example.bestwalletfinder;

import android.Manifest;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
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

    private static final String CHANNEL_ID = "wallet_transactions";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        createNotificationChannel();
        requestNotificationPermission();

        MaterialButton button = findViewById(R.id.openResearch);
        button.setOnClickListener(v -> startActivity(
                new Intent(this, ResearchActivity.class)));

        MaterialButton monitorButton =
                findViewById(R.id.openWalletMonitor);

        monitorButton.setOnClickListener(v -> startActivity(
                new Intent(this, WalletMonitorActivity.class)));

        startWalletMonitoring();
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    "تراکنش‌های جدید کیف پول",
                    NotificationManager.IMPORTANCE_DEFAULT
            );

            channel.setDescription(
                    "اعلان فعالیت جدید در کیف پول‌های ذخیره‌شده"
            );

            NotificationManager manager =
                    getSystemService(NotificationManager.class);

            manager.createNotificationChannel(channel);
        }
    }

    private void requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= 33 &&
                checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                        != PackageManager.PERMISSION_GRANTED) {

            requestPermissions(
                    new String[]{Manifest.permission.POST_NOTIFICATIONS},
                    1001
            );
        }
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
