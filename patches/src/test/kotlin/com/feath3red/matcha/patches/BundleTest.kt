package com.feath3red.matcha.patches

import app.revanced.patcher.patch.PatchResult
import app.revanced.patcher.patch.loadPatches
import app.revanced.patcher.patcher
import com.android.tools.smali.dexlib2.Opcodes
import com.android.tools.smali.dexlib2.dexbacked.DexBackedDexFile
import com.android.tools.smali.dexlib2.iface.ClassDef
import com.android.tools.smali.dexlib2.iface.instruction.ReferenceInstruction
import com.android.tools.smali.dexlib2.iface.reference.MethodReference
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.util.zip.ZipFile

/** Loads the finished bundle and applies it to the fixture app, as ReVanced CLI would. */
class BundleTest {
    @get:Rule val folder = TemporaryFolder()

    private val hooksPackage = "Lcom/feath3red/matcha/hooks/"

    private fun classes(bytes: ByteArray): List<ClassDef> = DexBackedDexFile(Opcodes.getDefault(), bytes).classes.toList()

    private fun ClassDef.calls(): List<String> = methods.flatMap { method ->
        (method.implementation?.instructions ?: emptyList()).mapNotNull { instruction ->
            ((instruction as? ReferenceInstruction)?.reference as? MethodReference)?.let { "${it.definingClass}->${it.name}" }
        }
    }

    private val regionCalls = setOf(
        "Landroid/telephony/TelephonyManager;->getSimCountryIso", "Landroid/telephony/TelephonyManager;->getNetworkCountryIso",
        "Landroid/telephony/TelephonyManager;->getSimOperator", "Landroid/telephony/TelephonyManager;->getNetworkOperator",
        "Ljava/util/Locale;->getDefault",
    )

    @Test fun `bundle holds both dex files and can't replace TikTok's classes`() {
        ZipFile(System.getProperty("matcha.bundle")).use { zip ->
            fun read(name: String) = zip.getInputStream(zip.getEntry(name)).use { it.readBytes() }
            assertTrue(classes(read("classes.dex")).isNotEmpty())
            val hooks = classes(read("matcha/hooks.rve"))
            assertEquals(emptyList<String>(), hooks.map { it.type }.filterNot { it.startsWith(hooksPackage) })
            assertTrue(hooks.any { it.type == "${hooksPackage}RegionHooks;" })
        }
    }

    @Test fun `region patch applies to an app`() {
        val fixture = File(System.getProperty("matcha.fixture"))
        val original = ZipFile(fixture).use { zip ->
            zip.entries().asSequence().filter { it.name.endsWith(".dex") }
                .flatMap { entry -> classes(zip.getInputStream(entry).use { it.readBytes() }) }.toList()
        }
        // Guards against a fixture that has nothing to patch.
        val before = original.filter { "/fixture/" in it.type }.flatMap { it.calls() }
        assertEquals(regionCalls, before.filter { it in regionCalls }.toSet())

        val patches = loadPatches(File(System.getProperty("matcha.bundle"))) { file, error -> throw AssertionError("$file", error) }
        assertEquals(listOf("Region and language"), patches.map { it.name })
        val results = mutableListOf<PatchResult>()
        val result = patcher(fixture, folder.newFolder("work"), null, folder.newFolder("framework").path) { name, _ ->
            assertEquals("com.zhiliaoapp.musically", name)
            patches
        }(results::add)
        results.forEach { it.exception?.let { error -> throw error } }

        val patched = result.dexFiles.flatMap { dex -> classes(dex.stream.use { it.readBytes() }) }
        val app = patched.filterNot { it.type.startsWith(hooksPackage) }
        assertEquals(emptyList<String>(), app.flatMap { it.calls() }.filter { it in regionCalls })
        assertTrue("${hooksPackage}Matcha;->start" in app.first { it.type.endsWith("/BaseApp;") }.calls())
        assertTrue("${hooksPackage}Feed;->filter" in app.first { it.type.endsWith("/FeedItemList;") }.calls())
        assertTrue("${hooksPackage}Badges;->bind" in app.first { it.type.endsWith("/FixtureActivity;") }.calls())
        assertTrue("${hooksPackage}ReleaseBanner;->install" in app.first { it.type.endsWith("/BaseApp;") }.calls())
        val signals = app.first { it.type.endsWith("/SignalFixture;") }.calls()
        for (name in listOf("read", "typing", "online", "profile", "story")) {
            assertEquals(1, signals.count { it == "${hooksPackage}Privacy;->$name" })
        }
        assertTrue("${hooksPackage}Hold;->speed" in signals)
        val request = app.first { it.type == "Lokhttp3/Request\$Builder;" }.calls()
        assertEquals(1, request.count { it == "${hooksPackage}RegionHooks;->url" })
        assertEquals(2, request.count { it == "${hooksPackage}RegionHooks;->header" })
        assertNotNull(result.resources!!.resourcesApk)
    }
}
