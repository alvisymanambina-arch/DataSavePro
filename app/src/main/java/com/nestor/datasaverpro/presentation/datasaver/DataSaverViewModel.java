package com.nestor.datasaverpro.presentation.datasaver;

import android.app.Application;
import android.content.Context;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.nestor.datasaverpro.R;
import com.nestor.datasaverpro.core.constants.ProfileConstants;
import com.nestor.datasaverpro.data.preferences.PreferenceManager;
import com.nestor.datasaverpro.domain.models.OptimizationProfile;
import com.nestor.datasaverpro.domain.usecases.ApplyOptimizationProfileUseCase;

import java.util.ArrayList;
import java.util.List;

public class DataSaverViewModel extends AndroidViewModel {

    private final PreferenceManager preferenceManager;
    private final ApplyOptimizationProfileUseCase applyOptimizationProfile;
    private final MutableLiveData<Boolean> vpnStateLiveData = new MutableLiveData<>();
    private final MutableLiveData<List<OptimizationProfile>> profilesLiveData = new MutableLiveData<>();

    public DataSaverViewModel(@NonNull Application application) {
        super(application);
        this.preferenceManager = new PreferenceManager(application);
        this.applyOptimizationProfile = new ApplyOptimizationProfileUseCase(application);
        loadInitialState();
    }

    public LiveData<Boolean> getVpnState() {
        return vpnStateLiveData;
    }

    public LiveData<List<OptimizationProfile>> getProfiles() {
        return profilesLiveData;
    }

    public void loadInitialState() {
        vpnStateLiveData.setValue(preferenceManager.isVpnEnabled());
        loadProfiles(preferenceManager.getActiveProfile());
    }

    public void selectProfile(OptimizationProfile selectedProfile) {
        applyOptimizationProfile.execute(selectedProfile);
        loadProfiles(selectedProfile.getProfileId());
    }

    public void setVpnEnabled(boolean enabled) {
        preferenceManager.setVpnEnabled(enabled);
        vpnStateLiveData.setValue(enabled);
    }

    public boolean isVpnEnabled() {
        return preferenceManager.isVpnEnabled();
    }

    private void loadProfiles(String activeProfileId) {
        Context context = getApplication();
        List<OptimizationProfile> list = new ArrayList<>();

        list.add(new OptimizationProfile(
                ProfileConstants.PROFILE_NORMAL,
                context.getString(R.string.profile_normal),
                context.getString(R.string.profile_normal_desc),
                ProfileConstants.PROFILE_NORMAL.equals(activeProfileId)
        ));

        list.add(new OptimizationProfile(
                ProfileConstants.PROFILE_DATA_SAVING,
                context.getString(R.string.profile_saver),
                context.getString(R.string.profile_saver_desc),
                ProfileConstants.PROFILE_DATA_SAVING.equals(activeProfileId)
        ));

        list.add(new OptimizationProfile(
                ProfileConstants.PROFILE_EXTREME_SAVING,
                context.getString(R.string.profile_extreme),
                context.getString(R.string.profile_extreme_desc),
                ProfileConstants.PROFILE_EXTREME_SAVING.equals(activeProfileId)
        ));

        list.add(new OptimizationProfile(
                ProfileConstants.PROFILE_CUSTOM,
                context.getString(R.string.profile_custom),
                context.getString(R.string.profile_custom_desc),
                ProfileConstants.PROFILE_CUSTOM.equals(activeProfileId)
        ));

        profilesLiveData.setValue(list);
    }
}
