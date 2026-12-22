package com.feath3red.matcha.patches

import app.revanced.patcher.extensions.addInstructions
import app.revanced.patcher.patch.BytecodePatchContext
import app.revanced.patcher.patch.PatchException
import app.revanced.patcher.patch.bytecodePatch
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.builder.instruction.BuilderInstruction35c
import com.android.tools.smali.dexlib2.builder.instruction.BuilderInstruction3rc
import com.android.tools.smali.dexlib2.iface.Method
import com.android.tools.smali.dexlib2.iface.instruction.Instruction
import com.android.tools.smali.dexlib2.iface.instruction.ReferenceInstruction
import com.android.tools.smali.dexlib2.iface.instruction.formats.Instruction35c
import com.android.tools.smali.dexlib2.iface.instruction.formats.Instruction3rc
import com.android.tools.smali.dexlib2.iface.reference.MethodReference
import com.android.tools.smali.dexlib2.immutable.reference.ImmutableMethodReference
import com.android.tools.smali.dexlib2.iface.instruction.OneRegisterInstruction
import java.util.logging.Logger

private const val REGION = "${HOOKS}RegionHooks;"
private const val SIM = "Landroid/telephony/SubscriptionInfo;"
private const val PHONE = "Landroid/telephony/TelephonyManager;"
private const val LOCALE = "Ljava/util/Locale;"
private const val CATEGORY = "Ljava/util/Locale\$Category;"
private const val TEXT = "Ljava/lang/String;"

private fun hook(name: String, parameters: List<String>, result: String) =
    ImmutableMethodReference(REGION, name, parameters, result)

private fun phoneHook(name: String, vararg parameters: String) =
    "$PHONE->$name(${parameters.joinToString("")})$TEXT" to hook(name, listOf(PHONE, *parameters), TEXT)

/** Android calls and what runs instead. Android's names can't be obfuscated, so these don't depend on TikTok's version. */
private val replacements = mapOf(
    "$SIM->getCountryIso()$TEXT" to hook("getCountryIso", listOf(SIM), TEXT),
    phoneHook("getSimCountryIso"),
    phoneHook("getNetworkCountryIso"),
    phoneHook("getNetworkCountryIso", "I"),
    phoneHook("getSimOperator"),
    phoneHook("getNetworkOperator"),
    "$LOCALE->getDefault()$LOCALE" to hook("getDefault", emptyList(), LOCALE),
    "$LOCALE->getDefault($CATEGORY)$LOCALE" to hook("getDefault", listOf(CATEGORY), LOCALE),
)

private fun Instruction.replacement(caller: Method): MethodReference? {
    val method = (this as? ReferenceInstruction)?.reference as? MethodReference ?: return null
    if (method.definingClass == "Landroid/widget/TextView;" &&
        (opcode == Opcode.INVOKE_VIRTUAL || opcode == Opcode.INVOKE_VIRTUAL_RANGE) &&
        method.name == "setText" && method.parameterTypes.map { it.toString() } == listOf("Ljava/lang/CharSequence;")) {
        return ImmutableMethodReference("${HOOKS}Badges;", "bind", listOf(method.definingClass, "Ljava/lang/CharSequence;"), "V")
    }
    if (method.definingClass == "Landroid/widget/SeekBar;" &&
        (opcode == Opcode.INVOKE_VIRTUAL || opcode == Opcode.INVOKE_VIRTUAL_RANGE) &&
        method.name == "setProgress" && method.parameterTypes.map { it.toString() } == listOf("I")) {
        return ImmutableMethodReference("${HOOKS}Player;", "progress", listOf(method.definingClass, "I"), "V")
    }
    if (method.definingClass == "Landroid/media/PlaybackParams;" && method.name == "setSpeed" &&
        method.parameterTypes.singleOrNull()?.toString() == "F" &&
        (opcode == Opcode.INVOKE_VIRTUAL || opcode == Opcode.INVOKE_VIRTUAL_RANGE) &&
        listOf("longpress", "longclick", "holdspeed").any { it in (caller.definingClass + caller.name).lowercase() }) {
        return ImmutableMethodReference("${HOOKS}Hold;", "speed", listOf(method.definingClass, "F"), method.definingClass)
    }
    // Skips the string work for every unrelated call.
    if (method.definingClass != PHONE && method.definingClass != SIM && method.definingClass != LOCALE) return null
    return replacements["${method.definingClass}->${method.name}(${method.parameterTypes.joinToString("")})${method.returnType}"]
}

private fun Method.hasMatchaCalls() = implementation?.instructions?.any { it.replacement(this) != null } == true

