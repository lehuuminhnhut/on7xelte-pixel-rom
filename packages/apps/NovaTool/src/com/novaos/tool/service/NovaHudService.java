package com.novaos.tool.service;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.graphics.PixelFormat;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.provider.Settings;
import android.view.Choreographer;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.TextView;

import com.novaos.tool.R;
import com.novaos.tool.core.NovaPrefs;
import com.novaos.tool.core.SysfsHelper;
import com.novaos.tool.ui.NovaMainActivity;

import java.util.Locale;

public class NovaHudService extends Service {
    public static final String CHANNEL_ID = "nova_tool_services";
    private static final int NOTIF_ID = 2001;
    private static volatile boolean sRunning = false;

    private WindowManager windowManager;
    private View hudView;
    private WindowManager.LayoutParams layoutParams;
    private TextView txtFps;
    private TextView txtCpu;
    private TextView txtRam;
    private TextView txtTemp;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private int frameCount = 0;
    private long lastFpsTimestampNs = 0L;
    private int currentFps = 60;

    public static boolean isRunning() {
        return sRunning;
    }

    private final Choreographer.FrameCallback frameCallback = new Choreographer.FrameCallback() {
        @Override
        public void doFrame(long frameTimeNanos) {
            if (!sRunning) {
                return;
            }
            if (lastFpsTimestampNs == 0L) {
                lastFpsTimestampNs = frameTimeNanos;
            }
            frameCount++;
            long elapsed = frameTimeNanos - lastFpsTimestampNs;
            if (elapsed >= 1_000_000_000L) {
                currentFps = Math.min(60, Math.round(frameCount * 1_000_000_000f / elapsed));
                frameCount = 0;
                lastFpsTimestampNs = frameTimeNanos;
            }
            Choreographer.getInstance().postFrameCallback(this);
        }
    };

    private final Runnable telemetryUpdater = new Runnable() {
        @Override
        public void run() {
            if (!sRunning || hudView == null) {
                return;
            }
            int c0 = SysfsHelper.readFreqMhz(SysfsHelper.CPU0_CUR_FREQ);
            int c4 = SysfsHelper.readFreqMhz(SysfsHelper.CPU4_CUR_FREQ);
            int peakMhz = Math.max(c0, c4);
            SysfsHelper.RamSnapshot ram = SysfsHelper.readRam(NovaHudService.this);
            SysfsHelper.BatterySnapshot batt = SysfsHelper.readBattery(NovaHudService.this);

            txtFps.setText(String.format(Locale.US, "%d FPS", currentFps));
            if (currentFps >= 50) {
                txtFps.setTextColor(getColor(R.color.nova_accent));
            } else if (currentFps >= 35) {
                txtFps.setTextColor(getColor(R.color.nova_amber));
            } else {
                txtFps.setTextColor(getColor(R.color.nova_danger));
            }

            txtCpu.setText(String.format(Locale.US, "%d MHz", peakMhz));
            txtRam.setText(String.format(Locale.US, "%.1fG", ram.availMb / 1024f));
            txtTemp.setText(String.format(Locale.US, "%.0f°C", batt.tempC));
            if (batt.tempC >= 42f) {
                txtTemp.setTextColor(getColor(R.color.nova_danger));
            } else if (batt.tempC >= 38f) {
                txtTemp.setTextColor(getColor(R.color.nova_amber));
            } else {
                txtTemp.setTextColor(getColor(R.color.nova_accent));
            }

            handler.postDelayed(this, 1000L);
        }
    };

    @Override
    public void onCreate() {
        super.onCreate();
        ensureChannel();
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (!Settings.canDrawOverlays(this)) {
            NovaPrefs.setHudEnabled(this, false);
            stopSelf();
            return START_NOT_STICKY;
        }
        startForeground(NOTIF_ID, buildNotification());
        if (!sRunning) {
            sRunning = true;
            NovaPrefs.setHudEnabled(this, true);
            attachOverlay();
            Choreographer.getInstance().postFrameCallback(frameCallback);
            handler.post(telemetryUpdater);
        }
        return START_STICKY;
    }

    private void attachOverlay() {
        windowManager = (WindowManager) getSystemService(Context.WINDOW_SERVICE);
        if (windowManager == null) {
            stopSelf();
            return;
        }
        hudView = LayoutInflater.from(this).inflate(R.layout.view_nova_hud, null);
        txtFps = hudView.findViewById(R.id.hud_fps);
        txtCpu = hudView.findViewById(R.id.hud_cpu);
        txtRam = hudView.findViewById(R.id.hud_ram);
        txtTemp = hudView.findViewById(R.id.hud_temp);

        layoutParams = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                        | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT);
        layoutParams.gravity = Gravity.TOP | Gravity.START;
        layoutParams.x = NovaPrefs.getHudX(this);
        layoutParams.y = NovaPrefs.getHudY(this);

        hudView.setOnTouchListener(new View.OnTouchListener() {
            private int startX;
            private int startY;
            private float touchX;
            private float touchY;

            @Override
            public boolean onTouch(View v, MotionEvent event) {
                switch (event.getAction()) {
                    case MotionEvent.ACTION_DOWN:
                        startX = layoutParams.x;
                        startY = layoutParams.y;
                        touchX = event.getRawX();
                        touchY = event.getRawY();
                        return true;
                    case MotionEvent.ACTION_MOVE:
                        layoutParams.x = startX + (int) (event.getRawX() - touchX);
                        layoutParams.y = startY + (int) (event.getRawY() - touchY);
                        if (windowManager != null && hudView != null) {
                            windowManager.updateViewLayout(hudView, layoutParams);
                        }
                        return true;
                    case MotionEvent.ACTION_UP:
                        NovaPrefs.setHudPosition(NovaHudService.this, layoutParams.x, layoutParams.y);
                        return true;
                    default:
                        return false;
                }
            }
        });

        windowManager.addView(hudView, layoutParams);
    }

    @Override
    public void onDestroy() {
        sRunning = false;
        NovaPrefs.setHudEnabled(this, false);
        handler.removeCallbacks(telemetryUpdater);
        Choreographer.getInstance().removeFrameCallback(frameCallback);
        if (windowManager != null && hudView != null) {
            try {
                windowManager.removeView(hudView);
            } catch (Exception ignored) {
            }
            hudView = null;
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
                    CHANNEL_ID,
                    getString(R.string.notif_channel_services),
                    NotificationManager.IMPORTANCE_LOW);
            ch.setShowBadge(false);
            nm.createNotificationChannel(ch);
        }
    }

    private Notification buildNotification() {
        Intent openIntent = new Intent(this, NovaMainActivity.class);
        PendingIntent pi = PendingIntent.getActivity(this, 0, openIntent, 0);
        return new Notification.Builder(this, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_hud)
                .setContentTitle(getString(R.string.notif_hud_title))
                .setContentText(getString(R.string.notif_hud_text))
                .setContentIntent(pi)
                .setOngoing(true)
                .build();
    }
}
