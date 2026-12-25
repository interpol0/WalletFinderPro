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
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

public class WalletMonitorWorker extends Worker {

    private static final String CHANNEL_ID = "wallet_transactions";
    private static final int LIMIT = 50;

    public WalletMonitorWorker(
            @NonNull Context context,
            @NonNull WorkerParameters params) {
        super(context, params);
    }

    @NonNull
    @Override
    public Result doWork() {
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

        boolean retryNeeded = false;

        for (String item : new HashSet<>(wallets)) {
            String[] parts = item.split("\\|", 2);

            if (parts.length != 2) continue;

            try {
                int network = Integer.parseInt(parts[0]);
                String address = parts[1];

                Map<String, String> transactions;

                if (network == 0) {
                    transactions = fetchBitcoin(address);
                } else if (network == 1) {
                    transactions = fetchEvm(address, 1);
                } else if (network == 4) {
                    transactions = fetchEvm(address, 43114);
                } else {
                    continue;
                }

                String key = "network_" + network + "_" + address;
                Set<String> current = new HashSet<>(
                        transactions.keySet());

                if (!state.getBoolean(key + "_ready", false)) {
                    state.edit()
                            .putStringSet(key + "_txids", current)
                            .putBoolean(key + "_ready", true)
                            .apply();
                    continue;
                }

                Set<String> previous = new HashSet<>(
                        state.getStringSet(
                                key + "_txids", new HashSet<>()));

                for (Map.Entry<String, String> tx :
                        transactions.entrySet()) {

                    String txid = tx.getKey();

                    if (txid.isEmpty() || previous.contains(txid)) {
                        continue;
                    }

                    sendNotification(
                            manager,
                            context,
                            networkName(network),
                            tx.getValue(),
                            txid
                    );
                }

                state.edit()
                        .putStringSet(key + "_txids", current)
                        .apply();

            } catch (Exception e) {
                retryNeeded = true;
            }
        }

        return retryNeeded ? Result.retry() : Result.success();
    }

    private Map<String, String> fetchBitcoin(String address)
            throws Exception {

        String url = "https://blockstream.info/api/address/"
                + address + "/txs";

        JSONArray txs = new JSONArray(httpGet(url));

        Map<String, String> result = new HashMap<>();

        for (int i = 0; i < txs.length(); i++) {
            JSONObject tx = txs.getJSONObject(i);

            String txid = tx.optString("txid", "");

            if (!txid.isEmpty()) {
                result.put(
                        txid,
                        getBitcoinDirection(tx, address)
                );
            }
        }

        return result;
    }

    private Map<String, String> fetchEvm(
            String address, int chainId) throws Exception {

        String base = "https://api.routescan.io/v2/network/"
                + "mainnet/evm/" + chainId + "/etherscan/api";

        String common = "?module=account&address=" + address
                + "&page=1&offset=" + LIMIT + "&sort=desc";

        Map<String, String> result = new HashMap<>();

        JSONArray normal = fetchEvmList(
                base + common + "&action=txlist");

        addEvmTransactions(result, normal, address);

        JSONArray tokens = fetchEvmList(
                base + common + "&action=tokentx");

        addEvmTransactions(result, tokens, address);

        return result;
    }

    private JSONArray fetchEvmList(String url) throws Exception {
        JSONObject response = new JSONObject(httpGet(url));

        String status = response.optString("status", "");

        if ("1".equals(status)) {
            return response.optJSONArray("result") != null
                    ? response.getJSONArray("result")
                    : new JSONArray();
        }

        String message = response.optString("message", "");
        String result = response.optString("result", "");

        if (message.toLowerCase().contains("no transactions")
                || result.toLowerCase().contains("no transactions")) {
            return new JSONArray();
        }

        if ("0".equals(status) && response.isNull("result")) {
            return new JSONArray();
        }

        throw new Exception("EVM history API error: " + message);
    }

    private void addEvmTransactions(
            Map<String, String> result,
            JSONArray txs,
            String address) {

        for (int i = 0; i < txs.length(); i++) {
            JSONObject tx = txs.optJSONObject(i);
            if (tx == null) continue;

            String hash = tx.optString("hash", "");
            String from = tx.optString("from", "");
            String to = tx.optString("to", "");

            if (hash.isEmpty()) continue;

            boolean incoming = address.equalsIgnoreCase(to);
            boolean outgoing = address.equalsIgnoreCase(from);

            String direction;

            if (incoming && outgoing) {
                direction = "تراکنش ورودی و خروجی";
            } else if (incoming) {
                direction = "تراکنش ورودی";
            } else if (outgoing) {
                direction = "تراکنش خروجی";
            } else {
                direction = "فعالیت مرتبط با کیف پول";
            }

            String old = result.get(hash);

            if (old != null && !old.equals(direction)) {
                direction = "تراکنش ورودی و خروجی";
            }

            result.put(hash, direction);
        }
    }

    private String httpGet(String address) throws Exception {
        HttpURLConnection connection =
                (HttpURLConnection) new URL(address).openConnection();

        connection.setRequestMethod("GET");
        connection.setConnectTimeout(15000);
        connection.setReadTimeout(20000);
        connection.setRequestProperty("Accept", "application/json");
        connection.setRequestProperty(
                "User-Agent", "WalletFinderPro/1.1");

        try {
            int code = connection.getResponseCode();

            if (code != 200) {
                throw new Exception("HTTP error: " + code);
            }

            StringBuilder response = new StringBuilder();

            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(
                            connection.getInputStream()))) {

                String line;

                while ((line = reader.readLine()) != null) {
                    response.append(line);
                }
            }

            return response.toString();

        } finally {
            connection.disconnect();
        }
    }

    private String getBitcoinDirection(
            JSONObject tx, String address) {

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

    private String networkName(int network) {
        switch (network) {
            case 0: return "Bitcoin";
            case 1: return "Ethereum";
            case 4: return "Avalanche";
            default: return "Blockchain";
        }
    }

    private void sendNotification(
            NotificationManager manager,
            Context context,
            String network,
            String direction,
            String txid) {

        String shortId = txid.substring(
                0, Math.min(12, txid.length()));

        Notification notification;

        if (Build.VERSION.SDK_INT >= 26) {
            notification = new Notification.Builder(
                    context, CHANNEL_ID)
                    .setSmallIcon(
                            android.R.drawable.stat_notify_sync)
                    .setContentTitle("تراکنش جدید " + network)
                    .setContentText(direction + " | " + shortId)
                    .setStyle(new Notification.BigTextStyle()
                            .bigText(
                                    direction + "\nشناسه تراکنش:\n"
                                            + txid))
                    .setAutoCancel(true)
                    .build();
        } else {
            notification = new Notification.Builder(context)
                    .setSmallIcon(
                            android.R.drawable.stat_notify_sync)
                    .setContentTitle("تراکنش جدید " + network)
                    .setContentText(direction + " | " + shortId)
                    .setAutoCancel(true)
                    .build();
        }

        manager.notify(txid.hashCode(), notification);
    }
}
