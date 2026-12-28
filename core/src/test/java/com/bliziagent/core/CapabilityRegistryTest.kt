package com.bliziagent.core

import com.bliziagent.core.domain.Plan
import com.bliziagent.core.domain.RiskClass
import com.bliziagent.core.domain.Step
import com.bliziagent.core.registry.CapabilityRegistry
import com.bliziagent.core.registry.CapabilityStatus
import com.bliziagent.core.registry.Mechanism
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * These tests guard the two promises that matter most:
 * BLIZI never overstates a capability, and nothing risky runs without approval.
 */
class CapabilityRegistryTest {

    @Test
    fun `blocked capabilities are never reported as usable`() {
        val registry = CapabilityRegistry()
        val blocked = registry.all().filter { it.status == CapabilityStatus.BLOCKED }

        assertTrue("expected at least one honestly blocked capability", blocked.isNotEmpty())
        blocked.forEach { cap ->
            assertFalse("${cap.id} must not be usable", cap.status.isUsable)
            assertNotNull("${cap.id} must explain why it is blocked", cap.limitation)
        }
    }

    @Test
    fun `system cpu monitoring is declared blocked on this platform`() {
        val registry = CapabilityRegistry()
        val cap = registry.byId("system.cpu")

        assertNotNull(cap)
        assertEquals(CapabilityStatus.BLOCKED, cap!!.status)
        assertTrue(cap.limitation!!.contains("cannot"))
    }

    @Test
    fun `permission gated capability flips to untested once granted`() {
        val before = CapabilityRegistry().byId("screen.read")!!
        assertEquals(CapabilityStatus.PERMISSION_REQUIRED, before.status)

        val after = CapabilityRegistry(
            grantedPermissions = setOf("android.permission.BIND_ACCESSIBILITY_SERVICE")
        ).byId("screen.read")!!

        // Granted does not mean verified: it must still not claim to be AVAILABLE.
        assertEquals(CapabilityStatus.UNTESTED, after.status)
        assertFalse(after.status.isUsable)
    }

    @Test
    fun `cross app orchestration is marked experimental not available`() {
        val cap = CapabilityRegistry().byId("crossapp.drive")!!
        assertEquals(CapabilityStatus.EXPERIMENTAL, cap.status)
        assertFalse(cap.status.isUsable)
        assertNotNull(cap.limitation)
    }

    @Test
    fun `mechanism reliability orders intent above vision`() {
        assertTrue(Mechanism.INTENT.reliability > Mechanism.ACCESSIBILITY.reliability)
        assertTrue(Mechanism.ACCESSIBILITY.reliability > Mechanism.VISION.reliability)
    }
}

class RiskPolicyTest {

    @Test
    fun `only confirm class demands approval`() {
        assertFalse(RiskClass.SAFE.requiresApproval)
        assertTrue(RiskClass.CONFIRM.requiresApproval)
        assertFalse(RiskClass.BLOCKED.requiresApproval)
    }

    @Test
    fun `blocked actions are not permitted even with approval`() {
        assertFalse(RiskClass.BLOCKED.permitted)
        assertTrue(RiskClass.CONFIRM.permitted)
        assertTrue(RiskClass.SAFE.permitted)
    }
}

class PlanTest {

    @Test
    fun `plan within step budget is accepted`() {
        val plan = Plan(
            goal = "open whatsapp",
            steps = listOf(
                Step(0, "open app", "app.open", mapOf("package" to "com.whatsapp")),
                Step(1, "verify foreground", "app.verify", postCondition = "whatsapp in foreground")
            )
        )
        assertEquals(2, plan.steps.size)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `plan beyond step budget is rejected`() {
        Plan(
            goal = "too long",
            steps = (0..Plan.MAX_STEPS).map { Step(it, "s$it", "noop") }
        )
    }
}
