package com.bookverse.contacts.ui.screens.notes.workspace

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.bookverse.contacts.data.notes.WorkspaceBlock
import com.bookverse.contacts.data.notes.WorkspaceBlockType
import com.bookverse.contacts.data.notes.todoProgress
import com.bookverse.contacts.feature.notes.R

@Composable
fun workspaceListSummary(blocks: List<WorkspaceBlock>): String? {
    val parts = buildList {
        todoProgress(blocks)?.let { (done, total) -> add("$done/$total") }
        val images = blocks.count { it.type == WorkspaceBlockType.IMAGE }
        if (images > 0) add(pluralStringResource(R.plurals.workspace_image_count, images, images))
        val audios = blocks.count { it.type == WorkspaceBlockType.AUDIO }
        if (audios > 0) add(pluralStringResource(R.plurals.workspace_audio_count, audios, audios))
        if (blocks.any { it.type == WorkspaceBlockType.REMINDER }) add(stringResource(R.string.reminder))
    }
    return parts.takeIf { it.isNotEmpty() }?.joinToString(" • ")
}
