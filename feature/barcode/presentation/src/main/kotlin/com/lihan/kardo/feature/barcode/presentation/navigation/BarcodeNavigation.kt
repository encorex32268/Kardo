package com.lihan.kardo.feature.barcode.presentation.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.compose.navigation
import com.lihan.kardo.feature.barcode.presentation.createedit.CreateEditRoot
import com.lihan.kardo.feature.barcode.presentation.home.KardoHomeRoot
import com.lihan.kardo.feature.barcode.presentation.list.KardoListRoot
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
            KardoHomeRoot(
                onNavigateToList = {
                    navController.navigate(KardoListRoute)
                }
            )
        }
        composable<KardoListRoute> {
            KardoListRoot(
                onNavigateBack = {
                    navController.popBackStack()
                },
                onNavigateToCreate = {
                    navController.navigate(CreateEditRoute(barcodeId = null))
                },
                onNavigateToEdit = { barcodeId ->
                    navController.navigate(CreateEditRoute(barcodeId = barcodeId))
                }
            )
        }
        composable<CreateEditRoute> {
            CreateEditRoot(
                onNavigateBack = {
                    navController.popBackStack()
                }
            )
        }
    }
}
