package com.example.bestwalletfinder;

import android.Manifest;
import android.app.Notification;
import android.app.NotificationManager;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Build;

import androidx.annotation.NonNull;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.HashSet;
import java.util.Set;

public class WalletMonitorWorker extends Worker {

    private static final String CHANNEL_ID = "wallet_transactions";

    public WalletMonitorWorker(@NonNull Context context,
                               @NonNull WorkerParameters params) {
        super(context, params);
    }

    @NonNull
    @Override
    public Result doWork() {
        try {
            Context context = getApplicationContext();

            if (Build.VERSION.SDK_INT >= 33 &&
                    context.checkSelfPermission(
                    Manifest.permission.POST_NOTIFICATIONS)
                    != PackageManager.PERMISSION_GRANTED) {
                return Result.success();
            }

            NotificationManager manager =
                    (NotificationManager) context.getSystemService(
                    Context.NOTIFICATION_SERVICE);

            if (manager == null || !manager.areNotificationsEnabled()) {
                return Result.success();
            }

            SharedPreferences prefs = context.getSharedPreferences(
                    "wallet_monitor", Context.MODE_PRIVATE);

            SharedPreferences state = context.getSharedPreferences(
                    "wallet_monitor_state", Context.MODE_PRIVATE);

            Set<String> wallets = prefs.getStringSet("wallets", null);

            if (wallets == null || wallets.isEmpty()) {
                return Result.success();
            }

            for (String item : new HashSet<>(wallets)) {
                String[] parts = item.split("\\|", 2);

                if (parts.length != 2 || !"0".equals(parts[0])) {
                    continue;
                }

                String address = parts[1];
                String key = "btc_" + address;

                JSONArray txs = fetchTransactions(address);
                Set<String> current = new HashSet<>();

                for (int i = 0; i < txs.length(); i++) {
                    String txid = txs.getJSONObject(i).optString("txid", "");
                    if (!txid.isEmpty()) current.add(txid);
                }

                if (!state.getBoolean(key + "_ready", false)) {
                    state.edit()
                            .putStringSet(key + "_txids", current)
                            .putBoolean(key + "_ready", true)
                            .apply();
                    continue;
                }

                Set<String> previous = new HashSet<>(
                        state.getStringSet(key + "_txids", new HashSet<>()));

                for (int i = 0; i < txs.length(); i++) {
                    JSONObject tx = txs.getJSONObject(i);
                    String txid = tx.optString("txid", "");

                    if (txid.isEmpty() || previous.contains(txid)) {
                        continue;
                    }

                    String direction = getDirection(tx, address);
                    String shortId = txid.substring(0,
                            Math.min(12, txid.length()));

                    Notification notification;

                    if (Build.VERSION.SDK_INT >= 26) {
                        notification = new Notification.Builder(
                                context, CHANNEL_ID)
                                .setSmallIcon(android.R.drawable.stat_notify_sync)
                                .setContentTitle("تراکنش جدید Bitcoin")
                                .setContentText(direction + " | " + shortId)
                                .setStyle(new Notification.BigTextStyle()
                                        .bigText(direction + "\nشناسه: " + txid))
                                .setAutoCancel(true)
                                .build();
                    } else {
                        notification = new Notification.Builder(context)
                                .setSmallIcon(android.R.drawable.stat_notify_sync)
                                .setContentTitle("تراکنش جدید Bitcoin")
                                .setContentText(direction + " | " + shortId)
                                .setAutoCancel(true)
                                .build();
                    }

                    manager.notify(txid.hashCode(), notification);
                }

                state.edit().putStringSet(key + "_txids", current).apply();
            }

            return Result.success();

        } catch (Exception e) {
            return Result.retry();
        }
    }

    private JSONArray fetchTransactions(String address) throws Exception {
        URL url = new URL(
                "https://blockstream.info/api/address/" + address + "/txs");

        HttpURLConnection connection =
                (HttpURLConnection) url.openConnection();

        connection.setRequestMethod("GET");
        connection.setConnectTimeout(15000);
        connection.setReadTimeout(15000);

        try {
            if (connection.getResponseCode() != 200) {
                throw new Exception("Bitcoin API request failed");
            }

            StringBuilder result = new StringBuilder();

            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(connection.getInputStream()))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    result.append(line);
                }
            }

            return new JSONArray(result.toString());
        } finally {
            connection.disconnect();
        }
    }

    private String getDirection(JSONObject tx, String address) {
        boolean incoming = false;
        boolean outgoing = false;

        JSONArray inputs = tx.optJSONArray("vin");

        if (inputs != null) {
            for (int i = 0; i < inputs.length(); i++) {
                JSONObject input = inputs.optJSONObject(i);
                if (input == null) continue;

                JSONObject prevout = input.optJSONObject("prevout");

                if (prevout != null && address.equals(
                        prevout.optString("scriptpubkey_address"))) {
                    outgoing = true;
                }
            }
        }

        JSONArray outputs = tx.optJSONArray("vout");

        if (outputs != null) {
            for (int i = 0; i < outputs.length(); i++) {
                JSONObject output = outputs.optJSONObject(i);

                if (output != null && address.equals(
                        output.optString("scriptpubkey_address"))) {
                    incoming = true;
                }
            }
        }

        if (incoming && outgoing) return "تراکنش ورودی و خروجی";
        if (incoming) return "تراکنش ورودی";
        if (outgoing) return "تراکنش خروجی";
        return "فعالیت مرتبط با کیف پول";
    }
}
