package com.nestor.datasaverpro.data.repository;

import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.graphics.drawable.Drawable;
import android.net.ConnectivityManager;
import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.nestor.datasaverpro.core.network.NetworkStatsHelper;
import com.nestor.datasaverpro.core.permissions.PermissionManager;
import com.nestor.datasaverpro.core.utils.AppUtils;
import com.nestor.datasaverpro.core.utils.UsagePeriod;
import com.nestor.datasaverpro.data.database.AppDatabase;
import com.nestor.datasaverpro.data.entities.AppConfigEntity;
import com.nestor.datasaverpro.data.preferences.PreferenceManager;
import com.nestor.datasaverpro.domain.models.AppUsageInfo;
import com.nestor.datasaverpro.domain.models.UsageStatsSummary;
import com.nestor.datasaverpro.domain.repository.UsageRepository;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class UsageRepositoryImpl implements UsageRepository {

    private final Context context;
    private final NetworkStatsHelper statsHelper;
    private final AppDatabase database;
    private final PreferenceManager preferenceManager;
    private final ExecutorService executor;

    public UsageRepositoryImpl(@NonNull Context context) {
        this.context = context.getApplicationContext();
        this.statsHelper = new NetworkStatsHelper(this.context);
        this.database = AppDatabase.getInstance(this.context);
        this.preferenceManager = new PreferenceManager(this.context);
        this.executor = Executors.newSingleThreadExecutor();
    }

    @Override
    public LiveData<UsageStatsSummary> getDashboardSummary(int period) {
        MutableLiveData<UsageStatsSummary> summaryLiveData = new MutableLiveData<>();
        executor.execute(() -> {
            long now = System.currentTimeMillis();
            long bundleStart = preferenceManager.getBundleStartTime();
            long bundleDuration = preferenceManager.getActiveBundleDuration();
            long startTime = UsagePeriod.getStart(period, now, bundleStart);
            long endTime = UsagePeriod.getEnd(period, now, bundleStart, bundleDuration);
            boolean hasUsageAccess = PermissionManager.hasUsageAccessPermission(context);
            boolean validRange = startTime > 0L && endTime >= startTime;
            long mobileBytes = hasUsageAccess && validRange
                    ? statsHelper.getTotalBytesForNetwork(ConnectivityManager.TYPE_MOBILE, startTime, endTime) : -1L;
            long wifiBytes = hasUsageAccess && validRange
                    ? statsHelper.getTotalBytesForNetwork(ConnectivityManager.TYPE_WIFI, startTime, endTime) : -1L;

            long bundleAllowance = preferenceManager.getActiveBundleAllowanceBytes();
            boolean bundleStarted = bundleStart > 0L;
            boolean bundleExpired = UsagePeriod.isBundleExpired(bundleStart, bundleDuration, now);
            long bundleEnd = bundleStarted
                    ? Math.min(now, UsagePeriod.getEnd(UsagePeriod.CURRENT_BUNDLE, now, bundleStart, bundleDuration))
                    : -1L;
            long bundleMobileBytes = hasUsageAccess && bundleStarted && bundleEnd >= bundleStart
                    ? statsHelper.getTotalBytesForNetwork(ConnectivityManager.TYPE_MOBILE, bundleStart, bundleEnd)
                    : -1L;
            long remainingQuota = bundleMobileBytes >= 0
                    ? Math.max(0, bundleAllowance - bundleMobileBytes) : -1L;
            boolean isVpnActive = preferenceManager.isVpnEnabled();
            String profile = preferenceManager.getActiveProfile();

            UsageStatsSummary summary = new UsageStatsSummary(
                    mobileBytes,
                    wifiBytes,
                    bundleMobileBytes,
                    remainingQuota,
                    bundleAllowance,
                    startTime,
                    endTime,
                    bundleStarted,
                    bundleExpired,
                    -1L, // No measured savings estimate is available.
                    isVpnActive,
                    profile
            );
            summaryLiveData.postValue(summary);
        });
        return summaryLiveData;
    }

    @Override
    public LiveData<List<AppUsageInfo>> getAppUsageList(long startTime, long endTime) {
        MutableLiveData<List<AppUsageInfo>> listLiveData = new MutableLiveData<>();
        executor.execute(() -> {
            List<AppUsageInfo> result = getAppUsageListSync(startTime, endTime);
            listLiveData.postValue(result);
        });
        return listLiveData;
    }

    @Override
    public List<AppUsageInfo> getAppUsageListSync(long startTime, long endTime) {
        PackageManager pm = context.getPackageManager();
        List<ApplicationInfo> installedApps = pm.getInstalledApplications(PackageManager.GET_META_DATA);

        boolean hasUsageAccess = PermissionManager.hasUsageAccessPermission(context);
        Map<Integer, long[]> mobileMap = hasUsageAccess
                ? statsHelper.getPerUidUsage(ConnectivityManager.TYPE_MOBILE, startTime, endTime) : null;
        Map<Integer, long[]> wifiMap = hasUsageAccess
                ? statsHelper.getPerUidUsage(ConnectivityManager.TYPE_WIFI, startTime, endTime) : null;
        boolean hasMeasurements = mobileMap != null && wifiMap != null;
        if (mobileMap == null) mobileMap = Collections.emptyMap();
        if (wifiMap == null) wifiMap = Collections.emptyMap();

        Map<String, AppConfigEntity> configMap = new HashMap<>();
        List<AppConfigEntity> dbConfigs = database.appConfigDao().getAllConfigsSync();
        for (AppConfigEntity c : dbConfigs) {
            configMap.put(c.getPackageName(), c);
        }

        List<AppUsageInfo> result = new ArrayList<>();

        for (ApplicationInfo appInfo : installedApps) {
            String pkgName = appInfo.packageName;
            int uid = appInfo.uid;
            String[] packagesForUid = pm.getPackagesForUid(uid);
            boolean sharedUid = packagesForUid != null && packagesForUid.length > 1;

            long[] mobile = mobileMap.getOrDefault(uid, new long[2]);
            long[] wifi = wifiMap.getOrDefault(uid, new long[2]);

            long mobileRx = hasMeasurements && !sharedUid ? mobile[0] : -1L;
            long mobileTx = hasMeasurements && !sharedUid ? mobile[1] : -1L;
            long wifiRx = hasMeasurements && !sharedUid ? wifi[0] : -1L;
            long wifiTx = hasMeasurements && !sharedUid ? wifi[1] : -1L;

            // NetworkStatsManager does not make STATE_DEFAULT synonymous with
            // background traffic. These values are intentionally unavailable.
            long foreground = -1L;
            long background = -1L;

            AppConfigEntity config = configMap.get(pkgName);
            boolean isBlocked = (config != null) && config.isVpnBlocked();
            boolean isMonitored = (config == null) || config.isMonitored();

            String appLabel = AppUtils.getAppName(context, pkgName);
            Drawable appIcon = AppUtils.getAppIcon(context, pkgName);

            AppUsageInfo info = new AppUsageInfo(
                    pkgName,
                    appLabel,
                    uid,
                    appIcon,
                    mobileRx,
                    mobileTx,
                    wifiRx,
                    wifiTx,
                    foreground,
                    background,
                    isBlocked,
                    isMonitored
            );
            result.add(info);
        }

        // Sort by measured mobile + Wi-Fi bytes; unknown totals remain last.
        Collections.sort(result, (a, b) -> Long.compare(b.getTotalBytes(), a.getTotalBytes()));
        return result;
    }

    @Override
    public void refreshTelemetryCache() {
        // Triggers cache updates
    }
}
