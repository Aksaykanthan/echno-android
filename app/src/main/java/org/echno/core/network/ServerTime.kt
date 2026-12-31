package org.echno.core.network

import java.time.LocalDateTime
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException

/**
 * Reads one of the backend's own timestamps (`createdAt`, `updatedAt`) as the device's local time, or null
 * when it is missing or unreadable. The backend runs its clock in UTC and sends a `LocalDateTime`
 * without saying so. One that does say its offset (`Z`, `+05:30`) is read by it.
 *
 * Only for moments the server recorded. A date someone chose, such as a project's start or a date of
 * birth, is the same day everywhere and must not be shifted.
 */
fun String?.utcToLocalDateTimeOrNull(zone: ZoneId = ZoneId.systemDefault()): LocalDateTime? = this?.let {
    try {
        val moment =
            when (val parsed = DateTimeFormatter.ISO_DATE_TIME.parseBest(it, OffsetDateTime::from, LocalDateTime::from)) {
                is OffsetDateTime -> parsed
                else -> (parsed as LocalDateTime).atOffset(ZoneOffset.UTC)
            }
        moment.atZoneSameInstant(zone).toLocalDateTime()
    } catch (e: DateTimeParseException) {
        null
    }
}
