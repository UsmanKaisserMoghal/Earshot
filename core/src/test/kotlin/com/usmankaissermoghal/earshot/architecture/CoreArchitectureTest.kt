package com.usmankaissermoghal.earshot.architecture

import com.tngtech.archunit.core.domain.JavaClasses
import com.tngtech.archunit.core.importer.ClassFileImporter
import com.tngtech.archunit.lang.ArchRule
import com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes
import com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses
import com.tngtech.archunit.library.dependencies.SlicesRuleDefinition.slices
import org.junit.Assert.assertTrue
import org.junit.Test

// These tests live outside the `core` package on purpose: the rules below describe `core..`, and a
// test class inside it would be judged by them.
class CoreArchitectureTest {
    private val core: JavaClasses = ClassFileImporter().importPackages(ROOT)

    private fun assertRule(rule: ArchRule) = rule.check(core)

    @Test
    fun `the scan sees core classes in all five packages - a package it cannot see passes every rule by default`() {
        // Hard rule 3 applied to the test itself: a rule over zero classes is a silent zero.
        for (pkg in PACKAGES) {
            val found = core.count { it.packageName.startsWith("$ROOT.$pkg") }
            assertTrue("no classes scanned in $ROOT.$pkg; the direction rules would be vacuous", found > 0)
        }
    }

    @Test
    fun `core cannot reach android androidx room or okhttp - the engine would stop being testable on the JVM in milliseconds`() {
        assertRule(
            noClasses().that().resideInAPackage("$ROOT..")
                .should().dependOnClassesThat().resideInAnyPackage(
                    "android..",
                    "androidx..", // includes androidx.room
                    "com.google.android..",
                    "okhttp3..",
                    "net.zetetic..", // SQLCipher belongs to app.data, never to the engine
                )
                .because("ADR 0011: core is pure JVM, and Room, OkHttp and SQLCipher are app concerns"),
        )
    }

    @Test
    fun `domain depends on nothing above it - a domain type that needs the parser makes the model untestable alone`() {
        assertRule(
            noClasses().that().resideInAPackage("$ROOT.domain..")
                .should().dependOnClassesThat().resideInAnyPackage(
                    "$ROOT.parsing..",
                    "$ROOT.pipeline..",
                    "$ROOT.intelligence..",
                )
                .because("spec section 3: domain is the bottom of domain <- parsing <- pipeline <- intelligence"),
        )
    }

    @Test
    fun `parsing never reaches pipeline or intelligence - a parser that knows about merging stops being a pure function of text`() {
        assertRule(
            noClasses().that().resideInAPackage("$ROOT.parsing..")
                .should().dependOnClassesThat().resideInAnyPackage(
                    "$ROOT.pipeline..",
                    "$ROOT.intelligence..",
                )
                .because("spec section 3: parsing may use domain only"),
        )
    }

    @Test
    fun `pipeline never reaches intelligence - a guess feeding back into merging would let a model decide an account`() {
        assertRule(
            noClasses().that().resideInAPackage("$ROOT.pipeline..")
                .should().dependOnClassesThat().resideInAnyPackage("$ROOT.intelligence..")
                .because("hard rule 1: no model or heuristic decides an amount, a date, an account or a direction"),
        )
    }

    @Test
    fun `io depends on domain only - an exporter that reaches the pipeline would couple the archive format to the merge ladder`() {
        assertRule(
            noClasses().that().resideInAPackage("$ROOT.io..")
                .should().dependOnClassesThat().resideInAnyPackage(
                    "$ROOT.parsing..",
                    "$ROOT.pipeline..",
                    "$ROOT.intelligence..",
                )
                .because("spec section 3: io depends on domain only"),
        )
    }

    @Test
    fun `no package cycles between the five core packages - a cycle makes the stated direction unprovable`() {
        assertRule(
            slices().matching("$ROOT.(*)..").should().beFreeOfCycles(),
        )
    }

    @Test
    fun `every core class lives in one of the five named packages - a class in a stray package escapes the direction rules`() {
        assertRule(
            classes().that().resideInAPackage("$ROOT..")
                .should().resideInAnyPackage(*PACKAGES.map { "$ROOT.$it.." }.toTypedArray())
                .because("spec section 3 names exactly five packages; a sixth needs a spec change, not a quiet new folder"),
        )
    }

    private companion object {
        const val ROOT = "com.usmankaissermoghal.earshot.core"
        val PACKAGES = listOf("domain", "parsing", "pipeline", "intelligence", "io")
    }
}
