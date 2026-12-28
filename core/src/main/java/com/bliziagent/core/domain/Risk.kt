package com.bliziagent.core.domain

/**
 * Balanced-autonomy policy, expressed in code rather than prose.
 *
 * SAFE    - routine, reversible, low impact. BLIZI acts without asking.
 * CONFIRM - consequential or hard to undo. Requires an explicit user approval
 *           card every single time. Approval never carries over between actions.
 * BLOCKED - outside what Android permits or what BLIZI is allowed to do at all.
 *           There is no override, because user consent cannot exceed the
 *           platform's own security boundaries.
 */
enum class RiskClass {
    SAFE,
    CONFIRM,
    BLOCKED;

    val requiresApproval: Boolean get() = this == RiskClass.CONFIRM
    val permitted: Boolean get() = this != RiskClass.BLOCKED
}
