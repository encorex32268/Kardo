package com.lihan.kardo

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.rememberNavController
import com.lihan.kardo.core.designsystem.theme.KardoTheme
import com.lihan.kardo.feature.barcode.presentation.navigation.BarcodeGraphRoute
import com.lihan.kardo.feature.barcode.presentation.navigation.BarcodePreviewRoute
import com.lihan.kardo.feature.barcode.presentation.navigation.KardoDeepLink
import com.lihan.kardo.feature.barcode.presentation.navigation.KardoHomeRoute
import com.lihan.kardo.feature.barcode.presentation.navigation.KardoListRoute
import com.lihan.kardo.feature.barcode.presentation.navigation.barcodeGraph

class MainActivity : ComponentActivity() {

    private var pendingDeepLink by mutableStateOf<KardoDeepLink?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        pendingDeepLink = KardoDeepLink.parse(intent?.dataString)
        enableEdgeToEdge()
        setContent {
            KardoTheme {
                val navController = rememberNavController()

                LaunchedEffect(pendingDeepLink) {
                    when (val deepLink = pendingDeepLink) {
                        is KardoDeepLink.Barcode -> {
                            navController.navigate(
                                BarcodePreviewRoute(barcodeId = deepLink.barcodeId)
                            ) {
                                popUpTo<KardoHomeRoute> { inclusive = false }
                                launchSingleTop = true
                            }
                            pendingDeepLink = null
                        }

                        KardoDeepLink.List -> {
                            navController.navigate(KardoListRoute) {
                                popUpTo<KardoHomeRoute> { inclusive = false }
                                launchSingleTop = true
                            }
                            pendingDeepLink = null
                        }

                        null -> Unit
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
