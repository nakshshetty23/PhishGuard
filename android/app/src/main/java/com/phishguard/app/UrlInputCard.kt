package com.phishguard.app

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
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

    LaunchedEffect(clipboardNotice) {
        if (clipboardNotice != null) {
            delay(2_500)
            clipboardNotice = null
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .border(BorderStroke(1.dp, Ink.copy(alpha = 0.2f)), Corner)
            .background(Color.White, Corner)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        MonoLabel("URL TO INSPECT")

        OutlinedTextField(
            value = value,
            onValueChange = {
                clipboardNotice = null
                onValueChange(it)
            },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            isError = errorMessage != null,
            shape = Corner,
            textStyle = TextStyle(fontFamily = Mono, fontSize = 14.sp, color = Ink),
            placeholder = {
                Text(
                    "Paste or enter a website URL",
                    color = Muted,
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
                            tint = Ink,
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
                focusedBorderColor = Ink,
                unfocusedBorderColor = Muted,
                errorBorderColor = Danger,
                cursorColor = Ink,
                errorCursorColor = Danger,
                focusedContainerColor = Paper.copy(alpha = 0.35f),
                unfocusedContainerColor = Paper.copy(alpha = 0.35f),
                errorContainerColor = Danger.copy(alpha = 0.04f),
            ),
        )

        val helperText = errorMessage ?: clipboardNotice
        if (helperText != null) {
            Text(
                text = helperText,
                color = if (errorMessage != null) Danger else Muted,
                fontSize = 12.sp,
            )
        }

        Button(
            onClick = onCheck,
            enabled = !isLoading,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
            shape = Corner,
            elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = Ink,
                contentColor = Paper,
                disabledContainerColor = Muted.copy(alpha = 0.35f),
                disabledContentColor = Paper,
            ),
        ) {
            Text("Check URL", fontFamily = Mono, fontWeight = FontWeight.Bold)
        }
    }
}
