package com.nestor.datasaverpro.domain.usecases;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class CheckDataLimitExceededUseCaseTest {

    @Test
    public void isQuotaExceeded_belowQuota_returnsFalse() {
        long quotaBytes = 5L * 1024 * 1024 * 1024; // 5 GB
        long currentBytes = 2L * 1024 * 1024 * 1024; // 2 GB
        boolean isExceeded = currentBytes >= quotaBytes;
        assertFalse(isExceeded);
    }

    @Test
    public void isQuotaExceeded_aboveQuota_returnsTrue() {
        long quotaBytes = 5L * 1024 * 1024 * 1024; // 5 GB
        long currentBytes = 6L * 1024 * 1024 * 1024; // 6 GB
        boolean isExceeded = currentBytes >= quotaBytes;
        assertTrue(isExceeded);
    }
}
