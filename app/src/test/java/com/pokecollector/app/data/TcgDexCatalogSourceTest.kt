package com.pokecollector.app.data

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TcgDexCatalogSourceTest {
    @Test
    fun acceptsOnlyExplicitlySupportedLanguageCodes() {
        assertTrue(TcgDexCatalogSource.isSupportedLanguage("en"))
        assertTrue(TcgDexCatalogSource.isSupportedLanguage("nl"))
        assertTrue(TcgDexCatalogSource.isSupportedLanguage("zh-tw"))
        assertTrue(TcgDexCatalogSource.isSupportedLanguage("es-mx"))
        assertFalse(TcgDexCatalogSource.isSupportedLanguage("EN"))
        assertFalse(TcgDexCatalogSource.isSupportedLanguage("../admin"))
        assertFalse(TcgDexCatalogSource.isSupportedLanguage(""))
    }

    @Test
    fun supportedLanguageCodesAreUnique() {
        assertTrue(
            TcgDexCatalogSource.supportedLanguageCodes.size ==
                TcgDexCatalogSource.supportedLanguageCodes.toSet().size
        )
    }
}
