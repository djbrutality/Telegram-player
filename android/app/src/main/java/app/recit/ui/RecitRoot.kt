package app.recit.ui

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import app.recit.ui.components.MiniPlayer
import app.recit.ui.edit.EditBookScreen
import app.recit.ui.importer.ImportScreen
import app.recit.ui.library.LibraryScreen
import app.recit.ui.player.PlayerScreen
import app.recit.ui.player.PlayerViewModel
import app.recit.ui.settings.SettingsScreen

private object Routes {
    const val LIBRARY = "library"
    const val PLAYER = "player"
    const val IMPORT = "import"
    const val EDIT = "edit/{bookId}"
    const val SETTINGS = "settings"
    fun edit(bookId: Long) = "edit/$bookId"
}

@Composable
fun RecitRoot() {
    val nav = rememberNavController()
    val backStack by nav.currentBackStackEntryAsState()
    val route = backStack?.destination?.route
    // ViewModel de lecture partagé par le mini-lecteur et le lecteur plein écran.
    val playerViewModel: PlayerViewModel = hiltViewModel()
    val nowPlaying by playerViewModel.ui.collectAsStateWithLifecycle()

    val openPlayer: () -> Unit = {
        if (nav.currentDestination?.route != Routes.PLAYER) nav.navigate(Routes.PLAYER) { launchSingleTop = true }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            val np = nowPlaying
            if (np != null && route != Routes.PLAYER) {
                MiniPlayer(
                    ui = np,
                    onOpen = openPlayer,
                    onTogglePlay = playerViewModel::togglePlayPause,
                    onSkipBack = playerViewModel::skipBack,
                )
            }
        },
    ) { padding ->
        NavHost(
            navController = nav,
            startDestination = Routes.LIBRARY,
            modifier = Modifier
                .padding(padding)
                .consumeWindowInsets(padding),
        ) {
            composable(Routes.LIBRARY) {
                LibraryScreen(
                    viewModel = hiltViewModel(),
                    onOpenPlayer = openPlayer,
                    onImport = { nav.navigate(Routes.IMPORT) },
                    onEdit = { nav.navigate(Routes.edit(it)) },
                    onSettings = { nav.navigate(Routes.SETTINGS) },
                )
            }
            composable(Routes.PLAYER) {
                PlayerScreen(viewModel = playerViewModel, onClose = { nav.popBackStack() })
            }
            composable(Routes.IMPORT) {
                ImportScreen(viewModel = hiltViewModel(), onDone = { nav.popBackStack() })
            }
            composable(
                Routes.EDIT,
                arguments = listOf(navArgument("bookId") { type = NavType.LongType }),
            ) {
                EditBookScreen(viewModel = hiltViewModel(), onDone = { nav.popBackStack() })
            }
            composable(Routes.SETTINGS) {
                SettingsScreen(viewModel = hiltViewModel(), onBack = { nav.popBackStack() })
            }
        }
    }
}
