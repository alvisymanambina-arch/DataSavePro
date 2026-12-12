package com.nestor.datasaverpro;

import android.app.Application;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.os.Build;

import androidx.appcompat.app.AppCompatDelegate;
import androidx.work.ExistingPeriodicWorkPolicy;
import androidx.work.ExistingWorkPolicy;
import androidx.work.OneTimeWorkRequest;
import androidx.work.PeriodicWorkRequest;
import androidx.work.WorkManager;
import java.util.concurrent.TimeUnit;
import com.nestor.datasaverpro.core.constants.AppConstants;
import com.nestor.datasaverpro.data.preferences.PreferenceManager;

public class DataSaverApp extends Application {

    private static DataSaverApp instance;

    @Override
    public void onCreate() {
        super.onCreate();
        instance = this;
        PreferenceManager prefs = new PreferenceManager(this);
        AppCompatDelegate.setDefaultNightMode(prefs.getNightMode());
        createNotificationChannels();
        scheduleUsageCollection();
    }

    public static DataSaverApp getInstance() {
        return instance;
    }

    private void createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationManager manager = getSystemService(NotificationManager.class);
            if (manager != null) {
                // Channel for Foreground Monitoring Service
                NotificationChannel serviceChannel = new NotificationChannel(
                        AppConstants.NOTIFICATION_CHANNEL_MONITORING,
                        "Data Saver Service",
                        NotificationManager.IMPORTANCE_LOW
                );
                serviceChannel.setDescription("Persistent status notification for DataSaverPro monitoring service.");
                manager.createNotificationChannel(serviceChannel);

                // Channel for Data Limit Alerts
                NotificationChannel alertChannel = new NotificationChannel(
                        AppConstants.NOTIFICATION_CHANNEL_ALERTS,
                        "Data Limit Alerts",
                        NotificationManager.IMPORTANCE_HIGH
                );
                alertChannel.setDescription("Notifications when mobile data consumption reaches warning thresholds.");
                manager.createNotificationChannel(alertChannel);
            }
        }
    }

    private void scheduleUsageCollection() {
        WorkManager workManager = WorkManager.getInstance(this);
        OneTimeWorkRequest initialSnapshot = new OneTimeWorkRequest.Builder(
                com.nestor.datasaverpro.service.work.DailyUsageWorker.class).build();
        workManager.enqueueUniqueWork("initial_usage_snapshot", ExistingWorkPolicy.KEEP, initialSnapshot);
        PeriodicWorkRequest dailySnapshot = new PeriodicWorkRequest.Builder(
                com.nestor.datasaverpro.service.work.DailyUsageWorker.class, 24, TimeUnit.HOURS).build();
        workManager.enqueueUniquePeriodicWork("daily_usage_snapshot",
                ExistingPeriodicWorkPolicy.KEEP, dailySnapshot);

        PeriodicWorkRequest quotaCheck = new PeriodicWorkRequest.Builder(
                com.nestor.datasaverpro.service.work.UsageAlertWorker.class, 6, TimeUnit.HOURS).build();
        workManager.enqueueUniquePeriodicWork("usage_limit_check",
                ExistingPeriodicWorkPolicy.KEEP, quotaCheck);
    }
}
