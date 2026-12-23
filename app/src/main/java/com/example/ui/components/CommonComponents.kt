package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ShowChart
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Power
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.FeatureClassification
import com.example.domain.model.ThermalState
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.AmberSoft
import com.example.ui.theme.CardStroke
import com.example.ui.theme.CardStrokeBright
import com.example.ui.theme.ChargeEmerald
import com.example.ui.theme.CrimsonSoft
import com.example.ui.theme.CyanGlowSoft
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldSoft
import com.example.ui.theme.InfoViolet
import com.example.ui.theme.InfoVioletSoft
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.MonoMetricLarge
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianCardElevated
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WarmAmber
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun AmoledCard(
    modifier: Modifier = Modifier,
    elevated: Boolean = false,
    accentBorderColor: Color? = null,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val bgColor = if (elevated) ObsidianCardElevated else ObsidianCard
    val border = BorderStroke(1.dp, accentBorderColor ?: CardStroke)
    val shape = RoundedCornerShape(20.dp)
    val clickMod = if (onClick != null) modifier.clip(shape).clickable(onClick = onClick) else modifier

    Surface(
        modifier = clickMod,
        shape = shape,
        color = bgColor,
        border = border,
        tonalElevation = 0.dp
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            content = content
        )
    }
}

@Composable
fun ClassificationBadge(
    classification: FeatureClassification,
    modifier: Modifier = Modifier
) {
    val (fg, bg) = when (classification) {
        FeatureClassification.FULLY_FUNCTIONAL -> ChargeEmerald to EmeraldSoft
        FeatureClassification.HARDWARE_DEPENDENT -> ElectricCyan to CyanGlowSoft
        FeatureClassification.ANDROID_RESTRICTED -> WarmAmber to AmberSoft
        FeatureClassification.INFORMATIONAL_ONLY -> InfoViolet to InfoVioletSoft
    }

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = bg,
        border = BorderStroke(0.5.dp, fg.copy(alpha = 0.4f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(5.dp)
                    .background(fg, CircleShape)
            )
            Text(
                text = classification.shortLabel.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = fg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun SectionHeader(
    title: String,
    subtitle: String? = null,
    trailing: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary
            )
            if (subtitle != null) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
        }
        if (trailing != null) {
            trailing()
        }
    }
}

