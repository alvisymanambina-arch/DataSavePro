import 'dart:async';

import 'package:flutter/material.dart';
import 'package:flutter_localizations/flutter_localizations.dart';

import 'l10n/app_strings.dart';
import 'services/android_device.dart';
import 'services/backend_api.dart';

void main() => runApp(const DataSaverApp());

const _indigo = Color(0xFF5B5BD6);
const _green = Color(0xFF22C55E);
const _bgLight = Color(0xFFF5F7FB);
const _bgDark = Color(0xFF0B1120);
const _surfaceDark = Color(0xFF111827);

enum SettingsSaveResult { synced, localOnly, failed }

class DataSaverApp extends StatefulWidget {
  const DataSaverApp({super.key});

  @override
  State<DataSaverApp> createState() => _DataSaverAppState();
}

class _DataSaverAppState extends State<DataSaverApp> {
  ThemeMode themeMode = ThemeMode.system;
  final BackendApi _backendApi = BackendApi();
  DeviceSettings _settings = DeviceSettings.defaults();
  Locale _locale = const Locale('mg');
  String? _settingsError;

  @override
  void initState() {
    super.initState();
    _loadSettings();
  }

  @override
  void dispose() {
    _backendApi.close();
    super.dispose();
  }

  Future<void> _loadSettings() async {
    String? localLanguage;
    try {
      localLanguage = await _backendApi.loadLocalLanguage();
    } on Exception {
      // The settings backend remains usable if local preferences cannot be read.
    }
    final savedLanguage = localLanguage;
    if (mounted && savedLanguage != null) {
      setState(() => _locale = Locale(savedLanguage));
    }
    DeviceSettings? localSettings;
    try {
      localSettings = await AndroidDevice.getDeviceSettings();
    } on Exception {
      // The settings API remains usable if the native bridge is unavailable.
    }
    try {
      final settings = await _backendApi.loadSettings();
      await AndroidDevice.saveDeviceSettings(settings);
      if (!context.mounted) return;
      setState(() {
        _settings = settings;
        _locale = Locale(settings.language);
        _settingsError = null;
      });
    } on Exception catch (error) {
      if (!mounted) return;
      setState(() {
        _settings = localSettings ?? _settings;
        _locale = Locale(
          localSettings?.language ?? localLanguage ?? _locale.languageCode,
        );
        _settingsError = error.toString();
      });
    }
  }

  Future<SettingsSaveResult> _saveSettings(DeviceSettings settings) async {
    try {
      await AndroidDevice.saveDeviceSettings(settings);
      await _backendApi.saveLocalLanguage(settings.language);
    } on Exception catch (error) {
      if (mounted) setState(() => _settingsError = error.toString());
      return SettingsSaveResult.failed;
    }
    if (mounted) {
      setState(() {
        _settings = settings;
        _locale = Locale(settings.language);
      });
    }
    try {
      final saved = await _backendApi.saveSettings(settings);
      if (!mounted) return SettingsSaveResult.synced;
      setState(() {
        _settings = saved;
        _locale = Locale(saved.language);
        _settingsError = null;
      });
      return SettingsSaveResult.synced;
    } on Exception catch (error) {
      if (!mounted) return SettingsSaveResult.localOnly;
      setState(() => _settingsError = error.toString());
      return SettingsSaveResult.localOnly;
    }
  }

  @override
  Widget build(BuildContext context) {
    final light = ThemeData(
      useMaterial3: true,
      brightness: Brightness.light,
      colorScheme: ColorScheme.fromSeed(seedColor: _indigo),
      scaffoldBackgroundColor: _bgLight,
      cardTheme: CardThemeData(
        color: Colors.white,
        elevation: 0,
        shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(22)),
      ),
      navigationBarTheme: NavigationBarThemeData(
        backgroundColor: Colors.white,
        indicatorColor: _indigo.withValues(alpha: 0.10),
        labelTextStyle: WidgetStateProperty.resolveWith(
          (states) => TextStyle(
            fontSize: 11,
            fontWeight: states.contains(WidgetState.selected)
                ? FontWeight.w700
                : FontWeight.w500,
          ),
        ),
      ),
    );

    final dark = ThemeData(
      useMaterial3: true,
      brightness: Brightness.dark,
      colorScheme: ColorScheme.fromSeed(
        seedColor: _indigo,
        brightness: Brightness.dark,
      ),
      scaffoldBackgroundColor: _bgDark,
      cardTheme: CardThemeData(
        color: _surfaceDark,
        elevation: 0,
        shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(22)),
      ),
    );

    return MaterialApp(
      title: 'DataSaverPro',
      debugShowCheckedModeBanner: false,
      themeMode: themeMode,
      locale: _locale.languageCode == 'mg' ? const Locale('en') : _locale,
      supportedLocales: const [Locale('fr'), Locale('en')],
      localizationsDelegates: const [
        GlobalMaterialLocalizations.delegate,
        GlobalWidgetsLocalizations.delegate,
        GlobalCupertinoLocalizations.delegate,
      ],
      builder: (context, child) =>
          AppLocaleScope(locale: _locale, child: child!),
      theme: light,
      darkTheme: dark,
      home: MainShell(
        onThemeChanged: (mode) => setState(() => themeMode = mode),
        settings: _settings,
        settingsError: _settingsError,
        onSettingsChanged: _saveSettings,
      ),
    );
  }
}

class MainShell extends StatefulWidget {
  const MainShell({
    super.key,
    required this.onThemeChanged,
    required this.settings,
    required this.settingsError,
    required this.onSettingsChanged,
  });

  final ValueChanged<ThemeMode> onThemeChanged;
  final DeviceSettings settings;
  final String? settingsError;
  final Future<SettingsSaveResult> Function(DeviceSettings) onSettingsChanged;

  @override
  State<MainShell> createState() => _MainShellState();
}

class _MainShellState extends State<MainShell> {
  int index = 0;
  final List<bool> _visitedTabs = [true, false, false, false, false];

  @override
  Widget build(BuildContext context) {
    final pages = [
      _visitedTabs[0]
          ? DashboardScreen(settings: widget.settings, isActive: index == 0)
          : const SizedBox.shrink(),
      _visitedTabs[1]
          ? ApplicationsScreen(isActive: index == 1)
          : const SizedBox.shrink(),
      _visitedTabs[2]
          ? DataSaverScreen(isActive: index == 2)
          : const SizedBox.shrink(),
      _visitedTabs[3]
          ? StatisticsScreen(isActive: index == 3)
          : const SizedBox.shrink(),
      _visitedTabs[4]
          ? SettingsScreen(
              settings: widget.settings,
              settingsError: widget.settingsError,
              onThemeChanged: widget.onThemeChanged,
              onSettingsChanged: widget.onSettingsChanged,
            )
          : const SizedBox.shrink(),
    ];

    return Scaffold(
      body: IndexedStack(index: index, children: pages),
      bottomNavigationBar: DecoratedBox(
        decoration: BoxDecoration(
          border: Border(
            top: BorderSide(
              color: Theme.of(context).dividerColor.withValues(alpha: 0.08),
            ),
          ),
        ),
        child: NavigationBar(
          height: 72,
          selectedIndex: index,
          onDestinationSelected: (value) => setState(() {
            index = value;
            _visitedTabs[value] = true;
          }),
          destinations: [
            NavigationDestination(
              icon: Icon(Icons.grid_view_outlined),
              selectedIcon: Icon(Icons.grid_view_rounded),
              label: context.tr('navOverview'),
            ),
            NavigationDestination(
              icon: Icon(Icons.apps_outlined),
              selectedIcon: Icon(Icons.apps_rounded),
              label: context.tr('navApps'),
            ),
            NavigationDestination(
              icon: Icon(Icons.shield_outlined),
              selectedIcon: Icon(Icons.shield_rounded),
              label: context.tr('navFirewall'),
            ),
            NavigationDestination(
              icon: Icon(Icons.auto_graph_outlined),
              selectedIcon: Icon(Icons.auto_graph),
              label: context.tr('navAnalytics'),
            ),
            NavigationDestination(
              icon: Icon(Icons.tune_outlined),
              selectedIcon: Icon(Icons.tune),
              label: context.tr('navSettings'),
            ),
          ],
        ),
      ),
    );
  }
}

