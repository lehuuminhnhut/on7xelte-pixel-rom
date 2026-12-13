package com.novaos.tool.ui;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.Typeface;
import android.hardware.camera2.CameraCharacteristics;
import android.hardware.camera2.CameraManager;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.widget.CompoundButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.SwitchCompat;

import com.novaos.tool.R;
import com.novaos.tool.core.NovaPrefs;
import com.novaos.tool.core.PerformanceProfileManager;
import com.novaos.tool.core.SysfsHelper;
import com.novaos.tool.service.BatteryGuardService;
import com.novaos.tool.service.CaffeineService;
import com.novaos.tool.service.NovaHudService;

import java.util.List;
import java.util.Locale;

public class NovaMainActivity extends AppCompatActivity {
    private static final int TAB_DASHBOARD = 0;
    private static final int TAB_PERFORMANCE = 1;
    private static final int TAB_TOOLS = 2;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private boolean pollingActive = false;
    private boolean bindingControls = false;
    private boolean rearTorchOn = false;
    private boolean frontFlashOn = false;
    private String rearCameraId = null;

    // Navigation & tabs
    private ScrollView mainScroll;
    private View tabDashboard;
    private View tabPerformance;
    private View tabTools;
    private View navBtnDashboard;
    private View navBtnPerformance;
    private View navBtnTools;
    private ImageView navIcDashboard;
    private ImageView navIcPerformance;
    private ImageView navIcTools;
    private TextView navTxtDashboard;
    private TextView navTxtPerformance;
    private TextView navTxtTools;

    // Header
    private TextView txtHeaderProfile;

    // Dashboard views
    private TextView txtRomIdentity;
    private TextView txtKernelIdentity;
    private TextView txtLiveCpuPct;
    private LiveSparklineView sparklineCpu;
    private TextView txtCpuClusters;
    private TextView txtCpuTemp;
    private TextView txtRamMain;
    private TextView txtZramSub;
    private TextView txtBattMain;
    private TextView txtBattSub;
    private TextView txtStorageMain;
    private TextView txtStorageSub;
    private TextView txtGovMain;
    private TextView txtGovSub;
    private TextView txtQuickHudLabel;
    private TextView txtDashboardBanner;

    // Performance tab views
    private View cardProfBattery;
    private View cardProfBalanced;
    private View cardProfPerformance;
    private View cardProfGaming;
    private SwitchCompat switchHud;
    private SwitchCompat switchTouchkeyLock;
    private TextView pillAnim0;
    private TextView pillAnim05;
    private TextView pillAnim075;
    private TextView pillAnim1;
    private TextView pillRa128;
    private TextView pillRa256;
    private TextView pillRa512;
    private TextView pillRa1024;

    // Tools tab views
    private TextView txtSlateSupport;
    private SwitchCompat switchBatteryGuard;
    private SwitchCompat switchBypassNow;
    private TextView pillLim75;
    private TextView pillLim80;
    private TextView pillLim85;
    private TextView pillLim90;
    private TextView pillLim95;
    private SwitchCompat switchRearTorch;
    private SwitchCompat switchFrontFlash;
    private SwitchCompat switchCaffeine;
    private LinearLayout containerHealthItems;

    private final Runnable telemetryRunnable = new Runnable() {
        @Override
        public void run() {
            if (!pollingActive) {
                return;
            }
            refreshLiveTelemetry();
            handler.postDelayed(this, 1000L);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_nova_main);
        bindViews();
        detectRearCamera();
        setupNavigation();
        setupDashboardActions();
        setupPerformanceControls();
        setupToolsControls();
        populateIdentity();
        selectTab(TAB_DASHBOARD);
    }

    @Override
    protected void onResume() {
        super.onResume();
        syncControlStates();
        refreshHealthAudit();
        pollingActive = true;
        handler.removeCallbacks(telemetryRunnable);
        handler.post(telemetryRunnable);
    }

    @Override
    protected void onPause() {
        pollingActive = false;
        handler.removeCallbacks(telemetryRunnable);
        super.onPause();
    }

