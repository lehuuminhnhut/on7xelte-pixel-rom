package com.novaos.tool.tile;

import android.content.Intent;
import android.provider.Settings;
import android.service.quicksettings.Tile;
import android.service.quicksettings.TileService;

import com.novaos.tool.service.NovaHudService;

public class NovaHudTileService extends TileService {
    @Override
    public void onStartListening() {
        super.onStartListening();
        updateTile();
    }

    @Override
    public void onClick() {
        super.onClick();
        Intent svc = new Intent(this, NovaHudService.class);
        if (NovaHudService.isRunning()) {
            stopService(svc);
        } else if (Settings.canDrawOverlays(this)) {
            startForegroundService(svc);
        }
        updateTile();
    }

    private void updateTile() {
        Tile tile = getQsTile();
        if (tile == null) {
            return;
        }
        boolean active = NovaHudService.isRunning();
        tile.setState(active ? Tile.STATE_ACTIVE : Tile.STATE_INACTIVE);
        tile.setSubtitle(active ? "FPS / CPU On" : "Off");
        tile.updateTile();
    }
}
