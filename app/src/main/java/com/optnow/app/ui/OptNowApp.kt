package com.optnow.app.ui

import android.content.ActivityNotFoundException
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.optnow.app.MainViewModel
import com.optnow.app.ui.screens.CleanerScreen
import com.optnow.app.ui.screens.FilesScreen
import com.optnow.app.ui.screens.HomeScreen
import com.optnow.app.ui.screens.PermissionScreen
import com.optnow.app.util.Permissions

private enum class Tab(val label: String, val icon: ImageVector) {
    HOME("Home", Icons.Rounded.Home),
    FILES("Files", Icons.Rounded.Folder),
    CLEANER("Cleaner", Icons.Rounded.CleaningServices),
}

@Composable
fun OptNowApp(vm: MainViewModel = viewModel()) {
    val context = LocalContext.current
    var hasAccess by remember { mutableStateOf(Permissions.hasStorageAccess(context)) }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        val before = hasAccess
        hasAccess = Permissions.hasStorageAccess(context)
        vm.refreshVolumes()
        vm.loadAppCache()
        if (!before && hasAccess) vm.startScan()
    }

    val legacyLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        hasAccess = Permissions.hasStorageAccess(context)
        if (hasAccess) vm.startScan()
    }

    if (!hasAccess) {
        PermissionScreen(onGrant = {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                try {
                    context.startActivity(Permissions.allFilesAccessIntent(context))
                } catch (e: ActivityNotFoundException) {
                    context.startActivity(Permissions.allFilesAccessFallbackIntent())
                }
            } else {
                legacyLauncher.launch(Permissions.legacyStoragePermissions)
            }
        })
        return
    }

    val state by vm.state.collectAsStateWithLifecycle()
    val visibleFiles by vm.visibleFiles.collectAsStateWithLifecycle()
    var tab by rememberSaveable { mutableIntStateOf(Tab.HOME.ordinal) }
    val snackbar = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        vm.messages.collect { snackbar.showSnackbar(it) }
    }

    val topFiles = remember(state.files) {
        state.files.sortedByDescending { it.size }.take(5)
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0),
        snackbarHost = { SnackbarHost(snackbar) },
        bottomBar = {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
                Tab.entries.forEach { t ->
                    NavigationBarItem(
                        selected = tab == t.ordinal,
                        onClick = { tab = t.ordinal },
                        icon = { Icon(t.icon, null) },
                        label = { Text(t.label) },
                    )
                }
            }
        },
    ) { padding ->
        when (Tab.entries[tab]) {
            Tab.HOME -> HomeScreen(
                state = state,
                topFiles = topFiles,
                onScan = vm::startScan,
                onCancelScan = vm::cancelScan,
                onOpenCategory = { cat ->
                    vm.setCategoryFilter(cat)
                    tab = Tab.FILES.ordinal
                },
                onOpenCleaner = { tab = Tab.CLEANER.ordinal },
                contentPadding = padding,
            )

            Tab.FILES -> FilesScreen(
                state = state,
                files = visibleFiles,
                onCategory = vm::setCategoryFilter,
                onVolume = vm::setVolumeFilter,
                onSort = vm::setSort,
                onQuery = vm::setQuery,
                onDelete = vm::deleteFiles,
                onGoScan = {
                    tab = Tab.HOME.ordinal
                    vm.startScan()
                },
                contentPadding = padding,
            )

            Tab.CLEANER -> CleanerScreen(
                state = state,
                onScan = vm::startJunkScan,
                onCancel = vm::cancelJunkScan,
                onToggleItem = vm::toggleJunkItem,
                onToggleGroup = vm::toggleJunkGroup,
                onClean = vm::cleanSelected,
                onReloadAppCache = vm::loadAppCache,
                contentPadding = padding,
            )
        }
    }
}
