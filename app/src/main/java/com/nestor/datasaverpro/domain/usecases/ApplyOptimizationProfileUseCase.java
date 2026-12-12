package com.nestor.datasaverpro.domain.usecases;

import android.content.Context;
import androidx.annotation.NonNull;
import com.nestor.datasaverpro.data.preferences.PreferenceManager;
import com.nestor.datasaverpro.domain.models.OptimizationProfile;

public class ApplyOptimizationProfileUseCase {

    private final PreferenceManager preferenceManager;

    public ApplyOptimizationProfileUseCase(@NonNull Context context) {
        this.preferenceManager = new PreferenceManager(context);
    }

    public void execute(@NonNull OptimizationProfile profile) {
        preferenceManager.setActiveProfile(profile.getProfileId());
    }
}
