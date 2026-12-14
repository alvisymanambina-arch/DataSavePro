package com.nestor.datasaverpro.backend;

import java.util.UUID;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/v1/devices/{deviceId}/settings")
public class DeviceSettingsController {
    private static final UUID DEVICE_ID_PATTERN = new UUID(0, 0);

    private final DeviceSettingsRepository repository;

    public DeviceSettingsController(DeviceSettingsRepository repository) {
        this.repository = repository;
    }

    @GetMapping
    public DeviceSettings get(@PathVariable String deviceId) {
        validateDeviceId(deviceId);
        return repository.findById(deviceId)
                .orElseGet(() -> repository.save(new DeviceSettings(deviceId)));
    }

    @PutMapping
    public DeviceSettings update(
            @PathVariable String deviceId,
            @Valid @RequestBody DeviceSettingsRequest request
    ) {
        validateDeviceId(deviceId);
        DeviceSettings settings = repository.findById(deviceId)
                .orElseGet(() -> new DeviceSettings(deviceId));
        settings.setProfile(request.profile());
        settings.setAllowanceBytes(request.allowanceBytes());
        settings.setBundleDurationMillis(request.bundleDurationMillis());
        settings.setBundleStartTimeMillis(request.bundleStartTimeMillis());
        settings.setDailyLimitBytes(request.dailyLimitBytes());
        settings.setWeeklyLimitBytes(request.weeklyLimitBytes());
        settings.setLanguage(request.language());
        return repository.save(settings);
    }

    private static void validateDeviceId(String deviceId) {
        try {
            UUID.fromString(deviceId);
        } catch (IllegalArgumentException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid device ID");
        }
    }
}
