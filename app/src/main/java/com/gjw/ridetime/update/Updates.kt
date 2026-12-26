package com.gjw.ridetime.update

import android.app.Application
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.FileProvider
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.gjw.ridetime.BuildConfig
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File

class ApkProvider : FileProvider()

@Suppress("DEPRECATION")
private fun PackageInfo.signer() = (if (Build.VERSION.SDK_INT >= 28)
    signingInfo?.apkContentsSigners else signatures)?.singleOrNull()

@Suppress("DEPRECATION")
fun verify(context: Context, file: File, release: Release, expected: String) {
    require(hash(file) == expected)
    val pm = context.packageManager
    val flags = if (Build.VERSION.SDK_INT >= 28) PackageManager.GET_SIGNING_CERTIFICATES
        else PackageManager.GET_SIGNATURES
    val installed = pm.getPackageInfo(context.packageName, flags)
    val candidate = requireNotNull(pm.getPackageArchiveInfo(file.path, flags))
    val code = if (Build.VERSION.SDK_INT >= 28) candidate.longVersionCode else candidate.versionCode.toLong()
    val app = requireNotNull(candidate.applicationInfo)
    requireIdentity(installed, candidate, release)
    require(code > BuildConfig.VERSION_CODE && (release.code == null || code == release.code.toLong()))
    require(release.newerThan(BuildConfig.VERSION_NAME, BuildConfig.VERSION_CODE))
    // Archive metadata can omit FLAG_DEBUGGABLE. Channel identity is the exact package + signer.
    require((release.code != null) == BuildConfig.DEBUG)
    if (!BuildConfig.DEBUG) require(app.flags and ApplicationInfo.FLAG_DEBUGGABLE == 0)
    require(app.minSdkVersion <= Build.VERSION.SDK_INT)
}

internal fun requireIdentity(installed: PackageInfo, candidate: PackageInfo, release: Release) {
    require(candidate.packageName == installed.packageName && candidate.versionName == release.version)
    require(requireNotNull(installed.signer()) == candidate.signer())
}

fun installIntent(context: Context, file: File): Intent {
    val uri = FileProvider.getUriForFile(context, context.packageName + ".updates", file)
    return Intent(Intent.ACTION_VIEW)
        .setDataAndType(uri, "application/vnd.android.package-archive")
        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
}

enum class Phase { Closed, Checking, Current, Available, Downloading, Verifying, Ready, Permission,
    CheckFailed, DownloadFailed, Invalid, InstallFailed }

data class UpdateState(val phase: Phase, val release: Release? = null, val percent: Int? = null)

class Updates(app: Application) : AndroidViewModel(app) {
    private val current = MutableStateFlow(UpdateState(Phase.Closed))
    val state = current.asStateFlow()
    private var job: Job? = null
    private val directory = File(app.cacheDir, "updates")
    private var verified: Pair<File, String>? = null

    fun close() {
        job?.cancel()
        current.value = UpdateState(Phase.Closed)
    }

    fun check() {
        close()
        verified = null
        current.value = UpdateState(Phase.Checking)
        job = viewModelScope.launch {
            try {
                val release = withContext(Dispatchers.IO) {
                    directory.listFiles()?.forEach { it.delete() }
                    latest(BuildConfig.DEBUG)
                }
                current.value = if (release.newerThan(BuildConfig.VERSION_NAME, BuildConfig.VERSION_CODE))
                    UpdateState(Phase.Available, release) else UpdateState(Phase.Current)
            } catch (e: Exception) {
                ensureActive()
                current.value = UpdateState(Phase.CheckFailed)
            }
        }
    }

    fun update(release: Release) {
        if (job?.isActive == true) return
        val cached = verified
        current.value = UpdateState(if (cached == null) Phase.Downloading else Phase.Verifying, release)
        job = viewModelScope.launch {
            var pending: File? = null
            try {
                val result = withContext(Dispatchers.IO) {
                    val file = cached?.first ?: File.createTempFile("ride-", ".apk", directory.apply { mkdirs() })
                    pending = file
                    val expected = cached?.second ?: download(release, file) { percent ->
                        withContext(Dispatchers.Main) {
                            current.value = UpdateState(Phase.Downloading, release, percent)
                        }
                    }
                    withContext(Dispatchers.Main) {
                        current.value = UpdateState(Phase.Verifying, release)
                    }
                    verify(getApplication(), file, release, expected)
                    file to expected
                }
                verified = result
                current.value = UpdateState(Phase.Ready, release)
            } catch (e: Exception) {
                pending?.delete()
                ensureActive()
                verified = null
                val invalid = current.value.phase == Phase.Verifying || e is IllegalArgumentException
                current.value = UpdateState(if (invalid) Phase.Invalid else Phase.DownloadFailed, release)
            }
        }
    }

    fun install(context: Context) {
        if (current.value.phase != Phase.Ready) return
        try {
            if (!context.packageManager.canRequestPackageInstalls()) {
                current.value = current.value.copy(phase = Phase.Permission)
                return
            }
            context.startActivity(installIntent(context, checkNotNull(verified).first))
            close()
        } catch (_: RuntimeException) {
            installFailed()
        }
    }

    fun installFailed() {
        current.value = current.value.copy(phase = Phase.InstallFailed)
    }
}
