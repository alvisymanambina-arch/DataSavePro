package com.nestor.datasaverpro.data.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import com.nestor.datasaverpro.data.entities.DailySummaryEntity;
import java.util.List;

@Dao
public interface DailySummaryDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insertOrUpdate(DailySummaryEntity summary);

    @Query("SELECT * FROM daily_summaries WHERE date_string = :dateString LIMIT 1")
    DailySummaryEntity getSummaryForDateSync(String dateString);

    @Query("SELECT * FROM daily_summaries ORDER BY date_string DESC LIMIT :limit")
    LiveData<List<DailySummaryEntity>> getRecentSummaries(int limit);

    @Query("SELECT * FROM daily_summaries ORDER BY date_string DESC LIMIT :limit")
    List<DailySummaryEntity> getRecentSummariesSync(int limit);
}
