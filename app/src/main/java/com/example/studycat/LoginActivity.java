package com.example.studycat;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.os.Bundle;
import android.util.Patterns;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import java.util.Locale;

public class LoginActivity extends AppCompatActivity {

    private EditText etEmail, etPassword;
    private Button btnLogin;
    private TextView tvRegister, tvForgot;
    private DatabaseHelper dbHelper;

    @Override
    protected void attachBaseContext(Context newBase) {
        SharedPreferences appSettings = newBase.getSharedPreferences("AppSettings", MODE_PRIVATE);
        String lang = appSettings.getString("language", "en");

        LocaleHelper.setLocale(newBase, lang);
        super.attachBaseContext(newBase);
    }


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.login);

        etEmail = findViewById(R.id.edtEmail);
        etPassword = findViewById(R.id.edtPassword);
        btnLogin = findViewById(R.id.btnLogin);
        tvRegister = findViewById(R.id.tvRegister);
        tvForgot = findViewById(R.id.tvForgot);

        dbHelper = new DatabaseHelper(this);

        btnLogin.setOnClickListener(v -> {
            try {
                String email = etEmail.getText().toString().trim();
                String password = etPassword.getText().toString().trim();

                // Kiểm tra hợp lệ
                if (email.isEmpty()) {
                    Toast.makeText(this, getString(R.string.login_email_required), Toast.LENGTH_SHORT).show();
                    return;
                }

                if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                    Toast.makeText(this, getString(R.string.login_invalid_email), Toast.LENGTH_SHORT).show();
                    return;
                }

                if (password.isEmpty()) {
                    Toast.makeText(this, getString(R.string.login_password_required), Toast.LENGTH_SHORT).show();
                    return;
                }

                // Kiểm tra đăng nhập với CSDL
                if (dbHelper.checkUser(email, password)) {
                    // Lấy thông tin người dùng
                    String userFullName = dbHelper.getFullNameByEmail(email);
                    String userAvatarUrl = dbHelper.getAvatarByEmail(email);

                    // Lưu thông tin vào SharedPreferences, bao gồm ngôn ngữ hiện tại
                    SharedPreferences appSettings = getSharedPreferences("AppSettings", MODE_PRIVATE);
                    String currentLang = appSettings.getString("language", "en"); // giữ ngôn ngữ hiện tại

                    SharedPreferences sharedPreferences = getSharedPreferences("UserSession", Context.MODE_PRIVATE);
                    SharedPreferences.Editor editor = sharedPreferences.edit();
                    editor.putString("email", email);
                    editor.putString("fullname", userFullName);
                    editor.putString("avatar", userAvatarUrl);
                    editor.putString("language", currentLang); // lưu luôn ngôn ngữ user
                    editor.apply();


                    Toast.makeText(this, getString(R.string.login_success), Toast.LENGTH_SHORT).show();

                    // Chuyển sang MainActivity
                    Intent intent = new Intent(LoginActivity.this, MainActivity.class);
                    startActivity(intent);
                    finish();
                } else {
                    Toast.makeText(this, getString(R.string.login_failed), Toast.LENGTH_SHORT).show();
                }

            } catch (Exception e) {
                e.printStackTrace();
                String errorMsg = getString(R.string.login_error, e.getMessage());
                Toast.makeText(this, errorMsg, Toast.LENGTH_LONG).show();
            }
        });

        // Chuyển sang RegisterActivity
        tvRegister.setOnClickListener(v -> {
            Intent intent = new Intent(LoginActivity.this, RegisterActivity.class);
            startActivity(intent);
        });

        // Quên mật khẩu
        tvForgot.setOnClickListener(v -> {
            Intent intent = new Intent(LoginActivity.this, ForgotPasswordActivity.class);
            startActivity(intent);
        });
    }
}
