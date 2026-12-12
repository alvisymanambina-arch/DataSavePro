package com.nestor.datasaverpro.domain.usecases;

import android.content.Context;
import androidx.annotation.NonNull;
import com.nestor.datasaverpro.data.preferences.PreferenceManager;

public class SetDataLimitUseCase {

    private final PreferenceManager preferenceManager;

    public SetDataLimitUseCase(@NonNull Context context) {
        this.preferenceManager = new PreferenceManager(context);
    }

    public void setMonthlyQuotaBytes(long bytes) {
        preferenceManager.setMonthlyQuotaBytes(bytes);
    }
}
