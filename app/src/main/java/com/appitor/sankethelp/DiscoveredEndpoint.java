package com.appitor.sankethelp;

public class DiscoveredEndpoint {
    public String endpointId;
    public String endpointName;
    public String message;
    public double latitude;
    public double longitude;
    public String tags = "";
    public boolean isNgoPoliceOnly = false;
    public long timestamp;

    public DiscoveredEndpoint(String endpointId, String endpointName, String message, double latitude, double longitude) {
        this.endpointId = endpointId;
        this.endpointName = endpointName;
        this.message = message;
        this.latitude = latitude;
        this.longitude = longitude;
        this.timestamp = System.currentTimeMillis();
    }

    public DiscoveredEndpoint(String endpointId, String endpointName, String message, double latitude, double longitude, String tags) {
        this.endpointId = endpointId;
        this.endpointName = endpointName;
        this.message = message;
        this.latitude = latitude;
        this.longitude = longitude;
        this.tags = tags;
        this.timestamp = System.currentTimeMillis();
    }

    public DiscoveredEndpoint(String endpointId, String endpointName, String message, double latitude, double longitude, String tags, boolean isNgoPoliceOnly) {
        this.endpointId = endpointId;
        this.endpointName = endpointName;
        this.message = message;
        this.latitude = latitude;
        this.longitude = longitude;
        this.tags = tags;
        this.isNgoPoliceOnly = isNgoPoliceOnly;
        this.timestamp = System.currentTimeMillis();
    }
}