class PageHeader extends StatelessWidget {
  const PageHeader({
    super.key,
    required this.title,
    this.subtitle,
    this.action,
  });

  final String title;
  final String? subtitle;
  final Widget? action;

  @override
  Widget build(BuildContext context) {
    return Row(
      crossAxisAlignment: CrossAxisAlignment.start,
      children: [
        Expanded(
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              Text(
                title,
                style: Theme.of(context).textTheme.headlineSmall?.copyWith(
                  fontWeight: FontWeight.w800,
                  letterSpacing: -0.6,
                ),
              ),
              subtitle == null
                  ? const SizedBox.shrink()
                  : Padding(
                      padding: const EdgeInsets.only(top: 5),
                      child: Text(
                        subtitle!,
                        style: Theme.of(context).textTheme.bodyMedium?.copyWith(
                          color: Theme.of(context).colorScheme.outline,
                        ),
                      ),
                    ),
            ],
          ),
        ),
        action == null ? const SizedBox.shrink() : action!,
      ],
    );
  }
}

class DashboardScreen extends StatefulWidget {
  const DashboardScreen({
    super.key,
    required this.settings,
    required this.isActive,
  });

  final DeviceSettings settings;
  final bool isActive;

  @override
  State<DashboardScreen> createState() => _DashboardScreenState();
}

