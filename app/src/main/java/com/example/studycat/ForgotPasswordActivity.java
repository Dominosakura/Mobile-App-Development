package com.example.studycat;

import androidx.appcompat.app.AppCompatActivity;
import android.os.Bundle;
import android.widget.*;
import android.content.Intent;
import android.content.Context;

import java.util.Random;

public class ForgotPasswordActivity extends AppCompatActivity {

    EditText etEmail;
    Button btnSendOTP;
    DatabaseHelper dbHelper;
    String generatedOTP;

    @Override
    protected void attachBaseContext(Context newBase) {
        super.attachBaseContext(newBase);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.forgot);

        etEmail = findViewById(R.id.etEmail);
        btnSendOTP = findViewById(R.id.btnSendOTP);
        dbHelper = new DatabaseHelper(this);

        // Gán text và hint từ string resource
        btnSendOTP.setText(getString(R.string.forgot_button_send_otp));
       // etEmail.setHint(getString(R.string.forgot_hint_email));

        btnSendOTP.setOnClickListener(v -> {
            String email = etEmail.getText().toString().trim();

            if (email.isEmpty()) {
                Toast.makeText(this, getString(R.string.forgot_enter_email), Toast.LENGTH_SHORT).show();
                return;
            }

            if (dbHelper.checkEmailExists(email)) {
                // Sinh mã OTP 6 chữ số
                generatedOTP = String.format("%06d", new Random().nextInt(999999));

                // Hiển thị thông báo OTP gửi đến email
                String otpMessage = getString(R.string.forgot_otp_sent, generatedOTP);
                Toast.makeText(this, otpMessage, Toast.LENGTH_LONG).show();

                // Chuyển sang ResetPasswordActivity
                Intent intent = new Intent(this, ResetPasswordActivity.class);
                intent.putExtra("email", email);
                intent.putExtra("otp", generatedOTP);
                startActivity(intent);
            } else {
                Toast.makeText(this, getString(R.string.forgot_email_not_found), Toast.LENGTH_SHORT).show();
            }
        });
    }
}
