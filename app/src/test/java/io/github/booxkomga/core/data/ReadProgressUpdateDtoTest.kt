package io.github.booxkomga.core.data

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class ReadProgressUpdateDtoTest {
    private val json = Json { explicitNulls = false }

    @Test
    fun encode_onlyPage_omitsCompletedField() {
        val payload = json
            .encodeToJsonElement(
                ReadProgressUpdateDto.serializer(),
                ReadProgressUpdateDto(page = 12)
            )
            .jsonObject

        assertEquals(1, payload.size)
        assertEquals(12, payload["page"]?.jsonPrimitive?.content?.toInt())
        assertFalse(payload.containsKey("completed"))
    }
}
