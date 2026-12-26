package org.echno.core.network.dto

import kotlinx.serialization.Serializable
import org.echno.core.network.NetworkJson
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

// Samples copy the backend's real response shapes, including fields the app ignores.
class ResponseDtoDecodingTest {
    @Serializable
    private data class ItemDto(val id: Long, val name: String)

    @Test
    fun `validation problem decodes title, detail and field errors`() {
        val json =
            """
            {
              "type": "about:blank",
              "title": "Validation Failed",
              "status": 400,
              "detail": "Validation Failed",
              "instance": "/api/v1/project",
              "message": "Validation Failed",
              "details": "uri=/api/v1/project",
              "timestamp": "2026-10-16T10:15:30",
              "errors": { "name": "must not be blank", "startDate": "must be a date in the future" }
            }
            """.trimIndent()

        val problem = NetworkJson.decodeFromString<ProblemDetailDto>(json)

        assertEquals("Validation Failed", problem.title)
        assertEquals(400, problem.status)
        assertEquals("must not be blank", problem.errors["name"])
        assertEquals(2, problem.errors.size)
    }

    @Test
    fun `conflict problem decodes retryable flag`() {
        val json = """{"title":"Concurrent Update Conflict","status":409,"detail":"Try again","retryable":true,"retryAfterSeconds":1}"""

        val problem = NetworkJson.decodeFromString<ProblemDetailDto>(json)

        assertTrue(problem.retryable)
        assertEquals(emptyMap<String, String>(), problem.errors)
    }

    @Test
    fun `paged envelope decodes content and paging fields`() {
        val json =
            """
            {
              "content": [ { "id": 1, "name": "Tower A" }, { "id": 2, "name": "Tower B" } ],
              "page": 0, "size": 2, "totalElements": 5, "totalPages": 3,
              "number": 0, "first": true, "last": false
            }
            """.trimIndent()

        val page = NetworkJson.decodeFromString<PageDto<ItemDto>>(json)

        assertEquals(listOf(ItemDto(1, "Tower A"), ItemDto(2, "Tower B")), page.content)
        assertEquals(0, page.pageIndex)
        assertEquals(2, page.size)
        assertEquals(5, page.totalElements)
        assertEquals(3, page.totalPages)
        assertFalse(page.isLast)
    }

    @Test
    fun `paged envelope without the deprecated aliases works out the last page`() {
        val middle = """{"content":[{"id":3,"name":"Tower C"}],"page":1,"size":1,"totalElements":3,"totalPages":3}"""
        val final = """{"content":[{"id":3,"name":"Tower C"}],"page":2,"size":1,"totalElements":3,"totalPages":3}"""
        val empty = """{"content":[],"page":0,"size":20,"totalElements":0,"totalPages":0}"""

        val middlePage = NetworkJson.decodeFromString<PageDto<ItemDto>>(middle)

        assertEquals(1, middlePage.pageIndex)
        assertFalse(middlePage.isLast)
        assertTrue(NetworkJson.decodeFromString<PageDto<ItemDto>>(final).isLast)
        assertTrue(NetworkJson.decodeFromString<PageDto<ItemDto>>(empty).isLast)
    }

    @Test
    fun `older spring page decodes its number and ignores the rest`() {
        val json =
            """
            {
              "content": [ { "id": 1, "name": "Tower A" } ],
              "pageable": { "pageNumber": 1, "pageSize": 1, "sort": { "sorted": false } },
              "totalElements": 3, "totalPages": 3, "last": false, "size": 1, "number": 1,
              "sort": { "sorted": false, "empty": true }, "numberOfElements": 1, "first": false, "empty": false
            }
            """.trimIndent()

        val page = NetworkJson.decodeFromString<PageDto<ItemDto>>(json)

        assertEquals(1, page.pageIndex)
        assertFalse(page.isLast)
    }

    @Test
    fun `message response decodes`() {
        assertEquals("Deleted", NetworkJson.decodeFromString<MessageResponseDto>("""{"message":"Deleted"}""").message)
    }
}
