package com.appitor.sankethelp;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import android.Manifest;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.drawable.GradientDrawable;
import android.location.Location;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.widget.SwitchCompat;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.Priority;
import com.google.android.gms.nearby.Nearby;
import com.google.android.gms.nearby.connection.ConnectionsClient;
import com.google.android.gms.tasks.CancellationTokenSource;

import org.json.JSONObject;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import android.animation.AnimatorSet;
import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;

public class SOSActivity extends AppCompatActivity {
    private ConnectionsClient connectionsClient;
    private static final int REQUEST_LOCATION_PERMISSION = 100;
    private FusedLocationProviderClient fusedLocationClient;
    private Double currentLat = 0.0, currentLon = 0.0;
    private EditText messageInput;
    private View startSOSBtn;
    private TextView sosButtonTitle;
    private TextView sosButtonSubtitle;
    private Button stopSOSBtn;
    private TextView statusText;
    private TextView locationText;
    private TextView gpsStatusPill;
    private ImageView gpsStatusIcon;
    private ImageButton btnRefreshGps;
    private SwitchCompat ngoPoliceOnlySwitch;
    private boolean isAdvertising = false;
    private BroadcastReceiver receiver;

    private View tagRescue;
    private View tagFood;
    private View tagMedical;
    private View tagFire;

    private boolean isRescueSelected = false;
    private boolean isFoodSelected = false;
    private boolean isMedicalSelected = false;
    private boolean isFireSelected = false;

