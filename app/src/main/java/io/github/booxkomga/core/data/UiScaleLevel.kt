package io.github.booxkomga.core.data

enum class UiScaleLevel(
    val textScale: Float,
    val dimensionScale: Float,
    val borderScale: Float
) {
    SMALL(
        textScale = 1.00f,
        dimensionScale = 1.00f,
        borderScale = 1.00f
    ),
    STANDARD(
        textScale = 1.08f,
        dimensionScale = 1.08f,
        borderScale = 1.25f
    ),
    LARGE(
        textScale = 1.20f,
        dimensionScale = 1.18f,
        borderScale = 1.50f
    );

    companion object {
        val DEFAULT: UiScaleLevel = STANDARD

        fun fromTag(raw: String?): UiScaleLevel {
            if (raw.isNullOrBlank()) return DEFAULT
            return entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: DEFAULT
        }
    }
}
