package com.gjw.ridetime

import org.junit.Assert.*
import org.junit.Test

class BrandTest {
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
