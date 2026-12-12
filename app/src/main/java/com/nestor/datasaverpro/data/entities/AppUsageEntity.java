package com.nestor.datasaverpro.data.entities;

import androidx.annotation.NonNull;
import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.Index;
import androidx.room.PrimaryKey;

@Entity(
    tableName = "app_usage_records",
    indices = {
        @Index(value = {"package_name", "timestamp"}, name = "index_app_usage_package_time"),
        @Index(value = {"uid"}, name = "index_app_usage_uid")
    }
)
public class AppUsageEntity {

    @PrimaryKey(autoGenerate = true)
    private long id;

    @NonNull
    @ColumnInfo(name = "package_name")
    private String packageName;

    @ColumnInfo(name = "uid")
    private int uid;

    @ColumnInfo(name = "start_time")
    private long startTime;

    @ColumnInfo(name = "end_time")
    private long endTime;

    @ColumnInfo(name = "rx_bytes_mobile")
    private long rxBytesMobile;

    @ColumnInfo(name = "tx_bytes_mobile")
    private long txBytesMobile;

    @ColumnInfo(name = "rx_bytes_wifi")
    private long rxBytesWifi;

    @ColumnInfo(name = "tx_bytes_wifi")
    private long txBytesWifi;

    @ColumnInfo(name = "foreground_bytes")
    private long foregroundBytes;

    @ColumnInfo(name = "background_bytes")
    private long backgroundBytes;

    @ColumnInfo(name = "timestamp")
    private long timestamp;

    public AppUsageEntity(@NonNull String packageName, int uid, long startTime, long endTime,
                          long rxBytesMobile, long txBytesMobile, long rxBytesWifi, long txBytesWifi,
                          long foregroundBytes, long backgroundBytes, long timestamp) {
        this.packageName = packageName;
        this.uid = uid;
        this.startTime = startTime;
        this.endTime = endTime;
        this.rxBytesMobile = rxBytesMobile;
        this.txBytesMobile = txBytesMobile;
        this.rxBytesWifi = rxBytesWifi;
        this.txBytesWifi = txBytesWifi;
        this.foregroundBytes = foregroundBytes;
        this.backgroundBytes = backgroundBytes;
        this.timestamp = timestamp;
    }

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }

    @NonNull
    public String getPackageName() { return packageName; }
    public void setPackageName(@NonNull String packageName) { this.packageName = packageName; }

    public int getUid() { return uid; }
    public void setUid(int uid) { this.uid = uid; }

    public long getStartTime() { return startTime; }
    public void setStartTime(long startTime) { this.startTime = startTime; }

    public long getEndTime() { return endTime; }
    public void setEndTime(long endTime) { this.endTime = endTime; }

    public long getRxBytesMobile() { return rxBytesMobile; }
    public void setRxBytesMobile(long rxBytesMobile) { this.rxBytesMobile = rxBytesMobile; }

    public long getTxBytesMobile() { return txBytesMobile; }
    public void setTxBytesMobile(long txBytesMobile) { this.txBytesMobile = txBytesMobile; }

    public long getRxBytesWifi() { return rxBytesWifi; }
    public void setRxBytesWifi(long rxBytesWifi) { this.rxBytesWifi = rxBytesWifi; }

    public long getTxBytesWifi() { return txBytesWifi; }
    public void setTxBytesWifi(long txBytesWifi) { this.txBytesWifi = txBytesWifi; }

    public long getForegroundBytes() { return foregroundBytes; }
    public void setForegroundBytes(long foregroundBytes) { this.foregroundBytes = foregroundBytes; }

    public long getBackgroundBytes() { return backgroundBytes; }
    public void setBackgroundBytes(long backgroundBytes) { this.backgroundBytes = backgroundBytes; }

    public long getTimestamp() { return timestamp; }
    public void setTimestamp(long timestamp) { this.timestamp = timestamp; }
}
