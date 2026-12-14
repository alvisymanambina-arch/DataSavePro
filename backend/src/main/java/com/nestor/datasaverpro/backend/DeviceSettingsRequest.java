package com.nestor.datasaverpro.backend;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;

public record DeviceSettingsRequest(
        @NotBlank
        @Pattern(regexp = "NORMAL|DATA_SAVING|EXTREME_SAVING|CUSTOM")
        String profile,
        @Positive long allowanceBytes,
        @Positive long bundleDurationMillis,
        @Min(0) long bundleStartTimeMillis,
        @Min(0) long dailyLimitBytes,
        @Min(0) long weeklyLimitBytes,
        @NotBlank
        @Pattern(regexp = "mg|fr|en")
        String language
) {}
