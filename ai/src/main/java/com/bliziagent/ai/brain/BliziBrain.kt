package com.bliziagent.ai.brain

import com.bliziagent.ai.model.NvidiaModel
import com.bliziagent.ai.model.ToolSpec
import com.bliziagent.ai.model.PlannedAction
import com.bliziagent.ai.model.ModelPlan
import com.bliziagent.ai.personality.BliziPersonality
import com.bliziagent.data.memory.MemoryStore
import com.bliziagent.data.settings.SettingsRepository
import com.bliziagent.tools.PhoneControl
import com.bliziagent.tools.ToolRegistry
import com.bliziagent.tools.Verifier
import com.bliziagent.voice.AndroidTtsFallback
import com.bliziagent.voice.FishAudioTts
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers

data class TaskResult(
    val success: Boolean,
    val message: String,
    val evidence: String? = null
)

class BliziBrain(
    private val personality: BliziPersonality,
    private val model: NvidiaModel,
    private val tts: FishAudioTts,
    private val fallbackTts: AndroidTtsFallback,
    private val toolRegistry: ToolRegistry,
    private val phoneControl: PhoneControl,
    private val verifier: Verifier,
    private val memoryStore: MemoryStore,
    private val settings: SettingsRepository,
    private val scope: CoroutineScope
) {
    private const val MAX_STEPS_PER_TASK = 8
    private const val MAX_REPEAT_ACTIONS = 3

    suspend fun handleRequest(userText: String): String {
        val relevantMemory = memoryStore.search(userText, limit = 5)
        val memoryContext = if (relevantMemory.isNotEmpty()) {
            relevantMemory.joinToString("\n- ") { "Memory: ${it.text}" }
        } else ""

        val systemPrompt = personality.systemPrompt(memoryContext)

        val result = agentLoop(
            goal = userText,
            systemPrompt = systemPrompt,
            step = 0,
            previousActions = mutableListOf()
        )

        memoryStore.saveIfNew(userText, result.message)

        return result.message
    }

    private suspend fun agentLoop(
        goal: String,
        systemPrompt: String,
        step: Int,
        previousActions: MutableList<String>
    ): TaskResult {
        if (step >= MAX_STEPS_PER_TASK) {
            return TaskResult(
                success = false,
                message = "I've reached my step limit for this task, boss. Let's pause and you can tell me what to try next."
            )
        }

        val screen = phoneControl.readScreen()
        val screenSummary = screen?.description ?: "Unable to read the screen right now."

        val plan = model.planNextAction(
            systemPrompt = systemPrompt,
            goal = goal,
            screenSummary = screenSummary,
            previousActions = previousActions,
            availableTools = toolRegistry.toolSpecs()
        )

        if (plan.action.isNullOrBlank()) {
            return TaskResult(
                success = false,
                message = "I didn't get a clear instruction from my thinking side. Want to try again?"
            )
        }

        val actionKey = "${plan.action.tool}:${plan.action.arguments}"
        val repeatCount = previousActions.count { it == actionKey } + 1

        if (repeatCount >= MAX_REPEAT_ACTIONS) {
            return TaskResult(
                success = false,
                message = "I tried the same action $MAX_REPEAT_ACTIONS times and nothing changed. I'm stopping so I don't go in circles. Here's what I see: ${screenSummary.take(200)}"
            )
        }

        val toolResult = toolRegistry.execute(plan.action, phoneControl)

        val verification = verifier.verify(
            expectedChange = plan.expectedChange,
            beforeScreen = screen,
            afterScreen = phoneControl.readScreen()
        )

        previousActions.add(actionKey)

        when {
            toolResult.status == "SUCCESS" && verification.changed => {
                if (plan.isLikelyComplete) {
                    return TaskResult(
                        success = true,
                        message = personality.completionLine(),
                        evidence = toolResult.evidence
                    )
                }
                return agentLoop(
                    goal = goal,
                    systemPrompt = systemPrompt,
                    step = step + 1,
                    previousActions = previousActions
                )
            }
            toolResult.status == "SUCCESS" && !verification.changed => {
                return agentLoop(
                    goal = goal,
                    systemPrompt = systemPrompt,
                    step = step + 1,
                    previousActions = previousActions
                )
            }
            else => {
                if (repeatCount >= MAX_REPEAT_ACTIONS) {
                    return TaskResult(
                        success = false,
                        message = "I couldn't complete that, boss. ${toolResult.error ?: "The screen didn't change after my action."}"
                    )
                }
                return agentLoop(
                    goal = goal,
                    systemPrompt = systemPrompt,
                    step = step + 1,
                    previousActions = previousActions
                )
            }
        }
    }
}
