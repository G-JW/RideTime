package com.gjw.ridetime

import androidx.test.platform.app.InstrumentationRegistry
import com.gjw.ridetime.update.*
import java.io.File
import org.junit.Assert.*
import org.junit.Test

class UpdatesTest {
    @Test fun feedChannelsAndNotes() {
        val feed = """<feed>
            <entry><link href="$RELEASES/tag/debug-1.2.0-11"/><content>测试</content></entry>
            <entry><link href="$RELEASES/tag/v1.1.0"/><content>&lt;p&gt;正式版&lt;/p&gt;</content></entry>
            <entry><link href="$RELEASES/tag/debug-1.1.0-9"/><content>旧版</content></entry>
        </feed>"""
        assertEquals("正式版", parseFeed(feed, false).notes)
        assertEquals(11, parseFeed(feed, true).code)
    }

    @Test fun apiRejectsDraftMissingChecksumAndWrongChannel() {
        val body = """{"tag_name":"v1.1.0","body":"更新内容","draft":false,"prerelease":false,
            "assets":[{"name":"RideTime-v1.1.0.apk"},{"name":"RideTime-v1.1.0.apk.sha256"}]}"""
        assertEquals("更新内容", parseApi(body, false).notes)
        assertTrue(runCatching { parseApi(body.replace("sha256", "txt"), false) }.isFailure)
        assertTrue(runCatching { parseApi(body.replace("false", "true"), false) }.isFailure)
        assertTrue(runCatching { parseApi("[$body]", true) }.isFailure)
    }

    @Suppress("DEPRECATION")
    @Test fun differentPackageAndSignerCannotReplaceThisApp() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val pm = context.packageManager
        val flags = if (android.os.Build.VERSION.SDK_INT >= 28)
            android.content.pm.PackageManager.GET_SIGNING_CERTIFICATES else android.content.pm.PackageManager.GET_SIGNATURES
        val installed = pm.getPackageInfo(context.packageName, flags)
        val candidate = pm.getPackageInfo("android", flags)
        val release = requireNotNull(Release.parse("v1.2.0", "", false))
        candidate.versionName = release.version
        assertTrue(runCatching { requireIdentity(installed, candidate, release) }.isFailure)
        candidate.packageName = installed.packageName
        assertTrue(runCatching { requireIdentity(installed, candidate, release) }.isFailure)
    }

    @Test fun rejectCorruptAndReplayedPackage() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val apk = File(context.applicationInfo.sourceDir)
        val future = requireNotNull(Release.parse("debug-9.0.0-999", "", true))
        assertTrue(runCatching { verify(context, apk, future, "0".repeat(64)) }.isFailure)
        assertTrue(runCatching { verify(context, apk, future, hash(apk)) }.isFailure)
        val dir = File(context.cacheDir, "updates").apply { mkdirs() }
        val bad = File(dir, "bad.apk").apply { writeText("bad") }
        try {
            assertTrue(runCatching { verify(context, bad, future, hash(bad)) }.isFailure)
            val intent = installIntent(context, bad)
            assertEquals("content", intent.data?.scheme)
            assertEquals(context.packageName + ".updates", intent.data?.authority)
            assertTrue(runCatching { installIntent(context, apk) }.isFailure)
        } finally {
            bad.delete()
        }
    }
}