class _DashboardScreenState extends State<DashboardScreen>
    with WidgetsBindingObserver {
  String period = 'period24Hours';
  Map<Object?, Object?>? usage;
  Map<Object?, Object?>? bundleUsage;
  Map<Object?, Object?>? dailyUsage;
  Map<Object?, Object?>? weeklyUsage;
  String? usageError;
  String dataSaverStatus = 'unknown';
  Timer? refreshTimer;
  bool refreshing = false;

  @override
  void didUpdateWidget(covariant DashboardScreen oldWidget) {
    super.didUpdateWidget(oldWidget);
    if (!oldWidget.isActive && widget.isActive) _refresh();
    if (oldWidget.isActive != widget.isActive) _startRefreshTimer();
    if (oldWidget.settings.bundleStartTimeMillis !=
            widget.settings.bundleStartTimeMillis ||
        oldWidget.settings.bundleDurationMillis !=
            widget.settings.bundleDurationMillis) {
      _loadUsage();
      _loadBundleUsage();
    }
  }

  DateTime _bundleStart(DateTime now) {
    final configuredStart = widget.settings.bundleStartTimeMillis;
    if (configuredStart <= 0) return DateTime(now.year, now.month);
    final start = DateTime.fromMillisecondsSinceEpoch(configuredStart);
    if (start.isAfter(now)) return start;
    final duration = widget.settings.bundleDurationMillis;
    if (duration <= 0) return start;
    final cycles = now.difference(start).inMilliseconds ~/ duration;
    return start.add(Duration(milliseconds: cycles * duration));
  }

  @override
  void initState() {
    super.initState();
    WidgetsBinding.instance.addObserver(this);
    _refresh();
    _loadDataSaverState();
    _startRefreshTimer();
  }

  void _startRefreshTimer() {
    refreshTimer?.cancel();
    if (widget.isActive) {
      refreshTimer = Timer.periodic(
        const Duration(minutes: 1),
        (_) => _refresh(),
      );
    }
  }

  @override
  void dispose() {
    refreshTimer?.cancel();
    WidgetsBinding.instance.removeObserver(this);
    super.dispose();
  }

  @override
  void didChangeAppLifecycleState(AppLifecycleState state) {
    if (state == AppLifecycleState.resumed) {
      _refresh();
      _startRefreshTimer();
    } else if (state == AppLifecycleState.paused) {
      refreshTimer?.cancel();
    }
  }

  Future<void> _loadDataSaverState() async {
    try {
      final status = await AndroidDevice.getDataSaverStatus();
      if (mounted) setState(() => dataSaverStatus = status);
    } on Exception {
      // The usage summary remains available if firewall state cannot be read.
    }
  }

  Future<void> _loadUsage() async {
    final now = DateTime.now();
    final start = switch (period) {
      'period12Hours' => now.subtract(const Duration(hours: 12)),
      'period24Hours' => now.subtract(const Duration(hours: 24)),
      'periodWeek' => DateTime(
        now.year,
        now.month,
        now.day - (now.weekday - 1),
      ),
      'periodMonth' => DateTime(now.year, now.month),
      _ => _bundleStart(now),
    };
    try {
      final result = await AndroidDevice.getUsageSnapshot(
        startTimeMillis: start.millisecondsSinceEpoch,
        endTimeMillis: now.millisecondsSinceEpoch,
      );
      if (!mounted) return;
      setState(() {
        usage = result;
        usageError = null;
      });
    } on Exception catch (exception) {
      if (!context.mounted) return;
      setState(() => usageError = exception.toString());
    }
  }

  Future<void> _refresh() async {
    if (refreshing) return;
    refreshing = true;
    try {
      await Future.wait([
        _loadUsage(),
        _loadBundleUsage(),
        _loadWarningUsage(),
        _loadDataSaverState(),
      ]);
    } finally {
      refreshing = false;
    }
  }

  Future<void> _loadBundleUsage() async {
    final now = DateTime.now();
    try {
      final result = await AndroidDevice.getUsageSnapshot(
        startTimeMillis: _bundleStart(now).millisecondsSinceEpoch,
        endTimeMillis: now.millisecondsSinceEpoch,
      );
      if (mounted) setState(() => bundleUsage = result);
    } on Exception catch (exception) {
      if (mounted) setState(() => usageError = exception.toString());
    }
  }

  Future<void> _loadWarningUsage() async {
    final now = DateTime.now();
    final dayStart = DateTime(now.year, now.month, now.day);
    final weekStart = DateTime(
      now.year,
      now.month,
      now.day - (now.weekday - 1),
    );
    try {
      final snapshots = await Future.wait([
        AndroidDevice.getUsageSnapshot(
          startTimeMillis: dayStart.millisecondsSinceEpoch,
          endTimeMillis: now.millisecondsSinceEpoch,
        ),
        AndroidDevice.getUsageSnapshot(
          startTimeMillis: weekStart.millisecondsSinceEpoch,
          endTimeMillis: now.millisecondsSinceEpoch,
        ),
      ]);
      if (!mounted) return;
      setState(() {
        dailyUsage = snapshots[0];
        weeklyUsage = snapshots[1];
      });
    } on Exception catch (exception) {
      if (mounted) setState(() => usageError = exception.toString());
    }
  }

  int _bundleUsageValue(String key) =>
      (bundleUsage?[key] as num?)?.toInt() ?? -1;

  int _usageValue(String key) => (usage?[key] as num?)?.toInt() ?? -1;

  List<String> _usageWarnings(BuildContext context) {
    final warnings = <String>[];
    final bundle = _bundleUsageValue('mobileBytes');
    final daily = (dailyUsage?['mobileBytes'] as num?)?.toInt() ?? -1;
    final weekly = (weeklyUsage?['mobileBytes'] as num?)?.toInt() ?? -1;
    if (widget.settings.allowanceBytes > 0 &&
        bundle >= widget.settings.allowanceBytes * 0.8) {
      warnings.add(context.tr('bundleWarning'));
    }
    if (widget.settings.dailyLimitBytes > 0 &&
        daily >= widget.settings.dailyLimitBytes * 0.8) {
      warnings.add(context.tr('dailyWarning'));
    }
    if (widget.settings.weeklyLimitBytes > 0 &&
        weekly >= widget.settings.weeklyLimitBytes * 0.8) {
      warnings.add(context.tr('weeklyWarning'));
    }
    return warnings;
  }

  @override
  Widget build(BuildContext context) {
    final isDark = Theme.of(context).brightness == Brightness.dark;
    final usageWarnings = _usageWarnings(context);
    return SafeArea(
      child: RefreshIndicator(
        onRefresh: _refresh,
        child: CustomScrollView(
          physics: const AlwaysScrollableScrollPhysics(
            parent: BouncingScrollPhysics(),
          ),
          slivers: [
            SliverPadding(
              padding: const EdgeInsets.fromLTRB(20, 18, 20, 0),
              sliver: SliverList(
                delegate: SliverChildListDelegate([
                  PageHeader(
                    title: context.tr('greeting'),
                    subtitle: context.tr('dashboardSubtitle'),
                    action: IconButton(
                      tooltip: context.tr('refresh'),
                      onPressed: _refresh,
                      icon: const Icon(Icons.refresh_rounded),
                      style: IconButton.styleFrom(
                        backgroundColor: Theme.of(context).cardTheme.color,
                        fixedSize: const Size(46, 46),
                        shape: RoundedRectangleBorder(
                          borderRadius: BorderRadius.circular(15),
                        ),
                      ),
                    ),
                  ),
                  const SizedBox(height: 20),
                  Container(
                    padding: const EdgeInsets.fromLTRB(20, 20, 20, 18),
                    decoration: BoxDecoration(
                      gradient: const LinearGradient(
                        colors: [Color(0xFF5B5BD6), Color(0xFF7C5CFC)],
                        begin: Alignment.topLeft,
                        end: Alignment.bottomRight,
                      ),
                      borderRadius: BorderRadius.circular(26),
                      boxShadow: [
                        BoxShadow(
                          color: _indigo.withValues(alpha: 0.28),
                          blurRadius: 24,
                          offset: const Offset(0, 12),
                        ),
                      ],
                    ),
                    child: Column(
                      crossAxisAlignment: CrossAxisAlignment.start,
                      children: [
                        Row(
                          children: [
                            Container(
                              width: 42,
                              height: 42,
                              decoration: BoxDecoration(
                                color: Colors.white.withValues(alpha: 0.15),
                                borderRadius: BorderRadius.circular(14),
                              ),
                              child: const Icon(
                                Icons.shield_rounded,
                                color: Colors.white,
                              ),
                            ),
                            const SizedBox(width: 12),
                            Expanded(
                              child: Column(
                                crossAxisAlignment: CrossAxisAlignment.start,
                                children: [
                                  Text(
                                    'DataSaverPro',
                                    style: TextStyle(
                                      color: Colors.white,
                                      fontWeight: FontWeight.w800,
                                      fontSize: 17,
                                    ),
                                  ),
                                  SizedBox(height: 3),
                                  Text(
                                    context.tr(
                                      'dataSaverStatus_$dataSaverStatus',
                                    ),
                                    style: TextStyle(
                                      color: Colors.white70,
                                      fontSize: 12,
                                    ),
                                  ),
                                ],
                              ),
                            ),
                            Container(
                              width: 48,
                              height: 28,
                              padding: const EdgeInsets.all(3),
                              decoration: BoxDecoration(
                                color: Colors.white,
                                borderRadius: BorderRadius.circular(20),
                              ),
                              child: Align(
                                alignment: dataSaverStatus == 'restricted'
                                    ? Alignment.centerRight
                                    : Alignment.centerLeft,
                                child: Container(
                                  width: 22,
                                  height: 22,
                                  decoration: BoxDecoration(
                                    color: dataSaverStatus == 'restricted'
                                        ? _green
                                        : Colors.blueGrey,
                                    shape: BoxShape.circle,
                                  ),
                                  child: Icon(
                                    dataSaverStatus == 'restricted'
                                        ? Icons.check
                                        : Icons.pause,
                                    size: 14,
                                    color: Colors.white,
                                  ),
                                ),
                              ),
                            ),
                          ],
                        ),
                        const SizedBox(height: 22),
                        Text(
                          usage == null
                              ? '…'
                              : formatDataBytes(
                                  _usageValue('mobileBytes') +
                                      _usageValue('wifiBytes'),
                                ),
                          style: const TextStyle(
                            color: Colors.white,
                            fontSize: 38,
                            height: 1,
                            fontWeight: FontWeight.w800,
                            letterSpacing: -1.5,
                          ),
                        ),
                        const SizedBox(height: 6),
                        Text(
                          '${context.tr('totalUsed')} · ${context.tr(period)}',
                          style: TextStyle(color: Colors.white70),
                        ),
                        if (usage?['usageAccess'] == false)
                          Align(
                            alignment: Alignment.centerLeft,
                            child: TextButton.icon(
                              onPressed: AndroidDevice.openUsageAccessSettings,
                              icon: const Icon(Icons.lock_open_rounded),
                              label: Text(context.tr('grantAccess')),
                            ),
                          ),
                        const SizedBox(height: 18),
                        Text(
                          usageError ??
                              (usage?['usageAccess'] == false
                                  ? context.tr('usageAccess')
                                  : context.tr('liveDeviceStats')),
                          style: const TextStyle(
                            color: Colors.white70,
                            fontSize: 12,
                          ),
                        ),
                      ],
                    ),
                  ),
                  const SizedBox(height: 18),
                  SingleChildScrollView(
                    scrollDirection: Axis.horizontal,
                    physics: const BouncingScrollPhysics(),
                    child: Row(
                      children: [
                        for (final value in [
                          'period12Hours',
                          'period24Hours',
                          'periodWeek',
                          'periodMonth',
                          'periodBundle',
                        ])
                          Padding(
                            padding: const EdgeInsets.only(right: 8),
                            child: ChoiceChip(
                              label: Text(context.tr(value)),
                              selected: period == value,
                              selectedColor: _indigo,
                              labelStyle: TextStyle(
                                color: period == value
                                    ? Colors.white
                                    : Theme.of(context).colorScheme.onSurface,
                                fontWeight: FontWeight.w700,
                                fontSize: 12,
                              ),
                              side: BorderSide.none,
                              shape: RoundedRectangleBorder(
                                borderRadius: BorderRadius.circular(12),
                              ),
                              onSelected: (_) {
                                setState(() => period = value);
                                _loadUsage();
                              },
                            ),
                          ),
                      ],
                    ),
                  ),
                  const SizedBox(height: 12),
                  if (usageWarnings.isNotEmpty)
                    Card(
                      color: Theme.of(context).colorScheme.errorContainer,
                      child: Padding(
                        padding: const EdgeInsets.all(16),
                        child: Column(
                          crossAxisAlignment: CrossAxisAlignment.start,
                          children: [
                            for (final warning in usageWarnings)
                              Padding(
                                padding: const EdgeInsets.only(bottom: 6),
                                child: Row(
                                  children: [
                                    Icon(
                                      Icons.warning_amber_rounded,
                                      color: Theme.of(context)
                                          .colorScheme
                                          .onErrorContainer,
                                    ),
                                    const SizedBox(width: 10),
                                    Expanded(
                                      child: Text(
                                        warning,
                                        style: TextStyle(
                                          color: Theme.of(context)
                                              .colorScheme
                                              .onErrorContainer,
                                          fontWeight: FontWeight.w700,
                                        ),
                                      ),
                                    ),
                                  ],
                                ),
                              ),
                          ],
                        ),
                      ),
                    ),
                  if (usageWarnings.isNotEmpty) const SizedBox(height: 12),
                  Row(
                    children: [
                      Expanded(
                        child: _UsageCard(
                          label: context.tr('mobileData'),
                          value: formatDataBytes(_usageValue('mobileBytes')),
                          icon: Icons.signal_cellular_alt_rounded,
                          color: const Color(0xFFEF7A64),
                          change: '',
                          isDark: isDark,
                        ),
                      ),
                      const SizedBox(width: 12),
                      Expanded(
                        child: _UsageCard(
                          label: context.tr('wifiData'),
                          value: formatDataBytes(_usageValue('wifiBytes')),
                          icon: Icons.wifi_rounded,
                          color: const Color(0xFF4F46E5),
                          change: '',
                          isDark: isDark,
                        ),
                      ),
                    ],
                  ),
                  const SizedBox(height: 12),
                  Card(
                    child: Padding(
                      padding: const EdgeInsets.all(18),
                      child: Column(
                        crossAxisAlignment: CrossAxisAlignment.start,
                        children: [
                          Row(
                            children: [
                              Container(
                                width: 38,
                                height: 38,
                                decoration: BoxDecoration(
                                  color: const Color(0xFFFFF3E8),
                                  borderRadius: BorderRadius.circular(12),
                                ),
                                child: const Icon(
                                  Icons.account_balance_wallet_outlined,
                                  color: Color(0xFFF59E0B),
                                ),
                              ),
                              const SizedBox(width: 12),
                              Expanded(
                                child: Text(
                                  context.tr('remainingBundle'),
                                  style: TextStyle(
                                    fontWeight: FontWeight.w800,
                                    fontSize: 15,
                                  ),
                                ),
                              ),
                              Text(
                                bundleUsage == null
                                    ? '…'
                                    : formatDataBytes(
                                        _bundleUsageValue('mobileBytes') < 0
                                            ? -1
                                            : (widget.settings.allowanceBytes -
                                                      _bundleUsageValue(
                                                        'mobileBytes',
                                                      ))
                                                  .clamp(
                                                    0,
                                                    widget
                                                        .settings
                                                        .allowanceBytes,
                                                  )
                                                  .toInt(),
                                      ),
                                style: const TextStyle(
                                  color: _indigo,
                                  fontWeight: FontWeight.w800,
                                  fontSize: 16,
                                ),
                              ),
                            ],
                          ),
                          const SizedBox(height: 16),
                          Text(
                            '${context.tr('mobileData')} ${formatDataBytes(_bundleUsageValue('mobileBytes'))} / ${formatDataBytes(widget.settings.allowanceBytes)}',
                          ),
                        ],
                      ),
                    ),
                  ),
                  const SizedBox(height: 20),
                ]),
              ),
            ),
          ],
        ),
      ),
    );
  }
}

