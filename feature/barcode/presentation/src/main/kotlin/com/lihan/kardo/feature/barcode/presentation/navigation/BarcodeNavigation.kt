package com.lihan.kardo.feature.barcode.presentation.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.compose.navigation
import androidx.navigation.toRoute
import kotlinx.serialization.Serializable

@Serializable
data object BarcodeGraphRoute

@Serializable
data object KardoHomeRoute

@Serializable
data object KardoListRoute

@Serializable
data class CreateEditRoute(val barcodeId: String? = null)

fun NavGraphBuilder.barcodeGraph(
    navController: NavController
) {
    navigation<BarcodeGraphRoute>(startDestination = KardoHomeRoute) {
        composable<KardoHomeRoute> {
            KardoScreenPlaceholder()
        }
        composable<KardoListRoute> {
            KardoListScreenPlaceholder()
        }
        composable<CreateEditRoute> { backStackEntry ->
            val route: CreateEditRoute = backStackEntry.toRoute()
            CreateEditScreenPlaceholder(barcodeId = route.barcodeId)
        }
    }
}

@Composable
private fun KardoScreenPlaceholder() {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Text(text = "Kardo")
    }
}

@Composable
private fun KardoListScreenPlaceholder() {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Text(text = "Kardo List")
    }
}

@Composable
private fun CreateEditScreenPlaceholder(barcodeId: String?) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Text(text = if (barcodeId == null) "Create Barcode" else "Edit Barcode: $barcodeId")
    }
}
