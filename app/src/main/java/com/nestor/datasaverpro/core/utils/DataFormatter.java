package com.nestor.datasaverpro.core.utils;

import java.util.Locale;

public class DataFormatter {

    public static String formatBytes(long bytes) {
        if (bytes <= 0) return "0 B";
        final String[] units = new String[]{"B", "KB", "MB", "GB", "TB"};
        int digitGroups = (int) (Math.log10(bytes) / Math.log10(1024));
        if (digitGroups >= units.length) {
            digitGroups = units.length - 1;
        }
        return String.format(Locale.US, "%.2f %s", bytes / Math.pow(1024, digitGroups), units[digitGroups]);
    }

    public static String formatMbps(long bytesPerSecond) {
        double bitsPerSecond = bytesPerSecond * 8.0;
        if (bitsPerSecond < 1000) {
            return String.format(Locale.US, "%.0f bps", bitsPerSecond);
        } else if (bitsPerSecond < 1_000_000) {
            return String.format(Locale.US, "%.1f Kbps", bitsPerSecond / 1000.0);
        } else {
            return String.format(Locale.US, "%.2f Mbps", bitsPerSecond / 1_000_000.0);
        }
    }
}
