package com.example.bestwalletfinder;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.firebase.auth.FirebaseAuth;

public class LoginActivity extends AppCompatActivity {

    private FirebaseAuth auth;
    private EditText emailInput;
    private EditText passwordInput;

    private final int background = Color.rgb(8, 15, 32);
    private final int accent = Color.rgb(0, 210, 220);
    private final int white = Color.WHITE;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        auth = FirebaseAuth.getInstance();

        if (auth.getCurrentUser() != null) {
            openMain();
            return;
        }

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(background);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER_HORIZONTAL);
        root.setPadding(28, 32, 28, 32);
        root.setLayoutDirection(ViewGroup.LAYOUT_DIRECTION_RTL);
        root.setBackgroundColor(background);

        TextView title = new TextView(this);
        title.setText("WalletFinderPro");
        title.setTextColor(accent);
        title.setTextSize(28);
        title.setGravity(Gravity.CENTER);
        title.setPadding(0, 20, 0, 12);
        root.addView(title);

        TextView subtitle = new TextView(this);
        subtitle.setText("ورود امن به حساب کاربری");
        subtitle.setTextColor(white);
        subtitle.setTextSize(17);
        subtitle.setGravity(Gravity.CENTER);
        subtitle.setPadding(0, 0, 0, 35);
        root.addView(subtitle);

        emailInput = new EditText(this);
        emailInput.setSingleLine(true);
        emailInput.setLayoutDirection(ViewGroup.LAYOUT_DIRECTION_LTR);
        emailInput.setGravity(Gravity.CENTER_VERTICAL | Gravity.RIGHT);
        emailInput.setTextSize(16);
        emailInput.setHint("ایمیل");
        emailInput.setTextColor(white);
        emailInput.setHintTextColor(Color.LTGRAY);
        emailInput.setInputType(InputType.TYPE_CLASS_TEXT |
                InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
        emailInput.setPadding(18, 12, 18, 12);
        emailInput.setBackgroundTintList(
                android.content.res.ColorStateList.valueOf(accent));
        root.addView(emailInput, new LinearLayout.LayoutParams(
                -1, 58));

        passwordInput = new EditText(this);
        passwordInput.setSingleLine(true);
        passwordInput.setLayoutDirection(ViewGroup.LAYOUT_DIRECTION_LTR);
        passwordInput.setGravity(Gravity.CENTER_VERTICAL | Gravity.RIGHT);
        passwordInput.setTextSize(16);
        passwordInput.setHint("رمز عبور (حداقل ۶ کاراکتر)");
        passwordInput.setTextColor(white);
        passwordInput.setHintTextColor(Color.LTGRAY);
        passwordInput.setInputType(InputType.TYPE_CLASS_TEXT |
                InputType.TYPE_TEXT_VARIATION_PASSWORD);
        passwordInput.setPadding(18, 12, 18, 12);
        passwordInput.setBackgroundTintList(
                android.content.res.ColorStateList.valueOf(accent));

        LinearLayout.LayoutParams passwordParams =
                new LinearLayout.LayoutParams(-1, 58);
        passwordParams.topMargin = 18;
        root.addView(passwordInput, passwordParams);

        MaterialButton loginButton = button("ورود به حساب");
        root.addView(loginButton);
        loginButton.setOnClickListener(v -> signIn());

        MaterialButton registerButton = button("ساخت حساب جدید");
        root.addView(registerButton);
        registerButton.setOnClickListener(v -> register());

        MaterialButton resetButton = button("بازیابی رمز عبور");
        root.addView(resetButton);
        resetButton.setOnClickListener(v -> resetPassword());

        scroll.addView(root, new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT));
        setContentView(scroll);
    }

    private MaterialButton button(String text) {
        MaterialButton b = new MaterialButton(this);
        b.setText(text);
        b.setTextSize(15);
        b.setTextColor(Color.BLACK);
        b.setBackgroundTintList(
                android.content.res.ColorStateList.valueOf(accent));
        LinearLayout.LayoutParams p =
                new LinearLayout.LayoutParams(-1, 54);
        p.topMargin = 18;
        b.setLayoutParams(p);
        return b;
    }

    private String email() {
        return emailInput.getText().toString().trim();
    }

    private String password() {
        return passwordInput.getText().toString();
    }

    private boolean validInput(boolean needsPassword) {
        if (email().isEmpty() || !android.util.Patterns.EMAIL_ADDRESS
                .matcher(email()).matches()) {
            Toast.makeText(this, "ایمیل معتبر وارد کنید",
                    Toast.LENGTH_SHORT).show();
            return false;
        }
        if (needsPassword && password().length() < 6) {
            Toast.makeText(this, "رمز عبور باید حداقل ۶ کاراکتر باشد",
                    Toast.LENGTH_SHORT).show();
            return false;
        }
        return true;
    }

    private void signIn() {
        if (!validInput(true)) return;

        auth.signInWithEmailAndPassword(email(), password())
                .addOnCompleteListener(this, task -> {
                    if (task.isSuccessful()) {
                        openMain();
                    } else {
                        Toast.makeText(this,
                                "ورود ناموفق بود؛ ایمیل و رمز را بررسی کنید",
                                Toast.LENGTH_LONG).show();
                    }
                });
    }

    private void register() {
        if (!validInput(true)) return;

        auth.createUserWithEmailAndPassword(email(), password())
                .addOnCompleteListener(this, task -> {
                    if (task.isSuccessful()) {
                        openMain();
                    } else {
                        Toast.makeText(this,
                                "ساخت حساب انجام نشد؛ ممکن است ایمیل قبلاً ثبت شده باشد",
                                Toast.LENGTH_LONG).show();
                    }
                });
    }

    private void resetPassword() {
        if (!validInput(false)) return;

        auth.sendPasswordResetEmail(email())
                .addOnCompleteListener(this, task -> {
                    String message = task.isSuccessful()
                            ? "لینک بازیابی به ایمیل شما ارسال شد"
                            : "ارسال لینک بازیابی ناموفق بود";
                    Toast.makeText(this, message, Toast.LENGTH_LONG).show();
                });
    }

    private void openMain() {
        Intent intent = new Intent(this, MainActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK |
                Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}
