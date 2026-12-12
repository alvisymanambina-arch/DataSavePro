package com.nestor.datasaverpro.domain.usecases;

import android.content.Context;
import androidx.annotation.NonNull;
import com.nestor.datasaverpro.data.preferences.PreferenceManager;

public class CheckDataLimitExceededUseCase {

    private final PreferenceManager preferenceManager;

    public CheckDataLimitExceededUseCase(@NonNull Context context) {
        this.preferenceManager = new PreferenceManager(context);
    }

    public boolean isMonthlyQuotaExceeded(long currentMobileBytes) {
        long monthlyQuota = preferenceManager.getMonthlyQuotaBytes();
        return monthlyQuota > 0 && currentMobileBytes >= monthlyQuota;
    }
}
