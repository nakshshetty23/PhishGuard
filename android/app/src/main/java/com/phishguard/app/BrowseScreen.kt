package com.phishguard.app

import android.view.ViewGroup
import android.webkit.WebView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle

private val BackArrowIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "BrowseBack",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    ).apply {
        path(fill = SolidColor(Color.Black)) {
            moveTo(20f, 11f)
            horizontalLineTo(7.83f)
            lineToRelative(5.59f, -5.59f)
            lineTo(12f, 4f)
            lineToRelative(-8f, 8f)
            lineToRelative(8f, 8f)
            lineToRelative(1.41f, -1.41f)
            lineTo(7.83f, 13f)
            horizontalLineTo(20f)
            verticalLineToRelative(-2f)
            close()
        }
    }.build()
}

private val ReloadIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "BrowseReload",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    ).apply {
        path(fill = SolidColor(Color.Black)) {
            moveTo(17.65f, 6.35f)
            curveTo(16.2f, 4.9f, 14.21f, 4f, 12f, 4f)
            curveToRelative(-4.42f, 0f, -7.99f, 3.58f, -7.99f, 8f)
            reflectiveCurveToRelative(3.57f, 8f, 7.99f, 8f)
            curveToRelative(3.73f, 0f, 6.84f, -2.55f, 7.73f, -6f)
            horizontalLineToRelative(-2.08f)
            curveToRelative(-0.82f, 2.33f, -3.04f, 4f, -5.65f, 4f)
            curveToRelative(-3.31f, 0f, -6f, -2.69f, -6f, -6f)
            reflectiveCurveToRelative(2.69f, -6f, 6f, -6f)
            curveToRelative(1.66f, 0f, 3.14f, 0.69f, 4.22f, 1.78f)
            lineTo(13f, 11f)
            horizontalLineToRelative(7f)
            verticalLineTo(4f)
            lineToRelative(-2.35f, 2.35f)
            close()
        }
    }.build()
}

@Composable
private fun FlatButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    filled: Boolean = true,
    enabled: Boolean = true,
) {
    if (filled) {
        Button(
            onClick = onClick,
            enabled = enabled,
            modifier = modifier,
            shape = ControlShape,
            elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = CyanAccent,
                contentColor = Color(0xFF04121B),
                disabledContainerColor = Hairline,
                disabledContentColor = Muted,
            ),
        ) { Text(text, fontFamily = Mono, fontWeight = FontWeight.Bold, fontSize = 12.sp) }
    } else {
        OutlinedButton(
            onClick = onClick,
            enabled = enabled,
            modifier = modifier,
            shape = ControlShape,
            border = BorderStroke(1.dp, Hairline),
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = SurfaceInset,
                contentColor = Ink,
                disabledContentColor = Muted,
            ),
        ) { Text(text, fontFamily = Mono, fontSize = 12.sp) }
    }
}

@Composable
fun BrowseScreen(vm: BrowseViewModel, webView: WebView?) {
    val state by vm.state.collectAsStateWithLifecycle()
    val address by vm.address.collectAsStateWithLifecycle()
    val currentUrl by vm.currentUrl.collectAsStateWithLifecycle()
    val notice by vm.notice.collectAsStateWithLifecycle()
    val keyboard = LocalSoftwareKeyboardController.current
    val focus = LocalFocusManager.current
    val submit = {
        keyboard?.hide()
        focus.clearFocus()
        vm.submitAddress()
    }

    val canNavigateBack = state !is BrowseState.Browsing || (webView?.canGoBack() == true)
    val canReload = webView != null && currentUrl.isNotBlank()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        // High-contrast dark browser toolbar
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(SurfaceCard)
                .border(BorderStroke(1.dp, Hairline))
                .padding(horizontal = 10.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                IconButton(
                    onClick = {
                        if (state !is BrowseState.Browsing) {
                            vm.dismiss()
                        } else {
                            webView?.goBack()
                        }
                    },
                    enabled = canNavigateBack,
                    modifier = Modifier.size(38.dp),
                ) {
                    Icon(
                        imageVector = BackArrowIcon,
                        contentDescription = "Back",
                        tint = if (canNavigateBack) Ink else Muted.copy(alpha = 0.4f),
                        modifier = Modifier.size(20.dp),
                    )
                }

                IconButton(
                    onClick = { webView?.reload() },
                    enabled = canReload,
                    modifier = Modifier.size(38.dp),
                ) {
                    Icon(
                        imageVector = ReloadIcon,
                        contentDescription = "Reload",
                        tint = if (canReload) Ink else Muted.copy(alpha = 0.4f),
                        modifier = Modifier.size(20.dp),
                    )
                }

                OutlinedTextField(
                    value = address,
                    onValueChange = vm::onAddressChange,
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                    shape = ControlShape,
                    textStyle = TextStyle(fontFamily = Mono, fontSize = 13.sp, color = Ink),
                    placeholder = {
                        Text(
                            "Enter URL to browse safely",
                            color = Muted,
                            fontFamily = Mono,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Uri,
                        imeAction = ImeAction.Go,
                    ),
                    keyboardActions = KeyboardActions(onGo = { submit() }),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = CyanAccent,
                        unfocusedBorderColor = Hairline,
                        cursorColor = CyanAccent,
                        focusedContainerColor = SurfaceInset,
                        unfocusedContainerColor = SurfaceInset,
                    ),
                )

                Button(
                    onClick = submit,
                    shape = ControlShape,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                    elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CyanAccent,
                        contentColor = Color(0xFF04121B),
                    ),
                ) {
                    Text("Go", fontFamily = Mono, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(PillShape)
                        .background(SurfaceInset, PillShape)
                        .border(BorderStroke(1.dp, Hairline), PillShape)
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Box(Modifier.size(6.dp).background(Safe, CircleShape))
                    Text(
                        text = "CAMERA & MIC BLOCKED BY DEFAULT",
                        color = Safe,
                        fontFamily = Mono,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                if (currentUrl.isNotBlank()) {
                    ToolbarChip(text = "REPORT", onClick = vm::openReport)
                }
                if (BuildConfig.DEBUG) {
                    ToolbarChip(text = "TEST PAGE", onClick = { vm.navigate(TEST_PAGE_URL) })
                }
            }
        }

        notice?.let {
            Text(
                "$it  (tap to dismiss)",
                color = Color.White,
                fontSize = 12.sp,
                fontFamily = Mono,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Danger)
                    .clickable { vm.clearNotice() }
                    .padding(10.dp),
            )
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clipToBounds(),
        ) {
            if (webView != null) {
                AndroidView(
                    factory = {
                        // Re-attach safely after switching tabs with explicit full-area layout params.
                        (webView.parent as? ViewGroup)?.removeView(webView)
                        webView.apply {
                            layoutParams = ViewGroup.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT,
                            )
                        }
                    },
                    modifier = Modifier.fillMaxSize(),
                )
            }

            if (state !is BrowseState.Browsing) {
                Column(
                    Modifier
                        .fillMaxSize()
                        .background(Paper)
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) { Overlay(state, vm) }
            } else if (currentUrl.isBlank()) {
                BrowseEmptyState(onLoadExample = { vm.navigate("https://example.com") })
            }
        }
    }
}

