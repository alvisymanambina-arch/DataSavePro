package com.nestor.datasaverpro.service.vpn;

import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

/**
 * Unused DNS utility retained for future engine work. DataSaverPro does not
 * connect this class to the active VPN and does not currently filter DNS.
 */
public class LocalDnsResolver {

    private static final Set<String> BLOCKED_DOMAINS = new HashSet<>(Arrays.asList(
            "telemetry.facebook.com",
            "graph.facebook.com",
            "log.byteoversea.com",
            "analytics.tiktok.com",
            "adservice.google.com",
            "pagead2.googlesyndication.com"
    ));

    public boolean isDomainBlocked(String domainName) {
        if (domainName == null) return false;
        String lower = domainName.toLowerCase().trim();
        for (String blocked : BLOCKED_DOMAINS) {
            if (lower.contains(blocked)) {
                return true;
            }
        }
        return false;
    }

    public static byte[] createSyntheticBlockResponse(byte[] dnsRequest, int length) {
        if (length < 12) return dnsRequest;
        byte[] response = Arrays.copyOf(dnsRequest, length);
        // Set QR bit to 1 (Response)
        response[2] = (byte) (response[2] | 0x80);
        // Set RCODE to 3 (NXDOMAIN)
        response[3] = (byte) (response[3] | 0x03);
        return response;
    }
}
