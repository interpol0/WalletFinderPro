package com.example.bestwalletfinder;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.ProgressBar;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.math.RoundingMode;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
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

    private final String[] networks = {
            "Bitcoin", "Ethereum", "BNB Smart Chain",
            "Polygon", "Avalanche", "Arbitrum",
            "Optimism", "Base", "Tron", "Solana"
    };

    private final String[] titles = {
            "آدرس عمومی بیت‌کوین", "آدرس عمومی اتریوم",
            "آدرس عمومی BNB Smart Chain", "آدرس عمومی پالیگان",
            "آدرس عمومی آوالانچ", "آدرس عمومی آربیتروم",
            "آدرس عمومی آپتیمیزم", "آدرس عمومی بیس",
            "آدرس عمومی ترون", "آدرس عمومی سولانا"
    };

    private final String[] hints = {
            "آدرس BTC را وارد کنید", "آدرس ETH را وارد کنید",
            "آدرس BNB را وارد کنید", "آدرس Polygon را وارد کنید",
            "آدرس Avalanche را وارد کنید", "آدرس Arbitrum را وارد کنید",
            "آدرس Optimism را وارد کنید", "آدرس Base را وارد کنید",
            "آدرس TRON را وارد کنید", "آدرس Solana را وارد کنید"
    };

    private final String[] coins = {
            "BTC", "ETH", "BNB", "POL",
            "AVAX", "ETH", "ETH", "ETH", "TRX", "SOL"
    };

    private final String[] rpcUrls = {
            "",
            "https://ethereum-rpc.publicnode.com",
            "https://bsc-rpc.publicnode.com",
            "https://polygon-bor-rpc.publicnode.com",
            "https://avalanche-c-chain-rpc.publicnode.com",
            "https://arbitrum-one-rpc.publicnode.com",
            "https://optimism-rpc.publicnode.com",
            "https://base-rpc.publicnode.com",
            "",
            "https://api.mainnet-beta.solana.com"
    };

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

        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_item,
                networks
        );
        adapter.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item
        );
        networkSpinner.setAdapter(adapter);

        networkSpinner.setOnItemSelectedListener(
                new AdapterView.OnItemSelectedListener() {
                    @Override
                    public void onItemSelected(
                            AdapterView<?> parent,
                            View view,
                            int position,
                            long id) {
                        updateAddressLabels(position);
                    }

                    @Override
                    public void onNothingSelected(AdapterView<?> parent) {
                    }
                }
        );

        searchButton.setOnClickListener(v -> startSearch());
    }

    private void updateAddressLabels(int position) {
        addressInputLayout.setHint(titles[position]);
        targetInput.setHint(hints[position]);

        String[] names = {
                "بیت‌کوین", "اتریوم", "BNB", "پالیگان",
                "آوالانچ", "آربیتروم", "آپتیمیزم", "بیس",
                "ترون", "سولانا"
        };

        searchButton.setText("بررسی آدرس " + names[position]);
    }

    private void startSearch() {
        String address = targetInput.getText() == null
                ? ""
                : targetInput.getText().toString().trim();

        int network = networkSpinner.getSelectedItemPosition();

        if (address.isEmpty()) {
            targetInput.setError("آدرس عمومی را وارد کنید");
            return;
        }

        if (!isValidAddress(network, address)) {
            targetInput.setError("قالب آدرس با شبکه انتخاب‌شده سازگار نیست");
            return;
        }

        searchButton.setEnabled(false);
        searchProgress.setVisibility(View.VISIBLE);
        resultText.setText("در حال دریافت اطلاعات واقعی بلاکچین...");

        executor.execute(() -> {
            try {
                String result;

                switch (network) {
                    case 0:
                        result = searchBitcoin(address);
                        break;
                    case 1:
                    case 2:
                    case 3:
                    case 4:
                    case 5:
                    case 6:
                    case 7:
                        result = searchEvm(network, address);
                        break;
                    case 8:
                        result = searchTron(address);
                        break;
                    case 9:
                        result = searchSolana(address);
                        break;
                    default:
                        throw new Exception("شبکه انتخاب‌شده پشتیبانی نمی‌شود");
                }

                mainHandler.post(() -> showResult(result));

            } catch (Exception e) {
                String message = e.getMessage();
                if (message == null || message.trim().isEmpty()) {
                    message = "خطای نامشخص در دریافت اطلاعات";
                }

                String error = "دریافت اطلاعات ناموفق بود:\n\n" + message;
                mainHandler.post(() -> showResult(error));
            }
        });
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

    private String searchBitcoin(String address) throws Exception {
        JSONObject data = new JSONObject(
                httpGet("https://blockstream.info/api/address/" + address)
        );

        JSONObject chain = data.getJSONObject("chain_stats");
        JSONObject mempool = data.getJSONObject("mempool_stats");

        long received = chain.getLong("funded_txo_sum")
                + mempool.getLong("funded_txo_sum");

        long spent = chain.getLong("spent_txo_sum")
                + mempool.getLong("spent_txo_sum");

        long balance = received - spent;

        int transactions = chain.getInt("tx_count")
                + mempool.getInt("tx_count");

        return "نتیجه بررسی واقعی بیت‌کوین\n\n"
                + "آدرس:\n" + address + "\n\n"
                + "موجودی: "
                + String.format(Locale.US, "%.8f BTC",
                balance / 100000000.0) + "\n\n"
                + "موجودی ساتوشی: "
                + String.format(Locale.US, "%,d", balance) + "\n\n"
                + "تعداد تراکنش‌ها: " + transactions
                + "\n\nارزش تقریبی دلاری: "
                + usdLine(
                        BigDecimal.valueOf(balance).movePointLeft(8), "BTC")
                + "\n\nمنبع: Blockstream API";
    }

    private String searchEvm(int network, String address)
            throws Exception {

        String balanceHex = evmCall(
                network,
                "eth_getBalance",
                new JSONArray()
                        .put(address)
                        .put("latest")
        );

        String nonceHex = evmCall(
                network,
                "eth_getTransactionCount",
                new JSONArray()
                        .put(address)
                        .put("latest")
        );

        BigInteger wei = new BigInteger(balanceHex.substring(2), 16);

        BigDecimal balance = new BigDecimal(wei)
                .divide(new BigDecimal("1000000000000000000"),
                        18, RoundingMode.DOWN);

        BigInteger nonce = new BigInteger(nonceHex.substring(2), 16);


        StringBuilder report = new StringBuilder();
        report.append("نتیجه بررسی واقعی ")
                .append(networks[network])
                .append("\n\nآدرس:\n")
                .append(address)
                .append("\n\nموجودی: ")
                .append(balance.stripTrailingZeros().toPlainString())
                .append(" ").append(coins[network])
                .append("\n\nتعداد تراکنش‌های خروجی ثبت‌شده (Nonce): ")
                .append(nonce);

        report.append("\n\nارزش تقریبی دلاری: ")
                .append(usdLine(balance, coins[network]));

        report.append("\n\nتوکن‌های پایدار شناخته‌شده:");
        appendStablecoinBalances(report, network, address);

        report.append("\n\nمنبع: RPC شبکه ").append(networks[network]);
        return report.toString();

    }


    private void appendStablecoinBalances(
            StringBuilder report,
            int network,
            String address) {

        String usdt = null;
        String usdc = null;

        switch (network) {
            case 1:
                usdt = "0xdAC17F958D2ee523a2206206994597C13D831ec7";
                usdc = "0xA0b86991c6218b36c1d19D4a2e9Eb0cE3606eB48";
                break;
            case 2:
                usdt = "0x55d398326f99059fF775485246999027B3197955";
                usdc = "0x8AC76a51cc950d9822D68b83fE1Ad97B32Cd580d";
                break;
            case 3:
                usdt = "0xc2132D05D31c914a87C6611C10748AEb04B58e8F";
                usdc = "0x3c499c542cEF5E3811e1192ce70d8cC03d5c3359";
                break;
            case 4:
                usdt = "0x9702230A8Ea53601f5cD2dc00fDBc13d4dF4A8c7";
                usdc = "0xB97EF9Ef8734C71904D8002F8b6Bc66Dd9c48a6E";
                break;
            case 5:
                usdt = "0xFd086bC7CD5C481DCC9C85ebE478A1C0b69FCbb9";
                usdc = "0xaf88d065e77c8cC2239327C5EDb3A432268e5831";
                break;
            case 6:
                usdt = "0x94b008aA00579c1307B0EF2c499aD98a8ce58e58";
                usdc = "0x0b2C639c533813f4Aa9D7837CAf62653d097Ff85";
                break;
            case 7:
                usdt = "0xfde4C96c8593536E31F229EA8f37b2ADa2699bb2";
                usdc = "0x833589fCD6eDb6E08f4c7C32D4f71b54bdA02913";
                break;
        }

        if (usdt == null || usdc == null) {
            report.append("\nتوکن شناخته‌شده‌ای برای این شبکه تعریف نشده است.");
            return;
        }

        appendErc20Balance(report, network, address, "USDT", usdt);
        appendErc20Balance(report, network, address, "USDC", usdc);

        report.append("\nارزش دلاری استیبل‌کوین‌ها تقریبی و بر مبنای قیمت یک دلار محاسبه می‌شود.");
    }

    private void appendErc20Balance(
            StringBuilder report,
            int network,
            String walletAddress,
            String tokenName,
            String contractAddress) {

        try {
            String encodedAddress =
                    "000000000000000000000000"
                    + walletAddress.substring(2).toLowerCase(Locale.US);

            String balanceHex = evmCall(
                    network,
                    "eth_call",
                    new JSONArray()
                            .put(new JSONObject()
                                    .put("to", contractAddress)
                                    .put("data", "0x70a08231" + encodedAddress))
                            .put("latest")
            );

            String decimalsHex = evmCall(
                    network,
                    "eth_call",
                    new JSONArray()
                            .put(new JSONObject()
                                    .put("to", contractAddress)
                                    .put("data", "0x313ce567"))
                            .put("latest")
            );

            BigInteger raw = new BigInteger(balanceHex.substring(2), 16);
            int decimals = new BigInteger(decimalsHex.substring(2), 16).intValueExact();

            if (decimals < 0 || decimals > 36) {
                throw new Exception("تعداد اعشار نامعتبر است");
            }

            BigDecimal amount = new BigDecimal(raw).movePointLeft(decimals);

            report.append("\n")
                    .append(tokenName)
                    .append(": ")
                    .append(amount.stripTrailingZeros().toPlainString())
                    .append(" (~$")
                    .append(amount.setScale(2, RoundingMode.HALF_UP).toPlainString())
                    .append(")");

        } catch (Exception e) {
            report.append("\n")
                    .append(tokenName)
                    .append(": دریافت ناموفق - ")
                    .append(e.getClass().getSimpleName());
        }
    }

    private String evmCall(
            int network,
            String method,
            JSONArray params
    ) throws Exception {

        JSONObject request = new JSONObject();
        request.put("jsonrpc", "2.0");
        request.put("id", 1);
        request.put("method", method);
        request.put("params", params);

        JSONObject response = new JSONObject(
                httpPost(rpcUrls[network], request.toString())
        );

        if (response.has("error")) {
            throw new Exception(
                    response.getJSONObject("error").optString(
                            "message", "خطای RPC شبکه"
                    )
            );
        }

        String value = response.optString("result", "");

        if (value.isEmpty() || value.equals("null")) {
            throw new Exception("پاسخ RPC فاقد نتیجه معتبر است");
        }

        return value;
    }

    private String usdLine(BigDecimal amount, String symbol) {
        try {
            String id;
            switch (symbol) {
                case "BTC": id = "bitcoin"; break;
                case "ETH": id = "ethereum"; break;
                case "BNB": id = "binancecoin"; break;
                case "POL": id = "polygon-ecosystem-token"; break;
                case "AVAX": id = "avalanche-2"; break;
                case "TRX": id = "tron"; break;
                default: return "قیمت این ارز در دسترس نیست";
            }

            String url = "https://api.coingecko.com/api/v3/simple/price"
                    + "?ids=" + id + "&vs_currencies=usd";

            JSONObject data = new JSONObject(httpGet(url));
            BigDecimal price = new BigDecimal(
                    data.getJSONObject(id).getString("usd")
            );

            BigDecimal value = amount.multiply(price);
            return "$" + value.setScale(2, RoundingMode.HALF_UP)
                    .toPlainString();

        } catch (Exception e) {
            return "قیمت فعلاً در دسترس نیست";
        }
    }

    private String searchSolana(String address) throws Exception {
        JSONObject request = new JSONObject();
        request.put("jsonrpc", "2.0");
        request.put("id", 1);
        request.put("method", "getBalance");

        JSONArray params = new JSONArray();
        params.put(address);

        JSONObject options = new JSONObject();
        options.put("commitment", "confirmed");
        params.put(options);

        request.put("params", params);

        JSONObject response = new JSONObject(
                httpPost(rpcUrls[9], request.toString())
        );

        if (response.has("error")) {
            throw new Exception(
                    response.getJSONObject("error").optString(
                            "message", "خطای RPC سولانا"
                    )
            );
        }

        long lamports = response.getJSONObject("result")
                .getLong("value");

        BigDecimal sol = BigDecimal.valueOf(lamports)
                .divide(new BigDecimal("1000000000"),
                        9, RoundingMode.DOWN);

        return "نتیجه بررسی واقعی Solana\n\n"
                + "آدرس:\n" + address + "\n\n"
                + "موجودی: "
                + sol.stripTrailingZeros().toPlainString()
                + " SOL\n\n"
                + "واحد خام: "
                + String.format(Locale.US, "%,d", lamports)
                + " Lamports\n\n"
                + "منبع: Solana Mainnet RPC";
    }

    private String searchTron(String address) throws Exception {
        String response = httpGet(
                "https://api.trongrid.io/v1/accounts/" + address
        );

        JSONObject data = new JSONObject(response);
        JSONArray accounts = data.optJSONArray("data");

        long sun = 0;

        if (accounts != null && accounts.length() > 0) {
            sun = accounts.getJSONObject(0).optLong("balance", 0);
        }

        BigDecimal trx = BigDecimal.valueOf(sun)
                .divide(new BigDecimal("1000000"),
                        6, RoundingMode.DOWN);

        return "نتیجه بررسی واقعی TRON\n\n"
                + "آدرس:\n" + address + "\n\n"
                + "موجودی: "
                + trx.stripTrailingZeros().toPlainString()
                + " TRX\n\n"
                + "موجودی Sun: "
                + String.format(Locale.US, "%,d", sun)
                + "\n\nارزش تقریبی دلاری: " + usdLine(trx, "TRX")
                + "\n\nمنبع: TronGrid API\n"
                + "توجه: در صورت محدودیت دسترسی سرویس، "
                + "ممکن است درخواست ناموفق شود.";
    }

    private String httpGet(String urlString) throws Exception {
        HttpURLConnection connection = null;

        try {
            connection = (HttpURLConnection)
                    new URL(urlString).openConnection();

            connection.setRequestMethod("GET");
            connection.setConnectTimeout(20000);
            connection.setReadTimeout(20000);
            connection.setRequestProperty("Accept", "application/json");

            return readResponse(connection);

        } finally {
            if (connection != null) {
                connection.disconnect();
            }
        }
    }

    private String httpPost(String urlString, String body)
            throws Exception {

        HttpURLConnection connection = null;

        try {
            connection = (HttpURLConnection)
                    new URL(urlString).openConnection();

            connection.setRequestMethod("POST");
            connection.setConnectTimeout(20000);
            connection.setReadTimeout(20000);
            connection.setDoOutput(true);
            connection.setRequestProperty(
                    "Content-Type", "application/json"
            );
            connection.setRequestProperty(
                    "Accept", "application/json"
            );

            try (OutputStream output = connection.getOutputStream()) {
                output.write(body.getBytes(StandardCharsets.UTF_8));
            }

            return readResponse(connection);

        } finally {
            if (connection != null) {
                connection.disconnect();
            }
        }
    }

    private String readResponse(HttpURLConnection connection)
            throws Exception {

        int code = connection.getResponseCode();

        InputStream stream = code >= 200 && code < 300
                ? connection.getInputStream()
                : connection.getErrorStream();

        StringBuilder response = new StringBuilder();

        if (stream != null) {
            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(
                            stream, StandardCharsets.UTF_8))) {

                String line;
                while ((line = reader.readLine()) != null) {
                    response.append(line);
                }
            }
        }

        if (code < 200 || code >= 300) {
            throw new Exception(
                    "خطای HTTP " + code + ": "
                            + response
            );
        }

        return response.toString();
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
