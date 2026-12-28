package com.bliziagent.tools

import com.bliziagent.ai.model.PlannedAction

data class VerificationResult(
    val changed: Boolean,
    val evidence: String?
)

class Verifier(
    private val phoneControl: PhoneControl,
    private val toolRegistry: ToolRegistry
) {
    fun verify(
        expectedChange: String?,
        beforeScreen: ScreenReading?,
        afterScreen: ScreenReading?
    ): VerificationResult {
        if (beforeScreen == null || afterScreen == null) {
            return VerificationResult(changed = false, evidence = "Unable to read screen before/after")
        }

        val changed = beforeScreen.packageName != afterScreen.packageName ||
            beforeScreen.text != afterScreen.text

        return VerificationResult(
            changed = changed,
            evidence = if (changed) "Screen changed after action" else "Screen unchanged after action"
        )
    }

    fun requiresEvidence(action: PlannedAction): Boolean {
        return action.tool == "done" || action.isLikelyComplete
    }
}
