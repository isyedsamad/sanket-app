package com.appitor.sankethelp;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.widget.Button;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.SwitchCompat;
import androidx.core.content.ContextCompat;

public class SettingsActivity extends AppCompatActivity {
    private SwitchCompat bgScanSwitch;
    private Button forceStopBtn;
    private SharedPreferences prefs;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);

        bgScanSwitch = findViewById(R.id.bgScanSwitch);
        forceStopBtn = findViewById(R.id.forceStopBtn);
        prefs = getSharedPreferences("sanket_prefs", MODE_PRIVATE);

        boolean isBgScanEnabled = prefs.getBoolean("pref_background_scan", false);
        bgScanSwitch.setChecked(isBgScanEnabled);

        bgScanSwitch.setOnCheckedChangeListener((buttonView, isChecked) -> {
            prefs.edit().putBoolean("pref_background_scan", isChecked).apply();
            Intent serviceIntent = new Intent(SettingsActivity.this, SanketService.class);
            if (isChecked) {
                ContextCompat.startForegroundService(SettingsActivity.this, serviceIntent);
            } else {
                stopService(serviceIntent);
            }
        });

        forceStopBtn.setOnClickListener(v -> {
            prefs.edit().putBoolean("pref_background_scan", false).apply();
            bgScanSwitch.setChecked(false);
            Intent serviceIntent = new Intent(SettingsActivity.this, SanketService.class);
            stopService(serviceIntent);
            Toast.makeText(SettingsActivity.this, "Service stopped successfully", Toast.LENGTH_SHORT).show();
        });
    }
}
