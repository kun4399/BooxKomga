package io.github.booxkomga.core.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SessionStorePasswordMigrationTest {
    @Test
    fun resolveStoredPassword_prefersDecryptedPassword() {
        val result = resolveStoredPassword(
            encryptedPassword = "encrypted",
            legacyPassword = "legacy",
            decrypt = { "decrypted" }
        )

        assertEquals("decrypted", result.password)
        assertFalse(result.migrateLegacyPassword)
    }

    @Test
    fun resolveStoredPassword_fallsBackToLegacyWhenDecryptFails() {
        val result = resolveStoredPassword(
            encryptedPassword = "encrypted",
            legacyPassword = "legacy",
            decrypt = { null }
        )

        assertEquals("legacy", result.password)
        assertTrue(result.migrateLegacyPassword)
    }

    @Test
    fun resolveStoredPassword_returnsEmptyWhenNoStoredPassword() {
        val result = resolveStoredPassword(
            encryptedPassword = null,
            legacyPassword = null,
            decrypt = { "ignored" }
        )

        assertEquals("", result.password)
        assertFalse(result.migrateLegacyPassword)
    }
}
