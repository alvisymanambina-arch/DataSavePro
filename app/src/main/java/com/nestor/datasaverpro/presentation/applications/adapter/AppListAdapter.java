package com.nestor.datasaverpro.presentation.applications.adapter;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.nestor.datasaverpro.core.utils.DataFormatter;
import com.nestor.datasaverpro.databinding.ItemAppUsageBinding;
import com.nestor.datasaverpro.domain.models.AppUsageInfo;

import java.util.ArrayList;
import java.util.List;

public class AppListAdapter extends RecyclerView.Adapter<AppListAdapter.AppViewHolder> {

    public interface OnAppClickListener {
        void onAppClick(AppUsageInfo appInfo);
        void onBlockToggle(AppUsageInfo appInfo, boolean isBlocked);
        void onMonitoringToggle(AppUsageInfo appInfo, boolean isMonitored);
    }

    private final List<AppUsageInfo> appList = new ArrayList<>();
    private final OnAppClickListener listener;

    public AppListAdapter(OnAppClickListener listener) {
        this.listener = listener;
    }

    public void setAppList(List<AppUsageInfo> newList) {
        this.appList.clear();
        if (newList != null) {
            this.appList.addAll(newList);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public AppViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemAppUsageBinding binding = ItemAppUsageBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false);
        return new AppViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull AppViewHolder holder, int position) {
        holder.bind(appList.get(position));
    }

    @Override
    public int getItemCount() {
        return appList.size();
    }

    class AppViewHolder extends RecyclerView.ViewHolder {
        private final ItemAppUsageBinding binding;

        public AppViewHolder(ItemAppUsageBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        public void bind(AppUsageInfo appInfo) {
            binding.tvAppName.setText(appInfo.getAppName());
            if (appInfo.getMobileTotalBytes() < 0 || appInfo.getWifiTotalBytes() < 0) {
                binding.tvAppUsage.setText(com.nestor.datasaverpro.R.string.usage_unavailable);
            } else {
                String totals = binding.getRoot().getContext().getString(
                        com.nestor.datasaverpro.R.string.app_usage_summary,
                        DataFormatter.formatBytes(appInfo.getMobileTotalBytes()),
                        DataFormatter.formatBytes(appInfo.getWifiTotalBytes()));
                binding.tvAppUsage.setText(binding.getRoot().getContext().getString(
                        com.nestor.datasaverpro.R.string.app_usage_selected_period, totals));
            }

            if (appInfo.getAppIcon() != null) {
                binding.ivAppIcon.setImageDrawable(appInfo.getAppIcon());
            }

            binding.switchVpnBlock.setOnCheckedChangeListener(null);
            binding.switchVpnBlock.setChecked(appInfo.isVpnBlocked());

            binding.switchVpnBlock.setOnCheckedChangeListener((buttonView, isChecked) -> {
                listener.onBlockToggle(appInfo, isChecked);
            });

            binding.switchMonitorUsage.setOnCheckedChangeListener(null);
            binding.switchMonitorUsage.setChecked(appInfo.isMonitored());
            binding.switchMonitorUsage.setOnCheckedChangeListener((buttonView, isChecked) ->
                    listener.onMonitoringToggle(appInfo, isChecked));

            binding.getRoot().setOnClickListener(v -> listener.onAppClick(appInfo));
        }
    }
}
