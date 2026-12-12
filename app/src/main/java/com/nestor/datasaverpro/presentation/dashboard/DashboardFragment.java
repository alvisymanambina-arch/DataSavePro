package com.nestor.datasaverpro.presentation.dashboard;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.ViewModelProvider;
import androidx.core.content.ContextCompat;
import androidx.work.ExistingWorkPolicy;
import androidx.work.OneTimeWorkRequest;
import androidx.work.WorkManager;

import com.nestor.datasaverpro.R;
import com.nestor.datasaverpro.core.permissions.PermissionManager;
import com.nestor.datasaverpro.core.utils.DataFormatter;
import com.nestor.datasaverpro.core.utils.UsagePeriod;
import com.nestor.datasaverpro.core.constants.ProfileConstants;
import com.nestor.datasaverpro.databinding.FragmentDashboardBinding;
import com.nestor.datasaverpro.presentation.common.BaseFragment;
import com.nestor.datasaverpro.service.work.DailyUsageWorker;

public class DashboardFragment extends BaseFragment<FragmentDashboardBinding> {

    private DashboardViewModel viewModel;

    @NonNull
    @Override
    protected FragmentDashboardBinding inflateBinding(@NonNull LayoutInflater inflater, @Nullable ViewGroup container) {
        return FragmentDashboardBinding.inflate(inflater, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(this).get(DashboardViewModel.class);

        int selectedChip = chipForPeriod(viewModel.getUsagePeriod());
        getBinding().chipGroupUsagePeriod.check(selectedChip);
        getBinding().chipGroupUsagePeriod.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds.isEmpty()) return;
            int period = periodForChip(checkedIds.get(0));
            viewModel.setUsagePeriod(period);
        });

        setupObservers();
        checkPermissions();
        viewModel.refresh();

        getBinding().btnGrantPermissions.setOnClickListener(v -> {
            startActivity(PermissionManager.getUsageAccessIntent());
        });
    }

    private void setupObservers() {
        viewModel.getDashboardSummary().observe(getViewLifecycleOwner(), summary -> {
            if (summary == null) return;

            getBinding().tvMobileBytes.setText(summary.getMobileBytes() < 0
                    ? getString(R.string.usage_unavailable) : DataFormatter.formatBytes(summary.getMobileBytes()));
            getBinding().tvWifiBytes.setText(summary.getWifiBytes() < 0
                    ? getString(R.string.usage_unavailable) : DataFormatter.formatBytes(summary.getWifiBytes()));
            getBinding().tvRemainingQuota.setText(summary.getRemainingQuotaBytes() < 0
                    ? getString(R.string.usage_unavailable) : DataFormatter.formatBytes(summary.getRemainingQuotaBytes()));
            int period = viewModel.getUsagePeriod();
            String periodName = getString(labelForPeriod(period));
            getBinding().tvSelectedUsagePeriod.setText(getString(R.string.usage_period_range, periodName));
            if (period == UsagePeriod.CURRENT_BUNDLE && !summary.isBundleStarted()) {
                getBinding().tvMobileBytes.setText(getString(R.string.usage_unavailable));
                getBinding().tvSelectedUsagePeriod.setText(R.string.bundle_usage_not_started);
            }
            if (summary.isBundleStarted() && summary.getBundleMobileBytes() >= 0) {
                String used = DataFormatter.formatBytes(summary.getBundleMobileBytes());
                String allowance = DataFormatter.formatBytes(summary.getBundleAllowanceBytes());
                getBinding().tvBundleUsage.setText(summary.isBundleExpired()
                        ? getString(R.string.bundle_usage_expired_summary, used, allowance)
                        : getString(R.string.bundle_usage_summary, used, allowance,
                        DataFormatter.formatBytes(summary.getRemainingQuotaBytes())));
            } else {
                getBinding().tvBundleUsage.setText(summary.isBundleStarted()
                        ? getString(R.string.usage_unavailable)
                        : getString(R.string.bundle_usage_not_started));
            }

            if (summary.isVpnActive()) {
                getBinding().tvDataSaverStatus.setText(getString(R.string.status_active));
                getBinding().cardDataSaverStatus.setCardBackgroundColor(
                        ContextCompat.getColor(requireContext(), R.color.success));
                getBinding().tvDataSaverStatus.setTextColor(
                        ContextCompat.getColor(requireContext(), R.color.white));
            } else {
                getBinding().tvDataSaverStatus.setText(getString(R.string.status_inactive));
                getBinding().cardDataSaverStatus.setCardBackgroundColor(
                        ContextCompat.getColor(requireContext(), R.color.primary_container_light));
                getBinding().tvDataSaverStatus.setTextColor(
                        ContextCompat.getColor(requireContext(), R.color.text_primary_light));
            }

            getBinding().tvActiveProfile.setText(getString(R.string.profile_summary,
                    getString(R.string.profile_label), getProfileName(summary.getActiveProfileName())));
            if (summary.getBundleAllowanceBytes() > 0 && summary.getBundleMobileBytes() >= 0) {
                long used = summary.getBundleMobileBytes();
                int progress = (int) Math.min(100d,
                        ((double) used * 100d) / summary.getBundleAllowanceBytes());
                getBinding().progressQuota.setProgressCompat(progress, true);
            } else {
                getBinding().progressQuota.setProgressCompat(0, false);
            }
        });
    }

    private int chipForPeriod(int period) {
        switch (period) {
            case UsagePeriod.LAST_24_HOURS: return R.id.chip_period_24_hours;
            case UsagePeriod.THIS_WEEK: return R.id.chip_period_week;
            case UsagePeriod.THIS_MONTH: return R.id.chip_period_month;
            case UsagePeriod.CURRENT_BUNDLE: return R.id.chip_period_bundle;
            default: return R.id.chip_period_12_hours;
        }
    }

    private int periodForChip(int chipId) {
        if (chipId == R.id.chip_period_24_hours) return UsagePeriod.LAST_24_HOURS;
        if (chipId == R.id.chip_period_week) return UsagePeriod.THIS_WEEK;
        if (chipId == R.id.chip_period_month) return UsagePeriod.THIS_MONTH;
        if (chipId == R.id.chip_period_bundle) return UsagePeriod.CURRENT_BUNDLE;
        return UsagePeriod.LAST_12_HOURS;
    }

    private int labelForPeriod(int period) {
        switch (period) {
            case UsagePeriod.LAST_24_HOURS: return R.string.period_24_hours;
            case UsagePeriod.THIS_WEEK: return R.string.period_this_week;
            case UsagePeriod.THIS_MONTH: return R.string.period_this_month;
            case UsagePeriod.CURRENT_BUNDLE: return R.string.period_current_bundle;
            default: return R.string.period_12_hours;
        }
    }

    private void checkPermissions() {
        boolean hasAccess = PermissionManager.hasUsageAccessPermission(requireContext());
        if (!hasAccess) {
            getBinding().cardPermissionWarning.setVisibility(View.VISIBLE);
            getBinding().tvMobileBytes.setText(getString(R.string.usage_unavailable));
            getBinding().tvWifiBytes.setText(getString(R.string.usage_unavailable));
            getBinding().tvRemainingQuota.setText(getString(R.string.usage_unavailable));
        } else {
            getBinding().cardPermissionWarning.setVisibility(View.GONE);
            OneTimeWorkRequest refresh = new OneTimeWorkRequest.Builder(DailyUsageWorker.class).build();
            WorkManager.getInstance(requireContext()).enqueueUniqueWork(
                    "usage_refresh_after_permission", ExistingWorkPolicy.KEEP, refresh);
        }
    }

    private String getProfileName(String profileId) {
        if (ProfileConstants.PROFILE_DATA_SAVING.equals(profileId)) return getString(R.string.profile_saver);
        if (ProfileConstants.PROFILE_EXTREME_SAVING.equals(profileId)) return getString(R.string.profile_extreme);
        if (ProfileConstants.PROFILE_CUSTOM.equals(profileId)) return getString(R.string.profile_custom);
        return getString(R.string.profile_normal);
    }

    @Override
    public void onResume() {
        super.onResume();
        checkPermissions();
        if (viewModel != null) viewModel.refresh();
    }
}
