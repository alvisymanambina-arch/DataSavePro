package com.nestor.datasaverpro.data.entities;

import androidx.annotation.NonNull;
import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "daily_summaries")
public class DailySummaryEntity {

    @PrimaryKey
    @NonNull
    @ColumnInfo(name = "date_string")
    private String dateString; // Format: YYYY-MM-DD

    @ColumnInfo(name = "total_mobile_bytes")
    private long totalMobileBytes;

    @ColumnInfo(name = "total_wifi_bytes")
    private long totalWifiBytes;

    @ColumnInfo(name = "estimated_saved_bytes")
    private long estimatedSavedBytes;

    @NonNull
    @ColumnInfo(name = "active_profile_name")
    private String activeProfileName;

    public DailySummaryEntity(@NonNull String dateString, long totalMobileBytes, long totalWifiBytes,
                              long estimatedSavedBytes, @NonNull String activeProfileName) {
        this.dateString = dateString;
        this.totalMobileBytes = totalMobileBytes;
        this.totalWifiBytes = totalWifiBytes;
        this.estimatedSavedBytes = estimatedSavedBytes;
        this.activeProfileName = activeProfileName;
    }

    @NonNull
    public String getDateString() { return dateString; }
    public void setDateString(@NonNull String dateString) { this.dateString = dateString; }

    public long getTotalMobileBytes() { return totalMobileBytes; }
    public void setTotalMobileBytes(long totalMobileBytes) { this.totalMobileBytes = totalMobileBytes; }

    public long getTotalWifiBytes() { return totalWifiBytes; }
    public void setTotalWifiBytes(long totalWifiBytes) { this.totalWifiBytes = totalWifiBytes; }

    public long getEstimatedSavedBytes() { return estimatedSavedBytes; }
    public void setEstimatedSavedBytes(long estimatedSavedBytes) { this.estimatedSavedBytes = estimatedSavedBytes; }

    @NonNull
    public String getActiveProfileName() { return activeProfileName; }
    public void setActiveProfileName(@NonNull String activeProfileName) { this.activeProfileName = activeProfileName; }
}
