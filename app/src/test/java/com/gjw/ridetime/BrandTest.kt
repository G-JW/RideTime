package com.gjw.ridetime

import org.junit.Assert.*
import com.gjw.ridetime.bike.Platform
import org.junit.Test

class BrandTest {
    @Test fun eachPlatformHasItsOwnColorAndLauncher() {
        val brands = Platform.entries.map { Brand.forProvider(it.id) }
        assertEquals(3, brands.map { it.launcher }.distinct().size)
        assertEquals(3, brands.map { it.accent }.distinct().size)
        assertEquals("com.sdu.didi.psnger", Platform.QINGJU.homePackages.first())
    }

    @Test fun selectedProviderDrivesBothPaletteAndIcon() {
        val yellow = Brand.forProvider("meituan")
        val blue = Brand.forProvider("hellobike")
        assertEquals(Brand.MEITUAN, yellow)
        assertEquals(Brand.HELLO, blue)
        assertNotEquals(yellow.accent, blue.accent)
        assertNotEquals(yellow.launcher, blue.launcher)
        assertEquals(yellow, Brand.forProvider("unknown"))
    }
}
