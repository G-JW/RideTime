package com.gjw.ridetime.update

const val RELEASES = "https://github.com/G-JW/RideTime/releases"

private val stableTag = Regex("""v(\d+\.\d+\.\d+)""")
private val debugTag = Regex("""debug-(\d+\.\d+\.\d+)-([1-9]\d*)""")

class Release private constructor(
    val tag: String, val version: String, val code: Int?, val notes: String
) {
    val apk = if (code == null) "RideTime-$tag.apk" else "RideTime-$version-debug.$code.apk"
    val download = "$RELEASES/download/$tag/$apk"
    val page = "$RELEASES/tag/$tag"

    fun newerThan(installed: String, installedCode: Int): Boolean =
        if (code == null) compareVersion(version, installed) > 0
        else code > installedCode && compareVersion(version, installed) >= 0

    companion object {
        fun parse(tag: String, notes: String, debug: Boolean): Release? {
            val match = (if (debug) debugTag else stableTag).matchEntire(tag) ?: return null
            val version = match.groupValues[1]
            if (version.split('.').any { it.toIntOrNull()?.toString() != it }) return null
            val code = if (debug) match.groupValues[2].toIntOrNull() ?: return null else null
            return Release(tag, version, code, notes.trim().take(6000))
        }
    }
}

fun compareVersion(left: String, right: String): Int {
    val a = left.split('.')
    val b = right.split('.')
    for (i in 0..2) {
        val diff = a[i].toInt().compareTo(b[i].toInt())
        if (diff != 0) return diff
    }
    return 0
}

fun checksum(text: String, filename: String): String {
    val parts = text.trim().split(Regex("\\s+"))
    require(parts.size == 2 && parts[1].removePrefix("*") == filename)
    return parts[0].lowercase().also { require(it.matches(Regex("[a-f0-9]{64}"))) }
}
