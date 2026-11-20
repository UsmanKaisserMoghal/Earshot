// earshot-cli: the JVM host of the one Kotlin engine (ADR 0008). It depends on core and on nothing
// Android, so the Python lab can run the exact parser the phone runs.
plugins {
    alias(libs.plugins.kotlin.jvm)
    application
}

kotlin {
    jvmToolchain(17)
}

dependencies {
    implementation(project(":core"))

    testImplementation(libs.junit)
}

application {
    mainClass.set("com.usmankaissermoghal.earshot.cli.MainKt")
    applicationName = "earshot-cli"
}

// The version printed by the CLI is the one in gradle.properties, injected into a resource, so
// there is one place to change it. TestVersion checks the placeholder was really replaced.
val versionName = providers.gradleProperty("earshot.versionName")
tasks.processResources {
    inputs.property("earshotVersionName", versionName)
    filesMatching("earshot-cli.properties") {
        expand("versionName" to versionName.get())
    }
}

tasks.test {
    useJUnit()
    testLogging {
        events("passed", "skipped", "failed")
        exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL
    }
}

tasks.register<DependencyPolicyTask>("verifyDependencyPolicy") {
    description = "Fails on GPL/AGPL licences and on analytics, crash-reporting, attribution or ads libraries."
    group = "verification"
    configurationNames.set(listOf("runtimeClasspath", "testRuntimeClasspath"))
    forbidAndroidArtifacts.set(true)
    overridesFile.set(rootProject.layout.projectDirectory.file("gradle/licence-overrides.properties"))
    reportFile.set(layout.buildDirectory.file("reports/dependency-policy/cli.txt"))
}

tasks.check {
    dependsOn("verifyDependencyPolicy")
}
