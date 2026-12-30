package com.mukhammadsodikh.uz.qalam.architecture

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ArchitectureTest {
    private val base = "com.mukhammadsodikh.uz.qalam"
    private val root = File("src/main/java", base.replace('.', '/'))
    private val sources = root.walkTopDown().filter { it.extension == "kt" }

    @Test
    fun packagesMatchDirectoriesAndRootContainsOnlyAndroidEntryPoints() {
        val entries = setOf("MainActivity.kt", "SumoriApp.kt", "QuickWidget.kt", "AlarmReceiver.kt")
        assertEquals(entries, sources.filter { it.parentFile == root }.map { it.name }.toSet())
        for (file in sources) {
            val path = file.relativeTo(File("src/main/java")).invariantSeparatorsPath
            val expected = path.substringBeforeLast('/').replace('/', '.')
            assertEquals(path, "package $expected", file.readLines().first { it.startsWith("package ") })
        }
    }

    @Test
    fun dependenciesPointInward() {
        assertTrue(root.isDirectory)
        for (file in sources) {
            val path = file.relativeTo(root).invariantSeparatorsPath
            for (line in file.readLines().filter { it.startsWith("import ") }) {
                val name = line.removePrefix("import ")
                val message = "$path imports $name"
                if (name == "$base.BuildConfig" || name.startsWith("$base.BuildConfig.")) {
                    throw AssertionError("$path must read metadata from AppConfig")
                }
                if (path.startsWith("domain/")) {
                    assertTrue(message, listOf("java.", "kotlin.", "kotlinx.", "$base.domain.").any(name::startsWith))
                }
                if (path.startsWith("presentation/state/")) {
                    assertTrue(message, !name.startsWith("android.") && !name.startsWith("java.net."))
                    if (name.startsWith("$base.")) {
                        assertTrue(message, name.startsWith("$base.domain.") || name.startsWith("$base.presentation.state."))
                    }
                }
                if (path.startsWith("data/") || path.startsWith("storage/")) {
                    assertTrue(message, !name.startsWith("$base.feature.") && !name.startsWith("$base.presentation."))
                }
            }
        }
    }
}