class _UsageCard extends StatelessWidget {
  const _UsageCard({
    required this.label,
    required this.value,
    required this.icon,
    required this.color,
    required this.change,
    required this.isDark,
  });

  final String label;
  final String value;
  final IconData icon;
  final Color color;
  final String change;
  final bool isDark;

  @override
  Widget build(BuildContext context) {
    return Card(
      child: Padding(
        padding: const EdgeInsets.all(16),
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            Container(
              width: 36,
              height: 36,
              decoration: BoxDecoration(
                color: color.withValues(alpha: 0.12),
                borderRadius: BorderRadius.circular(11),
              ),
              child: Icon(icon, color: color, size: 19),
            ),
            const SizedBox(height: 14),
            Text(
              label,
              style: TextStyle(
                color: Theme.of(context).colorScheme.outline,
                fontSize: 12,
                fontWeight: FontWeight.w600,
              ),
            ),
            const SizedBox(height: 5),
            Row(
              children: [
                Expanded(
                  child: Text(
                    value,
                    style: const TextStyle(
                      fontSize: 19,
                      fontWeight: FontWeight.w800,
                      letterSpacing: -0.5,
                    ),
                  ),
                ),
                Text(
                  change,
                  style: TextStyle(
                    color: change.startsWith('-')
                        ? _green
                        : const Color(0xFFEF7A64),
                    fontSize: 11,
                    fontWeight: FontWeight.w700,
                  ),
                ),
              ],
            ),
          ],
        ),
      ),
    );
  }
}

class ApplicationsScreen extends StatefulWidget {
  const ApplicationsScreen({super.key, required this.isActive});

  final bool isActive;

  @override
  State<ApplicationsScreen> createState() => _ApplicationsScreenState();
}

