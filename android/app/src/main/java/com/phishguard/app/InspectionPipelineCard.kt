package com.phishguard.app

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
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

@Composable
fun InspectionPipelineCard(
    state: InspectionPipelineState,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var expanded by rememberSaveable { mutableStateOf(true) }

    // Always re-expand when a new inspection starts or fails so the user sees active progress.
    LaunchedEffect(state.isRunning, state.hasError) {
        if (state.isRunning || state.hasError) {
            expanded = true
        }
    }

    val headerColor = when {
        state.hasError -> Danger
        state.isComplete && state.steps.any { it.status == StepStatus.FLAGGED } -> Danger
        state.isComplete -> Safe
        else -> Ink
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .border(BorderStroke(1.dp, Ink.copy(alpha = 0.2f)), Corner)
            .background(Color.White, Corner)
            .padding(16.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                MonoLabel("INSPECTION PIPELINE")
                Text(
                    text = state.headerText,
                    color = headerColor,
                    fontFamily = Mono,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                )
            }

            if (state.isComplete) {
                Text(
                    text = if (expanded) "HIDE" else "SHOW",
                    color = Muted,
                    fontFamily = Mono,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    letterSpacing = 1.sp,
                    modifier = Modifier
                        .border(BorderStroke(1.dp, Ink.copy(alpha = 0.18f)), Corner)
                        .clickable { expanded = !expanded }
                        .padding(horizontal = 8.dp, vertical = 5.dp),
                )
            }
        }

        AnimatedVisibility(
            visible = expanded || !state.isComplete,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut(),
        ) {
            Column(modifier = Modifier.padding(top = 14.dp)) {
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
                        shape = Corner,
                        border = BorderStroke(1.dp, Ink),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Retry", color = Ink, fontFamily = Mono, fontWeight = FontWeight.Bold)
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
    val titleColor = when (step.status) {
        StepStatus.PENDING, StepStatus.SKIPPED -> Muted
        StepStatus.FLAGGED, StepStatus.ERROR -> Danger
        StepStatus.ACTIVE, StepStatus.PASSED -> Ink
    }
    val subtitleColor = when (step.status) {
        StepStatus.ERROR -> Danger
        StepStatus.FLAGGED -> Danger.copy(alpha = 0.9f)
        else -> Muted
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min),
    ) {
        Column(
            modifier = Modifier.width(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            StepNode(step.status)
            if (!isLast) {
                val railColor = when (step.status) {
                    StepStatus.PASSED -> Safe.copy(alpha = 0.35f)
                    StepStatus.FLAGGED, StepStatus.ERROR -> Danger.copy(alpha = 0.3f)
                    else -> Ink.copy(alpha = 0.14f)
                }
                Box(
                    modifier = Modifier
                        .width(1.5.dp)
                        .weight(1f)
                        .background(railColor),
                )
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .padding(start = 10.dp, bottom = if (isLast) 0.dp else 12.dp),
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
                    fontSize = 12.sp,
                    fontFamily = if (step.status == StepStatus.ACTIVE) {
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
                color = Ink,
                strokeWidth = 2.dp,
                modifier = Modifier.size(16.dp),
            )
            StepStatus.PASSED -> Box(
                modifier = Modifier
                    .size(18.dp)
                    .background(Safe.copy(alpha = 0.12f), CircleShape),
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
                    .background(Danger.copy(alpha = 0.12f), CircleShape),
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
                    .border(1.5.dp, Muted.copy(alpha = 0.4f), CircleShape),
            )
        }
    }
}
