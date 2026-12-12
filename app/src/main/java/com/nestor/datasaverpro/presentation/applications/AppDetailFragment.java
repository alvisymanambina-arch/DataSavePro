package com.nestor.datasaverpro.presentation.applications;

import android.os.Bundle;
import android.content.Intent;
import android.net.Uri;
import android.provider.Settings;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.ViewModelProvider;

import com.nestor.datasaverpro.R;
import com.nestor.datasaverpro.core.utils.AppUtils;
import com.nestor.datasaverpro.core.utils.DataFormatter;
import com.nestor.datasaverpro.databinding.FragmentAppDetailBinding;
import com.nestor.datasaverpro.domain.models.AppUsageInfo;
import com.nestor.datasaverpro.data.entities.AppConfigEntity;
import com.nestor.datasaverpro.presentation.common.BaseFragment;

import java.util.Locale;

public class AppDetailFragment extends BaseFragment<FragmentAppDetailBinding> {

    private AppListViewModel viewModel;
    private String packageName;
    private AppUsageInfo currentAppInfo;

    @NonNull
    @Override
    protected FragmentAppDetailBinding inflateBinding(@NonNull LayoutInflater inflater, @Nullable ViewGroup container) {
        return FragmentAppDetailBinding.inflate(inflater, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(this).get(AppListViewModel.class);

        if (getArguments() != null) {
            packageName = getArguments().getString("packageName", "");
        }

        setupUI();
    }

    private void setupUI() {
        if (packageName == null || packageName.isEmpty()) return;

        getBinding().tvDetailAppName.setText(AppUtils.getAppName(requireContext(), packageName));
        getBinding().tvDetailPackageName.setText(packageName);
        getBinding().ivDetailAppIcon.setImageDrawable(AppUtils.getAppIcon(requireContext(), packageName));

        getBinding().switchDetailBlock.setOnCheckedChangeListener(null);
        viewModel.getAppList().observe(getViewLifecycleOwner(), apps -> {
            if (apps == null) return;
            for (AppUsageInfo app : apps) {
                if (packageName.equals(app.getPackageName())) {
                    getBinding().switchDetailBlock.setOnCheckedChangeListener(null);
                    getBinding().switchDetailBlock.setChecked(app.isVpnBlocked());
                    attachBlockListener();
                    break;
                }
            }
        });
        viewModel.loadAppList();
        viewModel.getAppConfigs().observe(getViewLifecycleOwner(), configs -> {
            if (configs == null) return;
            for (AppConfigEntity config : configs) {
                if (packageName.equals(config.getPackageName())) {
                    getBinding().etAppLimitMb.setText(config.getCustomLimitBytes() > 0
                            ? String.format(Locale.getDefault(), "%.2f",
                            config.getCustomLimitBytes() / (1024d * 1024d)) : "");
                    break;
                }
            }
        });
        long[] selectedRange = viewModel.getSelectedUsageRange();
        if (selectedRange[0] >= 0L) viewModel.getUsageForPeriod(selectedRange[0], selectedRange[1])
                .observe(getViewLifecycleOwner(), apps -> showUsage(apps, false));
        long[] bundleRange = viewModel.getCurrentBundleRange();
        if (bundleRange[0] >= 0L) viewModel.getUsageForPeriod(bundleRange[0], bundleRange[1])
                .observe(getViewLifecycleOwner(), apps -> showUsage(apps, true));
        else {
            getBinding().tvDetailMonthUsage.setText(R.string.bundle_usage_not_started);
        }
        attachBlockListener();

        getBinding().btnOpenAppSettings.setOnClickListener(v -> {
            Intent intent = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.parse("package:" + packageName));
            startActivity(intent);
        });
        getBinding().btnSaveAppLimit.setOnClickListener(v -> saveMonthlyLimit());
    }

    private void showUsage(java.util.List<AppUsageInfo> apps, boolean monthly) {
        if (apps == null) return;
        for (AppUsageInfo app : apps) {
            if (!packageName.equals(app.getPackageName())) continue;
            if (!monthly) currentAppInfo = app;
            String value;
            if (app.getMobileTotalBytes() < 0 || app.getWifiTotalBytes() < 0) {
                value = getString(R.string.usage_unavailable);
            } else {
                value = getString(R.string.app_usage_summary,
                        DataFormatter.formatBytes(app.getMobileTotalBytes()),
                        DataFormatter.formatBytes(app.getWifiTotalBytes()));
            }
            if (monthly) getBinding().tvDetailMonthUsage.setText(
                    getString(R.string.app_usage_month, value));
            else getBinding().tvDetailTodayUsage.setText(
                    getString(R.string.app_usage_today, value));
            return;
        }
    }

    private void attachBlockListener() {
        getBinding().switchDetailBlock.setOnCheckedChangeListener((buttonView, isChecked) -> {
            AppUsageInfo appInfo = currentAppInfo != null ? currentAppInfo : loadAppInfo();
            if (appInfo != null) viewModel.toggleVpnBlock(appInfo, isChecked);
        });
    }

    private void saveMonthlyLimit() {
        String raw = getBinding().etAppLimitMb.getText() == null
                ? "" : getBinding().etAppLimitMb.getText().toString().trim();
        long limitBytes = 0L;
        if (!raw.isEmpty()) {
            try {
                double megabytes = Double.parseDouble(raw.replace(',', '.'));
                if (!Double.isFinite(megabytes) || megabytes < 0) throw new NumberFormatException();
                limitBytes = (long) (megabytes * 1024d * 1024d);
            } catch (NumberFormatException ignored) {
                com.google.android.material.snackbar.Snackbar.make(requireView(),
                        R.string.invalid_limit, com.google.android.material.snackbar.Snackbar.LENGTH_SHORT).show();
                return;
            }
        }
        AppUsageInfo appInfo = currentAppInfo != null ? currentAppInfo : loadAppInfo();
        if (appInfo == null) return;
        viewModel.setAppMonthlyLimit(appInfo, limitBytes, () -> {
            if (getView() != null) {
                com.google.android.material.snackbar.Snackbar.make(requireView(),
                        R.string.limit_saved, com.google.android.material.snackbar.Snackbar.LENGTH_SHORT).show();
            }
        });
    }

    private AppUsageInfo loadAppInfo() {
        try {
            ApplicationInfo info = requireContext().getPackageManager().getApplicationInfo(packageName, 0);
            CharSequence label = requireContext().getPackageManager().getApplicationLabel(info);
            return new AppUsageInfo(packageName, label.toString(), info.uid,
                    AppUtils.getAppIcon(requireContext(), packageName), -1L, -1L, -1L, -1L,
                    -1L, -1L, false, true);
        } catch (PackageManager.NameNotFoundException ignored) {
            return null;
        }
    }
}
