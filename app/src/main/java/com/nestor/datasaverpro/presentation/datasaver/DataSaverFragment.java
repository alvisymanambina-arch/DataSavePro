package com.nestor.datasaverpro.presentation.datasaver;

import android.content.Intent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.IntentFilter;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.ViewModelProvider;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.core.content.ContextCompat;

import com.nestor.datasaverpro.R;
import com.nestor.datasaverpro.core.constants.AppConstants;
import com.nestor.datasaverpro.core.permissions.PermissionManager;
import com.nestor.datasaverpro.databinding.FragmentDatasaverBinding;
import com.nestor.datasaverpro.domain.models.OptimizationProfile;
import com.nestor.datasaverpro.presentation.common.BaseFragment;
import com.nestor.datasaverpro.presentation.datasaver.adapter.ProfileAdapter;
import com.nestor.datasaverpro.service.vpn.DataSaverVpnService;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.nestor.datasaverpro.core.constants.ProfileConstants;

public class DataSaverFragment extends BaseFragment<FragmentDatasaverBinding> implements ProfileAdapter.OnProfileSelectListener {

    private DataSaverViewModel viewModel;
    private ProfileAdapter adapter;
    private ActivityResultLauncher<Intent> vpnPermissionLauncher;
    private final BroadcastReceiver vpnStateReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            if (viewModel != null && intent != null) {
                viewModel.setVpnEnabled(intent.getBooleanExtra("enabled", false));
            }
        }
    };

    @NonNull
    @Override
    protected FragmentDatasaverBinding inflateBinding(@NonNull LayoutInflater inflater, @Nullable ViewGroup container) {
        return FragmentDatasaverBinding.inflate(inflater, container, false);
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        vpnPermissionLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(), result -> {
                    if (!isAdded()) return;
                    boolean prepared = PermissionManager.isVpnPrepared(requireContext());
                    if (prepared) {
                        toggleVpnService(true);
                    } else if (getView() != null) {
                        getBinding().switchVpnMaster.setChecked(false);
                    }
                });
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(this).get(DataSaverViewModel.class);

        setupRecyclerView();
        setupObservers();
    }

    private void setupRecyclerView() {
        adapter = new ProfileAdapter(this);
        getBinding().rvProfiles.setLayoutManager(new LinearLayoutManager(requireContext()));
        getBinding().rvProfiles.setAdapter(adapter);
    }

    private void setupObservers() {
        viewModel.getVpnState().observe(getViewLifecycleOwner(), isEnabled -> {
            getBinding().switchVpnMaster.setOnCheckedChangeListener(null);
            getBinding().switchVpnMaster.setChecked(isEnabled);

            if (isEnabled) {
                getBinding().tvVpnSubtext.setText(getString(R.string.status_active));
            } else {
                getBinding().tvVpnSubtext.setText(getString(R.string.status_inactive));
            }

            getBinding().switchVpnMaster.setOnCheckedChangeListener((buttonView, checked) ->
                    requestVpnToggle(checked));
        });

        viewModel.getProfiles().observe(getViewLifecycleOwner(), profiles -> {
            adapter.setProfiles(profiles);
        });
    }

    private void toggleVpnService(boolean enable) {
        if (!enable) viewModel.setVpnEnabled(false);
        Intent intent = new Intent(requireContext(), DataSaverVpnService.class);
        intent.setAction(AppConstants.ACTION_TOGGLE_VPN);
        intent.putExtra("enable", enable);
        if (enable) {
            ContextCompat.startForegroundService(requireContext(), intent);
        } else {
            requireContext().startService(intent);
        }
    }

    private void requestVpnToggle(boolean enable) {
        if (enable && !PermissionManager.isVpnPrepared(requireContext())) {
            getBinding().switchVpnMaster.setChecked(false);
            Intent prepareIntent = PermissionManager.getVpnPrepareIntent(requireContext());
            if (prepareIntent != null) vpnPermissionLauncher.launch(prepareIntent);
            else toggleVpnService(true);
            return;
        }
        toggleVpnService(enable);
    }

    @Override
    public void onProfileSelected(OptimizationProfile profile) {
        if (ProfileConstants.PROFILE_EXTREME_SAVING.equals(profile.getProfileId())) {
            new MaterialAlertDialogBuilder(requireContext())
                    .setTitle(R.string.profile_extreme_confirm_title)
                    .setMessage(R.string.profile_extreme_confirm_message)
                    .setNegativeButton(android.R.string.cancel, null)
                    .setPositiveButton(R.string.profile_extreme_confirm_action,
                            (dialog, which) -> applyProfile(profile))
                    .show();
            return;
        }
        applyProfile(profile);
    }

    private void applyProfile(OptimizationProfile profile) {
        viewModel.selectProfile(profile);
        if (viewModel.isVpnEnabled()) toggleVpnService(true);
    }

    @Override
    public void onStart() {
        super.onStart();
        IntentFilter filter = new IntentFilter(AppConstants.ACTION_VPN_STATE_CHANGED);
        ContextCompat.registerReceiver(requireContext(), vpnStateReceiver, filter,
                ContextCompat.RECEIVER_NOT_EXPORTED);
        if (viewModel != null) viewModel.loadInitialState();
    }

    @Override
    public void onStop() {
        try { requireContext().unregisterReceiver(vpnStateReceiver); } catch (IllegalArgumentException ignored) { }
        super.onStop();
    }
}