    private View pulseCircle1;
    private View pulseCircle2;
    private View pulseCircle3;
    private AnimatorSet pulseAnimatorSet;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_sos);
        connectionsClient = Nearby.getConnectionsClient(this);
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this);

        messageInput = findViewById(R.id.messageInput);
        startSOSBtn = findViewById(R.id.startSOSBtn);
        sosButtonTitle = findViewById(R.id.sosButtonTitle);
        sosButtonSubtitle = findViewById(R.id.sosButtonSubtitle);
        stopSOSBtn = findViewById(R.id.stopSOSBtn);
        statusText = findViewById(R.id.statusText);
        locationText = findViewById(R.id.locationText);
        gpsStatusPill = findViewById(R.id.gpsStatusPill);
        gpsStatusIcon = findViewById(R.id.gpsStatusIcon);
        btnRefreshGps = findViewById(R.id.btnRefreshGps);
        ngoPoliceOnlySwitch = findViewById(R.id.ngoPoliceOnlySwitch);

        ngoPoliceOnlySwitch.setThumbTintList(android.content.res.ColorStateList.valueOf(android.graphics.Color.parseColor("#F44336")));
        ngoPoliceOnlySwitch.setTrackTintList(android.content.res.ColorStateList.valueOf(android.graphics.Color.parseColor("#E57373")));
        ngoPoliceOnlySwitch.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (isChecked) {
                ngoPoliceOnlySwitch.setThumbTintList(android.content.res.ColorStateList.valueOf(android.graphics.Color.parseColor("#4CAF50")));
                ngoPoliceOnlySwitch.setTrackTintList(android.content.res.ColorStateList.valueOf(android.graphics.Color.parseColor("#81C784")));
            } else {
                ngoPoliceOnlySwitch.setThumbTintList(android.content.res.ColorStateList.valueOf(android.graphics.Color.parseColor("#F44336")));
                ngoPoliceOnlySwitch.setTrackTintList(android.content.res.ColorStateList.valueOf(android.graphics.Color.parseColor("#E57373")));
            }
        });

        tagRescue = findViewById(R.id.tagRescue);
        tagFood = findViewById(R.id.tagFood);
        tagMedical = findViewById(R.id.tagMedical);
        tagFire = findViewById(R.id.tagFire);

        tagRescue.setOnClickListener(v -> {
            isRescueSelected = !isRescueSelected;
            tagRescue.setBackgroundResource(isRescueSelected ? R.drawable.tag_selected_bg : R.drawable.tag_unselected_bg);
        });

        tagFood.setOnClickListener(v -> {
            isFoodSelected = !isFoodSelected;
            tagFood.setBackgroundResource(isFoodSelected ? R.drawable.tag_selected_bg : R.drawable.tag_unselected_bg);
        });

        tagMedical.setOnClickListener(v -> {
            isMedicalSelected = !isMedicalSelected;
            tagMedical.setBackgroundResource(isMedicalSelected ? R.drawable.tag_selected_bg : R.drawable.tag_unselected_bg);
        });

        tagFire.setOnClickListener(v -> {
            isFireSelected = !isFireSelected;
            tagFire.setBackgroundResource(isFireSelected ? R.drawable.tag_selected_bg : R.drawable.tag_unselected_bg);
        });

        btnRefreshGps.setOnClickListener(v -> {
            Toast.makeText(this, "Acquiring fresh GPS lock... / स्थान अपडेट हो रहा है...", Toast.LENGTH_SHORT).show();
            getLocation();
        });

        getLocation();

        pulseCircle1 = findViewById(R.id.pulseCircle1);
        pulseCircle2 = findViewById(R.id.pulseCircle2);
        pulseCircle3 = findViewById(R.id.pulseCircle3);

        RelayManager.getInstance().init(connectionsClient);
        requestNearbyPermissions();

        startSOSBtn.setOnClickListener(v -> {
            if (!isAdvertising) startAdvertising();
            else sendMessageToAll();
        });

        ObjectAnimator btnPulseX = ObjectAnimator.ofFloat(startSOSBtn, "scaleX", 1.0f, 1.05f);
        btnPulseX.setRepeatCount(ValueAnimator.INFINITE);
        btnPulseX.setRepeatMode(ValueAnimator.REVERSE);
        ObjectAnimator btnPulseY = ObjectAnimator.ofFloat(startSOSBtn, "scaleY", 1.0f, 1.05f);
        btnPulseY.setRepeatCount(ValueAnimator.INFINITE);
        btnPulseY.setRepeatMode(ValueAnimator.REVERSE);
        AnimatorSet btnBreathing = new AnimatorSet();
        btnBreathing.playTogether(btnPulseX, btnPulseY);
        btnBreathing.setDuration(1200);
        btnBreathing.start();

        stopSOSBtn.setOnClickListener(v -> stopAdvertising());

        receiver = new BroadcastReceiver() {
            @Override
            public void onReceive(Context context, Intent intent) {
                if (SanketService.ENDPOINT_UPDATED_ACTION.equals(intent.getAction())) {
                    runOnUiThread(() -> {
                        int count = RelayManager.getInstance().getActiveEndpointsCount();
                        statusText.setText("Connected / जुड़े हुए: " + count + " node(s)");
                    });
                }
            }
        };

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(receiver, new IntentFilter(SanketService.ENDPOINT_UPDATED_ACTION), RECEIVER_EXPORTED);
        } else {
            registerReceiver(receiver, new IntentFilter(SanketService.ENDPOINT_UPDATED_ACTION));
        }

        int count = RelayManager.getInstance().getActiveEndpointsCount();
        if (count > 0) {
            statusText.setText("Connected / जुड़े हुए: " + count + " node(s)");
        }
    }

    private float dpToPx(int dp) {
        return dp * getResources().getDisplayMetrics().density;
    }

    private void setGpsAcquiring() {
        if (gpsStatusPill == null) return;
        gpsStatusPill.setText("ACQUIRING GPS • खोज जारी...");
        gpsStatusPill.setTextColor(ContextCompat.getColor(this, R.color.gps_acquiring_text));
        GradientDrawable pillBg = new GradientDrawable();
        pillBg.setCornerRadius(dpToPx(12));
        pillBg.setColor(ContextCompat.getColor(this, R.color.gps_acquiring_bg));
        gpsStatusPill.setBackground(pillBg);
        gpsStatusIcon.setColorFilter(ContextCompat.getColor(this, R.color.gps_acquiring_text));
        locationText.setText("Acquiring GPS fix... • उपग्रह सिग्नल प्रतीक्षारत...");
    }

    private void updateGpsLocked(Location location) {
        currentLat = location.getLatitude();
        currentLon = location.getLongitude();
        float accuracy = location.getAccuracy();

        if (gpsStatusPill == null) return;
        gpsStatusPill.setText("GPS LOCKED • स्थान प्राप्त");
        gpsStatusPill.setTextColor(ContextCompat.getColor(this, R.color.gps_locked_text));
        GradientDrawable pillBg = new GradientDrawable();
        pillBg.setCornerRadius(dpToPx(12));
        pillBg.setColor(ContextCompat.getColor(this, R.color.gps_locked_bg));
        gpsStatusPill.setBackground(pillBg);
        gpsStatusIcon.setColorFilter(ContextCompat.getColor(this, R.color.gps_locked_text));

        String accStr = accuracy > 0 ? String.format(Locale.US, " (±%.0fm)", accuracy) : "";
        locationText.setText(String.format(Locale.US, "%.5f, %.5f%s", currentLat, currentLon, accStr));
    }

    private void updateGpsUnavailable(String reason) {
        if (gpsStatusPill == null) return;
        gpsStatusPill.setText("GPS UNAVAILABLE • अनुपलब्ध");
        gpsStatusPill.setTextColor(ContextCompat.getColor(this, R.color.gps_unavailable_text));
        GradientDrawable pillBg = new GradientDrawable();
        pillBg.setCornerRadius(dpToPx(12));
        pillBg.setColor(ContextCompat.getColor(this, R.color.gps_unavailable_bg));
        gpsStatusPill.setBackground(pillBg);
        gpsStatusIcon.setColorFilter(ContextCompat.getColor(this, R.color.gps_unavailable_text));

        locationText.setText("Location unavailable • टैप करके पुनः प्रयास करें");
    }

    private void getLocation() {
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION},
                    REQUEST_LOCATION_PERMISSION);
            setGpsAcquiring();
            return;
        }

        setGpsAcquiring();
        CancellationTokenSource cts = new CancellationTokenSource();
        fusedLocationClient.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, cts.getToken())
                .addOnSuccessListener(location -> {
                    if (location != null) {
                        updateGpsLocked(location);
                    } else {
                        fusedLocationClient.getLastLocation().addOnSuccessListener(loc -> {
                            if (loc != null) updateGpsLocked(loc);
                            else updateGpsUnavailable("No GPS lock");
                        }).addOnFailureListener(e -> updateGpsUnavailable(e.getMessage()));
                    }
                })
                .addOnFailureListener(e -> updateGpsUnavailable(e.getMessage()));
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQUEST_LOCATION_PERMISSION) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                getLocation();
            } else {
                updateGpsUnavailable("Location permission denied");
            }
        }
    }

    private void requestNearbyPermissions() {
        List<String> permissions = new ArrayList<>();
        permissions.add(Manifest.permission.ACCESS_FINE_LOCATION);
        permissions.add(Manifest.permission.ACCESS_COARSE_LOCATION);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            permissions.add(Manifest.permission.BLUETOOTH_SCAN);
            permissions.add(Manifest.permission.BLUETOOTH_ADVERTISE);
            permissions.add(Manifest.permission.BLUETOOTH_CONNECT);
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            permissions.add(Manifest.permission.NEARBY_WIFI_DEVICES);
            permissions.add(Manifest.permission.POST_NOTIFICATIONS);
        }
        ActivityCompat.requestPermissions(this, permissions.toArray(new String[0]), 1);
    }

    private void startPulseAnimation() {
        if (pulseAnimatorSet != null) {
            pulseAnimatorSet.cancel();
        }

        pulseCircle1.setVisibility(View.VISIBLE);
        pulseCircle2.setVisibility(View.VISIBLE);
        pulseCircle3.setVisibility(View.VISIBLE);

        AnimatorSet set1 = createPulseAnimator(pulseCircle1, 0);
        AnimatorSet set2 = createPulseAnimator(pulseCircle2, 1000);
        AnimatorSet set3 = createPulseAnimator(pulseCircle3, 2000);

        pulseAnimatorSet = new AnimatorSet();
        pulseAnimatorSet.playTogether(set1, set2, set3);
        pulseAnimatorSet.start();
    }

    private AnimatorSet createPulseAnimator(View view, long delay) {
        ObjectAnimator scaleX = ObjectAnimator.ofFloat(view, "scaleX", 1f, 1.8f);
        scaleX.setRepeatCount(ValueAnimator.INFINITE);
        scaleX.setRepeatMode(ValueAnimator.RESTART);

        ObjectAnimator scaleY = ObjectAnimator.ofFloat(view, "scaleY", 1f, 1.8f);
        scaleY.setRepeatCount(ValueAnimator.INFINITE);
        scaleY.setRepeatMode(ValueAnimator.RESTART);

        ObjectAnimator alpha = ObjectAnimator.ofFloat(view, "alpha", 1f, 0f);
        alpha.setRepeatCount(ValueAnimator.INFINITE);
        alpha.setRepeatMode(ValueAnimator.RESTART);

        AnimatorSet set = new AnimatorSet();
        set.playTogether(scaleX, scaleY, alpha);
        set.setDuration(3000);
        set.setStartDelay(delay);
        return set;
    }

    private void stopPulseAnimation() {
        if (pulseAnimatorSet != null) {
            pulseAnimatorSet.cancel();
        }
        pulseCircle1.setVisibility(View.INVISIBLE);
        pulseCircle2.setVisibility(View.INVISIBLE);
        pulseCircle3.setVisibility(View.INVISIBLE);
    }

    private void startAdvertising() {
        String msg = messageInput.getText().toString().trim();
        if (msg.isEmpty()) {
            msg = "Help Needed!";
        }
        if (msg.length() > 30) {
            msg = msg.substring(0, 30);
        }
        String modelName = Build.MODEL;
        if (modelName.length() > 10) {
            modelName = modelName.substring(0, 10);
        }
        try {
            SharedPreferences prefs = getSharedPreferences("sanket_prefs", MODE_PRIVATE);
            String deviceId = prefs.getString("device_id", "");
            if (deviceId.isEmpty()) {
                deviceId = java.util.UUID.randomUUID().toString().substring(0, 8);
                prefs.edit().putString("device_id", deviceId).apply();
            }

            String di = deviceId.substring(0, 4);
            String np = ngoPoliceOnlySwitch.isChecked() ? "1" : "0";
            String shortModel = modelName.trim();
            if (shortModel.length() > 10) {
                shortModel = shortModel.substring(0, 10);
            }
            String advertisingName = di + "," + np + "," + shortModel;

            StringBuilder sb = new StringBuilder();
            if (isRescueSelected) sb.append("r,");
            if (isFoodSelected) sb.append("f,");
            if (isMedicalSelected) sb.append("m,");
            if (isFireSelected) sb.append("a,");
            String tagsString = sb.toString();
            if (tagsString.endsWith(",")) {
                tagsString = tagsString.substring(0, tagsString.length() - 1);
            }

            JSONObject meta = new JSONObject();
            meta.put("type", "meta");
            meta.put("di", deviceId);
            meta.put("n", modelName);
            meta.put("m", msg);
            meta.put("lat", currentLat);
            meta.put("lon", currentLon);
            meta.put("tg", tagsString);
            meta.put("np", ngoPoliceOnlySwitch.isChecked() ? 1 : 0);
            meta.put("t", System.currentTimeMillis());

            Intent serviceIntent = new Intent(this, SanketService.class);
            serviceIntent.setAction(SanketService.ACTION_START_ADVERTISING);
            serviceIntent.putExtra("advertising_json", advertisingName);
            serviceIntent.putExtra("full_metadata_json", meta.toString());
            ContextCompat.startForegroundService(this, serviceIntent);

            isAdvertising = true;
            if (sosButtonTitle != null) sosButtonTitle.setText("SENDING...");
            if (sosButtonSubtitle != null) sosButtonSubtitle.setText("प्रसारण सक्रिय...");
            stopSOSBtn.setVisibility(View.VISIBLE);
            statusText.setText("SOS Active 🚨 Waiting... • सक्रिय 🚨 प्रतीक्षा जारी...");
            startPulseAnimation();
        } catch (Exception e) {
            Toast.makeText(this, "Error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private void stopAdvertising() {
        Intent serviceIntent = new Intent(this, SanketService.class);
        serviceIntent.setAction(SanketService.ACTION_STOP_ADVERTISING);
        startService(serviceIntent);

        isAdvertising = false;
        if (sosButtonTitle != null) sosButtonTitle.setText("SEND SOS");
        if (sosButtonSubtitle != null) sosButtonSubtitle.setText("आपदा संदेश भेजें");
        stopSOSBtn.setVisibility(View.GONE);
        statusText.setText("Status: Idle • स्थिति: निष्क्रिय");
        stopPulseAnimation();
    }

    private String craftMessageJson(String text) {
        try {
            JSONObject obj = new JSONObject();
            obj.put("id", java.util.UUID.randomUUID().toString());
            obj.put("n", android.os.Build.MODEL);
            obj.put("m", text);
            obj.put("t", System.currentTimeMillis());
            obj.put("ttl", 4);
            return obj.toString();
        } catch (Exception e) {
            return "";
        }
    }

    private void sendMessageToAll() {
        String msg = messageInput.getText().toString().trim();
        if (msg.isEmpty()) {
            Toast.makeText(this, "Enter a message!", Toast.LENGTH_SHORT).show();
            return;
        }

        String json = craftMessageJson(msg);
        RelayManager.getInstance().sendMessageToAll(json);
        Toast.makeText(this, "Message sent to all connected users!", Toast.LENGTH_SHORT).show();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (receiver != null) {
            unregisterReceiver(receiver);
        }
        SharedPreferences prefs = getSharedPreferences("sanket_prefs", MODE_PRIVATE);
        if (!prefs.getBoolean("pref_background_scan", false) && !isChangingConfigurations()) {
            Intent serviceIntent = new Intent(this, SanketService.class);
            serviceIntent.setAction(SanketService.ACTION_STOP_ADVERTISING);
            startService(serviceIntent);
            stopService(serviceIntent);
            stopPulseAnimation();
        }
    }
}
