package cc.ktsystems.compatibility.azar

import app.morphe.patcher.methodCall
import app.morphe.patcher.util.registersUsed
import app.morphe.patcher.Fingerprint
import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.patch.*
import app.morphe.patcher.util.smali.ExternalLabel
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.iface.instruction.ReferenceInstruction
import com.android.tools.smali.dexlib2.iface.reference.FieldReference
import com.android.tools.smali.dexlib2.iface.reference.MethodReference
import com.android.tools.smali.dexlib2.iface.reference.StringReference

private object MainActivityCreateFingerprint : Fingerprint(
    definingClass = "Lcom/azarlive/android/presentation/main/MainActivity;",
    name = "onCreate", parameters = listOf("Landroid/os/Bundle;"), returnType = "V"
)
private object AccountSettingsCreateFingerprint : Fingerprint(
    definingClass = "Lcom/azarlive/android/presentation/more/accountsettings/AccountSettingsActivity;",
    name = "onCreate", parameters = listOf("Landroid/os/Bundle;"), returnType = "V"
)
private object ReceivedProfileFingerprint : Fingerprint(
    returnType = "V", strings = listOf("matching__receive_profile")
)
private object MatchStateSetterFingerprint : Fingerprint(
    returnType = "V", strings = listOf("setState: %s")
)
private object MatchStopStatesFingerprint : Fingerprint(
    name = "<clinit>", strings = listOf("STOP_BY_SKIP", "STOP_BY_BUTTON")
)
private object OrdinaryMatchWrapperFingerprint : Fingerprint(
    returnType = "Lcom/azarlive/api/dto/SignalingInfo;", parameters = emptyList(),
    filters = listOf(methodCall(
        definingClass = "Lcom/azarlive/api/dto/MatchResponse;", name = "getSignalingInfo",
        parameters = emptyList(), returnType = "Lcom/azarlive/api/dto/SignalingInfo;"
    ))
)
private object MatchInfoModelFingerprint : Fingerprint(
    name = "toString", strings = listOf("MatchInfo{matchId='")
)

