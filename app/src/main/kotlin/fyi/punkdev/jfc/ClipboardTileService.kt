package fyi.punkdev.jfc

import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.Intent
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService

/** The Quick Settings tile. A tile cannot read the clipboard itself, so it opens the panel, which can. */
class ClipboardTileService : TileService() {
    override fun onStartListening() {
        super.onStartListening()
        // It switches nothing on or off, and Android would otherwise draw it as unavailable.
        qsTile?.apply { state = Tile.STATE_INACTIVE }?.updateTile()
    }

    /** From the lock screen it waits for the phone to be unlocked, as the clipboard is not for anyone to see. */
    override fun onClick() {
        super.onClick()
        if (isLocked) unlockAndRun(::openPanel) else openPanel()
    }

    @SuppressLint("StartActivityAndCollapseDeprecated") // The only way before Android 14.
    private fun openPanel() {
        val panel = Intent(this, ClipboardActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startActivityAndCollapse(PendingIntent.getActivity(this, 0, panel, PendingIntent.FLAG_IMMUTABLE))
        } else {
            @Suppress("DEPRECATION")
            startActivityAndCollapse(panel)
        }
    }
}
