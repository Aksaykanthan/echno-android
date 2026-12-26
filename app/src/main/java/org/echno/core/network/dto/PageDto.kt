package org.echno.core.network.dto

import kotlinx.serialization.Serializable

/**
 * The backend's paged list envelope: `content`, `page`, `size`, `totalElements`, `totalPages`.
 *
 * The backend also still writes `number` (the old name of `page`) and `last`, both deprecated, and
 * an older one writes only those. Either spelling is read, so the app doesn't depend on which it
 * gets. Read [pageIndex] and [isLast] instead of the raw fields. Page numbers are zero-based.
 */
@Serializable
data class PageDto<T>(
    val content: List<T> = emptyList(),
    val page: Int? = null,
    val number: Int? = null,
    val size: Int = 0,
    val totalElements: Long = 0,
    val totalPages: Int = 0,
    val last: Boolean? = null
) {
    val pageIndex: Int get() = page ?: number ?: 0

    /** Worked out from the page count when the backend doesn't say. */
    val isLast: Boolean get() = last ?: (pageIndex >= totalPages - 1)
}
