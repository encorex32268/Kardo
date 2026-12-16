package com.lihan.kardo

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.rememberNavController
import com.lihan.kardo.core.designsystem.theme.KardoTheme
import com.lihan.kardo.feature.barcode.presentation.navigation.BarcodeGraphRoute
import com.lihan.kardo.feature.barcode.presentation.navigation.barcodeGraph

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            KardoTheme {
                val navController = rememberNavController()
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
}
