package com.example.canaryrock.utils;

import android.app.AppOpsManager;
import android.app.usage.UsageEvents;
import android.app.usage.UsageStatsManager;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.provider.Settings;
import android.os.Process;
import android.util.Log;

import androidx.annotation.RequiresApi;

import lombok.NoArgsConstructor;
import lombok.NonNull;


@NoArgsConstructor
public final class ForegroundApp {

    private static final String TAG = "RockWatch";
    private static final long WINDOW_MS = 60_000L;
    public static final String UNKNOWN_APP = "unknown";

    @RequiresApi(api = Build.VERSION_CODES.Q)
    public static boolean hasAccess(@NonNull Context ctx) {
        AppOpsManager ops = (AppOpsManager) ctx.getSystemService(Context.APP_OPS_SERVICE);
        if (ops == null) {
            return false;
        }
        int mode = ops.unsafeCheckOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                ctx.getPackageName()
        );
        return mode == AppOpsManager.MODE_ALLOWED;
    }

    public static void openSettings(@NonNull Context ctx) {
        ctx.startActivity(
                new Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        );
    }

    @NonNull
    @RequiresApi(api = Build.VERSION_CODES.Q)
    public static String probableApp(@NonNull Context ctx) {
        if (!hasAccess(ctx)) {
            Log.d(TAG, "Usage access not granted");
            return UNKNOWN_APP;
        }

        UsageStatsManager usm = (UsageStatsManager) ctx.getSystemService(Context.USAGE_STATS_SERVICE);
        if (usm == null) {
            return UNKNOWN_APP;
        }

        long now = System.currentTimeMillis();
        UsageEvents events = usm.queryEvents(now - WINDOW_MS, now);
        if (events == null) {
            return UNKNOWN_APP;
        }

        UsageEvents.Event e = new UsageEvents.Event();
        String last = null;

        while (events.hasNextEvent()) {
            events.getNextEvent(e);
            if (e.getEventType() == UsageEvents.Event.ACTIVITY_RESUMED) {
                String pkg = e.getPackageName();
                if (pkg != null && !pkg.equals(ctx.getPackageName())) {
                    last = pkg;
                }
            }
        }

        return last != null ? last : UNKNOWN_APP;
    }
}