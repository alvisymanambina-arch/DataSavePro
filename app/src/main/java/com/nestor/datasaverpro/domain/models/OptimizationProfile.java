package com.nestor.datasaverpro.domain.models;

import androidx.annotation.NonNull;

public class OptimizationProfile {

    @NonNull
    private final String profileId;
    @NonNull
    private final String profileName;
    @NonNull
    private final String description;
    private final boolean isSelected;

    public OptimizationProfile(@NonNull String profileId, @NonNull String profileName,
                               @NonNull String description, boolean isSelected) {
        this.profileId = profileId;
        this.profileName = profileName;
        this.description = description;
        this.isSelected = isSelected;
    }

    @NonNull
    public String getProfileId() { return profileId; }
    @NonNull
    public String getProfileName() { return profileName; }
    @NonNull
    public String getDescription() { return description; }
    public boolean isSelected() { return isSelected; }
}
