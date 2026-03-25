package io.github.booxkomga.core.data

import java.util.Locale

enum class AppLanguage(val tag: String) {
    EN("en"),
    ZH("zh");

    companion object {
        fun fromTag(raw: String?): AppLanguage {
            val normalized = raw?.trim()?.lowercase(Locale.ROOT)
            return entries.firstOrNull { it.tag == normalized } ?: defaultFromLocale(Locale.getDefault())
        }

        fun defaultFromLocale(locale: Locale): AppLanguage {
            return if (locale.language.equals("zh", ignoreCase = true)) ZH else EN
        }
    }
}
