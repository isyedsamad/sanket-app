package com.appitor.sankethelp;

import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;
import android.os.IBinder;
import android.os.PowerManager;
import android.os.SystemClock;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;
import com.google.android.gms.nearby.Nearby;
import com.google.android.gms.nearby.connection.*;

import org.json.JSONObject;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

public class SanketService extends Service {
    public static final String ACTION_START_SCAN = "com.appitor.sankethelp.ACTION_START_SCAN";
    public static final String ACTION_STOP_VIBRATION = "com.appitor.sankethelp.ACTION_STOP_VIBRATION";
    public static final String ACTION_START_ADVERTISING = "com.appitor.sankethelp.ACTION_START_ADVERTISING";
    public static final String ACTION_STOP_ADVERTISING = "com.appitor.sankethelp.ACTION_STOP_ADVERTISING";
    public static final String ACTION_DISABLE_BACKGROUND_SCAN = "com.appitor.sankethelp.ACTION_DISABLE_BACKGROUND_SCAN";
    public static final String ENDPOINT_UPDATED_ACTION = "com.appitor.sankethelp.ENDPOINT_UPDATED";

    private static final String CHANNEL_SERVICE_ID = "sanket_service_channel";
    private static final String CHANNEL_ALERT_ID = "sanket_alert_channel";
    private static final int SERVICE_NOTIFICATION_ID = 1;
    private static final int ALERT_NOTIFICATION_ID = 2;

    public static final List<DiscoveredEndpoint> discoveredEndpoints = new ArrayList<>();

    private ConnectionsClient connectionsClient;
    private Vibrator vibrator;
    private PowerManager.WakeLock wakeLock;
    private boolean isVibrating = false;
    private boolean isDiscovering = false;
    private boolean isAdvertising = false;
    private String advertisingJson = "";

