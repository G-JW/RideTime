package com.gjw.ridetime.platform

import android.content.Context
import android.content.Intent
import android.content.pm.ShortcutInfo
import android.content.pm.ShortcutManager
import android.graphics.drawable.Icon
import com.gjw.ridetime.EntryActivity
import com.gjw.ridetime.R

class DesktopShortcuts(private val context: Context) {
    private val manager = context.getSystemService(ShortcutManager::class.java)
    private val fallbackId = "settings_dynamic"

    private fun settings(id: String) = ShortcutInfo.Builder(context, id)
        .setShortLabel(context.getString(R.string.settings))
        .setIcon(Icon.createWithResource(context, R.drawable.shortcut_gear))
        .setIntent(Intent(context, EntryActivity::class.java).setAction(EntryActivity.SETTINGS))
        .build()

    // Static IDs are immutable. Never publish a second settings row if the system lists it.
    fun ensureSettings() {
        val service = manager ?: return
        try {
            val registered = service.manifestShortcuts.any { it.id == "open_settings" && it.isEnabled }
            val dynamic = service.dynamicShortcuts.any { it.id == fallbackId }
            if (registered && dynamic) service.removeDynamicShortcuts(listOf(fallbackId))
            if (!registered && !dynamic) service.addDynamicShortcuts(listOf(settings(fallbackId)))
        } catch (_: RuntimeException) {
            // A locked profile or vendor launcher must not prevent entry to the app.
        }
    }

    fun pinSettings(): Boolean = try {
        manager?.isRequestPinShortcutSupported == true &&
            manager.requestPinShortcut(settings("settings_pinned"), null)
    } catch (_: RuntimeException) {
        false
    }
}
