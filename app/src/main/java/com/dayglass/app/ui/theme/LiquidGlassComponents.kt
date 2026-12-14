package com.dayglass.app.ui.theme

import android.graphics.Paint
import android.os.Build
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.dayglass.app.data.model.Priority

fun Modifier.neumorphicShadow(
    cornerRadius: Dp = DayglassRadii.lg,
    lightColor: Color,
    darkColor: Color,
    surfaceColor: Color,
    offset: Dp = 5.dp,
    blurRadius: Dp = 10.dp
): Modifier = this.drawBehind {
    val shadowOffsetPx = offset.toPx()
    val blurPx = blurRadius.toPx().coerceAtLeast(1f)
    val radiusPx = cornerRadius.toPx()
    val surfaceArgb = surfaceColor.toArgb()

    drawIntoCanvas { canvas ->
        val paint = Paint().apply {
            isAntiAlias = true
            color = surfaceArgb
        }
        // Top-left light highlight shadow
        paint.setShadowLayer(blurPx, -shadowOffsetPx, -shadowOffsetPx, lightColor.toArgb())
        canvas.nativeCanvas.drawRoundRect(
            0f, 0f, size.width, size.height, radiusPx, radiusPx, paint
        )
        // Bottom-right dark depth shadow
        paint.setShadowLayer(blurPx, shadowOffsetPx, shadowOffsetPx, darkColor.toArgb())
        canvas.nativeCanvas.drawRoundRect(
            0f, 0f, size.width, size.height, radiusPx, radiusPx, paint
        )
    }
}

@Composable
fun LiquidGlassBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val palette = LocalDayglassPalette.current

    if (palette.isNeumorphic) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(palette.backgroundBase)
        ) {
            content()
        }
        return
    }

    val blurModifier = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        Modifier.blur(88.dp, BlurredEdgeTreatment.Unbounded)
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(palette.backgroundBase, palette.backgroundSecondary)
                )
            )
    ) {
        // Soft ambient glow orbs behind glass cards
        Box(
            modifier = Modifier
                .size(280.dp)
                .offset(x = (-60).dp, y = (-40).dp)
                .then(blurModifier)
                .background(
                    Brush.radialGradient(listOf(palette.orbPrimary, Color.Transparent)),
                    shape = CircleShape
                )
        )
        Box(
            modifier = Modifier
                .size(260.dp)
                .align(Alignment.TopEnd)
                .offset(x = 70.dp, y = 120.dp)
                .then(blurModifier)
                .background(
                    Brush.radialGradient(listOf(palette.orbSecondary, Color.Transparent)),
                    shape = CircleShape
                )
        )
        Box(
            modifier = Modifier
                .size(300.dp)
                .align(Alignment.BottomCenter)
                .offset(y = 90.dp)
                .then(blurModifier)
                .background(
                    Brush.radialGradient(listOf(palette.orbTertiary, Color.Transparent)),
                    shape = CircleShape
                )
        )

        content()
    }
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = DayglassRadii.lg,
    elevated: Boolean = false,
    contentPadding: PaddingValues = PaddingValues(DayglassSpacing.md),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val palette = LocalDayglassPalette.current
    val shape = RoundedCornerShape(cornerRadius)
    val baseColor = if (elevated) palette.glassSurfaceElevated else palette.glassSurface

    val cardModifier = if (palette.isNeumorphic) {
        modifier
            .neumorphicShadow(
                cornerRadius = cornerRadius,
                lightColor = palette.neuLightShadow,
                darkColor = palette.neuDarkShadow,
                surfaceColor = baseColor,
                offset = if (elevated) 6.dp else 4.dp,
                blurRadius = if (elevated) 12.dp else 9.dp
            )
            .clip(shape)
            .background(baseColor)
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(
                    colors = listOf(
                        palette.neuLightShadow.copy(alpha = 0.7f),
                        palette.neuDarkShadow.copy(alpha = 0.25f)
                    )
                ),
                shape = shape
            )
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
    } else {
        modifier
            .shadow(
                elevation = if (palette.isDark) 8.dp else 10.dp,
                shape = shape,
                ambientColor = Color.Black.copy(alpha = if (palette.isDark) 0.35f else 0.08f),
                spotColor = Color.Black.copy(alpha = if (palette.isDark) 0.35f else 0.08f)
            )
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        baseColor.copy(alpha = (baseColor.alpha + 0.06f).coerceAtMost(0.95f)),
                        baseColor
                    )
                )
            )
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        palette.glassBorder,
                        palette.glassBorder.copy(alpha = palette.glassBorder.alpha * 0.4f)
                    )
                ),
                shape = shape
            )
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
    }

    Column(
        modifier = cardModifier.padding(contentPadding),
        content = content
    )
}

