package com.nestor.datasaverpro.domain.repository;

import androidx.lifecycle.LiveData;
import com.nestor.datasaverpro.domain.models.AppUsageInfo;
import com.nestor.datasaverpro.domain.models.UsageStatsSummary;
import java.util.List;

public interface UsageRepository {
    LiveData<UsageStatsSummary> getDashboardSummary(int period);
    LiveData<List<AppUsageInfo>> getAppUsageList(long startTime, long endTime);
    List<AppUsageInfo> getAppUsageListSync(long startTime, long endTime);
    void refreshTelemetryCache();
}
