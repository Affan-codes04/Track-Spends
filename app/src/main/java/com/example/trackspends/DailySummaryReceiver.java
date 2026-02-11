package com.example.trackspends;

import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

public class DailySummaryReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {

        NotificationHelper.createChannel(context);

        Intent openIntent = new Intent(context, SummaryActivity.class);
        PendingIntent pendingIntent = PendingIntent.getActivity(
                context,
                101,
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        NotificationHelper.showNotification(
                context,
                "Today's Spending Summary",
                "Tap to view details",
                pendingIntent
        );

        // 🔁 Reschedule next day's alarm automatically
        AlarmScheduler.scheduleDailyAlarm(context, 15, 50);
    }
}
