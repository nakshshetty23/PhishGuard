package com.phishguard.app

import android.content.ActivityNotFoundException
import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import java.util.Locale

internal val Corner = RoundedCornerShape(10.dp)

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

private val AlertWarningIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "ImpersonationAlert",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    ).apply {
        path(fill = SolidColor(Color.Black)) {
            moveTo(1f, 21f)
            horizontalLineToRelative(22f)
            lineTo(12f, 2f)
            lineTo(1f, 21f)
            close()
            moveTo(13f, 18f)
            horizontalLineToRelative(-2f)
            verticalLineToRelative(-2f)
            horizontalLineToRelative(2f)
            verticalLineToRelative(2f)
            close()
            moveTo(13f, 14f)
            horizontalLineToRelative(-2f)
            verticalLineToRelative(-4f)
            horizontalLineToRelative(2f)
            verticalLineToRelative(4f)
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
    var browserPicker by remember { mutableStateOf<Pair<String, List<BrowserTarget>>?>(null) }

    LaunchedEffect(state) {
        if (state !is UiState.Success) {
            pendingRedirect = null
            browserPicker = null
        }
    }

    val openExternally: (String) -> Unit = { targetUrl ->
        if (!BrowserRedirectHelper.isValidWebUrl(targetUrl)) {
            scope.launch { snackbarHostState.showSnackbar("Unable to open invalid URL") }
        } else {
            val browsers = BrowserRedirectHelper.getAvailableBrowsers(context, targetUrl)
            if (browsers.isEmpty()) {
                scope.launch { snackbarHostState.showSnackbar("No external browser installed") }
            } else {
                browserPicker = targetUrl to browsers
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
            containerColor = SurfaceCard,
            shape = CardShape,
            title = {
                Text(
                    text = policy.dialogTitle ?: "Open Link?",
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp,
                    color = if (isMalicious) Danger else Caution,
                )
            },
            text = {
                Text(
                    text = policy.dialogMessage ?: "",
                    color = Ink,
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                )
            },
            dismissButton = {
                Button(
                    onClick = { pendingRedirect = null },
                    shape = ControlShape,
                    elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CyanAccent,
                        contentColor = Color(0xFF04121B),
                    ),
                ) {
                    Text(policy.cancelLabel, fontWeight = FontWeight.Bold)
                }
            },
            confirmButton = {
                OutlinedButton(
                    onClick = {
                        pendingRedirect = null
                        openExternally(targetUrl)
                    },
                    shape = ControlShape,
                    border = BorderStroke(1.dp, if (isMalicious) Danger else Hairline),
                ) {
                    Text(
                        text = policy.confirmLabel,
                        color = if (isMalicious) Danger else Ink,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            },
        )
    }

    browserPicker?.let { (targetUrl, browsers) ->
        BrowserPickerSheet(
            url = targetUrl,
            browsers = browsers,
            onDismiss = { browserPicker = null },
            onSelect = { target ->
                browserPicker = null
                when (BrowserRedirectHelper.openInSpecificBrowser(context, targetUrl, target)) {
                    BrowserRedirectResult.Launched -> Unit
                    BrowserRedirectResult.NoBrowserAvailable -> {
                        scope.launch { snackbarHostState.showSnackbar("No external browser installed") }
                    }
                    BrowserRedirectResult.InvalidUrl -> {
                        scope.launch { snackbarHostState.showSnackbar("Unable to open invalid URL") }
                    }
                }
            },
        )
    }

    Scaffold(
        containerColor = Paper,
        snackbarHost = {
            SnackbarHost(hostState = snackbarHostState) { data ->
                Snackbar(
                    snackbarData = data,
                    containerColor = SurfaceCard,
                    contentColor = Ink,
                    actionColor = CyanAccent,
                    shape = ControlShape,
                )
            }
        },
    ) { innerPadding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            UrlInputCard(
                value = input,
                onValueChange = vm::onInputChange,
                onClear = vm::clearInput,
                onCheck = submit,
                isLoading = loading,
                errorMessage = inputError,
            )

            if (state is UiState.Loading) {
                val targetHost = ReportFileHelper.extractHost(input).ifBlank { input.trim() }
                ScannerAnimationCard(mode = ScannerMode.Scanning(targetHost))
            }

            pipeline?.let { p ->
                InspectionPipelineCard(
                    state = p,
                    onRetry = vm::retry,
                    isVerdictVisible = state is UiState.Success,
                )
            }

            when (val s = state) {
                UiState.Idle -> ScannerAnimationCard(
                    mode = ScannerMode.Idle,
                    onSelectSampleUrl = vm::onInputChange,
                )
                UiState.Loading -> Unit
                is UiState.Success -> {
                    var visible by remember(s.result) { mutableStateOf(false) }
                    LaunchedEffect(s.result) { visible = true }
                    AnimatedVisibility(
                        visible = visible,
                        enter = fadeIn(tween(280)) + slideInVertically(tween(300)) { it / 10 },
                    ) {
                        ResultCard(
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
                    }
                }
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
        modifier = Modifier.fillMaxWidth().padding(top = 2.dp).height(44.dp),
        shape = ControlShape,
        border = BorderStroke(1.dp, Hairline),
    ) { Text("Check another link", color = Muted, fontWeight = FontWeight.Medium, fontSize = 13.sp) }
}

/** The explicit choice for a held link: "Don't open" is the safe default. */
@Composable
private fun OpenChoice(onDontOpen: () -> Unit, onOpenAnyway: () -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(
            onClick = onDontOpen, modifier = Modifier.weight(1f), shape = ControlShape,
            colors = ButtonDefaults.buttonColors(
                containerColor = CyanAccent,
                contentColor = Color(0xFF04121B),
            ),
            elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp),
        ) { Text("Don't open", fontWeight = FontWeight.Bold) }
        OutlinedButton(
            onClick = onOpenAnyway, modifier = Modifier.weight(1f), shape = ControlShape,
            border = BorderStroke(1.dp, Danger),
        ) { Text("Open anyway", color = Danger, fontWeight = FontWeight.SemiBold) }
    }
}

/** Bottom of the result card: plain "check another", or the safety-gate state. */
@Composable
private fun GateActions(gate: Gate?, vm: CheckViewModel) {
    when (gate?.status) {
        null -> CheckAnotherButton(vm::reset)
        Gate.Status.OPENING -> Text(
            "Checked — safe. Opening in your browser…",
            color = Safe, fontFamily = Mono, fontWeight = FontWeight.Bold, fontSize = 13.sp,
        )
        Gate.Status.PENDING -> {
            Text(
                "This link has NOT been opened.",
                color = Ink, fontWeight = FontWeight.Bold, fontSize = 14.sp,
            )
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

@Composable
internal fun MonoLabel(text: String) {
    Text(
        text, color = Muted, fontFamily = Mono, fontSize = 10.5.sp, letterSpacing = 1.sp,
        fontWeight = FontWeight.SemiBold,
    )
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
    onDownloadReport: (() -> Unit)? = null,
    onOpenInChrome: (() -> Unit)? = null,
    actions: @Composable ColumnScope.() -> Unit,
) {
    val style = styleFor(r.verdict)
    val redirectPolicy = BrowserRedirectPolicy.fromResponse(r)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(CardShape)
            .background(SurfaceCard, CardShape)
            .drawBehind {
                drawRect(
                    color = style.color,
                    size = Size(5.dp.toPx(), size.height),
                )
            }
            .border(BorderStroke(1.dp, Hairline), CardShape)
            .padding(start = 21.dp, top = 16.dp, end = 16.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Animated Risk Score arc gauge alongside verdict pill and telemetry
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            RiskGaugeArc(
                score = r.score,
                verdict = r.verdict,
                size = 96.dp,
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .clip(PillShape)
                        .background(style.color.copy(alpha = 0.14f), PillShape)
                        .border(BorderStroke(1.dp, style.color.copy(alpha = 0.45f)), PillShape)
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = style.word,
                        color = style.color,
                        fontFamily = Mono,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        letterSpacing = 1.sp,
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    TelemetryChip(
                        label = r.source.uppercase(),
                        accent = CyanSoft,
                    )
                    TelemetryChip(
                        label = ReportFileHelper.formatLatencyMs(r.checkedMs),
                        accent = Muted,
                    )
                }

                Text(
                    text = "SCORE ${String.format(Locale.US, "%.3f", r.score)}",
                    color = Muted,
                    fontFamily = Mono,
                    fontSize = 11.sp,
                )
            }
        }

        val displayUrl = r.url.ifBlank { r.host.orEmpty() }
        if (displayUrl.isNotBlank()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(ControlShape)
                    .background(SurfaceInset, ControlShape)
                    .border(BorderStroke(1.dp, Hairline), ControlShape)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
            ) {
                Text(
                    text = displayUrl,
                    color = Ink,
                    fontFamily = Mono,
                    fontSize = 12.sp,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        val summary = r.guidance ?: if (r.verdict.equals("safe", ignoreCase = true))
            "No phishing signals strong enough to warn about." else null
        summary?.let {
            Text(
                text = it,
                fontSize = 14.sp,
                lineHeight = 20.sp,
                color = Ink,
            )
        }

        r.impersonates?.takeIf { it.isNotBlank() }?.let { brand ->
            val name = brand.replaceFirstChar { it.titlecase(Locale.getDefault()) }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(ControlShape)
                    .background(Danger.copy(alpha = 0.12f), ControlShape)
                    .border(BorderStroke(1.dp, Danger.copy(alpha = 0.5f)), ControlShape)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    imageVector = AlertWarningIcon,
                    contentDescription = "Warning",
                    tint = Danger,
                    modifier = Modifier.size(20.dp),
                )
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Brand Impersonation Alert",
                        color = Danger,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                    )
                    Text(
                        text = "Appears to imitate $name without matching its official domain.",
                        color = Ink,
                        fontSize = 12.5.sp,
                    )
                }
            }
        }

        val factors = r.factors.orEmpty()
        val isSafe = r.verdict.equals("safe", ignoreCase = true)
        if (factors.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                if (isSafe) {
                    MonoLabel("MINOR SIGNALS CONSIDERED")
                    Text(
                        "None of these crossed the warning threshold.",
                        color = Muted,
                        fontSize = 12.sp,
                    )
                    factors.forEach { factor ->
                        FactorBar(factor, Muted)
                    }
                } else {
                    MonoLabel("WHY THIS VERDICT")
                    factors.forEach { factor ->
                        FactorBar(factor, style.color)
                    }
                }
            }
        }

        if (onDownloadReport != null || onOpenInChrome != null) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (onDownloadReport != null) {
                    DownloadReportButton(
                        isExporting = isExportingReport,
                        onClick = onDownloadReport,
                        modifier = Modifier.weight(1f),
                    )
                }
                if (onOpenInChrome != null) {
                    OpenInChromeButton(
                        policy = redirectPolicy,
                        onClick = onOpenInChrome,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        actions()
    }
}

@Composable
private fun TelemetryChip(
    label: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .clip(PillShape)
            .background(SurfaceInset, PillShape)
            .border(BorderStroke(1.dp, Hairline), PillShape)
            .padding(horizontal = 9.dp, vertical = 4.dp),
    ) {
        Text(
            text = label,
            color = accent,
            fontFamily = Mono,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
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
        modifier = modifier.height(48.dp),
        shape = ControlShape,
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
        border = BorderStroke(1.dp, CyanSoft.copy(alpha = 0.45f)),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = CyanAccent.copy(alpha = 0.08f),
            contentColor = Ink,
        ),
    ) {
        if (isExporting) {
            CircularProgressIndicator(
                modifier = Modifier.size(16.dp),
                strokeWidth = 2.dp,
                color = CyanAccent,
            )
            Spacer(Modifier.width(6.dp))
            Text(
                "Saving…",
                color = Ink,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        } else {
            Icon(
                imageVector = DownloadIcon,
                contentDescription = null,
                tint = CyanSoft,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text(
                "Save PDF",
                color = Ink,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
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
    val label = policy.buttonLabel
    val contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
    when (policy.tier) {
        RedirectVerdictTier.SAFE -> Button(
            onClick = onClick,
            modifier = modifier.height(48.dp),
            shape = ControlShape,
            contentPadding = contentPadding,
            elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = Safe,
                contentColor = Color(0xFF04140D),
            ),
        ) {
            Icon(
                imageVector = OpenInBrowserIcon,
                contentDescription = null,
                tint = Color(0xFF04140D),
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text(
                label,
                color = Color(0xFF04140D),
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        RedirectVerdictTier.CAUTION -> OutlinedButton(
            onClick = onClick,
            modifier = modifier.height(48.dp),
            shape = ControlShape,
            contentPadding = contentPadding,
            border = BorderStroke(1.dp, Caution),
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = Caution.copy(alpha = 0.16f),
                contentColor = Caution,
            ),
        ) {
            Icon(
                imageVector = OpenInBrowserIcon,
                contentDescription = null,
                tint = Caution,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text(
                label,
                color = Ink,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        RedirectVerdictTier.MALICIOUS -> OutlinedButton(
            onClick = onClick,
            modifier = modifier.height(48.dp),
            shape = ControlShape,
            contentPadding = contentPadding,
            border = BorderStroke(1.dp, Danger.copy(alpha = 0.65f)),
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = Danger.copy(alpha = 0.10f),
                contentColor = Danger,
            ),
        ) {
            Icon(
                imageVector = OpenInBrowserIcon,
                contentDescription = null,
                tint = Danger,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text(
                label,
                color = Danger,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun FactorBar(f: Factor, color: Color) {
    val targetFraction = f.weight.toFloat().coerceIn(0f, 1f)
    var target by remember(f.feature, targetFraction) { mutableFloatStateOf(0f) }
    LaunchedEffect(f.feature, targetFraction) {
        target = targetFraction
    }
    // Deferred strictly into drawWithCache.onDrawBehind (zero layout or recomposition work).
    val fillFractionState = animateFloatAsState(
        targetValue = target,
        animationSpec = tween(durationMillis = 400, easing = FastOutSlowInEasing),
        label = "shapBarFill",
    )

    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = f.label,
                fontSize = 13.sp,
                color = Ink,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = String.format(Locale.US, "%.2f", targetFraction),
                fontFamily = Mono,
                fontSize = 11.sp,
                color = Muted,
            )
        }
        Box(
            Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(PillShape)
                .background(SurfaceInset)
                .drawWithCache {
                    val gradientBrush = Brush.horizontalGradient(
                        colors = listOf(color.copy(alpha = 0.65f), color),
                    )
                    val cornerRadius = CornerRadius(size.height / 2f, size.height / 2f)
                    onDrawBehind {
                        val width = size.width * fillFractionState.value
                        if (width > 0f) {
                            drawRoundRect(
                                brush = gradientBrush,
                                size = Size(width, size.height),
                                cornerRadius = cornerRadius,
                            )
                        }
                    }
                },
        )
    }
}

@Composable
private fun ErrorBox(
    message: String, onRetry: () -> Unit, onReset: () -> Unit,
    gate: Gate? = null, onOpenAnyway: () -> Unit = {}, onDontOpen: () -> Unit = {},
) {
    Column(
        Modifier.fillMaxWidth()
            .clip(CardShape)
            .background(Danger.copy(alpha = 0.09f), CardShape)
            .border(BorderStroke(1.dp, Danger.copy(alpha = 0.55f)), CardShape)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            "Couldn't Check This Link",
            color = Danger,
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp,
        )
        Text(message, fontSize = 13.sp, color = Ink, lineHeight = 18.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = onRetry,
                shape = ControlShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = CyanAccent,
                    contentColor = Color(0xFF04121B),
                ),
                elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp),
            ) { Text("Retry", fontWeight = FontWeight.Bold, fontSize = 13.sp) }
            if (gate == null) {
                OutlinedButton(
                    onClick = onReset,
                    shape = ControlShape,
                    border = BorderStroke(1.dp, Hairline),
                ) {
                    Text("Check another link", color = Ink, fontWeight = FontWeight.Medium, fontSize = 13.sp)
                }
            }
        }
        if (gate != null) {
            Text(
                "This link could not be checked and has NOT been opened.",
                fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Ink,
            )
            OpenChoice(onDontOpen = onDontOpen, onOpenAnyway = onOpenAnyway)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BrowserPickerSheet(
    url: String,
    browsers: List<BrowserTarget>,
    onDismiss: () -> Unit,
    onSelect: (BrowserTarget) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = SurfaceCard,
        contentColor = Ink,
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
        dragHandle = { BottomSheetDefaults.DragHandle(color = Muted.copy(alpha = 0.45f)) },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = "Open link with",
                color = Ink,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(ControlShape)
                    .background(SurfaceInset, ControlShape)
                    .border(BorderStroke(1.dp, Hairline), ControlShape)
                    .padding(horizontal = 12.dp, vertical = 9.dp),
            ) {
                Text(
                    text = url,
                    color = CyanSoft,
                    fontFamily = Mono,
                    fontSize = 11.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                browsers.forEach { target ->
                    BrowserPickerRow(target = target, onClick = { onSelect(target) })
                }
            }
        }
    }
}

@Composable
private fun BrowserPickerRow(
    target: BrowserTarget,
    onClick: () -> Unit,
) {
    val iconBitmap = remember(target.packageName, target.icon) {
        runCatching { target.icon?.toBitmap(width = 96, height = 96)?.asImageBitmap() }.getOrNull()
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(ControlShape)
            .background(SurfaceInset, ControlShape)
            .border(BorderStroke(1.dp, Hairline), ControlShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (iconBitmap != null) {
            Image(
                bitmap = iconBitmap,
                contentDescription = null,
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(8.dp)),
            )
        } else {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(SurfaceCard, RoundedCornerShape(8.dp))
                    .border(BorderStroke(1.dp, Hairline), RoundedCornerShape(8.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = OpenInBrowserIcon,
                    contentDescription = null,
                    tint = CyanSoft,
                    modifier = Modifier.size(18.dp),
                )
            }
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = target.label,
                color = Ink,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = target.packageName,
                color = Muted,
                fontFamily = Mono,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        Icon(
            imageVector = OpenInBrowserIcon,
            contentDescription = "Open in ${target.label}",
            tint = CyanSoft,
            modifier = Modifier.size(16.dp),
        )
    }
}
