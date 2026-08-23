package com.appitor.sankethelp;

import com.google.android.gms.nearby.connection.ConnectionsClient;
import com.google.android.gms.nearby.connection.Payload;
import org.json.JSONObject;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.Set;

public class RelayManager {
    private static RelayManager instance;
    private final Set<String> seenMessageIds = new HashSet<>();
    private final Set<String> activeEndpoints = new HashSet<>();
    private int relayedCount = 0;
    private ConnectionsClient connectionsClient;
    private RelayListener listener;
    private MessageListener messageListener;

    public interface RelayListener {
        void onRelayCountChanged(int newCount);
    }

    public interface MessageListener {
        void onMessageReceived(String sender, String message);
    }

    private RelayManager() {}

    public static synchronized RelayManager getInstance() {
        if (instance == null) {
            instance = new RelayManager();
        }
        return instance;
    }

    public void setListener(RelayListener listener) {
        this.listener = listener;
        if (listener != null) {
            listener.onRelayCountChanged(relayedCount);
        }
    }

    public void setMessageListener(MessageListener listener) {
        this.messageListener = listener;
    }

    public void init(ConnectionsClient client) {
        this.connectionsClient = client;
    }

    public int getRelayedCount() {
        return relayedCount;
    }

    public void addEndpoint(String endpointId) {
        activeEndpoints.add(endpointId);
    }

    public boolean hasEndpoint(String endpointId) {
        return activeEndpoints.contains(endpointId);
    }

    public void removeEndpoint(String endpointId) {
        activeEndpoints.remove(endpointId);
    }

    public void clearAll() {
        activeEndpoints.clear();
    }

    public int getActiveEndpointsCount() {
        return activeEndpoints.size();
    }

    public void sendMessageToAll(String jsonString) {
        if (connectionsClient == null) return;
        byte[] bytes = jsonString.getBytes(StandardCharsets.UTF_8);
        for (String endpointId : activeEndpoints) {
            connectionsClient.sendPayload(endpointId, Payload.fromBytes(bytes));
        }
    }

    public boolean processMessage(String jsonString, String fromEndpointId) {
        try {
            JSONObject obj = new JSONObject(jsonString);
            if (!obj.has("id")) {
                return false;
            }
            String msgId = obj.getString("id");
            if (seenMessageIds.contains(msgId)) {
                return false;
            }
            seenMessageIds.add(msgId);
            String sender = obj.optString("n", "Unknown");
            String msg = obj.optString("m", "");
            if (messageListener != null) {
                messageListener.onMessageReceived(sender, msg);
            }
            int ttl = obj.optInt("ttl", 3);
            ttl--;
            if (ttl > 0) {
                obj.put("ttl", ttl);
                String updatedJson = obj.toString();
                byte[] bytes = updatedJson.getBytes(StandardCharsets.UTF_8);
                boolean messageForwarded = false;
                for (String endpointId : activeEndpoints) {
                    if (!endpointId.equals(fromEndpointId)) {
                        connectionsClient.sendPayload(endpointId, Payload.fromBytes(bytes));
                        messageForwarded = true;
                    }
                }
                if (messageForwarded) {
                    relayedCount++;
                    if (listener != null) {
                        listener.onRelayCountChanged(relayedCount);
                    }
                }
            }
            return true;
        } catch (Exception e) {
            return false;
        }
    }
}