class _ApplicationsScreenState extends State<ApplicationsScreen>
    with WidgetsBindingObserver {
  String sort = 'Usage';
  String query = '';
  List<DeviceApp> apps = [];
  bool loading = true;
  bool usageAccess = false;
  bool refreshingApps = false;
  String? error;
  Timer? refreshTimer;

  @override
  void didUpdateWidget(covariant ApplicationsScreen oldWidget) {
    super.didUpdateWidget(oldWidget);
    if (oldWidget.isActive != widget.isActive) _updateRefreshTimer();
  }

  void _updateRefreshTimer() {
    refreshTimer?.cancel();
    if (widget.isActive) {
      _loadApps();
      refreshTimer = Timer.periodic(
        const Duration(minutes: 1),
        (_) => _loadApps(),
      );
    }
  }

  @override
  void initState() {
    super.initState();
    WidgetsBinding.instance.addObserver(this);
    _updateRefreshTimer();
  }

  @override
  void dispose() {
    refreshTimer?.cancel();
    WidgetsBinding.instance.removeObserver(this);
    super.dispose();
  }

  @override
  void didChangeAppLifecycleState(AppLifecycleState state) {
    if (state == AppLifecycleState.resumed) {
      _updateRefreshTimer();
    } else if (state == AppLifecycleState.paused) {
      refreshTimer?.cancel();
    }
  }

  Future<void> _loadApps() async {
    if (refreshingApps) return;
    refreshingApps = true;
    try {
      final hasAccess = await AndroidDevice.hasUsageAccess();
      final now = DateTime.now();
      final start = DateTime(now.year, now.month).millisecondsSinceEpoch;
      final loaded = await AndroidDevice.getInstalledApps(
        startTimeMillis: start,
        endTimeMillis: now.millisecondsSinceEpoch,
      );
      if (!mounted) return;
      setState(() {
        usageAccess = hasAccess;
        apps = loaded;
        loading = false;
        error = null;
      });
    } on Exception catch (exception) {
      if (!mounted) return;
      setState(() {
        loading = false;
        error = exception.toString();
      });
    } finally {
      refreshingApps = false;
    }
  }

  Future<void> _showDataSavingGuide(DeviceApp app) async {
    final guideKey = dataSaverGuideKey(app);
    await showDialog<void>(
      context: context,
      builder: (dialogContext) => AlertDialog(
        title: Text('${context.tr('saveDataIn')} ${app.name}'),
        content: SingleChildScrollView(
          child: Column(
            mainAxisSize: MainAxisSize.min,
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              Text(context.tr(guideKey)),
              const SizedBox(height: 14),
              Text(
                context.tr('appGuideBackground'),
                style: TextStyle(color: Theme.of(context).colorScheme.outline),
              ),
              const SizedBox(height: 8),
              Text(
                context.tr('appGuideLimit'),
                style: TextStyle(color: Theme.of(context).colorScheme.outline),
              ),
            ],
          ),
        ),
        actions: [
          TextButton(
            onPressed: () => Navigator.pop(dialogContext),
            child: Text(context.tr('cancel')),
          ),
          TextButton.icon(
            onPressed: () async {
              Navigator.pop(dialogContext);
              final messenger = ScaffoldMessenger.of(context);
              try {
                await AndroidDevice.openAppDataSettings(app.packageName);
              } on Exception catch (exception) {
                if (!mounted) return;
                messenger.showSnackBar(
                  SnackBar(content: Text(exception.toString())),
                );
              }
            },
            icon: const Icon(Icons.settings_outlined),
            label: Text(context.tr('androidSettings')),
          ),
          FilledButton.icon(
            onPressed: () async {
              Navigator.pop(dialogContext);
              final messenger = ScaffoldMessenger.of(context);
              try {
                await AndroidDevice.openApp(app.packageName);
              } on Exception catch (exception) {
                if (!mounted) return;
                messenger.showSnackBar(
                  SnackBar(content: Text(exception.toString())),
                );
              }
            },
            icon: const Icon(Icons.open_in_new_rounded),
            label: Text(context.tr('openApp')),
          ),
        ],
      ),
    );
  }

  @override
  Widget build(BuildContext context) {
    var filtered = apps
        .where((app) => app.name.toLowerCase().contains(query.toLowerCase()))
        .toList();
    if (sort == 'Name') {
      filtered.sort(
        (a, b) => a.name.toLowerCase().compareTo(b.name.toLowerCase()),
      );
    } else {
      filtered.sort((a, b) => b.totalBytes.compareTo(a.totalBytes));
    }

    return SafeArea(
      child: RefreshIndicator(
        onRefresh: _loadApps,
        child: ListView(
          padding: const EdgeInsets.fromLTRB(20, 18, 20, 24),
          physics: const AlwaysScrollableScrollPhysics(
            parent: BouncingScrollPhysics(),
          ),
          children: [
            PageHeader(
              title: context.tr('applications'),
              subtitle: context.tr('applicationsSubtitle'),
              action: IconButton(
                tooltip: context.tr('refresh'),
                onPressed: loading ? null : _loadApps,
                icon: const Icon(Icons.refresh_rounded),
              ),
            ),
            const SizedBox(height: 18),
            Card(
              child: ListTile(
                leading: const Icon(Icons.cell_tower_rounded, color: _indigo),
                title: Text(context.tr('dataSaverHow')),
                subtitle: Text(context.tr('dataSaverHowDetails')),
              ),
            ),
            const SizedBox(height: 10),
            TextField(
              onChanged: (value) => setState(() => query = value),
              decoration: InputDecoration(
                hintText: context.tr('searchApps'),
                prefixIcon: const Icon(Icons.search_rounded),
                filled: true,
                fillColor: Theme.of(context).cardTheme.color,
                border: OutlineInputBorder(
                  borderRadius: BorderRadius.circular(16),
                  borderSide: BorderSide.none,
                ),
              ),
            ),
            const SizedBox(height: 14),
            SegmentedButton<String>(
              segments: [
                ButtonSegment(
                  value: 'Usage',
                  label: Text(context.tr('usage')),
                  icon: Icon(Icons.bar_chart_rounded),
                ),
                ButtonSegment(
                  value: 'Name',
                  label: Text(context.tr('name')),
                  icon: Icon(Icons.sort_by_alpha_rounded),
                ),
              ],
              selected: {sort},
              onSelectionChanged: (value) => setState(() => sort = value.first),
            ),
            const SizedBox(height: 14),
            if (!usageAccess)
              Card(
                child: ListTile(
                  leading: const Icon(
                    Icons.info_outline_rounded,
                    color: _indigo,
                  ),
                  title: Text(context.tr('usageAccess')),
                  trailing: TextButton(
                    onPressed: AndroidDevice.openUsageAccessSettings,
                    child: Text(context.tr('grantAccess')),
                  ),
                ),
              ),
            if (error != null)
              Card(
                child: ListTile(
                  leading: const Icon(Icons.error_outline, color: Colors.red),
                  title: Text(error!),
                  trailing: IconButton(
                    onPressed: _loadApps,
                    icon: const Icon(Icons.refresh_rounded),
                  ),
                ),
              ),
            if (loading) const LinearProgressIndicator(),
            if (!loading && error == null && filtered.isEmpty)
              Padding(
                padding: const EdgeInsets.all(24),
                child: Center(child: Text(context.tr('noAppsFound'))),
              ),
            for (final app in filtered)
              Card(
                margin: const EdgeInsets.only(bottom: 10),
                child: ListTile(
                  contentPadding: const EdgeInsets.symmetric(
                    horizontal: 14,
                    vertical: 8,
                  ),
                  leading: Container(
                    width: 46,
                    height: 46,
                    decoration: BoxDecoration(
                      color: _indigo.withValues(alpha: 0.12),
                      borderRadius: BorderRadius.circular(14),
                    ),
                    child: const Icon(Icons.android_rounded, color: _indigo),
                  ),
                  title: Text(
                    app.name,
                    style: const TextStyle(fontWeight: FontWeight.w800),
                  ),
                  subtitle: Text(
                    '${context.tr('mobileData')}: ${usageAccess ? formatDataBytes(app.mobileBytes) : '—'} · ${context.tr('wifiData')}: ${usageAccess ? formatDataBytes(app.wifiBytes) : '—'}${app.systemApp ? ' · ${context.tr('systemApp')}' : ''}',
                    style: TextStyle(
                      color: Theme.of(context).colorScheme.outline,
                    ),
                  ),
                  trailing: Row(
                    mainAxisSize: MainAxisSize.min,
                    children: [
                      IconButton(
                        tooltip: context.tr('saveData'),
                        onPressed: () => _showDataSavingGuide(app),
                        icon: const Icon(Icons.energy_savings_leaf_outlined),
                      ),
                      IconButton(
                        tooltip: context.tr('backgroundDataSettings'),
                        onPressed: () async {
                          try {
                            await AndroidDevice.openAppDataSettings(
                              app.packageName,
                            );
                          } on Exception catch (exception) {
                            if (!context.mounted) return;
                            ScaffoldMessenger.of(context).showSnackBar(
                              SnackBar(content: Text(exception.toString())),
                            );
                          }
                        },
                        icon: const Icon(Icons.settings_outlined),
                      ),
                    ],
                  ),
                ),
              ),
          ],
        ),
      ),
    );
  }
}

