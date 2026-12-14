package com.nestor.datasaverpro.domain.repository;

import androidx.lifecycle.LiveData;
import com.nestor.datasaverpro.domain.models.DataLimit;

public interface DataLimitRepository {
    LiveData<DataLimit> getLimitByType(String limitType);
    void setLimit(DataLimit limit);
}
