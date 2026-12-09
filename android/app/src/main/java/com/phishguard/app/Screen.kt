package com.phishguard.app

import android.content.ActivityNotFoundException
import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.util.Locale

internal val Corner = RoundedCornerShape(2.dp)

private val DownloadIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "ReportDownload",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    ).apply {
        path(fill = SolidColor(Color.Black)) {
            moveTo(5f, 20f)
            horizontalLineToRelative(14f)
            verticalLineToRelative(-2f)
            horizontalLineTo(5f)
            verticalLineToRelative(2f)
            close()
            moveTo(19f, 9f)
            horizontalLineToRelative(-4f)
            verticalLineTo(3f)
            horizontalLineTo(9f)
            verticalLineToRelative(6f)
            horizontalLineTo(5f)
            lineToRelative(7f, 7f)
            lineToRelative(7f, -7f)
            close()
        }
    }.build()
}

private val OpenInBrowserIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "OpenInBrowser",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    ).apply {
        path(fill = SolidColor(Color.Black)) {
            moveTo(19f, 19f)
            horizontalLineTo(5f)
            verticalLineTo(5f)
            horizontalLineToRelative(7f)
            verticalLineTo(3f)
            horizontalLineTo(5f)
            curveToRelative(-1.11f, 0f, -2f, 0.9f, -2f, 2f)
            verticalLineToRelative(14f)
            curveToRelative(0f, 1.1f, 0.89f, 2f, 2f, 2f)
            horizontalLineToRelative(14f)
            curveToRelative(1.1f, 0f, 2f, -0.9f, 2f, -2f)
            verticalLineToRelative(-7f)
            horizontalLineToRelative(-2f)
            verticalLineToRelative(7f)
            close()
            moveTo(14f, 3f)
            verticalLineToRelative(2f)
            horizontalLineToRelative(3.59f)
            lineToRelative(-9.83f, 9.83f)
            lineToRelative(1.41f, 1.41f)
            lineTo(19f, 6.41f)
            verticalLineTo(10f)
            horizontalLineToRelative(2f)
            verticalLineTo(3f)
            horizontalLineToRelative(-7f)
            close()
        }
    }.build()
}

