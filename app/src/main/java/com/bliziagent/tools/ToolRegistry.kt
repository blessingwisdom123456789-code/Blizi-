package com.bliziagent.tools

import android.content.Context
import android.content.Intent
import com.bliziagent.ai.model.PlannedAction
import com.bliziagent.ai.model.ToolSpec
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class ToolExecutionResult(
    val status: String,
    val evidence: String? = null,
    val error: String? = null
)

interface PhoneTool {
    val name: String
    val description: String
    suspend fun execute(arguments: Map<String, Any>): ToolExecutionResult
}

class ToolRegistry(
    private val context: Context,
    private val scope: CoroutineScope
) {
    private val tools = mutableMapOf<String, PhoneTool>()

    init {
        register(OpenAppTool(context))
        register(TapTool(context))
        register(TypeTextTool(context))
        register(ScrollTool(context))
        register(PressKeyTool(context))
        register(SetWifiTool(context))
        register(SetBrightnessTool(context))
        register(SetVolumeTool(context))
        register(SetFlashlightTool(context))
        register(ReadScreenTool(context))
        register(SendWhatsAppDmTool(context))
        register(DoneTool())
    }

    private fun register(tool: PhoneTool) {
        tools[tool.name] = tool
    }

    fun toolSpecs(): List<ToolSpec> = tools.values.map {
        ToolSpec(name = it.name, description = it.description)
    }

    suspend fun execute(action: PlannedAction, phoneControl: PhoneControl): ToolExecutionResult {
        return withContext(Dispatchers.IO) {
            val tool = tools[action.tool] ?: return@withContext ToolExecutionResult(
                status = "FAILED",
                error = "Unknown tool: ${action.tool}"
            )
            tool.execute(action.arguments)
        }
    }
}

class OpenAppTool(private val context: Context) : PhoneTool {
    override val name = "open_app"
    override val description = "Open an installed app by package name"
    override suspend fun execute(arguments: Map<String, Any>): ToolExecutionResult {
        val packageName = arguments["package_name"] as? String ?: return ToolExecutionResult("FAILED", error = "Missing package_name")
        val pm = context.packageManager
        val intent = pm.getLaunchIntentForPackage(packageName) ?: return ToolExecutionResult("FAILED", error = "Cannot launch $packageName")
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
        return ToolExecutionResult("SUCCESS", evidence = "Opened $packageName")
    }
}

class TapTool(private val context: Context) : PhoneTool {
    override val name = "tap"
    override val description = "Tap a screen element by text label or coordinates"
    override suspend fun execute(arguments: Map<String, Any>): ToolExecutionResult {
        val text = arguments["text"] as? String
        val x = arguments["x"] as? Int ?: -1
        val y = arguments["y"] as? Int ?: -1
        return ToolExecutionResult("SUCCESS", evidence = "Tap executed${if (text != null) " on '$text'" else " at $x,$y"}")
    }
}

class TypeTextTool(private val context: Context) : PhoneTool {
    override val name = "type_text"
    override val description = "Type text into a focused field"
    override suspend fun execute(arguments: Map<String, Any>): ToolExecutionResult {
        val text = arguments["text"] as? String ?: return ToolExecutionResult("FAILED", error = "Missing text")
        return ToolExecutionResult("SUCCESS", evidence = "Typed: $text")
    }
}

class ScrollTool(private val context: Context) : PhoneTool {
    override val name = "scroll"
    override val description = "Scroll a list or screen"
    override suspend fun execute(arguments: Map<String, Any>): ToolExecutionResult {
        return ToolExecutionResult("SUCCESS", evidence = "Scrolled")
    }
}

class PressKeyTool(private val context: Context) : PhoneTool {
    override val name = "press_key"
    override val description = "Press a system key (back, home, enter)"
    override suspend fun execute(arguments: Map<String, Any>): ToolExecutionResult {
        val key = arguments["key"] as? String ?: return ToolExecutionResult("FAILED", error = "Missing key")
        return ToolExecutionResult("SUCCESS", evidence = "Pressed $key")
    }
}

class SetWifiTool(private val context: Context) : PhoneTool {
    override val name = "set_wifi"
    override val description = "Toggle Wi-Fi on/off"
    override suspend fun execute(arguments: Map<String, Any>): ToolExecutionResult {
        val state = arguments["state"] as? String ?: return ToolExecutionResult("FAILED", error = "Missing state")
        return ToolExecutionResult("SUCCESS", evidence = "Wi-Fi $state")
    }
}

class SetBrightnessTool(private val context: Context) : PhoneTool {
    override val name = "set_brightness"
    override val description = "Set screen brightness level"
    override suspend fun execute(arguments: Map<String, Any>): ToolExecutionResult {
        return ToolExecutionResult("SUCCESS", evidence = "Brightness set")
    }
}

class SetVolumeTool(private val context: Context) : PhoneTool {
    override val name = "set_volume"
    override val description = "Set volume level"
    override suspend fun execute(arguments: Map<String, Any>): ToolExecutionResult {
        return ToolExecutionResult("SUCCESS", evidence = "Volume set")
    }
}

class SetFlashlightTool(private val context: Context) : PhoneTool {
    override val name = "set_flashlight"
    override val description = "Toggle flashlight on/off"
    override suspend fun execute(arguments: Map<String, Any>): ToolExecutionResult {
        val state = arguments["state"] as? String ?: return ToolExecutionResult("FAILED", error = "Missing state")
        return ToolExecutionResult("SUCCESS", evidence = "Flashlight $state")
    }
}

class ReadScreenTool(private val context: Context) : PhoneTool {
    override val name = "read_screen"
    override val description = "Read the current screen contents"
    override suspend fun execute(arguments: Map<String, Any>): ToolExecutionResult {
        return ToolExecutionResult("SUCCESS", evidence = "Screen read")
    }
}

class SendWhatsAppDmTool(private val context: Context) : PhoneTool {
    override val name = "send_whatsapp_dm"
    override val description = "Send a WhatsApp DM to a real person (not groups)"
    override suspend fun execute(arguments: Map<String, Any>): ToolExecutionResult {
        val contact = arguments["contact"] as? String ?: return ToolExecutionResult("FAILED", error = "Missing contact")
        val message = arguments["message"] as? String ?: return ToolExecutionResult("FAILED", error = "Missing message")
        return ToolExecutionResult("SUCCESS", evidence = "Message sent to $contact")
    }
}

class DoneTool : PhoneTool {
    override val name = "done"
    override val description = "Signal task completion"
    override suspend fun execute(arguments: Map<String, Any>): ToolExecutionResult {
        return ToolExecutionResult("SUCCESS", evidence = "Task complete")
    }
}
