package com.example.bestwalletfinder;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Set;

public class WalletMonitorActivity extends AppCompatActivity {

    private Spinner networkSpinner;
    private EditText addressInput;
    private LinearLayout walletList;
    private SharedPreferences prefs;

    private final String[] networks = {
            "Bitcoin", "Ethereum", "BNB Smart Chain",
            "Polygon", "Avalanche", "Arbitrum",
            "Optimism", "Base", "Tron", "Solana"
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_wallet_monitor);

        prefs = getSharedPreferences("wallet_monitor", Context.MODE_PRIVATE);

        networkSpinner = findViewById(R.id.monitorNetwork);
        addressInput = findViewById(R.id.monitorAddress);
        walletList = findViewById(R.id.walletList);

        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_item,
                networks
        );
        adapter.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item
        );
        networkSpinner.setAdapter(adapter);

        findViewById(R.id.addWalletButton).setOnClickListener(v -> addWallet());

        refreshWalletList();
    }

    private void addWallet() {
        String address = addressInput.getText().toString().trim();
        int network = networkSpinner.getSelectedItemPosition();

        if (!isValidAddress(network, address)) {
            addressInput.setError("آدرس با شبکه انتخاب‌شده سازگار نیست");
            return;
        }

        Set<String> saved = new HashSet<>(
                prefs.getStringSet("wallets", new HashSet<>())
        );

        String item = network + "|" + address;

        if (!saved.add(item)) {
            Toast.makeText(this, "این کیف پول قبلاً ذخیره شده است",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        prefs.edit().putStringSet("wallets", saved).apply();
        addressInput.setText("");
        refreshWalletList();

        Toast.makeText(this, "کیف پول ذخیره شد",
                Toast.LENGTH_SHORT).show();
    }

    private boolean isValidAddress(int network, String address) {
        if (network >= 1 && network <= 7) {
            return address.matches("(?i)^0x[0-9a-f]{40}$");
        }
        if (network == 8) {
            return address.matches("^T[1-9A-HJ-NP-Za-km-z]{33}$");
        }
        if (network == 9) {
            return address.matches("^[1-9A-HJ-NP-Za-km-z]{32,44}$");
        }
        if (network == 0) {
            return address.matches(
                    "^(bc1[ac-hj-np-z02-9]{11,87}|[13][a-km-zA-HJ-NP-Z1-9]{25,34})$"
            );
        }
        return false;
    }

    private void refreshWalletList() {
        walletList.removeAllViews();

        Set<String> saved = prefs.getStringSet(
                "wallets", new HashSet<>()
        );

        if (saved == null || saved.isEmpty()) {
            TextView empty = new TextView(this);
            empty.setText("هنوز کیف پولی ذخیره نشده است.");
            empty.setTextColor(0xFFFFFFFF);
            empty.setPadding(12, 20, 12, 20);
            walletList.addView(empty);
            return;
        }

        for (String item : new ArrayList<>(saved)) {
            String[] parts = item.split("\\|", 2);
            if (parts.length != 2) continue;

            int index = Integer.parseInt(parts[0]);
            String address = parts[1];

            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.VERTICAL);
            row.setPadding(12, 14, 12, 14);
            row.setBackgroundColor(0xFF172943);

            TextView info = new TextView(this);
            info.setText(networks[index] + "\n" + address);
            info.setTextColor(0xFFFFFFFF);
            info.setTextSize(13);
            info.setGravity(Gravity.RIGHT);
            row.addView(info);

            Button delete = new Button(this);
            delete.setText("حذف کیف پول");
            delete.setOnClickListener(v -> {
                Set<String> updated = new HashSet<>(
                        prefs.getStringSet("wallets", new HashSet<>())
                );
                updated.remove(item);
                prefs.edit().putStringSet("wallets", updated).apply();
                refreshWalletList();
            });
            row.addView(delete);

            LinearLayout.LayoutParams params =
                    new LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.MATCH_PARENT,
                            LinearLayout.LayoutParams.WRAP_CONTENT
                    );
            params.setMargins(0, 0, 0, 12);
            walletList.addView(row, params);
        }
    }
}
