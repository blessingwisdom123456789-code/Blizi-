package com.bliziagent.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.bliziagent.core.registry.Capability
import com.bliziagent.core.registry.CapabilityStatus

/**
 * The honest capability list. This screen exists so BLIZI can never quietly
 * pretend to be able to do something she cannot.
 */
@Composable
fun CapabilitiesScreen(
    capabilities: List<Capability>,
    onBack: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Surface(color = MaterialTheme.colorScheme.surface) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "What BLIZI can and cannot do",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        "Status is honest, not aspirational.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(capabilities) { cap -> CapabilityCard(cap) }
        }
    }
}

@Composable
private fun CapabilityCard(cap: Capability) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = cap.title,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                StatusPill(cap.status)
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = cap.description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            cap.limitation?.let {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodySmall,
                    color = colorFor(cap.status)
                )
            }
        }
    }
}

@Composable
private fun StatusPill(status: CapabilityStatus) {
    val c = colorFor(status)
    Surface(color = c.copy(alpha = 0.16f), shape = RoundedCornerShape(8.dp)) {
        Text(
            text = labelFor(status),
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            style = MaterialTheme.typography.labelSmall,
            color = c
        )
    }
}

private fun labelFor(s: CapabilityStatus): String = when (s) {
    CapabilityStatus.AVAILABLE -> "AVAILABLE"
    CapabilityStatus.TESTED -> "TESTED"
    CapabilityStatus.EXPERIMENTAL -> "EXPERIMENTAL"
    CapabilityStatus.PERMISSION_REQUIRED -> "PERMISSION"
    CapabilityStatus.UNAVAILABLE -> "UNAVAILABLE"
    CapabilityStatus.BLOCKED -> "BLOCKED"
    CapabilityStatus.FAILED -> "FAILED"
    CapabilityStatus.PLANNED -> "PLANNED"
    CapabilityStatus.UNTESTED -> "UNTESTED"
}

private fun colorFor(s: CapabilityStatus): Color = when (s) {
    CapabilityStatus.AVAILABLE, CapabilityStatus.TESTED -> Color(0xFF4ADE80)
    CapabilityStatus.EXPERIMENTAL -> Color(0xFFFBBF24)
    CapabilityStatus.PERMISSION_REQUIRED -> Color(0xFF60A5FA)
    CapabilityStatus.UNTESTED, CapabilityStatus.PLANNED -> Color(0xFF9CA3AF)
    CapabilityStatus.UNAVAILABLE, CapabilityStatus.BLOCKED, CapabilityStatus.FAILED -> Color(0xFFFF6B6B)
}
