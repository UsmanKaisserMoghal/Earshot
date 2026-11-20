package com.usmankaissermoghal.earshot.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

/**
 * Reads the manifest and the data extraction rules as files, with no Android framework in the way,
 * so a change that reopens a door fails in milliseconds with the attribute named.
 *
 * Each test names what an attacker or an accident gains if the line is lost (spec section 8).
 */
class ManifestHardeningTest {
    private val manifest = parse("src/main/AndroidManifest.xml")
    private val application: Element = manifest.getElementsByTagName("application").item(0) as Element

    @Test
    fun `allowBackup is false - the ciphertext database and its wrapped key would otherwise be copied to Google Drive and to other phones`() {
        assertEquals("false", application.getAttributeNS(ANDROID_NS, "allowBackup"))
    }

    @Test
    fun `cleartext traffic is refused - a Wallet bearer token could otherwise cross the network in the clear`() {
        assertEquals("false", application.getAttributeNS(ANDROID_NS, "usesCleartextTraffic"))
    }

    @Test
    fun `data extraction rules are wired and the file exists - allowBackup alone does not govern Android 12 device transfer`() {
        val reference = application.getAttributeNS(ANDROID_NS, "dataExtractionRules")
        assertEquals("@xml/data_extraction_rules", reference)
        assertTrue("res/xml/data_extraction_rules.xml is missing", File("src/main/res/xml/data_extraction_rules.xml").isFile)
    }

    @Test
    fun `data extraction rules exclude every domain from cloud backup and from device transfer - a missing domain is a leak`() {
        val rules = parse("src/main/res/xml/data_extraction_rules.xml").documentElement
        for (section in listOf("cloud-backup", "device-transfer")) {
            val nodes = rules.getElementsByTagName(section)
            assertEquals("expected exactly one <$section>", 1, nodes.length)
            val element = nodes.item(0) as Element
            assertEquals("<$section> must exclude, never include", 0, element.getElementsByTagName("include").length)
            val excluded = (0 until element.getElementsByTagName("exclude").length)
                .map { (element.getElementsByTagName("exclude").item(it) as Element) }
            assertTrue("every exclude must cover a whole domain, not a path inside it", excluded.none { it.hasAttribute("path") })
            assertEquals("<$section> excluded domains", ALL_DOMAINS, excluded.map { it.getAttribute("domain") }.toSet())
        }
    }

    @Test
    fun `no permission is requested beyond the allowlist - S1 asks for nothing, and a library cannot quietly add one`() {
        val requested = elementsNamed("uses-permission").map { it.getAttributeNS(ANDROID_NS, "name") }.toSet()
        val extra = requested - ALLOWED_PERMISSIONS
        assertTrue("manifest requests permissions that are not on the allowlist: $extra", extra.isEmpty())
    }

    @Test
    fun `no foreground service is declared - dataSync foreground services are capped at 6h in 24h on API 35 and later`() {
        // Hard rule 11. The notification listener (WP-C2) is a bound service, not a foreground one.
        val withType = (elementsNamed("service")).filter { it.hasAttributeNS(ANDROID_NS, "foregroundServiceType") }
        assertTrue("foreground service types declared: ${withType.map { it.getAttributeNS(ANDROID_NS, "name") }}", withType.isEmpty())
        val foregroundPermissions = elementsNamed("uses-permission")
            .map { it.getAttributeNS(ANDROID_NS, "name") }.filter { it.contains("FOREGROUND_SERVICE") }
        assertTrue("foreground service permissions requested: $foregroundPermissions", foregroundPermissions.isEmpty())
    }

    @Test
    fun `the launcher activity declares exported explicitly - an implicit default changed behaviour between Android versions`() {
        val activities = elementsNamed("activity")
        assertEquals("S1 has exactly one activity", 1, activities.size)
        assertTrue(activities.single().hasAttributeNS(ANDROID_NS, "exported"))
    }

    private fun elementsNamed(tag: String): List<Element> {
        val nodes = manifest.getElementsByTagName(tag)
        return (0 until nodes.length).map { nodes.item(it) as Element }
    }

    private companion object {
        const val ANDROID_NS = "http://schemas.android.com/apk/res/android"

        // WP-C2 adds exactly the SMS permissions it needs here, in the same change that adds them to the manifest.
        val ALLOWED_PERMISSIONS: Set<String> = emptySet()

        val ALL_DOMAINS = setOf(
            "root", "file", "database", "sharedpref", "external",
            "device_root", "device_file", "device_database", "device_sharedpref",
        )

        fun parse(path: String) =
            DocumentBuilderFactory.newInstance().apply { isNamespaceAware = true }
                .newDocumentBuilder().parse(File(path).also { require(it.isFile) { "${it.absolutePath} not found; tests run from the app module" } })
    }
}
