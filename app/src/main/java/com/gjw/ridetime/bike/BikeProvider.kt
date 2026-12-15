package com.gjw.ridetime.bike

import android.content.Intent
import android.net.Uri
import androidx.annotation.StringRes
import com.gjw.ridetime.R
import com.gjw.ridetime.platform.Dispatch
import com.gjw.ridetime.platform.External

interface BikeProvider {
    val id: String
    @get:StringRes val label: Int
    fun available(): Boolean
    fun open(): Scan
}

enum class Scan { Attempted, Home, Failed, Background, Unknown }

fun dispatchScanner(scan: () -> Dispatch, home: () -> Dispatch): Scan = when (scan()) {
    Dispatch.Sent -> Scan.Attempted
    Dispatch.Background -> Scan.Background
    Dispatch.Unknown -> Scan.Unknown
    Dispatch.Missing, Dispatch.Denied -> when (home()) {
        Dispatch.Sent -> Scan.Home
        Dispatch.Background -> Scan.Background
        Dispatch.Unknown -> Scan.Unknown
        else -> Scan.Failed
    }
}

class MeituanProvider(private val external: External) : BikeProvider {
    override val id = "meituan"
    override val label = R.string.meituan

    companion object {
        private const val PACKAGE = "com.sankuai.meituan"
        fun scannerIntent() = Intent(Intent.ACTION_VIEW, Uri.parse("imeituan://www.meituan.com/scanQRCode"))
            .setPackage(PACKAGE)
    }

    private fun home() = try {
        external.packages.getLaunchIntentForPackage(PACKAGE)
    } catch (_: SecurityException) {
        null
    }

    override fun available() = external.available(scannerIntent()) || home()?.let(external::available) == true
    override fun open() = dispatchScanner(
        { external.send(scannerIntent()) },
        { home()?.let(external::send) ?: Dispatch.Missing }
    )
}

class ProviderRegistry(external: External) {
    val providers = listOf<BikeProvider>(MeituanProvider(external)).associateBy { it.id }
}
