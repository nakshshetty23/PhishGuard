package com.phishguard.app

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Locale

sealed interface ScannerMode {
    data object Idle : ScannerMode
    data class Scanning(val targetHost: String) : ScannerMode
    data class Verdict(val score: Double, val verdict: String) : ScannerMode
}

private data class SampleLink(
    val url: String,
    val tag: String,
    val accent: Color,
)

private val SAMPLE_LINKS = listOf(
    SampleLink("google.com", "TRUSTED", Safe),
    SampleLink("paypal.com.secure-login.gq/account/verify", "PHISHING", Danger),
    SampleLink("http://192.168.1.77:8080/login.php", "IP HOST", Caution),
)

@Composable
fun ScannerAnimationCard(
    mode: ScannerMode,
    onSelectSampleUrl: (String) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val borderColor = when (mode) {
        is ScannerMode.Scanning -> CyanAccent.copy(alpha = 0.45f)
        is ScannerMode.Verdict -> verdictColorFor(mode.verdict).copy(alpha = 0.4f)
        ScannerMode.Idle -> Hairline
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(CardShape)
            .background(SurfaceCard, CardShape)
            .border(BorderStroke(1.dp, borderColor), CardShape)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        when (mode) {
            ScannerMode.Idle -> IdleScannerContent(onSelectSampleUrl)
            is ScannerMode.Scanning -> ActiveRadarContent(mode.targetHost)
            is ScannerMode.Verdict -> Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                RiskGaugeArc(score = mode.score, verdict = mode.verdict, size = 120.dp)
            }
        }
    }
}

