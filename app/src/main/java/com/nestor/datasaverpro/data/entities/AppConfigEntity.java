package com.nestor.datasaverpro.data.entities;

import androidx.annotation.NonNull;
import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.Index;
import androidx.room.PrimaryKey;

@Entity(
    tableName = "app_configs",
    indices = {
        @Index(value = {"uid"}, name = "index_app_configs_uid")
    }
)
public class AppConfigEntity {

    @PrimaryKey
    @NonNull
    @ColumnInfo(name = "package_name")
    private String packageName;

    @ColumnInfo(name = "uid")
    private int uid;

    @NonNull
    @ColumnInfo(name = "app_name")
    private String appName;

    @ColumnInfo(name = "is_monitored")
    private boolean isMonitored;

    @ColumnInfo(name = "is_vpn_blocked")
    private boolean isVpnBlocked;

    @ColumnInfo(name = "is_background_restricted")
    private boolean isBackgroundRestricted;

    @ColumnInfo(name = "custom_limit_bytes")
    private long customLimitBytes;

    @ColumnInfo(name = "updated_at")
    private long updatedAt;

    public AppConfigEntity(@NonNull String packageName, int uid, @NonNull String appName,
                           boolean isMonitored, boolean isVpnBlocked, boolean isBackgroundRestricted,
                           long customLimitBytes, long updatedAt) {
        this.packageName = packageName;
        this.uid = uid;
        this.appName = appName;
        this.isMonitored = isMonitored;
        this.isVpnBlocked = isVpnBlocked;
        this.isBackgroundRestricted = isBackgroundRestricted;
        this.customLimitBytes = customLimitBytes;
        this.updatedAt = updatedAt;
    }

    @NonNull
    public String getPackageName() { return packageName; }
    public void setPackageName(@NonNull String packageName) { this.packageName = packageName; }

    public int getUid() { return uid; }
    public void setUid(int uid) { this.uid = uid; }

    @NonNull
    public String getAppName() { return appName; }
    public void setAppName(@NonNull String appName) { this.appName = appName; }

    public boolean isMonitored() { return isMonitored; }
    public void setMonitored(boolean monitored) { isMonitored = monitored; }

    public boolean isVpnBlocked() { return isVpnBlocked; }
    public void setVpnBlocked(boolean vpnBlocked) { isVpnBlocked = vpnBlocked; }

    public boolean isBackgroundRestricted() { return isBackgroundRestricted; }
    public void setBackgroundRestricted(boolean backgroundRestricted) { isBackgroundRestricted = backgroundRestricted; }

    public long getCustomLimitBytes() { return customLimitBytes; }
    public void setCustomLimitBytes(long customLimitBytes) { this.customLimitBytes = customLimitBytes; }

    public long getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(long updatedAt) { this.updatedAt = updatedAt; }
}
