import 'package:flutter/services.dart';

import 'backend_api.dart';

class DeviceApp {
  const DeviceApp({
    required this.packageName,
    required this.name,
    required this.mobileBytes,
    required this.wifiBytes,
    required this.blocked,
    required this.monitored,
    required this.systemApp,
  });

  factory DeviceApp.fromMap(Map<Object?, Object?> map) => DeviceApp(
    packageName: map['packageName']! as String,
    name: map['name']! as String,
    mobileBytes: (map['mobileBytes']! as num).toInt(),
    wifiBytes: (map['wifiBytes']! as num).toInt(),
    blocked: map['blocked']! as bool,
    monitored: map['monitored']! as bool,
    systemApp: map['systemApp']! as bool,
  );

  final String packageName;
  final String name;
  final int mobileBytes;
  final int wifiBytes;
  final bool blocked;
  final bool monitored;
  final bool systemApp;

  int get totalBytes => mobileBytes + wifiBytes;

  DeviceApp copyWith({bool? blocked, bool? monitored}) => DeviceApp(
    packageName: packageName,
    name: name,
    mobileBytes: mobileBytes,
    wifiBytes: wifiBytes,
    blocked: blocked ?? this.blocked,
    monitored: monitored ?? this.monitored,
    systemApp: systemApp,
  );
}

class AndroidDevice {
  static const _channel = MethodChannel('com.nestor.datasaverpro/device');

  static Future<bool> hasUsageAccess() async =>
      await _channel.invokeMethod<bool>('hasUsageAccess') ?? false;

  static Future<void> openUsageAccessSettings() =>
      _channel.invokeMethod<void>('openUsageAccessSettings');

  static Future<void> openDataSaverSettings() =>
      _channel.invokeMethod<void>('openDataSaverSettings');

  static Future<String> getDataSaverStatus() async =>
      await _channel.invokeMethod<String>('getDataSaverStatus') ?? 'unknown';

  static Future<void> openAppDataSettings(String packageName) => _channel
      .invokeMethod<void>('openAppDataSettings', {'packageName': packageName});

  static Future<void> openApp(String packageName) =>
      _channel.invokeMethod<void>('openApp', {'packageName': packageName});

  static Future<List<DeviceApp>> getInstalledApps({
    required int startTimeMillis,
    required int endTimeMillis,
  }) async {
    final result = await _channel.invokeListMethod<Object?>(
      'getInstalledApps',
      {'startTimeMillis': startTimeMillis, 'endTimeMillis': endTimeMillis},
    );
    if (result == null) {
      throw const FormatException('Android returned no installed app list');
    }
    return result
        .map((item) => DeviceApp.fromMap(item! as Map<Object?, Object?>))
        .toList();
  }

  static Future<Map<Object?, Object?>> getUsageSnapshot({
    required int startTimeMillis,
    required int endTimeMillis,
  }) async {
    final result = await _channel.invokeMapMethod<Object?, Object?>(
      'getUsageSnapshot',
      {'startTimeMillis': startTimeMillis, 'endTimeMillis': endTimeMillis},
    );
    if (result == null) {
      throw const FormatException('Android returned no usage snapshot');
    }
    return result;
  }

  static Future<void> setAppRule({
    required String packageName,
    required String rule,
    required bool enabled,
  }) => _channel.invokeMethod<void>('setAppRule', {
    'packageName': packageName,
    'rule': rule,
    'enabled': enabled,
  });

  static Future<void> setProfile(String profile) =>
      _channel.invokeMethod<void>('setProfile', {'profile': profile});

  static Future<DeviceSettings> getDeviceSettings() async {
    final result = await _channel.invokeMapMethod<Object?, Object?>(
      'getDeviceSettings',
    );
    if (result == null) {
      throw const FormatException('Android returned no device settings');
    }
    return DeviceSettings.fromJson(Map<String, dynamic>.from(result));
  }

  static Future<void> saveDeviceSettings(DeviceSettings settings) =>
      _channel.invokeMethod<void>('saveDeviceSettings', settings.toJson());

  static Future<bool> getFirewallEnabled() async =>
      await _channel.invokeMethod<bool>('getFirewallEnabled') ?? false;

  static Future<String?> getFirewallError() =>
      _channel.invokeMethod<String>('getFirewallError');

  static Future<String> getFirewallNetworkMode() async =>
      await _channel.invokeMethod<String>('getFirewallNetworkMode') ?? 'off';

  static Future<void> refreshFirewall() =>
      _channel.invokeMethod<void>('refreshFirewall');

  static Future<bool> setFirewallEnabled(bool enabled) async =>
      await _channel.invokeMethod<bool>('setFirewallEnabled', {
        'enabled': enabled,
      }) ??
      false;
}

String dataSaverGuideKey(DeviceApp app) {
  final identity = '${app.name} ${app.packageName}'.toLowerCase();
  if (identity.contains('tiktok') ||
      identity.contains('musically') ||
      identity.contains('trill')) {
    return 'appGuideTikTok';
  }
  if (identity.contains('instagram')) return 'appGuideInstagram';
  if (identity.contains('messenger') || identity.contains('facebook.orca')) {
    return 'appGuideMessenger';
  }
  if (identity.contains('facebook') || identity.contains('facebook.katana')) {
    return 'appGuideFacebook';
  }
  return 'appGuideGeneral';
}

String formatDataBytes(int bytes) {
  if (bytes < 0) return '—';
  const units = ['B', 'KB', 'MB', 'GB', 'TB'];
  var size = bytes.toDouble();
  var unit = 0;
  while (size >= 1024 && unit < units.length - 1) {
    size /= 1024;
    unit++;
  }
  return '${size.toStringAsFixed(unit == 0 ? 0 : 1)} ${units[unit]}';
}
