package com.nestor.datasaverpro.domain.models;

import androidx.annotation.NonNull;

public class DataLimit {

    @NonNull
    private final String limitType; // "DAILY", "WEEKLY", "MONTHLY"
    private final long totalLimitBytes;
    private final int warningThresholdPercent;
    private final boolean isEnabled;

    public DataLimit(@NonNull String limitType, long totalLimitBytes, int warningThresholdPercent, boolean isEnabled) {
        this.limitType = limitType;
        this.totalLimitBytes = totalLimitBytes;
        this.warningThresholdPercent = warningThresholdPercent;
        this.isEnabled = isEnabled;
    }

    @NonNull
    public String getLimitType() { return limitType; }
    public long getTotalLimitBytes() { return totalLimitBytes; }
    public int getWarningThresholdPercent() { return warningThresholdPercent; }
    public boolean isEnabled() { return isEnabled; }

    public long getWarningBytes() {
        return (totalLimitBytes * warningThresholdPercent) / 100;
    }
}
