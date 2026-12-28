package com.bliziagent.core.domain

/** A single executable step in a plan. */
data class Step(
    val id: Int,
    val description: String,
    val actionName: String,
    val arguments: Map<String, String> = emptyMap(),
    val risk: RiskClass = RiskClass.SAFE,
    /** Human-readable condition that must hold after execution for the step to count as done. */
    val postCondition: String? = null,
    val dependsOn: List<Int> = emptyList()
)

enum class TaskState {
    IDLE,
    UNDERSTANDING,
    PLANNING,
    EXECUTING,
    VERIFYING,
    RECOVERING,
    AWAITING_APPROVAL,
    DONE,
    FAILED,
    ABORTED
}

/** Outcome of verifying one step. */
sealed interface StepResult {
    data class Success(val evidence: String) : StepResult
    data class Failure(val reason: String, val retryable: Boolean) : StepResult
    data class NeedsApproval(val reason: String) : StepResult
    data class Blocked(val reason: String) : StepResult
}

/** A plan is data, never code, so it can be logged, replayed, simulated and rolled back. */
data class Plan(
    val goal: String,
    val steps: List<Step>,
    val maxSteps: Int = MAX_STEPS
) {
    init {
        require(steps.size <= maxSteps) { "plan_exceeds_max_steps" }
    }
    companion object {
        const val MAX_STEPS = 12
        const val MAX_RETRIES_PER_STEP = 3
    }
}
