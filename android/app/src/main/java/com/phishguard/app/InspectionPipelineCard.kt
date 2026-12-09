package com.phishguard.app

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val CheckIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "PipelineCheck",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    ).apply {
        path(fill = SolidColor(Color.Black)) {
            moveTo(9f, 16.17f)
            lineTo(4.83f, 12f)
            lineToRelative(-1.42f, 1.41f)
            lineTo(9f, 19f)
            lineTo(21f, 7f)
            lineToRelative(-1.41f, -1.41f)
            close()
        }
    }.build()
}

private val ShieldAlertIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "PipelineShieldAlert",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    ).apply {
        path(fill = SolidColor(Color.Black)) {
            moveTo(12f, 2f)
            lineTo(4f, 5f)
            verticalLineToRelative(6.09f)
            curveToRelative(0f, 5.05f, 3.41f, 9.76f, 8f, 10.91f)
            curveToRelative(4.59f, -1.15f, 8f, -5.86f, 8f, -10.91f)
            verticalLineTo(5f)
            lineToRelative(-8f, -3f)
            close()
            moveTo(13f, 16f)
            horizontalLineToRelative(-2f)
            verticalLineToRelative(-2f)
            horizontalLineToRelative(2f)
            verticalLineToRelative(2f)
            close()
            moveTo(13f, 12f)
            horizontalLineToRelative(-2f)
            verticalLineTo(7f)
            horizontalLineToRelative(2f)
            verticalLineToRelative(5f)
            close()
        }
    }.build()
}

private val ErrorCircleIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "PipelineError",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    ).apply {
        path(fill = SolidColor(Color.Black)) {
            moveTo(12f, 2f)
            curveTo(6.48f, 2f, 2f, 6.48f, 2f, 12f)
            reflectiveCurveToRelative(4.48f, 10f, 10f, 10f)
            reflectiveCurveToRelative(10f, -4.48f, 10f, -10f)
            reflectiveCurveTo(17.52f, 2f, 12f, 2f)
            close()
            moveTo(13f, 17f)
            horizontalLineToRelative(-2f)
            verticalLineToRelative(-2f)
            horizontalLineToRelative(2f)
            verticalLineToRelative(2f)
            close()
            moveTo(13f, 13f)
            horizontalLineToRelative(-2f)
            verticalLineTo(7f)
            horizontalLineToRelative(2f)
            verticalLineToRelative(6f)
            close()
        }
    }.build()
}

private val ChevronDownIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "PipelineChevronDown",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    ).apply {
        path(fill = SolidColor(Color.Black)) {
            moveTo(7.41f, 8.59f)
            lineTo(12f, 13.17f)
            lineToRelative(4.59f, -4.58f)
            lineTo(18f, 10f)
            lineToRelative(-6f, 6f)
            lineToRelative(-6f, -6f)
            close()
        }
    }.build()
}

