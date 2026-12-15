package com.gjw.ridetime

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import androidx.annotation.ColorRes

// A palette is not a registered BikeProvider. Blue remains dormant until its provider is verified.
enum class Brand(val providerId: String, @ColorRes val accent: Int, val launcher: String) {
    MEITUAN("meituan", R.color.gold, "com.gjw.ridetime.LauncherActivity"),
    HELLO("hellobike", R.color.blue, "com.gjw.ridetime.BlueLauncher");

    companion object {
        fun forProvider(id: String) = entries.firstOrNull { it.providerId == id } ?: MEITUAN
    }

    fun syncIcon(context: Context) {
        val pm = context.packageManager
        // Enable the selected alias before retiring the previous one. Preserve the original
        // launcher component name across upgrades and avoid rewriting the default on startup.
        for (brand in listOf(this) + entries.filterNot { it == this }) {
            val component = ComponentName(context.packageName, brand.launcher)
            val active = when (pm.getComponentEnabledSetting(component)) {
                PackageManager.COMPONENT_ENABLED_STATE_DEFAULT -> brand == MEITUAN
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED -> true
                else -> false
            }
            if (active != (brand == this)) {
                pm.setComponentEnabledSetting(component,
                    if (brand == this) PackageManager.COMPONENT_ENABLED_STATE_ENABLED
                    else PackageManager.COMPONENT_ENABLED_STATE_DISABLED, PackageManager.DONT_KILL_APP)
            }
        }
    }
}
