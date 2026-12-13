package com.novaos.tool.core;

import android.app.ActivityManager;
import android.content.Context;
import android.provider.Settings;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class PerformanceProfileManager {
    public static final String PROFILE_BATTERY = "battery";
    public static final String PROFILE_BALANCED = "balanced";
    public static final String PROFILE_PERFORMANCE = "performance";
    public static final String PROFILE_GAMING = "gaming";

    private static final String[] ORDER = {
            PROFILE_BALANCED,
            PROFILE_PERFORMANCE,
            PROFILE_GAMING,
            PROFILE_BATTERY
    };

    private PerformanceProfileManager() {
    }

    public static String nextProfile(String current) {
        for (int i = 0; i < ORDER.length; i++) {
            if (ORDER[i].equals(current)) {
                return ORDER[(i + 1) % ORDER.length];
            }
        }
        return PROFILE_BALANCED;
    }

    public static String displayTag(String profile) {
        if (PROFILE_BATTERY.equals(profile)) return "BATTERY";
        if (PROFILE_PERFORMANCE.equals(profile)) return "PERF";
        if (PROFILE_GAMING.equals(profile)) return "GAMING";
        return "BALANCED";
    }

    public static boolean applyProfile(Context ctx, String profile) {
        String hispeed;
        String load;
        String boost;
        String boostDuration;
        int readAheadKb;

        if (PROFILE_BATTERY.equals(profile)) {
            hispeed = "754000";
            load = "92";
            boost = "0";
            boostDuration = "0";
            readAheadKb = 128;
        } else if (PROFILE_PERFORMANCE.equals(profile)) {
            hispeed = "1352000";
            load = "55";
            boost = "0";
            boostDuration = "80000";
            readAheadKb = 256;
        } else if (PROFILE_GAMING.equals(profile)) {
            hispeed = "1586000";
            load = "45";
            boost = "1";
            boostDuration = "100000";
            readAheadKb = 512;
        } else {
            profile = PROFILE_BALANCED;
            hispeed = "1144000";
            load = "70";
            boost = "0";
            boostDuration = "40000";
            readAheadKb = 128;
        }

        boolean ok = true;
        ok &= applyCluster(SysfsHelper.CPU0_INTERACTIVE, hispeed, load, boost, boostDuration);
        applyCluster(SysfsHelper.CPU4_INTERACTIVE, hispeed, load, boost, boostDuration);
        applyReadAhead(ctx, readAheadKb);
        NovaPrefs.setProfile(ctx, profile);
        return ok;
    }

    private static boolean applyCluster(
            String base, String hispeed, String load, String boost, String boostDuration) {
        boolean a = SysfsHelper.writeValue(base + "hispeed_freq", hispeed);
        boolean b = SysfsHelper.writeValue(base + "go_hispeed_load", load);
        boolean c = SysfsHelper.writeValue(base + "boost", boost);
        boolean d = SysfsHelper.writeValue(base + "boostpulse_duration", boostDuration);
        return a || b || c || d;
    }

    public static boolean applyReadAhead(Context ctx, int kb) {
        boolean ok = SysfsHelper.writeValue(SysfsHelper.EMMC_READ_AHEAD, String.valueOf(kb));
        NovaPrefs.setReadAheadKb(ctx, kb);
        return ok;
    }

    public static boolean setAnimationScale(Context ctx, float scale) {
        try {
            Settings.Global.putFloat(ctx.getContentResolver(), Settings.Global.WINDOW_ANIMATION_SCALE, scale);
            Settings.Global.putFloat(ctx.getContentResolver(), Settings.Global.TRANSITION_ANIMATION_SCALE, scale);
            Settings.Global.putFloat(ctx.getContentResolver(), Settings.Global.ANIMATOR_DURATION_SCALE, scale);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    public static float getAnimationScale(Context ctx) {
        try {
            return Settings.Global.getFloat(
                    ctx.getContentResolver(), Settings.Global.WINDOW_ANIMATION_SCALE, 0.75f);
        } catch (Exception e) {
            return 0.75f;
        }
    }

    public static boolean isTouchkeyLocked() {
        String val = SysfsHelper.readLine(SysfsHelper.TOUCHKEY_ENABLED);
        return "0".equals(val);
    }

    public static boolean setTouchkeyLocked(boolean locked) {
        // 0 = disabled (locked), 1 = enabled (normal)
        return SysfsHelper.writeValue(SysfsHelper.TOUCHKEY_ENABLED, locked ? "0" : "1");
    }

    public static boolean setBypassCharging(boolean pauseCharging) {
        return SysfsHelper.writeValue(SysfsHelper.BATT_SLATE_MODE, pauseCharging ? "1" : "0");
    }

    public static boolean setFrontFlash(boolean on) {
        return SysfsHelper.writeValue(SysfsHelper.FRONT_FLASH_NODE, on ? "1" : "0");
    }

    public static final class RamBoostResult {
        public final int trimmedApps;
        public final long freedMb;

        public RamBoostResult(int trimmedApps, long freedMb) {
            this.trimmedApps = trimmedApps;
            this.freedMb = freedMb;
        }
    }

    public static RamBoostResult smartRamBoost(Context ctx) {
        ActivityManager am = (ActivityManager) ctx.getSystemService(Context.ACTIVITY_SERVICE);
        if (am == null) {
            return new RamBoostResult(0, 0);
        }
        long beforeAvail = SysfsHelper.readRam(ctx).availMb;
        Set<String> protectedPkgs = new HashSet<>(Arrays.asList(
                ctx.getPackageName(),
                "com.android.systemui",
                "com.android.launcher3",
                "com.google.android.gms",
                "com.android.phone",
                "com.android.inputmethod.latin"
        ));
        int killed = 0;
        List<ActivityManager.RunningAppProcessInfo> procs = am.getRunningAppProcesses();
        if (procs != null) {
            for (ActivityManager.RunningAppProcessInfo p : procs) {
                if (p.importance >= ActivityManager.RunningAppProcessInfo.IMPORTANCE_BACKGROUND
                        && p.pkgList != null) {
                    for (String pkg : p.pkgList) {
                        if (!protectedPkgs.contains(pkg) && !pkg.startsWith("android")) {
                            am.killBackgroundProcesses(pkg);
                            killed++;
                        }
                    }
                }
            }
        }
        System.gc();
        long afterAvail = SysfsHelper.readRam(ctx).availMb;
        return new RamBoostResult(killed, Math.max(0L, afterAvail - beforeAvail));
    }
}
