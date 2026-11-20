import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.artifacts.component.ModuleComponentIdentifier
import org.gradle.api.artifacts.component.ProjectComponentIdentifier
import org.gradle.api.artifacts.result.ResolvedArtifactResult
import org.gradle.api.artifacts.result.ResolvedComponentResult
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.provider.ListProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.InputFile
import org.gradle.api.tasks.Optional
import org.gradle.api.tasks.OutputFile
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import org.gradle.maven.MavenModule
import org.gradle.maven.MavenPomArtifact
import org.w3c.dom.Element
import java.io.File
import java.util.Properties
import javax.xml.parsers.DocumentBuilderFactory

/**
 * Fails the build when a RESOLVED dependency, transitives included, breaks the project's rules
 * (CLAUDE.md licence section, spec section 2):
 *   - its licence is GPL or AGPL (LGPL is reported as a warning, see below);
 *   - it is an analytics, crash-reporting, attribution or advertising library;
 *   - its licence is unknown or unrecognised and nobody has recorded reading it in the overrides file;
 *   - (core only) it is an Android, Room, OkHttp or SQLCipher artifact.
 *
 * It reads the resolved dependency graph, not the declarations, because a forbidden library
 * normally arrives as somebody else's dependency. The licence comes from the POM (parent POMs
 * included), because that is the only metadata every artifact on Google Maven and Maven Central has.
 *
 * Maven's convention is that several declared licences are alternatives the user picks from. A
 * component that offers GPL beside a permissive licence is therefore reported as dual-licensed, not
 * failed; one whose only licences are GPL or AGPL fails.
 *
 * LGPL is not forbidden by the spec ("No GPL or AGPL"), so it is a warning here, printed in the
 * report. Whether it should fail is an owner decision, recorded in the work package report.
 */
abstract class DependencyPolicyTask : DefaultTask() {
    /** Names of the configurations whose resolved graphs are examined, looked up at execution time. */
    @get:Input
    abstract val configurationNames: ListProperty<String>

    /** True for core: Android, androidx (Room included), OkHttp and SQLCipher may not resolve at all. */
    @get:Input
    abstract val forbidAndroidArtifacts: Property<Boolean>

    /** `group:name=licence text` lines for components whose POM licence is missing or unrecognised. */
    @get:InputFile
    @get:Optional
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val overridesFile: RegularFileProperty

    @get:OutputFile
    abstract val reportFile: RegularFileProperty

    init {
        // The task reads the project's configurations and dependency handler while it runs.
        notCompatibleWithConfigurationCache("resolves configurations and POMs at execution time")
        // Its true input is the resolved graph, which Gradle cannot fingerprint here. Never up to
        // date, otherwise adding a violating dependency could be hidden by a cached success.
        outputs.upToDateWhen { false }
    }

