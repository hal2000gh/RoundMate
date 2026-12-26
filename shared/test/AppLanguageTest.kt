package com.hal2000pd.gamepoints

import kotlin.test.Test
import kotlin.test.assertEquals

class AppLanguageTest {
    @Test
    fun systemDefaultUsesGermanForGermanLocalesAndEnglishOtherwise() {
        assertEquals(AppLanguage.German, AppLanguage.System.resolve("de-DE"))
        assertEquals(AppLanguage.German, AppLanguage.System.resolve("de-CH"))
        assertEquals(AppLanguage.English, AppLanguage.System.resolve("en-GB"))
        assertEquals(AppLanguage.English, AppLanguage.System.resolve("fr-FR"))
    }

    @Test
    fun explicitLanguageOverridesTheSystemLocale() {
        assertEquals(AppLanguage.English, AppLanguage.English.resolve("de-DE"))
        assertEquals(AppLanguage.German, AppLanguage.German.resolve("en-US"))
    }
}