@Suppress("unused")
val experimentalClientGenderFilterPatch = patch(
    name = "Experimental client-side female filter",
    description = "Reject male profiles before local video startup using the normal skip path. " +
        "No artificial skip count or time limit. Stops on unknown/hidden metadata. " +
        "Force-stop to reset a metadata stop. Does not unlock server-side premium matching.",
    default = false
) {
    compatibleWith(Compatibility(
        name = "Azar", packageName = "com.azarlive.android", apkFileType = ApkFileType.XAPK,
        appIconColor = 0x00D285,
        targets = listOf(AppTarget(version = "7.16.0", minSdk = 32,
            versionCodes = mapOf(SupportedAbi.ARM64_V8A to 3050), isExperimental = true))
    ))
    extendWith("extensions/extension.mpe")
    execute {
        // Manifest component names and Android lifecycle method names are stable, not R8 names.
        MainActivityCreateFingerprint.method.addInstructions(0, """
            invoke-static/range {p0 .. p0}, Lcc/ktsystems/compatibility/azar/ClientFilterSettings;->initialize(Landroid/content/Context;)V
        """)
        val settingsCreate = AccountSettingsCreateFingerprint.method
        // The original method reuses its p0 register later. Hook immediately after super,
        // before that alias is overwritten; install() posts UI work until content is ready.
        val lifecycleCall = settingsCreate.implementation!!.instructions.first()
        check(lifecycleCall.opcode == Opcode.INVOKE_SUPER)
        check(((lifecycleCall as ReferenceInstruction).reference as MethodReference).name == "onCreate")
        settingsCreate.addInstructions(1, """
            invoke-static/range {p0 .. p0}, Lcc/ktsystems/compatibility/azar/ClientFilterSettings;->install(Landroid/app/Activity;)V
        """)
        val entry = ReceivedProfileFingerprint.method
        val stateSetter = MatchStateSetterFingerprint.method
        val stateType = stateSetter.parameterTypes.single()
        check(entry.definingClass == stateSetter.definingClass)
        val stop = ReceivedProfileFingerprint.classDef.methods.single { candidate ->
            candidate.returnType == "V" && candidate.parameterTypes == listOf(stateType) &&
                candidate.implementation?.instructions?.any {
                    val ref = (it as? ReferenceInstruction)?.reference as? MethodReference
                    ref?.toString() == stateSetter.toString()
                } == true
        }
        val stateInstructions = MatchStopStatesFingerprint.method.implementation!!.instructions.toList()
        fun stateField(label: String): FieldReference {
            val index = stateInstructions.indexOfFirst {
                ((it as? ReferenceInstruction)?.reference as? StringReference)?.string == label
            }
            check(index >= 0)
            return stateInstructions.drop(index + 1).first {
                it.opcode == Opcode.SPUT_OBJECT
            }.let { (it as ReferenceInstruction).reference as FieldReference }.also {
                check(it.type == stateType)
            }
        }
        val skipState = stateField("STOP_BY_SKIP")
        val stopState = stateField("STOP_BY_BUTTON")
        val model = MatchInfoModelFingerprint.method
        check(entry.parameterTypes[0] == model.definingClass)
        val modelFields = model.implementation!!.instructions.mapNotNull {
            ((it as? ReferenceInstruction)?.reference as? FieldReference)?.takeIf { field ->
                field.definingClass == model.definingClass
            }
        }
        val profile = modelFields.first { it.type == "Lcom/azarlive/api/event/broker/PeerProfile;" }
        val matchId = modelFields.first { it.type == "Ljava/lang/String;" }
        val instructions = entry.implementation!!.instructions
        // The initial block saves MatchInfo in the current session. Preserve that operation;
        // the existing stop/cancel path needs it. Abort on a changed layout.
        val insert = instructions.indexOfFirst { instruction ->
            val ref = (instruction as? ReferenceInstruction)?.reference as? MethodReference
            ref?.returnType == "V" && ref.parameterTypes == listOf("Ljava/lang/Object;") &&
                instruction.opcode == Opcode.INVOKE_VIRTUAL
        } + 1
        check(insert == 8 && instructions.size > insert)
        // These scratch registers are dead at this boundary and overwritten by the original
        // next block; verify the boundary instead of guessing registers in a new release.
        check(instructions[0].opcode == Opcode.MOVE_OBJECT_FROM16)
        check(instructions[1].opcode == Opcode.MOVE_OBJECT_FROM16)
        check(instructions[2].opcode == Opcode.MOVE_OBJECT_FROM16)
        check(instructions[insert].opcode == Opcode.IGET_OBJECT)
        check(instructions[0].registersUsed.toList() == listOf(0, 25))
        check(instructions[1].registersUsed.toList() == listOf(1, 26))
        check(instructions[2].registersUsed.toList() == listOf(4, 27))
        check(instructions[insert].registersUsed.toList() == listOf(2, 4))
        val kindField = (instructions[insert] as ReferenceInstruction).reference as FieldReference
        val ordinaryKind = OrdinaryMatchWrapperFingerprint.method.definingClass
        entry.addInstructions(insert, """
            iget-object v2, v4, $kindField
            instance-of v2, v2, $ordinaryKind
            if-eqz v2, :filter_continue
            iget-object v2, v1, $profile
            if-eqz v2, :filter_stop
            invoke-virtual {v2}, Lcom/azarlive/api/event/broker/PeerProfile;->getGender()Ljava/lang/String;
            move-result-object v3
            invoke-virtual {v2}, Lcom/azarlive/api/event/broker/PeerProfile;->getHideGender()Ljava/lang/Boolean;
            move-result-object v5
            iget-object v6, v1, $matchId
            invoke-static {v3, v5, v6}, Lcc/ktsystems/compatibility/azar/ClientGenderFilter;->decide(Ljava/lang/String;Ljava/lang/Boolean;Ljava/lang/String;)I
            move-result v2
            if-eqz v2, :filter_continue
            const/4 v3, 0x1
            if-eq v2, v3, :filter_skip
            const/4 v3, 0x3
            if-eq v2, v3, :filter_consumed
            :filter_stop
            sget-object v3, $stopState
            invoke-virtual {v0, v3}, $stop
            return-void
            :filter_skip
            sget-object v3, $skipState
            invoke-virtual {v0, v3}, $stop
            :filter_consumed
            return-void
        """, ExternalLabel("filter_continue", instructions[insert]))
    }
}