@Composable
fun GlassPill(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    accentColor: Color = LocalDayglassPalette.current.accentPurple
) {
    val palette = LocalDayglassPalette.current

    if (palette.isNeumorphic) {
        val pillBg = if (selected) {
            accentColor.copy(alpha = if (palette.isDark) 0.22f else 0.14f)
        } else {
            palette.glassSurface
        }
        val pillMod = if (!selected) {
            modifier
                .neumorphicShadow(
                    cornerRadius = DayglassRadii.pill,
                    lightColor = palette.neuLightShadow,
                    darkColor = palette.neuDarkShadow,
                    surfaceColor = pillBg,
                    offset = 2.dp,
                    blurRadius = 5.dp
                )
                .clip(RoundedCornerShape(DayglassRadii.pill))
        } else {
            modifier.clip(RoundedCornerShape(DayglassRadii.pill))
        }
        val borderBrush = if (selected) {
            Brush.linearGradient(
                colors = listOf(
                    accentColor.copy(alpha = 0.65f),
                    accentColor.copy(alpha = 0.35f)
                )
            )
        } else {
            Brush.linearGradient(
                colors = listOf(
                    palette.neuLightShadow.copy(alpha = 0.6f),
                    palette.neuDarkShadow.copy(alpha = 0.25f)
                )
            )
        }
        Surface(
            modifier = pillMod,
            shape = RoundedCornerShape(DayglassRadii.pill),
            color = pillBg,
            border = BorderStroke(1.dp, borderBrush),
            onClick = onClick
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) {
                    if (palette.isDark) palette.textPrimary else accentColor
                } else {
                    palette.textSecondary
                },
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
            )
        }
        return
    }

    val bgColor = if (selected) {
        accentColor.copy(alpha = if (palette.isDark) 0.28f else 0.16f)
    } else {
        palette.glassSurface
    }
    val borderColor = if (selected) {
        accentColor.copy(alpha = 0.65f)
    } else {
        palette.glassBorder
    }

    Surface(
        modifier = modifier.clip(RoundedCornerShape(DayglassRadii.pill)),
        shape = RoundedCornerShape(DayglassRadii.pill),
        color = bgColor,
        border = BorderStroke(1.dp, borderColor),
        onClick = onClick
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) {
                if (palette.isDark) palette.textPrimary else accentColor
            } else {
                palette.textSecondary
            },
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
        )
    }
}

@Composable
fun GlassProgressRing(
    progress: Float, // 0f..1f
    size: Dp = 64.dp,
    strokeWidth: Dp = 6.dp,
    label: String? = null,
    modifier: Modifier = Modifier
) {
    val palette = LocalDayglassPalette.current
    val animated by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 450),
        label = "ring_progress"
    )

    val ringMod = if (palette.isNeumorphic) {
        modifier
            .size(size)
            .neumorphicShadow(
                cornerRadius = size / 2,
                lightColor = palette.neuLightShadow,
                darkColor = palette.neuDarkShadow,
                surfaceColor = palette.glassSurface,
                offset = 3.dp,
                blurRadius = 6.dp
            )
            .clip(CircleShape)
            .background(palette.glassSurface)
            .padding(4.dp)
    } else {
        modifier.size(size)
    }

    Box(
        modifier = ringMod,
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = Stroke(width = strokeWidth.toPx(), cap = StrokeCap.Round)
            drawArc(
                color = if (palette.isDark) palette.glassBorder else palette.neuDarkShadow.copy(alpha = 0.28f),
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                style = stroke
            )
            drawArc(
                brush = Brush.sweepGradient(
                    colors = listOf(palette.accentPurple, palette.accentBlue, palette.accentTeal, palette.accentPurple)
                ),
                startAngle = -90f,
                sweepAngle = 360f * animated,
                useCenter = false,
                style = stroke
            )
        }
        Text(
            text = label ?: "${(animated * 100).toInt()}%",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = palette.textPrimary
        )
    }
}

@Composable
fun PriorityBadge(
    priority: Priority,
    modifier: Modifier = Modifier
) {
    val palette = LocalDayglassPalette.current
    val color = when (priority) {
        Priority.HIGH -> palette.statusDanger
        Priority.MEDIUM -> palette.statusWarning
        Priority.LOW -> palette.accentTeal
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(DayglassRadii.pill))
            .background(color.copy(alpha = 0.16f))
            .border(0.8.dp, color.copy(alpha = 0.4f), RoundedCornerShape(DayglassRadii.pill))
            .padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
        Text(
            text = priority.displayName,
            style = MaterialTheme.typography.labelSmall,
            color = color
        )
    }
}

@Composable
fun CategoryChip(
    label: String,
    accentColor: Color = LocalDayglassPalette.current.accentBlue,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(DayglassRadii.pill))
            .background(accentColor.copy(alpha = 0.14f))
            .padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = accentColor
        )
    }
}
