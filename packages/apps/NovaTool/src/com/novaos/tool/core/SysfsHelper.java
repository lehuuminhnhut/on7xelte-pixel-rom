package com.novaos.tool.core;

import android.app.ActivityManager;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.BatteryManager;
import android.os.Environment;
import android.os.StatFs;
import android.os.SystemProperties;
import android.util.Log;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class SysfsHelper {
    private static final String TAG = "NovaSysfs";

    public static final String CPU0_CUR_FREQ = "/sys/devices/system/cpu/cpu0/cpufreq/scaling_cur_freq";
    public static final String CPU4_CUR_FREQ = "/sys/devices/system/cpu/cpu4/cpufreq/scaling_cur_freq";
    public static final String CPU0_MAX_FREQ = "/sys/devices/system/cpu/cpu0/cpufreq/scaling_max_freq";
    public static final String CPU0_GOV = "/sys/devices/system/cpu/cpu0/cpufreq/scaling_governor";

    public static final String CPU0_INTERACTIVE = "/sys/devices/system/cpu/cpu0/cpufreq/interactive/";
    public static final String CPU4_INTERACTIVE = "/sys/devices/system/cpu/cpu4/cpufreq/interactive/";

    public static final String EMMC_READ_AHEAD = "/sys/block/mmcblk0/queue/read_ahead_kb";
    public static final String EMMC_SCHEDULER = "/sys/block/mmcblk0/queue/scheduler";

    public static final String ZRAM_COMP_ALGO = "/sys/block/zram0/comp_algorithm";
    public static final String ZRAM_ORIG_SIZE = "/sys/block/zram0/orig_data_size";
    public static final String ZRAM_COMPR_SIZE = "/sys/block/zram0/compr_data_size";
    public static final String ZRAM_MM_STAT = "/sys/block/zram0/mm_stat";

    public static final String BATT_SLATE_MODE = "/sys/class/power_supply/battery/batt_slate_mode";
    public static final String BATT_CURRENT_NOW = "/sys/class/power_supply/battery/current_now";

    public static final String TOUCHKEY_ENABLED = "/sys/class/sec/sec_touchkey/input/enabled";
    public static final String FRONT_FLASH_NODE = "/sys/class/camera/flash/front_flash";

    private SysfsHelper() {
    }

    public static boolean exists(String path) {
        return new File(path).exists();
    }

    public static boolean isWritable(String path) {
        File f = new File(path);
        return f.exists() && f.canWrite();
    }

    public static String readLine(String path) {
        File f = new File(path);
        if (!f.exists() || !f.canRead()) {
            return null;
        }
        BufferedReader reader = null;
        try {
            reader = new BufferedReader(new FileReader(f));
            String line = reader.readLine();
            return line != null ? line.trim() : null;
        } catch (Exception e) {
            return null;
        } finally {
            if (reader != null) {
                try {
                    reader.close();
                } catch (Exception ignored) {
                }
            }
        }
    }

    public static String readAll(String path) {
        File f = new File(path);
        if (!f.exists() || !f.canRead()) {
            return null;
        }
        StringBuilder sb = new StringBuilder();
        BufferedReader reader = null;
        try {
            reader = new BufferedReader(new FileReader(f));
            String line;
            while ((line = reader.readLine()) != null) {
                if (sb.length() > 0) {
                    sb.append('\n');
                }
                sb.append(line);
            }
            return sb.toString();
        } catch (Exception e) {
            return null;
        } finally {
            if (reader != null) {
                try {
                    reader.close();
                } catch (Exception ignored) {
                }
            }
        }
    }

    public static boolean writeValue(String path, String value) {
        File f = new File(path);
        if (!f.exists()) {
            return false;
        }
        BufferedWriter writer = null;
        try {
            writer = new BufferedWriter(new FileWriter(f));
            writer.write(value);
            writer.flush();
            return true;
        } catch (Exception e) {
            Log.w(TAG, "Failed writing " + value + " to " + path + ": " + e.getMessage());
            return false;
        } finally {
            if (writer != null) {
                try {
                    writer.close();
                } catch (Exception ignored) {
                }
            }
        }
    }

    public static String getProp(String key, String fallback) {
        try {
            String val = SystemProperties.get(key, fallback);
            return (val == null || val.isEmpty()) ? fallback : val;
        } catch (Exception e) {
            return fallback;
        }
    }

    public static int readFreqMhz(String path) {
        String raw = readLine(path);
        if (raw == null) {
            return 0;
        }
        try {
            return Integer.parseInt(raw) / 1000;
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    public static float readSocTempC() {
        for (int i = 0; i <= 4; i++) {
            String raw = readLine("/sys/class/thermal/thermal_zone" + i + "/temp");
            if (raw != null) {
                try {
                    float val = Float.parseFloat(raw);
                    if (val > 1000f) {
                        val = val / 1000f;
                    } else if (val > 120f) {
                        val = val / 10f;
                    }
                    if (val >= 10f && val <= 115f) {
                        return val;
                    }
                } catch (NumberFormatException ignored) {
                }
            }
        }
        return -1f;
    }

    public static String readActiveScheduler() {
        String raw = readLine(EMMC_SCHEDULER);
        if (raw == null) {
            return "unknown";
        }
        int start = raw.indexOf('[');
        int end = raw.indexOf(']');
        if (start >= 0 && end > start) {
            return raw.substring(start + 1, end);
        }
        return raw;
    }

    public static String readZramSummary() {
        String algo = readLine(ZRAM_COMP_ALGO);
        String algoName = "zram";
        if (algo != null) {
            int s = algo.indexOf('[');
            int e = algo.indexOf(']');
            if (s >= 0 && e > s) {
                algoName = algo.substring(s + 1, e).toUpperCase(Locale.US);
            }
        }
        long origBytes = 0L;
        long comprBytes = 0L;
        String mmStat = readLine(ZRAM_MM_STAT);
        if (mmStat != null) {
            String[] parts = mmStat.trim().split("\\s+");
            if (parts.length >= 2) {
                try {
                    origBytes = Long.parseLong(parts[0]);
                    comprBytes = Long.parseLong(parts[1]);
                } catch (NumberFormatException ignored) {
                }
            }
        } else {
            String o = readLine(ZRAM_ORIG_SIZE);
            String c = readLine(ZRAM_COMPR_SIZE);
            try {
                if (o != null) origBytes = Long.parseLong(o);
                if (c != null) comprBytes = Long.parseLong(c);
            } catch (NumberFormatException ignored) {
            }
        }
        long origMb = origBytes / (1024L * 1024L);
        long comprMb = comprBytes / (1024L * 1024L);
        return String.format(Locale.US, "ZRAM %s: %d->%d MB", algoName, origMb, comprMb);
    }

    public static String readKernelVersion() {
        String raw = readLine("/proc/version");
        if (raw == null) {
            return "Linux 3.18";
        }
        String[] parts = raw.split("\\s+");
        if (parts.length >= 3) {
            return parts[2];
        }
        return raw;
    }

    public static final class BatterySnapshot {
        public final int level;
        public final float tempC;
        public final int voltageMv;
        public final int currentMa;
        public final boolean charging;
        public final boolean plugged;
        public final boolean bypassActive;

        public BatterySnapshot(int level, float tempC, int voltageMv, int currentMa,
                boolean charging, boolean plugged, boolean bypassActive) {
            this.level = level;
            this.tempC = tempC;
            this.voltageMv = voltageMv;
            this.currentMa = currentMa;
            this.charging = charging;
            this.plugged = plugged;
            this.bypassActive = bypassActive;
        }
    }

    public static BatterySnapshot readBattery(Context ctx) {
        Intent status = ctx.registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        int level = 0;
        float tempC = 0f;
        int voltageMv = 0;
        boolean charging = false;
        boolean plugged = false;
        if (status != null) {
            int rawLevel = status.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
            int scale = status.getIntExtra(BatteryManager.EXTRA_SCALE, 100);
            if (rawLevel >= 0 && scale > 0) {
                level = (rawLevel * 100) / scale;
            }
            tempC = status.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) / 10f;
            voltageMv = status.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 0);
            int st = status.getIntExtra(BatteryManager.EXTRA_STATUS, -1);
            charging = (st == BatteryManager.BATTERY_STATUS_CHARGING || st == BatteryManager.BATTERY_STATUS_FULL);
            plugged = status.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) != 0;
        }
        int currentMa = 0;
        BatteryManager bm = (BatteryManager) ctx.getSystemService(Context.BATTERY_SERVICE);
        if (bm != null) {
            int microA = bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW);
            if (microA != Integer.MIN_VALUE && microA != 0) {
                currentMa = Math.abs(microA) > 10000 ? (microA / 1000) : microA;
            }
        }
        if (currentMa == 0) {
            String rawCur = readLine(BATT_CURRENT_NOW);
            if (rawCur != null) {
                try {
                    int val = Integer.parseInt(rawCur);
                    currentMa = Math.abs(val) > 10000 ? (val / 1000) : val;
                } catch (NumberFormatException ignored) {
                }
            }
        }
        String slate = readLine(BATT_SLATE_MODE);
        boolean bypass = "1".equals(slate);
        return new BatterySnapshot(level, tempC, voltageMv, currentMa, charging, plugged, bypass);
    }

    public static final class RamSnapshot {
        public final long usedMb;
        public final long totalMb;
        public final long availMb;

        public RamSnapshot(long usedMb, long totalMb, long availMb) {
            this.usedMb = usedMb;
            this.totalMb = totalMb;
            this.availMb = availMb;
        }
    }

    public static RamSnapshot readRam(Context ctx) {
        ActivityManager am = (ActivityManager) ctx.getSystemService(Context.ACTIVITY_SERVICE);
        ActivityManager.MemoryInfo mi = new ActivityManager.MemoryInfo();
        if (am != null) {
            am.getMemoryInfo(mi);
        }
        long totalMb = mi.totalMem / (1024L * 1024L);
        long availMb = mi.availMem / (1024L * 1024L);
        long usedMb = Math.max(0L, totalMb - availMb);
        return new RamSnapshot(usedMb, totalMb, availMb);
    }

    public static float readFreeStorageGb() {
        try {
            StatFs stat = new StatFs(Environment.getDataDirectory().getPath());
            return stat.getAvailableBytes() / (1024f * 1024f * 1024f);
        } catch (Exception e) {
            return 0f;
        }
    }

    public static final class HealthItem {
        public final String name;
        public final String value;
        public final boolean ok;

        public HealthItem(String name, String value, boolean ok) {
            this.name = name;
            this.value = value;
            this.ok = ok;
        }
    }

    public static List<HealthItem> runNovaHealthAudit() {
        List<HealthItem> items = new ArrayList<>();
        String ver = getProp("ro.novaos.version", getProp("ro.build.display.id", "unknown"));
        items.add(new HealthItem("NovaOS Identity", ver, ver.toLowerCase(Locale.US).contains("novaos")));

        String dev = getProp("ro.product.device", "unknown");
        items.add(new HealthItem("Device Codename", dev, "on7xelte".equals(dev)));

        String kernel = readKernelVersion();
        items.add(new HealthItem("Custom Kernel", kernel, kernel.contains("NovaKernel")));

        String swaps = readAll("/proc/swaps");
        boolean zramOn = swaps != null && swaps.contains("zram0");
        items.add(new HealthItem("ZRAM 1.5GB LZ4", zramOn ? readZramSummary() : "Inactive", zramOn));

        String hiFreq = readLine(CPU0_INTERACTIVE + "hispeed_freq");
        items.add(new HealthItem("CPU0 hispeed_freq", hiFreq != null ? hiFreq + " kHz" : "N/A", hiFreq != null));

        String sched = readActiveScheduler();
        items.add(new HealthItem("eMMC Scheduler", sched, "noop".equals(sched)));

        String ra = readLine(EMMC_READ_AHEAD);
        items.add(new HealthItem("eMMC read_ahead_kb", ra != null ? ra + " KB" : "N/A", ra != null));

        String blur = getProp("ro.surface_flinger.supports_background_blur", "unknown");
        items.add(new HealthItem("SurfaceFlinger Blur", blur, "false".equals(blur)));

        String adbSec = getProp("ro.adb.secure", "0");
        items.add(new HealthItem("ADB Secure", "1".equals(adbSec) ? "Hardened (1)" : adbSec, "1".equals(adbSec)));

        boolean slateReady = isWritable(BATT_SLATE_MODE);
        items.add(new HealthItem("Hardware Bypass Node", slateReady ? "batt_slate_mode Ready" : "Read-only / N/A", slateReady));

        return items;
    }
}
