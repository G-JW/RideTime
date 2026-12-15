package com.gjw.ridetime.clock

import android.content.Intent
import android.provider.AlarmClock
import com.gjw.ridetime.platform.Dispatch
import com.gjw.ridetime.platform.External

interface ClockGateway {
    fun available(): Boolean
    fun request(minutes: Int): Dispatch
    fun show(): Dispatch
}

object TimerIntentFactory {
    fun create(minutes: Int, message: String): Intent {
        require(minutes in 1..180)
        return Intent(AlarmClock.ACTION_SET_TIMER)
            .putExtra(AlarmClock.EXTRA_LENGTH, minutes * 60)
            .putExtra(AlarmClock.EXTRA_MESSAGE, message)
            .putExtra(AlarmClock.EXTRA_SKIP_UI, true)
    }
}

class SystemClockGateway(private val external: External, private val message: String) : ClockGateway {
    override fun available() = external.available(Intent(AlarmClock.ACTION_SET_TIMER))
    override fun request(minutes: Int) = external.send(TimerIntentFactory.create(minutes, message))
    override fun show() = external.send(Intent(AlarmClock.ACTION_SHOW_TIMERS))
}
