package com.novaos.tool.service;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.BatteryManager;
import android.os.IBinder;

import com.novaos.tool.R;
import com.novaos.tool.core.NovaPrefs;
import com.novaos.tool.core.PerformanceProfileManager;
import com.novaos.tool.ui.NovaMainActivity;

import java.util.Locale;

public class BatteryGuardService extends Service {
    private static final int NOTIF_ID = 2002;
    private static final int HYSTERESIS_PCT = 5;
    private boolean pausedByLimit = false;
    private boolean registered = false;

    private final BroadcastReceiver batteryReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            if (intent == null) {
                return;
            }
            int rawLevel = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
            int scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100);
            if (rawLevel < 0 || scale <= 0) {
                return;
            }
            int pct = (rawLevel * 100) / scale;
            evaluateCharging(pct);
        }
    };

    private void evaluateCharging(int pct) {
        if (NovaPrefs.isManualBypass(this)) {
            PerformanceProfileManager.setBypassCharging(true);
            updateNotification(String.format(Locale.US, "Đang tạm dừng sạc (Bypass) • Pin %d%%", pct));
            return;
        }
        int limit = NovaPrefs.getGuardLimit(this);
        if (pct >= limit) {
            pausedByLimit = true;
            PerformanceProfileManager.setBypassCharging(true);
            updateNotification(String.format(Locale.US, "Đã ngắt sạc ở ngưỡng %d%% • Hiện tại %d%%", limit, pct));
        } else if (pausedByLimit && pct <= (limit - HYSTERESIS_PCT)) {
            pausedByLimit = false;
            PerformanceProfileManager.setBypassCharging(false);
            updateNotification(String.format(Locale.US, "Sạc lại tới ngưỡng %d%% • Hiện tại %d%%", limit, pct));
        } else if (!pausedByLimit) {
            PerformanceProfileManager.setBypassCharging(false);
            updateNotification(String.format(Locale.US, "Giới hạn sạc %d%% • Pin hiện tại %d%%", limit, pct));
        }
    }

    @Override
    public void onCreate() {
        super.onCreate();
        ensureChannel();
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        int limit = NovaPrefs.getGuardLimit(this);
        startForeground(NOTIF_ID, buildNotification(
                String.format(Locale.US, "Giới hạn sạc tối đa %d%%", limit)));
        if (!registered) {
            Intent sticky = registerReceiver(batteryReceiver, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
            registered = true;
            if (sticky != null) {
                batteryReceiver.onReceive(this, sticky);
            }
        }
        return START_STICKY;
    }

    @Override
    public void onDestroy() {
        if (registered) {
            try {
                unregisterReceiver(batteryReceiver);
            } catch (Exception ignored) {
            }
            registered = false;
        }
        if (!NovaPrefs.isManualBypass(this)) {
            PerformanceProfileManager.setBypassCharging(false);
        }
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    private void ensureChannel() {
        NotificationManager nm = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm != null) {
            NotificationChannel ch = new NotificationChannel(
                    NovaHudService.CHANNEL_ID,
                    getString(R.string.notif_channel_services),
                    NotificationManager.IMPORTANCE_LOW);
            ch.setShowBadge(false);
            nm.createNotificationChannel(ch);
        }
    }

    private Notification buildNotification(String text) {
        Intent openIntent = new Intent(this, NovaMainActivity.class);
        PendingIntent pi = PendingIntent.getActivity(this, 1, openIntent, 0);
        return new Notification.Builder(this, NovaHudService.CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_battery)
                .setContentTitle(getString(R.string.notif_guard_title))
                .setContentText(text)
                .setContentIntent(pi)
                .setOngoing(true)
                .build();
    }

    private void updateNotification(String text) {
        NotificationManager nm = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm != null) {
            nm.notify(NOTIF_ID, buildNotification(text));
        }
    }
}