@Composable
fun PhishGuardScreen(vm: CheckViewModel) {
    val state by vm.state.collectAsStateWithLifecycle()
    val input by vm.input.collectAsStateWithLifecycle()
    val inputError by vm.inputError.collectAsStateWithLifecycle()
    val pipeline by vm.pipeline.collectAsStateWithLifecycle()
    val gate by vm.gate.collectAsStateWithLifecycle()
    val loading = state is UiState.Loading
    val keyboard = LocalSoftwareKeyboardController.current
    val focus = LocalFocusManager.current
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var exportingReport by remember { mutableStateOf(false) }
    var pendingRedirect by remember { mutableStateOf<Pair<String, BrowserRedirectUiModel>?>(null) }

    LaunchedEffect(state) {
        if (state !is UiState.Success) {
            pendingRedirect = null
        }
    }

    val openExternally: (String) -> Unit = { targetUrl ->
        when (BrowserRedirectHelper.openUrl(context, targetUrl)) {
            BrowserRedirectResult.OpenedInChrome,
            is BrowserRedirectResult.OpenedInFallbackBrowser -> Unit
            BrowserRedirectResult.NoBrowserAvailable -> {
                scope.launch { snackbarHostState.showSnackbar("No external browser installed") }
            }
            BrowserRedirectResult.InvalidUrl -> {
                scope.launch { snackbarHostState.showSnackbar("Unable to open invalid URL") }
            }
        }
    }

    // Close the keyboard on submit so it doesn't cover the result or pan the header away.
    val submit = {
        keyboard?.hide()
        focus.clearFocus()
        vm.check()
    }

    pendingRedirect?.let { (targetUrl, policy) ->
        val isMalicious = policy.tier == RedirectVerdictTier.MALICIOUS
        AlertDialog(
            onDismissRequest = { pendingRedirect = null },
            containerColor = Color.White,
            shape = Corner,
            title = {
                Text(
                    text = policy.dialogTitle ?: "Open Link?",
                    fontFamily = Mono,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = if (isMalicious) Danger else Caution,
                )
            },
            text = {
                Text(
                    text = policy.dialogMessage ?: "",
                    color = Ink,
                    fontSize = 14.sp,
                )
            },
            dismissButton = {
                Button(
                    onClick = { pendingRedirect = null },
                    shape = Corner,
                    elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Ink, contentColor = Paper),
                ) {
                    Text(policy.cancelLabel, fontFamily = Mono, fontWeight = FontWeight.Bold)
                }
            },
            confirmButton = {
                OutlinedButton(
                    onClick = {
                        pendingRedirect = null
                        openExternally(targetUrl)
                    },
                    shape = Corner,
                    border = BorderStroke(1.dp, if (isMalicious) Danger else Ink.copy(alpha = 0.45f)),
                ) {
                    Text(
                        text = policy.confirmLabel,
                        color = if (isMalicious) Danger else Ink,
                        fontFamily = Mono,
                        fontWeight = FontWeight.Bold,
                    )
                }
            },
        )
    }

    Scaffold(
        containerColor = Paper,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
    ) { innerPadding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            UrlInputCard(
                value = input,
                onValueChange = vm::onInputChange,
                onClear = vm::clearInput,
                onCheck = submit,
                isLoading = loading,
                errorMessage = inputError,
            )

            pipeline?.let { p ->
                InspectionPipelineCard(
                    state = p,
                    onRetry = vm::retry,
                )
            }

            when (val s = state) {
                UiState.Idle -> Text(
                    "Paste a link above, or share one to PhishGuard from any app " +
                        "(\"Check this link\"). Only the address is analysed — the page is never opened.",
                    color = Muted, fontSize = 13.sp,
                )
                UiState.Loading -> if (pipeline == null) LoadingIndicator()
                is UiState.Success -> ResultCard(
                    r = s.result,
                    isExportingReport = exportingReport,
                    onDownloadReport = {
                        if (exportingReport) return@ResultCard
                        scope.launch {
                            exportingReport = true
                            val outcome = try {
                                ReportDownloader.saveReport(context.applicationContext, s.result)
                            } finally {
                                exportingReport = false
                            }
                            when (outcome) {
                                is ReportDownloadResult.Success -> {
                                    if (outcome.uri != null) {
                                        val snackResult = snackbarHostState.showSnackbar(
                                            message = "Saved ${outcome.fileName}",
                                            actionLabel = "Open",
                                            duration = SnackbarDuration.Long,
                                        )
                                        if (snackResult == SnackbarResult.ActionPerformed) {
                                            val viewIntent = Intent(Intent.ACTION_VIEW).apply {
                                                setDataAndType(outcome.uri, "application/pdf")
                                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                            }
                                            try {
                                                context.startActivity(viewIntent)
                                            } catch (_: ActivityNotFoundException) {
                                                snackbarHostState.showSnackbar("No PDF viewer installed")
                                            }
                                        }
                                    } else {
                                        snackbarHostState.showSnackbar(
                                            message = "Saved ${outcome.fileName} to ${outcome.savedLocation}",
                                            duration = SnackbarDuration.Long,
                                        )
                                    }
                                }
                                is ReportDownloadResult.Failure -> {
                                    snackbarHostState.showSnackbar("Export failed: ${outcome.message}")
                                }
                            }
                        }
                    },
                    onOpenInChrome = {
                        val policy = BrowserRedirectPolicy.fromResponse(s.result)
                        if (policy.requiresConfirmation) {
                            pendingRedirect = s.result.url to policy
                        } else {
                            openExternally(s.result.url)
                        }
                    },
                ) { GateActions(gate, vm) }
                is UiState.Error -> ErrorBox(
                    s.message, onRetry = vm::retry, onReset = vm::reset,
                    gate = gate?.takeIf { it.status == Gate.Status.PENDING },
                    onOpenAnyway = vm::openAnyway, onDontOpen = vm::dontOpen,
                )
            }
        }
    }
}

@Composable
private fun CheckAnotherButton(onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
        shape = Corner,
        border = BorderStroke(1.dp, Ink),
    ) { Text("Check another link", color = Ink, fontFamily = Mono) }
}

/** The explicit choice for a held link: "Don't open" is the safe default. */
@Composable
private fun OpenChoice(onDontOpen: () -> Unit, onOpenAnyway: () -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(
            onClick = onDontOpen, modifier = Modifier.weight(1f), shape = Corner,
            colors = ButtonDefaults.buttonColors(containerColor = Ink, contentColor = Paper),
            elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp),
        ) { Text("Don't open", fontFamily = Mono, fontWeight = FontWeight.Bold) }
        OutlinedButton(
            onClick = onOpenAnyway, modifier = Modifier.weight(1f), shape = Corner,
            border = BorderStroke(1.dp, Danger),
        ) { Text("Open anyway", color = Danger, fontFamily = Mono) }
    }
}

/** Bottom of the result card: plain "check another", or the safety-gate state. */
@Composable
private fun GateActions(gate: Gate?, vm: CheckViewModel) {
    when (gate?.status) {
        null -> CheckAnotherButton(vm::reset)
        Gate.Status.OPENING -> Text("Checked — safe. Opening in your browser…",
            color = Safe, fontFamily = Mono, fontWeight = FontWeight.Bold, fontSize = 13.sp)
        Gate.Status.PENDING -> {
            Text("This link has NOT been opened.", color = Ink,
                fontWeight = FontWeight.Bold, fontSize = 14.sp)
            OpenChoice(onDontOpen = vm::dontOpen, onOpenAnyway = vm::openAnyway)
        }
        Gate.Status.OPENED -> {
            MonoLabel("OPENED IN YOUR BROWSER")
            CheckAnotherButton(vm::reset)
        }
        Gate.Status.DECLINED -> {
            MonoLabel("LINK NOT OPENED")
            CheckAnotherButton(vm::reset)
        }
    }
}

