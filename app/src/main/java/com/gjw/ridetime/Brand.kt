package com.gjw.ridetime

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import androidx.annotation.ColorRes

enum class Brand(val providerId: String, @ColorRes val accent: Int, val launcher: String) {
    RIDETIME(com.gjw.ridetime.data.LOCAL, android.R.color.white, "com.gjw.ridetime.LauncherActivity"),
    MEITUAN("meituan", R.color.gold, "com.gjw.ridetime.YellowLauncher"),
    HELLO("hellobike", R.color.blue, "com.gjw.ridetime.BlueLauncher"),
    QINGJU("qingju", R.color.green, "com.gjw.ridetime.GreenLauncher");

    companion object {
        val WHITE = RIDETIME.launcher
        val launchers = entries.map { it.launcher }
        fun forProvider(id: String) = entries.firstOrNull { it.providerId == id } ?: RIDETIME
    }

    fun icon(follow: Boolean) = if (follow) launcher else WHITE

    fun syncIcon(context: Context, follow: Boolean) {
        val selected = icon(follow)
        val pm = context.packageManager
        // Enable the selected alias before retiring the previous one. Preserve the original
        // launcher component name across upgrades and avoid rewriting the default on startup.
        for (name in listOf(selected) + (launchers - selected)) {
            val component = ComponentName(context.packageName, name)
            val active = when (pm.getComponentEnabledSetting(component)) {
                PackageManager.COMPONENT_ENABLED_STATE_DEFAULT -> name == WHITE
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED -> true
                else -> false
            }
            if (active != (name == selected)) {
                pm.setComponentEnabledSetting(component,
                    if (name == selected) PackageManager.COMPONENT_ENABLED_STATE_ENABLED
                    else PackageManager.COMPONENT_ENABLED_STATE_DISABLED, PackageManager.DONT_KILL_APP)
            }
        }
    }
}
