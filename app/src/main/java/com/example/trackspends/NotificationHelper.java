package com.example.trackspends;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.os.Build;

import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;

public class NotificationHelper {

    public static final String CHANNEL_ID = "trackspends_daily_summary";

    public static void createChannel(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {

            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    "Daily Summary",
                    NotificationManager.IMPORTANCE_DEFAULT
            );

            channel.setDescription("Shows end-of-day spending summaries.");
            channel.enableVibration(true);

            NotificationManager manager = context.getSystemService(NotificationManager.class);
            if (manager != null) {
                manager.createNotificationChannel(channel);
            }
        }
    }

    public static void showNotification(Context context, String title, String text, PendingIntent intent) {

        // Use BigText so long summaries look clean
        NotificationCompat.BigTextStyle bigText = new NotificationCompat.BigTextStyle()
                .bigText(text);

        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_notifications)   // your icon
                .setContentTitle(title)
                .setContentText(text)
                .setStyle(bigText)
                .setAutoCancel(true)
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setContentIntent(intent);

        NotificationManagerCompat managerCompat = NotificationManagerCompat.from(context);

        // Android 13+ permission check
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (context.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)
                    != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                // Permission not granted → do NOT show notification
                return;
            }
        }

        managerCompat.notify(2001, builder.build());
    }
}