@Composable
private fun IdleScannerContent(onSelectSampleUrl: (String) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Static cyber-shield emblem (0% GPU/CPU when idle; cached Path & Stroke)
        Spacer(
            modifier = Modifier
                .size(56.dp)
                .drawWithCache {
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val maxR = size.minDimension / 2f
                    val outerRingStroke = Stroke(width = 1.2.dp.toPx())
                    val innerRingStroke = Stroke(width = 1.dp.toPx())
                    val shieldStroke = Stroke(width = 1.6.dp.toPx())
                    val w = maxR * 0.62f
                    val h = maxR * 0.74f
                    val shield = Path().apply {
                        moveTo(center.x, center.y - h * 0.62f)
                        lineTo(center.x + w * 0.56f, center.y - h * 0.36f)
                        lineTo(center.x + w * 0.56f, center.y + h * 0.08f)
                        cubicTo(
                            center.x + w * 0.56f, center.y + h * 0.42f,
                            center.x + w * 0.22f, center.y + h * 0.62f,
                            center.x, center.y + h * 0.72f,
                        )
                        cubicTo(
                            center.x - w * 0.22f, center.y + h * 0.62f,
                            center.x - w * 0.56f, center.y + h * 0.42f,
                            center.x - w * 0.56f, center.y + h * 0.08f,
                        )
                        lineTo(center.x - w * 0.56f, center.y - h * 0.36f)
                        close()
                    }
                    onDrawBehind {
                        drawCircle(
                            color = SurfaceInset,
                            radius = maxR * 0.94f,
                            center = center,
                        )
                        drawCircle(
                            color = CyanAccent.copy(alpha = 0.28f),
                            radius = maxR * 0.94f,
                            center = center,
                            style = outerRingStroke,
                        )
                        drawCircle(
                            color = CyanSoft.copy(alpha = 0.22f),
                            radius = maxR * 0.68f,
                            center = center,
                            style = innerRingStroke,
                        )
                        drawPath(path = shield, color = CyanAccent.copy(alpha = 0.14f))
                        drawPath(path = shield, color = CyanAccent, style = shieldStroke)
                    }
                },
        )

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = "Threat Inspector Ready",
                color = Ink,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = "Paste a URL above, share from any app, or try a sample target below.",
                color = Muted,
                fontSize = 12.5.sp,
                lineHeight = 18.sp,
            )
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "SAMPLE TARGETS",
            color = Muted,
            fontFamily = Mono,
            fontSize = 10.5.sp,
            letterSpacing = 1.sp,
            fontWeight = FontWeight.SemiBold,
        )
        SAMPLE_LINKS.forEach { sample ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(ControlShape)
                    .background(SurfaceInset, ControlShape)
                    .border(BorderStroke(1.dp, Hairline), ControlShape)
                    .clickable { onSelectSampleUrl(sample.url) }
                    .padding(horizontal = 12.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = sample.url,
                    color = CyanSoft,
                    fontFamily = Mono,
                    fontSize = 11.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Box(
                    modifier = Modifier
                        .clip(PillShape)
                        .background(sample.accent.copy(alpha = 0.14f), PillShape)
                        .padding(horizontal = 8.dp, vertical = 2.dp),
                ) {
                    Text(
                        text = sample.tag,
                        color = sample.accent,
                        fontFamily = Mono,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}

@Composable
private fun ActiveRadarContent(targetHost: String) {
    val transition = rememberInfiniteTransition(label = "activeRadar")
    // Keep as State<Float> and read only inside drawBehind / graphicsLayer (zero recomposition).
    val sweepAngleState = transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1_600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "radarSweep",
    )
    val beamProgressState = transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1_200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "scanBeam",
    )
    val dotAlphaState = transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 650, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "statusDot",
    )

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier
                .clip(PillShape)
                .background(CyanAccent.copy(alpha = 0.10f), PillShape)
                .border(BorderStroke(1.dp, CyanAccent.copy(alpha = 0.35f)), PillShape)
                .padding(horizontal = 12.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .graphicsLayer { alpha = dotAlphaState.value }
                    .background(CyanAccent, CircleShape),
            )
            Text(
                text = "SCANNING THREAT VECTORS...",
                color = CyanAccent,
                fontFamily = Mono,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.8.sp,
            )
        }

        // Lightweight radar: 2 concentric rings + crosshairs + 1 cached sweep arc
        Spacer(
            modifier = Modifier
                .size(116.dp)
                .drawWithCache {
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val maxR = size.minDimension / 2f
                    val ringStroke = Stroke(width = 1.dp.toPx())
                    val sweepStrokeWidth = 2.dp.toPx()
                    val ringColor = CyanAccent.copy(alpha = 0.18f)
                    val crosshairColor = CyanAccent.copy(alpha = 0.14f)
                    val sweepBrush = Brush.sweepGradient(
                        0.0f to Color.Transparent,
                        0.74f to Color.Transparent,
                        0.94f to CyanAccent.copy(alpha = 0.28f),
                        1.0f to CyanAccent.copy(alpha = 0.65f),
                        center = center,
                    )
                    val centerDotR = 4.dp.toPx()

                    onDrawBehind {
                        drawCircle(color = SurfaceInset, radius = maxR, center = center)
                        drawCircle(color = ringColor, radius = maxR * 0.52f, center = center, style = ringStroke)
                        drawCircle(color = ringColor, radius = maxR * 0.96f, center = center, style = ringStroke)
                        drawLine(
                            color = crosshairColor,
                            start = Offset(center.x - maxR, center.y),
                            end = Offset(center.x + maxR, center.y),
                            strokeWidth = ringStroke.width,
                        )
                        drawLine(
                            color = crosshairColor,
                            start = Offset(center.x, center.y - maxR),
                            end = Offset(center.x, center.y + maxR),
                            strokeWidth = ringStroke.width,
                        )

                        rotate(degrees = sweepAngleState.value, pivot = center) {
                            drawCircle(
                                brush = sweepBrush,
                                radius = maxR * 0.95f,
                                center = center,
                            )
                            drawLine(
                                color = CyanAccent,
                                start = center,
                                end = Offset(center.x + maxR * 0.95f, center.y),
                                strokeWidth = sweepStrokeWidth,
                                cap = StrokeCap.Round,
                            )
                        }

                        drawCircle(color = CyanAccent, radius = centerDotR, center = center)
                    }
                },
        )

        // Target host pill with a single cached horizontal scan beam translated on GPU
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(ControlShape)
                .background(SurfaceInset, ControlShape)
                .border(BorderStroke(1.dp, Hairline), ControlShape)
                .drawWithCache {
                    val beamW = size.width * 0.30f
                    val beamBrush = Brush.horizontalGradient(
                        colors = listOf(
                            Color.Transparent,
                            CyanAccent.copy(alpha = 0.22f),
                            CyanSoft.copy(alpha = 0.36f),
                            CyanAccent.copy(alpha = 0.22f),
                            Color.Transparent,
                        ),
                        startX = 0f,
                        endX = beamW,
                    )
                    val beamSize = Size(beamW, size.height)
                    onDrawBehind {
                        val x = -beamW + (size.width + beamW) * beamProgressState.value
                        translate(left = x) {
                            drawRect(brush = beamBrush, size = beamSize)
                        }
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = targetHost.ifBlank { "Analyzing URL…" },
                color = Ink,
                fontFamily = Mono,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            )
        }
    }
}

