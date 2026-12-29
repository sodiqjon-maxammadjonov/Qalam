package com.mukhammadsodikh.uz.qalam

import java.io.File
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

class TranslationTest {
    @Test
    fun everyLanguageHasTheFullDictionary() {
        val assets = File("src/main/assets/i18n")
        fun dictionary(language: String) = JSONObject(File(assets, "$language.json").readText())
        val english = dictionary("en").keys().asSequence().toSet()
        assertTrue("uz" in languageNames)
        for (language in languageNames.keys) {
            val strings = dictionary(language)
            assertEquals(language, english, strings.keys().asSequence().toSet())
            for (key in english) assertTrue("$language/$key", strings.getString(key).isNotBlank())
        }
    }
}
