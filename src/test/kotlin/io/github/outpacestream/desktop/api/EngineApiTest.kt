package io.github.outpacestream.desktop.api

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class EngineApiTest {
    @Test
    fun contentIdValidationAcceptsFortyHexCharacters() {
        assertTrue(EngineApi.isContentId("0123456789abcdef0123456789abcdef01234567"))
        assertTrue(EngineApi.isContentId("ABCDEF0123456789abcdef0123456789ABCDEF01".lowercase()))
    }

    @Test
    fun contentIdValidationRejectsOtherFormats() {
        assertFalse(EngineApi.isContentId("0123456789"))
        assertFalse(EngineApi.isContentId("g123456789abcdef0123456789abcdef0123456"))
    }

}
