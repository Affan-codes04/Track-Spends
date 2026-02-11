package com.example.trackspends;

import android.app.PendingIntent;
import android.content.Intent;
import android.util.Log;

import androidx.annotation.NonNull;

import com.google.firebase.messaging.FirebaseMessagingService;
import com.google.firebase.messaging.RemoteMessage;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.HashMap;
import java.util.Map;

public class MyFirebaseMessagingService extends FirebaseMessagingService {

    private static final String TAG = "FCM_Service";

    @Override
    public void onMessageReceived(@NonNull RemoteMessage remoteMessage) {
        super.onMessageReceived(remoteMessage);

        Log.d(TAG, "FCM Message Received: " + remoteMessage.getData());

        String title = "TrackSpends";
        String body = "Tap to view today's summary";

        // For notification sent from server
        if (remoteMessage.getNotification() != null) {
            title = remoteMessage.getNotification().getTitle();
            body = remoteMessage.getNotification().getBody();
        }

        // Prepare tap intent → open summary screen
        Intent intent = new Intent(this, SummaryActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);

        PendingIntent pendingIntent = PendingIntent.getActivity(
                this,
                992,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        // Show notification
        NotificationHelper.showNotification(
                this,
                title != null ? title : "TrackSpends",
                body != null ? body : "Tap to view summary",
                pendingIntent
        );
    }

    @Override
    public void onNewToken(@NonNull String token) {
        super.onNewToken(token);

        Log.d(TAG, "FCM Token refreshed: " + token);

        // Save to Firestore (we'll use this later in Cloud Function)
        FirebaseFirestore.getInstance()
                .collection("devices")
                .document("device_affan")   // later you can use UID
                .set(new HashMap<String, Object>() {{
                    put("token", token);
                    put("updatedAt", new java.util.Date());
                }});
    }
}
