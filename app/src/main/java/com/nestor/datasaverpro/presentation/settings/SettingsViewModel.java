package com.nestor.datasaverpro.presentation.settings;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.lifecycle.AndroidViewModel;

import com.nestor.datasaverpro.core.utils.UsagePeriod;
import com.nestor.datasaverpro.data.preferences.PreferenceManager;

public class SettingsViewModel extends AndroidViewModel {

    private final PreferenceManager preferenceManager;

    public SettingsViewModel(@NonNull Application application) {
        super(application);
        this.preferenceManager = new PreferenceManager(application);
    }

    public double getMonthlyQuotaGb() {
        return preferenceManager.getMonthlyQuotaBytes() / (1024d * 1024d * 1024d);
    }

    public void setMonthlyQuotaGb(double gb) {
        preferenceManager.setMonthlyQuotaBytes((long) (gb * 1024d * 1024d * 1024d));
    }

    public int getBundleDurationPosition() {
        return UsagePeriod
                .getBundlePosition(preferenceManager.getBundleDuration());
    }

    public void saveBundleDurationPosition(int position) {
        preferenceManager.setBundleDuration(UsagePeriod
                .getBundleDurationForPosition(position));
    }

    public void startNewBundle() {
        preferenceManager.startNewBundle(System.currentTimeMillis());
    }

    public double getDailyLimitMb() {
        return preferenceManager.getDailyLimitBytes() / (1024d * 1024d);
    }

    public void setDailyLimitMb(double mb) {
        preferenceManager.setDailyLimitBytes((long) (mb * 1024d * 1024d));
    }

    public double getWeeklyLimitGb() {
        return preferenceManager.getWeeklyLimitBytes() / (1024d * 1024d * 1024d);
    }

    public void setWeeklyLimitGb(double gb) {
        preferenceManager.setWeeklyLimitBytes((long) (gb * 1024d * 1024d * 1024d));
    }

    public int getNightMode() {
        return preferenceManager.getNightMode();
    }

    public void setNightMode(int mode) {
        preferenceManager.setNightMode(mode);
        AppCompatDelegate.setDefaultNightMode(mode);
    }
}
