package com.example.studycat;

import androidx.appcompat.app.AppCompatActivity;
import android.os.Bundle;
import android.widget.*;
import android.content.Intent;
import android.content.Context;

public class ResetPasswordActivity extends AppCompatActivity {

    EditText etOTP, etNewPassword;
    Button btnResetPassword;
    DatabaseHelper dbHelper;
    String correctOTP, email;

    @Override
    protected void attachBaseContext(Context newBase) {
        super.attachBaseContext(newBase);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.reset_password);

        etOTP = findViewById(R.id.etOTP);
        etNewPassword = findViewById(R.id.etNewPassword);
        btnResetPassword = findViewById(R.id.btnResetPassword);
        dbHelper = new DatabaseHelper(this);

        email = getIntent().getStringExtra("email");
        correctOTP = getIntent().getStringExtra("otp");

        // Đặt text cho nút và gợi ý (hint)
        btnResetPassword.setText(getString(R.string.reset_button_text));
        etOTP.setHint(getString(R.string.reset_hint_otp));
        etNewPassword.setHint(getString(R.string.reset_hint_new_password));

        btnResetPassword.setOnClickListener(v -> {
            String otp = etOTP.getText().toString().trim();
            String newPass = etNewPassword.getText().toString().trim();

            if (otp.isEmpty() || newPass.isEmpty()) {
                Toast.makeText(this, getString(R.string.reset_fill_all_fields), Toast.LENGTH_SHORT).show();
                return;
            }

            if (!otp.equals(correctOTP)) {
                Toast.makeText(this, getString(R.string.reset_invalid_otp), Toast.LENGTH_SHORT).show();
                return;
            }

            dbHelper.updatePasswordByEmail(email, newPass);
            Toast.makeText(this, getString(R.string.reset_success), Toast.LENGTH_LONG).show();

            Intent intent = new Intent(ResetPasswordActivity.this, LoginActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(intent);
            finish();
        });
    }
}
