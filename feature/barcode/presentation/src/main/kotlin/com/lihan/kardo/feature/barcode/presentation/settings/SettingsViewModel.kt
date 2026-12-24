package com.lihan.kardo.feature.barcode.presentation.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lihan.kardo.core.domain.AppBuildInfo
import com.lihan.kardo.core.domain.AppIcon
import com.lihan.kardo.core.domain.AppIconRepository
import com.lihan.kardo.core.domain.AppThemePack
import com.lihan.kardo.core.domain.Result
import com.lihan.kardo.core.domain.SupporterError
import com.lihan.kardo.core.domain.SupporterPurchaseLaunchResult
import com.lihan.kardo.core.domain.SupporterRefreshOutcome
import com.lihan.kardo.core.domain.SupporterRepository
import com.lihan.kardo.core.domain.ThemeMode
import com.lihan.kardo.core.domain.ThemePreferencesRepository
import com.lihan.kardo.core.domain.WidgetAppearancePreferencesRepository
import com.lihan.kardo.core.domain.WidgetBrandPillConfig
import com.lihan.kardo.core.presentation.UiText
import com.lihan.kardo.feature.barcode.domain.BarcodeBackupRepository
import com.lihan.kardo.feature.barcode.domain.WidgetSyncNotifier
import com.lihan.kardo.feature.barcode.domain.model.BarcodeExportPayload
import com.lihan.kardo.feature.barcode.presentation.R
import com.lihan.kardo.feature.barcode.presentation.backup.BarcodeBackupUiMessageMapper
import com.lihan.kardo.feature.barcode.presentation.backup.buildDefaultBackupFileName
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(
    private val themePreferencesRepository: ThemePreferencesRepository,
    private val widgetAppearancePreferencesRepository: WidgetAppearancePreferencesRepository,
    private val appIconRepository: AppIconRepository,
    private val supporterRepository: SupporterRepository,
    private val barcodeBackupRepository: BarcodeBackupRepository,
    private val widgetSyncNotifier: WidgetSyncNotifier,
    private val appBuildInfo: AppBuildInfo
) : ViewModel() {

    private enum class ActiveSettingsSheet {
        NONE,
        SUPPORTER_UNLOCK,
        DEVELOPER_NOTE
    }

    private val activeSheet = MutableStateFlow(ActiveSettingsSheet.NONE)
    private val isBackupOperationInProgress = MutableStateFlow(false)
    private var pendingExportPayload: BarcodeExportPayload? = null
    private val _events = Channel<SettingsEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    init {
        viewModelScope.launch {
            val outcome = supporterRepository.refreshEntitlement(isUserInitiated = false)
            if (outcome is SupporterRefreshOutcome.NotOwned && outcome.downgraded) {
                widgetSyncNotifier.notifyWidgetDataChanged()
            }
        }
    }

    private data class AppearanceSnapshot(
        val themeMode: ThemeMode,
        val themePack: AppThemePack,
        val pillConfig: WidgetBrandPillConfig,
        val appIcon: AppIcon
    )

    private val appearanceState = combine(
        themePreferencesRepository.observeThemeMode(),
        themePreferencesRepository.observeThemePack(),
        widgetAppearancePreferencesRepository.observeBrandPillConfig(),
        appIconRepository.observeAppIcon()
    ) { themeMode, themePack, pillConfig, appIcon ->
        AppearanceSnapshot(
            themeMode = themeMode,
            themePack = themePack,
            pillConfig = pillConfig,
            appIcon = appIcon
        )
    }

    val state = combine(
        appearanceState,
        supporterRepository.observeEntitlement(),
        activeSheet,
        isBackupOperationInProgress
    ) { appearance, entitlement, sheet, isBackupBusy ->
        SettingsState(
            themeMode = appearance.themeMode,
            themePack = appearance.themePack,
            showBrandPill = appearance.pillConfig.showBrandPill,
            brandPillText = appearance.pillConfig.customText,
            appIcon = appearance.appIcon,
            isSupporter = entitlement.isSupporter,
            localizedPrice = entitlement.localizedPrice,
            purchaseState = entitlement.purchaseState,
            supporterError = entitlement.error,
            isDebugOverrideEnabled = entitlement.isDebugOverrideEnabled,
            isSupporterSheetVisible = sheet == ActiveSettingsSheet.SUPPORTER_UNLOCK && !entitlement.isSupporter,
            isDeveloperNoteSheetVisible = sheet == ActiveSettingsSheet.DEVELOPER_NOTE && entitlement.isSupporter,
            isBackupOperationInProgress = isBackupBusy,
            appVersionName = appBuildInfo.versionName,
            isDebugBuild = appBuildInfo.isDebug
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SettingsState(
            appVersionName = appBuildInfo.versionName,
            isDebugBuild = appBuildInfo.isDebug
        )
    )

    fun onAction(action: SettingsAction) {
        when (action) {
            SettingsAction.OnBackClick -> {
                viewModelScope.launch {
                    _events.send(SettingsEvent.NavigateBack)
                }
            }

            is SettingsAction.OnToggleTheme -> {
                val nextMode = if (action.currentlyDark) ThemeMode.LIGHT else ThemeMode.DARK
                viewModelScope.launch {
                    themePreferencesRepository.setThemeMode(nextMode)
                    widgetSyncNotifier.notifyWidgetDataChanged()
                }
            }

            is SettingsAction.OnSelectThemeMode -> {
                viewModelScope.launch {
                    themePreferencesRepository.setThemeMode(action.mode)
                    widgetSyncNotifier.notifyWidgetDataChanged()
                }
            }

            is SettingsAction.OnSelectThemePack -> {
                val current = state.value
                if (action.pack != AppThemePack.CLASSIC && !current.isSupporter) {
                    activeSheet.value = ActiveSettingsSheet.SUPPORTER_UNLOCK
                    return
                }
                viewModelScope.launch {
                    themePreferencesRepository.setThemePack(action.pack)
                    widgetSyncNotifier.notifyWidgetDataChanged()
                }
            }

            is SettingsAction.OnToggleShowBrandPill -> {
                if (!state.value.isSupporter) {
                    activeSheet.value = ActiveSettingsSheet.SUPPORTER_UNLOCK
                    return
                }
                viewModelScope.launch {
                    widgetAppearancePreferencesRepository.setShowBrandPill(action.show)
                    widgetSyncNotifier.notifyWidgetDataChanged()
                }
            }

            is SettingsAction.OnBrandPillTextChange -> {
                if (!state.value.isSupporter) {
                    activeSheet.value = ActiveSettingsSheet.SUPPORTER_UNLOCK
                    return
                }
                val sanitized = WidgetBrandPillConfig.sanitize(action.text)
                viewModelScope.launch {
                    widgetAppearancePreferencesRepository.setBrandPillText(sanitized)
                    widgetSyncNotifier.notifyWidgetDataChanged()
                }
            }

            is SettingsAction.OnSelectAppIcon -> {
                if (!state.value.isSupporter || action.icon == state.value.appIcon) {
                    return
                }
                viewModelScope.launch {
                    appIconRepository.setAppIcon(action.icon)
                }
            }

            SettingsAction.OnOpenSupporterSheet -> {
                activeSheet.value = ActiveSettingsSheet.SUPPORTER_UNLOCK
            }

            SettingsAction.OnDismissSupporterSheet -> {
                activeSheet.value = ActiveSettingsSheet.NONE
                supporterRepository.clearError()
            }

            SettingsAction.OnOpenDeveloperNoteSheet -> {
                if (state.value.isSupporter) {
                    activeSheet.value = ActiveSettingsSheet.DEVELOPER_NOTE
                }
            }

            SettingsAction.OnDismissDeveloperNoteSheet -> {
                activeSheet.value = ActiveSettingsSheet.NONE
            }

            SettingsAction.OnPurchaseSupporterClick -> {
                viewModelScope.launch {
                    _events.send(SettingsEvent.LaunchSupporterPurchase)
                }
            }

            SettingsAction.OnRestorePurchaseClick -> {
                viewModelScope.launch {
                    val outcome = supporterRepository.refreshEntitlement(isUserInitiated = true)
                    val message = when (outcome) {
                        SupporterRefreshOutcome.Owned -> {
                            activeSheet.value = ActiveSettingsSheet.NONE
                            widgetSyncNotifier.notifyWidgetDataChanged()
                            UiText.StringResource(R.string.supporter_message_restored)
                        }

                        SupporterRefreshOutcome.Pending -> {
                            UiText.StringResource(R.string.supporter_message_pending)
                        }

                        is SupporterRefreshOutcome.NotOwned -> {
                            if (outcome.downgraded) {
                                widgetSyncNotifier.notifyWidgetDataChanged()
                                UiText.StringResource(R.string.supporter_message_downgraded)
                            } else {
                                UiText.StringResource(R.string.supporter_message_not_found)
                            }
                        }

                        is SupporterRefreshOutcome.Error -> {
                            outcome.error.toUiText()
                        }
                    }
                    _events.send(SettingsEvent.ShowMessage(message))
                }
            }

            is SettingsAction.OnToggleDebugSupporter -> {
                if (!appBuildInfo.isDebug) return
                viewModelScope.launch {
                    supporterRepository.setDebugSupporterOverride(action.enabled)
                    if (!action.enabled) {
                        supporterRepository.refreshEntitlement(isUserInitiated = false)
                        widgetSyncNotifier.notifyWidgetDataChanged()
                    }
                }
            }

            SettingsAction.OnDismissError -> {
                supporterRepository.clearError()
            }

            SettingsAction.OnExportBackupClick -> {
                if (isBackupOperationInProgress.value) return
                isBackupOperationInProgress.value = true
                viewModelScope.launch {
                    when (val result = barcodeBackupRepository.exportBarcodes()) {
                        is Result.Success -> {
                            pendingExportPayload = result.data
                            _events.send(
                                SettingsEvent.LaunchExportDocument(buildDefaultBackupFileName())
                            )
                        }

                        is Result.Error -> {
                            pendingExportPayload = null
                            isBackupOperationInProgress.value = false
                            _events.send(
                                SettingsEvent.ShowMessage(
                                    BarcodeBackupUiMessageMapper.formatError(result.error)
                                )
                            )
                        }
                    }
                }
            }

            SettingsAction.OnExportWriteSuccess -> {
                val exportedCount = pendingExportPayload?.exportedCount ?: 0
                pendingExportPayload = null
                isBackupOperationInProgress.value = false
                viewModelScope.launch {
                    _events.send(
                        SettingsEvent.ShowMessage(
                            BarcodeBackupUiMessageMapper.formatExportSuccess(exportedCount)
                        )
                    )
                }
            }

            SettingsAction.OnExportCancelled -> {
                pendingExportPayload = null
                isBackupOperationInProgress.value = false
            }

            is SettingsAction.OnExportWriteError -> {
                pendingExportPayload = null
                isBackupOperationInProgress.value = false
                viewModelScope.launch {
                    _events.send(
                        SettingsEvent.ShowMessage(
                            BarcodeBackupUiMessageMapper.formatError(action.error)
                        )
                    )
                }
            }

            SettingsAction.OnImportBackupClick -> {
                if (isBackupOperationInProgress.value) return
                isBackupOperationInProgress.value = true
                viewModelScope.launch {
                    _events.send(SettingsEvent.LaunchImportDocument)
                }
            }

            is SettingsAction.OnImportContentLoaded -> {
                viewModelScope.launch {
                    val message = when (val result = barcodeBackupRepository.importBarcodes(action.rawJson)) {
                        is Result.Success -> BarcodeBackupUiMessageMapper.formatImportSummary(result.data)
                        is Result.Error -> BarcodeBackupUiMessageMapper.formatError(result.error)
                    }
                    isBackupOperationInProgress.value = false
                    _events.send(SettingsEvent.ShowMessage(message))
                }
            }

            SettingsAction.OnImportCancelled -> {
                isBackupOperationInProgress.value = false
            }

            is SettingsAction.OnImportIoError -> {
                isBackupOperationInProgress.value = false
                viewModelScope.launch {
                    _events.send(
                        SettingsEvent.ShowMessage(
                            BarcodeBackupUiMessageMapper.formatError(action.error)
                        )
                    )
                }
            }
        }
    }

    fun peekPendingExportJson(): String? = pendingExportPayload?.json

    fun onPurchaseLaunchResult(result: SupporterPurchaseLaunchResult) {
        when (result) {
            SupporterPurchaseLaunchResult.Launched -> Unit
            SupporterPurchaseLaunchResult.AlreadyOwned -> {
                viewModelScope.launch {
                    _events.send(
                        SettingsEvent.ShowMessage(UiText.StringResource(R.string.supporter_message_restored))
                    )
                }
            }

            SupporterPurchaseLaunchResult.Unavailable -> {
                viewModelScope.launch {
                    _events.send(
                        SettingsEvent.ShowMessage(UiText.StringResource(R.string.supporter_message_billing_unavailable))
                    )
                }
            }

            SupporterPurchaseLaunchResult.Error -> {
                viewModelScope.launch {
                    _events.send(
                        SettingsEvent.ShowMessage(UiText.StringResource(R.string.supporter_message_purchase_failed))
                    )
                }
            }
        }
    }
}

fun SupporterError.toUiText(): UiText {
    return when (this) {
        SupporterError.BILLING_UNAVAILABLE ->
            UiText.StringResource(R.string.supporter_message_billing_unavailable)
        SupporterError.PURCHASE_CANCELLED ->
            UiText.StringResource(R.string.supporter_message_purchase_cancelled)
        SupporterError.PURCHASE_FAILED ->
            UiText.StringResource(R.string.supporter_message_purchase_failed)
        SupporterError.ACKNOWLEDGE_FAILED ->
            UiText.StringResource(R.string.supporter_message_acknowledge_failed)
        SupporterError.NO_PURCHASE_FOUND ->
            UiText.StringResource(R.string.supporter_message_not_found)
    }
}
