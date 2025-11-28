package com.example.studycat;

import android.content.Context;
import android.content.res.Configuration;
import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.AdapterView;
import android.widget.Spinner;
import android.widget.Switch;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.studycat.R;

import java.util.Locale;

public class SettingsActivity extends AppCompatActivity {

    private String currentLang = "vi";



    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.setting);

        // Switch Notification
        Switch switchNotification = findViewById(R.id.switch_notification);
        if (switchNotification != null) {
            switchNotification.setOnCheckedChangeListener((buttonView, isChecked) -> {
                Toast.makeText(SettingsActivity.this,
                        isChecked ? "Notifications ON" : "Notifications OFF",
                        Toast.LENGTH_SHORT).show();
            });
        }
    }

}
