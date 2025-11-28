package com.example.studycat;

import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ImageView;
import android.widget.Spinner;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.google.android.material.button.MaterialButton;

public class Tab4Fragment extends Fragment {

    private static final String TAG = "Tab4Fragment";

    private ImageView imgAvatar;
    private TextView tvUserName, tvTaskCount;
    private Switch switchNotification;
    private Spinner spLanguage;

    private DatabaseHelper dbHelper;
    private boolean isSpinnerInitialized = false;

    public Tab4Fragment() {}

    @Override
    public void onAttach(@NonNull Context context) {
        super.onAttach(context);
        dbHelper = new DatabaseHelper(context);
    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_tab4, container, false);

    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        imgAvatar = view.findViewById(R.id.img_avatar);
        tvUserName = view.findViewById(R.id.tv_username);
        tvTaskCount = view.findViewById(R.id.tv_task_count);
        switchNotification = view.findViewById(R.id.switch_notification);
        spLanguage = view.findViewById(R.id.sp_language);
        setupLanguageSpinner();
        setupEditProfile(view);
        setupLogout(view);
        configureNotificationSwitch();
        loadUserData();
        updateTaskCount();
    }

    @Override
    public void onResume() {
        super.onResume();
        loadUserData();
        updateTaskCount();
    }

    // ====================== HÀM RIÊNG ======================

    private void setupLanguageSpinner() {
        if (getContext() == null || spLanguage == null) return;

        SharedPreferences appSettings = requireContext()
                .getSharedPreferences("AppSettings", Context.MODE_PRIVATE);
        String savedLang = appSettings.getString("language", "en");

        int initialPosition = savedLang.equals("vi") ? 1 : 0;
        spLanguage.setSelection(initialPosition, false);

        spLanguage.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                String currentLang = appSettings.getString("language", "en");
                String selectedLang = (position == 0) ? "en" : "vi";

                if (!currentLang.equals(selectedLang)) {

                    // 1. Lưu lại ngôn ngữ
                    appSettings.edit().putString("language", selectedLang).apply();

                    SharedPreferences session = requireContext()
                            .getSharedPreferences("UserSession", Context.MODE_PRIVATE);
                    if (session.contains("email")) {
                        session.edit().putString("language", selectedLang).apply();
                    }

                    // 2. Áp dụng locale ngay lập tức
                    LocaleHelper.setLocale(requireContext(), selectedLang);

                    // 3. Reload toàn bộ Activity để ViewPager + Fragment được load lại
                    requireActivity().recreate();
                }
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        });
    }





    private void setupEditProfile(View view) {
        MaterialButton btnEdit = view.findViewById(R.id.btn_edit_profile);
        if (btnEdit != null) {
            btnEdit.setOnClickListener(v -> {
                Intent intent = new Intent(requireContext(), EditProfileActivity.class);
                startActivity(intent);
            });
        }
    }

    private void setupLogout(View view) {
        TextView tvLogout = view.findViewById(R.id.tv_logout);
        if (tvLogout != null) {
            tvLogout.setOnClickListener(v -> {
                requireContext().getSharedPreferences("UserSession", Context.MODE_PRIVATE)
                        .edit().clear().apply();
                Toast.makeText(requireContext(), R.string.profile_logged_out, Toast.LENGTH_SHORT).show();
                Intent intent = new Intent(requireContext(), LoginActivity.class);
                intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                startActivity(intent);
            });
        }
    }

    private void loadUserData() {
        SharedPreferences session = requireContext().getSharedPreferences("UserSession", Context.MODE_PRIVATE);
        String defaultName = getString(R.string.profile_default_username);
        String fullName = session.getString("fullname", defaultName);
        String avatarUri = session.getString("avatar", "");

        if (tvUserName != null) tvUserName.setText(fullName);

        if (imgAvatar != null) {
            if (!avatarUri.isEmpty()) {
                try {
                    Uri uri = Uri.parse(avatarUri);
                    requireContext().getContentResolver().takePersistableUriPermission(
                            uri, Intent.FLAG_GRANT_READ_URI_PERMISSION);
                    imgAvatar.setImageURI(uri);
                } catch (Exception e) {
                    Log.e(TAG, "Error loading avatar", e);
                    imgAvatar.setImageResource(R.drawable.ic_profile);
                }
            } else imgAvatar.setImageResource(R.drawable.ic_profile);
        }
    }

    private void updateTaskCount() {
        SharedPreferences session = requireContext().getSharedPreferences("UserSession", Context.MODE_PRIVATE);
        String email = session.getString("email", null);
        int userId = (email != null) ? dbHelper.getUserIdByEmail(email) : 0;

        if (tvTaskCount != null) {
            int completedCount = dbHelper.getCompletedTaskCount(userId);
            tvTaskCount.setText(getString(R.string.profile_tasks_completed, completedCount));
        }
    }

    private void configureNotificationSwitch() {
        SharedPreferences session = requireContext().getSharedPreferences("UserSession", Context.MODE_PRIVATE);
        String email = session.getString("email", null);
        int userId = (email != null) ? dbHelper.getUserIdByEmail(email) : 0;
        final int finalUserId = userId;

        SharedPreferences notifPrefs = requireContext().getSharedPreferences("NotificationPrefs", Context.MODE_PRIVATE);
        boolean isEnabled = notifPrefs.getBoolean("notif_" + finalUserId, true);
        switchNotification.setChecked(isEnabled);

        switchNotification.setOnCheckedChangeListener((buttonView, isChecked) -> {
            notifPrefs.edit().putBoolean("notif_" + finalUserId, isChecked).apply();
            dbHelper.setAllRemindersActive(finalUserId, isChecked);

            String msg = getString(isChecked ? R.string.profile_notifications_on : R.string.profile_notifications_off);
            Toast.makeText(requireContext(), msg, Toast.LENGTH_SHORT).show();
        });
    }




}
