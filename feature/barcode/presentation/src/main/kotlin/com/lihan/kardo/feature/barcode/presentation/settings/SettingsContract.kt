package com.lihan.kardo.feature.barcode.presentation.settings

import androidx.compose.runtime.Immutable
import com.lihan.kardo.core.domain.AppIcon
import com.lihan.kardo.core.domain.AppThemePack
import com.lihan.kardo.core.domain.SupporterError
import com.lihan.kardo.core.domain.SupporterPurchaseState
import com.lihan.kardo.core.domain.ThemeMode
import com.lihan.kardo.core.presentation.UiText
import com.lihan.kardo.feature.barcode.domain.model.BarcodeBackupError

@Immutable
data class SettingsState(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val themePack: AppThemePack = AppThemePack.CLASSIC,
    val showBrandPill: Boolean = true,
    val brandPillText: String = "",
    val appIcon: AppIcon = AppIcon.DEFAULT,
    val isSupporter: Boolean = false,
    val localizedPrice: String? = null,
    val purchaseState: SupporterPurchaseState = SupporterPurchaseState.IDLE,
    val supporterError: SupporterError? = null,
    val isDebugOverrideEnabled: Boolean = false,
    val isSupporterSheetVisible: Boolean = false,
    val isDeveloperNoteSheetVisible: Boolean = false,
    val isBackupOperationInProgress: Boolean = false,
    val appVersionName: String = "",
    val isDebugBuild: Boolean = false
)

sealed interface SettingsAction {
    data object OnBackClick : SettingsAction
    data class OnToggleTheme(val currentlyDark: Boolean) : SettingsAction
    data class OnSelectThemeMode(val mode: ThemeMode) : SettingsAction
    data class OnSelectThemePack(val pack: AppThemePack) : SettingsAction
    data class OnToggleShowBrandPill(val show: Boolean) : SettingsAction
    data class OnBrandPillTextChange(val text: String) : SettingsAction
    data class OnSelectAppIcon(val icon: AppIcon) : SettingsAction
    data object OnOpenSupporterSheet : SettingsAction
    data object OnDismissSupporterSheet : SettingsAction
    data object OnOpenDeveloperNoteSheet : SettingsAction
    data object OnDismissDeveloperNoteSheet : SettingsAction
    data object OnPurchaseSupporterClick : SettingsAction
    data object OnRestorePurchaseClick : SettingsAction
    data class OnToggleDebugSupporter(val enabled: Boolean) : SettingsAction
    data object OnDismissError : SettingsAction
    data object OnExportBackupClick : SettingsAction
    data object OnExportWriteSuccess : SettingsAction
    data object OnExportCancelled : SettingsAction
    data class OnExportWriteError(val error: BarcodeBackupError) : SettingsAction
    data object OnImportBackupClick : SettingsAction
    data class OnImportContentLoaded(val rawJson: String) : SettingsAction
    data object OnImportCancelled : SettingsAction
    data class OnImportIoError(val error: BarcodeBackupError) : SettingsAction
}

sealed interface SettingsEvent {
    data object NavigateBack : SettingsEvent
    data object LaunchSupporterPurchase : SettingsEvent
    data class LaunchExportDocument(val suggestedFileName: String) : SettingsEvent
    data object LaunchImportDocument : SettingsEvent
    data class ShowMessage(val message: UiText) : SettingsEvent
}