class DataSaverScreen extends StatefulWidget {
  const DataSaverScreen({super.key, required this.isActive});

  final bool isActive;

  @override
  State<DataSaverScreen> createState() => _DataSaverScreenState();
}

class _DataSaverScreenState extends State<DataSaverScreen>
    with WidgetsBindingObserver {
  bool loading = true;
  String status = 'unknown';
  String? error;

  @override
  void initState() {
    super.initState();
    WidgetsBinding.instance.addObserver(this);
    _loadDataSaverStatus();
  }

  @override
  void dispose() {
    WidgetsBinding.instance.removeObserver(this);
    super.dispose();
  }

  @override
  void didChangeAppLifecycleState(AppLifecycleState state) {
    if (state == AppLifecycleState.resumed) _loadDataSaverStatus();
  }

  Future<void> _loadDataSaverStatus() async {
    try {
      final result = await AndroidDevice.getDataSaverStatus();
      if (!mounted) return;
      setState(() {
        status = result;
        loading = false;
        error = null;
      });
    } on Exception catch (exception) {
      if (!mounted) return;
      setState(() {
        loading = false;
        error = exception.toString();
      });
    }
  }

  Future<void> _openDataSaverSettings() async {
    setState(() {
      loading = true;
      error = null;
    });
    try {
      await AndroidDevice.openDataSaverSettings();
    } on Exception catch (exception) {
      if (!mounted) return;
      setState(() {
        loading = false;
        error = exception.toString();
      });
      ScaffoldMessenger.of(context)
          .showSnackBar(SnackBar(content: Text(exception.toString())));
    }
  }

  @override
  void didUpdateWidget(covariant DataSaverScreen oldWidget) {
    super.didUpdateWidget(oldWidget);
    if (!oldWidget.isActive && widget.isActive) _loadDataSaverStatus();
  }

  @override
  Widget build(BuildContext context) {
    return SafeArea(
      child: RefreshIndicator(
        onRefresh: _loadDataSaverStatus,
        child: ListView(
          padding: const EdgeInsets.fromLTRB(20, 18, 20, 24),
          physics: const AlwaysScrollableScrollPhysics(
            parent: BouncingScrollPhysics(),
          ),
          children: [
            PageHeader(
              title: context.tr('dataSaver'),
              subtitle: context.tr('dataSaverSubtitle'),
              action: IconButton(
                tooltip: context.tr('refresh'),
                onPressed: loading ? null : _loadDataSaverStatus,
                icon: const Icon(Icons.refresh_rounded),
              ),
            ),
            const SizedBox(height: 18),
            Card(
              child: Padding(
                padding: const EdgeInsets.all(18),
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    Row(
                      children: [
                        const Icon(Icons.data_saver_on_rounded, color: _indigo),
                        const SizedBox(width: 10),
                        Expanded(
                          child: Text(
                            context.tr('androidDataSaver'),
                            style: const TextStyle(
                              fontSize: 17,
                              fontWeight: FontWeight.w800,
                            ),
                          ),
                        ),
                        if (loading)
                          const SizedBox(
                            width: 18,
                            height: 18,
                            child: CircularProgressIndicator(strokeWidth: 2),
                          )
                        else
                          Icon(
                            status == 'restricted'
                                ? Icons.check_circle_rounded
                                : Icons.info_outline_rounded,
                            color: status == 'restricted' ? _green : _indigo,
                          ),
                      ],
                    ),
                    const SizedBox(height: 10),
                    Text(
                      context.tr('dataSaverStatus_$status'),
                      style: TextStyle(
                        color: Theme.of(context).colorScheme.outline,
                      ),
                    ),
                    if (error != null) ...[
                      const SizedBox(height: 8),
                      Text(
                        error!,
                        style: TextStyle(
                          color: Theme.of(context).colorScheme.error,
                        ),
                      ),
                    ],
                    const SizedBox(height: 16),
                    SizedBox(
                      width: double.infinity,
                      child: FilledButton.icon(
                        onPressed: loading ? null : _openDataSaverSettings,
                        icon: const Icon(Icons.settings_rounded),
                        label: Text(context.tr('openAndroidDataSaver')),
                      ),
                    ),
                  ],
                ),
              ),
            ),
            const SizedBox(height: 12),
            Card(
              child: ListTile(
                leading: const Icon(Icons.info_outline_rounded),
                title: Text(context.tr('dataSaverLimitTitle')),
                subtitle: Text(context.tr('dataSaverLimitDetails')),
              ),
            ),
            const SizedBox(height: 12),
            PageHeader(
              title: context.tr('backgroundDataSettings'),
              subtitle: context.tr('backgroundDataSettingsDetails'),
            ),
            const SizedBox(height: 8),
            Card(
              child: ListTile(
                leading: const Icon(Icons.apps_rounded, color: _indigo),
                title: Text(context.tr('managePerAppData')),
                subtitle: Text(context.tr('managePerAppDataDetails')),
              ),
            ),
          ],
        ),
      ),
    );
  }
}

class StatisticsScreen extends StatefulWidget {
  const StatisticsScreen({super.key, required this.isActive});

  final bool isActive;

  @override
  State<StatisticsScreen> createState() => _StatisticsScreenState();
}

class _StatisticsScreenState extends State<StatisticsScreen>
    with WidgetsBindingObserver {
  String period = 'Daily';
  Map<Object?, Object?>? usage;
  String? error;

  @override
  void didUpdateWidget(covariant StatisticsScreen oldWidget) {
    super.didUpdateWidget(oldWidget);
    if (!oldWidget.isActive && widget.isActive) _loadUsage();
  }

  @override
  void initState() {
    super.initState();
    WidgetsBinding.instance.addObserver(this);
    _loadUsage();
  }

  @override
  void dispose() {
    WidgetsBinding.instance.removeObserver(this);
    super.dispose();
  }

  @override
  void didChangeAppLifecycleState(AppLifecycleState state) {
    if (state == AppLifecycleState.resumed) _loadUsage();
  }

  Future<void> _loadUsage() async {
    final now = DateTime.now();
    final start = switch (period) {
      'Weekly' => DateTime(now.year, now.month, now.day - (now.weekday - 1)),
      'Monthly' => DateTime(now.year, now.month),
      _ => DateTime(now.year, now.month, now.day),
    };
    try {
      final result = await AndroidDevice.getUsageSnapshot(
        startTimeMillis: start.millisecondsSinceEpoch,
        endTimeMillis: now.millisecondsSinceEpoch,
      );
      if (!mounted) return;
      setState(() {
        usage = result;
        error = null;
      });
    } on Exception catch (exception) {
      if (!mounted) return;
      setState(() => error = exception.toString());
    }
  }

  Future<void> _refresh() => _loadUsage();

  int _usageValue(String key) => (usage?[key] as num?)?.toInt() ?? -1;

  @override
  Widget build(BuildContext context) {
    return SafeArea(
      child: RefreshIndicator(
        onRefresh: _refresh,
        child: ListView(
          padding: const EdgeInsets.fromLTRB(20, 18, 20, 24),
          physics: const AlwaysScrollableScrollPhysics(
            parent: BouncingScrollPhysics(),
          ),
          children: [
            PageHeader(
              title: context.tr('navAnalytics'),
              subtitle: context.tr('analyticsSubtitle'),
              action: IconButton(
                tooltip: context.tr('refresh'),
                onPressed: _refresh,
                icon: const Icon(Icons.refresh_rounded),
              ),
            ),
            const SizedBox(height: 18),
            SegmentedButton<String>(
              segments: [
                ButtonSegment(value: 'Daily', label: Text(context.tr('daily'))),
                ButtonSegment(
                  value: 'Weekly',
                  label: Text(context.tr('weekly')),
                ),
                ButtonSegment(
                  value: 'Monthly',
                  label: Text(context.tr('monthly')),
                ),
              ],
              selected: {period},
              onSelectionChanged: (value) {
                setState(() => period = value.first);
                _loadUsage();
              },
            ),
            const SizedBox(height: 14),
            Card(
              child: Padding(
                padding: const EdgeInsets.all(18),
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    Row(
                      mainAxisAlignment: MainAxisAlignment.spaceBetween,
                      children: [
                        Text(
                          context.tr('dataUsage'),
                          style: TextStyle(
                            fontSize: 16,
                            fontWeight: FontWeight.w800,
                          ),
                        ),
                      ],
                    ),
                    const SizedBox(height: 8),
                    Text(
                      usage == null
                          ? '…'
                          : formatDataBytes(
                              _usageValue('mobileBytes') +
                                  _usageValue('wifiBytes'),
                            ),
                      style: const TextStyle(
                        fontSize: 28,
                        fontWeight: FontWeight.w800,
                        letterSpacing: -1,
                      ),
                    ),
                    const SizedBox(height: 10),
                    Text(
                      error ??
                          (usage?['usageAccess'] == false
                              ? context.tr('usageAccess')
                              : context.tr('liveDeviceStats')),
                      style: TextStyle(
                        color: Theme.of(context).colorScheme.outline,
                      ),
                    ),
                  ],
                ),
              ),
            ),
            const SizedBox(height: 12),
            Row(
              children: [
                Expanded(
                  child: _SmallMetric(
                    label: context.tr('mobileData'),
                    value: formatDataBytes(_usageValue('mobileBytes')),
                    icon: Icons.speed_rounded,
                  ),
                ),
                const SizedBox(width: 12),
                Expanded(
                  child: _SmallMetric(
                    label: context.tr('wifiData'),
                    value: formatDataBytes(_usageValue('wifiBytes')),
                    icon: Icons.trending_up_rounded,
                  ),
                ),
              ],
            ),
          ],
        ),
      ),
    );
  }
}

