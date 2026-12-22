package com.feath3red.matcha.patches

import app.revanced.patcher.extensions.addInstructions
import app.revanced.patcher.patch.PatchException
import app.revanced.patcher.patch.bytecodePatch
import app.revanced.patcher.patch.resourcePatch
import com.android.tools.smali.dexlib2.iface.ClassDef
import org.w3c.dom.Element

internal const val HOOKS = "Lcom/feath3red/matcha/hooks/"
private const val AUTHORITY = "com.feath3red.matcha.config"

private var applicationClass = ""

/** Finds TikTok's startup class and lets TikTok see MaTcha, which Android 11 and newer hide by default. */
private val manifestPatch = resourcePatch {
    apply {
        document("AndroidManifest.xml").use { document ->
            val manifest = document.documentElement
            val application = document.getElementsByTagName("application").item(0) as Element
            val name = application.getAttribute("android:name").ifEmpty { throw PatchException("The app has no startup class") }
            applicationClass = when {
                name.startsWith(".") -> manifest.getAttribute("package") + name
                '.' in name -> name
                else -> manifest.getAttribute("package") + "." + name
            }
            val queries = document.getElementsByTagName("queries").item(0)
                ?: manifest.insertBefore(document.createElement("queries"), application)
            queries.appendChild(document.createElement("provider").apply { setAttribute("android:authorities", AUTHORITY) })
        }
    }
}

/** Adds the hooks and loads the settings before TikTok's own startup code runs. */
internal val settingsPatch = bytecodePatch {
    dependsOn(manifestPatch)
    extendWith("matcha/hooks.rve")
    apply {
        val capabilities = guardSignals().toMutableSet()
        if (filterRecommendations() > 0) capabilities.add("feed")
        java.util.logging.Logger.getLogger("MaTcha").info("Matched optional hooks: $capabilities")
        val report = capabilities.joinToString("\n") { "invoke-static {}, ${HOOKS}Privacy;->has$it()V" }
        val start = classDefs["L${applicationClass.replace('.', '/')};"]
        val owner = generateSequence<ClassDef>(start) { type -> type.superclass?.let { classDefs[it] } }
            .firstOrNull { type -> type.methods.any { it.name == "attachBaseContext" } }
            ?: throw PatchException("$applicationClass has no attachBaseContext")
        classDefs.getOrReplaceMutable(owner).methods.first { it.name == "attachBaseContext" }.addInstructions(
            0,
            """
                $report
                invoke-static/range { p1 .. p1 }, ${HOOKS}Matcha;->start(Landroid/content/Context;)V
                invoke-static/range { p0 .. p0 }, ${HOOKS}ReleaseBanner;->install(Landroid/app/Application;)V
            """,
        )
    }
}
