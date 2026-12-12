package com.nestor.datasaverpro.data.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import com.nestor.datasaverpro.data.entities.AppUsageEntity;
import java.util.List;

@Dao
public interface AppUsageDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insertOrUpdate(AppUsageEntity usageRecord);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insertAll(List<AppUsageEntity> usageRecords);

    @Query("SELECT * FROM app_usage_records WHERE timestamp >= :startTime AND timestamp <= :endTime ORDER BY (rx_bytes_mobile + tx_bytes_mobile) DESC")
    LiveData<List<AppUsageEntity>> getUsageBetween(long startTime, long endTime);

    @Query("SELECT * FROM app_usage_records WHERE package_name = :packageName AND timestamp >= :startTime AND timestamp <= :endTime ORDER BY timestamp ASC")
    List<AppUsageEntity> getUsageForAppSync(String packageName, long startTime, long endTime);

    @Query("DELETE FROM app_usage_records WHERE timestamp < :beforeTime")
    void deleteRecordsBefore(long beforeTime);

    @Query("DELETE FROM app_usage_records WHERE timestamp >= :startTime AND timestamp <= :endTime")
    void deleteRecordsBetween(long startTime, long endTime);

    @Query("DELETE FROM app_usage_records WHERE timestamp >= :startTime AND timestamp <= :endTime AND package_name IN (:packageNames)")
    void deleteRecordsBetweenForPackages(long startTime, long endTime, List<String> packageNames);
}
