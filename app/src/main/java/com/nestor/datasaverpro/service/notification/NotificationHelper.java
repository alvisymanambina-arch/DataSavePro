package com.nestor.datasaverpro.service.notification;

import android.app.Notification;
import android.content.Context;
import androidx.annotation.NonNull;
import androidx.core.app.NotificationCompat;
import com.nestor.datasaverpro.R;
import com.nestor.datasaverpro.core.constants.AppConstants;

public class NotificationHelper {

    public static Notification createMonitoringNotification(@NonNull Context context, @NonNull String statusText) {
        return new NotificationCompat.Builder(context, AppConstants.NOTIFICATION_CHANNEL_MONITORING)
                .setContentTitle("DataSaverPro Active")
                .setContentText(statusText)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setOngoing(true)
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .build();
    }

    public static Notification createAlertNotification(@NonNull Context context, @NonNull String title, @NonNull String message) {
        return new NotificationCompat.Builder(context, AppConstants.NOTIFICATION_CHANNEL_ALERTS)
                .setContentTitle(title)
                .setContentText(message)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setOnlyAlertOnce(true)
                .setAutoCancel(true)
                .build();
    }
}
