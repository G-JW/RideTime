package com.gjw.ridetime.update

import android.text.Html
import android.util.Xml
import com.gjw.ridetime.BuildConfig
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import org.json.JSONArray
import org.json.JSONObject
import org.xmlpull.v1.XmlPullParser
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.io.OutputStream
import java.net.URL
import java.security.MessageDigest
import javax.net.ssl.HttpsURLConnection

private const val API = "https://api.github.com/repos/G-JW/RideTime/releases"
private const val APK_LIMIT = 100L * 1024 * 1024
private val hosts = setOf("api.github.com", "github.com", "release-assets.githubusercontent.com",
    "objects.githubusercontent.com", "github-releases.githubusercontent.com")

// No arbitrary URLs from release notes, no credentials, no cleartext redirects.
private suspend fun fetch(address: String, out: OutputStream, limit: Long, progress: suspend (Int?) -> Unit = {}) {
    var url = URL(address)
    repeat(6) {
        currentCoroutineContext().ensureActive()
        require(url.protocol == "https" && url.host in hosts && url.userInfo == null && url.port in listOf(-1, 443))
        val http = url.openConnection() as HttpsURLConnection
        try {
            http.connectTimeout = 10000
            http.readTimeout = 20000
            http.useCaches = false
            http.instanceFollowRedirects = false
            http.setRequestProperty("User-Agent", "RideTime/" + BuildConfig.VERSION_NAME)
            http.setRequestProperty("Accept-Encoding", "identity")
            when (http.responseCode) {
                301, 302, 303, 307, 308 -> {
                    url = URL(url, http.getHeaderField("Location") ?: throw IOException())
                    return@repeat
                }
                200 -> Unit
                else -> throw IOException("HTTP ${http.responseCode}")
            }
            val total = http.contentLengthLong
            if (total > limit) throw IOException()
            var size = 0L
            var lastPercent = -1
            val buffer = ByteArray(32 * 1024)
            http.inputStream.use { input ->
                while (true) {
                    currentCoroutineContext().ensureActive()
                    val n = input.read(buffer)
                    if (n < 0) break
                    size += n
                    if (size > limit) throw IOException()
                    out.write(buffer, 0, n)
                    if (total > 0) {
                        val percent = (size * 100 / total).toInt().coerceAtMost(100)
                        if (lastPercent != percent) progress(percent)
                        lastPercent = percent
                    }
                }
            }
            if (size == 0L || (total >= 0 && size != total)) throw IOException()
            return
        } finally {
            http.disconnect()
        }
    }
    throw IOException("Too many redirects")
}

private suspend fun text(url: String, limit: Long = 2_000_000): String {
    val bytes = ByteArrayOutputStream()
    fetch(url, bytes, limit)
    return bytes.toString("UTF-8")
}

private fun newest(entries: List<Release>): Release =
    entries.maxWithOrNull { a, b ->
        if (a.code != null && b.code != null) a.code.compareTo(b.code)
        else compareVersion(a.version, b.version)
    } ?: throw IOException("No matching release")

fun parseApi(body: String, debug: Boolean): Release {
    val items = if (debug) JSONArray(body) else JSONArray().put(JSONObject(body))
    val releases = mutableListOf<Release>()
    for (index in 0 until items.length()) {
        val item = items.getJSONObject(index)
        if (item.getBoolean("draft") || item.getBoolean("prerelease") != debug) continue
        val release = Release.parse(item.getString("tag_name"), item.optString("body"), debug) ?: continue
        val assets = item.getJSONArray("assets")
        val names = (0 until assets.length()).map { assets.getJSONObject(it).getString("name") }
        if (release.apk in names && release.apk + ".sha256" in names) releases.add(release)
    }
    return newest(releases)
}

// GitHub's public Atom feed also includes prereleases. Only accept our exact channel tag.
fun parseFeed(body: String, debug: Boolean): Release {
    val parser = Xml.newPullParser()
    parser.setInput(body.reader())
    val releases = mutableListOf<Release>()
    var tag = ""
    var notes = ""
    while (parser.next() != XmlPullParser.END_DOCUMENT) {
        when (parser.eventType) {
            XmlPullParser.START_TAG -> when (parser.name) {
                "entry" -> { tag = ""; notes = "" }
                "link" -> {
                    val href = parser.getAttributeValue(null, "href").orEmpty()
                    if (href.startsWith("$RELEASES/tag/")) tag = href.substringAfterLast('/')
                }
                "content" -> notes = Html.fromHtml(parser.nextText(), Html.FROM_HTML_MODE_COMPACT).toString()
            }
            XmlPullParser.END_TAG -> if (parser.name == "entry") {
                Release.parse(tag, notes, debug)?.let(releases::add)
            }
        }
    }
    return newest(releases)
}

suspend fun latest(debug: Boolean): Release = try {
    parseApi(text(if (debug) "$API?per_page=50" else "$API/latest"), debug)
} catch (e: Exception) {
    currentCoroutineContext().ensureActive()
    parseFeed(text("$RELEASES.atom"), debug)
}

suspend fun download(release: Release, file: File, progress: suspend (Int?) -> Unit): String {
    val expected = checksum(text(release.download + ".sha256", 1024), release.apk)
    file.outputStream().buffered().use { fetch(release.download, it, APK_LIMIT, progress) }
    return expected
}

fun hash(file: File): String {
    val digest = MessageDigest.getInstance("SHA-256")
    file.inputStream().use { input ->
        val buffer = ByteArray(32768)
        while (true) {
            val n = input.read(buffer)
            if (n < 0) break
            digest.update(buffer, 0, n)
        }
    }
    return digest.digest().joinToString("") { "%02x".format(it) }
}
