package com.nestor.datasaverpro.domain.models;

import androidx.annotation.NonNull;

public class UsageStatsSummary {

    private final long mobileBytes;
    private final long wifiBytes;
    private final long bundleMobileBytes;
    private final long remainingQuotaBytes;
    private final long bundleAllowanceBytes;
    private final long rangeStartTime;
    private final long rangeEndTime;
    private final boolean bundleStarted;
    private final boolean bundleExpired;
    private final long estimatedSavingsBytes;
    private final boolean isVpnActive;
    @NonNull
    private final String activeProfileName;

    public UsageStatsSummary(long mobileBytes, long wifiBytes, long bundleMobileBytes,
                             long remainingQuotaBytes, long bundleAllowanceBytes,
                             long rangeStartTime, long rangeEndTime,
                             boolean bundleStarted, boolean bundleExpired,
                             long estimatedSavingsBytes, boolean isVpnActive, @NonNull String activeProfileName) {
        this.mobileBytes = mobileBytes;
        this.wifiBytes = wifiBytes;
        this.bundleMobileBytes = bundleMobileBytes;
        this.remainingQuotaBytes = remainingQuotaBytes;
        this.bundleAllowanceBytes = bundleAllowanceBytes;
        this.rangeStartTime = rangeStartTime;
        this.rangeEndTime = rangeEndTime;
        this.bundleStarted = bundleStarted;
        this.bundleExpired = bundleExpired;
        this.estimatedSavingsBytes = estimatedSavingsBytes;
        this.isVpnActive = isVpnActive;
        this.activeProfileName = activeProfileName;
    }

    public long getMobileBytes() { return mobileBytes; }
    public long getWifiBytes() { return wifiBytes; }
    public long getBundleMobileBytes() { return bundleMobileBytes; }
    public long getTotalBytes() { return mobileBytes < 0 || wifiBytes < 0 ? -1L : mobileBytes + wifiBytes; }
    public long getRemainingQuotaBytes() { return remainingQuotaBytes; }
    public long getBundleAllowanceBytes() { return bundleAllowanceBytes; }
    public long getRangeStartTime() { return rangeStartTime; }
    public long getRangeEndTime() { return rangeEndTime; }
    public boolean isBundleStarted() { return bundleStarted; }
    public boolean isBundleExpired() { return bundleExpired; }
    public long getEstimatedSavingsBytes() { return estimatedSavingsBytes; }
    public boolean isVpnActive() { return isVpnActive; }
    @NonNull
    public String getActiveProfileName() { return activeProfileName; }
}
