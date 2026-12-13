package com.novaos.tool.receiver;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

import com.novaos.tool.core.NovaPrefs;
import com.novaos.tool.core.PerformanceProfileManager;
import com.novaos.tool.service.BatteryGuardService;

public class NovaBootReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent == null) {
            return;
        }
        String action = intent.getAction();
        if (!Intent.ACTION_BOOT_COMPLETED.equals(action)
                && !Intent.ACTION_LOCKED_BOOT_COMPLETED.equals(action)) {
            return;
        }

        // Always re-enable hardware capacitive touchkeys on reboot for safety
        PerformanceProfileManager.setTouchkeyLocked(false);

        // Re-apply saved performance profile and eMMC read-ahead
        String profile = NovaPrefs.getProfile(context);
        PerformanceProfileManager.applyProfile(context, profile);
        PerformanceProfileManager.applyReadAhead(context, NovaPrefs.getReadAheadKb(context));

        // Reset manual bypass & caffeine flags on fresh boot
        NovaPrefs.setManualBypass(context, false);
        NovaPrefs.setCaffeineActive(context, false);
        NovaPrefs.setHudEnabled(context, false);

        if (NovaPrefs.isGuardEnabled(context)) {
            Intent guardIntent = new Intent(context, BatteryGuardService.class);
            context.startForegroundService(guardIntent);
        } else {
            PerformanceProfileManager.setBypassCharging(false);
        }
    }
}
