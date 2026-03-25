package io.github.booxkomga.core.data

import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Locale

class AppLanguageTest {
    @Test
    fun fromTag_returnsChineseForZh() {
        assertEquals(AppLanguage.ZH, AppLanguage.fromTag("zh"))
    }

    @Test
    fun defaultFromLocale_returnsChineseForChineseLocale() {
        assertEquals(AppLanguage.ZH, AppLanguage.defaultFromLocale(Locale.CHINESE))
    }

    @Test
    fun defaultFromLocale_returnsEnglishForNonChineseLocale() {
        assertEquals(AppLanguage.EN, AppLanguage.defaultFromLocale(Locale.US))
    }
}
