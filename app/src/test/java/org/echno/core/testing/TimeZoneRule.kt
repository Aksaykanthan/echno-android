package org.echno.core.testing

import java.util.TimeZone
import org.junit.rules.TestWatcher
import org.junit.runner.Description

/** Runs a test as on a device set to [zoneId], whatever the zone of the computer running it. */
class TimeZoneRule(private val zoneId: String) : TestWatcher() {
    private val original = TimeZone.getDefault()

    override fun starting(description: Description) = TimeZone.setDefault(TimeZone.getTimeZone(zoneId))

    override fun finished(description: Description) = TimeZone.setDefault(original)
}
