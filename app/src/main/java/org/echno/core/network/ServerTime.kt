package org.echno.core.network

import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeParseException

/**
 * Reads one of the backend's own timestamps (`createdAt`, `updatedAt`) as the device's local time, or null
 * when it is missing or unreadable. The backend runs its clock in UTC and sends a `LocalDateTime`
 * without saying so.
 *
 * Only for moments the server recorded. A date someone chose, such as a project's start or a date of
 * birth, is the same day everywhere and must not be shifted.
 */
fun String?.utcToLocalDateTimeOrNull(zone: ZoneId = ZoneId.systemDefault()): LocalDateTime? = this?.let {
    try {
        LocalDateTime.parse(it).atOffset(ZoneOffset.UTC).atZoneSameInstant(zone).toLocalDateTime()
    } catch (e: DateTimeParseException) {
        null
    }
}
