package com.nestor.datasaverpro.data.repository;

import android.content.Context;
import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.Transformations;
import com.nestor.datasaverpro.data.database.AppDatabase;
import com.nestor.datasaverpro.data.entities.DataLimitEntity;
import com.nestor.datasaverpro.domain.models.DataLimit;
import com.nestor.datasaverpro.domain.repository.DataLimitRepository;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class DataLimitRepositoryImpl implements DataLimitRepository {

    private final AppDatabase database;
    private final ExecutorService executor;

    public DataLimitRepositoryImpl(@NonNull Context context) {
        this.database = AppDatabase.getInstance(context);
        this.executor = Executors.newSingleThreadExecutor();
    }

    @Override
    public LiveData<DataLimit> getLimitByType(String limitType) {
        return Transformations.map(database.dataLimitDao().getLimitByType(limitType), entity -> {
            if (entity == null) return null;
            return new DataLimit(
                    entity.getLimitType(),
                    entity.getTotalLimitBytes(),
                    entity.getWarningThresholdPercent(),
                    entity.isEnabled()
            );
        });
    }

    @Override
    public void setLimit(DataLimit limit) {
        executor.execute(() -> {
            DataLimitEntity entity = new DataLimitEntity(
                    limit.getLimitType(),
                    limit.getTotalLimitBytes(),
                    limit.getWarningThresholdPercent(),
                    limit.isEnabled(),
                    System.currentTimeMillis(),
                    System.currentTimeMillis() + (30L * 24 * 3600 * 1000)
            );
            database.dataLimitDao().insertOrUpdate(entity);
        });
    }
}
