package com.gamebooster.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.gamebooster.app.di.AppContainer
import com.gamebooster.app.domain.model.AppSettings
import com.gamebooster.app.presentation.navigation.GameBoosterBottomBar
import com.gamebooster.app.presentation.navigation.NavTab
import com.gamebooster.app.presentation.screens.games.GamesScreen
import com.gamebooster.app.presentation.screens.games.GamesViewModel
import com.gamebooster.app.presentation.screens.home.HomeScreen
import com.gamebooster.app.presentation.screens.home.HomeViewModel
import com.gamebooster.app.presentation.screens.network.NetworkScreen
import com.gamebooster.app.presentation.screens.network.NetworkViewModel
import com.gamebooster.app.presentation.screens.performance.PerformanceScreen
import com.gamebooster.app.presentation.screens.performance.PerformanceViewModel
import com.gamebooster.app.presentation.screens.security.SecurityScreen
import com.gamebooster.app.presentation.screens.security.SecurityViewModel
import com.gamebooster.app.presentation.screens.settings.SettingsScreen
import com.gamebooster.app.presentation.screens.settings.SettingsViewModel
import com.gamebooster.app.presentation.screens.splash.SplashScreen
import com.gamebooster.app.presentation.theme.GameBoosterTheme
import com.gamebooster.app.utils.SimpleViewModelFactory

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val container = (application as GameBoosterApp).container

        setContent {
            val settings by container.settingsRepository.settings
                .collectAsStateWithLifecycle(initialValue = AppSettings())

            GameBoosterTheme(themeStyle = settings.themeStyle) {
                var showSplash by rememberSaveable { mutableStateOf(true) }

                Crossfade(
                    targetState = showSplash,
                    animationSpec = tween(420),
                    label = "splash_crossfade"
                ) { isSplash ->
                    if (isSplash) {
                        SplashScreen(onFinished = { showSplash = false })
                    } else {
                        GameBoosterMainShell(container = container)
                    }
                }
            }
        }
    }
}

@Composable
private fun GameBoosterMainShell(container: AppContainer) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    val navigateToTab: (NavTab) -> Unit = { tab ->
        if (currentRoute != tab.route) {
            navController.navigate(tab.route) {
                popUpTo(NavTab.HOME.route) { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        bottomBar = {
            GameBoosterBottomBar(
                currentRoute = currentRoute,
                onNavigate = navigateToTab
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(bottom = innerPadding.calculateBottomPadding())
        ) {
            NavHost(
                navController = navController,
                startDestination = NavTab.HOME.route,
                enterTransition = { fadeIn(tween(220)) },
                exitTransition = { fadeOut(tween(180)) }
            ) {
                composable(NavTab.HOME.route) {
                    val vm: HomeViewModel = viewModel(
                        factory = SimpleViewModelFactory {
                            HomeViewModel(
                                container.monitoringRepository,
                                container.settingsRepository,
                                container.applyGamingModeUseCase
                            )
                        }
                    )
                    HomeScreen(
                        viewModel = vm,
                        onNavigateToGames = { navigateToTab(NavTab.GAMES) },
                        onNavigateToNetwork = { navigateToTab(NavTab.NETWORK) }
                    )
                }
                composable(NavTab.GAMES.route) {
                    val vm: GamesViewModel = viewModel(
                        factory = SimpleViewModelFactory {
                            GamesViewModel(
                                container.gameRepository,
                                container.settingsRepository,
                                container.applyGamingModeUseCase
                            )
                        }
                    )
                    GamesScreen(viewModel = vm)
                }
                composable(NavTab.PERFORMANCE.route) {
                    val vm: PerformanceViewModel = viewModel(
                        factory = SimpleViewModelFactory {
                            PerformanceViewModel(
                                container.settingsRepository,
                                container.monitoringRepository,
                                container.applyGamingModeUseCase
                            )
                        }
                    )
                    PerformanceScreen(viewModel = vm)
                }
                composable(NavTab.NETWORK.route) {
                    val vm: NetworkViewModel = viewModel(
                        factory = SimpleViewModelFactory {
                            NetworkViewModel(
                                container.networkRepository,
                                container.settingsRepository
                            )
                        }
                    )
                    NetworkScreen(viewModel = vm)
                }
                composable(NavTab.SECURITY.route) {
                    val vm: SecurityViewModel = viewModel(
                        factory = SimpleViewModelFactory {
                            SecurityViewModel(container.securityRepository)
                        }
                    )
                    SecurityScreen(viewModel = vm)
                }
                composable(NavTab.SETTINGS.route) {
                    val vm: SettingsViewModel = viewModel(
                        factory = SimpleViewModelFactory {
                            SettingsViewModel(
                                container.settingsRepository,
                                container.monitoringRepository
                            )
                        }
                    )
                    SettingsScreen(viewModel = vm)
                }
            }
        }
    }
}
