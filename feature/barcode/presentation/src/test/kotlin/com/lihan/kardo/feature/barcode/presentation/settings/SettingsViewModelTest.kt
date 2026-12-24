package com.lihan.kardo.feature.barcode.presentation.settings

import assertk.assertThat
import assertk.assertions.isEqualTo
import assertk.assertions.isFalse
import assertk.assertions.isTrue
import com.lihan.kardo.core.domain.AppBuildInfo
import com.lihan.kardo.core.domain.AppIcon
import com.lihan.kardo.core.domain.AppThemePack
import com.lihan.kardo.core.domain.Result
import com.lihan.kardo.core.domain.SupporterError
import com.lihan.kardo.core.domain.SupporterEntitlement
import com.lihan.kardo.core.domain.SupporterPurchaseLaunchResult
import com.lihan.kardo.core.domain.SupporterRefreshOutcome
import com.lihan.kardo.core.domain.ThemeMode
import com.lihan.kardo.core.presentation.UiText
import com.lihan.kardo.feature.barcode.domain.WidgetSyncNotifier
import com.lihan.kardo.feature.barcode.domain.model.BarcodeBackupError
import com.lihan.kardo.feature.barcode.domain.model.BarcodeExportPayload
import com.lihan.kardo.feature.barcode.domain.model.BarcodeImportSummary
import com.lihan.kardo.feature.barcode.presentation.FakeAppIconRepository
import com.lihan.kardo.feature.barcode.presentation.FakeBarcodeBackupRepository
import com.lihan.kardo.feature.barcode.presentation.FakeSupporterRepository
import com.lihan.kardo.feature.barcode.presentation.FakeThemePreferencesRepository
import com.lihan.kardo.feature.barcode.presentation.FakeWidgetAppearancePreferencesRepository
import com.lihan.kardo.feature.barcode.presentation.R
import assertk.assertions.isInstanceOf
import assertk.assertions.isNotNull
import assertk.assertions.isNull
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private class FakeWidgetSyncNotifier : WidgetSyncNotifier {
        var notifyCount: Int = 0
            private set

        override suspend fun notifyWidgetDataChanged() {
            notifyCount++
        }
    }

    private fun createViewModel(
        themePrefs: FakeThemePreferencesRepository = FakeThemePreferencesRepository(),
        appearancePrefs: FakeWidgetAppearancePreferencesRepository = FakeWidgetAppearancePreferencesRepository(),
        appIconRepo: FakeAppIconRepository = FakeAppIconRepository(),
        supporterRepo: FakeSupporterRepository = FakeSupporterRepository(),
        backupRepo: FakeBarcodeBackupRepository = FakeBarcodeBackupRepository(),
        widgetSyncNotifier: FakeWidgetSyncNotifier = FakeWidgetSyncNotifier(),
        isDebug: Boolean = false
    ) = SettingsViewModel(
        themePreferencesRepository = themePrefs,
        widgetAppearancePreferencesRepository = appearancePrefs,
        appIconRepository = appIconRepo,
        supporterRepository = supporterRepo,
        barcodeBackupRepository = backupRepo,
        widgetSyncNotifier = widgetSyncNotifier,
        appBuildInfo = AppBuildInfo(versionName = "1.0.4", isDebug = isDebug)
    )

    @Test
    fun `selecting locked theme or brand pill when not supporter opens supporter sheet without saving`() = runTest {
        val themePrefs = FakeThemePreferencesRepository()
        val appearancePrefs = FakeWidgetAppearancePreferencesRepository()
        val syncNotifier = FakeWidgetSyncNotifier()
        val viewModel = createViewModel(
            themePrefs = themePrefs,
            appearancePrefs = appearancePrefs,
            supporterRepo = FakeSupporterRepository(SupporterEntitlement(isSupporter = false)),
            widgetSyncNotifier = syncNotifier
        )
        backgroundScope.launch(testDispatcher) { viewModel.state.collect {} }

        viewModel.onAction(SettingsAction.OnSelectThemePack(AppThemePack.CYBER_POP))
        assertThat(viewModel.state.value.isSupporterSheetVisible).isTrue()
        assertThat(themePrefs.observeThemePack().first()).isEqualTo(AppThemePack.CLASSIC)
        assertThat(syncNotifier.notifyCount).isEqualTo(0)

        viewModel.onAction(SettingsAction.OnDismissSupporterSheet)
        assertThat(viewModel.state.value.isSupporterSheetVisible).isFalse()

        viewModel.onAction(SettingsAction.OnToggleShowBrandPill(false))
        assertThat(viewModel.state.value.isSupporterSheetVisible).isTrue()
        assertThat(appearancePrefs.observeBrandPillConfig().first().showBrandPill).isTrue()

        viewModel.onAction(SettingsAction.OnDismissSupporterSheet)
        viewModel.onAction(SettingsAction.OnBrandPillTextChange("CUSTOM"))
        assertThat(viewModel.state.value.isSupporterSheetVisible).isTrue()
        assertThat(appearancePrefs.observeBrandPillConfig().first().customText).isEqualTo("")
    }

    @Test
    fun `supporter can switch all themes and customize brand pill with 16 char cap and widget sync`() = runTest {
        val themePrefs = FakeThemePreferencesRepository()
        val appearancePrefs = FakeWidgetAppearancePreferencesRepository()
        val syncNotifier = FakeWidgetSyncNotifier()
        val viewModel = createViewModel(
            themePrefs = themePrefs,
            appearancePrefs = appearancePrefs,
            supporterRepo = FakeSupporterRepository(SupporterEntitlement(isSupporter = true)),
            widgetSyncNotifier = syncNotifier
        )
        backgroundScope.launch(testDispatcher) { viewModel.state.collect {} }

        viewModel.onAction(SettingsAction.OnSelectThemePack(AppThemePack.MATCHA_PAPER))
        assertThat(viewModel.state.value.themePack).isEqualTo(AppThemePack.MATCHA_PAPER)
        assertThat(syncNotifier.notifyCount).isEqualTo(1)

        viewModel.onAction(SettingsAction.OnBrandPillTextChange("12345678901234567890"))
        assertThat(viewModel.state.value.brandPillText).isEqualTo("1234567890123456")
        assertThat(syncNotifier.notifyCount).isEqualTo(2)

        viewModel.onAction(SettingsAction.OnToggleShowBrandPill(false))
        assertThat(viewModel.state.value.showBrandPill).isFalse()
        assertThat(syncNotifier.notifyCount).isEqualTo(3)
    }

    @Test
    fun `selecting theme mode updates repository and notifies widget`() = runTest {
        val themePrefs = FakeThemePreferencesRepository()
        val syncNotifier = FakeWidgetSyncNotifier()
        val viewModel = createViewModel(themePrefs = themePrefs, widgetSyncNotifier = syncNotifier)
        backgroundScope.launch(testDispatcher) { viewModel.state.collect {} }

        viewModel.onAction(SettingsAction.OnSelectThemeMode(ThemeMode.DARK))
        assertThat(themePrefs.observeThemeMode().first()).isEqualTo(ThemeMode.DARK)
        assertThat(syncNotifier.notifyCount).isEqualTo(1)

        viewModel.onAction(SettingsAction.OnToggleTheme(currentlyDark = true))
        assertThat(themePrefs.observeThemeMode().first()).isEqualTo(ThemeMode.LIGHT)
        assertThat(syncNotifier.notifyCount).isEqualTo(2)
    }

    @Test
    fun `restore purchase notifies widget when downgraded and emits message`() = runTest {
        val supporterRepo = FakeSupporterRepository().apply {
            refreshOutcome = SupporterRefreshOutcome.NotOwned(downgraded = true)
        }
        val syncNotifier = FakeWidgetSyncNotifier()
        val viewModel = createViewModel(supporterRepo = supporterRepo, widgetSyncNotifier = syncNotifier)
        backgroundScope.launch(testDispatcher) { viewModel.state.collect {} }

        val initialSyncCount = syncNotifier.notifyCount
        viewModel.onAction(SettingsAction.OnRestorePurchaseClick)

        assertThat(syncNotifier.notifyCount).isEqualTo(initialSyncCount + 1)
        val event = viewModel.events.first()
        assertThat(event is SettingsEvent.ShowMessage).isTrue()
    }

    @Test
    fun `restore purchase when owned closes sheet notifies widget and emits message`() = runTest {
        val supporterRepo = FakeSupporterRepository().apply {
            refreshOutcome = SupporterRefreshOutcome.Owned
        }
        val syncNotifier = FakeWidgetSyncNotifier()
        val viewModel = createViewModel(supporterRepo = supporterRepo, widgetSyncNotifier = syncNotifier)
        backgroundScope.launch(testDispatcher) { viewModel.state.collect {} }

        viewModel.onAction(SettingsAction.OnOpenSupporterSheet)
        assertThat(viewModel.state.value.isSupporterSheetVisible).isTrue()

        val initialSyncCount = syncNotifier.notifyCount
        viewModel.onAction(SettingsAction.OnRestorePurchaseClick)

        assertThat(viewModel.state.value.isSupporterSheetVisible).isFalse()
        assertThat(syncNotifier.notifyCount).isEqualTo(initialSyncCount + 1)
        val event = viewModel.events.first()
        assertThat(event is SettingsEvent.ShowMessage).isTrue()
    }

    @Test
    fun `restore purchase when not owned and not downgraded emits message without syncing`() = runTest {
        val supporterRepo = FakeSupporterRepository().apply {
            refreshOutcome = SupporterRefreshOutcome.NotOwned(downgraded = false)
        }
        val syncNotifier = FakeWidgetSyncNotifier()
        val viewModel = createViewModel(supporterRepo = supporterRepo, widgetSyncNotifier = syncNotifier)
        backgroundScope.launch(testDispatcher) { viewModel.state.collect {} }

        val initialSyncCount = syncNotifier.notifyCount
        viewModel.onAction(SettingsAction.OnRestorePurchaseClick)

        assertThat(syncNotifier.notifyCount).isEqualTo(initialSyncCount)
        val event = viewModel.events.first()
        assertThat(event is SettingsEvent.ShowMessage).isTrue()
    }

    @Test
    fun `debug toggle is ignored in release build and works in debug build`() = runTest {
        val releaseRepo = FakeSupporterRepository()
        val releaseVm = createViewModel(supporterRepo = releaseRepo, isDebug = false)
        backgroundScope.launch(testDispatcher) { releaseVm.state.collect {} }
        releaseVm.onAction(SettingsAction.OnToggleDebugSupporter(true))
        assertThat(releaseVm.state.value.isSupporter).isFalse()

        val debugRepo = FakeSupporterRepository()
        val debugVm = createViewModel(supporterRepo = debugRepo, isDebug = true)
        backgroundScope.launch(testDispatcher) { debugVm.state.collect {} }
        debugVm.onAction(SettingsAction.OnToggleDebugSupporter(true))
        assertThat(debugVm.state.value.isSupporter).isTrue()
        assertThat(debugVm.state.value.isDebugOverrideEnabled).isTrue()

        val syncNotifier = FakeWidgetSyncNotifier()
        val syncVm = createViewModel(
            supporterRepo = debugRepo,
            widgetSyncNotifier = syncNotifier,
            isDebug = true
        )
        backgroundScope.launch(testDispatcher) { syncVm.state.collect {} }
        syncVm.onAction(SettingsAction.OnToggleDebugSupporter(false))
        assertThat(syncVm.state.value.isSupporter).isFalse()
        assertThat(syncNotifier.notifyCount).isEqualTo(1)
    }

    @Test
    fun `purchase click emits LaunchSupporterPurchase and Unavailable launch emits message`() = runTest {
        val viewModel = createViewModel()
        viewModel.onAction(SettingsAction.OnPurchaseSupporterClick)
        assertThat(viewModel.events.first()).isEqualTo(SettingsEvent.LaunchSupporterPurchase)

        viewModel.onPurchaseLaunchResult(SupporterPurchaseLaunchResult.Unavailable)
        assertThat(viewModel.events.first() is SettingsEvent.ShowMessage).isTrue()
    }

    @Test
    fun `supporter can open and dismiss developer note sheet`() = runTest {
        val viewModel = createViewModel(
            supporterRepo = FakeSupporterRepository(SupporterEntitlement(isSupporter = true))
        )
        backgroundScope.launch(testDispatcher) { viewModel.state.collect {} }

        assertThat(viewModel.state.value.isDeveloperNoteSheetVisible).isFalse()

        viewModel.onAction(SettingsAction.OnOpenDeveloperNoteSheet)
        assertThat(viewModel.state.value.isDeveloperNoteSheetVisible).isTrue()

        viewModel.onAction(SettingsAction.OnDismissDeveloperNoteSheet)
        assertThat(viewModel.state.value.isDeveloperNoteSheetVisible).isFalse()
    }

    @Test
    fun `developer note sheet stays hidden for non-supporter and closes on downgrade`() = runTest {
        val nonSupporterVm = createViewModel(
            supporterRepo = FakeSupporterRepository(SupporterEntitlement(isSupporter = false))
        )
        backgroundScope.launch(testDispatcher) { nonSupporterVm.state.collect {} }

        nonSupporterVm.onAction(SettingsAction.OnOpenDeveloperNoteSheet)
        assertThat(nonSupporterVm.state.value.isDeveloperNoteSheetVisible).isFalse()

        val debugRepo = FakeSupporterRepository(SupporterEntitlement(isSupporter = true, isDebugOverrideEnabled = true))
        val supporterVm = createViewModel(
            supporterRepo = debugRepo,
            isDebug = true
        )
        backgroundScope.launch(testDispatcher) { supporterVm.state.collect {} }

        supporterVm.onAction(SettingsAction.OnOpenDeveloperNoteSheet)
        assertThat(supporterVm.state.value.isDeveloperNoteSheetVisible).isTrue()

        supporterVm.onAction(SettingsAction.OnToggleDebugSupporter(false))
        assertThat(supporterVm.state.value.isSupporter).isFalse()
        assertThat(supporterVm.state.value.isDeveloperNoteSheetVisible).isFalse()
    }

    @Test
    fun `supporter can switch app icon and redundant selection is ignored`() = runTest {
        val appIconRepo = FakeAppIconRepository(initialIcon = AppIcon.DEFAULT)
        val viewModel = createViewModel(
            appIconRepo = appIconRepo,
            supporterRepo = FakeSupporterRepository(SupporterEntitlement(isSupporter = true))
        )
        backgroundScope.launch(testDispatcher) { viewModel.state.collect {} }

        viewModel.onAction(SettingsAction.OnSelectAppIcon(AppIcon.DEFAULT))
        assertThat(appIconRepo.setAppIconCallCount).isEqualTo(0)

        viewModel.onAction(SettingsAction.OnSelectAppIcon(AppIcon.NOIR_GOLD))
        assertThat(viewModel.state.value.appIcon).isEqualTo(AppIcon.NOIR_GOLD)
        assertThat(appIconRepo.setAppIconCallCount).isEqualTo(1)

        viewModel.onAction(SettingsAction.OnSelectAppIcon(AppIcon.NOIR_GOLD))
        assertThat(appIconRepo.setAppIconCallCount).isEqualTo(1)
    }

    @Test
    fun `non-supporter app icon selection is silently ignored without opening supporter sheet`() = runTest {
        val appIconRepo = FakeAppIconRepository(initialIcon = AppIcon.DEFAULT)
        val viewModel = createViewModel(
            appIconRepo = appIconRepo,
            supporterRepo = FakeSupporterRepository(SupporterEntitlement(isSupporter = false))
        )
        backgroundScope.launch(testDispatcher) { viewModel.state.collect {} }

        viewModel.onAction(SettingsAction.OnSelectAppIcon(AppIcon.STEALTH))
        assertThat(viewModel.state.value.appIcon).isEqualTo(AppIcon.DEFAULT)
        assertThat(viewModel.state.value.isSupporterSheetVisible).isFalse()
        assertThat(appIconRepo.setAppIconCallCount).isEqualTo(0)
    }

    @Test
    fun `non-supporter can export backup successfully and duplicate clicks are ignored while busy`() = runTest {
        val backupRepo = FakeBarcodeBackupRepository(
            exportResult = Result.Success(BarcodeExportPayload(json = """{"schemaVersion":1}""", exportedCount = 3))
        )
        val viewModel = createViewModel(
            supporterRepo = FakeSupporterRepository(SupporterEntitlement(isSupporter = false)),
            backupRepo = backupRepo
        )
        backgroundScope.launch(testDispatcher) { viewModel.state.collect {} }

        viewModel.onAction(SettingsAction.OnExportBackupClick)
        assertThat(viewModel.state.value.isSupporterSheetVisible).isFalse()
        assertThat(viewModel.state.value.isBackupOperationInProgress).isTrue()
        assertThat(viewModel.peekPendingExportJson()).isEqualTo("""{"schemaVersion":1}""")

        // Concurrent clicks while busy should be ignored
        viewModel.onAction(SettingsAction.OnExportBackupClick)
        viewModel.onAction(SettingsAction.OnImportBackupClick)
        assertThat(backupRepo.exportCallCount).isEqualTo(1)

        val launchEvent = viewModel.events.first()
        assertThat(launchEvent).isInstanceOf(SettingsEvent.LaunchExportDocument::class)

        viewModel.onAction(SettingsAction.OnExportWriteSuccess)
        assertThat(viewModel.state.value.isBackupOperationInProgress).isFalse()
        assertThat(viewModel.peekPendingExportJson()).isNull()
        val msgEvent = viewModel.events.first() as SettingsEvent.ShowMessage
        val msg = msgEvent.message as UiText.StringResource
        assertThat(msg.id).isEqualTo(R.string.backup_message_export_success)
        assertThat(msg.args.toList()).isEqualTo(listOf<Any>(3))
    }

    @Test
    fun `export empty shows error message without launching SAF`() = runTest {
        val backupRepo = FakeBarcodeBackupRepository(
            exportResult = Result.Error(BarcodeBackupError.EMPTY_EXPORT)
        )
        val viewModel = createViewModel(backupRepo = backupRepo)
        backgroundScope.launch(testDispatcher) { viewModel.state.collect {} }

        viewModel.onAction(SettingsAction.OnExportBackupClick)
        assertThat(viewModel.state.value.isBackupOperationInProgress).isFalse()
        assertThat(viewModel.peekPendingExportJson()).isNull()

        val event = viewModel.events.first() as SettingsEvent.ShowMessage
        assertThat((event.message as UiText.StringResource).id)
            .isEqualTo(R.string.backup_error_empty_export)
    }

    @Test
    fun `export cancel and write error reset busy state cleanly`() = runTest {
        val viewModel = createViewModel()
        backgroundScope.launch(testDispatcher) { viewModel.state.collect {} }

        viewModel.onAction(SettingsAction.OnExportBackupClick)
        assertThat(viewModel.events.first()).isInstanceOf(SettingsEvent.LaunchExportDocument::class)
        viewModel.onAction(SettingsAction.OnExportCancelled)
        assertThat(viewModel.state.value.isBackupOperationInProgress).isFalse()
        assertThat(viewModel.peekPendingExportJson()).isNull()

        viewModel.onAction(SettingsAction.OnExportBackupClick)
        assertThat(viewModel.events.first()).isInstanceOf(SettingsEvent.LaunchExportDocument::class)
        viewModel.onAction(SettingsAction.OnExportWriteError(BarcodeBackupError.IO_ERROR))
        assertThat(viewModel.state.value.isBackupOperationInProgress).isFalse()
        val errorEvent = viewModel.events.first() as SettingsEvent.ShowMessage
        assertThat((errorEvent.message as UiText.StringResource).id)
            .isEqualTo(R.string.backup_error_io)
    }

    @Test
    fun `non-supporter import handles success summary errors and cancel`() = runTest {
        val backupRepo = FakeBarcodeBackupRepository(
            importResult = Result.Success(
                BarcodeImportSummary(importedCount = 2, skippedDuplicateCount = 1, skippedInvalidCount = 1)
            )
        )
        val viewModel = createViewModel(
            supporterRepo = FakeSupporterRepository(SupporterEntitlement(isSupporter = false)),
            backupRepo = backupRepo
        )
        backgroundScope.launch(testDispatcher) { viewModel.state.collect {} }

        // Cancel flow
        viewModel.onAction(SettingsAction.OnImportBackupClick)
        assertThat(viewModel.state.value.isSupporterSheetVisible).isFalse()
        assertThat(viewModel.state.value.isBackupOperationInProgress).isTrue()
        assertThat(viewModel.events.first()).isEqualTo(SettingsEvent.LaunchImportDocument)
        viewModel.onAction(SettingsAction.OnImportCancelled)
        assertThat(viewModel.state.value.isBackupOperationInProgress).isFalse()

        // Success flow
        viewModel.onAction(SettingsAction.OnImportBackupClick)
        assertThat(viewModel.events.first()).isEqualTo(SettingsEvent.LaunchImportDocument)
        viewModel.onAction(SettingsAction.OnImportContentLoaded("""{"schemaVersion":1,"barcodes":[]}"""))
        assertThat(viewModel.state.value.isBackupOperationInProgress).isFalse()
        val successMsg = (viewModel.events.first() as SettingsEvent.ShowMessage).message as UiText.StringResource
        assertThat(successMsg.id).isEqualTo(R.string.backup_message_import_success_with_all)
        assertThat(successMsg.args.toList()).isEqualTo(listOf<Any>(2, 1, 1))

        // Version error flow
        backupRepo.importResult = Result.Error(BarcodeBackupError.UNSUPPORTED_SCHEMA_VERSION)
        viewModel.onAction(SettingsAction.OnImportContentLoaded("""{"schemaVersion":2,"barcodes":[]}"""))
        val versionErrMsg = (viewModel.events.first() as SettingsEvent.ShowMessage).message as UiText.StringResource
        assertThat(versionErrMsg.id).isEqualTo(R.string.backup_error_unsupported_version)

        // IO error flow
        viewModel.onAction(SettingsAction.OnImportIoError(BarcodeBackupError.IO_ERROR))
        val ioErrMsg = (viewModel.events.first() as SettingsEvent.ShowMessage).message as UiText.StringResource
        assertThat(ioErrMsg.id).isEqualTo(R.string.backup_error_io)
        assertThat(backupRepo.lastImportedRawJson).isNotNull()
    }

    @Test
    fun `back click emits NavigateBack and purchase launch outcomes emit expected messages`() = runTest {
        val viewModel = createViewModel()

        viewModel.onAction(SettingsAction.OnBackClick)
        assertThat(viewModel.events.first()).isEqualTo(SettingsEvent.NavigateBack)

        viewModel.onPurchaseLaunchResult(SupporterPurchaseLaunchResult.AlreadyOwned)
        val alreadyOwnedMsg = (viewModel.events.first() as SettingsEvent.ShowMessage).message as UiText.StringResource
        assertThat(alreadyOwnedMsg.id).isEqualTo(R.string.supporter_message_restored)

        viewModel.onPurchaseLaunchResult(SupporterPurchaseLaunchResult.Error)
        val errorMsg = (viewModel.events.first() as SettingsEvent.ShowMessage).message as UiText.StringResource
        assertThat(errorMsg.id).isEqualTo(R.string.supporter_message_purchase_failed)

        // Launched should not emit any event; verify the next explicit event is received immediately.
        viewModel.onPurchaseLaunchResult(SupporterPurchaseLaunchResult.Launched)
        viewModel.onAction(SettingsAction.OnBackClick)
        assertThat(viewModel.events.first()).isEqualTo(SettingsEvent.NavigateBack)
    }

    @Test
    fun `restore purchase handles Pending and every SupporterError variant`() = runTest {
        val supporterRepo = FakeSupporterRepository().apply {
            refreshOutcome = SupporterRefreshOutcome.Pending
        }
        val viewModel = createViewModel(supporterRepo = supporterRepo)
        backgroundScope.launch(testDispatcher) { viewModel.state.collect {} }

        viewModel.onAction(SettingsAction.OnRestorePurchaseClick)
        val pendingMsg = (viewModel.events.first() as SettingsEvent.ShowMessage).message as UiText.StringResource
        assertThat(pendingMsg.id).isEqualTo(R.string.supporter_message_pending)

        val expectedErrorMessages = mapOf(
            SupporterError.BILLING_UNAVAILABLE to R.string.supporter_message_billing_unavailable,
            SupporterError.PURCHASE_CANCELLED to R.string.supporter_message_purchase_cancelled,
            SupporterError.PURCHASE_FAILED to R.string.supporter_message_purchase_failed,
            SupporterError.ACKNOWLEDGE_FAILED to R.string.supporter_message_acknowledge_failed,
            SupporterError.NO_PURCHASE_FOUND to R.string.supporter_message_not_found
        )

        SupporterError.entries.forEach { error ->
            supporterRepo.refreshOutcome = SupporterRefreshOutcome.Error(error)
            viewModel.onAction(SettingsAction.OnRestorePurchaseClick)
            val errMsg = (viewModel.events.first() as SettingsEvent.ShowMessage).message as UiText.StringResource
            assertThat(errMsg.id, name = "error=$error").isEqualTo(expectedErrorMessages.getValue(error))
        }
    }

    @Test
    fun `stray OnExportWriteSuccess without pending payload resets busy state and emits zero count`() = runTest {
        val viewModel = createViewModel()
        backgroundScope.launch(testDispatcher) { viewModel.state.collect {} }

        viewModel.onAction(SettingsAction.OnExportWriteSuccess)

        assertThat(viewModel.state.value.isBackupOperationInProgress).isFalse()
        assertThat(viewModel.peekPendingExportJson()).isNull()
        val msg = (viewModel.events.first() as SettingsEvent.ShowMessage).message as UiText.StringResource
        assertThat(msg.id).isEqualTo(R.string.backup_message_export_success)
        assertThat(msg.args.toList()).isEqualTo(listOf<Any>(0))
    }

    @Test
    fun `import all-skipped summary emits backup_message_import_none and clears busy state`() = runTest {
        val backupRepo = FakeBarcodeBackupRepository(
            importResult = Result.Success(
                BarcodeImportSummary(importedCount = 0, skippedDuplicateCount = 2, skippedInvalidCount = 1)
            )
        )
        val viewModel = createViewModel(backupRepo = backupRepo)
        backgroundScope.launch(testDispatcher) { viewModel.state.collect {} }

        viewModel.onAction(SettingsAction.OnImportBackupClick)
        assertThat(viewModel.state.value.isBackupOperationInProgress).isTrue()
        assertThat(viewModel.events.first()).isEqualTo(SettingsEvent.LaunchImportDocument)

        viewModel.onAction(SettingsAction.OnImportContentLoaded("""{"schemaVersion":1,"barcodes":[]}"""))
        assertThat(viewModel.state.value.isBackupOperationInProgress).isFalse()
        val msg = (viewModel.events.first() as SettingsEvent.ShowMessage).message as UiText.StringResource
        assertThat(msg.id).isEqualTo(R.string.backup_message_import_none)
        assertThat(msg.args.toList()).isEqualTo(listOf<Any>(2, 1))
    }
}