@Composable
fun TelemetryTile(
    label: String,
    value: String,
    unit: String = "",
    icon: ImageVector,
    accentColor: Color = ElectricCyan,
    note: String? = null,
    modifier: Modifier = Modifier
) {
    AmoledCard(
        modifier = modifier,
        accentBorderColor = CardStroke
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .background(accentColor.copy(alpha = 0.14f), RoundedCornerShape(8.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = accentColor,
                    modifier = Modifier.size(16.dp)
                )
            }
            Text(
                text = label.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = value,
                style = MonoMetricLarge,
                color = if (value == "N/A") TextMuted else TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (unit.isNotEmpty() && value != "N/A") {
                Text(
                    text = unit,
                    style = MaterialTheme.typography.labelMedium,
                    color = accentColor,
                    modifier = Modifier.padding(bottom = 3.dp)
                )
            }
        }
        if (!note.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = note,
                style = MaterialTheme.typography.bodySmall,
                color = TextMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun BatteryArcGauge(
    percentage: Int?,
    isCharging: Boolean,
    isFull: Boolean,
    plugType: String,
    statusLabel: String,
    powerWatts: Double?,
    thermalState: ThermalState,
    animationEnabled: Boolean,
    modifier: Modifier = Modifier,
    size: Dp = 244.dp
) {
    val targetFraction = ((percentage ?: 0).coerceIn(0, 100)) / 100f
    val animatedSweep by animateFloatAsState(
        targetValue = targetFraction,
        animationSpec = tween(durationMillis = 700, easing = FastOutSlowInEasing),
        label = "battery_arc_sweep"
    )

    val primaryAccent = when {
        thermalState == ThermalState.CRITICAL -> AlertCrimson
        thermalState == ThermalState.ELEVATED -> WarmAmber
        isFull -> ChargeEmerald
        isCharging -> ElectricCyan
        percentage != null && percentage <= 20 -> AlertCrimson
        else -> ElectricBlue
    }
    val secondaryAccent = when {
        thermalState == ThermalState.CRITICAL -> WarmAmber
        isCharging -> ChargeEmerald
        else -> ElectricCyan
    }

    val infiniteTransition = rememberInfiniteTransition(label = "charge_pulse")
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.25f,
        targetValue = 0.72f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_alpha"
    )
    val orbitAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "orbit_angle"
    )

    val activePulse = if (isCharging && animationEnabled) pulseAlpha else 0.16f

    Box(
        modifier = modifier
            .size(size)
            .testTag("battery_arc_gauge"),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = 15.dp.toPx()
            val inset = strokePx + 10.dp.toPx()
            val arcSize = Size(this.size.width - inset * 2, this.size.height - inset * 2)
            val topLeft = Offset(inset, inset)
            val center = Offset(this.size.width / 2f, this.size.height / 2f)

            // Subtle ambient neon halo (low battery impact radial gradient)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        primaryAccent.copy(alpha = activePulse * 0.45f),
                        primaryAccent.copy(alpha = activePulse * 0.08f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = this.size.minDimension * 0.50f
                ),
                radius = this.size.minDimension * 0.50f,
                center = center
            )

            // Faint segmented tick ring
            val tickRadius = (arcSize.minDimension / 2f) + 12.dp.toPx()
            for (i in 0 until 40) {
                val angleDeg = 135f + (i * (270f / 39f))
                val angleRad = Math.toRadians(angleDeg.toDouble())
                val start = Offset(
                    center.x + (tickRadius - 4.dp.toPx()) * cos(angleRad).toFloat(),
                    center.y + (tickRadius - 4.dp.toPx()) * sin(angleRad).toFloat()
                )
                val end = Offset(
                    center.x + tickRadius * cos(angleRad).toFloat(),
                    center.y + tickRadius * sin(angleRad).toFloat()
                )
                val filled = (i / 39f) <= animatedSweep
                drawLine(
                    color = if (filled) primaryAccent.copy(alpha = 0.65f) else CardStrokeBright.copy(alpha = 0.4f),
                    start = start,
                    end = end,
                    strokeWidth = if (i % 10 == 0) 2.5.dp.toPx() else 1.2.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }

            // Track arc
            drawArc(
                color = CardStroke,
                startAngle = 135f,
                sweepAngle = 270f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )

            // Soft glow behind active progress arc
            if (animatedSweep > 0.01f) {
                drawArc(
                    color = primaryAccent.copy(alpha = activePulse * 0.5f),
                    startAngle = 135f,
                    sweepAngle = 270f * animatedSweep,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokePx + 9.dp.toPx(), cap = StrokeCap.Round)
                )

                // Active gradient arc
                drawArc(
                    brush = Brush.sweepGradient(
                        colorStops = arrayOf(
                            0.0f to primaryAccent,
                            0.45f to ElectricBlue,
                            0.75f to secondaryAccent,
                            1.0f to primaryAccent
                        ),
                        center = center
                    ),
                    startAngle = 135f,
                    sweepAngle = 270f * animatedSweep,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )

                // Leading indicator orb
                val tipAngleRad = Math.toRadians((135f + 270f * animatedSweep).toDouble())
                val ringRadius = arcSize.minDimension / 2f
                val tipOffset = Offset(
                    center.x + ringRadius * cos(tipAngleRad).toFloat(),
                    center.y + ringRadius * sin(tipAngleRad).toFloat()
                )
                drawCircle(
                    color = Color.White,
                    radius = 4.5.dp.toPx(),
                    center = tipOffset
                )
            }

            // Orbiting micro-dot during active charging
            if (isCharging && animationEnabled) {
                val innerRadius = (arcSize.minDimension / 2f) - 18.dp.toPx()
                val rad = Math.toRadians(orbitAngle.toDouble())
                val dotCenter = Offset(
                    center.x + innerRadius * cos(rad).toFloat(),
                    center.y + innerRadius * sin(rad).toFloat()
                )
                drawCircle(
                    color = primaryAccent.copy(alpha = 0.25f),
                    radius = innerRadius,
                    center = center,
                    style = Stroke(width = 1.dp.toPx())
                )
                drawCircle(
                    color = ElectricCyan,
                    radius = 3.5.dp.toPx(),
                    center = dotCenter
                )
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = when {
                    isCharging -> Icons.Rounded.Bolt
                    isFull -> Icons.Rounded.BatteryChargingFull
                    else -> Icons.Rounded.Power
                },
                contentDescription = statusLabel,
                tint = primaryAccent,
                modifier = Modifier.size(26.dp)
            )
            Spacer(modifier = Modifier.height(2.dp))
            Row(verticalAlignment = Alignment.Top) {
                Text(
                    text = percentage?.toString() ?: "--",
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 52.sp,
                    lineHeight = 56.sp,
                    letterSpacing = (-2).sp,
                    color = TextPrimary
                )
                Text(
                    text = if (percentage != null) "%" else "",
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 18.sp,
                    color = primaryAccent,
                    modifier = Modifier.padding(top = 10.dp)
                )
            }
            Text(
                text = statusLabel.uppercase(),
                style = MaterialTheme.typography.labelLarge,
                color = primaryAccent,
                letterSpacing = 1.2.sp
            )
            Spacer(modifier = Modifier.height(4.dp))
            Surface(
                shape = RoundedCornerShape(50),
                color = primaryAccent.copy(alpha = 0.14f)
            ) {
                val pillText = if (powerWatts != null && isCharging) {
                    "$plugType • %.1f W".format(powerWatts)
                } else {
                    plugType
                }
                Text(
                    text = pillText,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextPrimary,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }
    }
}

@Composable
fun TelemetryLineChart(
    values: List<Double>,
    lineColor: Color,
    unitSuffix: String,
    emptyTitle: String,
    emptySubtitle: String,
    modifier: Modifier = Modifier,
    height: Dp = 156.dp
) {
    if (values.size < 2) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(height)
                .background(Color(0xFF070B12), RoundedCornerShape(14.dp))
                .padding(16.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ShowChart,
                    contentDescription = null,
                    tint = TextMuted,
                    modifier = Modifier.size(28.dp)
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = emptyTitle,
                    style = MaterialTheme.typography.titleSmall,
                    color = TextSecondary,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = emptySubtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted,
                    textAlign = TextAlign.Center
                )
            }
        }
        return
    }

    val minVal = values.minOrNull() ?: 0.0
    val maxVal = values.maxOrNull() ?: 1.0
    val span = (maxVal - minVal).takeIf { it > 0.2 } ?: 1.0

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "MIN %.1f%s".format(minVal, unitSuffix),
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted
            )
            Text(
                text = "MAX %.1f%s".format(maxVal, unitSuffix),
                style = MaterialTheme.typography.labelSmall,
                color = lineColor
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(height)
                .background(Color(0xFF070B12), RoundedCornerShape(14.dp))
                .padding(12.dp)
        ) {
            // Subtle horizontal guide lines
            for (g in 0..3) {
                val y = size.height * (g / 3f)
                drawLine(
                    color = CardStroke.copy(alpha = 0.55f),
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = 1.dp.toPx()
                )
            }

            val linePath = Path()
            val fillPath = Path()
            values.forEachIndexed { idx, v ->
                val x = (idx.toFloat() / (values.lastIndex.coerceAtLeast(1))) * size.width
                val norm = ((v - minVal) / span).toFloat().coerceIn(0f, 1f)
                val y = size.height - (norm * size.height * 0.88f) - size.height * 0.06f
                if (idx == 0) {
                    linePath.moveTo(x, y)
                    fillPath.moveTo(x, size.height)
                    fillPath.lineTo(x, y)
                } else {
                    linePath.lineTo(x, y)
                    fillPath.lineTo(x, y)
                }
            }
            fillPath.lineTo(size.width, size.height)
            fillPath.close()

            drawPath(
                path = fillPath,
                brush = Brush.verticalGradient(
                    colors = listOf(lineColor.copy(alpha = 0.28f), Color.Transparent)
                )
            )
            drawPath(
                path = linePath,
                color = lineColor,
                style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
            )

            // End dot
            val lastNorm = ((values.last() - minVal) / span).toFloat().coerceIn(0f, 1f)
            val lastY = size.height - (lastNorm * size.height * 0.88f) - size.height * 0.06f
            drawCircle(color = lineColor, radius = 4.5.dp.toPx(), center = Offset(size.width, lastY))
            drawCircle(color = Color.White, radius = 2.dp.toPx(), center = Offset(size.width, lastY))
        }
    }
}

