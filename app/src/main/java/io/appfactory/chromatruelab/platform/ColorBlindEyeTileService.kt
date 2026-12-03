package io.appfactory.chromatruelab.platform

import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.Intent
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import io.appfactory.chromatruelab.MainActivity
import io.appfactory.chromatruelab.R

/**
 * Quick Settings Tile ("Color-Blind Eye") launching ChromaTrue directly into
 * live daltonization + spoken color-namer HUD from anywhere on Android.
 */
class ColorBlindEyeTileService : TileService() {
    override fun onStartListening() {
        super.onStartListening()
        val localized = AppLocaleManager.wrapContext(this)
        qsTile?.apply {
            state = Tile.STATE_ACTIVE
            label = localized.getString(R.string.tile_color_blind_eye)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                subtitle = localized.getString(R.string.tile_subtitle_live_namers)
            }
            updateTile()
        }
    }

    @SuppressLint("StartActivityAndCollapseDeprecated")
    override fun onClick() {
        super.onClick()
        val intent =
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(MainActivity.EXTRA_LAUNCH_MODE, MainActivity.MODE_COLOR_BLIND_EYE)
            }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val pendingIntent =
                PendingIntent.getActivity(
                    this,
                    REQUEST_CODE_TILE,
                    intent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                )
            startActivityAndCollapse(pendingIntent)
        } else {
            @Suppress("DEPRECATION")
            startActivityAndCollapse(intent)
        }
    }

    companion object {
        private const val REQUEST_CODE_TILE = 4102
    }
}
