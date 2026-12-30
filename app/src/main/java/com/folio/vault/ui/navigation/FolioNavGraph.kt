package com.folio.vault.ui.navigation

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Icon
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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.folio.vault.data.local.FolderColor
import com.folio.vault.data.repository.FolioRepository
import com.folio.vault.ui.components.AddActionSheet
import com.folio.vault.ui.components.FolioBottomBar
import com.folio.vault.ui.components.FolioTab
import com.folio.vault.ui.components.ImportProgressDialog
import com.folio.vault.ui.components.NewFolderSheet
import com.folio.vault.ui.components.QuickNoteSheet
import com.folio.vault.ui.screens.BrowseScreen
import com.folio.vault.ui.screens.FavouritesScreen
import com.folio.vault.ui.screens.PreviewScreen
import com.folio.vault.ui.screens.SettingsScreen
import com.folio.vault.ui.screens.TrashScreen
import com.folio.vault.ui.theme.FolioMotion
import com.folio.vault.ui.theme.FolioShapes
import com.folio.vault.ui.theme.FolioTheme
import com.folio.vault.ui.theme.FolioType
import com.folio.vault.ui.viewmodel.BrowseViewModel
import com.folio.vault.ui.viewmodel.FavouritesViewModel
import com.folio.vault.ui.viewmodel.FolioViewModelFactory
import com.folio.vault.ui.viewmodel.PreviewViewModel
import com.folio.vault.ui.viewmodel.TrashViewModel
import com.folio.vault.ui.viewmodel.VaultSharedViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable

@Serializable
data class BrowseRoute(val folderId: String? = null)

@Serializable
data object FavouritesRoute

@Serializable
data object SettingsRoute

@Serializable
data object TrashRoute

@Serializable
data class PreviewRoute(val itemId: String)

