package com.example.studycat;

import android.content.SharedPreferences;
import android.database.sqlite.SQLiteDatabase;
import android.os.Bundle;
import android.util.Patterns;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;
import android.content.Context;

import androidx.appcompat.app.AppCompatActivity;

public class RegisterActivity extends AppCompatActivity {

    private EditText edtNewFullName, edtNewEmail, edtNewPassword;
    private Button btnRegister;
    private DatabaseHelper dbHelper;

    @Override
    protected void attachBaseContext(Context newBase) {
        SharedPreferences prefs = newBase.getSharedPreferences("AppSettings", Context.MODE_PRIVATE);
        String lang = prefs.getString("language", "en");
        LocaleHelper.setLocale(newBase, lang);
        super.attachBaseContext(newBase);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.register);

        edtNewFullName = findViewById(R.id.edtFullName);
        edtNewEmail = findViewById(R.id.edtEmail);
        edtNewPassword = findViewById(R.id.edtPassword);
        btnRegister = findViewById(R.id.btnRegister);

        dbHelper = new DatabaseHelper(this);

        btnRegister.setOnClickListener(v -> {
            String fullname = edtNewFullName.getText().toString().trim();
            String email = edtNewEmail.getText().toString().trim();
            String password = edtNewPassword.getText().toString().trim();

            // Kiểm tra thông tin nhập vào
            if (fullname.isEmpty()) {
                Toast.makeText(this, getString(R.string.register_fullname_required), Toast.LENGTH_SHORT).show();
                return;
            }

            if (email.isEmpty()) {
                Toast.makeText(this, getString(R.string.register_email_required), Toast.LENGTH_SHORT).show();
                return;
            }

            if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                Toast.makeText(this, getString(R.string.register_invalid_email), Toast.LENGTH_SHORT).show();
                return;
            }

            if (password.isEmpty()) {
                Toast.makeText(this, getString(R.string.register_password_required), Toast.LENGTH_SHORT).show();
                return;
            }

            // Mã hóa mật khẩu
            String hashedPassword = DatabaseHelper.sha256(password);

            // Lưu vào SQLite
            SQLiteDatabase db = dbHelper.getWritableDatabase();
            try {
                String sql = "INSERT INTO Users (FullName, Email, PasswordHash, Avatar) VALUES (?, ?, ?, NULL)";
                db.execSQL(sql, new Object[]{fullname, email, hashedPassword});
                Toast.makeText(this, getString(R.string.register_success), Toast.LENGTH_SHORT).show();
                finish();
            } catch (Exception e) {
                e.printStackTrace();
                String errorMsg = getString(R.string.register_error, e.getMessage());
                Toast.makeText(this, errorMsg, Toast.LENGTH_LONG).show();
            }
        });
    }
}
