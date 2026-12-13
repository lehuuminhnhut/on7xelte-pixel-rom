package com.novaos.tool.tile;

import android.service.quicksettings.Tile;
import android.service.quicksettings.TileService;

import com.novaos.tool.core.NovaPrefs;
import com.novaos.tool.core.PerformanceProfileManager;

public class NovaProfileTileService extends TileService {
    @Override
    public void onStartListening() {
        super.onStartListening();
        updateTile();
    }

    @Override
    public void onClick() {
        super.onClick();
        String current = NovaPrefs.getProfile(this);
        String next = PerformanceProfileManager.nextProfile(current);
        PerformanceProfileManager.applyProfile(this, next);
        updateTile();
    }

    private void updateTile() {
        Tile tile = getQsTile();
        if (tile == null) {
            return;
        }
        String profile = NovaPrefs.getProfile(this);
        tile.setLabel("Nova: " + PerformanceProfileManager.displayTag(profile));
        tile.setSubtitle(PerformanceProfileManager.PROFILE_GAMING.equals(profile)
                ? "1586 MHz Turbo"
                : PerformanceProfileManager.PROFILE_PERFORMANCE.equals(profile)
                ? "1352 MHz Fast"
                : PerformanceProfileManager.PROFILE_BATTERY.equals(profile)
                ? "754 MHz Saver"
                : "1144 MHz Smooth");
        tile.setState(PerformanceProfileManager.PROFILE_BATTERY.equals(profile)
                ? Tile.STATE_INACTIVE
                : Tile.STATE_ACTIVE);
        tile.updateTile();
    }
}
