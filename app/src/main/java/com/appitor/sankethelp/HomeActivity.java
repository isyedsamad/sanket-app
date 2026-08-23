package com.appitor.sankethelp;

import android.Manifest;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.widget.ImageButton;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import com.google.android.gms.nearby.Nearby;
import com.google.android.gms.nearby.connection.*;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

public class HomeActivity extends AppCompatActivity {
    private static final int REQUEST_CODE_PERMISSIONS = 101;
    private ConnectionsClient connectionsClient;
    private List<DiscoveredEndpoint> endpoints = new ArrayList<>();
    private DiscoveredAdapter adapter;
    private ListView discoveredList;
    private TextView statusTv;
    private TextView relayCountTv;
    private ImageButton settingsBtn;
    private BroadcastReceiver receiver;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_home);

        connectionsClient = Nearby.getConnectionsClient(this);
        RelayManager.getInstance().init(connectionsClient);

        discoveredList = findViewById(R.id.discoveredList);
        statusTv = findViewById(R.id.statusTv);
        relayCountTv = findViewById(R.id.relayCountTv);
        settingsBtn = findViewById(R.id.settingsBtn);

        adapter = new DiscoveredAdapter(this, endpoints, connectionsClient, connectionLifecycleCallback);
        discoveredList.setAdapter(adapter);
        discoveredList.setEmptyView(findViewById(R.id.emptyView));

        RelayManager.getInstance().setListener(newCount -> runOnUiThread(() -> relayCountTv.setText("Total Relayed Messages : " + newCount)));

        findViewById(R.id.sosBtn).setOnClickListener(v -> {
            Intent i = new Intent(HomeActivity.this, SOSActivity.class);
            startActivity(i);
        });


        settingsBtn.setOnClickListener(v -> {
            Intent i = new Intent(HomeActivity.this, SettingsActivity.class);
            startActivity(i);
        });

        receiver = new BroadcastReceiver() {
            @Override
            public void onReceive(Context context, Intent intent) {
                if (SanketService.ENDPOINT_UPDATED_ACTION.equals(intent.getAction())) {
                    runOnUiThread(() -> updateEndpointsList());
                }
            }
        };

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(receiver, new IntentFilter(SanketService.ENDPOINT_UPDATED_ACTION), RECEIVER_EXPORTED);
        } else {
            registerReceiver(receiver, new IntentFilter(SanketService.ENDPOINT_UPDATED_ACTION));
        }

        if (!hasAllPermissions()) {
            ActivityCompat.requestPermissions(this, getRequiredPermissions(), REQUEST_CODE_PERMISSIONS);
        } else {
            startDiscoveryService();
        }
    }

    private void updateEndpointsList() {
        endpoints.clear();
        android.content.SharedPreferences prefs = getSharedPreferences("sanket_prefs", MODE_PRIVATE);
        boolean isNgoEnabled = prefs.getBoolean("pref_ngo_police_mode", false);
        for (DiscoveredEndpoint ep : SanketService.discoveredEndpoints) {
            if (!ep.isNgoPoliceOnly || isNgoEnabled) {
                endpoints.add(ep);
            }
        }
        adapter.notifyDataSetChanged();
    }

    @Override
    protected void onResume() {
        super.onResume();
        updateEndpointsList();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (receiver != null) {
            unregisterReceiver(receiver);
        }
        SharedPreferences prefs = getSharedPreferences("sanket_prefs", MODE_PRIVATE);
        if (!prefs.getBoolean("pref_background_scan", false)) {
            stopService(new Intent(this, SanketService.class));
        }
    }

    private String[] getRequiredPermissions() {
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
        return permissions.toArray(new String[0]);
    }

    private boolean hasAllPermissions() {
        for (String permission : getRequiredPermissions()) {
            if (Manifest.permission.POST_NOTIFICATIONS.equals(permission)) {
                continue;
            }
            if (ContextCompat.checkSelfPermission(this, permission) != PackageManager.PERMISSION_GRANTED) {
                return false;
            }
        }
        return true;
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQUEST_CODE_PERMISSIONS) {
            if (hasAllPermissions()) {
                startDiscoveryService();
            } else {
                Toast.makeText(this, "Permissions required for Nearby Chat!", Toast.LENGTH_LONG).show();
            }
        }
    }

    private void startDiscoveryService() {
        Intent serviceIntent = new Intent(HomeActivity.this, SanketService.class);
        serviceIntent.setAction(SanketService.ACTION_START_SCAN);
        ContextCompat.startForegroundService(HomeActivity.this, serviceIntent);
        statusTv.setText("Discovering... / खोज जारी...");
    }

    private final ConnectionLifecycleCallback connectionLifecycleCallback = new ConnectionLifecycleCallback() {
        @Override
        public void onConnectionInitiated(@NonNull String endpointId, @NonNull ConnectionInfo connectionInfo) {
            connectionsClient.acceptConnection(endpointId, payloadCallback);
        }

        @Override
        public void onConnectionResult(@NonNull String endpointId, @NonNull ConnectionResolution result) {
            if (result.getStatus().isSuccess()) {
                RelayManager.getInstance().addEndpoint(endpointId);
                Toast.makeText(HomeActivity.this, "Connected to " + endpointId, Toast.LENGTH_SHORT).show();
                Intent i = new Intent(HomeActivity.this, ChatActivity.class);
                i.putExtra("endpointId", endpointId);
                i.putExtra("endpointName", endpointId);
                i.putExtra("isHost", false);
                startActivity(i);
            }
        }

        @Override
        public void onDisconnected(@NonNull String endpointId) {
            RelayManager.getInstance().removeEndpoint(endpointId);
            Toast.makeText(HomeActivity.this, "Disconnected from " + endpointId, Toast.LENGTH_SHORT).show();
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
}
