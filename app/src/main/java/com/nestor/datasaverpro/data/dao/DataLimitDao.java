package com.nestor.datasaverpro.data.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import com.nestor.datasaverpro.data.entities.DataLimitEntity;
import java.util.List;

@Dao
public interface DataLimitDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insertOrUpdate(DataLimitEntity limit);

    @Query("SELECT * FROM data_limits WHERE limit_type = :limitType LIMIT 1")
    LiveData<DataLimitEntity> getLimitByType(String limitType);

    @Query("SELECT * FROM data_limits WHERE limit_type = :limitType LIMIT 1")
    DataLimitEntity getLimitByTypeSync(String limitType);

    @Query("SELECT * FROM data_limits WHERE is_enabled = 1")
    List<DataLimitEntity> getAllActiveLimitsSync();
}
