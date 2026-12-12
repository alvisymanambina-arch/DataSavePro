package com.nestor.datasaverpro.domain.usecases;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import com.nestor.datasaverpro.domain.models.AppUsageInfo;
import com.nestor.datasaverpro.domain.repository.UsageRepository;
import java.util.List;

public class GetAppUsageUseCase {

    private final UsageRepository usageRepository;

    public GetAppUsageUseCase(@NonNull UsageRepository usageRepository) {
        this.usageRepository = usageRepository;
    }

    public LiveData<List<AppUsageInfo>> execute(long startTime, long endTime) {
        return usageRepository.getAppUsageList(startTime, endTime);
    }
}
