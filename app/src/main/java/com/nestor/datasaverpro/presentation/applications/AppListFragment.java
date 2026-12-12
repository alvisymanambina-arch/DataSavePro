package com.nestor.datasaverpro.presentation.applications;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.Navigation;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.nestor.datasaverpro.R;
import com.nestor.datasaverpro.core.permissions.PermissionManager;
import com.nestor.datasaverpro.databinding.FragmentAppListBinding;
import com.nestor.datasaverpro.domain.models.AppUsageInfo;
import com.nestor.datasaverpro.presentation.applications.adapter.AppListAdapter;
import com.nestor.datasaverpro.presentation.common.BaseFragment;

public class AppListFragment extends BaseFragment<FragmentAppListBinding> implements AppListAdapter.OnAppClickListener {

    private AppListViewModel viewModel;
    private AppListAdapter adapter;

    @NonNull
    @Override
    protected FragmentAppListBinding inflateBinding(@NonNull LayoutInflater inflater, @Nullable ViewGroup container) {
        return FragmentAppListBinding.inflate(inflater, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(this).get(AppListViewModel.class);

        setupRecyclerView();
        setupSearchListener();
        setupFilterControls();
        setupObservers();

        viewModel.loadAppList();
    }

    private void setupRecyclerView() {
        adapter = new AppListAdapter(this);
        getBinding().rvAppList.setLayoutManager(new LinearLayoutManager(requireContext()));
        getBinding().rvAppList.setAdapter(adapter);
    }

    private void setupSearchListener() {
        getBinding().etSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                viewModel.filterApps(s.toString());
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });
        getBinding().btnUsageAccess.setOnClickListener(v ->
                startActivity(PermissionManager.getUsageAccessIntent()));
    }

    private void setupFilterControls() {
        getBinding().chipGroupAppFilter.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (!checkedIds.isEmpty()) viewModel.setAppFilter(checkedIds.get(0));
        });
        getBinding().groupAppSort.addOnButtonCheckedListener((group, checkedId, isChecked) -> {
            if (!isChecked) return;
            viewModel.setSortByName(checkedId == R.id.button_sort_name);
        });
    }

    private void setupObservers() {
        viewModel.getAppList().observe(getViewLifecycleOwner(), list -> {
            adapter.setAppList(list);
            boolean isEmpty = list == null || list.isEmpty();
            getBinding().rvAppList.setVisibility(isEmpty ? View.GONE : View.VISIBLE);
            getBinding().tvEmptyApps.setVisibility(isEmpty ? View.VISIBLE : View.GONE);
        });
    }

    @Override
    public void onAppClick(AppUsageInfo appInfo) {
        Bundle args = new Bundle();
        args.putString("packageName", appInfo.getPackageName());
        Navigation.findNavController(requireView()).navigate(R.id.action_appList_to_appDetail, args);
    }

    @Override
    public void onBlockToggle(AppUsageInfo appInfo, boolean isBlocked) {
        viewModel.toggleVpnBlock(appInfo, isBlocked);
    }

    @Override
    public void onMonitoringToggle(AppUsageInfo appInfo, boolean isMonitored) {
        viewModel.setAppMonitoring(appInfo, isMonitored);
    }

    @Override
    public void onResume() {
        super.onResume();
        if (viewModel != null) {
            getBinding().cardUsageAccess.setVisibility(
                    PermissionManager.hasUsageAccessPermission(requireContext()) ? View.GONE : View.VISIBLE);
            viewModel.loadAppList();
        }
    }
}
