package com.nestor.datasaverpro.service.vpn;

import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.content.pm.ApplicationInfo;
import androidx.annotation.NonNull;
import com.nestor.datasaverpro.core.constants.ProfileConstants;
import com.nestor.datasaverpro.data.database.AppDatabase;
import com.nestor.datasaverpro.data.entities.AppConfigEntity;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class VpnProfileManager {

    public static Set<String> getBlockedPackagesForProfile(@NonNull Context context, @NonNull String profileName) {
        Set<String> blockedSet = new HashSet<>();
        AppDatabase db = AppDatabase.getInstance(context);
        List<AppConfigEntity> allConfigs = db.appConfigDao().getAllConfigsSync();

        switch (profileName) {
            case ProfileConstants.PROFILE_NORMAL:
                // No apps blocked in normal mode
                break;

            case ProfileConstants.PROFILE_DATA_SAVING:
                // Background restriction is not a VPN rule; only explicit
                // whole-app block choices are enforced here.
                for (AppConfigEntity config : allConfigs) {
                    if (config.isVpnBlocked()) {
                        blockedSet.add(config.getPackageName());
                    }
                }
                break;

            case ProfileConstants.PROFILE_EXTREME_SAVING:
                // Extreme mode blocks user-installed launcher apps. Keep system
                // apps and DataSaverPro itself outside the allowlist.
                Intent launcherIntent = new Intent(Intent.ACTION_MAIN);
                launcherIntent.addCategory(Intent.CATEGORY_LAUNCHER);
                PackageManager pm = context.getPackageManager();
                for (ResolveInfo resolveInfo : pm.queryIntentActivities(launcherIntent, 0)) {
                    String packageName = resolveInfo.activityInfo.packageName;
                    if (packageName.equals(context.getPackageName())) continue;
                    try {
                        ApplicationInfo applicationInfo = pm.getApplicationInfo(packageName, 0);
                        if ((applicationInfo.flags & ApplicationInfo.FLAG_SYSTEM) == 0) {
                            blockedSet.add(packageName);
                        }
                    } catch (PackageManager.NameNotFoundException ignored) {
                        // Ignore apps removed while the profile list is being read.
                    }
                }
                break;

            case ProfileConstants.PROFILE_CUSTOM:
            default:
                for (AppConfigEntity config : allConfigs) {
                    if (config.isVpnBlocked()) {
                        blockedSet.add(config.getPackageName());
                    }
                }
                break;
        }

        return blockedSet;
    }
}
