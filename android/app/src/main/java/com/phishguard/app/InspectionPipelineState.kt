package com.phishguard.app

import java.util.Locale
import kotlin.math.roundToInt

enum class StepStatus {
    PENDING,
    ACTIVE,
    PASSED,
    FLAGGED,
    SKIPPED,
    ERROR,
}

data class PipelineStep(
    val stepNumber: Int,
    val title: String,
    val status: StepStatus,
    val subtitle: String? = null,
)

data class InspectionPipelineState(
    val steps: List<PipelineStep>,
    val headerText: String,
    val isRunning: Boolean = false,
    val isComplete: Boolean = false,
    val hasError: Boolean = false,
    val canRetry: Boolean = false,
)

object InspectionPipelineMapper {

    private val STEP_TITLES = listOf(
        "Connecting to PhishGuard Engine",
        "Trusted Allowlist Check",
        "Threat-Feed Blocklist (~391k hosts)",
        "27 Lexical Features & LightGBM Scoring",
        "SHAP Explainability Factor Ranking",
    )

    fun initialRunning(coldStartWarning: Boolean = false): InspectionPipelineState {
        val step1Subtitle = if (coldStartWarning) {
            "Waking up cloud server (cold start)..."
        } else {
            "Sending URL for inspection..."
        }
        return InspectionPipelineState(
            steps = listOf(
                step(1, StepStatus.ACTIVE, step1Subtitle),
                step(2, StepStatus.PENDING),
                step(3, StepStatus.PENDING),
                step(4, StepStatus.PENDING),
                step(5, StepStatus.PENDING),
            ),
            headerText = "Inspecting URL...",
            isRunning = true,
        )
    }

    fun fromResponse(response: CheckResponse): InspectionPipelineState {
        val latency = formatLatency(response.checkedMs)
        return when (response.source.lowercase(Locale.US)) {
            "allowlist" -> InspectionPipelineState(
                steps = listOf(
                    step(1, StepStatus.PASSED, "Connected"),
                    step(2, StepStatus.PASSED, "Matched — trusted site"),
                    step(3, StepStatus.SKIPPED, "Resolved early"),
                    step(4, StepStatus.SKIPPED, "Resolved early"),
                    step(5, StepStatus.SKIPPED, "Resolved early"),
                ),
                headerText = "Resolved via Allowlist • $latency",
                isComplete = true,
            )

            "blocklist" -> InspectionPipelineState(
                steps = listOf(
                    step(1, StepStatus.PASSED, "Connected"),
                    step(2, StepStatus.PASSED, "Not listed"),
                    step(3, StepStatus.FLAGGED, "Matched — known malicious host"),
                    step(4, StepStatus.SKIPPED, "Resolved early"),
                    step(5, StepStatus.SKIPPED, "Resolved early"),
                ),
                headerText = "Resolved via Blocklist • $latency",
                isComplete = true,
            )

            else -> {
                val modelStatus = if (response.verdict.equals("safe", ignoreCase = true)) {
                    StepStatus.PASSED
                } else {
                    StepStatus.FLAGGED
                }
                val scoreText = String.format(Locale.US, "%.3f", response.score)
                val factorCount = response.factors.orEmpty().size
                val factorText = if (factorCount == 1) {
                    "1 top risk factor identified"
                } else {
                    "$factorCount top risk factors identified"
                }
                InspectionPipelineState(
                    steps = listOf(
                        step(1, StepStatus.PASSED, "Connected"),
                        step(2, StepStatus.PASSED, "Not listed"),
                        step(3, StepStatus.PASSED, "Not listed"),
                        step(4, modelStatus, "Score $scoreText • $latency"),
                        step(5, StepStatus.PASSED, factorText),
                    ),
                    headerText = "Resolved via LightGBM • $latency",
                    isComplete = true,
                )
            }
        }
    }

    fun fromError(message: String): InspectionPipelineState = InspectionPipelineState(
        steps = listOf(
            step(1, StepStatus.ERROR, message),
            step(2, StepStatus.PENDING),
            step(3, StepStatus.PENDING),
            step(4, StepStatus.PENDING),
            step(5, StepStatus.PENDING),
        ),
        headerText = "Inspection failed",
        hasError = true,
        canRetry = true,
    )

    /**
     * Builds progressive reveal frames for the tiers that actually executed so even
     * fast ~50 ms responses visibly walk through the active pipeline before the
     * final state and verdict card appear.
     */
    fun buildRevealFrames(response: CheckResponse): List<InspectionPipelineState> {
        val finalState = fromResponse(response)
        val activeTiers = when (response.source.lowercase(Locale.US)) {
            "allowlist" -> 2
            "blocklist" -> 3
            else -> 5
        }
        val frames = mutableListOf<InspectionPipelineState>()
        for (activeStep in 2..activeTiers) {
            val steps = finalState.steps.mapIndexed { idx, finalStep ->
                val stepNum = idx + 1
                when {
                    stepNum < activeStep -> finalStep
                    stepNum == activeStep -> step(stepNum, StepStatus.ACTIVE, activeSubtitleFor(stepNum))
                    else -> step(stepNum, StepStatus.PENDING)
                }
            }
            frames += InspectionPipelineState(
                steps = steps,
                headerText = "Inspecting URL...",
                isRunning = true,
            )
        }
        frames += finalState
        return frames
    }

    private fun activeSubtitleFor(stepNumber: Int): String = when (stepNumber) {
        2 -> "Checking trusted domains..."
        3 -> "Scanning ~391k known malicious hosts..."
        4 -> "Extracting 27 URL features..."
        5 -> "Ranking SHAP risk factors..."
        else -> "Sending URL for inspection..."
    }

    private fun formatLatency(checkedMs: Double): String {
        val rounded = checkedMs.roundToInt()
        return if (rounded <= 0) "<1 ms" else "$rounded ms"
    }

    private fun step(number: Int, status: StepStatus, subtitle: String? = null) = PipelineStep(
        stepNumber = number,
        title = STEP_TITLES[number - 1],
        status = status,
        subtitle = subtitle,
    )
}
