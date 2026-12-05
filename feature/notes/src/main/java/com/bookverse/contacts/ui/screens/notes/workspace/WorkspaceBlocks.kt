package com.bookverse.contacts.ui.screens.notes.workspace

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bookverse.contacts.data.notes.WorkspaceBlockUi
import com.bookverse.contacts.feature.notes.R
import com.bookverse.contacts.settings.AnimationSpeed.Companion.LocalAnimationSpeed
import com.bookverse.contacts.ui.screens.notes.NoteImageLoad
import com.bookverse.contacts.ui.screens.notes.rememberNoteImage
import com.bookverse.contacts.ui.theme.AppChrome
import com.mohamedrejeb.richeditor.model.RichTextState
import com.mohamedrejeb.richeditor.ui.BasicRichTextEditor

internal const val WORKSPACE_IMAGE_EDGE = 1280

private const val TEXT_SYNC_HISTORY = 12

private class TextSync {
    var external: String? = null
    var emitted: String? = null
    private val recent = ArrayDeque<String>()

    fun remember(html: String) {
        emitted = html
        recent.addLast(html)
        if (recent.size > TEXT_SYNC_HISTORY) recent.removeFirst()
    }

    fun isOwn(html: String): Boolean = html == external || html in recent
}

@Composable
internal fun workspaceTextStyle(): TextStyle = TextStyle(
    fontSize = 18.sp,
    lineHeight = 26.sp,
    color = MaterialTheme.colorScheme.onBackground,
    fontFamily = MaterialTheme.typography.bodyLarge.fontFamily,
)

@Composable
internal fun WorkspaceTextBlock(
    block: WorkspaceBlockUi,
    editor: RichTextState,
    focused: Boolean,
    placeholder: String?,
    onHtmlChange: (String) -> Unit,
    onFocus: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val sync = remember(block.key) { TextSync() }
    val currentOnHtmlChange by rememberUpdatedState(onHtmlChange)
    val focusRequester = remember { FocusRequester() }
    val style = workspaceTextStyle()

    LaunchedEffect(block.key, block.text) {
        if (!sync.isOwn(block.text)) {
            editor.setHtml(block.text)
            sync.external = block.text
            sync.remember(editor.toHtml())
        }
    }
    LaunchedEffect(editor) {
        snapshotFlow {
            editor.annotatedString
            editor.toHtml()
        }.collect { html ->
            if (sync.external != null && html != sync.emitted) {
                sync.remember(html)
                currentOnHtmlChange(html)
            }
        }
    }
    LaunchedEffect(focused) {
        if (focused) runCatching { focusRequester.requestFocus() }
    }

    BasicRichTextEditor(
        state = editor,
        modifier = modifier
            .fillMaxWidth()
            .focusRequester(focusRequester)
            .onFocusChanged { if (it.isFocused) onFocus() },
        textStyle = style,
        keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.Sentences,
            imeAction = ImeAction.Default,
        ),
        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
        decorationBox = { innerTextField ->
            Box(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                if (placeholder != null && editor.annotatedString.text.isEmpty()) {
                    Text(
                        text = placeholder,
                        style = style,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                innerTextField()
            }
        },
    )
}

@Composable
internal fun WorkspaceTodoBlock(
    block: WorkspaceBlockUi,
    focused: Boolean,
    onTextChange: (String) -> Unit,
    onToggle: () -> Unit,
    onFocus: () -> Unit,
    onSubmit: () -> Unit,
    onRemoveEmpty: () -> Unit,
    modifier: Modifier = Modifier,
    checkboxModifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val duration = LocalAnimationSpeed.current.durationMs.coerceAtMost(220)
    val focusRequester = remember { FocusRequester() }
    val fill by animateColorAsState(
        if (block.isChecked) scheme.primary else scheme.surface.copy(alpha = 0f),
        tween(duration),
        label = "Todo fill",
    )
    val outline by animateColorAsState(
        if (block.isChecked) scheme.primary else scheme.outline,
        tween(duration),
        label = "Todo outline",
    )
    val checkScale by animateFloatAsState(
        if (block.isChecked) 1f else 0f,
        spring(dampingRatio = 0.55f, stiffness = 600f),
        label = "Todo check",
    )
    val textColor by animateColorAsState(
        if (block.isChecked) scheme.onSurfaceVariant else scheme.onBackground,
        tween(duration),
        label = "Todo text",
    )
    LaunchedEffect(focused) {
        if (focused) runCatching { focusRequester.requestFocus() }
    }
    Row(modifier = modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(AppChrome.touchTarget)
                .then(checkboxModifier)
                .clip(CircleShape)
                .clickable(role = Role.Checkbox, onClickLabel = block.text, onClick = onToggle),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(fill)
                    .border(2.dp, outline, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = null,
                    tint = scheme.onPrimary,
                    modifier = Modifier.size(16.dp).graphicsLayer {
                        scaleX = checkScale
                        scaleY = checkScale
                        alpha = checkScale.coerceIn(0f, 1f)
                    },
                )
            }
        }
        val style = workspaceTextStyle().copy(
            color = textColor,
            textDecoration = if (block.isChecked) TextDecoration.LineThrough else TextDecoration.None,
        )
        var fieldValue by remember(block.key) {
            mutableStateOf(TextFieldValue(block.text, TextRange(block.text.length)))
        }
        val sync = remember(block.key) { TextSync().apply { external = block.text } }
        LaunchedEffect(block.text) {
            if (block.text != fieldValue.text && !sync.isOwn(block.text)) {
                sync.external = block.text
                fieldValue = TextFieldValue(block.text, TextRange(block.text.length))
            }
        }
        BasicTextField(
            value = fieldValue,
            onValueChange = { value ->
                if ('\n' in value.text) {
                    val cleaned = value.text.replace("\n", "")
                    fieldValue = TextFieldValue(cleaned, TextRange(cleaned.length))
                    sync.remember(cleaned)
                    onTextChange(cleaned)
                    if (cleaned.isBlank()) onRemoveEmpty() else onSubmit()
                } else {
                    fieldValue = value
                    sync.remember(value.text)
                    onTextChange(value.text)
                }
            },
            modifier = Modifier
                .weight(1f)
                .padding(vertical = 6.dp)
                .focusRequester(focusRequester)
                .onFocusChanged { if (it.isFocused) onFocus() }
                .onPreviewKeyEvent { event ->
                    if (event.type == KeyEventType.KeyDown && event.key == Key.Backspace && block.text.isEmpty()) {
                        onRemoveEmpty()
                        true
                    } else {
                        false
                    }
                },
            textStyle = style,
            singleLine = false,
            maxLines = 6,
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Sentences,
                imeAction = ImeAction.Next,
            ),
            keyboardActions = KeyboardActions(
                onNext = { if (block.text.isBlank()) onRemoveEmpty() else onSubmit() },
            ),
            cursorBrush = SolidColor(scheme.primary),
            decorationBox = { innerTextField ->
                Box {
                    if (block.text.isEmpty()) {
                        Text(
                            text = stringResource(R.string.workspace_todo_hint),
                            style = style,
                            color = scheme.onSurfaceVariant,
                        )
                    }
                    innerTextField()
                }
            },
        )
    }
}

