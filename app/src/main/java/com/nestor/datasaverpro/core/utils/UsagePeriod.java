package com.nestor.datasaverpro.core.utils;

import androidx.annotation.IntDef;

import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
public final class UsagePeriod {

    public static final int LAST_12_HOURS = 0;
    public static final int LAST_24_HOURS = 1;
    public static final int THIS_WEEK = 2;
    public static final int THIS_MONTH = 3;
    public static final int CURRENT_BUNDLE = 4;

    public static final long TWELVE_HOURS_MS = 12L * 60 * 60 * 1000;
    public static final long TWENTY_FOUR_HOURS_MS = 24L * 60 * 60 * 1000;
    public static final long SEVEN_DAYS_MS = 7L * 24 * 60 * 60 * 1000;
    public static final long THIRTY_DAYS_MS = 30L * 24 * 60 * 60 * 1000;

    @IntDef({LAST_12_HOURS, LAST_24_HOURS, THIS_WEEK, THIS_MONTH, CURRENT_BUNDLE})
    @Retention(RetentionPolicy.SOURCE)
    public @interface Range {}

    private UsagePeriod() {}

    public static long getStart(@Range int period, long now, long bundleStart) {
        switch (period) {
            case LAST_12_HOURS:
                return now - TWELVE_HOURS_MS;
            case LAST_24_HOURS:
                return now - TWENTY_FOUR_HOURS_MS;
            case THIS_WEEK:
                return DateTimeUtils.getStartOfWeekTimestamp();
            case THIS_MONTH:
                return DateTimeUtils.getStartOfMonthTimestamp();
            case CURRENT_BUNDLE:
                return bundleStart > 0L ? bundleStart : -1L;
            default:
                return now - TWELVE_HOURS_MS;
        }
    }

    public static long getEnd(@Range int period, long now, long bundleStart, long bundleDuration) {
        if (period == CURRENT_BUNDLE) {
            if (bundleStart <= 0L || bundleDuration <= 0L) return -1L;
            long bundleEnd = bundleStart > Long.MAX_VALUE - bundleDuration
                    ? Long.MAX_VALUE : bundleStart + bundleDuration;
            return Math.min(now, bundleEnd);
        }
        return now;
    }

    public static boolean isBundleExpired(long bundleStart, long bundleDuration, long now) {
        return bundleStart > 0L && bundleDuration > 0L
                && now >= bundleStart && now - bundleStart >= bundleDuration;
    }

    public static long getBundleDurationForPosition(int position) {
        switch (position) {
            case 0: return TWELVE_HOURS_MS;
            case 1: return TWENTY_FOUR_HOURS_MS;
            case 2: return SEVEN_DAYS_MS;
            default: return THIRTY_DAYS_MS;
        }
    }

    public static int getBundlePosition(long duration) {
        if (duration == TWELVE_HOURS_MS) return 0;
        if (duration == TWENTY_FOUR_HOURS_MS) return 1;
        if (duration == SEVEN_DAYS_MS) return 2;
        return 3;
    }
}
