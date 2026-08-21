package com.appitor.sankethelp;

import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import com.google.android.gms.nearby.Nearby;
import com.google.android.gms.nearby.connection.ConnectionsClient;
import com.google.android.gms.nearby.connection.Payload;

import org.json.JSONObject;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;

public class ChatActivity extends AppCompatActivity {
    private ConnectionsClient connectionsClient;
    private String endpointId;
    private String endpointName;
    private boolean isHost;
    private TextView chatStatus;
    private ListView messageListView;
    private EditText messageInput;
    private Button sendBtn;
    private ArrayList<String> messages = new ArrayList<>();
    private ArrayAdapter<String> messageAdapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_chat);

        connectionsClient = Nearby.getConnectionsClient(this);

        endpointId = getIntent().getStringExtra("endpointId");
        endpointName = getIntent().getStringExtra("endpointName");
        isHost = getIntent().getBooleanExtra("isHost", false);

        chatStatus = findViewById(R.id.chatStatus);
        messageListView = findViewById(R.id.messageList);
        messageInput = findViewById(R.id.messageInput);
        sendBtn = findViewById(R.id.sendBtn);

        messageAdapter = new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, messages);
        messageListView.setAdapter(messageAdapter);

        chatStatus.setText("Connected to " + endpointName);

        RelayManager.getInstance().setMessageListener((sender, message) -> addMessage("[" + sender + "] " + message));

        sendBtn.setOnClickListener(v -> {
            String text = messageInput.getText().toString().trim();
            if (text.isEmpty()) return;
            String json = craftMessageJson(text);
            byte[] payload = json.getBytes(StandardCharsets.UTF_8);
            connectionsClient.sendPayload(endpointId, Payload.fromBytes(payload))
                    .addOnSuccessListener(unused -> {
                        addMessage("[Me] " + text);
                        messageInput.setText("");
                    }).addOnFailureListener(e -> addMessage("Send failed: " + e.getMessage()));
        });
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

    private void addMessage(String s) {
        runOnUiThread(() -> {
            messages.add(s);
            messageAdapter.notifyDataSetChanged();
            messageListView.smoothScrollToPosition(messages.size() - 1);
        });
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        RelayManager.getInstance().setMessageListener(null);
    }
}