    @TaskAction
    fun verify() {
        val configurations = configurationNames.get().map { name ->
            project.configurations.findByName(name)
                ?: throw GradleException("${project.path}: dependency policy names configuration '$name', which does not exist")
        }

        val violations = mutableListOf<String>()
        val warnings = mutableListOf<String>()
        val unique = linkedMapOf<String, ResolvedComponentResult>()
        val chains = mutableMapOf<String, String>()
        var examinedTotal = 0

        for (configuration in configurations) {
            val components = configuration.incoming.resolutionResult.allComponents
            for (component in components) {
                if (component.id is ProjectComponentIdentifier) continue
                val id = component.id as? ModuleComponentIdentifier ?: continue
                examinedTotal++
                val key = "${id.group}:${id.module}:${id.version}"
                if (key !in unique) {
                    unique[key] = component
                    chains[key] = "${configuration.name}: ${chainTo(component)}"
                }
            }
        }

        // A graph with no module components is a resolution that went wrong, not a clean project.
        if (unique.isEmpty()) {
            throw GradleException(
                "${project.path}: dependency policy examined zero external components across " +
                    "${configurationNames.get()}. That is a shape mismatch, not a pass.",
            )
        }

        val overrides = loadOverrides()
        val licences = readLicences(unique)
        val tally = sortedMapOf<String, Int>()

        for ((key, _) in unique) {
            val (group, name, _) = key.split(":")
            val via = chains.getValue(key)

            forbiddenByName(group, name)?.let { reason ->
                violations += "$key is forbidden ($reason). Resolved via $via"
            }
            if (forbidAndroidArtifacts.get() && isAndroidArtifact(group)) {
                violations += "$key is an Android, Room, OkHttp or SQLCipher artifact and core may not have one on any " +
                    "classpath. Resolved via $via"
            }

            val declared = licences[key].orEmpty()
            val override = overrides["$group:$name"]
            val verdict = classify(declared, override)
            tally.merge(verdict.family, 1, Int::plus)
            when (verdict.status) {
                Status.FAIL -> violations += "$key: ${verdict.message}. Resolved via $via"
                Status.WARN -> warnings += "$key: ${verdict.message}"
                Status.OK -> Unit
            }
        }

        val summary = buildString {
            appendLine("Dependency policy for ${project.path}")
            appendLine("  configurations examined : ${configurationNames.get().joinToString()}")
            appendLine("  components examined     : $examinedTotal (across configurations)")
            appendLine("  unique modules examined : ${unique.size}")
            appendLine("  licence families        : ${tally.entries.joinToString { "${it.key}=${it.value}" }}")
            appendLine("  warnings                : ${warnings.size}")
            warnings.forEach { appendLine("    WARN $it") }
            appendLine("  violations              : ${violations.size}")
            violations.forEach { appendLine("    FAIL $it") }
            appendLine("  modules:")
            unique.keys.sorted().forEach { appendLine("    $it  [${describe(licences[it].orEmpty())}]") }
        }
        reportFile.get().asFile.apply {
            parentFile.mkdirs()
            writeText(summary)
        }
        logger.lifecycle(
            "Dependency policy ${project.path}: ${unique.size} unique modules examined " +
                "($examinedTotal component resolutions), ${warnings.size} warnings, ${violations.size} violations",
        )
        warnings.forEach { logger.warn("  WARN $it") }
        if (violations.isNotEmpty()) {
            throw GradleException(
                "Dependency policy failed for ${project.path} with ${violations.size} violation(s):\n" +
                    violations.joinToString("\n") { "  - $it" } +
                    "\nFull report: ${reportFile.get().asFile}",
            )
        }
    }

    // ---- name-based rules ----------------------------------------------------------------------

    private fun forbiddenByName(group: String, name: String): String? {
        FORBIDDEN_GROUPS.firstOrNull { group == it.first || group.startsWith(it.first + ".") }?.let { return it.second }
        if (group == "com.google.android.gms" && GMS_FORBIDDEN_NAME_PREFIXES.any { name.startsWith(it) }) {
            return "Google Play services measurement, ads or Firebase bridge"
        }
        return null
    }

    private fun isAndroidArtifact(group: String): Boolean =
        ANDROID_GROUPS.any { group == it || group.startsWith("$it.") }

    // ---- licence classification ----------------------------------------------------------------

    private enum class Status { OK, WARN, FAIL }

    private data class Verdict(val status: Status, val family: String, val message: String)

    private data class Licence(val name: String, val url: String) {
        val text: String = "$name $url".lowercase()
    }

    private fun family(licence: Licence): String {
        val t = licence.text
        return when {
            "affero" in t || "agpl" in t -> "AGPL"
            "lgpl" in t || "lesser general public" in t || "library general public" in t -> "LGPL"
            // One entry that names GPL beside a permissive licence is a dual licence written on a
            // single line, for example "CDDL + GPLv2 with classpath exception" (javax.annotation-api).
            // The permissive option is the one relied on. A GPL-only entry never reaches this branch.
            GPL_PATTERN.containsMatchIn(t) && PERMISSIVE_PATTERN.containsMatchIn(t) -> "dual"
            GPL_PATTERN.containsMatchIn(t) -> "GPL"
            PERMISSIVE_PATTERN.containsMatchIn(t) -> "permissive"
            else -> "unrecognised"
        }
    }