@Composable
private fun ToolbarChip(text: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(PillShape)
            .background(SurfaceInset, PillShape)
            .border(BorderStroke(1.dp, Hairline), PillShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 5.dp),
    ) {
        Text(
            text = text,
            color = CyanSoft,
            fontFamily = Mono,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

@Composable
private fun BrowseEmptyState(onLoadExample: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Paper)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(CardShape)
                .background(SurfaceCard, CardShape)
                .border(BorderStroke(1.dp, Hairline), CardShape)
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(Modifier.size(8.dp).background(CyanAccent, CircleShape))
                MonoLabel("GUARDED IN-APP BROWSER")
            }

            Text(
                text = "Pre-Load Phishing Protection",
                color = Ink,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
            )

            Text(
                text = "Every destination you enter or tap is checked against PhishGuard's allowlist, threat-feed blocklist, and LightGBM model before the page loads. Camera and microphone requests are blocked by default.",
                color = Muted,
                fontSize = 13.5.sp,
                lineHeight = 20.sp,
            )

            Button(
                onClick = onLoadExample,
                shape = ControlShape,
                modifier = Modifier.fillMaxWidth().height(46.dp),
                elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = CyanAccent,
                    contentColor = Color(0xFF04121B),
                ),
            ) {
                Text(
                    text = "Load example.com",
                    fontFamily = Mono,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                )
            }
        }
    }
}

@Composable
private fun Overlay(state: BrowseState, vm: BrowseViewModel) {
    when (val s = state) {
        BrowseState.Browsing -> {}

        is BrowseState.Checking -> Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(CardShape)
                .background(SurfaceCard, CardShape)
                .border(BorderStroke(1.dp, CyanAccent.copy(alpha = 0.4f)), CardShape)
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            CircularProgressIndicator(color = CyanAccent, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
            MonoLabel("CHECKING ${BrowseViewModel.hostOf(s.url).orEmpty().uppercase()}…")
        }

        is BrowseState.Blocked -> {
            Text(
                "PAGE BLOCKED — NOT LOADED",
                color = Danger,
                fontFamily = Mono,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                letterSpacing = 1.sp,
            )
            ResultCard(s.result) {
                FlatButton("Back to safety", vm::dismiss, Modifier.fillMaxWidth())
            }
        }

        is BrowseState.Warning -> {
            Text(
                "WARNING — PROCEED WITH CARE",
                color = Caution,
                fontFamily = Mono,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                letterSpacing = 1.sp,
            )
            ResultCard(s.result) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FlatButton("Go back", vm::dismiss, Modifier.weight(1f))
                    FlatButton("Continue", { vm.continueAnyway(s.url) }, Modifier.weight(1f), filled = false)
                }
            }
        }

        is BrowseState.Unverified -> Column(
            Modifier
                .fillMaxWidth()
                .clip(CardShape)
                .background(Caution.copy(alpha = 0.10f), CardShape)
                .border(BorderStroke(1.dp, Caution.copy(alpha = 0.6f)), CardShape)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                "COULD NOT VERIFY THIS LINK",
                color = Caution,
                fontFamily = Mono,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
            )
            Text(s.message, fontSize = 13.sp, color = Ink)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FlatButton("Retry", { vm.retry(s.url) })
                FlatButton("Load anyway", { vm.continueAnyway(s.url) }, filled = false)
                FlatButton("Cancel", vm::dismiss, filled = false)
            }
        }

        is BrowseState.Report -> {
            MonoLabel("PAGE REPORT")
            ResultCard(s.result) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FlatButton("Back to page", vm::dismiss, Modifier.weight(1f))
                    FlatButton("Leave page", vm::leavePage, Modifier.weight(1f), filled = false)
                }
            }
        }
    }
}
