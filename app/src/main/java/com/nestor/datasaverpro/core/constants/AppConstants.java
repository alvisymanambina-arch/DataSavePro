package com.nestor.datasaverpro.core.constants;

public class AppConstants {

    // Notification Channels
    public static final String NOTIFICATION_CHANNEL_MONITORING = "datasaver_monitoring_channel";
    public static final String NOTIFICATION_CHANNEL_ALERTS = "datasaver_alerts_channel";

    // Notification IDs
    public static final int NOTIFICATION_ID_MONITORING = 1001;
    public static final int NOTIFICATION_ID_ALERT = 1002;

    // Database
    public static final String DATABASE_NAME = "datasaverpro_db";

    // Shared Preferences
    public static final String PREF_NAME = "datasaverpro_prefs";
    public static final String PREF_KEY_ACTIVE_PROFILE = "active_profile";
    public static final String PREF_KEY_VPN_ENABLED = "vpn_enabled";
    public static final String PREF_KEY_MONTHLY_QUOTA_BYTES = "monthly_quota_bytes";
    public static final String PREF_KEY_BUNDLE_START_TIME = "bundle_start_time";
    public static final String PREF_KEY_BUNDLE_DURATION = "bundle_duration";
    public static final String PREF_KEY_ACTIVE_BUNDLE_DURATION = "active_bundle_duration";
    public static final String PREF_KEY_ACTIVE_BUNDLE_ALLOWANCE_BYTES = "active_bundle_allowance_bytes";
    public static final String PREF_KEY_USAGE_PERIOD = "usage_period";
    public static final String PREF_KEY_DAILY_LIMIT_BYTES = "daily_limit_bytes";
    public static final String PREF_KEY_WEEKLY_LIMIT_BYTES = "weekly_limit_bytes";
    public static final String PREF_KEY_DISCLOSURE_ACCEPTED = "disclosure_accepted";
    public static final String PREF_KEY_NIGHT_MODE = "night_mode";

    // Default Quota Values
    public static final long DEFAULT_MONTHLY_QUOTA_BYTES = 5L * 1024 * 1024 * 1024; // 5 GB
    public static final long DEFAULT_DAILY_LIMIT_BYTES = 0L; // Optional warning, disabled by default

    // VPN Engine Constants
    public static final String VPN_TUN_IPV4_ADDR = "10.0.0.2";
    public static final int VPN_TUN_IPV4_PREFIX = 32;
    public static final String VPN_TUN_IPV6_ADDR = "fd00::2";
    public static final int VPN_TUN_IPV6_PREFIX = 128;
    public static final int VPN_MTU = 1400;

    // Actions
    public static final String ACTION_UPDATE_VPN_RULES = "com.nestor.datasaverpro.ACTION_UPDATE_VPN_RULES";
    public static final String ACTION_TOGGLE_VPN = "com.nestor.datasaverpro.ACTION_TOGGLE_VPN";
    public static final String ACTION_VPN_STATE_CHANGED = "com.nestor.datasaverpro.ACTION_VPN_STATE_CHANGED";
}
