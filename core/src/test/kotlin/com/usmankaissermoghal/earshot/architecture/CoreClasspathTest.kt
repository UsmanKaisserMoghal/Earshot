package com.usmankaissermoghal.earshot.architecture

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipOutputStream

// ArchUnit (CoreArchitectureTest) sees what core's own bytecode references. It cannot see an
// Android jar that arrived on the classpath and has not been used yet, and a later import would
// then compile without complaint. This test looks at the classpath itself.
class CoreClasspathTest {
    @get:Rule
    val temp = TemporaryFolder()

    @Test
    fun `core compile and runtime classpaths hold no android androidx room okhttp or sqlcipher - core would silently stop being a JVM library`() {
        for (property in listOf("earshot.core.compileClasspath", "earshot.core.runtimeClasspath")) {
            val entries = classpathFrom(property)
            val violations = entries.flatMap { findForbidden(it) }
            assertTrue(
                "$property contains forbidden content: ${violations.joinToString()}",
                violations.isEmpty(),
            )
        }
    }

    @Test
    fun `the scan really reads the classpath - a scan that finds no jars would pass for the wrong reason`() {
        // Hard rule 3: a count of zero is a shape mismatch until proven otherwise. kotlin-stdlib is on
        // every Kotlin module's compile and runtime classpath, so its absence means the property
        // is wrong, not that core is clean.
        for (property in listOf("earshot.core.compileClasspath", "earshot.core.runtimeClasspath")) {
            val entries = classpathFrom(property)
            assertTrue("$property lists no entries", entries.isNotEmpty())
            assertTrue(
                "$property does not contain kotlin-stdlib, so the property does not describe core's classpath: $entries",
                entries.any { it.name.startsWith("kotlin-stdlib") },
            )
        }
    }

    @Test
    fun `the detector flags a jar that carries androidx classes - proving the scan can fail`() {
        val jar = temp.newFile("fake-androidx.jar")
        ZipOutputStream(jar.outputStream()).use { zip ->
            zip.putNextEntry(ZipEntry("androidx/annotation/Nullable.class"))
            zip.closeEntry()
        }
        assertEquals(listOf("fake-androidx.jar!androidx/annotation/Nullable.class"), findForbidden(jar))
    }

    @Test
    fun `the detector flags a class directory that carries okhttp classes`() {
        val dir = temp.newFolder("classes")
        File(dir, "okhttp3").mkdirs()
        File(dir, "okhttp3/OkHttpClient.class").writeText("x")
        assertEquals(listOf("classes!okhttp3/OkHttpClient.class"), findForbidden(dir))
    }

    private fun classpathFrom(property: String): List<File> {
        val raw = System.getProperty(property)
        assertTrue("system property $property is not set; the Gradle test task must provide it", !raw.isNullOrBlank())
        return raw.split(File.pathSeparator).filter { it.isNotBlank() }.map(::File)
    }

    // The first forbidden entry per classpath element is enough to name the culprit.
    private fun findForbidden(root: File): List<String> {
        val hit: String? =
            when {
                root.isDirectory ->
                    root.walkTopDown().filter { it.isFile }
                        .map { it.relativeTo(root).invariantSeparatorsPath }
                        .firstOrNull(::isForbidden)
                root.isFile && root.name.endsWith(".jar") ->
                    ZipFile(root).use { zip -> zip.entries().asSequence().map { it.name }.firstOrNull(::isForbidden) }
                else -> null
            }
        return if (hit == null) emptyList() else listOf("${root.name}!$hit")
    }

    private fun isForbidden(entryName: String): Boolean = FORBIDDEN_PREFIXES.any { entryName.startsWith(it) }

    private companion object {
        // Entry-name prefixes. androidx/ covers androidx.room; META-INF is deliberately not scanned.
        val FORBIDDEN_PREFIXES =
            listOf(
                "android/",
                "androidx/",
                "com/android/",
                "com/google/android/",
                "okhttp3/",
                "net/zetetic/",
                "org/robolectric/",
            )
    }
}
