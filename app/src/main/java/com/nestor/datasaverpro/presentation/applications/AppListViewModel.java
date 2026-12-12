package com.nestor.datasaverpro.presentation.applications;

import android.app.Application;
import android.content.Intent;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.Observer;
import androidx.core.content.ContextCompat;

import com.nestor.datasaverpro.R;
import com.nestor.datasaverpro.core.constants.AppConstants;
import com.nestor.datasaverpro.core.utils.UsagePeriod;
import com.nestor.datasaverpro.data.preferences.PreferenceManager;
import com.nestor.datasaverpro.data.repository.AppConfigRepositoryImpl;
import com.nestor.datasaverpro.data.repository.UsageRepositoryImpl;
import com.nestor.datasaverpro.domain.models.AppUsageInfo;
import com.nestor.datasaverpro.data.entities.AppConfigEntity;
import com.nestor.datasaverpro.domain.repository.AppConfigRepository;
import com.nestor.datasaverpro.domain.repository.UsageRepository;
import com.nestor.datasaverpro.domain.usecases.ToggleAppVpnRuleUseCase;
import com.nestor.datasaverpro.service.vpn.DataSaverVpnService;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

public class AppListViewModel extends AndroidViewModel {

    private final UsageRepository usageRepository;
    private final AppConfigRepository configRepository;
    private final ToggleAppVpnRuleUseCase toggleAppVpnRule;

    private final MutableLiveData<List<AppUsageInfo>> appListLiveData = new MutableLiveData<>();
    private List<AppUsageInfo> fullAppList = new ArrayList<>();
    private String searchQuery = "";
    private int appFilter = R.id.chip_filter_all;
    private boolean sortByName;
    private LiveData<List<AppUsageInfo>> currentSource;
    private Observer<List<AppUsageInfo>> currentObserver;

    public AppListViewModel(@NonNull Application application) {
        super(application);
        this.usageRepository = new UsageRepositoryImpl(application);
        this.configRepository = new AppConfigRepositoryImpl(application);
        this.toggleAppVpnRule = new ToggleAppVpnRuleUseCase(configRepository);
    }

    public LiveData<List<AppUsageInfo>> getAppList() {
        return appListLiveData;
    }

    public LiveData<List<AppUsageInfo>> getUsageForPeriod(long startTime, long endTime) {
        return usageRepository.getAppUsageList(startTime, endTime);
    }

    public long[] getSelectedUsageRange() {
        PreferenceManager preferences = new PreferenceManager(getApplication());
        long now = System.currentTimeMillis();
        long start = UsagePeriod.getStart(preferences.getUsagePeriod(), now, preferences.getBundleStartTime());
        long end = UsagePeriod.getEnd(preferences.getUsagePeriod(), now,
                preferences.getBundleStartTime(), preferences.getActiveBundleDuration());
        return start > 0L && end >= start ? new long[]{start, end} : new long[]{-1L, -1L};
    }

    public long[] getCurrentBundleRange() {
        PreferenceManager preferences = new PreferenceManager(getApplication());
        long start = preferences.getBundleStartTime();
        long now = System.currentTimeMillis();
        long end = UsagePeriod.getEnd(UsagePeriod.CURRENT_BUNDLE, now, start,
                preferences.getActiveBundleDuration());
        return start > 0L && end >= start ? new long[]{start, end} : new long[]{-1L, -1L};
    }

    public LiveData<List<AppConfigEntity>> getAppConfigs() {
        return configRepository.getAllConfigs();
    }

    public void setAppMonthlyLimit(AppUsageInfo appInfo, long limitBytes, Runnable onSaved) {
        configRepository.setCustomLimit(appInfo.getPackageName(), appInfo.getUid(),
                appInfo.getAppName(), limitBytes, onSaved);
    }

    public void setAppMonitoring(AppUsageInfo appInfo, boolean isMonitored) {
        appInfo.setMonitored(isMonitored);
        applyAppFilters();
        configRepository.setAppMonitoring(appInfo.getPackageName(), appInfo.getUid(),
                appInfo.getAppName(), isMonitored, null);
    }

    public void loadAppList() {
        PreferenceManager preferences = new PreferenceManager(getApplication());
        long now = System.currentTimeMillis();
        int period = preferences.getUsagePeriod();
        long startTime = UsagePeriod.getStart(period, now, preferences.getBundleStartTime());
        long endTime = UsagePeriod.getEnd(period, now, preferences.getBundleStartTime(),
                preferences.getActiveBundleDuration());
        if (startTime <= 0L || endTime < startTime) {
            startTime = -1L;
            endTime = -1L;
        }

        if (currentSource != null && currentObserver != null) currentSource.removeObserver(currentObserver);
        currentSource = usageRepository.getAppUsageList(startTime, endTime);
        currentObserver = list -> {
            if (list != null) {
                fullAppList = list;
                applyAppFilters();
                if (currentSource != null && currentObserver != null) {
                    currentSource.removeObserver(currentObserver);
                    currentSource = null;
                    currentObserver = null;
                }
            }
        };
        currentSource.observeForever(currentObserver);
    }

    public void filterApps(String query) {
        searchQuery = query == null ? "" : query.trim();
        applyAppFilters();
    }

    public void setAppFilter(int filter) {
        appFilter = filter;
        applyAppFilters();
    }

    public void setSortByName(boolean sortByName) {
        this.sortByName = sortByName;
        applyAppFilters();
    }

    private void applyAppFilters() {
        String lower = searchQuery.toLowerCase(Locale.ROOT);
        List<AppUsageInfo> filtered = new ArrayList<>();
        for (AppUsageInfo info : fullAppList) {
            if (!lower.isEmpty()
                    && !info.getAppName().toLowerCase(Locale.ROOT).contains(lower)
                    && !info.getPackageName().toLowerCase(Locale.ROOT).contains(lower)) continue;
            if (appFilter == R.id.chip_filter_blocked && !info.isVpnBlocked()) continue;
            if (appFilter == R.id.chip_filter_monitored && !info.isMonitored()) continue;
            filtered.add(info);
        }
        if (sortByName) {
            Collections.sort(filtered, (left, right) -> left.getAppName().compareToIgnoreCase(right.getAppName()));
        } else {
            Collections.sort(filtered, (left, right) -> {
                int usageOrder = Long.compare(right.getTotalBytes(), left.getTotalBytes());
                return usageOrder != 0 ? usageOrder : left.getAppName().compareToIgnoreCase(right.getAppName());
            });
        }
        appListLiveData.setValue(filtered);
    }

    public void toggleVpnBlock(AppUsageInfo appInfo, boolean isBlocked) {
        appInfo.setVpnBlocked(isBlocked);
        applyAppFilters();
        toggleAppVpnRule.execute(appInfo.getPackageName(), appInfo.getUid(),
                appInfo.getAppName(), isBlocked, () -> {
                    if (new PreferenceManager(getApplication()).isVpnEnabled()) {
                        Intent intent = new Intent(getApplication(), DataSaverVpnService.class);
                        intent.setAction(AppConstants.ACTION_UPDATE_VPN_RULES);
                        ContextCompat.startForegroundService(getApplication(), intent);
                    }
                });
    }
}
