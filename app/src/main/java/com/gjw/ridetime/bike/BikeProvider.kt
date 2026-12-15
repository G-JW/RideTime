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

enum class Platform(
    val id: String, @StringRes val label: Int, val packageName: String,
    private val uri: String, val alternativeHome: String? = null
) {
    MEITUAN("meituan", R.string.meituan, "com.sankuai.meituan", "imeituan://www.meituan.com/scanQRCode"),
    HELLO("hellobike", R.string.hello, "com.jingyao.easybike", "hellobike://hellobike.com/scan_qr"),
    QINGJU("qingju", R.string.qingju, "com.qingqikeji.blackhorse.passenger", "blackhorse://qrscan",
        "com.sdu.didi.psnger");

    fun scannerIntent() = Intent(Intent.ACTION_VIEW, Uri.parse(uri)).setPackage(packageName)
}

private class AppProvider(private val external: External, private val platform: Platform) : BikeProvider {
    override val id = platform.id
    override val label = platform.label

    private fun home(packageName: String): Intent? = try {
        external.packages.getLaunchIntentForPackage(packageName)?.takeIf(external::available)
    } catch (_: SecurityException) {
        null
    }

    private fun homeIntent() = home(platform.packageName) ?: platform.alternativeHome?.let(::home)

    override fun available() = external.available(platform.scannerIntent()) || homeIntent() != null
    override fun open() = dispatchScanner(
        { external.send(platform.scannerIntent()) },
        { homeIntent()?.let(external::send) ?: Dispatch.Missing }
    )
}

class ProviderRegistry(external: External) {
    val providers: Map<String, BikeProvider> = Platform.entries.associate { it.id to AppProvider(external, it) }
}
