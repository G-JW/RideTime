package com.gjw.ridetime.platform

import android.content.ActivityNotFoundException
import android.content.Intent
import androidx.activity.ComponentActivity
import androidx.lifecycle.Lifecycle

enum class Dispatch { Sent, Missing, Denied, Background, Unknown }

class External(private val activity: ComponentActivity) {
    val packages get() = activity.packageManager
    fun foreground() = activity.lifecycle.currentState == Lifecycle.State.RESUMED

    fun available(intent: Intent) = try {
        intent.resolveActivity(packages) != null
    } catch (_: SecurityException) {
        false
    }

    fun send(intent: Intent): Dispatch {
        if (!foreground()) return Dispatch.Background
        if (!available(intent)) return Dispatch.Missing
        return try {
            activity.startActivity(intent)
            Dispatch.Sent
        } catch (_: ActivityNotFoundException) {
            Dispatch.Missing
        } catch (_: SecurityException) {
            Dispatch.Denied
        } catch (_: RuntimeException) {
            Dispatch.Unknown
        }
    }
}
