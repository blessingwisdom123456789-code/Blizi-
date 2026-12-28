package com.bliziagent.core.registry

/**
 * Single source of truth for what BLIZI can and cannot do.
 *
 * Every entry here was decided against what this Android version actually
 * permits, not what would be convenient. Anything marked BLOCKED cannot be
 * unlocked by the user granting a permission - it is a platform boundary.
 *
 * Entries marked UNTESTED are implemented but have never been exercised on a
 * real device. They must not be presented as working.
 */
class CapabilityRegistry(
    private val grantedPermissions: Set<String> = emptySet()
) {

    private val base: List<Capability> = listOf(
        // ---- available now: no permission needed ----
        Capability(
            id = "app.open",
            title = "Open applications",
            description = "Launch an installed app or open a deep link.",
            status = CapabilityStatus.AVAILABLE,
            mechanism = Mechanism.INTENT
        ),
        Capability(
            id = "web.search",
            title = "Web search and research",
            description = "Search the internet, read pages and summarise with sources.",
            status = CapabilityStatus.UNTESTED,
            mechanism = Mechanism.INTENT,
            limitation = "Implemented, not yet verified against live sources."
        ),
        Capability(
            id = "ai.chat",
            title = "Conversation",
            description = "Talk to BLIZI using a cloud or local model.",
            status = CapabilityStatus.UNTESTED,
            mechanism = Mechanism.INTENT,
            limitation = "Provider layer is built; no live request has been confirmed yet."
        ),

        // ---- needs a user grant ----
        Capability(
            id = "screen.read",
            title = "Read the screen",
            description = "Read text and controls from the app currently in front.",
            status = CapabilityStatus.PERMISSION_REQUIRED,
            mechanism = Mechanism.ACCESSIBILITY,
            requiredPermission = "android.permission.BIND_ACCESSIBILITY_SERVICE",
            limitation = "Requires the Accessibility service to be switched on by hand in Settings."
        ),
        Capability(
            id = "screen.tap",
            title = "Tap, scroll and type",
            description = "Perform gestures in other apps.",
            status = CapabilityStatus.PERMISSION_REQUIRED,
            mechanism = Mechanism.ACCESSIBILITY,
            requiredPermission = "android.permission.BIND_ACCESSIBILITY_SERVICE",
            limitation = "Same Accessibility service; typing into another app is unreliable by design."
        ),
        Capability(
            id = "notifications.read",
            title = "Read notifications",
            description = "See incoming messages and alerts so BLIZI can act on them.",
            status = CapabilityStatus.PERMISSION_REQUIRED,
            mechanism = Mechanism.CONTENT_PROVIDER,
            requiredPermission = "android.permission.BIND_NOTIFICATION_LISTENER_SERVICE",
            limitation = "Requires Notification access to be granted in Settings."
        ),
        Capability(
            id = "screen.vision",
            title = "Understand screenshots",
            description = "Send a screen image to a vision model when the accessibility tree is empty.",
            status = CapabilityStatus.PERMISSION_REQUIRED,
            mechanism = Mechanism.VISION,
            limitation = "Android requires you to approve each screen-capture session; it cannot be pre-granted."
        ),
        Capability(
            id = "voice.input",
            title = "Voice input",
            description = "Hear you and turn speech into text.",
            status = CapabilityStatus.PERMISSION_REQUIRED,
            mechanism = Mechanism.INTENT,
            requiredPermission = "android.permission.RECORD_AUDIO",
            limitation = "Microphone permission is required."
        ),
        Capability(
            id = "voice.output",
            title = "Speak replies",
            description = "Read answers aloud with the system speech engine.",
            status = CapabilityStatus.UNTESTED,
            mechanism = Mechanism.INTENT
        ),

        // ---- risky by nature ----
        Capability(
            id = "message.send",
            title = "Send messages",
            description = "Send a message on your behalf.",
            status = CapabilityStatus.PERMISSION_REQUIRED,
            mechanism = Mechanism.ACCESSIBILITY,
            requiredPermission = "android.permission.SEND_SMS",
            limitation = "Always asks for approval first. Sending is never silent."
        ),

        // ---- experiment: driving other AI apps ----
        Capability(
            id = "crossapp.drive",
            title = "Use ChatGPT / Claude / Manus apps",
            description = "Open another AI app, submit a prompt and read its reply.",
            status = CapabilityStatus.EXPERIMENTAL,
            mechanism = Mechanism.ACCESSIBILITY,
            requiredPermission = "android.permission.BIND_ACCESSIBILITY_SERVICE",
            limitation = "Depends on those apps' current layouts. A routine app update can break it, " +
                "and each hop takes roughly 20-40 seconds."
        ),

        // ---- honest hard limits ----
        Capability(
            id = "system.cpu",
            title = "Monitor system CPU",
            description = "Report device-wide CPU usage.",
            status = CapabilityStatus.BLOCKED,
            mechanism = Mechanism.NONE,
            limitation = "Android hides /proc/stat from apps on this device, so system-wide CPU " +
                "cannot be measured. BLIZI reports only its own process usage."
        ),
        Capability(
            id = "secure.apps",
            title = "Automate protected apps",
            description = "Operate banking apps or anything showing a secure flag.",
            status = CapabilityStatus.BLOCKED,
            mechanism = Mechanism.NONE,
            limitation = "These apps blank their screenshots and refuse accessibility, by design."
        ),
        Capability(
            id = "key.inject",
            title = "Send raw key presses",
            description = "Type into apps at the OS input level.",
            status = CapabilityStatus.BLOCKED,
            mechanism = Mechanism.NONE,
            limitation = "Requires root. Not available on this device and will not be pursued."
        ),
        Capability(
            id = "other.data",
            title = "Read other apps' private data",
            description = "Open another app's internal storage.",
            status = CapabilityStatus.BLOCKED,
            mechanism = Mechanism.NONE,
            limitation = "Android sandboxing makes this impossible."
        )
    )

    /** Capabilities with live permission state applied. */
    fun all(): List<Capability> = base.map { cap ->
        val perm = cap.requiredPermission
        if (perm != null && perm in grantedPermissions && cap.status == CapabilityStatus.PERMISSION_REQUIRED) {
            cap.copy(
                status = CapabilityStatus.UNTESTED,
                limitation = (cap.limitation ?: "") + " Permission is now granted; behaviour still unverified."
            )
        } else cap
    }

    fun byId(id: String): Capability? = all().firstOrNull { it.id == id }

    /** What BLIZI may honestly claim to be able to do right now. */
    fun usable(): List<Capability> = all().filter { it.status.isUsable }

    fun limitations(): List<Capability> = all().filter { it.status.mustExplain }

    fun experimental(): List<Capability> = all().filter { it.status == CapabilityStatus.EXPERIMENTAL }
}
