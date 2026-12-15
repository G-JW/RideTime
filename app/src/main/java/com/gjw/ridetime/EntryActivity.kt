package com.gjw.ridetime

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import java.util.UUID

class LauncherActivity : EntryActivity()

open class EntryActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val desktop = Brand.entries.any { intent.component?.className == it.launcher } &&
            savedInstanceState == null && intent.action == Intent.ACTION_MAIN &&
            intent.hasCategory(Intent.CATEGORY_LAUNCHER) &&
            intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY == 0
        // Never forward extras, data or flags supplied by external callers.
        startActivity(Intent(this, MainActivity::class.java).apply {
            action = when {
                this@EntryActivity.intent.action == SETTINGS -> SETTINGS
                desktop -> DESKTOP
                else -> HOME
            }
            putExtra(REQUEST, UUID.randomUUID().toString())
            addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        })
        finish()
    }

    companion object {
        const val SETTINGS = "com.gjw.ridetime.SETTINGS"
        const val HOME = "com.gjw.ridetime.HOME"
        const val DESKTOP = "com.gjw.ridetime.DESKTOP"
        const val REQUEST = "request"
    }
}
