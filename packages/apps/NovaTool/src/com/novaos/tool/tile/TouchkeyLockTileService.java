package com.novaos.tool.tile;

import android.service.quicksettings.Tile;
import android.service.quicksettings.TileService;

import com.novaos.tool.core.PerformanceProfileManager;

public class TouchkeyLockTileService extends TileService {
    @Override
    public void onStartListening() {
        super.onStartListening();
        updateTile();
    }

    @Override
    public void onClick() {
        super.onClick();
        boolean locked = PerformanceProfileManager.isTouchkeyLocked();
        PerformanceProfileManager.setTouchkeyLocked(!locked);
        updateTile();
    }

    private void updateTile() {
        Tile tile = getQsTile();
        if (tile == null) {
            return;
        }
        boolean locked = PerformanceProfileManager.isTouchkeyLocked();
        tile.setState(locked ? Tile.STATE_ACTIVE : Tile.STATE_INACTIVE);
        tile.setSubtitle(locked ? "Đã khóa phím" : "Bình thường");
        tile.updateTile();
    }
}
