package com.example.smsgatewaydiscord;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;

/**
 * Aggressive vendor task killers force-stop the app, which cancels every job and blocks
 * manifest receivers until the user launches the app again. No in-app code can recover from
 * that, so the best the app can do is send the user to the vendor screen that exempts it.
 */
final class VendorAutostartSettings {
    private static final ComponentName[] CANDIDATES = {
            // Xiaomi MIUI / HyperOS
            new ComponentName("com.miui.securitycenter",
                    "com.miui.permcenter.autostart.AutoStartManagementActivity"),
            // Huawei EMUI
            new ComponentName("com.huawei.systemmanager",
                    "com.huawei.systemmanager.startupmgr.ui.StartupNormalAppListActivity"),
            new ComponentName("com.huawei.systemmanager",
                    "com.huawei.systemmanager.optimize.process.ProtectActivity"),
            // Oppo ColorOS
            new ComponentName("com.coloros.safecenter",
                    "com.coloros.safecenter.permission.startup.StartupAppListActivity"),
            new ComponentName("com.coloros.safecenter",
                    "com.coloros.safecenter.startupapp.StartupAppListActivity"),
            // Vivo Funtouch
            new ComponentName("com.vivo.permissionmanager",
                    "com.vivo.permissionmanager.activity.BgStartUpManagerActivity"),
    };

    private VendorAutostartSettings() {
    }

    /** Returns an intent for this device's autostart screen, or null when there is none. */
    static Intent findIntent(Context context) {
        PackageManager packageManager = context.getPackageManager();
        for (ComponentName componentName : CANDIDATES) {
            Intent intent = new Intent().setComponent(componentName);
            if (packageManager.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY) != null) {
                return intent;
            }
        }
        return null;
    }
}
