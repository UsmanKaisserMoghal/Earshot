package com.usmankaissermoghal.earshot.app

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * ManifestHardeningTest reads the manifest we wrote. This reads the one the framework sees, after
 * every library has merged its own entries in, because that is the manifest that ships. A library
 * can add a permission, a service or a receiver that nothing in our source mentions.
 */
@RunWith(AndroidJUnit4::class)
class MergedManifestTest {
    private val context: Context = ApplicationProvider.getApplicationContext()

    private fun packageInfo(flags: Int) = context.packageManager.getPackageInfo(context.packageName, flags)

    @Test
    fun `the merged manifest still has backup off and cleartext off - a library or a merge rule cannot quietly flip them`() {
        val flags = context.applicationInfo.flags
        assertEquals("allowBackup must stay false after merging", 0, flags and ApplicationInfo.FLAG_ALLOW_BACKUP)
        assertEquals("cleartext traffic must stay refused after merging", 0, flags and ApplicationInfo.FLAG_USES_CLEARTEXT_TRAFFIC)
    }

    @Test
    fun `the merged manifest requests no permission of its own - a dependency would otherwise widen what the user was asked to trust`() {
        val requested = packageInfo(PackageManager.GET_PERMISSIONS).requestedPermissions?.toSet().orEmpty()
        // androidx.core adds one signature permission named after the package, so that dynamically
        // registered receivers can be marked not-exported on older Android. It is ours alone and is
        // never shown to the user. Anything else is a real addition and must be decided.
        val allowed = setOf("${context.packageName}.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION")
        assertTrue("merged manifest requests: ${requested - allowed}", (requested - allowed).isEmpty())
    }

    @Test
    fun `the app declares no service, receiver or provider of its own yet - capture arrives in WP-C2 and must be added on purpose`() {
        val info = packageInfo(PackageManager.GET_SERVICES or PackageManager.GET_RECEIVERS or PackageManager.GET_PROVIDERS)
        val declared = listOfNotNull(
            info.services?.map { "service ${it.name}" },
            info.receivers?.map { "receiver ${it.name}" },
            info.providers?.map { "provider ${it.name}" },
        ).flatten()
        // Libraries add their own (startup, profile installer). Those are the libraries' and are
        // reviewed through the dependency policy; this guards the ones that are named after us.
        val ours = declared.filter { it.contains(context.packageName) }
        assertTrue("components declared by this app: $ours", ours.isEmpty())
    }
}
