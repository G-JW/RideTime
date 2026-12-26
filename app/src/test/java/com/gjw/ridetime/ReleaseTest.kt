package com.gjw.ridetime

import com.gjw.ridetime.update.*
import org.junit.Assert.*
import org.junit.Test

class ReleaseTest {
    @Test fun stableIsNumericAndExcludesDebug() {
        val release = requireNotNull(Release.parse("v1.10.0", "", false))
        assertTrue(release.newerThan("1.9.9", 8))
        assertFalse(release.newerThan("1.10.0", 7))
        assertFalse(release.newerThan("2.0.0", 8))
        assertEquals("RideTime-v1.10.0.apk", release.apk)
        for (tag in listOf("debug-1.1.0-9", "v1.0.0-rc", "v01.2.0", "v1.2.3/other", "v1.2.999999999999")) {
            assertNull(Release.parse(tag, "", false))
        }
    }

    @Test fun debugRequiresHigherBuildAndSameOrHigherVersion() {
        val release = requireNotNull(Release.parse("debug-1.1.0-10", "", true))
        assertEquals("RideTime-1.1.0-debug.10.apk", release.apk)
        assertTrue(release.newerThan("1.1.0", 9))
        assertFalse(release.newerThan("1.1.0", 10))
        assertFalse(release.newerThan("1.2.0", 9))
        assertNull(Release.parse("v1.1.0", "", true))
        assertNull(Release.parse("debug-1.1.0-0", "", true))
    }

    @Test fun strictChecksumBindsOneAsset() {
        val sha = "ab".repeat(32)
        assertEquals(sha, checksum("$sha  ride.apk\n", "ride.apk"))
        for (bad in listOf("$sha  wrong.apk", "a  ride.apk", "$sha ride.apk\n$sha ride.apk", "x".repeat(64) + " ride.apk")) {
            assertTrue(runCatching { checksum(bad, "ride.apk") }.isFailure)
        }
    }
}
