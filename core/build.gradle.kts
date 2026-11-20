// core is pure Kotlin on the JVM (ADR 0011). It applies only the Kotlin JVM plugin, so no Android
// class can compile here, and two further guards cover what the plugin choice cannot:
//   - CoreClasspathTest scans core's own compile and runtime classpaths for Android, Room, OkHttp.
//   - verifyDependencyPolicy (buildSrc) fails on the same groups at resolution time.
plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.kotlin.serialization)
}

kotlin {
    // Same JVM target as the app, so a type compiled here is loadable there without surprises.
    jvmToolchain(17)
}

dependencies {
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.kotlinx.coroutines.core)

    testImplementation(libs.junit)
    testImplementation(libs.archunit)
}

// The classpath test must look at the PRODUCTION classpaths, not the test runtime (which holds
// JUnit and ArchUnit and would make the scan about the wrong thing). Resolved lazily, at execution.
val compileClasspathFiles = configurations.named("compileClasspath")
val runtimeClasspathFiles = configurations.named("runtimeClasspath")

tasks.test {
    useJUnit()
    inputs.files(compileClasspathFiles).withPropertyName("coreCompileClasspath")
        .withNormalizer(ClasspathNormalizer::class.java)
    inputs.files(runtimeClasspathFiles).withPropertyName("coreRuntimeClasspath")
        .withNormalizer(ClasspathNormalizer::class.java)
    jvmArgumentProviders.add(
        CommandLineArgumentProvider {
            listOf(
                "-Dearshot.core.compileClasspath=${compileClasspathFiles.get().files.joinToString(File.pathSeparator)}",
                "-Dearshot.core.runtimeClasspath=${runtimeClasspathFiles.get().files.joinToString(File.pathSeparator)}",
            )
        },
    )
    testLogging {
        events("passed", "skipped", "failed")
        exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL
    }
}

tasks.register<DependencyPolicyTask>("verifyDependencyPolicy") {
    description = "Fails on GPL/AGPL licences, analytics or ads libraries, and any Android, Room or OkHttp artifact."
    group = "verification"
    configurationNames.set(
        listOf("compileClasspath", "runtimeClasspath", "testCompileClasspath", "testRuntimeClasspath"),
    )
    forbidAndroidArtifacts.set(true)
    overridesFile.set(rootProject.layout.projectDirectory.file("gradle/licence-overrides.properties"))
    reportFile.set(layout.buildDirectory.file("reports/dependency-policy/core.txt"))
}

tasks.check {
    dependsOn("verifyDependencyPolicy")
}
