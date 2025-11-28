package com.example.studycat;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TimePicker;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

public class Tab2Fragment extends Fragment {

    private TimePicker timePicker;
    private EditText etNote;
    private Button btnSetReminder;
    private RecyclerView rvReminders;

    private DatabaseHelper dbHelper;
    private ReminderAdapter adapter;
    private List<Reminder> reminderList;
    private int userId = -1;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.reminder, container, false);

        // 🔹 Khởi tạo UI
        timePicker = view.findViewById(R.id.time_picker);
        etNote = view.findViewById(R.id.et_note);
        btnSetReminder = view.findViewById(R.id.btn_set_reminder);
        rvReminders = view.findViewById(R.id.rv_reminders);
        timePicker.setIs24HourView(true);

        // 🔹 Khởi tạo Database
        dbHelper = new DatabaseHelper(getContext());

        // 🔹 Lấy userId từ session
        SharedPreferences prefs = requireContext().getSharedPreferences("UserSession", Context.MODE_PRIVATE);
        String email = prefs.getString("email", null);
        if (email != null) {
            userId = dbHelper.getUserIdByEmail(email);
        }

        // 🔹 Khởi tạo danh sách và Adapter
        reminderList = new ArrayList<>();
        adapter = new ReminderAdapter(getContext(), reminderList);
        rvReminders.setLayoutManager(new LinearLayoutManager(getContext()));
        rvReminders.setAdapter(adapter);

        // 🔹 Load nhắc nhở nếu đã login
        if (userId != -1) {
            loadRemindersFromDatabase();
        }

        // 🔹 Nút đặt nhắc nhở
        btnSetReminder.setOnClickListener(v -> {
            if (userId == -1) {
                // Sử dụng string resource
                Toast.makeText(getContext(), R.string.reminder_login_required, Toast.LENGTH_SHORT).show();
            } else {
                setReminder();
            }
        });

        return view;
    }

    // 🔹 Reload nhắc nhở mỗi khi tab được hiển thị
    @Override
    public void onResume() {
        super.onResume();
        if (userId != -1) {
            loadRemindersFromDatabase();
        }
    }

    private void setReminder() {
        int hour = timePicker.getHour();
        int minute = timePicker.getMinute();
        String note = etNote.getText().toString().trim();

        if (note.isEmpty()) {
            // Sử dụng string resource
            Toast.makeText(getContext(), R.string.reminder_enter_note, Toast.LENGTH_SHORT).show();
            return;
        }

        Calendar calendar = Calendar.getInstance();
        calendar.set(Calendar.HOUR_OF_DAY, hour);
        calendar.set(Calendar.MINUTE, minute);
        calendar.set(Calendar.SECOND, 0);

        if (calendar.before(Calendar.getInstance())) {
            calendar.add(Calendar.DATE, 1);
        }

        // 🔹 Kiểm tra quyền đặt báo chính xác Android 12+
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            AlarmManager alarmManager = (AlarmManager) requireContext().getSystemService(Context.ALARM_SERVICE);
            if (!alarmManager.canScheduleExactAlarms()) {
                Intent intent = new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM);
                startActivity(intent);
                // Sử dụng string resource
                Toast.makeText(getContext(), R.string.reminder_permission_required, Toast.LENGTH_LONG).show();
                return;
            }
        }

        // 🔔 Đặt báo thức
        Intent intent = new Intent(getContext(), ReminderReceiver.class);
        intent.putExtra("note", note);

        PendingIntent pendingIntent = PendingIntent.getBroadcast(
                getContext(),
                (int) System.currentTimeMillis(),
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        AlarmManager alarmManager = (AlarmManager) getContext().getSystemService(Context.ALARM_SERVICE);
        alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, calendar.getTimeInMillis(), pendingIntent);

        // 🔹 Lưu vào database
        String timeString = String.format("%02d:%02d", hour, minute);
        dbHelper.addReminder(userId, note, timeString);

        // 🔹 Tải lại danh sách nhắc nhở
        loadRemindersFromDatabase();

        etNote.setText("");

        // Sử dụng string resource với tham số
        String successMessage = getString(R.string.reminder_set_success, timeString);
        Toast.makeText(getContext(), successMessage, Toast.LENGTH_SHORT).show();
    }

    // 🔹 Load nhắc nhở từ database và cập nhật RecyclerView
    private void loadRemindersFromDatabase() {
        if (userId == -1) return; // Thêm kiểm tra an toàn
        reminderList.clear();
        reminderList.addAll(dbHelper.getAllReminders(userId));
        adapter.notifyDataSetChanged();
    }
}
