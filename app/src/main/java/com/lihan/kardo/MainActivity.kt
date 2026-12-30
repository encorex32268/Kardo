package com.lihan.kardo

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.rememberNavController
import com.lihan.kardo.core.designsystem.theme.KardoTheme
import com.lihan.kardo.core.designsystem.theme.KardoThemeStyle
import com.lihan.kardo.core.domain.AppThemePack
import com.lihan.kardo.core.domain.SupporterRefreshOutcome
import com.lihan.kardo.core.domain.SupporterRepository
import com.lihan.kardo.core.domain.ThemeMode
import com.lihan.kardo.core.domain.ThemePreferencesRepository
import com.lihan.kardo.feature.barcode.domain.WidgetSyncNotifier
import com.lihan.kardo.feature.barcode.presentation.navigation.BarcodeGraphRoute
import com.lihan.kardo.feature.barcode.presentation.navigation.BarcodePreviewRoute
import com.lihan.kardo.feature.barcode.presentation.navigation.KardoDeepLink
import com.lihan.kardo.feature.barcode.presentation.navigation.KardoHomeRoute
import com.lihan.kardo.feature.barcode.presentation.navigation.KardoListRoute
import com.lihan.kardo.feature.barcode.presentation.navigation.barcodeGraph
import kotlinx.coroutines.launch
import org.koin.android.ext.android.inject

class MainActivity : ComponentActivity() {

    private val themePreferencesRepository: ThemePreferencesRepository by inject()
    private val supporterRepository: SupporterRepository by inject()
    private val widgetSyncNotifier: WidgetSyncNotifier by inject()
    private var pendingDeepLink by mutableStateOf<KardoDeepLink?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        pendingDeepLink = KardoDeepLink.parse(intent?.dataString)
        lifecycleScope.launch {
            val outcome = supporterRepository.refreshEntitlement(isUserInitiated = false)
            if (outcome is SupporterRefreshOutcome.NotOwned && outcome.downgraded) {
                widgetSyncNotifier.notifyWidgetDataChanged()
            }
        }
        enableEdgeToEdge()
        setContent {
            val themeMode by themePreferencesRepository.observeThemeMode()
                .collectAsStateWithLifecycle(initialValue = ThemeMode.SYSTEM)
            val themePack by themePreferencesRepository.observeThemePack()
                .collectAsStateWithLifecycle(initialValue = AppThemePack.CLASSIC)
            val systemDark = isSystemInDarkTheme()
            val darkTheme = when (themeMode) {
                ThemeMode.SYSTEM -> systemDark
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }

            val lastAppliedDarkTheme = remember {
                object {
                    var value: Boolean? = null
                }
            }
            SideEffect {
                if (lastAppliedDarkTheme.value != darkTheme) {
                    lastAppliedDarkTheme.value = darkTheme
                    enableEdgeToEdge(
                        statusBarStyle = if (darkTheme) {
                            SystemBarStyle.dark(Color.TRANSPARENT)
                        } else {
                            SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                        },
                        navigationBarStyle = if (darkTheme) {
                            SystemBarStyle.dark(Color.TRANSPARENT)
                        } else {
                            SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                        }
                    )
                }
            }

            KardoTheme(
                darkTheme = darkTheme,
                style = themePack.toKardoThemeStyle()
            ) {
                val navController = rememberNavController()

                val deepLink = pendingDeepLink
                if (deepLink != null) {
                    LaunchedEffect(deepLink) {
                        when (deepLink) {
                            is KardoDeepLink.Barcode -> {
                                navController.navigate(
                                    BarcodePreviewRoute(barcodeId = deepLink.barcodeId)
                                ) {
                                    popUpTo<KardoHomeRoute> { inclusive = false }
                                    launchSingleTop = true
                                }
                            }

                            KardoDeepLink.List -> {
                                navController.navigate(KardoListRoute) {
                                    popUpTo<KardoHomeRoute> { inclusive = false }
                                    launchSingleTop = true
                                }
                            }
                        }
                        pendingDeepLink = null
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = BarcodeGraphRoute,
                    modifier = Modifier.fillMaxSize()
                ) {
                    barcodeGraph(navController = navController)
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        pendingDeepLink = KardoDeepLink.parse(intent.dataString)
    }
}

private fun AppThemePack.toKardoThemeStyle(): KardoThemeStyle {
    return when (this) {
        AppThemePack.CLASSIC -> KardoThemeStyle.Classic
        AppThemePack.RETRO_RECEIPT -> KardoThemeStyle.RetroReceipt
        AppThemePack.POCKET_CONSOLE -> KardoThemeStyle.PocketConsole
        AppThemePack.MATCHA_PAPER -> KardoThemeStyle.MatchaPaper
        AppThemePack.CYBER_POP -> KardoThemeStyle.CyberPop
        AppThemePack.BERRY_SODA -> KardoThemeStyle.BerrySoda
    }
}
