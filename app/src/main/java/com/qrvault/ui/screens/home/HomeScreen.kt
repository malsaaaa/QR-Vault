package com.qrvault.ui.screens.home

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AssistChip
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.qrvault.R
import com.qrvault.data.local.database.QrItem
import com.qrvault.data.local.settings.AppSettings
import com.qrvault.ui.LocalAppContainer
import com.qrvault.ui.components.BrandMark
import com.qrvault.ui.components.CenteredContent
import com.qrvault.ui.components.DeleteQrDialog
import com.qrvault.ui.components.EmptyState
import com.qrvault.ui.components.QrGridCard
import com.qrvault.ui.components.QrListCard
import com.qrvault.ui.components.QrSkeletonGrid
import com.qrvault.ui.theme.LocalReducedMotion
import com.qrvault.ui.theme.Motion
import com.qrvault.ui.theme.Sizes
import com.qrvault.ui.theme.motionTween
import com.qrvault.util.SortOption
import com.qrvault.util.ViewMode
import kotlinx.coroutines.delay

private enum class HomeContent { LOADING, EMPTY, NO_RESULTS, GRID, LIST }

private val ListContentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp)

@Composable
fun HomeScreen(
    onAdd: () -> Unit,
    onOpen: (Long) -> Unit,
    onEdit: (Long) -> Unit,
    onSettings: () -> Unit,
    viewModel: HomeViewModel = viewModel(factory = HomeViewModel.Factory),
) {
    val container = LocalAppContainer.current
    val context = LocalContext.current
    val reducedMotion = LocalReducedMotion.current
    val settings by container.settingsRepository.settings
        .collectAsStateWithLifecycle(initialValue = AppSettings())
    val items by viewModel.items.collectAsStateWithLifecycle()
    val query by viewModel.queryFlow.collectAsStateWithLifecycle()
    val sort by viewModel.sortFlow.collectAsStateWithLifecycle()
    val viewMode by viewModel.viewMode.collectAsStateWithLifecycle()
    val hasLoaded by viewModel.hasLoaded.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.messages.collect { res ->
            snackbarHostState.showSnackbar(context.getString(res))
        }
    }

    var itemToDelete by remember { mutableStateOf<QrItem?>(null) }
    val deleteItem: (QrItem) -> Unit = { item ->
        if (settings.confirmDelete) {
            itemToDelete = item
        } else {
            viewModel.delete(item)
        }
    }

    // Avoid flashing a skeleton for very fast database loads.
    var showSkeleton by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(150)
        showSkeleton = true
    }

    val gridState = rememberLazyGridState()
    val listState = rememberLazyListState()
    val fabExpanded by remember {
        derivedStateOf {
            if (viewMode == ViewMode.GRID) {
                gridState.firstVisibleItemIndex == 0
            } else {
                listState.firstVisibleItemIndex == 0
            }
        }
    }

    val providerCount = remember(items) {
        items.map { it.provider.trim().lowercase() }.distinct().size
    }
    val vaultEmpty = hasLoaded && items.isEmpty() && query.isBlank()
    val content = when {
        !hasLoaded -> HomeContent.LOADING
        vaultEmpty -> HomeContent.EMPTY
        items.isEmpty() -> HomeContent.NO_RESULTS
        viewMode == ViewMode.GRID -> HomeContent.GRID
        else -> HomeContent.LIST
    }
    val transitionMillis = if (reducedMotion) 0 else Motion.Medium

    Scaffold(
        floatingActionButton = { AddFab(expanded = fabExpanded, onClick = onAdd) },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { padding ->
        CenteredContent(
            modifier = Modifier.padding(padding),
            maxWidth = Sizes.homeMaxWidth,
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                HomeHeader(
                    hasLoaded = hasLoaded,
                    count = items.size,
                    providers = providerCount,
                    onSettings = onSettings,
                )

                AnimatedVisibility(
                    visible = !vaultEmpty,
                    enter = fadeIn(motionTween()) + expandVertically(motionTween()),
                    exit = fadeOut(motionTween()) + shrinkVertically(motionTween()),
                ) {
                    Column {
                        SearchField(
                            query = query,
                            onQueryChange = viewModel::onQueryChange,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                        )
                        HomeToolbar(
                            sort = sort,
                            onSortChange = viewModel::onSortChange,
                            viewMode = viewMode,
                            onToggleView = viewModel::toggleViewMode,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                        )
                    }
                }

                AnimatedContent(
                    targetState = content,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    transitionSpec = {
                        fadeIn(animationSpec = tween(transitionMillis)) togetherWith
                            fadeOut(animationSpec = tween(transitionMillis / 2))
                    },
                    label = "homeContent",
                ) { target ->
                    when (target) {
                        HomeContent.LOADING -> {
                            if (showSkeleton) {
                                QrSkeletonGrid(contentPadding = ListContentPadding)
                            } else {
                                Spacer(Modifier.fillMaxSize())
                            }
                        }

                        HomeContent.EMPTY -> EmptyState(
                            title = stringResource(R.string.empty_state_title),
                            body = stringResource(R.string.empty_state_body),
                            actionLabel = stringResource(R.string.add_qr),
                            onAction = onAdd,
                        )

                        HomeContent.NO_RESULTS -> EmptyState(
                            title = stringResource(R.string.empty_search_title),
                            body = stringResource(R.string.empty_search_body, query),
                            actionLabel = null,
                            onAction = null,
                            icon = Icons.Filled.SearchOff,
                            showBadge = false,
                        )

                        HomeContent.GRID -> LazyVerticalGrid(
                            state = gridState,
                            columns = GridCells.Adaptive(minSize = 156.dp),
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = ListContentPadding,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            items(items, key = { it.id }) { item ->
                                val itemModifier = if (reducedMotion) {
                                    Modifier.animateItem(
                                        fadeInSpec = null,
                                        placementSpec = null,
                                        fadeOutSpec = null,
                                    )
                                } else {
                                    Modifier.animateItem()
                                }
                                val imageFile = remember(item.imagePath) {
                                    container.imageStorage.fileFor(item.imagePath)
                                }
                                QrGridCard(
                                    imageFile = imageFile,
                                    item = item,
                                    onClick = { onOpen(item.id) },
                                    onEdit = { onEdit(item.id) },
                                    onDelete = { deleteItem(item) },
                                    modifier = itemModifier,
                                )
                            }
                        }

                        HomeContent.LIST -> LazyColumn(
                            state = listState,
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = ListContentPadding,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            items(items, key = { it.id }) { item ->
                                val itemModifier = if (reducedMotion) {
                                    Modifier.animateItem(
                                        fadeInSpec = null,
                                        placementSpec = null,
                                        fadeOutSpec = null,
                                    )
                                } else {
                                    Modifier.animateItem()
                                }
                                val imageFile = remember(item.imagePath) {
                                    container.imageStorage.fileFor(item.imagePath)
                                }
                                QrListCard(
                                    imageFile = imageFile,
                                    item = item,
                                    onClick = { onOpen(item.id) },
                                    onEdit = { onEdit(item.id) },
                                    onDelete = { deleteItem(item) },
                                    modifier = itemModifier,
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    itemToDelete?.let { item ->
        DeleteQrDialog(
            name = item.name,
            onConfirm = {
                itemToDelete = null
                viewModel.delete(item)
            },
            onDismiss = { itemToDelete = null },
        )
    }
}

@Composable
private fun HomeHeader(
    hasLoaded: Boolean,
    count: Int,
    providers: Int,
    onSettings: () -> Unit,
) {
    val resources = LocalContext.current.resources
    val summary = when {
        !hasLoaded -> ""
        count == 0 -> stringResource(R.string.home_summary_empty)
        else -> stringResource(
            R.string.home_summary_join,
            resources.getQuantityString(R.plurals.qr_count, count, count),
            resources.getQuantityString(R.plurals.provider_count, providers, providers),
        )
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 8.dp, top = 12.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BrandMark(size = 44.dp)
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.home_title),
                style = MaterialTheme.typography.titleLarge,
                maxLines = 1,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                text = summary,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        IconButton(onClick = onSettings) {
            Icon(
                imageVector = Icons.Filled.Settings,
                contentDescription = stringResource(R.string.settings_title),
            )
        }
    }
}

@Composable
private fun SearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val focusManager = LocalFocusManager.current
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val borderColor by animateColorAsState(
        targetValue = if (focused) {
            MaterialTheme.colorScheme.secondary
        } else {
            MaterialTheme.colorScheme.outlineVariant
        },
        animationSpec = motionTween(Motion.Short),
        label = "searchBorder",
    )
    TextField(
        value = query,
        onValueChange = onQueryChange,
        modifier = modifier
            .fillMaxWidth()
            .border(
                width = if (focused) 1.5.dp else 1.dp,
                color = borderColor,
                shape = MaterialTheme.shapes.large,
            ),
        interactionSource = interaction,
        placeholder = {
            Text(
                text = stringResource(R.string.search_hint),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
        trailingIcon = {
            AnimatedVisibility(
                visible = query.isNotEmpty(),
                enter = fadeIn(motionTween(Motion.Short)),
                exit = fadeOut(motionTween(Motion.Short)),
            ) {
                IconButton(onClick = { onQueryChange("") }) {
                    Icon(
                        imageVector = Icons.Filled.Clear,
                        contentDescription = stringResource(R.string.clear_search),
                    )
                }
            }
        },
        singleLine = true,
        shape = MaterialTheme.shapes.large,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
        colors = TextFieldDefaults.colors(
            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
            disabledContainerColor = MaterialTheme.colorScheme.surfaceContainer,
            errorContainerColor = MaterialTheme.colorScheme.surfaceContainer,
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent,
            disabledIndicatorColor = Color.Transparent,
            errorIndicatorColor = Color.Transparent,
        ),
    )
}

@Composable
private fun HomeToolbar(
    sort: SortOption,
    onSortChange: (SortOption) -> Unit,
    viewMode: ViewMode,
    onToggleView: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        SortChip(selected = sort, onSelect = onSortChange, modifier = Modifier.weight(1f, fill = false))
        Spacer(Modifier.width(12.dp))
        ViewModeSwitch(mode = viewMode, onToggle = onToggleView)
    }
}

@Composable
private fun SortChip(
    selected: SortOption,
    onSelect: (SortOption) -> Unit,
    modifier: Modifier = Modifier,
) {
    var expanded by remember { mutableStateOf(false) }
    val sortLabel = stringResource(R.string.sort)
    val selectedLabel = stringResource(selected.labelRes)
    val description = stringResource(R.string.sort_by_format, sortLabel, selectedLabel)
    Box(modifier = modifier) {
        AssistChip(
            onClick = { expanded = true },
            modifier = Modifier.semantics { contentDescription = description },
            label = {
                Text(
                    text = selectedLabel,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Sort,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
            },
            trailingIcon = {
                Icon(
                    imageVector = Icons.Filled.ArrowDropDown,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
            },
        )
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            SortOption.entries.forEach { option ->
                val isSelected = option == selected
                DropdownMenuItem(
                    text = {
                        Text(
                            text = stringResource(option.labelRes),
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.secondary
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                        )
                    },
                    onClick = {
                        expanded = false
                        onSelect(option)
                    },
                    leadingIcon = {
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Filled.Check,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                            )
                        }
                    },
                )
            }
        }
    }
}

@Composable
private fun ViewModeSwitch(
    mode: ViewMode,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(modifier = Modifier.padding(3.dp).selectableGroup()) {
            ViewModeOption(
                icon = Icons.Filled.GridView,
                description = stringResource(R.string.grid_view),
                selected = mode == ViewMode.GRID,
                onClick = { if (mode != ViewMode.GRID) onToggle() },
            )
            ViewModeOption(
                icon = Icons.AutoMirrored.Filled.List,
                description = stringResource(R.string.list_view),
                selected = mode == ViewMode.LIST,
                onClick = { if (mode != ViewMode.LIST) onToggle() },
            )
        }
    }
}

@Composable
private fun ViewModeOption(
    icon: ImageVector,
    description: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val container by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
        animationSpec = motionTween(Motion.Short),
        label = "viewModeContainer",
    )
    val tint by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.onPrimary
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        animationSpec = motionTween(Motion.Short),
        label = "viewModeTint",
    )
    Box(
        modifier = Modifier
            .size(width = 48.dp, height = 42.dp)
            .clip(CircleShape)
            .background(container)
            .selectable(selected = selected, onClick = onClick, role = Role.RadioButton),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = description,
            tint = tint,
            modifier = Modifier.size(20.dp),
        )
    }
}

@Composable
private fun AddFab(
    expanded: Boolean,
    onClick: () -> Unit,
) {
    val label = stringResource(R.string.add_qr)
    ExtendedFloatingActionButton(
        onClick = onClick,
        expanded = expanded,
        icon = {
            Icon(
                imageVector = Icons.Filled.Add,
                contentDescription = if (expanded) null else label,
            )
        },
        text = { Text(text = label) },
        shape = MaterialTheme.shapes.large,
        containerColor = MaterialTheme.colorScheme.secondary,
        contentColor = MaterialTheme.colorScheme.onSecondary,
        elevation = FloatingActionButtonDefaults.elevation(
            defaultElevation = 3.dp,
            pressedElevation = 1.dp,
        ),
    )
}
