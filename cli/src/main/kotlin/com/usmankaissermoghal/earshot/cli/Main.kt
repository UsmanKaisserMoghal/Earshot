package com.usmankaissermoghal.earshot.cli

import java.util.Properties
import kotlin.system.exitProcess

/** The only line S1 requires: it proves the distribution starts and finds its packaged resources. */
internal fun versionLine(): String = "earshot-cli ${readVersionName()}"

internal fun readVersionName(): String {
    val stream = object {}.javaClass.getResourceAsStream("/earshot-cli.properties")
        ?: error("earshot-cli.properties is missing from the jar; the build packaged it wrongly")
    val properties = Properties().apply { stream.use { load(it) } }
    return properties.getProperty("versionName")
        ?: error("earshot-cli.properties has no versionName")
}

fun main(args: Array<String>) {
    if (args.isEmpty() || args[0] == "version") {
        println(versionLine())
        return
    }
    // check, parse and coverage are WP-E5. Refusing is louder than pretending to succeed.
    System.err.println("earshot-cli: '${args[0]}' is not implemented yet (only 'version')")
    exitProcess(2)
}