class _SmallMetric extends StatelessWidget {
  const _SmallMetric({
    required this.label,
    required this.value,
    required this.icon,
  });

  final String label;
  final String value;
  final IconData icon;

  @override
  Widget build(BuildContext context) {
    return Card(
      child: Padding(
        padding: const EdgeInsets.all(16),
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            Icon(icon, color: _indigo),
            const SizedBox(height: 12),
            Text(
              label,
              style: TextStyle(
                color: Theme.of(context).colorScheme.outline,
                fontSize: 12,
              ),
            ),
            const SizedBox(height: 4),
            Text(
              value,
              style: const TextStyle(fontSize: 17, fontWeight: FontWeight.w800),
            ),
          ],
        ),
      ),
    );
  }
}

class ChartPainter extends CustomPainter {
  ChartPainter({required this.isDark});

  final bool isDark;

  @override
  void paint(Canvas canvas, Size size) {
    const values = [0.35, 0.52, 0.44, 0.72, 0.58, 0.84, 0.68, 0.92];
    final grid = Paint()
      ..color = isDark ? const Color(0xFF293248) : const Color(0xFFE8EAF2)
      ..strokeWidth = 1;
    for (var i = 0; i < 5; i++) {
      final y = 12 + (size.height - 36) * i / 4;
      canvas.drawLine(Offset(0, y), Offset(size.width, y), grid);
    }
    final step = size.width / (values.length - 1);
    final path = Path();
    for (var i = 0; i < values.length; i++) {
      final point = Offset(
        i * step,
        size.height - 24 - (size.height - 48) * values[i],
      );
      if (i == 0) {
        path.moveTo(point.dx, point.dy);
      } else {
        path.lineTo(point.dx, point.dy);
      }
    }
    canvas.drawPath(
      path,
      Paint()
        ..color = _indigo
        ..strokeWidth = 3
        ..style = PaintingStyle.stroke
        ..strokeCap = StrokeCap.round
        ..strokeJoin = StrokeJoin.round,
    );
    for (var i = 0; i < values.length; i++) {
      final point = Offset(
        i * step,
        size.height - 24 - (size.height - 48) * values[i],
      );
      canvas.drawCircle(
        point,
        i == values.length - 1 ? 5 : 3,
        Paint()..color = i == values.length - 1 ? _green : _indigo,
      );
    }
  }

  @override
  bool shouldRepaint(ChartPainter oldDelegate) => oldDelegate.isDark != isDark;
}

class SettingsScreen extends StatefulWidget {
  const SettingsScreen({
    super.key,
    required this.settings,
    required this.settingsError,
    required this.onThemeChanged,
    required this.onSettingsChanged,
  });

  final DeviceSettings settings;
  final String? settingsError;
  final ValueChanged<ThemeMode> onThemeChanged;
  final Future<SettingsSaveResult> Function(DeviceSettings) onSettingsChanged;

  @override
  State<SettingsScreen> createState() => _SettingsScreenState();
}

class _SettingsScreenState extends State<SettingsScreen> {
  ThemeMode theme = ThemeMode.system;
  late final TextEditingController _allowanceController = TextEditingController(
    text: (widget.settings.allowanceBytes / (1024 * 1024 * 1024))
        .toStringAsFixed(1),
  );
  late final TextEditingController _dailyLimitController =
      TextEditingController(
        text: (widget.settings.dailyLimitBytes / (1024 * 1024))
            .round()
            .toString(),
      );
  late final TextEditingController _weeklyLimitController =
      TextEditingController(
        text: (widget.settings.weeklyLimitBytes / (1024 * 1024 * 1024))
            .toStringAsFixed(1),
      );
  late String _language = widget.settings.language;
  late int _bundleDuration = widget.settings.bundleDurationMillis;

  @override
  void didUpdateWidget(covariant SettingsScreen oldWidget) {
    super.didUpdateWidget(oldWidget);
    final oldSettings = oldWidget.settings;
    final settings = widget.settings;
    if (oldSettings.allowanceBytes != settings.allowanceBytes) {
      _allowanceController.text =
          (settings.allowanceBytes / (1024 * 1024 * 1024)).toStringAsFixed(1);
    }
    if (oldSettings.dailyLimitBytes != settings.dailyLimitBytes) {
      _dailyLimitController.text = (settings.dailyLimitBytes / (1024 * 1024))
          .round()
          .toString();
    }
    if (oldSettings.weeklyLimitBytes != settings.weeklyLimitBytes) {
      _weeklyLimitController.text =
          (settings.weeklyLimitBytes / (1024 * 1024 * 1024)).toStringAsFixed(1);
    }
    if (oldSettings.language != settings.language) {
      _language = settings.language;
    }
    if (oldSettings.bundleDurationMillis != settings.bundleDurationMillis) {
      _bundleDuration = settings.bundleDurationMillis;
    }
  }

  @override
  void dispose() {
    _allowanceController.dispose();
    _dailyLimitController.dispose();
    _weeklyLimitController.dispose();
    super.dispose();
  }

