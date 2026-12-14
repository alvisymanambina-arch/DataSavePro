package com.nestor.datasaverpro.core.utils;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;

import org.junit.Test;

public class DataFormatterTest {

    @Test
    public void formatBytes_zeroBytes_returnsZeroB() {
        String result = DataFormatter.formatBytes(0);
        assertEquals("0 B", result);
    }

    @Test
    public void formatBytes_megabytes_returnsFormattedString() {
        long megabytes = 50L * 1024 * 1024;
        String result = DataFormatter.formatBytes(megabytes);
        assertNotNull(result);
        assertEquals("50.00 MB", result);
    }

    @Test
    public void formatBytes_gigabytes_returnsFormattedString() {
        long gigabytes = 2L * 1024 * 1024 * 1024;
        String result = DataFormatter.formatBytes(gigabytes);
        assertNotNull(result);
        assertEquals("2.00 GB", result);
    }

    @Test
    public void formatMbps_kilobits_returnsFormattedString() {
        long bytesPerSec = 50_000; // 400 Kbps
        String result = DataFormatter.formatMbps(bytesPerSec);
        assertNotNull(result);
        assertEquals("400.0 Kbps", result);
    }
}
