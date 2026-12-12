package com.nestor.datasaverpro.service.work;

import android.app.NotificationManager;
import android.content.Context;
import android.net.ConnectivityManager;
import androidx.annotation.NonNull;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import com.nestor.datasaverpro.core.constants.AppConstants;
import com.nestor.datasaverpro.core.network.NetworkStatsHelper;
import com.nestor.datasaverpro.core.permissions.PermissionManager;
import com.nestor.datasaverpro.core.utils.DataFormatter;
import com.nestor.datasaverpro.core.utils.DateTimeUtils;
import com.nestor.datasaverpro.core.utils.UsagePeriod;
import com.nestor.datasaverpro.R;
import com.nestor.datasaverpro.data.database.AppDatabase;
import com.nestor.datasaverpro.data.entities.AppConfigEntity;
import com.nestor.datasaverpro.data.preferences.PreferenceManager;
import com.nestor.datasaverpro.service.notification.NotificationHelper;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.Map;

public class UsageAlertWorker extends Worker {

    public UsageAlertWorker(@NonNull Context context, @NonNull WorkerParameters params) {
        super(context, params);
    }

    @NonNull
    @Override
    public Result doWork() {
        Context context = getApplicationContext();
        if (!PermissionManager.hasUsageAccessPermission(context)) return Result.success();
        if (!PermissionManager.hasNotificationPermission(context)) return Result.success();
        PreferenceManager prefs = new PreferenceManager(context);
        NetworkStatsHelper statsHelper = new NetworkStatsHelper(context);

        long endTime = System.currentTimeMillis();
        long dayStart = DateTimeUtils.getStartOfDayTimestamp();
        long weekStart = DateTimeUtils.getStartOfWeekTimestamp();
        long dailyBytes = statsHelper.getTotalBytesForNetwork(ConnectivityManager.TYPE_MOBILE, dayStart, endTime);
        long weeklyBytes = statsHelper.getTotalBytesForNetwork(ConnectivityManager.TYPE_MOBILE, weekStart, endTime);
        if (dailyBytes < 0 || weeklyBytes < 0) return Result.retry();

        android.content.SharedPreferences alertPrefs = context.getSharedPreferences(
                AppConstants.PREF_NAME, Context.MODE_PRIVATE);
        String dayKey = new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date());
        String weekKey = new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date(weekStart));
        checkDeviceLimit(context, alertPrefs, "daily", dayKey,
                context.getString(R.string.period_daily), dailyBytes, prefs.getDailyLimitBytes());
        checkDeviceLimit(context, alertPrefs, "weekly", weekKey,
                context.getString(R.string.period_weekly), weeklyBytes, prefs.getWeeklyLimitBytes());
        long bundleStart = prefs.getBundleStartTime();
        long bundleDuration = prefs.getActiveBundleDuration();
        boolean bundleActive = bundleStart > 0L
                && !UsagePeriod.isBundleExpired(bundleStart, bundleDuration, endTime);
        Map<Integer, long[]> perUid = null;
        String bundleKey = Long.toString(bundleStart);
        if (bundleActive) {
            long bundleBytes = statsHelper.getTotalBytesForNetwork(
                    ConnectivityManager.TYPE_MOBILE, bundleStart, endTime);
            if (bundleBytes < 0) return Result.retry();
            checkDeviceLimit(context, alertPrefs, "bundle", bundleKey,
                    context.getString(R.string.period_bundle), bundleBytes, prefs.getActiveBundleAllowanceBytes());
            perUid = statsHelper.getPerUidUsage(ConnectivityManager.TYPE_MOBILE, bundleStart, endTime);
            if (perUid == null) return Result.retry();
        }

        if (!bundleActive) return Result.success();
        for (AppConfigEntity config : AppDatabase.getInstance(context).appConfigDao().getAllConfigsSync()) {
            long limit = config.getCustomLimitBytes();
            if (limit <= 0) continue;
            String[] packagesForUid = context.getPackageManager().getPackagesForUid(config.getUid());
            if (packagesForUid == null || packagesForUid.length != 1
                    || !config.getPackageName().equals(packagesForUid[0])) continue;
            long[] usage = perUid.get(config.getUid());
            long appBytes = usage == null ? 0L : usage[0] + usage[1];
            String key = "app_bundle_warning_" + config.getPackageName();
            if (appBytes < getWarningThreshold(limit)
                    || bundleKey.equals(alertPrefs.getString(key, ""))) continue;

            NotificationManager nm = context.getSystemService(NotificationManager.class);
            if (nm != null) {
                int notificationId = AppConstants.NOTIFICATION_ID_ALERT
                        + Math.abs(config.getPackageName().hashCode() % 100000);
                nm.notify(notificationId, NotificationHelper.createAlertNotification(
                        context,
                        context.getString(R.string.app_limit_alert_title),
                        context.getString(R.string.app_limit_alert_message,
                                config.getAppName())));
                alertPrefs.edit().putString(key, bundleKey).apply();
            }
        }

        return Result.success();
    }

    private void checkDeviceLimit(Context context, android.content.SharedPreferences alertPrefs,
                                  String ruleId, String periodKey, String periodLabel,
                                  long usedBytes, long limitBytes) {
        String preferenceKey = ruleId + "_warning_sent";
        if (limitBytes <= 0 || usedBytes < getWarningThreshold(limitBytes)
                || periodKey.equals(alertPrefs.getString(preferenceKey, ""))) return;
        NotificationManager manager = context.getSystemService(NotificationManager.class);
        if (manager == null) return;
        int notificationId = "daily".equals(ruleId) ? AppConstants.NOTIFICATION_ID_ALERT + 1
                : "weekly".equals(ruleId) ? AppConstants.NOTIFICATION_ID_ALERT + 2
                : AppConstants.NOTIFICATION_ID_ALERT + 3;
        manager.notify(notificationId,
                NotificationHelper.createAlertNotification(context,
                        context.getString(R.string.usage_limit_alert_title),
                        context.getString(R.string.usage_limit_alert_message, periodLabel,
                                DataFormatter.formatBytes(usedBytes))));
        alertPrefs.edit().putString(preferenceKey, periodKey).apply();
    }

    private long getWarningThreshold(long limitBytes) {
        long fifths = limitBytes / 5;
        long remainder = limitBytes % 5;
        return fifths * 4 + (remainder * 4 + 4) / 5;
    }
}
