package com.example.bestwalletfinder;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.ArrayAdapter;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class ResearchActivity extends AppCompatActivity {

    private TextInputEditText targetInput;
    private TextView resultText;
    private ProgressBar searchProgress;
    private MaterialButton searchButton;
    private Spinner networkSpinner;
    private TextInputLayout addressInputLayout;

    private final ExecutorService executor =
            Executors.newSingleThreadExecutor();

    private final Handler mainHandler =
            new Handler(Looper.getMainLooper());

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_research);

        targetInput = findViewById(R.id.targetInput);
        resultText = findViewById(R.id.resultText);
        searchProgress = findViewById(R.id.searchProgress);
        searchButton = findViewById(R.id.searchBitcoinButton);

        networkSpinner = findViewById(R.id.networkSpinner);
        addressInputLayout = findViewById(R.id.addressInputLayout);
        String[] networks = {
                "Bitcoin",
                "Ethereum",
                "BNB Smart Chain",
                "Polygon",
                "Avalanche",
                "Arbitrum",
                "Optimism",
                "Base",
                "Tron",
                "Solana"
        };
        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this, android.R.layout.simple_spinner_item, networks);
        adapter.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item);
        networkSpinner.setAdapter(adapter);


        networkSpinner.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(android.widget.AdapterView<?> parent, View view, int position, long id) {
                updateAddressLabels(position);
            }

            @Override
            public void onNothingSelected(android.widget.AdapterView<?> parent) {
            }
        });

        searchButton.setOnClickListener(v -> {
            if (networkSpinner.getSelectedItemPosition() != 0) {
                resultText.setText("این شبکه هنوز فعال نشده است. فعلاً فقط Bitcoin قابل بررسی است.");
                return;
            }
            searchBitcoin();
        });
    }


    private void updateAddressLabels(int position) {
        String[] titles = {
            "آدرس عمومی بیت‌کوین", "آدرس عمومی اتریوم",
            "آدرس عمومی BNB Smart Chain", "آدرس عمومی پالیگان",
            "آدرس عمومی آوالانچ", "آدرس عمومی آربیتروم",
            "آدرس عمومی آپتیمیزم", "آدرس عمومی بیس",
            "آدرس عمومی ترون", "آدرس عمومی سولانا"
        };

        String[] hints = {
            "آدرس BTC را وارد کنید", "آدرس ETH را وارد کنید",
            "آدرس BNB را وارد کنید", "آدرس Polygon را وارد کنید",
            "آدرس Avalanche را وارد کنید", "آدرس Arbitrum را وارد کنید",
            "آدرس Optimism را وارد کنید", "آدرس Base را وارد کنید",
            "آدرس TRON را وارد کنید", "آدرس Solana را وارد کنید"
        };

        String[] names = {
            "بیت‌کوین", "اتریوم", "BNB", "پالیگان", "آوالانچ",
            "آربیتروم", "آپتیمیزم", "بیس", "ترون", "سولانا"
        };

        addressInputLayout.setHint(titles[position]);
        targetInput.setHint(hints[position]);
        searchButton.setText("بررسی آدرس " + names[position]);
    }

    private void searchBitcoin() {
        String address = targetInput.getText() == null
                ? ""
                : targetInput.getText().toString().trim();

        if (address.isEmpty()) {
            targetInput.setError("آدرس بیت‌کوین را وارد کنید");
            return;
        }

        if (address.length() < 26 || address.length() > 90) {
            targetInput.setError("طول آدرس صحیح نیست");
            return;
        }

        searchButton.setEnabled(false);
        searchProgress.setVisibility(View.VISIBLE);
        resultText.setText("در حال دریافت اطلاعات بلاکچین...");

        executor.execute(() -> {
            try {
                String apiUrl =
                        "https://blockstream.info/api/address/" + address;

                URL url = new URL(apiUrl);
                HttpURLConnection connection =
                        (HttpURLConnection) url.openConnection();

                connection.setRequestMethod("GET");
                connection.setConnectTimeout(15000);
                connection.setReadTimeout(15000);

                int responseCode = connection.getResponseCode();

                if (responseCode != 200) {
                    throw new Exception(
                            "آدرس نامعتبر است یا سرویس پاسخ مناسبی نداد. کد: "
                                    + responseCode);
                }

                StringBuilder response = new StringBuilder();

                try (InputStream input = connection.getInputStream();
                     BufferedReader reader = new BufferedReader(
                             new InputStreamReader(input))) {

                    String line;
                    while ((line = reader.readLine()) != null) {
                        response.append(line);
                    }
                } finally {
                    connection.disconnect();
                }

                JSONObject data =
                        new JSONObject(response.toString());

                JSONObject chain =
                        data.getJSONObject("chain_stats");

                JSONObject mempool =
                        data.getJSONObject("mempool_stats");

                long received =
                        chain.getLong("funded_txo_sum")
                        + mempool.getLong("funded_txo_sum");

                long spent =
                        chain.getLong("spent_txo_sum")
                        + mempool.getLong("spent_txo_sum");

                long balanceSats = received - spent;

                double balanceBTC = balanceSats / 100000000.0;

                int transactions =
                        chain.getInt("tx_count")
                        + mempool.getInt("tx_count");

                String result = String.format(
                        Locale.US,
                        "نتیجه بررسی کیف پول بیت‌کوین\n\n"
                        + "آدرس:\n%s\n\n"
                        + "موجودی: %.8f BTC\n\n"
                        + "موجودی ساتوشی: %,d\n\n"
                        + "تعداد تراکنش‌ها: %d\n\n"
                        + "وضعیت: اطلاعات با موفقیت دریافت شد",
                        address,
                        balanceBTC,
                        balanceSats,
                        transactions
                );

                mainHandler.post(() -> showResult(result));

            } catch (Exception e) {
                String message = e.getMessage();

                if (message == null) {
                    message = "خطای نامشخص در دریافت اطلاعات";
                }

                String error = "دریافت اطلاعات ناموفق بود:\n\n" + message;

                mainHandler.post(() -> showResult(error));

            }
        });
    }

    private void showResult(String result) {
        resultText.setText(result);
        searchProgress.setVisibility(View.GONE);
        searchButton.setEnabled(true);
    }

    @Override
    protected void onDestroy() {
        executor.shutdownNow();
        super.onDestroy();
    }
}
