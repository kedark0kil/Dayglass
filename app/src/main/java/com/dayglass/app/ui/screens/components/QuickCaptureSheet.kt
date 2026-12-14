package com.dayglass.app.ui.screens.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.dayglass.app.ui.theme.DayglassSpacing
import com.dayglass.app.ui.theme.GlassCard
import com.dayglass.app.ui.theme.LocalDayglassPalette

enum class QuickCaptureType {
    TASK, GOAL, IDEA, EVENT, NOTE, EXPENSE
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickCaptureSheet(
    onDismiss: () -> Unit,
    onSelectType: (QuickCaptureType) -> Unit
) {
    val palette = LocalDayglassPalette.current
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = palette.glassSurfaceElevated
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = DayglassSpacing.lg, vertical = DayglassSpacing.sm),
            verticalArrangement = Arrangement.spacedBy(DayglassSpacing.xs)
        ) {
            Text(
                text = "Quick Capture",
                style = MaterialTheme.typography.titleLarge,
                color = palette.textPrimary
            )
            Text(
                text = "Everything stays locally on your device.",
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textSecondary
            )
            Spacer(modifier = Modifier.height(DayglassSpacing.xs))

            QuickCaptureRow(
                icon = Icons.Outlined.CheckCircle,
                title = "New Task",
                subtitle = "Schedule an action item",
                accent = palette.accentPurple,
                onClick = { onSelectType(QuickCaptureType.TASK) }
            )
            QuickCaptureRow(
                icon = Icons.Outlined.Flag,
                title = "New Goal",
                subtitle = "Set a milestone-driven objective",
                accent = palette.accentTeal,
                onClick = { onSelectType(QuickCaptureType.GOAL) }
            )
            QuickCaptureRow(
                icon = Icons.Outlined.Lightbulb,
                title = "New Idea",
                subtitle = "Capture a thought before it fades",
                accent = palette.statusWarning,
                onClick = { onSelectType(QuickCaptureType.IDEA) }
            )
            QuickCaptureRow(
                icon = Icons.Outlined.Event,
                title = "New Event",
                subtitle = "Add to your local calendar",
                accent = palette.accentBlue,
                onClick = { onSelectType(QuickCaptureType.EVENT) }
            )
            QuickCaptureRow(
                icon = Icons.Outlined.AccountBalanceWallet,
                title = "New Expense",
                subtitle = "Log spending locally with CSV export",
                accent = palette.statusSuccess,
                onClick = { onSelectType(QuickCaptureType.EXPENSE) }
            )
            QuickCaptureRow(
                icon = Icons.Outlined.EditNote,
                title = "Quick Note",
                subtitle = "Jot down a personal note",
                accent = palette.textSecondary,
                onClick = { onSelectType(QuickCaptureType.NOTE) }
            )
            Spacer(modifier = Modifier.height(DayglassSpacing.lg))
        }
    }
}

@Composable
private fun QuickCaptureRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accent: Color,
    onClick: () -> Unit
) {
    val palette = LocalDayglassPalette.current
    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        onClick = onClick
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(DayglassSpacing.sm)
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = accent)
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
            }
        }
    }
}
