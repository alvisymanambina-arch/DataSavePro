package com.nestor.datasaverpro;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.VpnService;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.NetworkRequest;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.os.ParcelFileDescriptor;
import android.util.Log;

import java.io.FileInputStream;
import java.io.IOException;
import java.util.Collections;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public final class DataSaverFirewallService extends VpnService {
    private static final String TAG = "DataSaverFirewall";
    public static final String ACTION_ENABLE =
            "com.nestor.datasaverpro.action.ENABLE_FIREWALL";
    public static final String ACTION_DISABLE =
            "com.nestor.datasaverpro.action.DISABLE_FIREWALL";
    public static final String ACTION_REFRESH =
            "com.nestor.datasaverpro.action.REFRESH_FIREWALL";
    private static final String CHANNEL_ID = "datasaver_firewall";
    private static final int NOTIFICATION_ID = 1001;

    private ParcelFileDescriptor vpnInterface;
    private Thread packetDropper;
    private ConnectivityManager connectivityManager;
    private ConnectivityManager.NetworkCallback wifiCallback;
    private ConnectivityManager.NetworkCallback cellularCallback;
    private final Set<Network> validatedWifi =
            Collections.newSetFromMap(new ConcurrentHashMap<>());
    private final Set<Network> validatedCellular =
            Collections.newSetFromMap(new ConcurrentHashMap<>());
    private volatile String networkMode = "unknown";
    private volatile boolean stopping;

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        String action = intent == null ? ACTION_ENABLE : intent.getAction();
        if (ACTION_DISABLE.equals(action)) {
            stopFirewall(startId);
            return START_NOT_STICKY;
        }
        stopping = false;
        if (ACTION_REFRESH.equals(action) && "mobile".equals(networkMode)) {
            closeInterface();
        }
        createNotificationChannel();
        startForeground(NOTIFICATION_ID, buildNotification());
        registerNetworkCallbacks(startId);
        reconcileNetwork(startId);
        return START_NOT_STICKY;
    }

    private synchronized void reconcileNetwork(int startId) {
        if (stopping) return;
        DeviceBridge device = new DeviceBridge(this);
        Set<String> packages = device.getBlockedPackagesForFirewall();
        if (packages.isEmpty()) {
            device.setFirewallEnabled(false);
            device.setFirewallError("No applications are selected for firewall blocking.");
            stopFirewall(startId);
            return;
        }

        if (!validatedWifi.isEmpty()) {
            networkMode = "wifi";
            device.setFirewallNetworkMode(networkMode);
            device.setFirewallError(null);
            closeInterface();
            updateNotification("Wi-Fi connected; selected apps are allowed");
            return;
        }
        if (validatedCellular.isEmpty()) {
            networkMode = "unavailable";
            device.setFirewallNetworkMode(networkMode);
            closeInterface();
            updateNotification("Waiting for a mobile data connection");
            return;
        }
        networkMode = "mobile";
        device.setFirewallNetworkMode(networkMode);
        device.setFirewallError(null);
        updateNotification("Selected apps are blocked on mobile data");
        if (vpnInterface != null) return;

        startFirewall(startId, device, packages);
    }

    private void startFirewall(
            int startId,
            DeviceBridge device,
            Set<String> packages
    ) {
        ParcelFileDescriptor replacement = null;
        try {
            Builder builder = new Builder()
                    .setSession("DataSaverPro firewall")
                    .setMtu(1400)
                    .addAddress("10.0.0.2", 32)
                    .addAddress("fd00::2", 128)
                    .addRoute("0.0.0.0", 0)
                    .addRoute("::", 0);
            int routedApps = 0;
            for (String packageName : packages) {
                if (packageName.equals(getPackageName())) continue;
                try {
                    builder.addAllowedApplication(packageName);
                    routedApps++;
                } catch (PackageManager.NameNotFoundException ignored) {
                    // Skip stale app rules after an app is uninstalled.
                }
            }
            if (routedApps == 0) {
                device.setFirewallEnabled(false);
                device.setFirewallError("None of the selected applications are installed.");
                stopFirewall(startId);
                return;
            }
            replacement = builder.establish();
            if (replacement == null) {
                device.setFirewallEnabled(false);
                device.setFirewallError("Android could not establish the VPN interface.");
                stopFirewall(startId);
                return;
            }
            closeInterface();
            vpnInterface = replacement;
            replacement = null;
            startPacketDropper(vpnInterface);
            device.setFirewallEnabled(true);
            device.setFirewallError(null);
        } catch (Exception exception) {
            device.setFirewallEnabled(false);
            device.setFirewallError(
                    exception.getMessage() == null
                            ? "Could not start firewall: " + exception.getClass().getSimpleName()
                            : "Could not start firewall: " + exception.getMessage()
            );
            Log.e(TAG, "Failed to establish firewall VPN", exception);
            stopFirewall(startId);
        } finally {
            if (replacement != null) {
                try {
                    replacement.close();
                } catch (Exception ignored) {
                    // The replacement interface is not active.
                }
            }
        }
    }

    private void registerNetworkCallbacks(int startId) {
        if (connectivityManager != null) return;
        connectivityManager = getSystemService(ConnectivityManager.class);
        if (connectivityManager == null) {
            new DeviceBridge(this).setFirewallError("Network status is unavailable.");
            return;
        }

        Handler handler = new Handler(Looper.getMainLooper());
        wifiCallback = createCallback(validatedWifi, startId);
        cellularCallback = createCallback(validatedCellular, startId);
        NetworkRequest wifiRequest = new NetworkRequest.Builder()
                .addTransportType(NetworkCapabilities.TRANSPORT_WIFI)
                .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                .build();
        NetworkRequest cellularRequest = new NetworkRequest.Builder()
                .addTransportType(NetworkCapabilities.TRANSPORT_CELLULAR)
                .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                .build();
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                connectivityManager.registerNetworkCallback(wifiRequest, wifiCallback, handler);
                connectivityManager.registerNetworkCallback(
                        cellularRequest, cellularCallback, handler);
            } else {
                connectivityManager.registerNetworkCallback(wifiRequest, wifiCallback);
                connectivityManager.registerNetworkCallback(
                        cellularRequest, cellularCallback);
            }
        } catch (SecurityException | IllegalArgumentException exception) {
            Log.e(TAG, "Could not monitor network changes", exception);
            new DeviceBridge(this).setFirewallError(
                    "Could not monitor network changes: " + exception.getMessage());
            networkMode = "unavailable";
            new DeviceBridge(this).setFirewallNetworkMode(networkMode);
            try {
                connectivityManager.unregisterNetworkCallback(wifiCallback);
            } catch (IllegalArgumentException cleanupException) {
                Log.w(TAG, "Wi-Fi callback was not registered", cleanupException);
            }
            try {
                connectivityManager.unregisterNetworkCallback(cellularCallback);
            } catch (IllegalArgumentException cleanupException) {
                Log.w(TAG, "Cellular callback was not registered", cleanupException);
            }
            connectivityManager = null;
            wifiCallback = null;
            cellularCallback = null;
        }
    }

    private ConnectivityManager.NetworkCallback createCallback(
            Set<Network> networks,
            int startId
    ) {
        return new ConnectivityManager.NetworkCallback() {
            @Override
            public void onCapabilitiesChanged(
                    Network network,
                    NetworkCapabilities capabilities
            ) {
                if (capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)) {
                    networks.add(network);
                } else {
                    networks.remove(network);
                }
                reconcileNetwork(startId);
            }

            @Override
            public void onLost(Network network) {
                networks.remove(network);
                reconcileNetwork(startId);
            }
        };
    }

    private void updateNotification(String status) {
        NotificationManager manager = getSystemService(NotificationManager.class);
        if (manager != null) {
            manager.notify(NOTIFICATION_ID, buildNotification(status));
        }
    }

    private Notification buildNotification() {
        return buildNotification("Mobile data protection is active");
    }

    private Notification buildNotification(String status) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            return new Notification.Builder(this, CHANNEL_ID)
                    .setContentTitle("DataSaverPro")
                    .setContentText(status)
                    .setSmallIcon(R.mipmap.ic_launcher)
                    .setOngoing(true)
                    .build();
        }
        return new Notification.Builder(this)
                .setContentTitle("DataSaverPro")
                .setContentText(status)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setOngoing(true)
                .build();
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    "DataSaverPro firewall",
                    NotificationManager.IMPORTANCE_LOW
            );
            NotificationManager manager = getSystemService(NotificationManager.class);
            if (manager != null) manager.createNotificationChannel(channel);
        }
    }

    private void stopFirewall(int startId) {
        stopping = true;
        closeInterface();
        new DeviceBridge(this).setFirewallNetworkMode("off");
        stopForeground(STOP_FOREGROUND_REMOVE);
        stopSelf(startId);
    }

    private void unregisterNetworkCallbacks() {
        if (connectivityManager == null) return;
        if (wifiCallback != null) {
            connectivityManager.unregisterNetworkCallback(wifiCallback);
            wifiCallback = null;
        }
        if (cellularCallback != null) {
            connectivityManager.unregisterNetworkCallback(cellularCallback);
            cellularCallback = null;
        }
        connectivityManager = null;
        validatedWifi.clear();
        validatedCellular.clear();
    }

    private void closeInterface() {
        Thread oldDropper = packetDropper;
        packetDropper = null;
        if (oldDropper != null) oldDropper.interrupt();

        ParcelFileDescriptor oldInterface = vpnInterface;
        vpnInterface = null;
        if (oldInterface != null) {
            try {
                oldInterface.close();
            } catch (Exception exception) {
                Log.w(TAG, "Could not close the old VPN interface", exception);
            }
        }
    }

    private void startPacketDropper(ParcelFileDescriptor descriptor) {
        packetDropper = new Thread(() -> {
            byte[] packetBuffer = new byte[32767];
            try (FileInputStream input = new FileInputStream(descriptor.getFileDescriptor())) {
                while (!Thread.currentThread().isInterrupted()
                        && input.read(packetBuffer) >= 0) {
                    // Packets routed into this firewall are intentionally discarded.
                }
            } catch (IOException ignored) {
                // Closing the VPN descriptor ends the packet reader.
            }
        }, "DataSaverFirewallDropper");
        packetDropper.start();
    }

    @Override
    public void onRevoke() {
        DeviceBridge device = new DeviceBridge(this);
        device.setFirewallEnabled(false);
        device.setFirewallNetworkMode("off");
        device.setFirewallError("Android VPN permission was revoked.");
        stopFirewall(0);
        super.onRevoke();
    }

    @Override
    public void onDestroy() {
        unregisterNetworkCallbacks();
        closeInterface();
        DeviceBridge device = new DeviceBridge(this);
        device.setFirewallEnabled(false);
        device.setFirewallNetworkMode("off");
        super.onDestroy();
    }
}
