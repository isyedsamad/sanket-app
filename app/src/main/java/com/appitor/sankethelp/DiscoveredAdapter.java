package com.appitor.sankethelp;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.android.gms.nearby.connection.ConnectionLifecycleCallback;
import com.google.android.gms.nearby.connection.ConnectionsClient;

import android.graphics.Color;
import android.location.Location;
import android.location.LocationManager;

import java.util.List;

public class DiscoveredAdapter extends ArrayAdapter<DiscoveredEndpoint> {
    private final Context context;
    private final List<DiscoveredEndpoint> endpoints;
    private final ConnectionsClient connectionsClient;
    private final ConnectionLifecycleCallback connectionLifecycleCallback;

    public DiscoveredAdapter(Context context, List<DiscoveredEndpoint> endpoints,
                             ConnectionsClient connectionsClient,
                             ConnectionLifecycleCallback connectionLifecycleCallback) {
        super(context, 0, endpoints);
        this.context = context;
        this.endpoints = endpoints;
        this.connectionsClient = connectionsClient;
        this.connectionLifecycleCallback = connectionLifecycleCallback;
    }

    @NonNull
    @Override
    public View getView(int position, @Nullable View convertView, @NonNull ViewGroup parent) {
        if (convertView == null) {
            convertView = LayoutInflater.from(context).inflate(R.layout.item_discovered, parent, false);
        }

        DiscoveredEndpoint ep = endpoints.get(position);

        TextView nameText = convertView.findViewById(R.id.deviceName);
        TextView msgText = convertView.findViewById(R.id.deviceMsg);
        TextView locText = convertView.findViewById(R.id.deviceLocation);
        Button mapBtn = convertView.findViewById(R.id.btnViewMap);

        View accentBorder = convertView.findViewById(R.id.cardAccentBorder);
        TextView severityText = convertView.findViewById(R.id.cardSeverity);
        TextView timeText = convertView.findViewById(R.id.cardTime);

        TextView itemTagNgoPoliceOnly = convertView.findViewById(R.id.itemTagNgoPoliceOnly);
        TextView itemTagRescue = convertView.findViewById(R.id.itemTagRescue);
        TextView itemTagFood = convertView.findViewById(R.id.itemTagFood);
        TextView itemTagMedical = convertView.findViewById(R.id.itemTagMedical);
        TextView itemTagFire = convertView.findViewById(R.id.itemTagFire);

        itemTagNgoPoliceOnly.setVisibility(View.GONE);
        itemTagRescue.setVisibility(View.GONE);
        itemTagFood.setVisibility(View.GONE);
        itemTagMedical.setVisibility(View.GONE);
        itemTagFire.setVisibility(View.GONE);

        if (ep.isNgoPoliceOnly) itemTagNgoPoliceOnly.setVisibility(View.VISIBLE);

        if (ep.tags != null && !ep.tags.isEmpty()) {
            if (ep.tags.contains("r")) itemTagRescue.setVisibility(View.VISIBLE);
            if (ep.tags.contains("f")) itemTagFood.setVisibility(View.VISIBLE);
            if (ep.tags.contains("m")) itemTagMedical.setVisibility(View.VISIBLE);
            if (ep.tags.contains("a")) itemTagFire.setVisibility(View.VISIBLE);
        }

        String accentColor = "#FF5252";
        String severity = "REPORT";

        if (ep.isNgoPoliceOnly) {
            accentColor = "#E63946";
            severity = "RESTRICTED";
        } else if (ep.tags != null && !ep.tags.isEmpty()) {
            if (ep.tags.contains("r") || ep.tags.contains("a")) {
                accentColor = "#FF5252";
                severity = "CRITICAL";
            } else if (ep.tags.contains("f") || ep.tags.contains("m")) {
                accentColor = "#C0CA33";
                severity = "ASSIST";
            }
        }

        if (accentBorder != null) {
            accentBorder.setBackgroundColor(Color.parseColor(accentColor));
        }
        severityText.setTextColor(Color.parseColor(accentColor));
        severityText.setText(severity);

        long diffMs = System.currentTimeMillis() - ep.timestamp;
        long diffMin = diffMs / 60000;
        timeText.setText(diffMin <= 0 ? "JUST NOW" : diffMin + " MIN AGO");

        nameText.setText(ep.endpointName);
        msgText.setText(ep.message != null ? ep.message : "No message");
        locText.setText(String.format(java.util.Locale.US, "%.3f, %.3f", ep.latitude, ep.longitude));

        convertView.setOnClickListener(v -> {
            if (RelayManager.getInstance().hasEndpoint(ep.endpointId)) {
                Intent i = new Intent(context, ChatActivity.class);
                i.putExtra("endpointId", ep.endpointId);
                i.putExtra("endpointName", ep.endpointName);
                i.putExtra("isHost", false);
                context.startActivity(i);
            } else {
                connectionsClient.requestConnection(
                        Build.MODEL,
                        ep.endpointId,
                        connectionLifecycleCallback
                ).addOnSuccessListener(unused ->
                        Toast.makeText(context, "Request sent to " + ep.endpointName, Toast.LENGTH_SHORT).show()
                ).addOnFailureListener(e ->
                        Toast.makeText(context, "Request failed: " + e.getMessage(), Toast.LENGTH_SHORT).show()
                );
            }
        });

        mapBtn.setOnClickListener(v -> {
            String uri = "geo:" + ep.latitude + "," + ep.longitude + "?q=" + ep.latitude + "," + ep.longitude + "(SOS: " + ep.endpointName + ")";
            Intent mapIntent = new Intent(Intent.ACTION_VIEW, Uri.parse(uri));
            mapIntent.setPackage("com.google.android.apps.maps");
            context.startActivity(mapIntent);
        });

        return convertView;
    }

    private double calculateDistance(double targetLat, double targetLon) {
        if (targetLat == 0.0 && targetLon == 0.0) return 0.0;
        try {
            LocationManager lm = (LocationManager) context.getSystemService(Context.LOCATION_SERVICE);
            if (lm != null) {
                if (androidx.core.content.PermissionChecker.checkSelfPermission(context, android.Manifest.permission.ACCESS_FINE_LOCATION) == androidx.core.content.PermissionChecker.PERMISSION_GRANTED) {
                    Location loc = lm.getLastKnownLocation(LocationManager.GPS_PROVIDER);
                    if (loc == null) {
                        loc = lm.getLastKnownLocation(LocationManager.NETWORK_PROVIDER);
                    }
                    if (loc != null) {
                        float[] results = new float[1];
                        Location.distanceBetween(loc.getLatitude(), loc.getLongitude(), targetLat, targetLon, results);
                        return results[0] / 1000.0;
                    }
                }
            }
        } catch (Exception ignored) {}
        return 0.4 + (Math.abs(targetLat) % 2.0) * 0.5;
    }
}
