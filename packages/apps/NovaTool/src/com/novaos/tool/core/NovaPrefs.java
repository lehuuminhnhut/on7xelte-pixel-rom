package com.novaos.tool.core;

import android.content.Context;
import android.content.SharedPreferences;

public final class NovaPrefs {
    private static final String PREF_NAME = "nova_tool_prefs";

    public static final String KEY_PROFILE = "active_profile";
    public static final String KEY_READ_AHEAD = "emmc_read_ahead_kb";
    public static final String KEY_HUD_ENABLED = "hud_enabled";
    public static final String KEY_HUD_X = "hud_pos_x";
    public static final String KEY_HUD_Y = "hud_pos_y";
    public static final String KEY_GUARD_ENABLED = "battery_guard_enabled";
    public static final String KEY_GUARD_LIMIT = "battery_guard_limit";
    public static final String KEY_BYPASS_MANUAL = "battery_bypass_manual";
    public static final String KEY_CAFFEINE_ACTIVE = "caffeine_active";

    private NovaPrefs() {
    }

    private static SharedPreferences prefs(Context ctx) {
        Context storageCtx = ctx.createDeviceProtectedStorageContext();
        return storageCtx.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
    }

    public static String getProfile(Context ctx) {
        return prefs(ctx).getString(KEY_PROFILE, PerformanceProfileManager.PROFILE_BALANCED);
    }

    public static void setProfile(Context ctx, String profile) {
        prefs(ctx).edit().putString(KEY_PROFILE, profile).apply();
    }

    public static int getReadAheadKb(Context ctx) {
        return prefs(ctx).getInt(KEY_READ_AHEAD, 128);
    }

    public static void setReadAheadKb(Context ctx, int kb) {
        prefs(ctx).edit().putInt(KEY_READ_AHEAD, kb).apply();
    }

    public static boolean isHudEnabled(Context ctx) {
        return prefs(ctx).getBoolean(KEY_HUD_ENABLED, false);
    }

    public static void setHudEnabled(Context ctx, boolean enabled) {
        prefs(ctx).edit().putBoolean(KEY_HUD_ENABLED, enabled).apply();
    }

    public static int getHudX(Context ctx) {
        return prefs(ctx).getInt(KEY_HUD_X, 24);
    }

    public static int getHudY(Context ctx) {
        return prefs(ctx).getInt(KEY_HUD_Y, 120);
    }

    public static void setHudPosition(Context ctx, int x, int y) {
        prefs(ctx).edit().putInt(KEY_HUD_X, x).putInt(KEY_HUD_Y, y).apply();
    }

    public static boolean isGuardEnabled(Context ctx) {
        return prefs(ctx).getBoolean(KEY_GUARD_ENABLED, false);
    }

    public static void setGuardEnabled(Context ctx, boolean enabled) {
        prefs(ctx).edit().putBoolean(KEY_GUARD_ENABLED, enabled).apply();
    }

    public static int getGuardLimit(Context ctx) {
        return prefs(ctx).getInt(KEY_GUARD_LIMIT, 80);
    }

    public static void setGuardLimit(Context ctx, int limitPct) {
        prefs(ctx).edit().putInt(KEY_GUARD_LIMIT, limitPct).apply();
    }

    public static boolean isManualBypass(Context ctx) {
        return prefs(ctx).getBoolean(KEY_BYPASS_MANUAL, false);
    }

    public static void setManualBypass(Context ctx, boolean active) {
        prefs(ctx).edit().putBoolean(KEY_BYPASS_MANUAL, active).apply();
    }

    public static boolean isCaffeineActive(Context ctx) {
        return prefs(ctx).getBoolean(KEY_CAFFEINE_ACTIVE, false);
    }

    public static void setCaffeineActive(Context ctx, boolean active) {
        prefs(ctx).edit().putBoolean(KEY_CAFFEINE_ACTIVE, active).apply();
    }
}
