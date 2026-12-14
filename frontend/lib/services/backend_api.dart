import 'dart:convert';
import 'dart:io';
import 'dart:math';

import 'package:shared_preferences/shared_preferences.dart';

class DeviceSettings {
  const DeviceSettings({
    required this.profile,
    required this.allowanceBytes,
    required this.bundleDurationMillis,
    required this.bundleStartTimeMillis,
    required this.dailyLimitBytes,
    required this.weeklyLimitBytes,
    required this.language,
  });

  factory DeviceSettings.defaults() => const DeviceSettings(
    profile: 'NORMAL',
    allowanceBytes: 5 * 1024 * 1024 * 1024,
    bundleDurationMillis: 30 * 24 * 60 * 60 * 1000,
    bundleStartTimeMillis: 0,
    dailyLimitBytes: 500 * 1024 * 1024,
    weeklyLimitBytes: 3 * 1024 * 1024 * 1024,
    language: 'mg',
  );

  final String profile;
  final int allowanceBytes;
  final int bundleDurationMillis;
  final int bundleStartTimeMillis;
  final int dailyLimitBytes;
  final int weeklyLimitBytes;
  final String language;

  factory DeviceSettings.fromJson(Map<String, dynamic> json) => DeviceSettings(
    profile: json['profile'] as String,
    allowanceBytes: (json['allowanceBytes'] as num).toInt(),
    bundleDurationMillis: (json['bundleDurationMillis'] as num).toInt(),
    bundleStartTimeMillis: (json['bundleStartTimeMillis'] as num).toInt(),
    dailyLimitBytes: (json['dailyLimitBytes'] as num).toInt(),
    weeklyLimitBytes: (json['weeklyLimitBytes'] as num).toInt(),
    language: json['language'] as String,
  );

  Map<String, Object> toJson() => {
    'profile': profile,
    'allowanceBytes': allowanceBytes,
    'bundleDurationMillis': bundleDurationMillis,
    'bundleStartTimeMillis': bundleStartTimeMillis,
    'dailyLimitBytes': dailyLimitBytes,
    'weeklyLimitBytes': weeklyLimitBytes,
    'language': language,
  };

  DeviceSettings copyWith({
    String? profile,
    int? allowanceBytes,
    int? bundleDurationMillis,
    int? bundleStartTimeMillis,
    int? dailyLimitBytes,
    int? weeklyLimitBytes,
    String? language,
  }) => DeviceSettings(
    profile: profile ?? this.profile,
    allowanceBytes: allowanceBytes ?? this.allowanceBytes,
    bundleDurationMillis: bundleDurationMillis ?? this.bundleDurationMillis,
    bundleStartTimeMillis: bundleStartTimeMillis ?? this.bundleStartTimeMillis,
    dailyLimitBytes: dailyLimitBytes ?? this.dailyLimitBytes,
    weeklyLimitBytes: weeklyLimitBytes ?? this.weeklyLimitBytes,
    language: language ?? this.language,
  );
}

class BackendApi {
  BackendApi({HttpClient? client})
    : _client = client ?? HttpClient(),
      _baseUri = Uri.parse(
        const String.fromEnvironment(
          'API_BASE_URL',
          defaultValue: 'http://10.42.0.1:8080',
        ),
      ),
      _apiKey = const String.fromEnvironment('API_KEY');

  final HttpClient _client;
  final Uri _baseUri;
  final String _apiKey;

  Future<DeviceSettings> loadSettings() async {
    final id = await _deviceId();
    final response = await _send('GET', '/api/v1/devices/$id/settings');
    return DeviceSettings.fromJson(_decodeObject(response.body));
  }

  Future<String?> loadLocalLanguage() async {
    final preferences = await SharedPreferences.getInstance();
    return preferences.getString('app_language');
  }

  Future<void> saveLocalLanguage(String language) async {
    final preferences = await SharedPreferences.getInstance();
    await preferences.setString('app_language', language);
  }

  Future<DeviceSettings> saveSettings(DeviceSettings settings) async {
    final id = await _deviceId();
    final response = await _send(
      'PUT',
      '/api/v1/devices/$id/settings',
      body: jsonEncode(settings.toJson()),
    );
    return DeviceSettings.fromJson(_decodeObject(response.body));
  }

  Future<({int statusCode, String body})> _send(
    String method,
    String path, {
    String? body,
  }) async {
    if (_apiKey.isEmpty) {
      throw StateError(
        'API key is not configured. Build with --dart-define=API_KEY=…',
      );
    }

    final uri = _baseUri.resolve(path);
    final request = await _client
        .openUrl(method, uri)
        .timeout(const Duration(seconds: 8));
    request.headers
      ..set(HttpHeaders.acceptHeader, ContentType.json.mimeType)
      ..set('X-API-Key', _apiKey);
    if (body != null) {
      request.headers.contentType = ContentType.json;
      request.write(body);
    }

    final response = await request.close().timeout(const Duration(seconds: 8));
    final responseBody = await response.transform(utf8.decoder).join();
    if (response.statusCode < 200 || response.statusCode >= 300) {
      throw HttpException(
        'Backend returned HTTP ${response.statusCode}: $responseBody',
        uri: uri,
      );
    }
    return (statusCode: response.statusCode, body: responseBody);
  }

  Map<String, dynamic> _decodeObject(String body) {
    final value = jsonDecode(body);
    if (value is! Map<String, dynamic>) {
      throw const FormatException('Backend returned an invalid response');
    }
    return value;
  }

  Future<String> _deviceId() async {
    final preferences = await SharedPreferences.getInstance();
    final stored = preferences.getString('device_id');
    if (stored != null && stored.isNotEmpty) return stored;

    final random = Random.secure();
    final bytes = List<int>.generate(16, (_) => random.nextInt(256));
    bytes[6] = (bytes[6] & 0x0f) | 0x40;
    bytes[8] = (bytes[8] & 0x3f) | 0x80;
    final hex = bytes
        .map((byte) => byte.toRadixString(16).padLeft(2, '0'))
        .join();
    final id =
        '${hex.substring(0, 8)}-${hex.substring(8, 12)}-${hex.substring(12, 16)}-${hex.substring(16, 20)}-${hex.substring(20)}';
    await preferences.setString('device_id', id);
    return id;
  }

  void close() => _client.close(force: true);
}