    @Override
    public void onCreate() {
        super.onCreate();
        connectionsClient = Nearby.getConnectionsClient(this);
        vibrator = (Vibrator) getSystemService(VIBRATOR_SERVICE);
        createNotificationChannels();
        startForeground(SERVICE_NOTIFICATION_ID, getServiceNotification());

        PowerManager pm = (PowerManager) getSystemService(POWER_SERVICE);
        if (pm != null) {
            wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "Sanket::BackgroundWakeLock");
            wakeLock.acquire();
        }
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null && intent.getAction() != null) {
            String action = intent.getAction();
            if (ACTION_STOP_VIBRATION.equals(action)) {
                stopVibration();
            } else if (ACTION_START_SCAN.equals(action)) {
                startDiscovery();
            } else if (ACTION_START_ADVERTISING.equals(action)) {
                advertisingJson = intent.getStringExtra("advertising_json");
                startAdvertising();
            } else if (ACTION_STOP_ADVERTISING.equals(action)) {
                stopAdvertising();
            } else if (ACTION_DISABLE_BACKGROUND_SCAN.equals(action)) {
                disableBackgroundScanOption();
            }
        } else {
            SharedPreferences prefs = getSharedPreferences("sanket_prefs", MODE_PRIVATE);
            if (prefs.getBoolean("pref_background_scan", false)) {
                startDiscovery();
            }
        }
        return START_STICKY;
    }

    private void disableBackgroundScanOption() {
        SharedPreferences prefs = getSharedPreferences("sanket_prefs", MODE_PRIVATE);
        prefs.edit().putBoolean("pref_background_scan", false).apply();
        stopVibration();
        stopSelf();
    }

    private void startDiscovery() {
        if (isDiscovering) return;
        DiscoveryOptions options = new DiscoveryOptions.Builder().setStrategy(Strategy.P2P_CLUSTER).build();
        connectionsClient.startDiscovery(getPackageName(), discoveryCallback, options)
                .addOnSuccessListener(unused -> isDiscovering = true)
                .addOnFailureListener(e -> Toast.makeText(SanketService.this, "Scan Failed: " + e.getMessage(), Toast.LENGTH_LONG).show());
    }

    private void startAdvertising() {
        if (advertisingJson == null || advertisingJson.isEmpty()) return;
        if (isAdvertising) {
            connectionsClient.stopAdvertising();
        }
        AdvertisingOptions options = new AdvertisingOptions.Builder().setStrategy(Strategy.P2P_CLUSTER).build();
        connectionsClient.startAdvertising(advertisingJson, getPackageName(), connectionLifecycleCallback, options)
                .addOnSuccessListener(unused -> isAdvertising = true)
                .addOnFailureListener(e -> Toast.makeText(SanketService.this, "Broadcast Failed: " + e.getMessage(), Toast.LENGTH_LONG).show());
    }

    private void stopAdvertising() {
        connectionsClient.stopAdvertising();
        isAdvertising = false;
    }

    private final EndpointDiscoveryCallback discoveryCallback = new EndpointDiscoveryCallback() {
        @Override
        public void onEndpointFound(@NonNull String endpointId, @NonNull DiscoveredEndpointInfo info) {
            try {
                JSONObject obj = new JSONObject(info.getEndpointName());
                String name = obj.optString("n", "Unknown");
                String msg = obj.optString("m", "No message");
                Double lat = obj.has("lat") && !obj.isNull("lat") ? obj.getDouble("lat") : 0.0;
                Double lon = obj.has("lon") && !obj.isNull("lon") ? obj.getDouble("lon") : 0.0;
                String tags = obj.optString("tg", "");

                boolean exists = false;
                for (DiscoveredEndpoint ep : discoveredEndpoints) {
                    if (ep.endpointId.equals(endpointId)) {
                        ep.endpointName = name;
                        ep.message = msg;
                        ep.latitude = lat;
                        ep.longitude = lon;
                        ep.tags = tags;
                        exists = true;
                        break;
                    }
                }
                if (!exists) {
                    discoveredEndpoints.add(new DiscoveredEndpoint(endpointId, name, msg, lat, lon, tags));
                }

                triggerAlertNotification(name, msg);
            } catch (Exception e) {
                String rawName = info.getEndpointName();
                String displayName = "Emergency Alert";
                String displayMsg = "Tap to connect";
                if (rawName != null && !rawName.trim().startsWith("{")) {
                    displayName = rawName;
                }
                boolean exists = false;
                for (DiscoveredEndpoint ep : discoveredEndpoints) {
                    if (ep.endpointId.equals(endpointId)) {
                        ep.endpointName = displayName;
                        ep.message = displayMsg;
                        exists = true;
                        break;
                    }
                }
                if (!exists) {
                    discoveredEndpoints.add(new DiscoveredEndpoint(endpointId, displayName, displayMsg, 0.0, 0.0, ""));
                }
            }
            sendBroadcast(new Intent(ENDPOINT_UPDATED_ACTION));
        }

        @Override
        public void onEndpointLost(@NonNull String endpointId) {
            DiscoveredEndpoint toRemove = null;
            for (DiscoveredEndpoint ep : discoveredEndpoints) {
                if (ep.endpointId.equals(endpointId)) {
                    toRemove = ep;
                    break;
                }
            }
            if (toRemove != null) {
                discoveredEndpoints.remove(toRemove);
            }
            sendBroadcast(new Intent(ENDPOINT_UPDATED_ACTION));
        }
    };

    private final ConnectionLifecycleCallback connectionLifecycleCallback = new ConnectionLifecycleCallback() {
        @Override
        public void onConnectionInitiated(@NonNull String endpointId, @NonNull ConnectionInfo connectionInfo) {
            connectionsClient.acceptConnection(endpointId, payloadCallback);
        }

        @Override
        public void onConnectionResult(@NonNull String endpointId, @NonNull ConnectionResolution result) {
            if (result.getStatus().isSuccess()) {
                RelayManager.getInstance().addEndpoint(endpointId);
                sendBroadcast(new Intent(ENDPOINT_UPDATED_ACTION));
            }
        }

        @Override
        public void onDisconnected(@NonNull String endpointId) {
            RelayManager.getInstance().removeEndpoint(endpointId);
            sendBroadcast(new Intent(ENDPOINT_UPDATED_ACTION));
        }
    };

    private final PayloadCallback payloadCallback = new PayloadCallback() {
        @Override
        public void onPayloadReceived(@NonNull String endpointId, @NonNull Payload payload) {
            if (payload.asBytes() != null) {
                String json = new String(payload.asBytes(), StandardCharsets.UTF_8);
                RelayManager.getInstance().processMessage(json, endpointId);
            }
        }

        @Override
        public void onPayloadTransferUpdate(@NonNull String endpointId, @NonNull PayloadTransferUpdate update) {
        }
    };

    private void triggerAlertNotification(String sender, String message) {
        startContinuousVibration();

        Intent intent = new Intent(this, HomeActivity.class);
        PendingIntent contentIntent = PendingIntent.getActivity(this, 0, intent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        Intent stopIntent = new Intent(this, SanketService.class);
        stopIntent.setAction(ACTION_STOP_VIBRATION);
        PendingIntent stopPendingIntent = PendingIntent.getService(this, 0, stopIntent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        Intent disableIntent = new Intent(this, SanketService.class);
        disableIntent.setAction(ACTION_DISABLE_BACKGROUND_SCAN);
        PendingIntent disablePendingIntent = PendingIntent.getService(this, 1, disableIntent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        NotificationCompat.Builder builder = new NotificationCompat.Builder(this, CHANNEL_ALERT_ID)
                .setSmallIcon(android.R.drawable.stat_sys_warning)
                .setContentTitle("Emergency SOS Detected! / आपातकालीन संकेत मिला!")
                .setContentText(sender + ": " + message)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setCategory(NotificationCompat.CATEGORY_ALARM)
                .setAutoCancel(true)
                .setContentIntent(contentIntent)
                .addAction(android.R.drawable.ic_menu_close_clear_cancel, "STOP VIBRATION / कंपन बंद करें", stopPendingIntent)
                .addAction(android.R.drawable.ic_menu_delete, "DISABLE MONITORING / निगरानी बंद करें", disablePendingIntent);

        NotificationManager manager = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        if (manager != null) {
            manager.notify(ALERT_NOTIFICATION_ID, builder.build());
        }
    }

    private void startContinuousVibration() {
        if (isVibrating || vibrator == null) return;
        isVibrating = true;
        long[] pattern = {0, 800, 800};
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vibrator.vibrate(VibrationEffect.createWaveform(pattern, 0));
        } else {
            vibrator.vibrate(pattern, 0);
        }
    }

    private void stopVibration() {
        if (vibrator != null) {
            vibrator.cancel();
        }
        isVibrating = false;
        NotificationManager manager = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        if (manager != null) {
            manager.cancel(ALERT_NOTIFICATION_ID);
        }
    }

    private void createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel serviceChannel = new NotificationChannel(
                    CHANNEL_SERVICE_ID,
                    "Sanket Background Service",
                    NotificationManager.IMPORTANCE_LOW
            );
            NotificationChannel alertChannel = new NotificationChannel(
                    CHANNEL_ALERT_ID,
                    "Sanket Emergency Alerts",
                    NotificationManager.IMPORTANCE_HIGH
            );
            alertChannel.enableVibration(false);
            NotificationManager manager = getSystemService(NotificationManager.class);
            if (manager != null) {
                manager.createNotificationChannel(serviceChannel);
                manager.createNotificationChannel(alertChannel);
            }
        }
    }

    private Notification getServiceNotification() {
        Intent intent = new Intent(this, HomeActivity.class);
        PendingIntent pendingIntent = PendingIntent.getActivity(this, 0, intent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        return new NotificationCompat.Builder(this, CHANNEL_SERVICE_ID)
                .setContentTitle("Sanket Mesh Active / संकेत मेश सक्रिय")
                .setContentText("Monitoring signals... / संकेतों की निगरानी की जा रही है...")
                .setSmallIcon(android.R.drawable.stat_notify_chat)
                .setContentIntent(pendingIntent)
                .build();
    }

    @Override
    public void onTaskRemoved(Intent rootIntent) {
        SharedPreferences prefs = getSharedPreferences("sanket_prefs", MODE_PRIVATE);
        if (prefs.getBoolean("pref_background_scan", false)) {
            Intent restartServiceIntent = new Intent(getApplicationContext(), this.getClass());
            restartServiceIntent.setPackage(getPackageName());
            PendingIntent restartServicePendingIntent = PendingIntent.getService(
                    getApplicationContext(),
                    1,
                    restartServiceIntent,
                    PendingIntent.FLAG_ONE_SHOT | PendingIntent.FLAG_IMMUTABLE
            );
            AlarmManager alarmService = (AlarmManager) getApplicationContext().getSystemService(Context.ALARM_SERVICE);
            if (alarmService != null) {
                alarmService.set(
                        AlarmManager.ELAPSED_REALTIME,
                        SystemClock.elapsedRealtime() + 1000,
                        restartServicePendingIntent
                );
            }
        }
        super.onTaskRemoved(rootIntent);
    }

    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    @Override
    public void onDestroy() {
        stopVibration();
        connectionsClient.stopDiscovery();
        connectionsClient.stopAdvertising();
        isDiscovering = false;
        isAdvertising = false;
        if (wakeLock != null && wakeLock.isHeld()) {
            wakeLock.release();
        }
        super.onDestroy();
    }
}
