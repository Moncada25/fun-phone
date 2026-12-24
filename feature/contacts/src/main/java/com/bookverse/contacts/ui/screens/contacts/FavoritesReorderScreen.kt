package com.bookverse.contacts.ui.screens.contacts

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import com.bookverse.contacts.feature.contacts.R
import com.bookverse.contacts.core.ui.R as CoreUiR
import com.bookverse.contacts.ui.components.AppScreenScaffold as Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.bookverse.contacts.data.model.Contact
import com.bookverse.contacts.settings.AnimationSpeed.Companion.LocalAnimationSpeed
import com.bookverse.contacts.ui.components.SecondaryTopBar
import com.bookverse.contacts.ui.viewmodel.AppSettingsViewModel
import com.bookverse.contacts.ui.viewmodel.ContactsViewModel
import com.bookverse.contacts.ui.viewmodel.FavoritesSortOrder
import com.bookverse.contacts.utils.initialInfo
import java.util.Locale
import com.bookverse.contacts.ui.components.EmptyState
import com.bookverse.contacts.ui.components.StateAction

private const val MAX_FEEDBACK_DURATION_MS = 180
private const val LIFT_SCALE_DELTA = 0.08f
private const val RESTING_CARD_ALPHA = 0.6f

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FavoritesReorderScreen(
    appSettingsViewModel: AppSettingsViewModel,
    contactsViewModel: ContactsViewModel,
    onBackClick: () -> Unit
) {
    val contacts by contactsViewModel.contacts.collectAsStateWithLifecycle()
    val customOrder by appSettingsViewModel.favoritesCustomOrder.collectAsStateWithLifecycle()
    val columns by appSettingsViewModel.favoritesColumns.collectAsStateWithLifecycle()
    val cardShapeMode by appSettingsViewModel.favoritesCardShape.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val cardShape = remember(cardShapeMode) { cardShapeMode.toComposeShape() }

    val favorites = remember(contacts) {
        contacts.filter { it.isFavorite }
    }
    val alphabeticalFavorites = remember(favorites) {
        favorites.sortedWith(
            compareBy<Contact> { it.initialInfo().category }
                .thenBy { it.initialInfo().sortKey }
                .thenBy { it.name.lowercase(Locale.ROOT) }
        )
    }
    val alphabeticalIndex = remember(alphabeticalFavorites) {
        alphabeticalFavorites.withIndex().associate { it.value.id to it.index }
    }
    val orderedFavorites = remember(alphabeticalFavorites, customOrder) {
        if (customOrder.isEmpty()) {
            alphabeticalFavorites
        } else {
            val orderMap = customOrder.withIndex().associate { it.value to it.index }
            alphabeticalFavorites.sortedWith(
                compareBy<Contact> { orderMap[it.id] ?: Int.MAX_VALUE }
                    .thenBy { alphabeticalIndex[it.id] ?: Int.MAX_VALUE }
            )
        }
    }

    val reorderItems = remember { mutableStateListOf<Contact>() }
    var userReordered by remember { mutableStateOf(false) }

    LaunchedEffect(orderedFavorites) {
        val refreshed = if (userReordered) {
            reorderItems.reconciledWith(orderedFavorites, Contact::id)
        } else {
            orderedFavorites
        }
        reorderItems.clear()
        reorderItems.addAll(refreshed)
    }

    LaunchedEffect(Unit) {
        appSettingsViewModel.setFavoritesSortOrder(context, FavoritesSortOrder.CUSTOM)
    }

    val gridState = rememberLazyGridState()
    val hapticFeedback = LocalHapticFeedback.current
    val reorderState = rememberFavoritesReorderState(
        gridState = gridState,
        indexOf = { id -> reorderItems.indexOfFirst { it.id == id } },
        onLift = { hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress) },
        onMove = { from, to ->
            userReordered = true
            reorderItems.moveItem(from, to)
            hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        },
        onDrop = {
            if (userReordered) {
                appSettingsViewModel.updateFavoritesCustomOrder(context, reorderItems.map { it.id })
            }
        },
    )
    val animationMs = LocalAnimationSpeed.current.durationMs.coerceAtMost(MAX_FEEDBACK_DURATION_MS)

    Scaffold(
        topBar = {
            SecondaryTopBar(
                title = stringResource(R.string.favorites_order_title),
                onBackClick = onBackClick,
            )
        }
    ) { paddingValues ->
        if (reorderItems.isEmpty()) {
            EmptyState(
                title = stringResource(R.string.favorites_order_empty_title),
                modifier = Modifier.padding(paddingValues),
                icon = Icons.Filled.FavoriteBorder,
                description = stringResource(R.string.favorites_order_empty_description),
                secondaryAction = StateAction(
                    label = stringResource(CoreUiR.string.back),
                    onClick = onBackClick,
                ),
            )
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
            ) {
                Text(
                    text = stringResource(R.string.favorites_order_instructions),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier
                        .padding(horizontal = 24.dp, vertical = 16.dp),
                    color = MaterialTheme.colorScheme.onSurface
                )

                LazyVerticalGrid(
                    columns = GridCells.Fixed(columns),
                    state = gridState,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp)
                        .favoritesReorderGestures(reorderState),
                    contentPadding = PaddingValues(top = 8.dp, bottom = 32.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(reorderItems, key = { it.id }) { contact ->
                        val isLifted = reorderState.liftedKey == contact.id
                        val placement = if (isLifted) {
                            Modifier.zIndex(1f)
                        } else {
                            Modifier.animateItem(
                                fadeInSpec = null,
                                placementSpec = tween(animationMs),
                                fadeOutSpec = null,
                            )
                        }

                        FavoriteContactItem(
                            contact = contact,
                            onContactClick = {},
                            textColor = MaterialTheme.colorScheme.onBackground,
                            contactsViewModel = contactsViewModel,
                            columns = columns,
                            shape = cardShape,
                            cardShapeMode = cardShapeMode,
                            modifier = placement.favoriteDragFeedback(
                                state = reorderState,
                                key = contact.id,
                                shape = cardShape,
                                durationMs = animationMs,
                            ),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun Modifier.favoriteDragFeedback(
    state: FavoritesReorderState,
    key: String,
    shape: Shape,
    durationMs: Int,
): Modifier {
    val isDragging = state.draggingKey == key
    val isAnotherDragging = state.draggingKey != null && !isDragging
    val lift by animateFloatAsState(
        targetValue = if (isDragging) 1f else 0f,
        animationSpec = tween(durationMs),
        label = "Favorite card lift",
    )
    val cardAlpha by animateFloatAsState(
        targetValue = if (isAnotherDragging) RESTING_CARD_ALPHA else 1f,
        animationSpec = tween(durationMs),
        label = "Favorite card alpha",
    )
    val borderColor by animateColorAsState(
        targetValue = if (isDragging) MaterialTheme.colorScheme.primary else Color.Transparent,
        animationSpec = tween(durationMs),
        label = "Favorite card border",
    )
    return this
        .graphicsLayer {
            val translation = state.translationFor(key)
            translationX = translation.x
            translationY = translation.y
            val scale = 1f + LIFT_SCALE_DELTA * lift
            scaleX = scale
            scaleY = scale
            alpha = cardAlpha
            shadowElevation = 16.dp.toPx() * lift
            this.shape = shape
        }
        .border(width = 3.dp, color = borderColor, shape = shape)
}
