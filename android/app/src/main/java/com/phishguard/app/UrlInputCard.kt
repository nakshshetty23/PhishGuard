package com.phishguard.app

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

/** Material `content_paste` vector so we don't need material-icons-extended. */
private val PasteIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "ContentPaste",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    ).apply {
        path(fill = SolidColor(Color.Black)) {
            moveTo(19f, 2f)
            horizontalLineToRelative(-4.18f)
            curveTo(14.4f, 0.84f, 13.3f, 0f, 12f, 0f)
            reflectiveCurveToRelative(-2.4f, 0.84f, -2.82f, 2f)
            horizontalLineTo(5f)
            curveToRelative(-1.1f, 0f, -2f, 0.9f, -2f, 2f)
            verticalLineToRelative(16f)
            curveToRelative(0f, 1.1f, 0.9f, 2f, 2f, 2f)
            horizontalLineToRelative(14f)
            curveToRelative(1.1f, 0f, 2f, -0.9f, 2f, -2f)
            verticalLineTo(4f)
            curveToRelative(0f, -1.1f, -0.9f, -2f, -2f, -2f)
            close()
            moveTo(12f, 2f)
            curveToRelative(0.55f, 0f, 1f, 0.45f, 1f, 1f)
            reflectiveCurveToRelative(-0.45f, 1f, -1f, 1f)
            reflectiveCurveToRelative(-1f, -0.45f, -1f, -1f)
            reflectiveCurveToRelative(0.45f, -1f, 1f, -1f)
            close()
            moveTo(19f, 20f)
            horizontalLineTo(5f)
            verticalLineTo(4f)
            horizontalLineToRelative(2f)
            verticalLineToRelative(3f)
            horizontalLineToRelative(10f)
            verticalLineTo(4f)
            horizontalLineToRelative(2f)
            verticalLineToRelative(16f)
            close()
        }
    }.build()
}

@Composable
fun UrlInputCard(
    value: String,
    onValueChange: (String) -> Unit,
    onClear: () -> Unit,
    onCheck: () -> Unit,
    isLoading: Boolean,
    errorMessage: String?,
    modifier: Modifier = Modifier,
) {
    val clipboardManager = LocalClipboardManager.current
    var clipboardNotice by remember { mutableStateOf<String?>(null) }
    var isFocused by remember { mutableStateOf(false) }

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    // Keep as State<Float> and State<Color> and read inside graphicsLayer / drawBehind.
    val buttonScaleState = animateFloatAsState(
        targetValue = if (isPressed && !isLoading) 0.97f else 1f,
        animationSpec = tween(durationMillis = 120),
        label = "scanButtonScale",
    )
    val cardBorderColorState = animateColorAsState(
        targetValue = when {
            errorMessage != null -> Danger.copy(alpha = 0.55f)
            isFocused -> CyanAccent.copy(alpha = 0.45f)
            else -> Hairline
        },
        animationSpec = tween(durationMillis = 200),
        label = "inputCardBorder",
    )

    LaunchedEffect(clipboardNotice) {
        if (clipboardNotice != null) {
            delay(2_500)
            clipboardNotice = null
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(CardShape)
            .background(SurfaceCard, CardShape)
            .drawWithCache {
                val radiusPx = 16.dp.toPx()
                val cornerRadius = CornerRadius(radiusPx, radiusPx)
                val borderStroke = Stroke(width = 1.dp.toPx())
                onDrawWithContent {
                    drawContent()
                    drawRoundRect(
                        color = cardBorderColorState.value,
                        cornerRadius = cornerRadius,
                        style = borderStroke,
                    )
                }
            }
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "Target URL",
                color = Ink,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Box(
                    Modifier
                        .size(6.dp)
                        .background(if (isLoading) CyanAccent else Safe, CircleShape),
                )
                Text(
                    text = if (isLoading) "ACTIVE" else "ENGINE ONLINE",
                    color = Muted,
                    fontFamily = Mono,
                    fontSize = 10.sp,
                    letterSpacing = 0.8.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }

        OutlinedTextField(
            value = value,
            onValueChange = {
                clipboardNotice = null
                onValueChange(it)
            },
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .onFocusChanged { isFocused = it.isFocused },
            singleLine = true,
            isError = errorMessage != null,
            shape = ControlShape,
            textStyle = TextStyle(fontFamily = Mono, fontSize = 14.sp, color = Ink),
            placeholder = {
                Text(
                    "Paste or enter a website URL",
                    color = Muted.copy(alpha = 0.75f),
                    fontFamily = Mono,
                    fontSize = 13.sp,
                )
            },
            trailingIcon = {
                if (value.isEmpty()) {
                    IconButton(
                        onClick = {
                            val clipText = clipboardManager.getText()?.text
                            if (clipText.isNullOrBlank()) {
                                clipboardNotice = "Clipboard is empty"
                            } else {
                                clipboardNotice = null
                                onValueChange(clipText)
                            }
                        },
                        enabled = !isLoading,
                    ) {
                        Icon(
                            imageVector = PasteIcon,
                            contentDescription = "Paste URL from clipboard",
                            tint = CyanSoft,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                } else {
                    IconButton(
                        onClick = {
                            clipboardNotice = null
                            onClear()
                        },
                        enabled = !isLoading,
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Clear URL",
                            tint = Muted,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            },
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Uri,
                imeAction = ImeAction.Search,
            ),
            keyboardActions = KeyboardActions(onSearch = { onCheck() }),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = CyanAccent,
                unfocusedBorderColor = Hairline,
                errorBorderColor = Danger,
                cursorColor = CyanAccent,
                errorCursorColor = Danger,
                focusedContainerColor = SurfaceInset,
                unfocusedContainerColor = SurfaceInset,
                errorContainerColor = Danger.copy(alpha = 0.08f),
            ),
        )

        val helperText = errorMessage ?: clipboardNotice
        if (helperText != null) {
            Text(
                text = helperText,
                color = if (errorMessage != null) Danger else CyanSoft,
                fontSize = 12.sp,
            )
        }

        val buttonBrush = remember(isLoading) {
            if (!isLoading) {
                Brush.horizontalGradient(listOf(CyanAccent, CyanSoft))
            } else {
                Brush.horizontalGradient(listOf(Hairline, Hairline))
            }
        }

        Button(
            onClick = onCheck,
            enabled = !isLoading,
            interactionSource = interactionSource,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .graphicsLayer {
                    val s = buttonScaleState.value
                    scaleX = s
                    scaleY = s
                }
                .clip(ControlShape)
                .background(buttonBrush, ControlShape),
            shape = ControlShape,
            contentPadding = PaddingValues(vertical = 12.dp),
            elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = Color.Transparent,
                contentColor = Color(0xFF04121B),
                disabledContainerColor = Color.Transparent,
                disabledContentColor = Muted,
            ),
        ) {
            Text(
                text = if (isLoading) "Scanning..." else "Scan URL",
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.3.sp,
            )
        }
    }
}
