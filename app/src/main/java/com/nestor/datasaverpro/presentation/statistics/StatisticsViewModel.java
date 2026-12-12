package com.nestor.datasaverpro.presentation.statistics;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;

import com.nestor.datasaverpro.data.database.AppDatabase;
import com.nestor.datasaverpro.data.entities.DailySummaryEntity;

import java.util.List;

public class StatisticsViewModel extends AndroidViewModel {

    private final AppDatabase database;

    public StatisticsViewModel(@NonNull Application application) {
        super(application);
        this.database = AppDatabase.getInstance(application);
    }

    public LiveData<List<DailySummaryEntity>> getRecentSummaries() {
        return database.dailySummaryDao().getRecentSummaries(90);
    }
}
