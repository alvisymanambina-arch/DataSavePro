package com.nestor.datasaverpro.service.vpn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Before;
import org.junit.Test;

public class LocalDnsResolverTest {

    private LocalDnsResolver resolver;

    @Before
    public void setUp() {
        resolver = new LocalDnsResolver();
    }

    @Test
    public void isDomainBlocked_blockedDomain_returnsTrue() {
        assertTrue(resolver.isDomainBlocked("telemetry.facebook.com"));
        assertTrue(resolver.isDomainBlocked("analytics.tiktok.com"));
        assertTrue(resolver.isDomainBlocked("adservice.google.com"));
    }

    @Test
    public void isDomainBlocked_allowedDomain_returnsFalse() {
        assertFalse(resolver.isDomainBlocked("wikipedia.org"));
        assertFalse(resolver.isDomainBlocked("github.com"));
    }

    @Test
    public void createSyntheticBlockResponse_returnsNxDomainHeader() {
        byte[] request = new byte[12];
        request[0] = 0x12;
        request[1] = 0x34;

        byte[] response = LocalDnsResolver.createSyntheticBlockResponse(request, 12);
        assertEquals(12, response.length);
        // Verify QR bit (0x80) is set
        assertEquals(0x80, response[2] & 0x80);
        // Verify RCODE 3 (0x03) is set
        assertEquals(0x03, response[3] & 0x03);
    }
}
