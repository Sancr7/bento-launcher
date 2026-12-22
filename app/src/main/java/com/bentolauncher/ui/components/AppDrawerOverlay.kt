package com.bentolauncher.ui.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.automirrored.rounded.ViewList
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.TravelExplore
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bentolauncher.data.UsageTracker
import com.bentolauncher.model.AppEntry
import com.bentolauncher.model.DrawerSortMode
import com.bentolauncher.ui.theme.bentoGlassTile
import kotlinx.coroutines.launch

private val DrawerItemShape = RoundedCornerShape(16.dp)

@Composable
fun AppDrawerOverlay(
    apps: List<AppEntry>,
    hiddenCount: Int,
    searchQuery: String,
    autoFocusSearch: Boolean,
    columns: Int,
    listMode: Boolean,
    sortMode: DrawerSortMode,
    themedIcons: Boolean,
    iconPackKey: String,
    showUsageBadges: Boolean,
    getCachedIcon: (String) -> ImageBitmap?,
    loadIcon: (String) -> ImageBitmap?,
    onSearchQueryChange: (String) -> Unit,
    onWebSearch: (String) -> Unit,
    onToggleListMode: () -> Unit,
    onToggleSortMode: () -> Unit,
    onOpenHiddenApps: () -> Unit,
    onAppClick: (AppEntry) -> Unit,
    onAppLongPress: (AppEntry) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val focusRequester = remember { FocusRequester() }
    val gridState = rememberLazyGridState()
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    var activeScrubLetter by remember { mutableStateOf<Char?>(null) }

    LaunchedEffect(autoFocusSearch) {
        if (autoFocusSearch) {
            runCatching { focusRequester.requestFocus() }
        }
    }

    val sectionIndices = remember(apps, sortMode, searchQuery) {
        if (sortMode != DrawerSortMode.ALPHABETICAL || searchQuery.isNotBlank()) {
            emptyMap()
        } else {
            val map = linkedMapOf<Char, Int>()
            apps.forEachIndexed { idx, app ->
                map.putIfAbsent(app.sectionLetter, idx)
            }
            map
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xF20A0E16))
            // Block touch events from leaking through to the home screen drag/tap detectors behind the drawer
            .pointerInput(Unit) {}
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .padding(horizontal = 16.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "All Apps (${apps.size})",
                style = MaterialTheme.typography.titleMedium,
                color = Color.White
            )
            IconButton(
                onClick = onClose,
                modifier = Modifier.size(34.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = "Close app drawer",
                    tint = Color.White.copy(alpha = 0.85f)
                )
            }
        }

        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchQueryChange,
            placeholder = {
                Text(
                    text = "Search apps...",
                    color = Color.White.copy(alpha = 0.55f)
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { onSearchQueryChange("") }) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Clear search",
                            tint = Color.White.copy(alpha = 0.75f)
                        )
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(24.dp),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(
                onSearch = {
                    val topMatch = apps.firstOrNull()
                    if (topMatch != null) {
                        onAppClick(topMatch)
                    } else if (searchQuery.isNotBlank()) {
                        onWebSearch(searchQuery)
                    }
                }
            ),
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = Color.White,
                unfocusedTextColor = Color.White,
                focusedContainerColor = Color(0xFF151B27),
                unfocusedContainerColor = Color(0xFF151B27),
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = Color.White.copy(alpha = 0.16f)
            ),
            modifier = Modifier
                .fillMaxWidth()
                .focusRequester(focusRequester)
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FilterChip(
                selected = sortMode == DrawerSortMode.MOST_USED,
                onClick = onToggleSortMode,
                label = { Text(sortMode.displayName) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Sort,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                }
            )
            FilterChip(
                selected = listMode,
                onClick = onToggleListMode,
                label = { Text(if (listMode) "List" else "Grid") },
                leadingIcon = {
                    Icon(
                        imageVector = if (listMode) Icons.AutoMirrored.Rounded.ViewList else Icons.Rounded.GridView,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                }
            )
            if (hiddenCount > 0) {
                FilterChip(
                    selected = false,
                    onClick = onOpenHiddenApps,
                    label = { Text("Hidden ($hiddenCount)") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.VisibilityOff,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                )
            }
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            if (apps.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 48.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = if (searchQuery.isNotBlank()) "No apps matching \"$searchQuery\"" else "No apps found",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White.copy(alpha = 0.78f)
                    )
                    if (searchQuery.isNotBlank()) {
                        Row(
                            modifier = Modifier
                                .bentoGlassTile(
                                    opacity = 0.35f,
                                    shape = RoundedCornerShape(20.dp),
                                    accentHighlight = true
                                )
                                .clickable { onWebSearch(searchQuery) }
                                .padding(horizontal = 18.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.TravelExplore,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Search the web for \"$searchQuery\"",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White
                            )
                        }
                    }
                }
            } else if (listMode) {
                LazyColumn(
                    state = listState,
                    contentPadding = PaddingValues(
                        top = 4.dp,
                        bottom = 28.dp,
                        end = if (sectionIndices.isNotEmpty()) 26.dp else 0.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(
                        items = apps,
                        key = { it.packageName },
                        contentType = { "drawer_list_app" }
                    ) { app ->
                        DrawerListItem(
                            app = app,
                            themedIcons = themedIcons,
                            iconPackKey = iconPackKey,
                            showUsageBadges = showUsageBadges,
                            getCachedIcon = getCachedIcon,
                            loadIcon = loadIcon,
                            onAppClick = onAppClick,
                            onAppLongPress = onAppLongPress
                        )
                    }
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(columns),
                    state = gridState,
                    contentPadding = PaddingValues(
                        top = 4.dp,
                        bottom = 28.dp,
                        end = if (sectionIndices.isNotEmpty()) 24.dp else 0.dp
                    ),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(
                        items = apps,
                        key = { it.packageName },
                        contentType = { "drawer_grid_app" }
                    ) { app ->
                        DrawerGridItem(
                            app = app,
                            themedIcons = themedIcons,
                            iconPackKey = iconPackKey,
                            getCachedIcon = getCachedIcon,
                            loadIcon = loadIcon,
                            onAppClick = onAppClick,
                            onAppLongPress = onAppLongPress
                        )
                    }
                }
            }

            if (sectionIndices.size >= 4) {
                val letters = remember(sectionIndices) { sectionIndices.keys.toList() }
                AlphabetScrubBar(
                    letters = letters,
                    activeLetter = activeScrubLetter,
                    onLetterSelected = { letter ->
                        if (activeScrubLetter != letter) {
                            activeScrubLetter = letter
                            sectionIndices[letter]?.let { targetIndex ->
                                scope.launch {
                                    if (listMode) {
                                        listState.scrollToItem(targetIndex)
                                    } else {
                                        gridState.scrollToItem(targetIndex)
                                    }
                                }
                            }
                        }
                    },
                    onScrubEnd = { activeScrubLetter = null },
                    modifier = Modifier.align(Alignment.CenterEnd)
                )
            }

            activeScrubLetter?.let { letter ->
                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(72.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.95f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = letter.toString(),
                        style = MaterialTheme.typography.displayMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DrawerListItem(
    app: AppEntry,
    themedIcons: Boolean,
    iconPackKey: String,
    showUsageBadges: Boolean,
    getCachedIcon: (String) -> ImageBitmap?,
    loadIcon: (String) -> ImageBitmap?,
    onAppClick: (AppEntry) -> Unit,
    onAppLongPress: (AppEntry) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val usageStr = remember(app.usageMillisToday, showUsageBadges) {
        if (showUsageBadges) UsageTracker.formatUsageDuration(app.usageMillisToday) else ""
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(DrawerItemShape)
            .combinedClickable(
                onClick = { onAppClick(app) },
                onLongClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onAppLongPress(app)
                }
            )
            .padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AppIconImage(
            packageName = app.packageName,
            label = app.label,
            getCachedIcon = getCachedIcon,
            loadIcon = loadIcon,
            themedIcons = themedIcons,
            iconPackKey = iconPackKey,
            size = 40.dp
        )
        Spacer(modifier = Modifier.width(14.dp))
        Text(
            text = app.label,
            style = MaterialTheme.typography.titleMedium,
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (usageStr.isNotEmpty()) {
            Text(
                text = usageStr,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DrawerGridItem(
    app: AppEntry,
    themedIcons: Boolean,
    iconPackKey: String,
    getCachedIcon: (String) -> ImageBitmap?,
    loadIcon: (String) -> ImageBitmap?,
    onAppClick: (AppEntry) -> Unit,
    onAppLongPress: (AppEntry) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    Column(
        modifier = Modifier
            .clip(DrawerItemShape)
            .combinedClickable(
                onClick = { onAppClick(app) },
                onLongClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onAppLongPress(app)
                }
            )
            .padding(vertical = 6.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        AppIconImage(
            packageName = app.packageName,
            label = app.label,
            getCachedIcon = getCachedIcon,
            loadIcon = loadIcon,
            themedIcons = themedIcons,
            iconPackKey = iconPackKey,
            size = 48.dp
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = app.label,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.92f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun AlphabetScrubBar(
    letters: List<Char>,
    activeLetter: Char?,
    onLetterSelected: (Char) -> Unit,
    onScrubEnd: () -> Unit,
    modifier: Modifier = Modifier
) {
    var heightPx by remember { mutableStateOf(1) }

    fun indexAt(y: Float): Char {
        val fraction = (y / heightPx.coerceAtLeast(1)).coerceIn(0f, 0.999f)
        val idx = (fraction * letters.size).toInt().coerceIn(0, letters.lastIndex)
        return letters[idx]
    }

    Column(
        modifier = modifier
            .width(22.dp)
            .fillMaxHeight(0.84f)
            .clip(RoundedCornerShape(12.dp))
            .background(Color.White.copy(alpha = 0.06f))
            .onSizeChanged { heightPx = it.height }
            .pointerInput(letters) {
                detectVerticalDragGestures(
                    onDragStart = { offset -> onLetterSelected(indexAt(offset.y)) },
                    onVerticalDrag = { change, _ ->
                        change.consume()
                        onLetterSelected(indexAt(change.position.y))
                    },
                    onDragEnd = onScrubEnd,
                    onDragCancel = onScrubEnd
                )
            }
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceEvenly
    ) {
        letters.forEach { ch ->
            val isSelected = ch == activeLetter
            Text(
                text = ch.toString(),
                fontSize = if (isSelected) 12.sp else 10.sp,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                color = if (isSelected) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.65f),
                modifier = Modifier.clickable {
                    onLetterSelected(ch)
                    onScrubEnd()
                }
            )
        }
    }
}
