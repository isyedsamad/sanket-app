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
        SwitchCompat ngoModeSwitch = findViewById(R.id.ngoModeSwitch);
        forceStopBtn = findViewById(R.id.forceStopBtn);
        prefs = getSharedPreferences("sanket_prefs", MODE_PRIVATE);

        boolean isBgScanEnabled = prefs.getBoolean("pref_background_scan", false);
        bgScanSwitch.setChecked(isBgScanEnabled);
        bgScanSwitch.setThumbTintList(android.content.res.ColorStateList.valueOf(android.graphics.Color.parseColor(isBgScanEnabled ? "#4CAF50" : "#F44336")));
        bgScanSwitch.setTrackTintList(android.content.res.ColorStateList.valueOf(android.graphics.Color.parseColor(isBgScanEnabled ? "#81C784" : "#E57373")));

        boolean isNgoEnabled = prefs.getBoolean("pref_ngo_police_mode", false);
        ngoModeSwitch.setChecked(isNgoEnabled);
        ngoModeSwitch.setThumbTintList(android.content.res.ColorStateList.valueOf(android.graphics.Color.parseColor(isNgoEnabled ? "#4CAF50" : "#F44336")));
        ngoModeSwitch.setTrackTintList(android.content.res.ColorStateList.valueOf(android.graphics.Color.parseColor(isNgoEnabled ? "#81C784" : "#E57373")));

        SwitchCompat lightModeSwitch = findViewById(R.id.lightModeSwitch);
        boolean isLightMode = prefs.getBoolean("pref_light_mode", false);
        lightModeSwitch.setChecked(isLightMode);
        lightModeSwitch.setThumbTintList(android.content.res.ColorStateList.valueOf(android.graphics.Color.parseColor(isLightMode ? "#4CAF50" : "#F44336")));
        lightModeSwitch.setTrackTintList(android.content.res.ColorStateList.valueOf(android.graphics.Color.parseColor(isLightMode ? "#81C784" : "#E57373")));

        bgScanSwitch.setOnCheckedChangeListener((buttonView, isChecked) -> {
            prefs.edit().putBoolean("pref_background_scan", isChecked).apply();
            bgScanSwitch.setThumbTintList(android.content.res.ColorStateList.valueOf(android.graphics.Color.parseColor(isChecked ? "#4CAF50" : "#F44336")));
            bgScanSwitch.setTrackTintList(android.content.res.ColorStateList.valueOf(android.graphics.Color.parseColor(isChecked ? "#81C784" : "#E57373")));
            Intent serviceIntent = new Intent(SettingsActivity.this, SanketService.class);
            if (isChecked) {
                ContextCompat.startForegroundService(SettingsActivity.this, serviceIntent);
            } else {
                stopService(serviceIntent);
            }
        });

        lightModeSwitch.setOnCheckedChangeListener((buttonView, isChecked) -> {
            prefs.edit().putBoolean("pref_light_mode", isChecked).apply();
            lightModeSwitch.setThumbTintList(android.content.res.ColorStateList.valueOf(android.graphics.Color.parseColor(isChecked ? "#4CAF50" : "#F44336")));
            lightModeSwitch.setTrackTintList(android.content.res.ColorStateList.valueOf(android.graphics.Color.parseColor(isChecked ? "#81C784" : "#E57373")));
            androidx.appcompat.app.AppCompatDelegate.setDefaultNightMode(
                isChecked ? androidx.appcompat.app.AppCompatDelegate.MODE_NIGHT_NO : androidx.appcompat.app.AppCompatDelegate.MODE_NIGHT_YES
            );
        });

        ngoModeSwitch.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (isChecked) {
                android.widget.EditText input = new android.widget.EditText(SettingsActivity.this);
                input.setInputType(android.text.InputType.TYPE_CLASS_NUMBER | android.text.InputType.TYPE_NUMBER_VARIATION_PASSWORD);
                new androidx.appcompat.app.AlertDialog.Builder(SettingsActivity.this)
                        .setTitle("Enter NGO/Police Passkey")
                        .setMessage("Please enter the authorization passkey to enable this mode:")
                        .setView(input)
                        .setPositiveButton("Verify", (dialog, which) -> {
                            String code = input.getText().toString();
                            if (code.equals("112") || code.equals("911")) {
                                prefs.edit().putBoolean("pref_ngo_police_mode", true).apply();
                                ngoModeSwitch.setThumbTintList(android.content.res.ColorStateList.valueOf(android.graphics.Color.parseColor("#4CAF50")));
                                ngoModeSwitch.setTrackTintList(android.content.res.ColorStateList.valueOf(android.graphics.Color.parseColor("#81C784")));
                                Toast.makeText(SettingsActivity.this, "NGO/Police Mode Enabled", Toast.LENGTH_SHORT).show();
                            } else {
                                Toast.makeText(SettingsActivity.this, "Incorrect Passkey!", Toast.LENGTH_SHORT).show();
                                ngoModeSwitch.setChecked(false);
                            }
                        })
                        .setNegativeButton("Cancel", (dialog, which) -> {
                            ngoModeSwitch.setChecked(false);
                        })
                        .setOnCancelListener(dialog -> {
                            ngoModeSwitch.setChecked(false);
                        })
                        .show();
            } else {
                prefs.edit().putBoolean("pref_ngo_police_mode", false).apply();
                ngoModeSwitch.setThumbTintList(android.content.res.ColorStateList.valueOf(android.graphics.Color.parseColor("#F44336")));
                ngoModeSwitch.setTrackTintList(android.content.res.ColorStateList.valueOf(android.graphics.Color.parseColor("#E57373")));
                Toast.makeText(SettingsActivity.this, "NGO/Police Mode Disabled", Toast.LENGTH_SHORT).show();
            }
        });

        forceStopBtn.setOnClickListener(v -> {
            prefs.edit().putBoolean("pref_background_scan", false).apply();
            bgScanSwitch.setChecked(false);
            Intent serviceIntent = new Intent(SettingsActivity.this, SanketService.class);
            stopService(serviceIntent);
            Toast.makeText(SettingsActivity.this, "Service stopped successfully", Toast.LENGTH_SHORT).show();
        });

        Button btnGenerateDemo = findViewById(R.id.btnGenerateDemo);
        btnGenerateDemo.setOnClickListener(v -> {
            Intent serviceIntent = new Intent(SettingsActivity.this, SanketService.class);
            serviceIntent.setAction(SanketService.ACTION_TRIGGER_DEMO_ALERTS);
            ContextCompat.startForegroundService(SettingsActivity.this, serviceIntent);
            Toast.makeText(SettingsActivity.this, "Demo alerts scheduled in 7 seconds. Go to Home Screen Radar!", Toast.LENGTH_LONG).show();
        });
    }
}
