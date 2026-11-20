package com.usmankaissermoghal.earshot.app

import android.app.Application
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class AppContainerTest {
    @Test
    fun `the process has one container reached through the application - a second container would be a second database pool`() {
        val app = ApplicationProvider.getApplicationContext<Application>() as EarshotApp
        // Typed as Context so the Context.container extension is the one exercised, not the member.
        val context: Context = app
        assertSame(app.container, app.container)
        assertSame("the Context.container extension must return the application's container", app.container, context.container)
        assertSame(app, app.container.applicationContext)
    }

    @Test
    fun `only EarshotApp constructs an AppContainer - a constructor call anywhere else bypasses the once-per-process guarantee`() {
        val sources = File("src/main/kotlin").walkTopDown().filter { it.isFile && it.extension == "kt" }.toList()
        // Hard rule 3 on the test itself: no sources found would pass the check below for the wrong reason.
        check(sources.size >= 4) { "expected to scan the app sources, found ${sources.size}" }
        val constructionSites = sources.filter { file ->
            file.readLines().any { line ->
                val code = line.trimStart()
                code.contains("AppContainer(") && !code.startsWith("class AppContainer") && !code.startsWith("//") && !code.startsWith("*")
            }
        }.map { it.name }
        assertEquals(listOf("EarshotApp.kt"), constructionSites)
    }
}
