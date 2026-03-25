package io.github.booxkomga.core.data

import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class KomgaRepositorySearchRequestTest {
    @Test
    fun buildKeepReadingBooksSearchRequest_containsExpectedConditions() {
        val request = buildKeepReadingBooksSearchRequest("library-1")
        val allOf = request.condition?.allOf.orEmpty()

        assertEquals(4, allOf.size)
        assertClause(allOf[0], field = "libraryId", operator = "is", value = "library-1")
        assertClause(allOf[1], field = "readStatus", operator = "is", value = "IN_PROGRESS")
        assertClause(allOf[2], field = "mediaStatus", operator = "is", value = "READY")
        assertClause(allOf[3], field = "deleted", operator = "isFalse")
    }

    @Test
    fun buildRecentlyAddedBooksSearchRequest_containsExpectedConditions() {
        val request = buildRecentlyAddedBooksSearchRequest("library-2")
        val allOf = request.condition?.allOf.orEmpty()

        assertEquals(3, allOf.size)
        assertClause(allOf[0], field = "libraryId", operator = "is", value = "library-2")
        assertClause(allOf[1], field = "mediaStatus", operator = "is", value = "READY")
        assertClause(allOf[2], field = "deleted", operator = "isFalse")
    }

    private fun assertClause(
        clause: JsonObject,
        field: String,
        operator: String,
        value: String? = null
    ) {
        val clauseOperator = clause[field] as JsonObject
        assertEquals(operator, clauseOperator["operator"]?.jsonPrimitive?.content)
        if (value == null) {
            assertFalse(clauseOperator.containsKey("value"))
        } else {
            assertEquals(value, clauseOperator["value"]?.jsonPrimitive?.content)
        }
    }
}