  Future<void> _saveSettings({bool startBundle = false}) async {
    final allowanceGb = double.tryParse(_allowanceController.text.trim());
    final dailyMb = int.tryParse(_dailyLimitController.text.trim());
    final weeklyGb = double.tryParse(_weeklyLimitController.text.trim());
    if (allowanceGb == null ||
        allowanceGb <= 0 ||
        dailyMb == null ||
        dailyMb < 0 ||
        weeklyGb == null ||
        weeklyGb < 0) {
      _showMessage(context.tr('invalidSettings'));
      return;
    }

    final settings = widget.settings.copyWith(
      allowanceBytes: (allowanceGb * 1024 * 1024 * 1024).round(),
      bundleDurationMillis: _bundleDuration,
      bundleStartTimeMillis: startBundle
          ? DateTime.now().millisecondsSinceEpoch
          : null,
      dailyLimitBytes: dailyMb * 1024 * 1024,
      weeklyLimitBytes: (weeklyGb * 1024 * 1024 * 1024).round(),
      language: _language,
    );
    final result = await widget.onSettingsChanged(settings);
    if (mounted) {
      _showMessage(switch (result) {
        SettingsSaveResult.synced => context.tr('settingsSaved'),
        SettingsSaveResult.localOnly => context.tr('settingsSavedLocally'),
        SettingsSaveResult.failed =>
          '${context.tr('settingsSaveFailed')}: ${widget.settingsError ?? context.tr('backendKeyMissing')}',
      });
    }
  }

  void _showMessage(String message) {
    ScaffoldMessenger.of(context)
      ..hideCurrentSnackBar()
      ..showSnackBar(SnackBar(content: Text(message)));
  }

  @override
  Widget build(BuildContext context) {
    return SafeArea(
      child: ListView(
        padding: const EdgeInsets.fromLTRB(20, 18, 20, 24),
        physics: const BouncingScrollPhysics(),
        children: [
          PageHeader(
            title: context.tr('navSettings'),
            subtitle: context.tr('settingsSubtitle'),
          ),
          const SizedBox(height: 18),
          Card(
            child: Padding(
              padding: const EdgeInsets.all(18),
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  Text(
                    context.tr('monthlyAllowance'),
                    style: TextStyle(fontWeight: FontWeight.w800),
                  ),
                  const SizedBox(height: 14),
                  TextField(
                    controller: _allowanceController,
                    keyboardType: TextInputType.number,
                    decoration: InputDecoration(
                      hintText: '5.0',
                      labelText: context.tr('allowance'),
                      suffixText: 'GB',
                      border: OutlineInputBorder(
                        borderRadius: BorderRadius.circular(14),
                      ),
                    ),
                  ),
                  const SizedBox(height: 12),
                  Row(
                    children: [
                      for (final value in ['2', '5', '10'])
                        Expanded(
                          child: Padding(
                            padding: const EdgeInsets.only(right: 6),
                            child: OutlinedButton(
                              onPressed: () =>
                                  _allowanceController.text = value,
                              child: Text('$value GB'),
                            ),
                          ),
                        ),
                    ],
                  ),
                  const SizedBox(height: 12),
                  SizedBox(
                    width: double.infinity,
                    child: FilledButton(
                      onPressed: _saveSettings,
                      style: FilledButton.styleFrom(
                        backgroundColor: _indigo,
                        minimumSize: const Size.fromHeight(48),
                        shape: RoundedRectangleBorder(
                          borderRadius: BorderRadius.circular(14),
                        ),
                      ),
                      child: Text(context.tr('saveAllowance')),
                    ),
                  ),
                  const SizedBox(height: 12),
                  DropdownMenu<int>(
                    width: double.infinity,
                    initialSelection: _bundleDuration,
                    label: Text(context.tr('bundleValidity')),
                    dropdownMenuEntries: [
                      DropdownMenuEntry(
                        value: 12 * 60 * 60 * 1000,
                        label: context.tr('period12Hours'),
                      ),
                      DropdownMenuEntry(
                        value: 24 * 60 * 60 * 1000,
                        label: context.tr('period24Hours'),
                      ),
                      DropdownMenuEntry(
                        value: 7 * 24 * 60 * 60 * 1000,
                        label: '7 days',
                      ),
                      DropdownMenuEntry(
                        value: 30 * 24 * 60 * 60 * 1000,
                        label: '30 days',
                      ),
                    ],
                    onSelected: (value) {
                      if (value != null) {
                        setState(() => _bundleDuration = value);
                      }
                    },
                  ),
                  const SizedBox(height: 10),
                  OutlinedButton.icon(
                    onPressed: () => _saveSettings(startBundle: true),
                    icon: const Icon(Icons.refresh_rounded),
                    label: Text(context.tr('startBundle')),
                  ),
                ],
              ),
            ),
          ),
          const SizedBox(height: 12),
          Card(
            child: Padding(
              padding: const EdgeInsets.all(18),
              child: Column(
                children: [
                  TextField(
                    controller: _dailyLimitController,
                    keyboardType: TextInputType.number,
                    decoration: InputDecoration(
                      labelText: context.tr('dailyLimit'),
                      border: const OutlineInputBorder(),
                    ),
                  ),
                  const SizedBox(height: 10),
                  TextField(
                    controller: _weeklyLimitController,
                    keyboardType: TextInputType.number,
                    decoration: InputDecoration(
                      labelText: context.tr('weeklyLimit'),
                      border: const OutlineInputBorder(),
                    ),
                  ),
                  const SizedBox(height: 8),
                  Align(
                    alignment: Alignment.centerRight,
                    child: FilledButton(
                      onPressed: _saveSettings,
                      child: Text(context.tr('saveAllowance')),
                    ),
                  ),
                ],
              ),
            ),
          ),
          const SizedBox(height: 12),
          Card(
            child: Padding(
              padding: const EdgeInsets.all(18),
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  Text(
                    context.tr('appearance'),
                    style: TextStyle(fontWeight: FontWeight.w800),
                  ),
                  const SizedBox(height: 12),
                  SegmentedButton<ThemeMode>(
                    segments: [
                      ButtonSegment(
                        value: ThemeMode.system,
                        label: Text(context.tr('system')),
                        icon: Icon(Icons.phone_android_rounded),
                      ),
                      ButtonSegment(
                        value: ThemeMode.light,
                        label: Text(context.tr('light')),
                        icon: Icon(Icons.light_mode_rounded),
                      ),
                      ButtonSegment(
                        value: ThemeMode.dark,
                        label: Text(context.tr('dark')),
                        icon: Icon(Icons.dark_mode_rounded),
                      ),
                    ],
                    selected: {theme},
                    onSelectionChanged: (value) {
                      final mode = value.first;
                      setState(() => theme = mode);
                      widget.onThemeChanged(mode);
                    },
                  ),
                ],
              ),
            ),
          ),
          const SizedBox(height: 12),
          Card(
            child: Padding(
              padding: const EdgeInsets.all(18),
              child: DropdownMenu<String>(
                width: double.infinity,
                initialSelection: _language,
                label: Text(context.tr('language')),
                dropdownMenuEntries: [
                  DropdownMenuEntry(
                    value: 'mg',
                    label: context.tr('languageMalagasy'),
                  ),
                  DropdownMenuEntry(
                    value: 'fr',
                    label: context.tr('languageFrench'),
                  ),
                  DropdownMenuEntry(
                    value: 'en',
                    label: context.tr('languageEnglish'),
                  ),
                ],
                onSelected: (value) async {
                  if (value == null) return;
                  setState(() => _language = value);
                  await _saveSettings();
                },
              ),
            ),
          ),
        ],
      ),
    );
  }
}