/** Spinner; after 5 s explains that the hosted server may be waking up (up to ~60 s). */
@Composable
private fun LoadingIndicator() {
    var slow by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { delay(5_000); slow = true }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            CircularProgressIndicator(color = Ink, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
            MonoLabel("INSPECTING…")
        }
        if (slow) {
            Text("Waking up the server. The first check after a quiet spell can take up to a minute.",
                color = Muted, fontSize = 13.sp)
        }
    }
}

@Composable
internal fun MonoLabel(text: String) {
    Text(text, color = Muted, fontFamily = Mono, fontSize = 11.sp, letterSpacing = 1.sp,
        fontWeight = FontWeight.Medium)
}

private data class VerdictStyle(val word: String, val color: Color)

private fun styleFor(verdict: String) = when (verdict.lowercase()) {
    "safe" -> VerdictStyle("CLEAR", Safe)
    "malicious" -> VerdictStyle("MALICIOUS", Danger)
    else -> VerdictStyle("CAUTION", Caution)
}

/** Verdict report card; [actions] renders the buttons at the bottom. */
@Composable
internal fun ResultCard(
    r: CheckResponse,
    isExportingReport: Boolean = false,
    onDownloadReport: () -> Unit = {},
    onOpenInChrome: () -> Unit = {},
    actions: @Composable ColumnScope.() -> Unit,
) {
    val style = styleFor(r.verdict)
    val redirectPolicy = BrowserRedirectPolicy.fromResponse(r)
    Row(
        Modifier.fillMaxWidth().height(IntrinsicSize.Min)
            .border(BorderStroke(1.dp, Ink.copy(alpha = 0.2f)), Corner)
            .background(Color.White, Corner),
    ) {
        // Status stripe
        Box(Modifier.width(8.dp).fillMaxHeight().background(style.color))

        Column(
            Modifier.weight(1f).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(style.word, color = style.color, fontFamily = Mono,
                fontWeight = FontWeight.Bold, fontSize = 30.sp, letterSpacing = 1.sp)
            r.host?.takeIf { it.isNotBlank() }?.let {
                Text(it, color = Muted, fontFamily = Mono, fontSize = 12.sp)
            }
            val summary = r.guidance ?: if (r.verdict.equals("safe", ignoreCase = true))
                "No phishing signals strong enough to warn about." else null
            summary?.let { Text(it, fontSize = 15.sp, color = Ink) }

            MonoLabel(
                "SCORE ${String.format(Locale.US, "%.3f", r.score)}  ·  " +
                    "SOURCE ${r.source.uppercase()}  ·  " +
                    "${String.format(Locale.US, "%.0f", r.checkedMs)} MS"
            )

            r.impersonates?.takeIf { it.isNotBlank() }?.let { brand ->
                val name = brand.replaceFirstChar { it.titlecase(Locale.getDefault()) }
                Text("Appears to imitate $name", color = Danger, fontWeight = FontWeight.Bold,
                    fontSize = 14.sp)
            }

            val factors = r.factors.orEmpty()
            val isSafe = r.verdict.equals("safe", ignoreCase = true)
            if (factors.isNotEmpty()) {
                Spacer(Modifier.height(4.dp))
                if (isSafe) {
                    // A CLEAR verdict must not read as "flagged": neutral header, muted bars.
                    MonoLabel("MINOR SIGNALS CONSIDERED")
                    Text("None of these crossed the warning threshold.",
                        color = Muted, fontSize = 12.sp)
                    factors.forEach { FactorBar(it, Muted.copy(alpha = 0.6f)) }
                } else {
                    MonoLabel("WHY THIS VERDICT")
                    factors.forEach { FactorBar(it, style.color) }
                }
            }

            // Verdict-aware external browser redirect + PDF report export row.
            BoxWithConstraints(
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
            ) {
                val sideBySide = maxWidth >= 280.dp
                if (sideBySide) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        DownloadReportButton(
                            isExporting = isExportingReport,
                            onClick = onDownloadReport,
                            modifier = Modifier.weight(1f),
                        )
                        OpenInChromeButton(
                            policy = redirectPolicy,
                            onClick = onOpenInChrome,
                            modifier = Modifier.weight(1f),
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        DownloadReportButton(
                            isExporting = isExportingReport,
                            onClick = onDownloadReport,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        OpenInChromeButton(
                            policy = redirectPolicy,
                            onClick = onOpenInChrome,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }

            actions()
        }
    }
}

@Composable
private fun DownloadReportButton(
    isExporting: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    OutlinedButton(
        onClick = onClick,
        enabled = !isExporting,
        modifier = modifier,
        shape = Corner,
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
        border = BorderStroke(1.dp, Ink.copy(alpha = 0.45f)),
    ) {
        if (isExporting) {
            CircularProgressIndicator(
                modifier = Modifier.size(15.dp),
                strokeWidth = 2.dp,
                color = Ink,
            )
            Spacer(Modifier.width(6.dp))
            Text(
                "Exporting…",
                color = Ink,
                fontFamily = Mono,
                fontSize = 11.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        } else {
            Icon(
                imageVector = DownloadIcon,
                contentDescription = null,
                tint = Ink,
                modifier = Modifier.size(15.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text(
                "Download Report",
                color = Ink,
                fontFamily = Mono,
                fontWeight = FontWeight.Bold,
                fontSize = 11.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun OpenInChromeButton(
    policy: BrowserRedirectUiModel,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp)
    when (policy.tier) {
        RedirectVerdictTier.SAFE -> Button(
            onClick = onClick,
            modifier = modifier,
            shape = Corner,
            contentPadding = contentPadding,
            elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Safe, contentColor = Paper),
        ) {
            Icon(
                imageVector = OpenInBrowserIcon,
                contentDescription = null,
                tint = Paper,
                modifier = Modifier.size(15.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text(
                policy.buttonLabel,
                color = Paper,
                fontFamily = Mono,
                fontWeight = FontWeight.Bold,
                fontSize = 11.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        RedirectVerdictTier.CAUTION -> OutlinedButton(
            onClick = onClick,
            modifier = modifier,
            shape = Corner,
            contentPadding = contentPadding,
            border = BorderStroke(1.dp, Caution),
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = Caution.copy(alpha = 0.12f),
                contentColor = Ink,
            ),
        ) {
            Icon(
                imageVector = OpenInBrowserIcon,
                contentDescription = null,
                tint = Caution,
                modifier = Modifier.size(15.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text(
                policy.buttonLabel,
                color = Ink,
                fontFamily = Mono,
                fontWeight = FontWeight.Bold,
                fontSize = 11.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        RedirectVerdictTier.MALICIOUS -> OutlinedButton(
            onClick = onClick,
            modifier = modifier,
            shape = Corner,
            contentPadding = contentPadding,
            border = BorderStroke(1.dp, Danger.copy(alpha = 0.65f)),
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = Color.Transparent,
                contentColor = Danger,
            ),
        ) {
            Icon(
                imageVector = OpenInBrowserIcon,
                contentDescription = null,
                tint = Danger,
                modifier = Modifier.size(15.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text(
                policy.buttonLabel,
                color = Danger,
                fontFamily = Mono,
                fontWeight = FontWeight.Bold,
                fontSize = 11.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun FactorBar(f: Factor, color: Color) {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(f.label, fontSize = 13.sp, color = Ink)
        Box(Modifier.fillMaxWidth().height(8.dp).background(Ink.copy(alpha = 0.08f))) {
            Box(
                Modifier.fillMaxWidth(f.weight.toFloat().coerceIn(0f, 1f))
                    .fillMaxHeight().background(color)
            )
        }
    }
}

@Composable
private fun ErrorBox(
    message: String, onRetry: () -> Unit, onReset: () -> Unit,
    gate: Gate? = null, onOpenAnyway: () -> Unit = {}, onDontOpen: () -> Unit = {},
) {
    Column(
        Modifier.fillMaxWidth()
            .border(BorderStroke(1.dp, Danger), Corner)
            .background(Danger.copy(alpha = 0.06f), Corner)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text("COULDN'T CHECK THIS LINK", color = Danger, fontFamily = Mono,
            fontWeight = FontWeight.Bold, fontSize = 13.sp, letterSpacing = 1.sp)
        Text(message, fontSize = 13.sp, color = Ink)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = onRetry, shape = Corner,
                colors = ButtonDefaults.buttonColors(containerColor = Ink, contentColor = Paper),
                elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp),
            ) { Text("Retry", fontFamily = Mono) }
            if (gate == null) {
                OutlinedButton(onClick = onReset, shape = Corner, border = BorderStroke(1.dp, Ink)) {
                    Text("Check another link", color = Ink, fontFamily = Mono)
                }
            }
        }
        if (gate != null) {
            // Unverified link: never redirect silently; the user decides.
            Text("This link could not be checked and has NOT been opened.",
                fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Ink)
            OpenChoice(onDontOpen = onDontOpen, onOpenAnyway = onOpenAnyway)
        }
    }
}
