package com.bliziagent.core.registry

/**
 * Honest capability status. The product rule is that a capability must never be
 * reported as working unless it has actually been verified on this device.
 *
 * PLANNED       - designed, not built yet.
 * UNTESTED      - implemented in code, never exercised.
 * EXPERIMENTAL  - works sometimes; expected to break (e.g. driving another app).
 * AVAILABLE     - implemented and verified working.
 * PERMISSION_REQUIRED - implemented, blocked only by a missing user grant.
 * UNAVAILABLE   - this Android build/device cannot support it.
 * BLOCKED       - the platform or policy forbids it; no override exists.
 * FAILED        - was working, currently broken; a repair is suggested.
 */
enum class CapabilityStatus {
    PLANNED,
    UNTESTED,
    EXPERIMENTAL,
    AVAILABLE,
    PERMISSION_REQUIRED,
    UNAVAILABLE,
    BLOCKED,
    FAILED;

    /** Only AVAILABLE may be presented to the user as something BLIZI can do. */
    val isUsable: Boolean get() = this == AVAILABLE

    /** Statuses where BLIZI must explain a limitation instead of attempting the action. */
    val mustExplain: Boolean
        get() = this in setOf(UNAVAILABLE, BLOCKED, PERMISSION_REQUIRED, FAILED, PLANNED, UNTESTED)
}

/**
 * How a capability is carried out, ordered from most to least reliable.
 * The executor must always try the earliest available mechanism first.
 */
enum class Mechanism {
    INTENT,
    CONTENT_PROVIDER,
    ACCESSIBILITY,
    VISION,
    NONE;

    val reliability: Int get() = when (this) {
        INTENT -> 5
        CONTENT_PROVIDER -> 4
        ACCESSIBILITY -> 3
        VISION -> 2
        NONE -> 0
    }
}

data class Capability(
    val id: String,
    val title: String,
    val description: String,
    val status: CapabilityStatus,
    val mechanism: Mechanism = Mechanism.NONE,
    /** Android permission that must be granted, if any. */
    val requiredPermission: String? = null,
    /** Why it is unavailable or blocked, phrased for the user. */
    val limitation: String? = null
)
