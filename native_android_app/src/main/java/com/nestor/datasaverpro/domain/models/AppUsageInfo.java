package com.nestor.datasaverpro.domain.models;

import android.graphics.drawable.Drawable;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

public class AppUsageInfo {

    @NonNull
    private final String packageName;
    @NonNull
    private final String appName;
    private final int uid;
    @Nullable
    private final Drawable appIcon;

    private final long mobileRxBytes;
    private final long mobileTxBytes;
    private final long wifiRxBytes;
    private final long wifiTxBytes;
    private final long foregroundBytes;
    private final long backgroundBytes;

    private boolean isVpnBlocked;
    private boolean isMonitored;

    public AppUsageInfo(@NonNull String packageName, @NonNull String appName, int uid, @Nullable Drawable appIcon,
                        long mobileRxBytes, long mobileTxBytes, long wifiRxBytes, long wifiTxBytes,
                        long foregroundBytes, long backgroundBytes, boolean isVpnBlocked, boolean isMonitored) {
        this.packageName = packageName;
        this.appName = appName;
        this.uid = uid;
        this.appIcon = appIcon;
        this.mobileRxBytes = mobileRxBytes;
        this.mobileTxBytes = mobileTxBytes;
        this.wifiRxBytes = wifiRxBytes;
        this.wifiTxBytes = wifiTxBytes;
        this.foregroundBytes = foregroundBytes;
        this.backgroundBytes = backgroundBytes;
        this.isVpnBlocked = isVpnBlocked;
        this.isMonitored = isMonitored;
    }

    @NonNull
    public String getPackageName() { return packageName; }
    @NonNull
    public String getAppName() { return appName; }
    public int getUid() { return uid; }
    @Nullable
    public Drawable getAppIcon() { return appIcon; }

    public long getMobileRxBytes() { return mobileRxBytes; }
    public long getMobileTxBytes() { return mobileTxBytes; }
    public long getMobileTotalBytes() { return mobileRxBytes < 0 || mobileTxBytes < 0 ? -1L : mobileRxBytes + mobileTxBytes; }

    public long getWifiRxBytes() { return wifiRxBytes; }
    public long getWifiTxBytes() { return wifiTxBytes; }
    public long getWifiTotalBytes() { return wifiRxBytes < 0 || wifiTxBytes < 0 ? -1L : wifiRxBytes + wifiTxBytes; }

    public long getTotalBytes() {
        return getMobileTotalBytes() < 0 || getWifiTotalBytes() < 0
                ? -1L : getMobileTotalBytes() + getWifiTotalBytes();
    }

    public long getForegroundBytes() { return foregroundBytes; }
    public long getBackgroundBytes() { return backgroundBytes; }

    public boolean isVpnBlocked() { return isVpnBlocked; }
    public void setVpnBlocked(boolean vpnBlocked) { isVpnBlocked = vpnBlocked; }

    public boolean isMonitored() { return isMonitored; }
    public void setMonitored(boolean monitored) { isMonitored = monitored; }
}