@Composable
fun InspectionPipelineCard(
    state: InspectionPipelineState,
    onRetry: () -> Unit,
    isVerdictVisible: Boolean = false,
    modifier: Modifier = Modifier,
) {
    var expanded by rememberSaveable { mutableStateOf(true) }

    // Keep stepper open while checking/error; collapse into a compact telemetry bar on verdict.
    LaunchedEffect(state.isRunning, state.hasError, state.isComplete, isVerdictVisible) {
        when {
            state.isRunning || state.hasError -> expanded = true
            state.isComplete && isVerdictVisible -> expanded = false
        }
    }

    val hasFlagged = state.steps.any { it.status == StepStatus.FLAGGED }
    val statusColor = when {
        state.hasError || (state.isComplete && hasFlagged) -> Danger
        state.isComplete -> Safe
        else -> CyanAccent
    }
    val borderColor = when {
        state.hasError -> Danger.copy(alpha = 0.5f)
        state.isRunning -> CyanAccent.copy(alpha = 0.35f)
        else -> Hairline
    }
    // Deferred to graphicsLayer so rotating the chevron causes zero recomposition.
    val chevronRotationState = animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = tween(durationMillis = 220),
        label = "pipelineChevron",
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(CardShape)
            .background(SurfaceCard, CardShape)
            .border(BorderStroke(1.dp, borderColor), CardShape),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (state.isComplete) {
                        Modifier.clickable { expanded = !expanded }
                    } else {
                        Modifier
                    }
                )
                .padding(horizontal = 16.dp, vertical = if (state.isComplete && !expanded) 12.dp else 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (state.isRunning) {
                CircularProgressIndicator(
                    color = CyanAccent,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(14.dp),
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .background(statusColor, CircleShape),
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                if (!state.isComplete || expanded) {
                    Text(
                        text = "INSPECTION PIPELINE",
                        color = Muted,
                        fontFamily = Mono,
                        fontSize = 10.sp,
                        letterSpacing = 1.sp,
                        fontWeight = FontWeight.Medium,
                    )
                }
                Text(
                    text = state.headerText,
                    color = statusColor,
                    fontFamily = Mono,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                )
            }

            if (state.isComplete) {
                Row(
                    modifier = Modifier
                        .clip(PillShape)
                        .background(SurfaceInset, PillShape)
                        .border(BorderStroke(1.dp, Hairline), PillShape)
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = if (expanded) "Hide" else "Details",
                        color = CyanSoft,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                    )
                    Icon(
                        imageVector = ChevronDownIcon,
                        contentDescription = if (expanded) "Collapse pipeline details" else "Expand pipeline details",
                        tint = CyanSoft,
                        modifier = Modifier
                            .size(14.dp)
                            .graphicsLayer { rotationZ = chevronRotationState.value },
                    )
                }
            }
        }

        AnimatedVisibility(
            visible = expanded || !state.isComplete,
            enter = expandVertically(animationSpec = tween(250)) + fadeIn(animationSpec = tween(220)),
            exit = shrinkVertically(animationSpec = tween(250)) + fadeOut(animationSpec = tween(160)),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 14.dp, end = 14.dp, bottom = 14.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                state.steps.forEachIndexed { index, step ->
                    PipelineStepRow(
                        step = step,
                        isLast = index == state.steps.lastIndex,
                    )
                }

                if (state.canRetry && state.hasError) {
                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = onRetry,
                        shape = ControlShape,
                        border = BorderStroke(1.dp, CyanSoft.copy(alpha = 0.55f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = "Retry Scan",
                            color = CyanAccent,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PipelineStepRow(
    step: PipelineStep,
    isLast: Boolean,
) {
    val isActive = step.status == StepStatus.ACTIVE
    val titleColor = when (step.status) {
        StepStatus.PENDING, StepStatus.SKIPPED -> Muted
        StepStatus.FLAGGED, StepStatus.ERROR -> Danger
        StepStatus.ACTIVE -> CyanAccent
        StepStatus.PASSED -> Ink
    }
    val subtitleColor = when (step.status) {
        StepStatus.ERROR -> Danger
        StepStatus.FLAGGED -> Danger.copy(alpha = 0.9f)
        StepStatus.ACTIVE -> CyanSoft
        else -> Muted
    }

    val railTargetFraction = when (step.status) {
        StepStatus.PASSED, StepStatus.FLAGGED -> 1f
        StepStatus.ACTIVE -> 0.45f
        else -> 0f
    }
    // Deferred strictly into drawWithCache.onDrawBehind (zero layout or recomposition work).
    val railFillState = animateFloatAsState(
        targetValue = railTargetFraction,
        animationSpec = tween(durationMillis = 300, easing = FastOutSlowInEasing),
        label = "stepRailFill",
    )
    val activeRailColor = when (step.status) {
        StepStatus.PASSED -> Safe.copy(alpha = 0.7f)
        StepStatus.FLAGGED, StepStatus.ERROR -> Danger.copy(alpha = 0.7f)
        StepStatus.ACTIVE -> CyanAccent.copy(alpha = 0.7f)
        else -> Hairline
    }

    val rowModifier = if (isActive) {
        Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .clip(ControlShape)
            .background(SurfaceInset, ControlShape)
            .border(BorderStroke(1.dp, CyanAccent.copy(alpha = 0.45f)), ControlShape)
            .padding(horizontal = 8.dp, vertical = 8.dp)
    } else {
        Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .padding(horizontal = 8.dp)
    }

    Row(modifier = rowModifier) {
        Column(
            modifier = Modifier.width(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            StepNode(step.status)
            if (!isLast) {
                Box(
                    modifier = Modifier
                        .width(2.dp)
                        .weight(1f)
                        .drawWithCache {
                            onDrawBehind {
                                drawRect(color = Hairline, size = size)
                                val h = size.height * railFillState.value
                                if (h > 0f) {
                                    drawRect(
                                        color = activeRailColor,
                                        size = Size(size.width, h),
                                    )
                                }
                            }
                        },
                )
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .padding(start = 10.dp, bottom = if (isLast || isActive) 0.dp else 12.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = step.title,
                color = titleColor,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
            )
            step.subtitle?.takeIf { it.isNotBlank() }?.let { sub ->
                Text(
                    text = sub,
                    color = subtitleColor,
                    fontSize = 11.5.sp,
                    fontFamily = if (isActive) {
                        androidx.compose.ui.text.font.FontFamily.Default
                    } else {
                        Mono
                    },
                )
            }
        }
    }
}

@Composable
private fun StepNode(status: StepStatus) {
    Box(
        modifier = Modifier.size(20.dp),
        contentAlignment = Alignment.Center,
    ) {
        when (status) {
            StepStatus.ACTIVE -> CircularProgressIndicator(
                color = CyanAccent,
                strokeWidth = 2.dp,
                modifier = Modifier.size(16.dp),
            )
            StepStatus.PASSED -> Box(
                modifier = Modifier
                    .size(18.dp)
                    .background(Safe.copy(alpha = 0.16f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = CheckIcon,
                    contentDescription = "Passed",
                    tint = Safe,
                    modifier = Modifier.size(13.dp),
                )
            }
            StepStatus.FLAGGED -> Box(
                modifier = Modifier
                    .size(18.dp)
                    .background(Danger.copy(alpha = 0.16f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = ShieldAlertIcon,
                    contentDescription = "Flagged",
                    tint = Danger,
                    modifier = Modifier.size(13.dp),
                )
            }
            StepStatus.ERROR -> Icon(
                imageVector = ErrorCircleIcon,
                contentDescription = "Error",
                tint = Danger,
                modifier = Modifier.size(17.dp),
            )
            StepStatus.SKIPPED -> Box(
                modifier = Modifier
                    .width(10.dp)
                    .height(2.dp)
                    .background(Muted.copy(alpha = 0.45f)),
            )
            StepStatus.PENDING -> Box(
                modifier = Modifier
                    .size(10.dp)
                    .border(1.5.dp, Hairline, CircleShape),
            )
        }
    }
}