enum class CellTopology(val label: String, val formula: String, val summary: String) {
    SINGLE_1S(
        label = "1S Single Cell",
        formula = "3.85V nom • 4200 mAh",
        summary = "One Li-Po pack (like Huawei P30 Pro). External 10V/4A SuperCharge steps down via charge-pump IC inside the phone."
    ),
    SERIES_2S(
        label = "2S Series Dual",
        formula = "7.7V nom (2×3.85V) • I same",
        summary = "Doubles pack voltage so half the cable current delivers the same wattage, cutting resistive heat loss."
    ),
    PARALLEL_2P(
        label = "2P Parallel Dual",
        formula = "3.85V nom • 2× Current/Cap",
        summary = "Keeps voltage at single-cell level while splitting current across two matched cells to double capacity and reduce stress."
    )
}

@Composable
fun DualCellSchematicCanvas(
    topology: CellTopology,
    isCharging: Boolean,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "electron_flow")
    val phase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "flow_phase"
    )

    val wireColor = ElectricCyan
    val cellFill = Color(0xFF0E1B2B)

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(150.dp)
            .background(Color(0xFF060A11), RoundedCornerShape(16.dp))
            .padding(16.dp)
    ) {
        val midY = size.height / 2f
        val leftX = 20.dp.toPx()
        val rightX = size.width - 20.dp.toPx()

        // Outer bus lines
        val flowColor = if (isCharging) ChargeEmerald else ElectricCyan

        when (topology) {
            CellTopology.SINGLE_1S -> {
                val boxW = 120.dp.toPx().coerceAtMost(size.width * 0.48f)
                val boxH = 56.dp.toPx()
                val bx = (size.width - boxW) / 2f
                val by = midY - boxH / 2f

                drawLine(wireColor, Offset(leftX, midY), Offset(bx, midY), strokeWidth = 3.dp.toPx(), cap = StrokeCap.Round)
                drawLine(wireColor, Offset(bx + boxW, midY), Offset(rightX, midY), strokeWidth = 3.dp.toPx(), cap = StrokeCap.Round)

                drawRoundRect(cellFill, Offset(bx, by), Size(boxW, boxH), CornerRadius(12.dp.toPx()))
                drawRoundRect(ElectricCyan, Offset(bx, by), Size(boxW, boxH), CornerRadius(12.dp.toPx()), style = Stroke(2.dp.toPx()))
                // Positive terminal cap
                drawRoundRect(ElectricCyan, Offset(bx + boxW, midY - 10.dp.toPx()), Size(6.dp.toPx(), 20.dp.toPx()), CornerRadius(3.dp.toPx()))

                // Flowing charge dot
                val dotX = leftX + (bx - leftX) * phase
                drawCircle(flowColor, 4.dp.toPx(), Offset(dotX, midY))
                val dot2X = (bx + boxW + 6.dp.toPx()) + (rightX - (bx + boxW + 6.dp.toPx())) * phase
                drawCircle(flowColor, 4.dp.toPx(), Offset(dot2X, midY))
            }

            CellTopology.SERIES_2S -> {
                val boxW = 72.dp.toPx().coerceAtMost(size.width * 0.28f)
                val boxH = 52.dp.toPx()
                val gap = 28.dp.toPx()
                val startX = (size.width - (boxW * 2 + gap)) / 2f
                val by = midY - boxH / 2f

                drawLine(wireColor, Offset(leftX, midY), Offset(startX, midY), strokeWidth = 3.dp.toPx())
                drawLine(ElectricBlue, Offset(startX + boxW, midY), Offset(startX + boxW + gap, midY), strokeWidth = 3.dp.toPx())
                drawLine(wireColor, Offset(startX + boxW * 2 + gap, midY), Offset(rightX, midY), strokeWidth = 3.dp.toPx())

                // Cell A & Cell B
                for (c in 0..1) {
                    val cx = startX + c * (boxW + gap)
                    drawRoundRect(cellFill, Offset(cx, by), Size(boxW, boxH), CornerRadius(10.dp.toPx()))
                    drawRoundRect(
                        if (c == 0) ElectricCyan else ElectricBlue,
                        Offset(cx, by),
                        Size(boxW, boxH),
                        CornerRadius(10.dp.toPx()),
                        style = Stroke(2.dp.toPx())
                    )
                    drawRoundRect(ElectricCyan, Offset(cx + boxW, midY - 8.dp.toPx()), Size(5.dp.toPx(), 16.dp.toPx()), CornerRadius(2.dp.toPx()))
                }

                // Series electron pulses
                val bridgeDot = (startX + boxW) + gap * phase
                drawCircle(flowColor, 4.dp.toPx(), Offset(bridgeDot, midY))
                drawCircle(flowColor, 4.dp.toPx(), Offset(leftX + (startX - leftX) * phase, midY))
            }

            CellTopology.PARALLEL_2P -> {
                val boxW = 104.dp.toPx().coerceAtMost(size.width * 0.42f)
                val boxH = 38.dp.toPx()
                val bx = (size.width - boxW) / 2f
                val topY = midY - 34.dp.toPx() - boxH / 2f
                val botY = midY + 34.dp.toPx() - boxH / 2f
                val splitLeft = bx - 22.dp.toPx()
                val splitRight = bx + boxW + 22.dp.toPx()

                // Trunk & split branches
                drawLine(wireColor, Offset(leftX, midY), Offset(splitLeft, midY), strokeWidth = 3.dp.toPx())
                drawLine(wireColor, Offset(splitLeft, topY + boxH / 2f), Offset(splitLeft, botY + boxH / 2f), strokeWidth = 3.dp.toPx())
                drawLine(wireColor, Offset(splitLeft, topY + boxH / 2f), Offset(bx, topY + boxH / 2f), strokeWidth = 2.5.dp.toPx())
                drawLine(wireColor, Offset(splitLeft, botY + boxH / 2f), Offset(bx, botY + boxH / 2f), strokeWidth = 2.5.dp.toPx())

                drawLine(wireColor, Offset(bx + boxW, topY + boxH / 2f), Offset(splitRight, topY + boxH / 2f), strokeWidth = 2.5.dp.toPx())
                drawLine(wireColor, Offset(bx + boxW, botY + boxH / 2f), Offset(splitRight, botY + boxH / 2f), strokeWidth = 2.5.dp.toPx())
                drawLine(wireColor, Offset(splitRight, topY + boxH / 2f), Offset(splitRight, botY + boxH / 2f), strokeWidth = 3.dp.toPx())
                drawLine(wireColor, Offset(splitRight, midY), Offset(rightX, midY), strokeWidth = 3.dp.toPx())

                listOf(topY to ElectricCyan, botY to ChargeEmerald).forEach { (cy, strokeC) ->
                    drawRoundRect(cellFill, Offset(bx, cy), Size(boxW, boxH), CornerRadius(9.dp.toPx()))
                    drawRoundRect(strokeC, Offset(bx, cy), Size(boxW, boxH), CornerRadius(9.dp.toPx()), style = Stroke(2.dp.toPx()))
                }

                // Dual branch charge indicators
                val bxPulse = splitLeft + (bx - splitLeft) * phase
                drawCircle(flowColor, 3.5.dp.toPx(), Offset(bxPulse, topY + boxH / 2f))
                drawCircle(flowColor, 3.5.dp.toPx(), Offset(bxPulse, botY + boxH / 2f))
            }
        }
    }
}