    private fun classify(declared: List<Licence>, override: String?): Verdict {
        if (declared.isEmpty()) {
            return if (override != null) {
                Verdict(Status.OK, "override", "no licence in POM; override on record: $override")
            } else {
                Verdict(Status.FAIL, "unknown", "no licence declared in its POM or parent POMs, and no entry in the overrides file")
            }
        }
        val families = declared.map { it to family(it) }
        // Declared GPL/AGPL only, with no alternative to choose: fail.
        val nonCopyleft = families.filter { it.second != "GPL" && it.second != "AGPL" }
        if (nonCopyleft.isEmpty()) {
            val fam = families.first().second
            return Verdict(Status.FAIL, fam, "every declared licence is $fam (${declared.joinToString { it.name.ifBlank { it.url } }})")
        }
        val copyleftOffered = families.any { it.second == "GPL" || it.second == "AGPL" || it.second == "dual" }
        val recognised = nonCopyleft.filter { it.second == "permissive" || it.second == "LGPL" || it.second == "dual" }
        if (recognised.isEmpty()) {
            return if (override != null) {
                Verdict(Status.OK, "override", "licence not recognised (${declared.joinToString { it.name.ifBlank { it.url } }}); override on record: $override")
            } else {
                Verdict(
                    Status.FAIL,
                    "unrecognised",
                    "licence not recognised as permissive (${declared.joinToString { it.name.ifBlank { it.url } }}); " +
                        "read its terms and record them in gradle/licence-overrides.properties",
                )
            }
        }
        if (recognised.all { it.second == "LGPL" }) {
            return Verdict(Status.WARN, "LGPL", "LGPL is not forbidden by the spec but needs the owner's decision before it ships")
        }
        if (copyleftOffered) {
            return Verdict(Status.WARN, "dual", "dual-licensed with a GPL/AGPL option; the permissive alternative is the one relied on")
        }
        return Verdict(Status.OK, "permissive", "")
    }

    private fun describe(declared: List<Licence>): String =
        if (declared.isEmpty()) "no POM licence" else declared.joinToString(" | ") { it.name.ifBlank { it.url } }

    private fun loadOverrides(): Map<String, String> {
        val file = overridesFile.orNull?.asFile ?: return emptyMap()
        if (!file.exists()) return emptyMap()
        val props = Properties()
        file.reader(Charsets.UTF_8).use { props.load(it) }
        return props.stringPropertyNames().associateWith { props.getProperty(it).trim() }
    }

    // ---- POM reading ---------------------------------------------------------------------------

    private fun readLicences(components: Map<String, ResolvedComponentResult>): Map<String, List<Licence>> {
        val keys = components.keys.toList()
        val ids = components.values.map { it.id }.filterIsInstance<ModuleComponentIdentifier>()

        val result = project.dependencies.createArtifactResolutionQuery()
            .forComponents(ids)
            .withArtifacts(MavenModule::class.java, MavenPomArtifact::class.java)
            .execute()

        val poms = mutableMapOf<String, File>()
        for (component in result.resolvedComponents) {
            val id = component.id as? ModuleComponentIdentifier ?: continue
            val artifact = component.getArtifacts(MavenPomArtifact::class.java)
                .filterIsInstance<ResolvedArtifactResult>().firstOrNull() ?: continue
            poms["${id.group}:${id.module}:${id.version}"] = artifact.file
        }

        return keys.associateWith { key ->
            val pom = poms[key]
            if (pom == null) emptyList() else licencesOf(pom, depth = 0)
        }
    }

    private fun licencesOf(pomFile: File, depth: Int): List<Licence> {
        val document = parse(pomFile)
        val root = document.documentElement
        val own = children(children(root, "licenses").firstOrNull(), "license").map {
            Licence(
                name = children(it, "name").firstOrNull()?.textContent.orEmpty().trim(),
                url = children(it, "url").firstOrNull()?.textContent.orEmpty().trim(),
            )
        }
        if (own.isNotEmpty() || depth >= MAX_PARENT_DEPTH) return own

        val parent = children(root, "parent").firstOrNull() ?: return emptyList()
        val coordinates = listOf("groupId", "artifactId", "version").map {
            children(parent, it).firstOrNull()?.textContent.orEmpty().trim()
        }
        if (coordinates.any { it.isEmpty() }) return emptyList()
        val parentPom = resolveParentPom(coordinates[0], coordinates[1], coordinates[2]) ?: return emptyList()
        return licencesOf(parentPom, depth + 1)
    }

    private fun resolveParentPom(group: String, name: String, version: String): File? =
        runCatching {
            val dependency = project.dependencies.create("$group:$name:$version@pom")
            val detached = project.configurations.detachedConfiguration(dependency)
            detached.isTransitive = false
            detached.resolve().firstOrNull()
        }.getOrNull()

    private fun parse(file: File) =
        DocumentBuilderFactory.newInstance().apply {
            // POMs are untrusted input fetched from the network: no DTDs, no external entities.
            setFeature("http://apache.org/xml/features/disallow-doctype-decl", true)
            isNamespaceAware = false
        }.newDocumentBuilder().parse(file)

