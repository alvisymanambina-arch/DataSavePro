package com.nestor.datasaverpro

import android.app.Activity
import android.content.Intent
import android.net.VpnService
import android.os.Build
import android.provider.Settings
import android.net.Uri
import io.flutter.embedding.android.FlutterActivity
import io.flutter.embedding.engine.FlutterEngine
import io.flutter.plugin.common.MethodChannel

class MainActivity : FlutterActivity() {
    private lateinit var deviceBridge: DeviceBridge
    private var pendingFirewallResult: MethodChannel.Result? = null

    override fun configureFlutterEngine(flutterEngine: FlutterEngine) {
        super.configureFlutterEngine(flutterEngine)
        deviceBridge = DeviceBridge(this)
        deviceBridge.setFirewallEnabled(false)
        deviceBridge.setFirewallNetworkMode("off")
        stopService(Intent(this, DataSaverFirewallService::class.java))
        MethodChannel(
            flutterEngine.dartExecutor.binaryMessenger,
            "com.nestor.datasaverpro/device"
        ).setMethodCallHandler { call, result ->
            try {
                when (call.method) {
                    "hasUsageAccess" -> result.success(deviceBridge.hasUsageAccess())
                    "openUsageAccessSettings" -> {
                        deviceBridge.openUsageAccessSettings()
                        result.success(null)
                    }
                    "openDataSaverSettings" -> {
                        val dataSaverIntent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                            Intent(Settings.ACTION_DATA_USAGE_SETTINGS)
                        } else {
                            Intent(Settings.ACTION_SETTINGS)
                        }
                        startActivity(dataSaverIntent)
                        result.success(null)
                    }
                    "getDataSaverStatus" -> result.success(deviceBridge.dataSaverStatus)
                    "openAppDataSettings" -> {
                        val packageName = call.argument<String>("packageName")
                            ?: error("Missing package name")
                        startActivity(
                            Intent(
                                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                Uri.parse("package:$packageName")
                            )
                        )
                        result.success(null)
                    }
                    "openApp" -> {
                        val packageName = call.argument<String>("packageName")
                            ?: error("Missing package name")
                        val launchIntent = packageManager.getLaunchIntentForPackage(packageName)
                            ?: error("This application cannot be launched")
                        startActivity(launchIntent)
                        result.success(null)
                    }
                    "getInstalledApps" -> {
                        val start = call.argument<Number>("startTimeMillis")?.toLong()
                            ?: System.currentTimeMillis() - 30L * 24 * 60 * 60 * 1000
                        val end = call.argument<Number>("endTimeMillis")?.toLong()
                            ?: System.currentTimeMillis()
                        result.success(deviceBridge.getInstalledApps(start, end))
                    }
                    "getUsageSnapshot" -> {
                        val start = call.argument<Number>("startTimeMillis")?.toLong()
                            ?: System.currentTimeMillis() - 24L * 60 * 60 * 1000
                        val end = call.argument<Number>("endTimeMillis")?.toLong()
                            ?: System.currentTimeMillis()
                        result.success(deviceBridge.getUsageSnapshot(start, end))
                    }
                    "setAppRule" -> {
                        val packageName = call.argument<String>("packageName")
                            ?: error("Missing package name")
                        val rule = call.argument<String>("rule") ?: error("Missing rule")
                        val enabled = call.argument<Boolean>("enabled")
                            ?: error("Missing enabled state")
                        deviceBridge.setAppRule(packageName, rule, enabled)
                        result.success(null)
                    }
                    "setProfile" -> {
                        val profile = call.argument<String>("profile")
                            ?: error("Missing profile")
                        deviceBridge.setProfile(profile)
                        result.success(null)
                    }
                    "getDeviceSettings" -> result.success(deviceBridge.deviceSettings)
                    "saveDeviceSettings" -> {
                        deviceBridge.saveDeviceSettings(
                            call.argument<String>("profile") ?: error("Missing profile"),
                            call.argument<Number>("allowanceBytes")?.toLong()
                                ?: error("Missing allowance"),
                            call.argument<Number>("bundleDurationMillis")?.toLong()
                                ?: error("Missing bundle duration"),
                            call.argument<Number>("bundleStartTimeMillis")?.toLong()
                                ?: error("Missing bundle start time"),
                            call.argument<Number>("dailyLimitBytes")?.toLong()
                                ?: error("Missing daily limit"),
                            call.argument<Number>("weeklyLimitBytes")?.toLong()
                                ?: error("Missing weekly limit"),
                            call.argument<String>("language") ?: error("Missing language")
                        )
                        result.success(null)
                    }
                    "getFirewallEnabled" -> result.success(deviceBridge.isFirewallEnabled())
                    "getFirewallError" -> result.success(deviceBridge.firewallError)
                    "getFirewallNetworkMode" -> result.success(deviceBridge.firewallNetworkMode)
                    "refreshFirewall" -> {
                        if (!deviceBridge.isFirewallEnabled()) {
                            result.error(
                                "FIREWALL_DISABLED",
                                "Enable the firewall before refreshing it.",
                                null
                            )
                        } else {
                            startService(
                                Intent(this, DataSaverFirewallService::class.java)
                                    .setAction(DataSaverFirewallService.ACTION_REFRESH)
                            )
                            result.success(null)
                        }
                    }
                    "setFirewallEnabled" -> requestFirewall(call.argument<Boolean>("enabled") ?: false, result)
                    else -> result.notImplemented()
                }
            } catch (exception: Exception) {
                result.error("DEVICE_OPERATION_FAILED", exception.message, null)
            }
        }
    }

    private fun requestFirewall(enabled: Boolean, result: MethodChannel.Result) {
        if (!enabled) {
            deviceBridge.setFirewallError(null)
            deviceBridge.setFirewallEnabled(false)
            startService(
                Intent(this, DataSaverFirewallService::class.java)
                    .setAction(DataSaverFirewallService.ACTION_DISABLE)
            )
            result.success(false)
            return
        }

        if (deviceBridge.getBlockedPackagesForFirewall().isEmpty()) {
            result.error(
                "NO_BLOCK_RULES",
                "Choose blocked apps or an extreme profile before enabling the firewall.",
                null
            )
            return
        }

        val consentIntent = VpnService.prepare(this)
        if (consentIntent != null) {
            if (pendingFirewallResult != null) {
                result.error("CONSENT_IN_PROGRESS", "VPN consent is already pending.", null)
                return
            }
            pendingFirewallResult = result
            @Suppress("DEPRECATION")
            startActivityForResult(consentIntent, VPN_CONSENT_REQUEST)
            return
        }
        startFirewallService(result)
    }

    private fun startFirewallService(result: MethodChannel.Result) {
        deviceBridge.setFirewallError(null)
        deviceBridge.setFirewallEnabled(true)
        val intent = Intent(this, DataSaverFirewallService::class.java)
            .setAction(DataSaverFirewallService.ACTION_ENABLE)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            startForegroundService(intent)
        } else {
            startService(intent)
        }
        result.success(true)
    }

    @Deprecated("Required to receive Android VPN consent result")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode != VPN_CONSENT_REQUEST) return

        val pending = pendingFirewallResult ?: return
        pendingFirewallResult = null
        if (resultCode == Activity.RESULT_OK) {
            startFirewallService(pending)
        } else {
            pending.error("VPN_CONSENT_DENIED", "VPN permission was not granted.", null)
        }
    }

    companion object {
        private const val VPN_CONSENT_REQUEST = 7291
    }
}
