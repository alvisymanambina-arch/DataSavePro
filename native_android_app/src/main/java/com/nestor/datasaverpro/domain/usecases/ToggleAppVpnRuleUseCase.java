package com.nestor.datasaverpro.domain.usecases;

import androidx.annotation.NonNull;
import com.nestor.datasaverpro.domain.repository.AppConfigRepository;

public class ToggleAppVpnRuleUseCase {

    private final AppConfigRepository repository;

    public ToggleAppVpnRuleUseCase(@NonNull AppConfigRepository repository) {
        this.repository = repository;
    }

    public void execute(@NonNull String packageName, int uid, @NonNull String appName,
                        boolean isBlocked, Runnable onSaved) {
        repository.setAppVpnBlocked(packageName, uid, appName, isBlocked, onSaved);
    }
}
