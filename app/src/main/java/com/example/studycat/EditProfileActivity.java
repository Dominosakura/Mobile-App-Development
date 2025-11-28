package com.example.studycat;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.ImageDecoder;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.Toast;
import android.provider.MediaStore;


import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.PickVisualMediaRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

import java.io.IOException;

public class EditProfileActivity extends AppCompatActivity {

    private EditText etFullName, etEmail;
    private ImageView imgAvatar;
    private Button btnChangeAvatar, btnSave;
    private Uri selectedAvatarUri = null;

    private DatabaseHelper dbHelper;
    private SharedPreferences sharedPreferences;

    // ✅ Sử dụng Photo Picker API mới (Android 13+)
    private final ActivityResultLauncher<PickVisualMediaRequest> pickMedia =
            registerForActivityResult(new ActivityResultContracts.PickVisualMedia(), uri -> {
                if (uri != null) {
                    selectedAvatarUri = uri;
                    // Giữ quyền đọc ảnh vĩnh viễn (để Activity khác vẫn xem được)
                    try {
                        getContentResolver().takePersistableUriPermission(
                                uri,
                                Intent.FLAG_GRANT_READ_URI_PERMISSION
                        );
                    } catch (SecurityException e) {
                        e.printStackTrace();
                    }
                    // Hiển thị ảnh
                    try {
                        Bitmap bitmap;
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                            bitmap = ImageDecoder.decodeBitmap(
                                    ImageDecoder.createSource(getContentResolver(), uri));
                        } else {
                            bitmap = MediaStore.Images.Media.getBitmap(getContentResolver(), uri);
                        }

                        int targetSize = (int) (110 * getResources().getDisplayMetrics().density);
                        Bitmap scaledBitmap = Bitmap.createScaledBitmap(bitmap, targetSize, targetSize, true);
                        imgAvatar.setImageBitmap(scaledBitmap);

                    } catch (IOException e) {
                        e.printStackTrace();
                        Toast.makeText(this, "Không thể hiển thị ảnh!", Toast.LENGTH_SHORT).show();
                    }
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.edit_profile);

        Button btnCancel = findViewById(R.id.btn_cancel_profile);
        btnCancel.setOnClickListener(v -> finish());

        dbHelper = new DatabaseHelper(this);
        sharedPreferences = getSharedPreferences("UserSession", Context.MODE_PRIVATE);

        etFullName = findViewById(R.id.et_edit_username);
        etEmail = findViewById(R.id.et_edit_email);
        imgAvatar = findViewById(R.id.img_edit_avatar);
        btnChangeAvatar = findViewById(R.id.btn_change_avatar);
        btnSave = findViewById(R.id.btn_save_profile);

        // Lấy thông tin người dùng hiện tại
        String email = sharedPreferences.getString("email", "");
        String fullname = dbHelper.getFullNameByEmail(email);
        String avatarUrl = dbHelper.getAvatarByEmail(email);

        etFullName.setText(fullname);
        etEmail.setText(email);
        etEmail.setEnabled(false);

        if (avatarUrl != null && !avatarUrl.isEmpty()) {
            try {
                Uri uri = Uri.parse(avatarUrl);
                getContentResolver().takePersistableUriPermission(
                        uri, Intent.FLAG_GRANT_READ_URI_PERMISSION);
                imgAvatar.setImageURI(uri);
            } catch (Exception e) {
                imgAvatar.setImageResource(R.drawable.ic_profile);
            }
        } else {
            imgAvatar.setImageResource(R.drawable.ic_profile);
        }

        // Đổi ảnh
        btnChangeAvatar.setOnClickListener(v -> {
            pickMedia.launch(new PickVisualMediaRequest.Builder()
                    .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE)
                    .build());
        });

        // Lưu thay đổi
        btnSave.setOnClickListener(v -> {
            String newFullName = etFullName.getText().toString().trim();
            String newAvatar = (selectedAvatarUri != null)
                    ? selectedAvatarUri.toString()
                    : avatarUrl;

            if (newFullName.isEmpty()) {
                Toast.makeText(this, "Vui lòng nhập họ tên!", Toast.LENGTH_SHORT).show();
                return;
            }

            dbHelper.updateFullNameByEmail(email, newFullName);
            dbHelper.updateAvatarByEmail(email, newAvatar);

            SharedPreferences.Editor editor = sharedPreferences.edit();
            editor.putString("fullname", newFullName);
            editor.putString("avatar", newAvatar);
            editor.apply();

            Toast.makeText(this, "Cập nhật thành công!", Toast.LENGTH_SHORT).show();
            finish();
        });
    }
}
