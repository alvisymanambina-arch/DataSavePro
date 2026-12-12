package com.nestor.datasaverpro.data.preferences;

import android.content.Context;
import android.content.SharedPreferences;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatDelegate;

import com.nestor.datasaverpro.core.constants.AppConstants;
import com.nestor.datasaverpro.core.constants.ProfileConstants;
import com.nestor.datasaverpro.core.utils.UsagePeriod;

public class PreferenceManager {

    private final SharedPreferences prefs;

    public PreferenceManager(@NonNull Context context) {
        this.prefs = context.getSharedPreferences(AppConstants.PREF_NAME, Context.MODE_PRIVATE);
    }

    public String getActiveProfile() {
        return prefs.getString(AppConstants.PREF_KEY_ACTIVE_PROFILE, ProfileConstants.PROFILE_NORMAL);
    }

    public void setActiveProfile(@NonNull String profile) {
        prefs.edit().putString(AppConstants.PREF_KEY_ACTIVE_PROFILE, profile).apply();
    }

    public boolean isVpnEnabled() {
        return prefs.getBoolean(AppConstants.PREF_KEY_VPN_ENABLED, false);
    }

    public void setVpnEnabled(boolean enabled) {
        prefs.edit().putBoolean(AppConstants.PREF_KEY_VPN_ENABLED, enabled).apply();
    }

    public long getMonthlyQuotaBytes() {
        return prefs.getLong(AppConstants.PREF_KEY_MONTHLY_QUOTA_BYTES, AppConstants.DEFAULT_MONTHLY_QUOTA_BYTES);
    }

    public void setMonthlyQuotaBytes(long quotaBytes) {
        prefs.edit().putLong(AppConstants.PREF_KEY_MONTHLY_QUOTA_BYTES, quotaBytes).apply();
    }

    public long getBundleStartTime() {
        return prefs.getLong(AppConstants.PREF_KEY_BUNDLE_START_TIME, 0L);
    }

    public void startNewBundle(long startedAt) {
        prefs.edit().putLong(AppConstants.PREF_KEY_BUNDLE_START_TIME, startedAt)
                .putLong(AppConstants.PREF_KEY_ACTIVE_BUNDLE_DURATION, getBundleDuration())
                .putLong(AppConstants.PREF_KEY_ACTIVE_BUNDLE_ALLOWANCE_BYTES, getMonthlyQuotaBytes()).apply();
    }

    public long getBundleDuration() {
        return prefs.getLong(AppConstants.PREF_KEY_BUNDLE_DURATION, UsagePeriod.THIRTY_DAYS_MS);
    }

    public void setBundleDuration(long durationMillis) {
        prefs.edit().putLong(AppConstants.PREF_KEY_BUNDLE_DURATION, durationMillis).apply();
    }

    public long getActiveBundleDuration() {
        return prefs.getLong(AppConstants.PREF_KEY_ACTIVE_BUNDLE_DURATION, getBundleDuration());
    }

    public long getActiveBundleAllowanceBytes() {
        return prefs.getLong(AppConstants.PREF_KEY_ACTIVE_BUNDLE_ALLOWANCE_BYTES, getMonthlyQuotaBytes());
    }

    public int getUsagePeriod() {
        return prefs.getInt(AppConstants.PREF_KEY_USAGE_PERIOD, UsagePeriod.LAST_12_HOURS);
    }

    public void setUsagePeriod(int period) {
        prefs.edit().putInt(AppConstants.PREF_KEY_USAGE_PERIOD, period).apply();
    }

    public long getDailyLimitBytes() {
        return prefs.getLong(AppConstants.PREF_KEY_DAILY_LIMIT_BYTES, AppConstants.DEFAULT_DAILY_LIMIT_BYTES);
    }

    public void setDailyLimitBytes(long limitBytes) {
        prefs.edit().putLong(AppConstants.PREF_KEY_DAILY_LIMIT_BYTES, limitBytes).apply();
    }

    public long getWeeklyLimitBytes() {
        return prefs.getLong(AppConstants.PREF_KEY_WEEKLY_LIMIT_BYTES, 0L);
    }

    public void setWeeklyLimitBytes(long limitBytes) {
        prefs.edit().putLong(AppConstants.PREF_KEY_WEEKLY_LIMIT_BYTES, limitBytes).apply();
    }

    public boolean isDisclosureAccepted() {
        return prefs.getBoolean(AppConstants.PREF_KEY_DISCLOSURE_ACCEPTED, false);
    }

    public void setDisclosureAccepted(boolean accepted) {
        prefs.edit().putBoolean(AppConstants.PREF_KEY_DISCLOSURE_ACCEPTED, accepted).apply();
    }

    public int getNightMode() {
        return prefs.getInt(AppConstants.PREF_KEY_NIGHT_MODE, AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM);
    }

    public void setNightMode(int mode) {
        prefs.edit().putInt(AppConstants.PREF_KEY_NIGHT_MODE, mode).apply();
    }
}