    private void bindViews() {
        mainScroll = findViewById(R.id.main_scroll);
        tabDashboard = findViewById(R.id.tab_dashboard);
        tabPerformance = findViewById(R.id.tab_performance);
        tabTools = findViewById(R.id.tab_tools);

        navBtnDashboard = findViewById(R.id.nav_btn_dashboard);
        navBtnPerformance = findViewById(R.id.nav_btn_performance);
        navBtnTools = findViewById(R.id.nav_btn_tools);
        navIcDashboard = findViewById(R.id.nav_ic_dashboard);
        navIcPerformance = findViewById(R.id.nav_ic_performance);
        navIcTools = findViewById(R.id.nav_ic_tools);
        navTxtDashboard = findViewById(R.id.nav_txt_dashboard);
        navTxtPerformance = findViewById(R.id.nav_txt_performance);
        navTxtTools = findViewById(R.id.nav_txt_tools);

        txtHeaderProfile = findViewById(R.id.txt_header_profile);

        txtRomIdentity = findViewById(R.id.txt_rom_identity);
        txtKernelIdentity = findViewById(R.id.txt_kernel_identity);
        txtLiveCpuPct = findViewById(R.id.txt_live_cpu_pct);
        sparklineCpu = findViewById(R.id.sparkline_cpu);
        txtCpuClusters = findViewById(R.id.txt_cpu_clusters);
        txtCpuTemp = findViewById(R.id.txt_cpu_temp);
        txtRamMain = findViewById(R.id.txt_ram_main);
        txtZramSub = findViewById(R.id.txt_zram_sub);
        txtBattMain = findViewById(R.id.txt_batt_main);
        txtBattSub = findViewById(R.id.txt_batt_sub);
        txtStorageMain = findViewById(R.id.txt_storage_main);
        txtStorageSub = findViewById(R.id.txt_storage_sub);
        txtGovMain = findViewById(R.id.txt_gov_main);
        txtGovSub = findViewById(R.id.txt_gov_sub);
        txtQuickHudLabel = findViewById(R.id.txt_quick_hud_label);
        txtDashboardBanner = findViewById(R.id.txt_dashboard_banner);

        cardProfBattery = findViewById(R.id.card_prof_battery);
        cardProfBalanced = findViewById(R.id.card_prof_balanced);
        cardProfPerformance = findViewById(R.id.card_prof_performance);
        cardProfGaming = findViewById(R.id.card_prof_gaming);
        switchHud = findViewById(R.id.switch_hud);
        switchTouchkeyLock = findViewById(R.id.switch_touchkey_lock);
        pillAnim0 = findViewById(R.id.pill_anim_0);
        pillAnim05 = findViewById(R.id.pill_anim_05);
        pillAnim075 = findViewById(R.id.pill_anim_075);
        pillAnim1 = findViewById(R.id.pill_anim_1);
        pillRa128 = findViewById(R.id.pill_ra_128);
        pillRa256 = findViewById(R.id.pill_ra_256);
        pillRa512 = findViewById(R.id.pill_ra_512);
        pillRa1024 = findViewById(R.id.pill_ra_1024);

        txtSlateSupport = findViewById(R.id.txt_slate_support);
        switchBatteryGuard = findViewById(R.id.switch_battery_guard);
        switchBypassNow = findViewById(R.id.switch_bypass_now);
        pillLim75 = findViewById(R.id.pill_lim_75);
        pillLim80 = findViewById(R.id.pill_lim_80);
        pillLim85 = findViewById(R.id.pill_lim_85);
        pillLim90 = findViewById(R.id.pill_lim_90);
        pillLim95 = findViewById(R.id.pill_lim_95);
        switchRearTorch = findViewById(R.id.switch_rear_torch);
        switchFrontFlash = findViewById(R.id.switch_front_flash);
        switchCaffeine = findViewById(R.id.switch_caffeine);
        containerHealthItems = findViewById(R.id.container_health_items);
    }

    private void populateIdentity() {
        String ver = SysfsHelper.getProp("ro.novaos.version", "NovaOS 11");
        String model = SysfsHelper.getProp("ro.product.model", "SM-G610F");
        txtRomIdentity.setText(ver + " • " + model);
        txtKernelIdentity.setText(SysfsHelper.readKernelVersion());
    }