    private fun children(parent: Element?, tag: String): List<Element> {
        if (parent == null) return emptyList()
        val out = mutableListOf<Element>()
        val nodes = parent.childNodes
        for (i in 0 until nodes.length) {
            val node = nodes.item(i)
            if (node is Element && node.tagName == tag) out += node
        }
        return out
    }

    // ---- graph helpers -------------------------------------------------------------------------

    private fun label(component: ResolvedComponentResult): String =
        when (val id = component.id) {
            is ProjectComponentIdentifier -> "project ${id.projectPath}"
            is ModuleComponentIdentifier -> "${id.group}:${id.module}:${id.version}"
            else -> id.displayName
        }

    private fun chainTo(component: ResolvedComponentResult): String {
        val path = mutableListOf(label(component))
        val seen = mutableSetOf(component)
        var current = component
        while (true) {
            val parent = current.dependents.firstOrNull { !it.isConstraint && it.from !in seen }?.from ?: break
            path += label(parent)
            seen += parent
            current = parent
        }
        return path.reversed().joinToString(" -> ")
    }

    private companion object {
        const val MAX_PARENT_DEPTH = 5

        /** group (and its subgroups) to the reason it is refused. CLAUDE.md hard rule 12 and spec section 2. */
        val FORBIDDEN_GROUPS = listOf(
            "com.google.firebase" to "Firebase (analytics, crash reporting, messaging bridge)",
            "com.crashlytics" to "Crashlytics",
            "io.fabric" to "Fabric / Crashlytics",
            "io.sentry" to "Sentry crash reporting",
            "com.appsflyer" to "AppsFlyer attribution",
            "com.adjust" to "Adjust attribution",
            "com.facebook.android" to "Facebook SDK",
            "com.mixpanel" to "Mixpanel analytics",
            "com.amplitude" to "Amplitude analytics",
            "com.segment" to "Segment analytics",
            "com.flurry" to "Flurry analytics",
            "com.bugsnag" to "Bugsnag crash reporting",
            "com.microsoft.appcenter" to "App Center analytics and crashes",
            "com.datadoghq" to "Datadog RUM",
            "com.newrelic" to "New Relic",
            "io.branch.sdk" to "Branch attribution",
            "com.onesignal" to "OneSignal",
            "com.posthog" to "PostHog analytics",
            "io.embrace" to "Embrace",
            "com.kochava" to "Kochava attribution",
            "com.singular" to "Singular attribution",
            "com.braze" to "Braze",
            "com.appboy" to "Braze (Appboy)",
            "com.clevertap" to "CleverTap",
            "com.moengage" to "MoEngage",
            "org.matomo" to "Matomo analytics",
            "com.heapanalytics" to "Heap analytics",
            "com.applovin" to "AppLovin ads",
            "com.unity3d.ads" to "Unity Ads",
            "com.ironsource" to "ironSource ads",
            "com.mopub" to "MoPub ads",
            "com.google.ads" to "Google ads",
            "com.google.android.ump" to "Google User Messaging Platform (ads consent)",
            "com.google.android.datatransport" to "Google Data Transport (Firebase telemetry transport)",
        )

        /** Names within com.google.android.gms that carry measurement, ads or Firebase. */
        val GMS_FORBIDDEN_NAME_PREFIXES = listOf(
            "play-services-measurement",
            "play-services-ads",
            "play-services-analytics",
            "play-services-appset",
            "play-services-tagmanager",
            "firebase-",
        )

        /** Groups that must never resolve into core (ADR 0011). */
        val ANDROID_GROUPS = listOf(
            "android",
            "androidx",
            "com.android",
            "com.google.android",
            "com.squareup.okhttp3",
            "net.zetetic",
            "org.robolectric",
        )

        // \bgpl: also catches "GPL-2.0", "GPLv3" and "gnu general public"; the LGPL/AGPL cases are tested first.
        val GPL_PATTERN = Regex("""(^|[^a-z])gpl|gnu general public|gnu/gpl""")

        // Families the project has actually read and accepts. Anything else must be recorded by hand.
        val PERMISSIVE_PATTERN = Regex(
            """apache|(^|[^a-z])mit([^a-z]|$)|bsd|(^|[^a-z])isc([^a-z]|$)|eclipse public|(^|[^a-z])epl|mozilla public|(^|[^a-z])mpl|""" +
                """cddl|common development and distribution|public domain|unlicense|creative commons|(^|[^a-z])cc0|unicode|""" +
                """bouncy ?castle|zlib|the sqlite""",
        )
    }
}
