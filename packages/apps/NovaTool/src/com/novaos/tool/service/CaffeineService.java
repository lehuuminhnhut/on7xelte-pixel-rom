package com.novaos.tool.service;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.PowerManager;

import com.novaos.tool.R;
import com.novaos.tool.core.NovaPrefs;
import com.novaos.tool.ui.NovaMainActivity;

public class CaffeineService extends Service {
    private static final int NOTIF_ID = 2003;
    private static final long DURATION_MS = 30L * 60L * 1000L; // 30 minutes
    private static volatile boolean sRunning = false;

    private PowerManager.WakeLock wakeLock;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable stopRunnable = new Runnable() {
        @Override
        public void run() {
            stopSelf();
        }
    };

    public static boolean isRunning() {
        return sRunning;
    }

    @Override
    public void onCreate() {
        super.onCreate();
        ensureChannel();
    }

    @SuppressWarnings("deprecation")
    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        startForeground(NOTIF_ID, buildNotification());
        PowerManager pm = (PowerManager) getSystemService(Context.POWER_SERVICE);
        if (pm != null) {
            if (wakeLock != null && wakeLock.isHeld()) {
                wakeLock.release();
            }
            wakeLock = pm.newWakeLock(
                    PowerManager.SCREEN_BRIGHT_WAKE_LOCK | PowerManager.ON_AFTER_RELEASE,
                    "NovaTool:CaffeineWakeLock");
            wakeLock.acquire(DURATION_MS);
        }
        sRunning = true;
        NovaPrefs.setCaffeineActive(this, true);
        handler.removeCallbacks(stopRunnable);
        handler.postDelayed(stopRunnable, DURATION_MS);
        return START_NOT_STICKY;
    }

    @Override
    public void onDestroy() {
        sRunning = false;
        NovaPrefs.setCaffeineActive(this, false);
        handler.removeCallbacks(stopRunnable);
        if (wakeLock != null && wakeLock.isHeld()) {
            try {
                wakeLock.release();
            } catch (Exception ignored) {
            }
        }
        wakeLock = null;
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

    private Notification buildNotification() {
        Intent openIntent = new Intent(this, NovaMainActivity.class);
        PendingIntent pi = PendingIntent.getActivity(this, 2, openIntent, 0);
        return new Notification.Builder(this, NovaHudService.CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_caffeine)
                .setContentTitle(getString(R.string.notif_caffeine_title))
                .setContentText("Giữ màn hình sáng trong 30 phút • Nhấn để quản lý")
                .setContentIntent(pi)
                .setOngoing(true)
                .build();
    }
}
