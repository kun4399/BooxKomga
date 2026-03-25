package io.github.booxkomga.core.data

import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

internal fun buildAllSeriesSearchRequest(libraryId: String): KomgaSeriesSearchRequest {
    return KomgaSeriesSearchRequest(
        condition = KomgaSearchCondition(
            allOf = listOf(
                buildConditionClause("libraryId", buildOperator("is", libraryId)),
                buildConditionClause("deleted", buildOperator("isFalse"))
            )
        )
    )
}

internal fun buildKeepReadingBooksSearchRequest(libraryId: String): KomgaBookSearchRequest {
    return KomgaBookSearchRequest(
        condition = KomgaSearchCondition(
            allOf = listOf(
                buildConditionClause("libraryId", buildOperator("is", libraryId)),
                buildConditionClause("readStatus", buildOperator("is", "IN_PROGRESS")),
                buildConditionClause("mediaStatus", buildOperator("is", "READY")),
                buildConditionClause("deleted", buildOperator("isFalse"))
            )
        )
    )
}

internal fun buildRecentlyAddedBooksSearchRequest(libraryId: String): KomgaBookSearchRequest {
    return KomgaBookSearchRequest(
        condition = KomgaSearchCondition(
            allOf = listOf(
                buildConditionClause("libraryId", buildOperator("is", libraryId)),
                buildConditionClause("mediaStatus", buildOperator("is", "READY")),
                buildConditionClause("deleted", buildOperator("isFalse"))
            )
        )
    )
}

internal fun buildConditionClause(
    field: String,
    operator: JsonObject
): JsonObject {
    return buildJsonObject {
        put(field, operator)
    }
}

internal fun buildOperator(
    operator: String,
    value: String? = null
): JsonObject {
    return buildJsonObject {
        put("operator", JsonPrimitive(operator))
        if (value != null) {
            put("value", JsonPrimitive(value))
        }
    }
}
