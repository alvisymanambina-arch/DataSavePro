package com.nestor.datasaverpro.data.database;

import android.content.Context;
import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;
import androidx.room.TypeConverters;
import com.nestor.datasaverpro.core.constants.AppConstants;
import com.nestor.datasaverpro.data.dao.AppConfigDao;
import com.nestor.datasaverpro.data.dao.AppUsageDao;
import com.nestor.datasaverpro.data.dao.DailySummaryDao;
import com.nestor.datasaverpro.data.dao.DataLimitDao;
import com.nestor.datasaverpro.data.entities.AppConfigEntity;
import com.nestor.datasaverpro.data.entities.AppUsageEntity;
import com.nestor.datasaverpro.data.entities.DailySummaryEntity;
import com.nestor.datasaverpro.data.entities.DataLimitEntity;

@Database(
    entities = {
        AppUsageEntity.class,
        AppConfigEntity.class,
        DataLimitEntity.class,
        DailySummaryEntity.class
    },
    version = 1,
    exportSchema = false
)
@TypeConverters({DateConverters.class})
public abstract class AppDatabase extends RoomDatabase {

    private static volatile AppDatabase INSTANCE;

    public abstract AppUsageDao appUsageDao();
    public abstract AppConfigDao appConfigDao();
    public abstract DataLimitDao dataLimitDao();
    public abstract DailySummaryDao dailySummaryDao();

    public static AppDatabase getInstance(Context context) {
        if (INSTANCE == null) {
            synchronized (AppDatabase.class) {
                if (INSTANCE == null) {
                    INSTANCE = Room.databaseBuilder(
                            context.getApplicationContext(),
                            AppDatabase.class,
                            AppConstants.DATABASE_NAME
                    ).build();
                }
            }
        }
        return INSTANCE;
    }
}
