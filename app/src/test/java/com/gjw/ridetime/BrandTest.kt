package com.gjw.ridetime

import org.junit.Assert.*
import com.gjw.ridetime.bike.Platform
import org.junit.Test

class BrandTest {
    @Test fun whiteByDefaultAndColoredOnlyWhenEnabled() {
        assertEquals(4, Brand.launchers.distinct().size)
        for (brand in Brand.entries) {
            assertEquals(Brand.WHITE, brand.icon(false))
            assertEquals(brand.launcher, brand.icon(true))
        }
    }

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
        assertEquals(Brand.RIDETIME, Brand.forProvider("unknown"))
    }
}