@Composable
fun FolioAppShell(
    repository: FolioRepository,
    sharedViewModel: VaultSharedViewModel
) {
    val navController = rememberNavController()
    val colors = FolioTheme.colors
    val scope = rememberCoroutineScope()

    val backStackEntry by navController.currentBackStackEntryAsState()
    val destination = backStackEntry?.destination
    val importProgress by sharedViewModel.importProgress.collectAsStateWithLifecycle()

    var showAddSheet by remember { mutableStateOf(false) }
    var showNewFolderSheet by remember { mutableStateOf(false) }
    var showQuickNoteSheet by remember { mutableStateOf(false) }
    var activeFolderIdForAdd by remember { mutableStateOf<String?>(null) }
    var activeFolderNameForAdd by remember { mutableStateOf("Folio Vault") }
    var activeSiblingNamesForAdd by remember { mutableStateOf<List<String>>(emptyList()) }
    var activeSelectionBarVisible by remember { mutableStateOf(false) }

    var bannerMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        sharedViewModel.notices.collect { message ->
            bannerMessage = message
            delay(4200L)
            if (bannerMessage == message) {
                bannerMessage = null
            }
        }
    }

    val openFilesLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris: List<Uri> ->
        if (uris.isNotEmpty()) {
            sharedViewModel.importFiles(uris, activeFolderIdForAdd)
        }
    }

    val isTopLevelTab = destination?.hasRoute<BrowseRoute>() == true ||
        destination?.hasRoute<FavouritesRoute>() == true ||
        destination?.hasRoute<SettingsRoute>() == true

    val selectedTab = when {
        destination?.hasRoute<FavouritesRoute>() == true -> FolioTab.FAVOURITES
        destination?.hasRoute<SettingsRoute>() == true -> FolioTab.SETTINGS
        else -> FolioTab.BROWSE
    }

    LaunchedEffect(backStackEntry) {
        val entry = backStackEntry
        if (entry != null && entry.destination.hasRoute<BrowseRoute>()) {
            val route = entry.toRoute<BrowseRoute>()
            activeFolderIdForAdd = route.folderId
            val folder = route.folderId?.let { repository.getItem(it) }
            activeFolderNameForAdd = folder?.name ?: "Folio Vault"
        } else if (entry != null && (entry.destination.hasRoute<FavouritesRoute>() || entry.destination.hasRoute<SettingsRoute>())) {
            activeFolderIdForAdd = null
            activeFolderNameForAdd = "Folio Vault"
            activeSelectionBarVisible = false
        } else {
            activeSelectionBarVisible = false
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas)
    ) {
        NavHost(
            navController = navController,
            startDestination = BrowseRoute(folderId = null),
            enterTransition = {
                slideIntoContainer(
                    towards = AnimatedContentTransitionScope.SlideDirection.Start,
                    animationSpec = tween(FolioMotion.NAV_TRANSITION_MS)
                ) + fadeIn(tween(240))
            },
            exitTransition = {
                slideOutOfContainer(
                    towards = AnimatedContentTransitionScope.SlideDirection.Start,
                    animationSpec = tween(FolioMotion.NAV_TRANSITION_MS),
                    targetOffset = { it / 4 }
                ) + fadeOut(tween(220))
            },
            popEnterTransition = {
                slideIntoContainer(
                    towards = AnimatedContentTransitionScope.SlideDirection.End,
                    animationSpec = tween(FolioMotion.NAV_TRANSITION_MS),
                    initialOffset = { it / 4 }
                ) + fadeIn(tween(240))
            },
            popExitTransition = {
                slideOutOfContainer(
                    towards = AnimatedContentTransitionScope.SlideDirection.End,
                    animationSpec = tween(FolioMotion.NAV_TRANSITION_MS)
                ) + fadeOut(tween(220))
            }
        ) {
            composable<BrowseRoute> { entry ->
                val vm: BrowseViewModel = viewModel(viewModelStoreOwner = entry, factory = FolioViewModelFactory)
                val uiState by vm.uiState.collectAsStateWithLifecycle()

                LaunchedEffect(uiState.isSelectionMode, uiState.activeSiblingNames, uiState.currentFolder) {
                    if (entry == backStackEntry) {
                        activeSelectionBarVisible = uiState.isSelectionMode
                        activeSiblingNamesForAdd = uiState.activeSiblingNames
                        activeFolderIdForAdd = uiState.folderId
                        activeFolderNameForAdd = uiState.currentFolder?.name ?: "Folio Vault"
                    }
                }

                BrowseScreen(
                    viewModel = vm,
                    sharedViewModel = sharedViewModel,
                    onOpenFolder = { subId ->
                        navController.navigate(BrowseRoute(folderId = subId))
                    },
                    onNavigateBack = {
                        navController.popBackStack()
                    },
                    onBreadcrumbRoot = {
                        navController.popBackStack(BrowseRoute(folderId = null), inclusive = false)
                    },
                    onBreadcrumbFolder = { targetFolderId ->
                        navController.popBackStack(BrowseRoute(folderId = targetFolderId), inclusive = false)
                    },
                    onOpenPreview = { itemId ->
                        navController.navigate(PreviewRoute(itemId = itemId))
                    },
                    onOpenTrash = {
                        navController.navigate(TrashRoute)
                    }
                )
            }

            composable<FavouritesRoute>(
                enterTransition = { fadeIn(tween(180)) },
                exitTransition = { fadeOut(tween(180)) },
                popEnterTransition = { fadeIn(tween(180)) },
                popExitTransition = { fadeOut(tween(180)) }
            ) { entry ->
                val vm: FavouritesViewModel = viewModel(viewModelStoreOwner = entry, factory = FolioViewModelFactory)
                val uiState by vm.uiState.collectAsStateWithLifecycle()

                LaunchedEffect(uiState.isSelectionMode) {
                    if (entry == backStackEntry) {
                        activeSelectionBarVisible = uiState.isSelectionMode
                    }
                }

                FavouritesScreen(
                    viewModel = vm,
                    sharedViewModel = sharedViewModel,
                    onOpenFolder = { folderId ->
                        navController.navigate(BrowseRoute(folderId = folderId))
                    },
                    onOpenPreview = { itemId ->
                        navController.navigate(PreviewRoute(itemId = itemId))
                    }
                )
            }

            composable<SettingsRoute>(
                enterTransition = { fadeIn(tween(180)) },
                exitTransition = { fadeOut(tween(180)) },
                popEnterTransition = { fadeIn(tween(180)) },
                popExitTransition = { fadeOut(tween(180)) }
            ) {
                SettingsScreen(
                    sharedViewModel = sharedViewModel,
                    onOpenTrash = {
                        navController.navigate(TrashRoute)
                    }
                )
            }

            composable<TrashRoute> { entry ->
                val vm: TrashViewModel = viewModel(viewModelStoreOwner = entry, factory = FolioViewModelFactory)
                TrashScreen(
                    viewModel = vm,
                    sharedViewModel = sharedViewModel,
                    onBack = { navController.popBackStack() }
                )
            }

            composable<PreviewRoute> { entry ->
                val vm: PreviewViewModel = viewModel(viewModelStoreOwner = entry, factory = FolioViewModelFactory)
                PreviewScreen(
                    viewModel = vm,
                    sharedViewModel = sharedViewModel,
                    onBack = { navController.popBackStack() }
                )
            }
        }

        // Bottom Navigation Bar with prominent '+' action button
        AnimatedVisibility(
            visible = isTopLevelTab && !activeSelectionBarVisible,
            enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            FolioBottomBar(
                selectedTab = selectedTab,
                onSelectTab = { tab ->
                    when (tab) {
                        FolioTab.BROWSE -> {
                            if (selectedTab == FolioTab.BROWSE) {
                                navController.popBackStack(BrowseRoute(folderId = null), inclusive = false)
                            } else {
                                navController.navigate(BrowseRoute(folderId = null)) {
                                    popUpTo(BrowseRoute(folderId = null)) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            }
                        }
                        FolioTab.FAVOURITES -> {
                            navController.navigate(FavouritesRoute) {
                                popUpTo(BrowseRoute(folderId = null)) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                        FolioTab.SETTINGS -> {
                            navController.navigate(SettingsRoute) {
                                popUpTo(BrowseRoute(folderId = null)) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    }
                },
                onAddClick = {
                    scope.launch {
                        if (destination?.hasRoute<BrowseRoute>() != true) {
                            activeFolderIdForAdd = null
                            activeFolderNameForAdd = "Folio Vault"
                        }
                        showAddSheet = true
                    }
                }
            )
        }

        // Subtle non-intrusive notice banner (e.g., SAF source copy reminder)
        AnimatedVisibility(
            visible = bannerMessage != null,
            enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(
                    start = 16.dp,
                    end = 16.dp,
                    bottom = if (isTopLevelTab) 78.dp else 18.dp
                )
        ) {
            bannerMessage?.let { msg ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(FolioShapes.groupedCard)
                        .background(colors.elevatedSurface.copy(alpha = 0.96f))
                        .border(FolioMotion.hairlineThickness, colors.hairline.copy(alpha = 0.6f), FolioShapes.groupedCard)
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = colors.accent,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = msg,
                        style = FolioType.rowSubtitle,
                        color = colors.primaryLabel
                    )
                }
            }
        }
    }

    if (showAddSheet) {
        AddActionSheet(
            currentFolderName = activeFolderNameForAdd,
            onDismiss = { showAddSheet = false },
            onUploadFiles = {
                openFilesLauncher.launch(arrayOf("*/*"))
            },
            onNewFolder = {
                showNewFolderSheet = true
            },
            onQuickNote = {
                showQuickNoteSheet = true
            }
        )
    }

    if (showNewFolderSheet) {
        NewFolderSheet(
            existingNames = activeSiblingNamesForAdd,
            onDismiss = { showNewFolderSheet = false },
            onCreate = { name: String, color: FolderColor ->
                scope.launch {
                    val result = repository.createFolder(
                        rawName = name,
                        parentId = activeFolderIdForAdd,
                        colorTag = color
                    )
                    result.onSuccess {
                        showNewFolderSheet = false
                        sharedViewModel.postNotice("Created folder \"${it.name}\".")
                    }.onFailure { err ->
                        sharedViewModel.postNotice(err.message ?: "Unable to create folder.")
                    }
                }
            }
        )
    }

    if (showQuickNoteSheet) {
        QuickNoteSheet(
            onDismiss = { showQuickNoteSheet = false },
            onSave = { title, content ->
                scope.launch {
                    val result = repository.createQuickNote(
                        rawTitle = title,
                        content = content,
                        parentId = activeFolderIdForAdd
                    )
                    result.onSuccess {
                        showQuickNoteSheet = false
                        sharedViewModel.postNotice("Saved \"${it.name}\" privately.")
                    }.onFailure { err ->
                        sharedViewModel.postNotice(err.message ?: "Unable to save note.")
                    }
                }
            }
        )
    }

    importProgress?.let { progress ->
        ImportProgressDialog(
            progress = progress,
            onCancel = { sharedViewModel.cancelImport() }
        )
    }
}
