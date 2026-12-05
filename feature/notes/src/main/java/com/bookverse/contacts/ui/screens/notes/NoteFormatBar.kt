package com.bookverse.contacts.ui.screens.notes

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.FormatAlignLeft
import androidx.compose.material.icons.automirrored.filled.FormatAlignRight
import androidx.compose.material.icons.automirrored.filled.FormatListBulleted
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ColorLens
import androidx.compose.material.icons.filled.FormatAlignCenter
import androidx.compose.material.icons.filled.FormatBold
import androidx.compose.material.icons.filled.FormatItalic
import androidx.compose.material.icons.filled.FormatListNumbered
import androidx.compose.material.icons.filled.FormatSize
import androidx.compose.material.icons.filled.FormatUnderlined
import androidx.compose.material.icons.filled.Link
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.ParagraphStyle
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.isUnspecified
import androidx.compose.ui.unit.sp
import com.bookverse.contacts.feature.notes.R
import com.bookverse.contacts.ui.screens.notes.workspace.WorkspaceBarButton
import com.bookverse.contacts.ui.screens.notes.workspace.WorkspaceBarSurface
import com.bookverse.contacts.ui.theme.AppChrome
import com.mohamedrejeb.richeditor.model.RichTextState
import com.bookverse.contacts.core.ui.R as CoreUiR

private const val HEADING_OPTION_NORMAL = "normal"

private data class HeadingOption(
    val key: String,
    val label: String,
    val fontSize: TextUnit,
    val fontWeight: FontWeight,
)

private fun HeadingOption.matches(fontSize: TextUnit, fontWeight: FontWeight): Boolean =
    if (key == HEADING_OPTION_NORMAL) {
        fontSize.isUnspecified || (fontSize == this.fontSize && fontWeight == this.fontWeight)
    } else {
        fontSize == this.fontSize && fontWeight == this.fontWeight
    }

@Composable
internal fun NoteFormatBar(
    editorState: RichTextState,
    selectedColor: Color,
    imageEnabled: Boolean,
    onPickColor: () -> Unit,
    onAddImage: () -> Unit,
    onEditLink: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val span = editorState.currentSpanStyle
    val paragraph = editorState.currentParagraphStyle
    val normalLabel = stringResource(CoreUiR.string.normal)
    val headingOptions = remember(normalLabel) {
        listOf(HeadingOption(HEADING_OPTION_NORMAL, normalLabel, 18.sp, FontWeight.Normal)) +
            listOf(36, 33, 30, 28, 26, 24).mapIndexed { index, size ->
                HeadingOption("h${index + 1}", "H${index + 1}", size.sp, FontWeight.Bold)
            }
    }
    val fontWeight = span.fontWeight ?: FontWeight.Normal
    val selectedHeading = headingOptions.firstOrNull { it.matches(span.fontSize, fontWeight) }
        ?: headingOptions.first()
    var showHeadingMenu by remember { mutableStateOf(false) }

    WorkspaceBarSurface(modifier = modifier.widthIn(max = AppChrome.dockMaxWidth)) {
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            WorkspaceBarButton(
                Icons.Filled.FormatBold,
                stringResource(R.string.note_format_bold),
                { editorState.toggleSpanStyle(SpanStyle(fontWeight = FontWeight.Bold)) },
                active = span.fontWeight == FontWeight.Bold,
            )
            WorkspaceBarButton(
                Icons.Filled.FormatItalic,
                stringResource(R.string.note_format_italic),
                { editorState.toggleSpanStyle(SpanStyle(fontStyle = FontStyle.Italic)) },
                active = span.fontStyle == FontStyle.Italic,
            )
            WorkspaceBarButton(
                Icons.Filled.FormatUnderlined,
                stringResource(R.string.note_format_underline),
                { editorState.toggleSpanStyle(SpanStyle(textDecoration = TextDecoration.Underline)) },
                active = span.textDecoration == TextDecoration.Underline,
            )
            Box {
                WorkspaceBarButton(
                    Icons.Filled.FormatSize,
                    stringResource(R.string.note_format_heading),
                    { showHeadingMenu = true },
                    active = selectedHeading.key != HEADING_OPTION_NORMAL,
                )
                DropdownMenu(
                    expanded = showHeadingMenu,
                    onDismissRequest = { showHeadingMenu = false },
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                ) {
                    headingOptions.forEach { option ->
                        val isSelected = option == selectedHeading
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = option.label,
                                    fontSize = option.fontSize,
                                    fontWeight = option.fontWeight,
                                )
                            },
                            trailingIcon = if (isSelected) {
                                {
                                    Icon(
                                        imageVector = Icons.Filled.Check,
                                        contentDescription = stringResource(CoreUiR.string.selected_single),
                                    )
                                }
                            } else {
                                null
                            },
                            onClick = {
                                editorState.toggleSpanStyle(
                                    SpanStyle(fontSize = option.fontSize, fontWeight = option.fontWeight),
                                )
                                showHeadingMenu = false
                            },
                        )
                    }
                }
            }
            Box(contentAlignment = Alignment.BottomEnd) {
                WorkspaceBarButton(
                    Icons.Filled.ColorLens,
                    stringResource(R.string.note_format_color),
                    onPickColor,
                )
                Box(
                    Modifier
                        .padding(end = 8.dp, bottom = 8.dp)
                        .size(10.dp)
                        .background(selectedColor, CircleShape),
                )
            }
            WorkspaceBarButton(
                Icons.AutoMirrored.Filled.FormatListBulleted,
                stringResource(R.string.note_format_unordered_list),
                { editorState.toggleUnorderedList() },
                active = editorState.isUnorderedList,
            )
            WorkspaceBarButton(
                Icons.Filled.FormatListNumbered,
                stringResource(R.string.note_format_ordered_list),
                { editorState.toggleOrderedList() },
                active = editorState.isOrderedList,
            )
            WorkspaceBarButton(
                Icons.AutoMirrored.Filled.FormatAlignLeft,
                stringResource(R.string.note_format_align_left),
                { editorState.toggleParagraphStyle(ParagraphStyle(textAlign = TextAlign.Start)) },
                active = paragraph.textAlign == TextAlign.Start,
            )
            WorkspaceBarButton(
                Icons.Filled.FormatAlignCenter,
                stringResource(R.string.note_format_align_center),
                { editorState.toggleParagraphStyle(ParagraphStyle(textAlign = TextAlign.Center)) },
                active = paragraph.textAlign == TextAlign.Center,
            )
            WorkspaceBarButton(
                Icons.AutoMirrored.Filled.FormatAlignRight,
                stringResource(R.string.note_format_align_right),
                { editorState.toggleParagraphStyle(ParagraphStyle(textAlign = TextAlign.End)) },
                active = paragraph.textAlign == TextAlign.End,
            )
            WorkspaceBarButton(
                Icons.Filled.AddPhotoAlternate,
                stringResource(R.string.note_image_add),
                onAddImage,
                enabled = imageEnabled,
            )
            WorkspaceBarButton(
                Icons.Filled.Link,
                stringResource(R.string.note_format_link),
                onEditLink,
                active = editorState.isLink,
            )
        }
    }
}
