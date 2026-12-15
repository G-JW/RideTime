package com.gjw.ridetime

import android.content.Intent
import android.provider.AlarmClock
import com.gjw.ridetime.bike.Platform
import com.gjw.ridetime.clock.TimerIntentFactory
import org.junit.Assert.*
import org.junit.Test

class IntentTest {
    @Test fun timer() {
        val timer = TimerIntentFactory.create(50, "test")
        assertEquals(AlarmClock.ACTION_SET_TIMER, timer.action)
        assertEquals(3000, timer.getIntExtra(AlarmClock.EXTRA_LENGTH, -1))
        assertEquals("test", timer.getStringExtra(AlarmClock.EXTRA_MESSAGE))
        assertTrue(timer.getBooleanExtra(AlarmClock.EXTRA_SKIP_UI, false))
        assertNull(timer.`package`)
    }

    @Test fun newScannersArePackageBound() {
        val hello = Platform.HELLO.scannerIntent(Platform.HELLO.scannerPackages.single())
        assertEquals("com.eg.android.AlipayGphone", hello.`package`)
        assertEquals("alipays://platformapi/startapp?saId=10000007", hello.dataString)
        val qingju = Platform.QINGJU.scannerIntent(Platform.QINGJU.scannerPackages.first())
        assertEquals("com.qingqikeji.blackhorse.passenger", qingju.`package`)
        assertEquals("blackhorse://qrscan", qingju.dataString)
        val didi = Platform.QINGJU.scannerIntent(Platform.QINGJU.scannerPackages.last())
        assertEquals("com.sdu.didi.psnger", didi.`package`)
        assertEquals("blackhorse://qrscan", didi.dataString)
    }

    @Test fun scanner() {
        val scanner = Platform.MEITUAN.scannerIntent(Platform.MEITUAN.scannerPackages.single())
        assertEquals(Intent.ACTION_VIEW, scanner.action)
        assertEquals("com.sankuai.meituan", scanner.`package`)
        assertEquals("imeituan://www.meituan.com/scanQRCode", scanner.dataString)
    }
}
