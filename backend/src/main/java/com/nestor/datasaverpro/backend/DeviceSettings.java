package com.nestor.datasaverpro.backend;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "device_settings")
public class DeviceSettings {
    @Id
    @Column(length = 36)
    private String deviceId;

    @Column(nullable = false, length = 32)
    private String profile = "NORMAL";

    @Column(nullable = false)
    private long allowanceBytes = 5L * 1024 * 1024 * 1024;

    @Column(nullable = false)
    private long bundleDurationMillis = 30L * 24 * 60 * 60 * 1000;

    @Column(nullable = false)
    private long bundleStartTimeMillis;

    @Column(nullable = false)
    private long dailyLimitBytes = 500L * 1024 * 1024;

    @Column(nullable = false)
    private long weeklyLimitBytes = 3L * 1024 * 1024 * 1024;

    @Column(nullable = false, length = 8)
    private String language = "mg";

    protected DeviceSettings() {}

    public DeviceSettings(String deviceId) {
        this.deviceId = deviceId;
    }

    public String getDeviceId() { return deviceId; }
    public String getProfile() { return profile; }
    public void setProfile(String profile) { this.profile = profile; }
    public long getAllowanceBytes() { return allowanceBytes; }
    public void setAllowanceBytes(long allowanceBytes) { this.allowanceBytes = allowanceBytes; }
    public long getBundleDurationMillis() { return bundleDurationMillis; }
    public void setBundleDurationMillis(long bundleDurationMillis) { this.bundleDurationMillis = bundleDurationMillis; }
    public long getBundleStartTimeMillis() { return bundleStartTimeMillis; }
    public void setBundleStartTimeMillis(long bundleStartTimeMillis) { this.bundleStartTimeMillis = bundleStartTimeMillis; }
    public long getDailyLimitBytes() { return dailyLimitBytes; }
    public void setDailyLimitBytes(long dailyLimitBytes) { this.dailyLimitBytes = dailyLimitBytes; }
    public long getWeeklyLimitBytes() { return weeklyLimitBytes; }
    public void setWeeklyLimitBytes(long weeklyLimitBytes) { this.weeklyLimitBytes = weeklyLimitBytes; }
    public String getLanguage() { return language; }
    public void setLanguage(String language) { this.language = language; }
}
