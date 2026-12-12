package com.nestor.datasaverpro.service.vpn;

import android.os.ParcelFileDescriptor;
import java.io.FileInputStream;

public class TunPacketReader implements Runnable {

    private final ParcelFileDescriptor vpnInterface;
    private final Runnable onStopped;
    private volatile boolean isRunning = true;

    public TunPacketReader(ParcelFileDescriptor vpnInterface) {
        this(vpnInterface, null);
    }

    public TunPacketReader(ParcelFileDescriptor vpnInterface, Runnable onStopped) {
        this.vpnInterface = vpnInterface;
        this.onStopped = onStopped;
    }

    public void stop() {
        this.isRunning = false;
    }

    @Override
    public void run() {
        try (FileInputStream in = new FileInputStream(vpnInterface.getFileDescriptor())) {
            // Large enough for a maximum-sized IPv4 packet and an IPv6 packet
            // with a 65,535-byte payload. Packets are dropped, never forwarded.
            byte[] packet = new byte[65575];
            while (isRunning) {
                // Firewall mode routes only explicitly blocked applications to this
                // interface. Discard their packets; never claim to forward them.
                if (in.read(packet) < 0) break;
            }
        } catch (Exception ignored) { /* Closing the interface stops the reader. */ }
        finally {
            isRunning = false;
            if (onStopped != null) onStopped.run();
        }
    }
}
