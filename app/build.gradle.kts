import org.gradle.api.artifacts.Configuration
import org.gradle.api.attributes.Attribute

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.roborazzi)
}

android {
    namespace = "com.usmankaissermoghal.earshot"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.usmankaissermoghal.earshot"
        minSdk = 29
        targetSdk = 36
        // Increases on every delivered build; versionName is phase.build (spec section 13).
        versionCode = 1
        versionName = providers.gradleProperty("earshot.versionName").get()

        // The one device is a 64-bit ARM phone. Restricting now means no native library (SQLCipher,
        // later) is ever packaged for an ABI nobody runs, which would count against the 15 MB budget.
        ndk { abiFilters += "arm64-v8a" }
    }

    buildTypes {
        release {
            // R8 and resource shrinking are on from the first build, so a size regression is seen
            // the day it happens. No signing config here: delivery is WP-S2.
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
    }

    testOptions {
        unitTests {
            // Robolectric reads the merged manifest and resources, which is what lets the
            // hardening tests inspect the app as the framework will see it.
            isIncludeAndroidResources = true
        }
    }

    packaging {
        resources {
            // Licence texts and build metadata duplicated across dependencies; none is needed at runtime.
            excludes += setOf("/META-INF/{AL2.0,LGPL2.1}", "/META-INF/DEPENDENCIES", "/META-INF/*.version")
        }
    }
}

kotlin {
    jvmToolchain(17)
}

// Rule packs live in the top-level rules/ folder (spec section 3) and ship as assets/rules/*.json.
androidComponents {
    onVariants { variant ->
        val packageRules = tasks.register<PackageRulesTask>(
            "package${variant.name.replaceFirstChar { it.uppercase() }}Rules",
        ) {
            rulesDir.set(rootProject.layout.projectDirectory.dir("rules"))
        }
        variant.sources.assets?.addGeneratedSourceDirectory(packageRules, PackageRulesTask::outputDir)
    }
}

dependencies {
    implementation(project(":core"))

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.activity.compose)

    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.test.core)
    testImplementation(libs.androidx.test.ext.junit)
    testImplementation(platform(libs.androidx.compose.bom))
    testImplementation(libs.androidx.compose.ui.test.junit4)
    testImplementation(libs.roborazzi)
    testImplementation(libs.roborazzi.compose)
    testImplementation(libs.roborazzi.junit.rule)
    // Supplies the manifest entry ComponentActivity-based compose tests need to launch.
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}

// ---- Catalog entries that are declared but not applied yet ------------------------------------------
//
// Room, SQLCipher, WorkManager, biometric, OkHttp and Navigation belong to later work packages, and
// shipping their code now would spend the size budget on nothing. They are still proven here: these
// two configurations resolve every one of them, with this module's own variant attributes, and the
// dependency policy gate reads their graphs, so a version that does not resolve or a transitive that
// breaks the licence rules fails today rather than at the work package that needs it.
//
// Nothing extends from these configurations, so none of it can reach an APK.
val deferredLibraries = configurations.create("deferredLibraries") {
    description = "Libraries the catalog declares for later work packages (resolved, never packaged)."
    isCanBeConsumed = false
    isCanBeResolved = true
}
val deferredBuildTools = configurations.create("deferredBuildTools") {
    description = "Annotation processors and similar JVM tools for later work packages (resolved, never packaged)."
    isCanBeConsumed = false
    isCanBeResolved = true
}

dependencies {
    deferredLibraries(platform(libs.androidx.compose.bom))
    deferredLibraries(libs.androidx.navigation.compose)
    deferredLibraries(libs.androidx.room.runtime)
    deferredLibraries(libs.androidx.work.runtime.ktx)
    deferredLibraries(libs.androidx.biometric)
    deferredLibraries(libs.sqlcipher.android)
    deferredLibraries(libs.okhttp)
    deferredLibraries(libs.kotlinx.coroutines.android)
    deferredBuildTools(libs.androidx.room.compiler)
}

androidComponents {
    onVariants(selector().withBuildType("release")) { variant ->
        // Borrow the release runtime classpath's attributes so Gradle picks the same Android
        // variants of each AAR that the real build would.
        val release = configurations.getByName("${variant.name}RuntimeClasspath")
        copyAttributes(from = release, to = deferredLibraries)
    }
}

@Suppress("UNCHECKED_CAST")
fun copyAttributes(from: Configuration, to: Configuration) {
    for (key in from.attributes.keySet()) {
        val attribute = key as Attribute<Any>
        to.attributes.attribute(attribute, from.attributes.getAttribute(attribute)!!)
    }
}

// The annotation processor runs on the plain JVM, not on a device.
deferredBuildTools.attributes {
    attribute(org.gradle.api.attributes.Usage.USAGE_ATTRIBUTE, objects.named(org.gradle.api.attributes.Usage.JAVA_RUNTIME))
    attribute(
        org.gradle.api.attributes.Category.CATEGORY_ATTRIBUTE,
        objects.named(org.gradle.api.attributes.Category.LIBRARY),
    )
}

tasks.register("verifyCatalogResolves") {
    group = "verification"
    description = "Resolves every catalog library that is declared but not yet applied, and counts them."
    val libraries = deferredLibraries
    val tools = deferredBuildTools
    doLast {
        val names = mutableListOf<String>()
        for (configuration in listOf(libraries, tools)) {
            val components = configuration.incoming.resolutionResult.allComponents
                .map { it.id }.filterIsInstance<org.gradle.api.artifacts.component.ModuleComponentIdentifier>()
            // Resolve the artifacts too, not just the graph: a missing AAR fails here.
            val files = configuration.incoming.artifacts.artifactFiles.files
            check(components.isNotEmpty() && files.isNotEmpty()) { "${configuration.name} resolved nothing" }
            names += components.map { "${it.group}:${it.module}:${it.version}" }
            logger.lifecycle("${configuration.name}: ${components.size} components, ${files.size} files")
        }
        val required = listOf(
            "androidx.navigation:navigation-compose", "androidx.room:room-runtime", "androidx.room:room-compiler",
            "androidx.work:work-runtime-ktx", "androidx.biometric:biometric", "net.zetetic:sqlcipher-android",
            "com.squareup.okhttp3:okhttp",
        )
        for (module in required) {
            val hit = names.firstOrNull { it.startsWith("$module:") }
            check(hit != null) { "$module did not resolve" }
            logger.lifecycle("  resolved $hit")
        }
    }
}

tasks.register<DependencyPolicyTask>("verifyDependencyPolicy") {
    description = "Fails on GPL/AGPL licences and on analytics, crash-reporting, attribution or ads libraries."
    group = "verification"
    // releaseRuntimeClasspath is what ships. The others cover everything that is built or run
    // around it, so a forbidden library cannot hide in the debug build, the tests or the deferred set.
    configurationNames.set(
        listOf(
            "releaseRuntimeClasspath",
            "debugRuntimeClasspath",
            "debugUnitTestRuntimeClasspath",
            "deferredLibraries",
            "deferredBuildTools",
        ),
    )
    forbidAndroidArtifacts.set(false)
    overridesFile.set(rootProject.layout.projectDirectory.file("gradle/licence-overrides.properties"))
    reportFile.set(layout.buildDirectory.file("reports/dependency-policy/app.txt"))
}

tasks.named("check") {
    dependsOn("verifyDependencyPolicy", "verifyCatalogResolves")
}