/** Swaps every matching call for a static one with the same registers. Returns how many were swapped. */
private fun BytecodePatchContext.replaceCalls(): Int {
    var count = 0
    classDefs.filter { type -> !type.type.startsWith(HOOKS) && type.methods.any { it.hasMatchaCalls() } }.forEach { type ->
        classDefs.getOrReplaceMutable(type).methods.filter { it.hasMatchaCalls() }.forEach { method ->
            val code = method.implementation!!
            code.instructions.toList().forEachIndexed { index, call ->
                val target = call.replacement(method) ?: return@forEachIndexed
                val swapped = when (call) {
                    is Instruction35c -> BuilderInstruction35c(
                        Opcode.INVOKE_STATIC, call.registerCount,
                        call.registerC, call.registerD, call.registerE, call.registerF, call.registerG, target,
                    )
                    is Instruction3rc ->
                        BuilderInstruction3rc(Opcode.INVOKE_STATIC_RANGE, call.startRegister, call.registerCount, target)
                    else -> return@forEachIndexed
                }
                code.replaceInstruction(index, swapped)
                count++
            }
        }
    }
    return count
}

/** Changes region parameters in requests built with OkHttp. Returns false if OkHttp is missing or renamed. */
private fun BytecodePatchContext.hookRequests(): Boolean {
    val builder = classDefs["Lokhttp3/Request\$Builder;"] ?: return false
    fun Method.takes(vararg types: String) = parameterTypes.map { it.toString() } == types.toList()
    val methods = classDefs.getOrReplaceMutable(builder).methods
    val url = methods.firstOrNull { it.name == "url" && it.takes(TEXT) } ?: return false
    url.addInstructions(
        0,
        """
            invoke-static/range { p1 .. p1 }, $REGION->url($TEXT)$TEXT
            move-result-object p1
        """,
    )
    methods.filter { (it.name == "header" || it.name == "addHeader") && it.takes(TEXT, TEXT) }.forEach {
        it.addInstructions(
            0,
            """
                invoke-static/range { p1 .. p2 }, $REGION->header($TEXT$TEXT)$TEXT
                move-result-object p2
            """,
        )
    }
    return true
}

@Suppress("unused")
val regionLocalePatch = bytecodePatch(
    name = "Region and language",
    description = "MaTcha SIM region, display badges and compatible feed filters.",
) {
    compatibleWith("com.zhiliaoapp.musically", "com.ss.android.ugc.trill")
    dependsOn(settingsPatch)
    apply {
        val log = Logger.getLogger("MaTcha")
        val calls = replaceCalls()
        if (calls == 0) throw PatchException("No compatible framework calls")
        log.info("Replaced $calls framework calls")
        if (!hookRequests()) log.warning("OkHttp wasn't found, so request addresses aren't rewritten")
    }
}

internal fun BytecodePatchContext.filterRecommendations(): Int {
    val model = classDefs["Lcom/ss/android/ugc/aweme/feed/model/FeedItemList;"] ?: return 0
    val getter = classDefs.getOrReplaceMutable(model).methods.firstOrNull {
        it.name == "getItems" && it.parameterTypes.isEmpty() && it.returnType == "Ljava/util/List;"
    } ?: return 0
    val instructions = getter.implementation?.instructions?.toList() ?: return 0
    val returns = instructions.indices.filter { instructions[it].opcode == Opcode.RETURN_OBJECT }
    for (index in returns.reversed()) {
        val r = (instructions[index] as OneRegisterInstruction).registerA
        getter.addInstructions(index, """
            invoke-static/range { v$r .. v$r }, ${HOOKS}Feed;->filter(Ljava/util/List;)Ljava/util/List;
            move-result-object v$r
        """)
    }
    return returns.size
}

private val guards = mapOf(
    "sendTypingIndicator" to "typing", "sendTypingStatus" to "typing",
    "sendReadReceipt" to "read", "sendReadAck" to "read",
    "reportStoryView" to "story", "sendStoryView" to "story",
    "reportProfileView" to "profile", "sendProfileView" to "profile",
    "reportOnlineStatus" to "online", "sendOnlineStatus" to "online",
)

private fun Method.signalGuard(): String? {
    val guard = guards[name] ?: return null
    val code = implementation ?: return null
    if (returnType != "V" || code.instructions.none()) return null
    val parameters = parameterTypes.sumOf { if (it.toString() in listOf("J","D")) 2L else 1L }
    // v0 must be a local, never the receiver or a parameter.
    if (code.registerCount <= parameters + (if (accessFlags and 8 == 0) 1 else 0)) return null
    return guard
}

internal fun BytecodePatchContext.guardSignals(): Set<String> {
    val installed = mutableSetOf<String>()
    classDefs.filter { type ->
        (type.type.startsWith("Lcom/ss/android/ugc/aweme/") || type.type.startsWith("Lcom/bytedance/im/")) &&
            type.methods.any { it.signalGuard() != null }
    }.forEach { type ->
        classDefs.getOrReplaceMutable(type).methods.forEach signal@{ method ->
            val guard = method.signalGuard() ?: return@signal
            method.addInstructions(0, """
                invoke-static {}, ${HOOKS}Privacy;->$guard()Z
                move-result v0
                if-eqz v0, :continue_matcha
                return-void
                :continue_matcha
                nop
            """)
            installed += guard
        }
    }
    return installed
}
