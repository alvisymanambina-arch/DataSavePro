package com.nestor.datasaverpro.core.network;

import android.app.usage.NetworkStats;
import android.app.usage.NetworkStatsManager;
import android.content.Context;
import android.net.ConnectivityManager;
import android.os.Build;
import android.os.Process;
import androidx.annotation.NonNull;
import com.nestor.datasaverpro.domain.models.AppUsageInfo;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class NetworkStatsHelper {

    private final NetworkStatsManager networkStatsManager;

    public NetworkStatsHelper(@NonNull Context context) {
        this.networkStatsManager = (NetworkStatsManager) context.getSystemService(Context.NETWORK_STATS_SERVICE);
    }

    public long getTotalBytesForNetwork(int networkType, long startTime, long endTime) {
        if (networkStatsManager == null) return -1L;
        try {
            NetworkStats.Bucket bucket = networkStatsManager.querySummaryForDevice(
                    networkType,
                    null, // Pass null on API 29+ to query all interfaces
                    startTime,
                    endTime
            );
            return bucket != null ? (bucket.getRxBytes() + bucket.getTxBytes()) : -1L;
        } catch (Exception e) {
            return -1L;
        }
    }

    public Map<Integer, long[]> getPerUidUsage(int networkType, long startTime, long endTime) {
        Map<Integer, long[]> uidMap = new HashMap<>(); // uid -> [rxBytes, txBytes]
        if (networkStatsManager == null) return null;

        try {
            NetworkStats stats = networkStatsManager.querySummary(networkType, null, startTime, endTime);
            if (stats != null) {
                NetworkStats.Bucket bucket = new NetworkStats.Bucket();
                while (stats.hasNextBucket()) {
                    stats.getNextBucket(bucket);
                    int uid = bucket.getUid();

                    long rx = bucket.getRxBytes();
                    long tx = bucket.getTxBytes();
                    long[] current = uidMap.computeIfAbsent(uid, k -> new long[2]);
                    current[0] += rx;
                    current[1] += tx;
                }
                stats.close();
            } else {
                return null;
            }
        } catch (Exception e) {
            return null;
        }
        return uidMap;
    }
}