@Composable
internal fun WorkspaceImageBlock(
    block: WorkspaceBlockUi,
    onOpen: () -> Unit,
    onOptions: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(AppChrome.groupCorner)
    val load = rememberNoteImage(block.fileName, WORKSPACE_IMAGE_EDGE)
    Box(modifier = modifier.fillMaxWidth().clip(shape).background(scheme.surfaceContainer)) {
        when (load) {
            is NoteImageLoad.Ready -> Image(
                bitmap = load.bitmap,
                contentDescription = stringResource(R.string.workspace_open_image),
                contentScale = ContentScale.FillWidth,
                modifier = Modifier.fillMaxWidth().clickable(role = Role.Image, onClick = onOpen),
            )
            NoteImageLoad.Loading -> Box(Modifier.fillMaxWidth().height(180.dp))
            NoteImageLoad.Failed -> Box(Modifier.fillMaxWidth().height(96.dp), contentAlignment = Alignment.Center) {
                Text(
                    text = stringResource(R.string.note_image_unavailable),
                    color = scheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
        WorkspaceBlockOptionsButton(
            onClick = onOptions,
            modifier = Modifier.align(Alignment.TopEnd).padding(4.dp),
            scrim = true,
        )
    }
}

@Composable
internal fun WorkspaceBlockOptionsButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    scrim: Boolean = false,
) {
    val scheme = MaterialTheme.colorScheme
    IconButton(
        onClick = onClick,
        modifier = modifier.size(AppChrome.touchTarget),
        colors = IconButtonDefaults.iconButtonColors(
            containerColor = if (scrim) scheme.surface.copy(alpha = 0.72f) else scheme.surface.copy(alpha = 0f),
            contentColor = scheme.onSurface,
        ),
    ) {
        Icon(Icons.Default.MoreVert, contentDescription = stringResource(R.string.workspace_block_options))
    }
}
