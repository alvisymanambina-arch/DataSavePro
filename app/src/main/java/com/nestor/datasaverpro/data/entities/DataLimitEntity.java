package com.nestor.datasaverpro.data.entities;

import androidx.annotation.NonNull;
import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "data_limits")
public class DataLimitEntity {

    @PrimaryKey(autoGenerate = true)
    private long id;

    @NonNull
    @ColumnInfo(name = "limit_type")
    private String limitType; // "DAILY", "WEEKLY", "MONTHLY"

    @ColumnInfo(name = "total_limit_bytes")
    private long totalLimitBytes;

    @ColumnInfo(name = "warning_threshold_percent")
    private int warningThresholdPercent;

    @ColumnInfo(name = "is_enabled")
    private boolean isEnabled;

    @ColumnInfo(name = "period_start_date")
    private long periodStartDate;

    @ColumnInfo(name = "period_end_date")
    private long periodEndDate;

    public DataLimitEntity(@NonNull String limitType, long totalLimitBytes, int warningThresholdPercent,
                           boolean isEnabled, long periodStartDate, long periodEndDate) {
        this.limitType = limitType;
        this.totalLimitBytes = totalLimitBytes;
        this.warningThresholdPercent = warningThresholdPercent;
        this.isEnabled = isEnabled;
        this.periodStartDate = periodStartDate;
        this.periodEndDate = periodEndDate;
    }

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }

    @NonNull
    public String getLimitType() { return limitType; }
    public void setLimitType(@NonNull String limitType) { this.limitType = limitType; }

    public long getTotalLimitBytes() { return totalLimitBytes; }
    public void setTotalLimitBytes(long totalLimitBytes) { this.totalLimitBytes = totalLimitBytes; }

    public int getWarningThresholdPercent() { return warningThresholdPercent; }
    public void setWarningThresholdPercent(int warningThresholdPercent) { this.warningThresholdPercent = warningThresholdPercent; }

    public boolean isEnabled() { return isEnabled; }
    public void setEnabled(boolean enabled) { isEnabled = enabled; }

    public long getPeriodStartDate() { return periodStartDate; }
    public void setPeriodStartDate(long periodStartDate) { this.periodStartDate = periodStartDate; }

    public long getPeriodEndDate() { return periodEndDate; }
    public void setPeriodEndDate(long periodEndDate) { this.periodEndDate = periodEndDate; }
}
