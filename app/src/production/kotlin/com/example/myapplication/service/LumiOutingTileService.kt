package com.example.myapplication.service

import android.app.PendingIntent
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.example.myapplication.data.LanguageManager
import com.example.myapplication.data.PreferencesManager
import com.example.myapplication.session.AppLocalization

/**
 * 1-Tap Quick Settings Tile for Dust Lumi Outing Mode.
 * Users can swipe down Android Quick Settings anytime to toggle Dust Lumi ON/OFF.
 */
class LumiOutingTileService : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        refreshTileState()
    }

    override fun onClick() {
        super.onClick()
        val active = IrisBuddyOverlayService.isRunning.value
        val nextActive: Boolean
        if (active) {
            IrisBuddyOverlayService.stop(this)
            nextActive = false
        } else if (IrisBuddyOverlayService.canDrawOverlays(this)) {
            IrisBuddyOverlayService.start(this)
            nextActive = true
        } else {
            nextActive = false
            val intent = Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:$packageName")
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                val pending = PendingIntent.getActivity(
                    this,
                    3045,
                    intent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                startActivityAndCollapse(pending)
            } else {
                runCatching { startActivity(intent) }
            }
        }
        refreshTileState(isOnOverride = nextActive)
    }

    private fun refreshTileState(isOnOverride: Boolean? = null) {
        val tile = qsTile ?: return
        val lang = AppLocalization.resolveEffectiveLang(LanguageManager.effectiveLanguage(this))
        val isOn = isOnOverride ?: (IrisBuddyOverlayService.isRunning.value || PreferencesManager(this).isLumiOutingEnabled)
        tile.label = AppLocalization.get(lang, "lumi_outing_tile_label")
        tile.state = if (isOn && IrisBuddyOverlayService.canDrawOverlays(this)) {
            Tile.STATE_ACTIVE
        } else {
            Tile.STATE_INACTIVE
        }
        tile.updateTile()
    }
}
