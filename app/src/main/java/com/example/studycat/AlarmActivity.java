package com.example.studycat;

import android.media.MediaPlayer;
import android.os.Bundle;
import android.os.Handler;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

public class AlarmActivity extends AppCompatActivity {

    private MediaPlayer mediaPlayer;
    private Handler handler = new Handler();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_alarm);

        // Hiển thị ngay cả khi màn hình khóa
        getWindow().addFlags(
                WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON |
                        WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON |
                        WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED
        );

        TextView tvNote = findViewById(R.id.tv_note);
        Button btnStop = findViewById(R.id.btn_stop);

        // Nhận ghi chú từ Intent
        String note = getIntent().getStringExtra("note");
        if (note == null || note.isEmpty()) {
            note = getString(R.string.alarm_default_note);
        }
        tvNote.setText(note);

        // Đặt text nút dừng báo thức
        btnStop.setText(getString(R.string.alarm_stop_button));

        // Phát chuông báo thức
        mediaPlayer = MediaPlayer.create(this, android.provider.Settings.System.DEFAULT_ALARM_ALERT_URI);
        mediaPlayer.setLooping(true);
        mediaPlayer.start();

        // Tắt chuông khi bấm nút
        btnStop.setOnClickListener(v -> stopAlarm());

        // Tự động tắt sau 30 giây
        handler.postDelayed(this::stopAlarm, 30000);
    }

    private void stopAlarm() {
        if (mediaPlayer != null && mediaPlayer.isPlaying()) {
            mediaPlayer.stop();
            mediaPlayer.release();
            mediaPlayer = null;
        }
        finish();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        stopAlarm();
    }
}