@Composable
fun RiskGaugeArc(
    score: Double,
    verdict: String,
    size: Dp = 104.dp,
    modifier: Modifier = Modifier,
) {
    val targetFraction = score.toFloat().coerceIn(0f, 1f)
    var animatedTarget by remember(score, verdict) { mutableFloatStateOf(0f) }
    LaunchedEffect(score, verdict) {
        animatedTarget = targetFraction
    }
    // Keep as State<Float> so the 400ms arc sweep runs strictly inside drawBehind.
    val progressState = animateFloatAsState(
        targetValue = animatedTarget,
        animationSpec = tween(durationMillis = 400, easing = FastOutSlowInEasing),
        label = "riskGaugeArc",
    )

    val gaugeColor = verdictColorFor(verdict)
    val labelText = when (verdict.lowercase(Locale.US)) {
        "safe" -> "SAFE"
        "malicious" -> "MALICIOUS"
        else -> "CAUTION"
    }
    val pctText = remember(targetFraction) {
        String.format(Locale.US, "%.0f%%", targetFraction * 100f)
    }

    Box(
        modifier = modifier
            .size(size)
            .drawWithCache {
                val strokePx = 8.dp.toPx()
                val glowStrokePx = strokePx + 4.dp.toPx()
                val inset = strokePx / 2f + 4.dp.toPx()
                val arcSize = Size(this.size.width - inset * 2f, this.size.height - inset * 2f)
                val topLeft = Offset(inset, inset)
                val center = Offset(this.size.width / 2f, this.size.height / 2f)
                val radius = this.size.minDimension / 2f
                val trackStroke = Stroke(width = strokePx, cap = StrokeCap.Round)
                val glowStroke = Stroke(width = glowStrokePx, cap = StrokeCap.Round)
                val radialGlow = Brush.radialGradient(
                    colors = listOf(gaugeColor.copy(alpha = 0.22f), Color.Transparent),
                    center = center,
                    radius = radius,
                )
                val glowColor = gaugeColor.copy(alpha = 0.26f)

                onDrawBehind {
                    drawCircle(brush = radialGlow, radius = radius, center = center)
                    drawArc(
                        color = Hairline,
                        startAngle = 150f,
                        sweepAngle = 240f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = trackStroke,
                    )
                    val sweep = 240f * progressState.value
                    if (sweep > 0.5f) {
                        drawArc(
                            color = glowColor,
                            startAngle = 150f,
                            sweepAngle = sweep,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = glowStroke,
                        )
                        drawArc(
                            color = gaugeColor,
                            startAngle = 150f,
                            sweepAngle = sweep,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = trackStroke,
                        )
                    }
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(1.dp),
        ) {
            Text(
                text = pctText,
                color = Ink,
                fontFamily = Mono,
                fontWeight = FontWeight.Bold,
                fontSize = 20.sp,
            )
            Text(
                text = labelText,
                color = gaugeColor,
                fontFamily = Mono,
                fontWeight = FontWeight.Bold,
                fontSize = 9.5.sp,
                letterSpacing = 0.8.sp,
            )
        }
    }
}

private fun verdictColorFor(verdict: String): Color = when (verdict.lowercase(Locale.US)) {
    "safe" -> Safe
    "malicious" -> Danger
    else -> Caution
}
