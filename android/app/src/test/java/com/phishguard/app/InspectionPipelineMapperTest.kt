package com.phishguard.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class InspectionPipelineMapperTest {

    private fun response(
        source: String,
        verdict: String = "safe",
        score: Double = 0.0,
        checkedMs: Double = 42.0,
        factors: List<Factor>? = emptyList(),
    ) = CheckResponse(
        url = "https://example.com",
        host = "example.com",
        verdict = verdict,
        score = score,
        threshold = 0.758,
        factors = factors,
        impersonates = null,
        guidance = null,
        source = source,
        checkedMs = checkedMs,
    )

    @Test
    fun `maps allowlist match to early resolution`() {
        val state = InspectionPipelineMapper.fromResponse(
            response(source = "allowlist", verdict = "safe", score = 0.0, checkedMs = 1.0)
        )

        assertTrue(state.isComplete)
        assertFalse(state.hasError)
        assertEquals("Resolved via Allowlist • 1 ms", state.headerText)
        assertEquals(
            listOf(
                StepStatus.PASSED,
                StepStatus.PASSED,
                StepStatus.SKIPPED,
                StepStatus.SKIPPED,
                StepStatus.SKIPPED,
            ),
            state.steps.map { it.status },
        )
        assertEquals("Matched — trusted site", state.steps[1].subtitle)
        assertEquals("Resolved early", state.steps[2].subtitle)
        assertEquals("Resolved early", state.steps[3].subtitle)
        assertEquals("Resolved early", state.steps[4].subtitle)
    }

    @Test
    fun `maps blocklist match to flagged tier 3 and skipped tiers 4 and 5`() {
        val state = InspectionPipelineMapper.fromResponse(
            response(source = "blocklist", verdict = "malicious", score = 1.0, checkedMs = 3.0)
        )

        assertTrue(state.isComplete)
        assertEquals("Resolved via Blocklist • 3 ms", state.headerText)
        assertEquals(
            listOf(
                StepStatus.PASSED,
                StepStatus.PASSED,
                StepStatus.FLAGGED,
                StepStatus.SKIPPED,
                StepStatus.SKIPPED,
            ),
            state.steps.map { it.status },
        )
        assertEquals("Not listed", state.steps[1].subtitle)
        assertEquals("Matched — known malicious host", state.steps[2].subtitle)
        assertEquals("Resolved early", state.steps[3].subtitle)
        assertEquals("Resolved early", state.steps[4].subtitle)
    }

    @Test
    fun `maps ml safe verdict with all tiers passed`() {
        val state = InspectionPipelineMapper.fromResponse(
            response(
                source = "model",
                verdict = "safe",
                score = 0.123,
                checkedMs = 24.0,
                factors = emptyList(),
            )
        )

        assertTrue(state.isComplete)
        assertEquals("Resolved via LightGBM • 24 ms", state.headerText)
        assertEquals(
            listOf(
                StepStatus.PASSED,
                StepStatus.PASSED,
                StepStatus.PASSED,
                StepStatus.PASSED,
                StepStatus.PASSED,
            ),
            state.steps.map { it.status },
        )
        assertEquals("Score 0.123 • 24 ms", state.steps[3].subtitle)
        assertEquals("0 top risk factors identified", state.steps[4].subtitle)
    }

    @Test
    fun `maps ml caution verdict to flagged model scoring tier`() {
        val factors = listOf(
            Factor("path_length", "Long path", 1.0, 40.0),
            Factor("num_hyphens", "Many hyphens", 0.7, 3.0),
        )
        val state = InspectionPipelineMapper.fromResponse(
            response(
                source = "model",
                verdict = "caution",
                score = 0.615,
                checkedMs = 42.0,
                factors = factors,
            )
        )

        assertEquals("Resolved via LightGBM • 42 ms", state.headerText)
        assertEquals(StepStatus.FLAGGED, state.steps[3].status)
        assertEquals("Score 0.615 • 42 ms", state.steps[3].subtitle)
        assertEquals(StepStatus.PASSED, state.steps[4].status)
        assertEquals("2 top risk factors identified", state.steps[4].subtitle)
    }

    @Test
    fun `maps ml malicious verdict to flagged model scoring tier`() {
        val factors = listOf(
            Factor("suspicious_tld", "Suspicious domain ending", 1.0, 1.0),
        )
        val state = InspectionPipelineMapper.fromResponse(
            response(
                source = "model",
                verdict = "malicious",
                score = 0.992,
                checkedMs = 31.0,
                factors = factors,
            )
        )

        assertEquals(StepStatus.FLAGGED, state.steps[3].status)
        assertEquals("Score 0.992 • 31 ms", state.steps[3].subtitle)
        assertEquals(StepStatus.PASSED, state.steps[4].status)
        assertEquals("1 top risk factor identified", state.steps[4].subtitle)
    }

    @Test
    fun `maps network error to step 1 error and pending remaining steps`() {
        val state = InspectionPipelineMapper.fromError("Server unreachable — check connection.")

        assertTrue(state.hasError)
        assertTrue(state.canRetry)
        assertFalse(state.isComplete)
        assertEquals("Inspection failed", state.headerText)
        assertEquals(
            listOf(
                StepStatus.ERROR,
                StepStatus.PENDING,
                StepStatus.PENDING,
                StepStatus.PENDING,
                StepStatus.PENDING,
            ),
            state.steps.map { it.status },
        )
        assertEquals("Server unreachable — check connection.", state.steps[0].subtitle)
        assertNull(state.steps[1].subtitle)
    }
}
