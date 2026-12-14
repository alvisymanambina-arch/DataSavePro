package com.nestor.datasaverpro;

import android.app.AppOpsManager;
import android.app.usage.NetworkStats;
import android.app.usage.NetworkStatsManager;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.net.ConnectivityManager;
import android.os.Process;
import android.os.RemoteException;
import android.provider.Settings;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class DeviceBridge {
    private static final String PREFERENCES = "datasaver_device_settings";
    private static final String BLOCKED_PACKAGES = "blocked_packages";
    private static final String MONITORED_PACKAGES = "monitored_packages";
    private static final String PROFILE = "profile";
    private static final String FIREWALL_ERROR = "firewall_error";
    private static final String FIREWALL_NETWORK_MODE = "firewall_network_mode";
    private static final String ALLOWANCE_BYTES = "allowance_bytes";
    private static final String BUNDLE_DURATION_MILLIS = "bundle_duration_millis";
    private static final String BUNDLE_START_TIME_MILLIS = "bundle_start_time_millis";
    private static final String DAILY_LIMIT_BYTES = "daily_limit_bytes";
    private static final String WEEKLY_LIMIT_BYTES = "weekly_limit_bytes";
    private static final String LANGUAGE = "language";
    private final Context context;

    public DeviceBridge(Context context) {
        this.context = context.getApplicationContext();
    }

    public boolean hasUsageAccess() {
        AppOpsManager appOps = (AppOpsManager) context.getSystemService(Context.APP_OPS_SERVICE);
        if (appOps == null) return false;
        return appOps.checkOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.getPackageName()
        ) == AppOpsManager.MODE_ALLOWED;
    }

    public String getDataSaverStatus() {
        if (android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.N) {
            return "unsupported";
        }
        ConnectivityManager manager = (ConnectivityManager)
                context.getSystemService(Context.CONNECTIVITY_SERVICE);
        if (manager == null) return "unknown";
        switch (manager.getRestrictBackgroundStatus()) {
            case ConnectivityManager.RESTRICT_BACKGROUND_STATUS_ENABLED:
                return "restricted";
            case ConnectivityManager.RESTRICT_BACKGROUND_STATUS_WHITELISTED:
                return "allowlisted";
            case ConnectivityManager.RESTRICT_BACKGROUND_STATUS_DISABLED:
                return "disabled";
            default:
                return "unknown";
        }
    }

    public void openUsageAccessSettings() {
        Intent intent = new Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        context.startActivity(intent);
    }

    public List<Map<String, Object>> getInstalledApps(long startMillis, long endMillis) {
        PackageManager packageManager = context.getPackageManager();
        Set<String> blocked = getStoredPackages(BLOCKED_PACKAGES);
        Set<String> monitored = getStoredPackages(MONITORED_PACKAGES);
        Map<Integer, long[]> usageByUid = getUsageByUid(startMillis, endMillis);
        List<ApplicationInfo> installed = packageManager.getInstalledApplications(
                PackageManager.GET_META_DATA
        );
        List<Map<String, Object>> apps = new ArrayList<>();

        for (ApplicationInfo info : installed) {
            if (info.packageName.equals(context.getPackageName())
                    || packageManager.getLaunchIntentForPackage(info.packageName) == null) {
                continue;
            }
            long[] usage = usageByUid.getOrDefault(info.uid, new long[]{0L, 0L});
            Map<String, Object> app = new HashMap<>();
            app.put("packageName", info.packageName);
            app.put("name", packageManager.getApplicationLabel(info).toString());
            app.put("mobileBytes", usage[0]);
            app.put("wifiBytes", usage[1]);
            app.put("blocked", blocked.contains(info.packageName));
            app.put("monitored", monitored.contains(info.packageName));
            app.put("systemApp", (info.flags & ApplicationInfo.FLAG_SYSTEM) != 0);
            apps.add(app);
        }
        Collections.sort(apps, (left, right) ->
                String.valueOf(left.get("name")).compareToIgnoreCase(
                        String.valueOf(right.get("name"))
                ));
        return apps;
    }

    public Map<String, Object> getUsageSnapshot(long startMillis, long endMillis) {
        Map<String, Object> result = new HashMap<>();
        boolean hasAccess = hasUsageAccess();
        result.put("usageAccess", hasAccess);
        result.put("startTimeMillis", startMillis);
        result.put("endTimeMillis", endMillis);
        if (!hasAccess) {
            result.put("mobileBytes", -1L);
            result.put("wifiBytes", -1L);
            return result;
        }

        NetworkStatsManager manager = (NetworkStatsManager) context.getSystemService(
                Context.NETWORK_STATS_SERVICE
        );
        if (manager == null) throw new IllegalStateException("Network stats are unavailable");
        result.put("mobileBytes", getDeviceBytes(manager, ConnectivityManager.TYPE_MOBILE,
                startMillis, endMillis));
        result.put("wifiBytes", getDeviceBytes(manager, ConnectivityManager.TYPE_WIFI,
                startMillis, endMillis));
        return result;
    }

    public void setAppRule(String packageName, String rule, boolean enabled) {
        if (!isInstalled(packageName)) {
            throw new IllegalArgumentException("Application is no longer installed");
        }
        String key = "blocked".equals(rule) ? BLOCKED_PACKAGES : MONITORED_PACKAGES;
        Set<String> packages = getStoredPackages(key);
        if (enabled) packages.add(packageName); else packages.remove(packageName);
        context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
                .edit().putStringSet(key, packages).apply();
        if ("blocked".equals(rule) && isFirewallEnabled()) {
            Intent refresh = new Intent(context, DataSaverFirewallService.class)
                    .setAction(DataSaverFirewallService.ACTION_REFRESH);
            context.startService(refresh);
        }
    }

    public void setProfile(String profile) {
        if (!"NORMAL".equals(profile) && !"DATA_SAVING".equals(profile)
                && !"EXTREME_SAVING".equals(profile) && !"CUSTOM".equals(profile)) {
            throw new IllegalArgumentException("Unknown optimization profile");
        }
        context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
                .edit().putString(PROFILE, profile).apply();
        if (isFirewallEnabled()) {
            context.startService(new Intent(context, DataSaverFirewallService.class)
                    .setAction(DataSaverFirewallService.ACTION_REFRESH));
        }
    }

    public String getProfile() {
        return context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
                .getString(PROFILE, "NORMAL");
    }

    public Map<String, Object> getDeviceSettings() {
        android.content.SharedPreferences preferences =
                context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE);
        Map<String, Object> settings = new HashMap<>();
        settings.put("profile", getProfile());
        settings.put("allowanceBytes", preferences.getLong(
                ALLOWANCE_BYTES, 5L * 1024 * 1024 * 1024));
        settings.put("bundleDurationMillis", preferences.getLong(
                BUNDLE_DURATION_MILLIS, 30L * 24 * 60 * 60 * 1000));
        settings.put("bundleStartTimeMillis", preferences.getLong(
                BUNDLE_START_TIME_MILLIS, 0));
        settings.put("dailyLimitBytes", preferences.getLong(
                DAILY_LIMIT_BYTES, 500L * 1024 * 1024));
        settings.put("weeklyLimitBytes", preferences.getLong(
                WEEKLY_LIMIT_BYTES, 3L * 1024 * 1024 * 1024));
        settings.put("language", preferences.getString(LANGUAGE, "mg"));
        return settings;
    }

    public void saveDeviceSettings(
            String profile,
            long allowanceBytes,
            long bundleDurationMillis,
            long bundleStartTimeMillis,
            long dailyLimitBytes,
            long weeklyLimitBytes,
            String language
    ) {
        if (!"NORMAL".equals(profile) && !"DATA_SAVING".equals(profile)
                && !"EXTREME_SAVING".equals(profile) && !"CUSTOM".equals(profile)) {
            throw new IllegalArgumentException("Unknown optimization profile");
        }
        if (allowanceBytes <= 0 || bundleDurationMillis <= 0 || bundleStartTimeMillis < 0
                || dailyLimitBytes < 0 || weeklyLimitBytes < 0) {
            throw new IllegalArgumentException("Invalid device settings");
        }
        if (!"mg".equals(language) && !"fr".equals(language) && !"en".equals(language)) {
            throw new IllegalArgumentException("Unsupported language");
        }
        context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE).edit()
                .putString(PROFILE, profile)
                .putLong(ALLOWANCE_BYTES, allowanceBytes)
                .putLong(BUNDLE_DURATION_MILLIS, bundleDurationMillis)
                .putLong(BUNDLE_START_TIME_MILLIS, bundleStartTimeMillis)
                .putLong(DAILY_LIMIT_BYTES, dailyLimitBytes)
                .putLong(WEEKLY_LIMIT_BYTES, weeklyLimitBytes)
                .putString(LANGUAGE, language)
                .apply();
        if (isFirewallEnabled()) {
            context.startService(new Intent(context, DataSaverFirewallService.class)
                    .setAction(DataSaverFirewallService.ACTION_REFRESH));
        }
    }

    public boolean isFirewallEnabled() {
        return context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
                .getBoolean("firewall_enabled", false);
    }

    public void setFirewallEnabled(boolean enabled) {
        context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
                .edit()
                .putBoolean("firewall_enabled", enabled)
                .apply();
    }

    public String getFirewallError() {
        return context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
                .getString(FIREWALL_ERROR, null);
    }

    public String getFirewallNetworkMode() {
        return context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
                .getString(FIREWALL_NETWORK_MODE, "off");
    }

    public void setFirewallNetworkMode(String mode) {
        context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
                .edit().putString(FIREWALL_NETWORK_MODE, mode).apply();
    }

    public void setFirewallError(String error) {
        context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
                .edit().putString(FIREWALL_ERROR, error).apply();
    }

    public Set<String> getBlockedPackagesForFirewall() {
        String profile = getProfile();
        Set<String> blocked = new HashSet<>();
        if ("NORMAL".equals(profile)) return blocked;
        if ("EXTREME_SAVING".equals(profile)) {
            PackageManager packageManager = context.getPackageManager();
            for (ApplicationInfo info :
                    packageManager.getInstalledApplications(PackageManager.GET_META_DATA)) {
                if (!info.packageName.equals(context.getPackageName())
                        && (info.flags & ApplicationInfo.FLAG_SYSTEM) == 0
                        && packageManager.getLaunchIntentForPackage(info.packageName) != null) {
                    blocked.add(info.packageName);
                }
            }
            return blocked;
        }
        blocked.addAll(getStoredPackages(BLOCKED_PACKAGES));
        blocked.remove(context.getPackageName());
        return blocked;
    }

    private boolean isInstalled(String packageName) {
        try {
            context.getPackageManager().getApplicationInfo(packageName, 0);
            return true;
        } catch (PackageManager.NameNotFoundException exception) {
            return false;
        }
    }

    private Set<String> getStoredPackages(String key) {
        Set<String> stored = context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
                .getStringSet(key, Collections.emptySet());
        return new HashSet<>(stored);
    }

    private Map<Integer, long[]> getUsageByUid(long startMillis, long endMillis) {
        Map<Integer, long[]> result = new HashMap<>();
        if (!hasUsageAccess()) return result;
        NetworkStatsManager manager = (NetworkStatsManager) context.getSystemService(
                Context.NETWORK_STATS_SERVICE
        );
        if (manager == null) return result;
        addUsage(manager, ConnectivityManager.TYPE_MOBILE, startMillis, endMillis, result, 0);
        addUsage(manager, ConnectivityManager.TYPE_WIFI, startMillis, endMillis, result, 1);
        return result;
    }

    private static void addUsage(
            NetworkStatsManager manager,
            int networkType,
            long startMillis,
            long endMillis,
            Map<Integer, long[]> usageByUid,
            int column
    ) {
        NetworkStats stats = null;
        try {
            stats = manager.querySummary(networkType, null, startMillis, endMillis);
            NetworkStats.Bucket bucket = new NetworkStats.Bucket();
            while (stats.hasNextBucket()) {
                stats.getNextBucket(bucket);
                long[] totals = usageByUid.computeIfAbsent(bucket.getUid(),
                        ignored -> new long[]{0L, 0L});
                totals[column] += bucket.getRxBytes() + bucket.getTxBytes();
            }
        } catch (RemoteException exception) {
            throw new IllegalStateException("Could not query app network usage", exception);
        } finally {
            if (stats != null) stats.close();
        }
    }

    private static long getDeviceBytes(
            NetworkStatsManager manager,
            int networkType,
            long startMillis,
            long endMillis
    ) {
        try {
            NetworkStats.Bucket bucket = manager.querySummaryForDevice(
                    networkType, null, startMillis, endMillis
            );
            return bucket == null ? 0L : bucket.getRxBytes() + bucket.getTxBytes();
        } catch (RemoteException exception) {
            throw new IllegalStateException("Could not query device network usage", exception);
        }
    }
}
