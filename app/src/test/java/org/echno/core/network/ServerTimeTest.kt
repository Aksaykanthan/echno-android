package org.echno.core.network

import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ServerTimeTest {
    private val stamp = "2026-12-14T20:16:00"

    @Test
    fun `a UTC timestamp is moved to the device's zone, across midnight too`() {
        assertEquals(LocalDateTime.of(2026, 12, 15, 1, 46), stamp.utcToLocalDateTimeOrNull(ZoneId.of("Asia/Kolkata")))
        assertEquals(LocalDateTime.of(2026, 12, 14, 15, 16), stamp.utcToLocalDateTimeOrNull(ZoneId.of("America/New_York")))
        assertEquals(LocalDateTime.of(2026, 12, 14, 20, 16), stamp.utcToLocalDateTimeOrNull(ZoneOffset.UTC))
    }

    @Test
    fun `daylight saving on that date is respected`() {
        assertEquals(LocalDateTime.of(2026, 7, 1, 13, 0), "2026-07-01T12:00:00".utcToLocalDateTimeOrNull(ZoneId.of("Europe/London")))
        assertEquals(LocalDateTime.of(2026, 12, 1, 12, 0), "2026-12-01T12:00:00".utcToLocalDateTimeOrNull(ZoneId.of("Europe/London")))
    }

    @Test
    fun `a timestamp that names its offset is read by it`() {
        val india = ZoneId.of("Asia/Kolkata")

        assertEquals(LocalDateTime.of(2026, 12, 15, 1, 46), "2026-12-14T20:16:00Z".utcToLocalDateTimeOrNull(india))
        assertEquals(LocalDateTime.of(2026, 12, 14, 20, 16), "2026-12-14T20:16:00+05:30".utcToLocalDateTimeOrNull(india))
        assertEquals(LocalDateTime.of(2026, 12, 15, 1, 46, 0, 123_000_000), "2026-12-14T20:16:00.123Z".utcToLocalDateTimeOrNull(india))
    }

    @Test
    fun `a missing or unreadable timestamp is null`() {
        assertNull(null.utcToLocalDateTimeOrNull(ZoneOffset.UTC))
        assertNull("yesterday".utcToLocalDateTimeOrNull(ZoneOffset.UTC))
    }
}
