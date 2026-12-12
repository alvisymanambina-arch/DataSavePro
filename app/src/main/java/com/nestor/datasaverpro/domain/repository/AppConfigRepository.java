package com.nestor.datasaverpro.domain.repository;

import androidx.lifecycle.LiveData;
import com.nestor.datasaverpro.data.entities.AppConfigEntity;
import java.util.List;

public interface AppConfigRepository {
    LiveData<List<AppConfigEntity>> getAllConfigs();
    List<AppConfigEntity> getBlockedAppsSync();
    void setAppVpnBlocked(String packageName, int uid, String appName, boolean isBlocked, Runnable onSaved);
    void setCustomLimit(String packageName, int uid, String appName, long limitBytes, Runnable onSaved);
    void setAppMonitoring(String packageName, int uid, String appName, boolean isMonitored, Runnable onSaved);
    void updateConfig(AppConfigEntity config);
}