    private void setupNavigation() {
        navBtnDashboard.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                selectTab(TAB_DASHBOARD);
            }
        });
        navBtnPerformance.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                selectTab(TAB_PERFORMANCE);
            }
        });
        navBtnTools.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                selectTab(TAB_TOOLS);
                refreshHealthAudit();
            }
        });
        View activePill = findViewById(R.id.pill_active_profile);
        activePill.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                selectTab(TAB_PERFORMANCE);
            }
        });
    }

    private void selectTab(int tab) {
        tabDashboard.setVisibility(tab == TAB_DASHBOARD ? View.VISIBLE : View.GONE);
        tabPerformance.setVisibility(tab == TAB_PERFORMANCE ? View.VISIBLE : View.GONE);
        tabTools.setVisibility(tab == TAB_TOOLS ? View.VISIBLE : View.GONE);

        styleNavButton(navBtnDashboard, navIcDashboard, navTxtDashboard, tab == TAB_DASHBOARD);
        styleNavButton(navBtnPerformance, navIcPerformance, navTxtPerformance, tab == TAB_PERFORMANCE);
        styleNavButton(navBtnTools, navIcTools, navTxtTools, tab == TAB_TOOLS);

        mainScroll.smoothScrollTo(0, 0);
    }

    private void styleNavButton(View btn, ImageView icon, TextView label, boolean active) {
        btn.setBackgroundResource(active ? R.drawable.bg_nav_active : 0);
        int tint = getColor(active ? R.color.nova_accent : R.color.nova_text_secondary);
        icon.setColorFilter(tint);
        label.setTextColor(tint);
    }

    private void setupDashboardActions() {
        findViewById(R.id.btn_quick_ram).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                PerformanceProfileManager.RamBoostResult res =
                        PerformanceProfileManager.smartRamBoost(NovaMainActivity.this);
                showBanner(String.format(Locale.US,
                        "Smart RAM Boost: đã dọn %d tiến trình nền • giải phóng +%d MB",
                        res.trimmedApps, res.freedMb));
                refreshLiveTelemetry();
            }
        });

        findViewById(R.id.btn_quick_hud).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                toggleHud(!NovaHudService.isRunning());
            }
        });

        findViewById(R.id.btn_quick_audit).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                selectTab(TAB_TOOLS);
                refreshHealthAudit();
            }
        });
    }

    private void setupPerformanceControls() {
        cardProfBattery.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                applyAndHighlightProfile(PerformanceProfileManager.PROFILE_BATTERY);
            }
        });
        cardProfBalanced.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                applyAndHighlightProfile(PerformanceProfileManager.PROFILE_BALANCED);
            }
        });
        cardProfPerformance.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                applyAndHighlightProfile(PerformanceProfileManager.PROFILE_PERFORMANCE);
            }
        });
        cardProfGaming.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                applyAndHighlightProfile(PerformanceProfileManager.PROFILE_GAMING);
            }
        });

        switchHud.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                if (bindingControls) return;
                toggleHud(isChecked);
            }
        });

        switchTouchkeyLock.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                if (bindingControls) return;
                boolean ok = PerformanceProfileManager.setTouchkeyLocked(isChecked);
                Toast.makeText(NovaMainActivity.this,
                        ok ? (isChecked ? "Đã khóa 2 phím cảm ứng dưới màn hình" : "Đã mở khóa phím cảm ứng")
                                : "Không thể ghi node touchkey trên kernel này",
                        Toast.LENGTH_SHORT).show();
            }
        });

        View.OnClickListener animListener = new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                float scale = 0.75f;
                int id = v.getId();
                if (id == R.id.pill_anim_0) scale = 0.0f;
                else if (id == R.id.pill_anim_05) scale = 0.5f;
                else if (id == R.id.pill_anim_075) scale = 0.75f;
                else if (id == R.id.pill_anim_1) scale = 1.0f;
                PerformanceProfileManager.setAnimationScale(NovaMainActivity.this, scale);
                highlightAnimationPills(scale);
                Toast.makeText(NovaMainActivity.this,
                        String.format(Locale.US, "Tốc độ hiệu ứng: %.2fx", scale),
                        Toast.LENGTH_SHORT).show();
            }
        };
        pillAnim0.setOnClickListener(animListener);
        pillAnim05.setOnClickListener(animListener);
        pillAnim075.setOnClickListener(animListener);
        pillAnim1.setOnClickListener(animListener);

        View.OnClickListener raListener = new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                int kb = 128;
                int id = v.getId();
                if (id == R.id.pill_ra_256) kb = 256;
                else if (id == R.id.pill_ra_512) kb = 512;
                else if (id == R.id.pill_ra_1024) kb = 1024;
                PerformanceProfileManager.applyReadAhead(NovaMainActivity.this, kb);
                highlightReadAheadPills(kb);
                Toast.makeText(NovaMainActivity.this, "eMMC read_ahead_kb = " + kb + " KB", Toast.LENGTH_SHORT).show();
            }
        };
        pillRa128.setOnClickListener(raListener);
        pillRa256.setOnClickListener(raListener);
        pillRa512.setOnClickListener(raListener);
        pillRa1024.setOnClickListener(raListener);
    }

    private void setupToolsControls() {
        switchBatteryGuard.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                if (bindingControls) return;
                NovaPrefs.setGuardEnabled(NovaMainActivity.this, isChecked);
                Intent svc = new Intent(NovaMainActivity.this, BatteryGuardService.class);
                if (isChecked) {
                    startForegroundService(svc);
                } else {
                    stopService(svc);
                }
            }
        });

        switchBypassNow.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                if (bindingControls) return;
                NovaPrefs.setManualBypass(NovaMainActivity.this, isChecked);
                boolean ok = PerformanceProfileManager.setBypassCharging(isChecked);
                Toast.makeText(NovaMainActivity.this,
                        ok ? (isChecked ? "Đã tạm dừng sạc (Bypass Charging)" : "Đã bật sạc bình thường")
                                : "Kernel không hỗ trợ ghi batt_slate_mode",
                        Toast.LENGTH_SHORT).show();
            }
        });

        View.OnClickListener limListener = new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                int lim = 80;
                int id = v.getId();
                if (id == R.id.pill_lim_75) lim = 75;
                else if (id == R.id.pill_lim_85) lim = 85;
                else if (id == R.id.pill_lim_90) lim = 90;
                else if (id == R.id.pill_lim_95) lim = 95;
                NovaPrefs.setGuardLimit(NovaMainActivity.this, lim);
                highlightLimitPills(lim);
                if (NovaPrefs.isGuardEnabled(NovaMainActivity.this)) {
                    startForegroundService(new Intent(NovaMainActivity.this, BatteryGuardService.class));
                }
            }
        };
        pillLim75.setOnClickListener(limListener);
        pillLim80.setOnClickListener(limListener);
        pillLim85.setOnClickListener(limListener);
        pillLim90.setOnClickListener(limListener);
        pillLim95.setOnClickListener(limListener);

        switchRearTorch.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                if (bindingControls) return;
                toggleRearTorch(isChecked);
            }
        });

        switchFrontFlash.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                if (bindingControls) return;
                frontFlashOn = isChecked;
                boolean ok = PerformanceProfileManager.setFrontFlash(isChecked);
                if (!ok) {
                    Toast.makeText(NovaMainActivity.this,
                            "Node front_flash chưa khả dụng trên phiên bản kernel này",
                            Toast.LENGTH_SHORT).show();
                }
            }
        });

        switchCaffeine.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                if (bindingControls) return;
                Intent svc = new Intent(NovaMainActivity.this, CaffeineService.class);
                if (isChecked) {
                    startForegroundService(svc);
                } else {
                    stopService(svc);
                }
            }
        });

        findViewById(R.id.btn_copy_report).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                copyHealthReport();
            }
        });
    }

    private void syncControlStates() {
        bindingControls = true;
        try {
            String profile = NovaPrefs.getProfile(this);
            highlightProfileCards(profile);
            txtHeaderProfile.setText(PerformanceProfileManager.displayTag(profile));

            boolean hudOn = NovaHudService.isRunning();
            switchHud.setChecked(hudOn);
            txtQuickHudLabel.setText(hudOn ? "HUD: BẬT" : getString(R.string.action_hud_toggle));

            boolean touchkeyAvail = SysfsHelper.exists(SysfsHelper.TOUCHKEY_ENABLED);
            switchTouchkeyLock.setEnabled(touchkeyAvail);
            switchTouchkeyLock.setChecked(PerformanceProfileManager.isTouchkeyLocked());

            highlightAnimationPills(PerformanceProfileManager.getAnimationScale(this));
            highlightReadAheadPills(NovaPrefs.getReadAheadKb(this));

            boolean slateOk = SysfsHelper.isWritable(SysfsHelper.BATT_SLATE_MODE);
            txtSlateSupport.setText(slateOk
                    ? "HARDWARE BYPASS: BATT_SLATE_MODE SẴN SÀNG"
                    : "HARDWARE BYPASS: CHỈ ĐỌC / CHƯA KÍCH HOẠT");
            txtSlateSupport.setTextColor(getColor(slateOk ? R.color.nova_accent : R.color.nova_amber));

            switchBatteryGuard.setChecked(NovaPrefs.isGuardEnabled(this));
            switchBypassNow.setChecked(NovaPrefs.isManualBypass(this));
            highlightLimitPills(NovaPrefs.getGuardLimit(this));

            switchRearTorch.setChecked(rearTorchOn);
            switchFrontFlash.setEnabled(SysfsHelper.exists(SysfsHelper.FRONT_FLASH_NODE));
            switchFrontFlash.setChecked(frontFlashOn);
            switchCaffeine.setChecked(CaffeineService.isRunning());
        } finally {
            bindingControls = false;
        }
    }

    private void applyAndHighlightProfile(String profile) {
        PerformanceProfileManager.applyProfile(this, profile);
        highlightProfileCards(profile);
        highlightReadAheadPills(NovaPrefs.getReadAheadKb(this));
        txtHeaderProfile.setText(PerformanceProfileManager.displayTag(profile));
        showBanner("Đã kích hoạt chế độ: " + PerformanceProfileManager.displayTag(profile));
        Toast.makeText(this, "Nova Profile: " + PerformanceProfileManager.displayTag(profile), Toast.LENGTH_SHORT).show();
        refreshLiveTelemetry();
    }

    private void highlightProfileCards(String active) {
        cardProfBattery.setBackgroundResource(
                PerformanceProfileManager.PROFILE_BATTERY.equals(active) ? R.drawable.bg_card_active : R.drawable.bg_card);
        cardProfBalanced.setBackgroundResource(
                PerformanceProfileManager.PROFILE_BALANCED.equals(active) ? R.drawable.bg_card_active : R.drawable.bg_card);
        cardProfPerformance.setBackgroundResource(
                PerformanceProfileManager.PROFILE_PERFORMANCE.equals(active) ? R.drawable.bg_card_active : R.drawable.bg_card);
        cardProfGaming.setBackgroundResource(
                PerformanceProfileManager.PROFILE_GAMING.equals(active) ? R.drawable.bg_card_active : R.drawable.bg_card);
    }

    private void stylePill(TextView pill, boolean active) {
        pill.setBackgroundResource(active ? R.drawable.bg_pill_active : R.drawable.bg_pill);
        pill.setTextColor(getColor(active ? R.color.nova_on_accent : R.color.nova_text_primary));
    }

    private void highlightAnimationPills(float scale) {
        stylePill(pillAnim0, scale < 0.25f);
        stylePill(pillAnim05, scale >= 0.25f && scale < 0.62f);
        stylePill(pillAnim075, scale >= 0.62f && scale < 0.88f);
        stylePill(pillAnim1, scale >= 0.88f);
    }

    private void highlightReadAheadPills(int kb) {
        stylePill(pillRa128, kb <= 128);
        stylePill(pillRa256, kb > 128 && kb <= 256);
        stylePill(pillRa512, kb > 256 && kb <= 512);
        stylePill(pillRa1024, kb > 512);
    }

    private void highlightLimitPills(int lim) {
        stylePill(pillLim75, lim == 75);
        stylePill(pillLim80, lim == 80);
        stylePill(pillLim85, lim == 85);
        stylePill(pillLim90, lim == 90);
        stylePill(pillLim95, lim == 95);
    }

    private void toggleHud(boolean enable) {
        Intent svc = new Intent(this, NovaHudService.class);
        if (enable) {
            if (!Settings.canDrawOverlays(this)) {
                Toast.makeText(this, R.string.overlay_perm_needed, Toast.LENGTH_LONG).show();
                Intent perm = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:" + getPackageName()));
                startActivity(perm);
                syncControlStates();
                return;
            }
            startForegroundService(svc);
            showBanner("Đã bật Floating Gaming HUD (kéo thanh nổi để đổi vị trí)");
        } else {
            stopService(svc);
            showBanner("Đã tắt Floating Gaming HUD");
        }
        handler.postDelayed(new Runnable() {
            @Override
            public void run() {
                syncControlStates();
            }
        }, 250L);
    }

    private void detectRearCamera() {
        try {
            CameraManager cm = (CameraManager) getSystemService(Context.CAMERA_SERVICE);
            if (cm == null) return;
            for (String id : cm.getCameraIdList()) {
                CameraCharacteristics cc = cm.getCameraCharacteristics(id);
                Integer facing = cc.get(CameraCharacteristics.LENS_FACING);
                Boolean hasFlash = cc.get(CameraCharacteristics.FLASH_INFO_AVAILABLE);
                if (Boolean.TRUE.equals(hasFlash)
                        && facing != null
                        && facing == CameraCharacteristics.LENS_FACING_BACK) {
                    rearCameraId = id;
                    break;
                }
            }
        } catch (Exception ignored) {
        }
    }

    private void toggleRearTorch(boolean enable) {
        try {
            CameraManager cm = (CameraManager) getSystemService(Context.CAMERA_SERVICE);
            if (cm != null && rearCameraId != null) {
                cm.setTorchMode(rearCameraId, enable);
                rearTorchOn = enable;
            }
        } catch (Exception e) {
            Toast.makeText(this, "Không thể bật đèn flash sau", Toast.LENGTH_SHORT).show();
        }
    }

    private void refreshLiveTelemetry() {
        int c0 = SysfsHelper.readFreqMhz(SysfsHelper.CPU0_CUR_FREQ);
        int c4 = SysfsHelper.readFreqMhz(SysfsHelper.CPU4_CUR_FREQ);
        int maxMhz = SysfsHelper.readFreqMhz(SysfsHelper.CPU0_MAX_FREQ);
        if (maxMhz <= 0) {
            maxMhz = 1586;
        }
        int peakMhz = Math.max(c0, c4);
        txtLiveCpuPct.setText(String.format(Locale.US, "%d MHz", peakMhz));
        txtCpuClusters.setText(String.format(Locale.US, "C0: %d MHz  •  C1: %d MHz", c0, c4));

        float norm = (float) peakMhz / (float) maxMhz;
        sparklineCpu.pushSample(norm);
        if (norm >= 0.85f) {
            sparklineCpu.setAccentColor(getColor(R.color.nova_amber));
        } else {
            sparklineCpu.setAccentColor(getColor(R.color.nova_accent));
        }

        float socTemp = SysfsHelper.readSocTempC();
        txtCpuTemp.setText(socTemp > 0f
                ? String.format(Locale.US, "SOC: %.1f°C", socTemp)
                : "SOC: --°C");

        SysfsHelper.RamSnapshot ram = SysfsHelper.readRam(this);
        txtRamMain.setText(String.format(Locale.US, "%d / %d MB", ram.usedMb, ram.totalMb));
        txtZramSub.setText(SysfsHelper.readZramSummary());

        SysfsHelper.BatterySnapshot batt = SysfsHelper.readBattery(this);
        txtBattMain.setText(String.format(Locale.US, "%d%% • %.1f°C", batt.level, batt.tempC));
        String stateTag = batt.bypassActive ? "BYPASS" : (batt.charging ? "CHG" : "DIS");
        txtBattSub.setText(String.format(Locale.US, "%dmV • %dmA • %s", batt.voltageMv, batt.currentMa, stateTag));

        float freeGb = SysfsHelper.readFreeStorageGb();
        txtStorageMain.setText(String.format(Locale.US, "%.1f GB trống", freeGb));
        String sched = SysfsHelper.readActiveScheduler();
        String ra = SysfsHelper.readLine(SysfsHelper.EMMC_READ_AHEAD);
        txtStorageSub.setText(sched + " • " + (ra != null ? ra + " KB" : "-- KB"));

        String gov = SysfsHelper.readLine(SysfsHelper.CPU0_GOV);
        String hi = SysfsHelper.readLine(SysfsHelper.CPU0_INTERACTIVE + "hispeed_freq");
        txtGovMain.setText(gov != null ? gov : "interactive");
        if (hi != null) {
            try {
                txtGovSub.setText(String.format(Locale.US, "hispeed: %d MHz", Integer.parseInt(hi) / 1000));
            } catch (NumberFormatException e) {
                txtGovSub.setText("hispeed: " + hi);
            }
        }
    }

    private void refreshHealthAudit() {
        containerHealthItems.removeAllViews();
        List<SysfsHelper.HealthItem> items = SysfsHelper.runNovaHealthAudit();
        float density = getResources().getDisplayMetrics().density;
        int padV = (int) (7 * density);

        for (int i = 0; i < items.size(); i++) {
            SysfsHelper.HealthItem item = items.get(i);
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(0, padV, 0, padV);

            LinearLayout left = new LinearLayout(this);
            left.setOrientation(LinearLayout.VERTICAL);
            LinearLayout.LayoutParams leftLp = new LinearLayout.LayoutParams(
                    0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            left.setLayoutParams(leftLp);

            TextView nameView = new TextView(this);
            nameView.setText(item.name);
            nameView.setTextColor(getColor(R.color.nova_text_primary));
            nameView.setTextSize(13f);
            nameView.setTypeface(Typeface.DEFAULT_BOLD);

            TextView valView = new TextView(this);
            valView.setText(item.value);
            valView.setTextColor(getColor(R.color.nova_text_secondary));
            valView.setTextSize(11f);
            valView.setTypeface(Typeface.MONOSPACE);

            left.addView(nameView);
            left.addView(valView);

            TextView badge = new TextView(this);
            badge.setText(item.ok ? "PASS" : "INFO");
            badge.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
            badge.setTextSize(11f);
            badge.setPadding((int) (8 * density), (int) (3 * density), (int) (8 * density), (int) (3 * density));
            badge.setBackgroundResource(R.drawable.bg_pill);
            badge.setTextColor(getColor(item.ok ? R.color.nova_accent : R.color.nova_amber));

            row.addView(left);
            row.addView(badge);
            containerHealthItems.addView(row);

            if (i < items.size() - 1) {
                View divider = new View(this);
                divider.setLayoutParams(new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, (int) Math.max(1f, density)));
                divider.setBackgroundColor(getColor(R.color.nova_border));
                containerHealthItems.addView(divider);
            }
        }
    }

    private void copyHealthReport() {
        List<SysfsHelper.HealthItem> items = SysfsHelper.runNovaHealthAudit();
        StringBuilder sb = new StringBuilder();
        sb.append("=== NovaOS 11 Health Report (SM-G610F) ===\n");
        for (SysfsHelper.HealthItem item : items) {
            sb.append(item.ok ? "[PASS] " : "[INFO] ")
                    .append(item.name)
                    .append(": ")
                    .append(item.value)
                    .append('\n');
        }
        ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        if (cm != null) {
            cm.setPrimaryClip(ClipData.newPlainText("NovaOS Health Report", sb.toString()));
            Toast.makeText(this, R.string.report_copied, Toast.LENGTH_SHORT).show();
        }
    }

    private void showBanner(String message) {
        txtDashboardBanner.setText(message);
        txtDashboardBanner.setVisibility(View.VISIBLE);
    }
}
