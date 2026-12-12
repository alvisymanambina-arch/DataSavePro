package com.nestor.datasaverpro.service.vpn;

import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.net.VpnService;
import android.os.Build;
import android.os.ParcelFileDescriptor;

import androidx.annotation.Nullable;

import com.nestor.datasaverpro.core.constants.AppConstants;
import com.nestor.datasaverpro.data.preferences.PreferenceManager;
import com.nestor.datasaverpro.service.notification.NotificationHelper;

import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Firewall-only VPN. Android routes only selected blocked applications to this
 * interface; their packets are intentionally dropped by TunPacketReader.
 * This service is not a general-purpose VPN forwarder or DNS filter.
 */
public class DataSaverVpnService extends VpnService {

    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private volatile ParcelFileDescriptor vpnInterface;
    private volatile TunPacketReader packetReader;
    private volatile Thread packetThread;
    private volatile int activeStartId;
    private volatile int latestStartId;

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        latestStartId = startId;
        boolean enable = intent == null || !AppConstants.ACTION_TOGGLE_VPN.equals(intent.getAction())
                || intent.getBooleanExtra("enable", true);
        if (!enable) {
            executor.execute(() -> stopVpn(startId));
            return START_NOT_STICKY;
        }

        try {
            if (vpnInterface == null) promoteToForeground();
            executor.execute(() -> establishFirewall(startId));
        } catch (RuntimeException startFailure) {
            updateVpnState(false);
            stopSelf(startId);
        }
        return START_NOT_STICKY;
    }

    private void promoteToForeground() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(AppConstants.NOTIFICATION_ID_MONITORING,
                    NotificationHelper.createMonitoringNotification(this,
                            getString(com.nestor.datasaverpro.R.string.firewall_starting)),
                    Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE
                            ? ServiceInfo.FOREGROUND_SERVICE_TYPE_SYSTEM_EXEMPTED
                            : ServiceInfo.FOREGROUND_SERVICE_TYPE_NONE);
        } else {
            startForeground(AppConstants.NOTIFICATION_ID_MONITORING,
                    NotificationHelper.createMonitoringNotification(this,
                            getString(com.nestor.datasaverpro.R.string.firewall_starting)));
        }
    }

    private void establishFirewall(int startId) {
        ParcelFileDescriptor replacement = null;
        boolean hadActiveInterface = vpnInterface != null;
        try {
            PreferenceManager preferences = new PreferenceManager(this);
            Set<String> blockedPackages = VpnProfileManager.getBlockedPackagesForProfile(
                    this, preferences.getActiveProfile());
            blockedPackages.remove(getPackageName());

            // An empty allowlist means Android would route every app through the
            // VPN. Stop instead: never create a capture-all interface by accident.
            if (blockedPackages.isEmpty()) {
                stopVpn(startId);
                return;
            }

            Builder builder = new Builder()
                    .setSession(getString(com.nestor.datasaverpro.R.string.firewall_session))
                    .setMtu(AppConstants.VPN_MTU)
                    .addAddress(AppConstants.VPN_TUN_IPV4_ADDR, AppConstants.VPN_TUN_IPV4_PREFIX)
                    .addAddress(AppConstants.VPN_TUN_IPV6_ADDR, AppConstants.VPN_TUN_IPV6_PREFIX)
                    .addRoute("0.0.0.0", 0)
                    .addRoute("::", 0);

            int routedApps = 0;
            for (String packageName : blockedPackages) {
                try {
                    builder.addAllowedApplication(packageName);
                    routedApps++;
                } catch (android.content.pm.PackageManager.NameNotFoundException ignored) {
                    // Ignore stale app rules after an app was uninstalled.
                }
            }
            if (routedApps == 0) {
                stopVpn(startId);
                return;
            }

            replacement = builder.establish();
            if (replacement == null) {
                if (hadActiveInterface && hasRunningPacketReader()) {
                    updateVpnState(true);
                } else {
                    stopVpn(startId);
                }
                return;
            }

            closeActiveInterface();
            vpnInterface = replacement;
            replacement = null;
            ParcelFileDescriptor activeInterface = vpnInterface;
            packetReader = new TunPacketReader(activeInterface,
                    () -> onPacketReaderStopped(activeInterface));
            packetThread = new Thread(packetReader, "DataSaverFirewallReader");
            packetThread.start();
            activeStartId = startId;
            updateVpnState(true);
        } catch (Exception ignored) {
            if (replacement != null) {
                try { replacement.close(); } catch (Exception closeIgnored) { }
            }
            // If a rule refresh fails before Android replaces the current
            // interface, keep the existing firewall session running.
            if (hadActiveInterface && hasRunningPacketReader()) {
                updateVpnState(true);
            } else {
                stopVpn(startId);
            }
        }
    }

    private void closeActiveInterface() {
        TunPacketReader oldReader = packetReader;
        if (oldReader != null) oldReader.stop();
        packetReader = null;

        Thread oldThread = packetThread;
        if (oldThread != null) oldThread.interrupt();
        packetThread = null;

        ParcelFileDescriptor oldInterface = vpnInterface;
        vpnInterface = null;
        if (oldInterface != null) {
            try { oldInterface.close(); } catch (Exception ignored) { }
        }
    }

    private boolean hasRunningPacketReader() {
        Thread currentThread = packetThread;
        return vpnInterface != null && packetReader != null
                && currentThread != null && currentThread.isAlive();
    }

    private void onPacketReaderStopped(ParcelFileDescriptor stoppedInterface) {
        try {
            executor.execute(() -> {
                if (vpnInterface == stoppedInterface) stopVpn(activeStartId);
            });
        } catch (java.util.concurrent.RejectedExecutionException ignored) {
            // The service is already being destroyed.
        }
    }

    private void stopVpn(int startId) {
        closeActiveInterface();
        updateVpnState(false);
        if (stopSelfResult(startId)) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                stopForeground(STOP_FOREGROUND_REMOVE);
            } else {
                stopForeground(true);
            }
        }
    }

    private void updateVpnState(boolean enabled) {
        new PreferenceManager(this).setVpnEnabled(enabled);
        Intent stateIntent = new Intent(AppConstants.ACTION_VPN_STATE_CHANGED);
        stateIntent.setPackage(getPackageName());
        stateIntent.putExtra("enabled", enabled);
        sendBroadcast(stateIntent);
    }

    @Override
    public void onRevoke() {
        executor.execute(() -> stopVpn(latestStartId));
    }

    @Override
    public void onDestroy() {
        closeActiveInterface();
        updateVpnState(false);
        executor.shutdownNow();
        super.onDestroy();
    }
}
