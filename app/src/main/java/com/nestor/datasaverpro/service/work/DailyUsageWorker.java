package com.nestor.datasaverpro.service.work;

import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.net.ConnectivityManager;
import androidx.annotation.NonNull;
import androidx.work.Worker;
import androidx.work.WorkerParameters;
import com.nestor.datasaverpro.core.network.NetworkStatsHelper;
import com.nestor.datasaverpro.core.permissions.PermissionManager;
import com.nestor.datasaverpro.core.utils.DateTimeUtils;
import com.nestor.datasaverpro.data.database.AppDatabase;
import com.nestor.datasaverpro.data.entities.DailySummaryEntity;
import com.nestor.datasaverpro.data.entities.AppConfigEntity;
import com.nestor.datasaverpro.data.entities.AppUsageEntity;
import com.nestor.datasaverpro.data.preferences.PreferenceManager;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.HashMap;

public class DailyUsageWorker extends Worker {

    public DailyUsageWorker(@NonNull Context context, @NonNull WorkerParameters params) {
        super(context, params);
    }

    @NonNull
    @Override
    public Result doWork() {
        Context context = getApplicationContext();
        if (!PermissionManager.hasUsageAccessPermission(context)) return Result.success();
        NetworkStatsHelper statsHelper = new NetworkStatsHelper(context);
        AppDatabase db = AppDatabase.getInstance(context);
        PreferenceManager prefs = new PreferenceManager(context);

        long startTime = DateTimeUtils.getStartOfDayTimestamp();
        long endTime = System.currentTimeMillis();

        long mobileBytes = statsHelper.getTotalBytesForNetwork(ConnectivityManager.TYPE_MOBILE, startTime, endTime);
        long wifiBytes = statsHelper.getTotalBytesForNetwork(ConnectivityManager.TYPE_WIFI, startTime, endTime);
        if (mobileBytes < 0 || wifiBytes < 0) return Result.retry();

        Map<Integer, long[]> mobileByUid = statsHelper.getPerUidUsage(
                ConnectivityManager.TYPE_MOBILE, startTime, endTime);
        Map<Integer, long[]> wifiByUid = statsHelper.getPerUidUsage(
                ConnectivityManager.TYPE_WIFI, startTime, endTime);
        if (mobileByUid == null || wifiByUid == null) return Result.retry();

        PackageManager packageManager = context.getPackageManager();
        List<ApplicationInfo> applications = packageManager.getInstalledApplications(PackageManager.GET_META_DATA);
        Map<String, AppConfigEntity> configs = new HashMap<>();
        for (AppConfigEntity config : db.appConfigDao().getAllConfigsSync()) {
            configs.put(config.getPackageName(), config);
        }
        List<AppUsageEntity> appRecords = new ArrayList<>();
        List<String> monitoredPackages = new ArrayList<>();
        long collectedAt = System.currentTimeMillis();
        for (ApplicationInfo app : applications) {
            AppConfigEntity config = configs.get(app.packageName);
            if (config != null && !config.isMonitored()) continue;
            // NetworkStats is UID-based. Shared UIDs cannot be split reliably
            // between packages, so omit them from per-app history.
            String[] packagesForUid = packageManager.getPackagesForUid(app.uid);
            if (packagesForUid != null && packagesForUid.length > 1) continue;
            long[] mobile = mobileByUid.getOrDefault(app.uid, new long[2]);
            long[] wifi = wifiByUid.getOrDefault(app.uid, new long[2]);
            monitoredPackages.add(app.packageName);
            appRecords.add(new AppUsageEntity(app.packageName, app.uid, startTime, endTime,
                    mobile[0], mobile[1], wifi[0], wifi[1], -1L, -1L, collectedAt));
        }
        String todayString = DateTimeUtils.getTodayDateString();
        String activeProfile = prefs.getActiveProfile();

        if (!monitoredPackages.isEmpty()) {
            db.runInTransaction(() -> {
                db.appUsageDao().deleteRecordsBetweenForPackages(startTime, endTime, monitoredPackages);
                db.appUsageDao().insertAll(appRecords);
            });
        }

        DailySummaryEntity summary = new DailySummaryEntity(
                todayString,
                mobileBytes,
                wifiBytes,
                -1L, // Savings are not inferred from usage totals.
                activeProfile
        );
        db.dailySummaryDao().insertOrUpdate(summary);

        // Prune records older than 60 days
        long cutoffTime = System.currentTimeMillis() - (60L * 24 * 3600 * 1000);
        db.appUsageDao().deleteRecordsBefore(cutoffTime);

        return Result.success();
    }
}
