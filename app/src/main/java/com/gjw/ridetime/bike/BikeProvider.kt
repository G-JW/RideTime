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

// Continue only after a definite failure. An accepted URI may already have opened a camera.
fun dispatchScanner(
    packages: List<String>, send: (String) -> Dispatch, home: () -> Dispatch
): Scan {
    for (target in packages) {
        when (send(target)) {
            Dispatch.Sent -> return Scan.Attempted
            Dispatch.Background -> return Scan.Background
            Dispatch.Unknown -> return Scan.Unknown
            Dispatch.Missing, Dispatch.Denied -> continue
        }
    }
    return when (home()) {
        Dispatch.Sent -> Scan.Home
        Dispatch.Background -> Scan.Background
        Dispatch.Unknown -> Scan.Unknown
        else -> Scan.Failed
    }
}

private const val ALIPAY = "com.eg.android.AlipayGphone"
private const val DIDI = "com.sdu.didi.psnger"
private const val QINGJU_APP = "com.qingqikeji.blackhorse.passenger"

enum class Platform(
    val id: String, @StringRes val label: Int, val scannerPackages: List<String>,
    private val uri: String, val homePackages: List<String> = scannerPackages
) {
    MEITUAN("meituan", R.string.meituan, listOf("com.sankuai.meituan"),
        "imeituan://www.meituan.com/scanQRCode"),
    HELLO("hellobike", R.string.hello, listOf(ALIPAY),
        "alipays://platformapi/startapp?saId=10000007", listOf(ALIPAY, "com.jingyao.easybike")),
    QINGJU("qingju", R.string.qingju, listOf(QINGJU_APP, DIDI),
        "blackhorse://qrscan", listOf(DIDI, QINGJU_APP));

    fun scannerIntent(target: String): Intent {
        require(target in scannerPackages)
        return Intent(Intent.ACTION_VIEW, Uri.parse(uri)).setPackage(target)
    }
}

private class AppProvider(private val external: External, private val platform: Platform) : BikeProvider {
    override val id = platform.id
    override val label = platform.label

    private fun home(packageName: String): Intent? = try {
        external.packages.getLaunchIntentForPackage(packageName)?.takeIf(external::available)
    } catch (_: SecurityException) {
        null
    }

    private fun homeIntent() = platform.homePackages.firstNotNullOfOrNull(::home)

    override fun available() = platform.scannerPackages.any {
        external.available(platform.scannerIntent(it))
    } || homeIntent() != null
    override fun open() = dispatchScanner(
        platform.scannerPackages,
        { external.send(platform.scannerIntent(it)) },
        { homeIntent()?.let(external::send) ?: Dispatch.Missing }
    )
}

class ProviderRegistry(external: External) {
    val providers: Map<String, BikeProvider> = Platform.entries.associate { it.id to AppProvider(external, it) }
}
