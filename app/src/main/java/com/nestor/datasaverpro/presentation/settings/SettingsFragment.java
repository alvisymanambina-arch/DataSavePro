package com.nestor.datasaverpro.presentation.settings;

import android.Manifest;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import java.util.Locale;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.lifecycle.ViewModelProvider;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.core.content.ContextCompat;

import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.nestor.datasaverpro.R;
import com.nestor.datasaverpro.databinding.FragmentSettingsBinding;
import com.nestor.datasaverpro.presentation.common.BaseFragment;

public class SettingsFragment extends BaseFragment<FragmentSettingsBinding> {

    private SettingsViewModel viewModel;
    private ActivityResultLauncher<String> notificationPermissionLauncher;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        notificationPermissionLauncher = registerForActivityResult(
                new ActivityResultContracts.RequestPermission(), granted -> updateNotificationButton());
    }

    @NonNull
    @Override
    protected FragmentSettingsBinding inflateBinding(@NonNull LayoutInflater inflater, @Nullable ViewGroup container) {
        return FragmentSettingsBinding.inflate(inflater, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(this).get(SettingsViewModel.class);
        updateNotificationButton();
        getBinding().btnNotificationPermission.setOnClickListener(v -> requestNotificationPermission());

        double currentGb = viewModel.getMonthlyQuotaGb();
        getBinding().etMonthlyQuota.setText(String.format(Locale.getDefault(), "%.2f", currentGb));
        String[] bundleDurations = getResources().getStringArray(R.array.bundle_duration_options);
        ArrayAdapter<String> durationAdapter = new ArrayAdapter<>(requireContext(),
                com.google.android.material.R.layout.support_simple_spinner_dropdown_item, bundleDurations);
        getBinding().dropdownBundleDuration.setAdapter(durationAdapter);
        getBinding().dropdownBundleDuration.setText(bundleDurations[viewModel.getBundleDurationPosition()], false);
        getBinding().etDailyLimitMb.setText(String.format(Locale.getDefault(), "%.0f", viewModel.getDailyLimitMb()));
        double weeklyLimitGb = viewModel.getWeeklyLimitGb();
        getBinding().etWeeklyLimitGb.setText(weeklyLimitGb > 0
                ? String.format(Locale.getDefault(), "%.2f", weeklyLimitGb) : "");

        getBinding().btnPreset2gb.setOnClickListener(v -> getBinding().etMonthlyQuota.setText("2"));
        getBinding().btnPreset5gb.setOnClickListener(v -> getBinding().etMonthlyQuota.setText("5"));
        getBinding().btnPreset10gb.setOnClickListener(v -> getBinding().etMonthlyQuota.setText("10"));

        getBinding().btnSaveQuota.setOnClickListener(v -> {
            String input = getBinding().etMonthlyQuota.getText() != null ? getBinding().etMonthlyQuota.getText().toString().trim() : "";
            if (!input.isEmpty()) {
                try {
                    double gb = Double.parseDouble(input.replace(',', '.'));
                    if (!Double.isFinite(gb) || gb <= 0) throw new NumberFormatException();
                    viewModel.setMonthlyQuotaGb(gb);
                    int durationPosition = getBinding().dropdownBundleDuration.getListSelection();
                    String selectedDuration = getBinding().dropdownBundleDuration.getText().toString();
                    for (int i = 0; i < bundleDurations.length; i++) {
                        if (bundleDurations[i].equals(selectedDuration)) durationPosition = i;
                    }
                    if (durationPosition < 0 || durationPosition >= bundleDurations.length) {
                        durationPosition = viewModel.getBundleDurationPosition();
                    }
                    viewModel.saveBundleDurationPosition(durationPosition);
                    Snackbar.make(requireView(), getString(R.string.monthly_quota_saved), Snackbar.LENGTH_SHORT).show();
                } catch (NumberFormatException ignored) {
                    Snackbar.make(requireView(), R.string.invalid_bundle_allowance, Snackbar.LENGTH_SHORT).show();
                }
            } else {
                Snackbar.make(requireView(), R.string.invalid_bundle_allowance, Snackbar.LENGTH_SHORT).show();
            }
        });

        getBinding().btnStartNewBundle.setOnClickListener(v -> new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.bundle_start_confirm_title)
                .setMessage(R.string.bundle_start_confirm_message)
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton(R.string.confirm_start_bundle, (dialog, which) -> {
                    viewModel.startNewBundle();
                    Snackbar.make(requireView(), R.string.bundle_started, Snackbar.LENGTH_SHORT).show();
                }).show());

        getBinding().btnSavePeriodLimits.setOnClickListener(v -> {
            String dailyText = getBinding().etDailyLimitMb.getText() == null
                    ? "" : getBinding().etDailyLimitMb.getText().toString().trim();
            String weeklyText = getBinding().etWeeklyLimitGb.getText() == null
                    ? "" : getBinding().etWeeklyLimitGb.getText().toString().trim();
            try {
                double dailyMb = dailyText.isEmpty() ? 0d : Double.parseDouble(dailyText.replace(',', '.'));
                double weeklyGb = weeklyText.isEmpty() ? 0d
                        : Double.parseDouble(weeklyText.replace(',', '.'));
                if (!Double.isFinite(dailyMb) || !Double.isFinite(weeklyGb)
                        || dailyMb < 0 || weeklyGb < 0) throw new NumberFormatException();
                viewModel.setDailyLimitMb(dailyMb);
                viewModel.setWeeklyLimitGb(weeklyGb);
                Snackbar.make(requireView(), R.string.limits_saved, Snackbar.LENGTH_SHORT).show();
            } catch (NumberFormatException ignored) {
                Snackbar.make(requireView(), R.string.invalid_limit, Snackbar.LENGTH_SHORT).show();
            }
        });

        int currentNightMode = viewModel.getNightMode();
        if (currentNightMode == AppCompatDelegate.MODE_NIGHT_NO) {
            getBinding().groupThemeMode.check(R.id.button_theme_light);
        } else if (currentNightMode == AppCompatDelegate.MODE_NIGHT_YES) {
            getBinding().groupThemeMode.check(R.id.button_theme_dark);
        } else {
            getBinding().groupThemeMode.check(R.id.button_theme_system);
        }

        getBinding().groupThemeMode.addOnButtonCheckedListener((group, checkedId, isChecked) -> {
            if (!isChecked) return;
            int mode;
            if (checkedId == R.id.button_theme_light) {
                mode = AppCompatDelegate.MODE_NIGHT_NO;
            } else if (checkedId == R.id.button_theme_dark) {
                mode = AppCompatDelegate.MODE_NIGHT_YES;
            } else {
                mode = AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM;
            }
            if (viewModel.getNightMode() != mode) {
                viewModel.setNightMode(mode);
                requireActivity().recreate();
            }
        });
    }

    private void requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS);
        } else {
            updateNotificationButton();
        }
    }

    private void updateNotificationButton() {
        if (!isAdded() || getView() == null) return;
        boolean granted = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU
                || ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.POST_NOTIFICATIONS)
                == PackageManager.PERMISSION_GRANTED;
        getBinding().btnNotificationPermission.setText(granted
                ? R.string.notifications_enabled : R.string.enable_notifications);
        getBinding().btnNotificationPermission.setEnabled(!granted);
    }
}
