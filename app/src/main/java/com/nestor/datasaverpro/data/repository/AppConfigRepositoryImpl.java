package com.nestor.datasaverpro.data.repository;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;

import com.nestor.datasaverpro.data.database.AppDatabase;
import com.nestor.datasaverpro.data.entities.AppConfigEntity;
import com.nestor.datasaverpro.domain.repository.AppConfigRepository;

import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import android.os.Handler;
import android.os.Looper;

public class AppConfigRepositoryImpl implements AppConfigRepository {

    private final Context context;
    private final AppDatabase database;
    private final ExecutorService executor;

    public AppConfigRepositoryImpl(@NonNull Context context) {
        this.context = context.getApplicationContext();
        this.database = AppDatabase.getInstance(this.context);
        this.executor = Executors.newSingleThreadExecutor();
    }

    @Override
    public LiveData<List<AppConfigEntity>> getAllConfigs() {
        return database.appConfigDao().getAllConfigs();
    }

    @Override
    public List<AppConfigEntity> getBlockedAppsSync() {
        return database.appConfigDao().getBlockedAppsSync();
    }

    @Override
    public void setAppVpnBlocked(String packageName, int uid, String appName, boolean isBlocked, Runnable onSaved) {
        executor.execute(() -> {
            AppConfigEntity current = database.appConfigDao().getConfigForAppSync(packageName);
            int resolvedUid = uid;
            String resolvedAppName = appName;
            if (resolvedUid <= 0 || resolvedAppName == null || resolvedAppName.trim().isEmpty()) {
                try {
                    ApplicationInfo info = context.getPackageManager().getApplicationInfo(packageName, 0);
                    resolvedUid = info.uid;
                    resolvedAppName = context.getPackageManager().getApplicationLabel(info).toString();
                } catch (PackageManager.NameNotFoundException ignored) {
                    if (current != null) {
                        resolvedUid = current.getUid();
                        resolvedAppName = current.getAppName();
                    }
                }
            }
            if (current == null) {
                current = new AppConfigEntity(packageName, resolvedUid, resolvedAppName, true, isBlocked,
                        false, 0L, System.currentTimeMillis());
            } else {
                current.setUid(resolvedUid);
                current.setAppName(resolvedAppName);
                current.setVpnBlocked(isBlocked);
                current.setUpdatedAt(System.currentTimeMillis());
            }
            database.appConfigDao().insertOrUpdate(current);
            if (onSaved != null) new Handler(Looper.getMainLooper()).post(onSaved);
        });
    }

    @Override
    public void setCustomLimit(String packageName, int uid, String appName, long limitBytes, Runnable onSaved) {
        executor.execute(() -> {
            AppConfigEntity current = database.appConfigDao().getConfigForAppSync(packageName);
            int resolvedUid = uid;
            String resolvedName = appName;
            if (resolvedUid <= 0 || resolvedName == null || resolvedName.trim().isEmpty()) {
                try {
                    ApplicationInfo info = context.getPackageManager().getApplicationInfo(packageName, 0);
                    resolvedUid = info.uid;
                    resolvedName = context.getPackageManager().getApplicationLabel(info).toString();
                } catch (PackageManager.NameNotFoundException ignored) {
                    if (current != null) {
                        resolvedUid = current.getUid();
                        resolvedName = current.getAppName();
                    }
                }
            }
            if (current == null) {
                current = new AppConfigEntity(packageName, resolvedUid, resolvedName,
                        true, false, false, limitBytes, System.currentTimeMillis());
            } else {
                current.setUid(resolvedUid);
                current.setAppName(resolvedName);
                current.setCustomLimitBytes(limitBytes);
                current.setUpdatedAt(System.currentTimeMillis());
            }
            database.appConfigDao().insertOrUpdate(current);
            if (onSaved != null) new Handler(Looper.getMainLooper()).post(onSaved);
        });
    }

    @Override
    public void setAppMonitoring(String packageName, int uid, String appName,
                                 boolean isMonitored, Runnable onSaved) {
        executor.execute(() -> {
            AppConfigEntity current = database.appConfigDao().getConfigForAppSync(packageName);
            if (current == null) {
                current = new AppConfigEntity(packageName, uid, appName,
                        isMonitored, false, false, 0L, System.currentTimeMillis());
            } else {
                current.setUid(uid);
                current.setAppName(appName);
                current.setMonitored(isMonitored);
                current.setUpdatedAt(System.currentTimeMillis());
            }
            database.appConfigDao().insertOrUpdate(current);
            if (onSaved != null) new Handler(Looper.getMainLooper()).post(onSaved);
        });
    }

    @Override
    public void updateConfig(AppConfigEntity config) {
        executor.execute(() -> {
            database.appConfigDao().insertOrUpdate(config);
        });
    }
}
