package com.nestor.datasaverpro.presentation.dashboard;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;
import androidx.lifecycle.Observer;

import com.nestor.datasaverpro.data.repository.UsageRepositoryImpl;
import com.nestor.datasaverpro.data.preferences.PreferenceManager;
import com.nestor.datasaverpro.core.utils.UsagePeriod;
import com.nestor.datasaverpro.domain.models.UsageStatsSummary;
import com.nestor.datasaverpro.domain.repository.UsageRepository;

public class DashboardViewModel extends AndroidViewModel {

    private final UsageRepository usageRepository;
    private final PreferenceManager preferences;
    private final MediatorLiveData<UsageStatsSummary> summary = new MediatorLiveData<>();

    public DashboardViewModel(@NonNull Application application) {
        super(application);
        this.usageRepository = new UsageRepositoryImpl(application);
        this.preferences = new PreferenceManager(application);
    }

    public LiveData<UsageStatsSummary> getDashboardSummary() {
        return summary;
    }

    public void refresh() {
        LiveData<UsageStatsSummary> source = usageRepository.getDashboardSummary(preferences.getUsagePeriod());
        Observer<UsageStatsSummary> observer = new Observer<UsageStatsSummary>() {
            @Override
            public void onChanged(UsageStatsSummary value) {
                summary.removeSource(source);
                summary.setValue(value);
            }
        };
        summary.addSource(source, observer);
    }

    public int getUsagePeriod() {
        return preferences.getUsagePeriod();
    }

    public void setUsagePeriod(@UsagePeriod.Range int period) {
        preferences.setUsagePeriod(period);
        refresh();
    }
}
