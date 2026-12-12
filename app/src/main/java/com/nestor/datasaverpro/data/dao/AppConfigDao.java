package com.nestor.datasaverpro.data.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import com.nestor.datasaverpro.data.entities.AppConfigEntity;
import java.util.List;

@Dao
public interface AppConfigDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insertOrUpdate(AppConfigEntity config);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insertAll(List<AppConfigEntity> configs);

    @Query("SELECT * FROM app_configs ORDER BY app_name ASC")
    LiveData<List<AppConfigEntity>> getAllConfigs();

    @Query("SELECT * FROM app_configs ORDER BY app_name ASC")
    List<AppConfigEntity> getAllConfigsSync();

    @Query("SELECT * FROM app_configs WHERE package_name = :packageName LIMIT 1")
    AppConfigEntity getConfigForAppSync(String packageName);

    @Query("SELECT * FROM app_configs WHERE is_vpn_blocked = 1")
    List<AppConfigEntity> getBlockedAppsSync();

    @Query("UPDATE app_configs SET is_vpn_blocked = :isBlocked, updated_at = :updatedAt WHERE package_name = :packageName")
    void setVpnBlocked(String packageName, boolean isBlocked, long updatedAt);
}
