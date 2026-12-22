package com.lihan.kardo.core.data.billing

import android.app.Activity
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.preferencesOf
import assertk.assertThat
import assertk.assertions.isEqualTo
import assertk.assertions.isFalse
import assertk.assertions.isNull
import assertk.assertions.isTrue
import com.lihan.kardo.core.data.repository.DataStoreThemePreferencesRepository
import com.lihan.kardo.core.data.repository.DataStoreWidgetAppearancePreferencesRepository
import com.lihan.kardo.core.domain.AppBuildInfo
import com.lihan.kardo.core.domain.AppIcon
import com.lihan.kardo.core.domain.AppIconRepository
import com.lihan.kardo.core.domain.AppThemePack
import com.lihan.kardo.core.domain.SupporterError
import com.lihan.kardo.core.domain.SupporterProductIds
import com.lihan.kardo.core.domain.SupporterPurchaseLaunchResult
import com.lihan.kardo.core.domain.SupporterPurchaseState
import com.lihan.kardo.core.domain.SupporterRefreshOutcome
import com.lihan.kardo.core.domain.WidgetBrandPillConfig
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.Test

private class InMemoryPreferencesDataStore(
    initial: Preferences = emptyPreferences()
) : DataStore<Preferences> {
    private val state = MutableStateFlow(initial)
    override val data: Flow<Preferences> = state
    override suspend fun updateData(transform: suspend (t: Preferences) -> Preferences): Preferences {
        val updated = transform(state.value)
        state.value = updated
        return updated
    }
}

private class FakeAppIconRepository(
    initialIcon: AppIcon = AppIcon.DEFAULT
) : AppIconRepository {
    private val state = MutableStateFlow(initialIcon)
    override fun observeAppIcon(): Flow<AppIcon> = state
    override suspend fun setAppIcon(icon: AppIcon) {
        state.value = icon
    }

    override suspend fun resetToDefault() {
        state.value = AppIcon.DEFAULT
    }
}

private class FakePlayBillingGateway : PlayBillingGateway {
    val updates = MutableSharedFlow<BillingPurchaseUpdate>(extraBufferCapacity = 8)
    override val purchaseUpdates: Flow<BillingPurchaseUpdate> = updates

    var productInfo: BillingProductInfo? = BillingProductInfo(
        productId = SupporterProductIds.SUPPORTER_UNLOCK,
        formattedPrice = "NT$90"
    )
    var queryStatus: BillingQueryStatus = BillingQueryStatus.OK
    var purchases: List<BillingPurchaseRecord> = emptyList()
    var acknowledgeSuccess: Boolean = true
    val acknowledgedTokens = mutableListOf<String>()

    override suspend fun queryProductInfo(productId: String): BillingProductInfo? = productInfo
    override suspend fun queryPurchases(): Pair<BillingQueryStatus, List<BillingPurchaseRecord>> =
        queryStatus to purchases

    override suspend fun acknowledgePurchase(purchaseToken: String): Boolean {
        acknowledgedTokens += purchaseToken
        return acknowledgeSuccess
    }

    override suspend fun launchBillingFlow(
        activity: Activity,
        productId: String
    ): SupporterPurchaseLaunchResult = SupporterPurchaseLaunchResult.Launched
}

@OptIn(ExperimentalCoroutinesApi::class)
class PlayBillingSupporterRepositoryTest {

    @Test
    fun `offline refresh preserves cached supporter entitlement without downgrading`() = runTest(
        UnconfinedTestDispatcher()
    ) {
        val supporterStore = InMemoryPreferencesDataStore(
            preferencesOf(booleanPreferencesKey("is_supporter") to true)
        )
        val appearanceStore = InMemoryPreferencesDataStore()
        val themePrefs = DataStoreThemePreferencesRepository(appearanceStore)
        val widgetPrefs = DataStoreWidgetAppearancePreferencesRepository(appearanceStore)
        themePrefs.setThemePack(AppThemePack.CYBER_POP)
        widgetPrefs.setBrandPillText("VIP")

        val gateway = FakePlayBillingGateway().apply {
            queryStatus = BillingQueryStatus.UNAVAILABLE
        }
        val appIconRepo = FakeAppIconRepository(initialIcon = AppIcon.MIDNIGHT)
        val repo = PlayBillingSupporterRepository(
            dataStore = supporterStore,
            billingGateway = gateway,
            themePreferencesRepository = themePrefs,
            widgetAppearancePreferencesRepository = widgetPrefs,
            appIconRepository = appIconRepo,
            appBuildInfo = AppBuildInfo(versionName = "1.0.4", isDebug = false),
            scope = backgroundScope
        )

        val outcome = repo.refreshEntitlement(isUserInitiated = false)
        assertThat(outcome).isEqualTo(SupporterRefreshOutcome.Error(SupporterError.BILLING_UNAVAILABLE))
        assertThat(repo.observeEntitlement().first().isSupporter).isTrue()
        assertThat(themePrefs.observeThemePack().first()).isEqualTo(AppThemePack.CYBER_POP)
        assertThat(widgetPrefs.observeBrandPillConfig().first().customText).isEqualTo("VIP")
        assertThat(appIconRepo.observeAppIcon().first()).isEqualTo(AppIcon.MIDNIGHT)
    }

    @Test
    fun `online refresh with no purchase downgrades cached supporter and resets theme and pill`() = runTest(
        UnconfinedTestDispatcher()
    ) {
        val supporterStore = InMemoryPreferencesDataStore(
            preferencesOf(booleanPreferencesKey("is_supporter") to true)
        )
        val appearanceStore = InMemoryPreferencesDataStore()
        val themePrefs = DataStoreThemePreferencesRepository(appearanceStore)
        val widgetPrefs = DataStoreWidgetAppearancePreferencesRepository(appearanceStore)
        themePrefs.setThemePack(AppThemePack.RETRO_RECEIPT)
        widgetPrefs.setShowBrandPill(false)
        widgetPrefs.setBrandPillText("CUSTOM")

        val gateway = FakePlayBillingGateway().apply {
            queryStatus = BillingQueryStatus.OK
            purchases = emptyList()
        }
        val appIconRepo = FakeAppIconRepository(initialIcon = AppIcon.NOIR_GOLD)
        val repo = PlayBillingSupporterRepository(
            dataStore = supporterStore,
            billingGateway = gateway,
            themePreferencesRepository = themePrefs,
            widgetAppearancePreferencesRepository = widgetPrefs,
            appIconRepository = appIconRepo,
            appBuildInfo = AppBuildInfo(versionName = "1.0.4", isDebug = false),
            scope = backgroundScope
        )

        val outcome = repo.refreshEntitlement(isUserInitiated = false)
        assertThat(outcome).isEqualTo(SupporterRefreshOutcome.NotOwned(downgraded = true))
        assertThat(repo.observeEntitlement().first().isSupporter).isFalse()
        assertThat(themePrefs.observeThemePack().first()).isEqualTo(AppThemePack.CLASSIC)
        assertThat(widgetPrefs.observeBrandPillConfig().first()).isEqualTo(WidgetBrandPillConfig())
        assertThat(appIconRepo.observeAppIcon().first()).isEqualTo(AppIcon.DEFAULT)
    }

    @Test
    fun `pending purchase does not unlock supporter until state becomes PURCHASED`() = runTest(
        UnconfinedTestDispatcher()
    ) {
        val supporterStore = InMemoryPreferencesDataStore()
        val appearanceStore = InMemoryPreferencesDataStore()
        val gateway = FakePlayBillingGateway()
        val repo = PlayBillingSupporterRepository(
            dataStore = supporterStore,
            billingGateway = gateway,
            themePreferencesRepository = DataStoreThemePreferencesRepository(appearanceStore),
            widgetAppearancePreferencesRepository = DataStoreWidgetAppearancePreferencesRepository(appearanceStore),
            appIconRepository = FakeAppIconRepository(),
            appBuildInfo = AppBuildInfo(versionName = "1.0.4", isDebug = false),
            scope = backgroundScope
        )

        gateway.updates.tryEmit(
            BillingPurchaseUpdate.Updated(
                listOf(
                    BillingPurchaseRecord(
                        productIds = listOf(SupporterProductIds.SUPPORTER_UNLOCK),
                        purchaseToken = "tok-pending",
                        state = BillingPurchaseState.PENDING,
                        isAcknowledged = false
                    )
                )
            )
        )

        val pendingEntitlement = repo.observeEntitlement().first()
        assertThat(pendingEntitlement.isSupporter).isFalse()
        assertThat(pendingEntitlement.purchaseState).isEqualTo(SupporterPurchaseState.PENDING)
        assertThat(gateway.acknowledgedTokens.isEmpty()).isTrue()

        gateway.updates.tryEmit(
            BillingPurchaseUpdate.Updated(
                listOf(
                    BillingPurchaseRecord(
                        productIds = listOf(SupporterProductIds.SUPPORTER_UNLOCK),
                        purchaseToken = "tok-purchased",
                        state = BillingPurchaseState.PURCHASED,
                        isAcknowledged = false
                    )
                )
            )
        )

        val unlockedEntitlement = repo.observeEntitlement().first()
        assertThat(unlockedEntitlement.isSupporter).isTrue()
        assertThat(unlockedEntitlement.purchaseState).isEqualTo(SupporterPurchaseState.PURCHASED)
        assertThat(unlockedEntitlement.error).isNull()
        assertThat(gateway.acknowledgedTokens).isEqualTo(listOf("tok-purchased"))
    }

    @Test
    fun `debug override unlocks in debug build and is ignored in release build`() = runTest(
        UnconfinedTestDispatcher()
    ) {
        val appearanceStore = InMemoryPreferencesDataStore()
        val debugStore = InMemoryPreferencesDataStore()
        val debugRepo = PlayBillingSupporterRepository(
            dataStore = debugStore,
            billingGateway = FakePlayBillingGateway(),
            themePreferencesRepository = DataStoreThemePreferencesRepository(appearanceStore),
            widgetAppearancePreferencesRepository = DataStoreWidgetAppearancePreferencesRepository(appearanceStore),
            appIconRepository = FakeAppIconRepository(),
            appBuildInfo = AppBuildInfo(versionName = "1.0.4", isDebug = true),
            scope = backgroundScope
        )
        debugRepo.setDebugSupporterOverride(true)
        assertThat(debugRepo.observeEntitlement().first().isSupporter).isTrue()
        assertThat(debugRepo.observeEntitlement().first().isDebugOverrideEnabled).isTrue()

        val releaseStore = InMemoryPreferencesDataStore()
        val releaseRepo = PlayBillingSupporterRepository(
            dataStore = releaseStore,
            billingGateway = FakePlayBillingGateway(),
            themePreferencesRepository = DataStoreThemePreferencesRepository(appearanceStore),
            widgetAppearancePreferencesRepository = DataStoreWidgetAppearancePreferencesRepository(appearanceStore),
            appIconRepository = FakeAppIconRepository(),
            appBuildInfo = AppBuildInfo(versionName = "1.0.4", isDebug = false),
            scope = backgroundScope
        )
        releaseRepo.setDebugSupporterOverride(true)
        assertThat(releaseRepo.observeEntitlement().first().isSupporter).isFalse()
        assertThat(releaseRepo.observeEntitlement().first().isDebugOverrideEnabled).isFalse()
    }

    @Test
    fun `turning off debug override resets theme and brand pill when not cached supporter`() = runTest(
        UnconfinedTestDispatcher()
    ) {
        val appearanceStore = InMemoryPreferencesDataStore()
        val themePrefs = DataStoreThemePreferencesRepository(appearanceStore)
        val widgetPrefs = DataStoreWidgetAppearancePreferencesRepository(appearanceStore)
        val appIconRepo = FakeAppIconRepository()
        val repo = PlayBillingSupporterRepository(
            dataStore = InMemoryPreferencesDataStore(),
            billingGateway = FakePlayBillingGateway().apply {
                queryStatus = BillingQueryStatus.UNAVAILABLE
            },
            themePreferencesRepository = themePrefs,
            widgetAppearancePreferencesRepository = widgetPrefs,
            appIconRepository = appIconRepo,
            appBuildInfo = AppBuildInfo(versionName = "1.0.4", isDebug = true),
            scope = backgroundScope
        )

        repo.setDebugSupporterOverride(true)
        themePrefs.setThemePack(AppThemePack.BERRY_SODA)
        widgetPrefs.setShowBrandPill(false)
        widgetPrefs.setBrandPillText("CUSTOM")
        appIconRepo.setAppIcon(AppIcon.PIXEL)

        repo.setDebugSupporterOverride(false)
        assertThat(repo.observeEntitlement().first().isSupporter).isFalse()
        assertThat(themePrefs.observeThemePack().first()).isEqualTo(AppThemePack.CLASSIC)
        assertThat(widgetPrefs.observeBrandPillConfig().first()).isEqualTo(WidgetBrandPillConfig())
        assertThat(appIconRepo.observeAppIcon().first()).isEqualTo(AppIcon.DEFAULT)
    }

    @Test
    fun `user initiated refresh acknowledges owned purchase and unlocks supporter`() = runTest(
        UnconfinedTestDispatcher()
    ) {
        val appearanceStore = InMemoryPreferencesDataStore()
        val gateway = FakePlayBillingGateway().apply {
            queryStatus = BillingQueryStatus.OK
            purchases = listOf(
                BillingPurchaseRecord(
                    productIds = listOf(SupporterProductIds.SUPPORTER_UNLOCK),
                    purchaseToken = "tok-restore",
                    state = BillingPurchaseState.PURCHASED,
                    isAcknowledged = false
                )
            )
        }
        val repo = PlayBillingSupporterRepository(
            dataStore = InMemoryPreferencesDataStore(),
            billingGateway = gateway,
            themePreferencesRepository = DataStoreThemePreferencesRepository(appearanceStore),
            widgetAppearancePreferencesRepository = DataStoreWidgetAppearancePreferencesRepository(appearanceStore),
            appIconRepository = FakeAppIconRepository(),
            appBuildInfo = AppBuildInfo(versionName = "1.0.4", isDebug = false),
            scope = backgroundScope
        )

        val outcome = repo.refreshEntitlement(isUserInitiated = true)
        assertThat(outcome).isEqualTo(SupporterRefreshOutcome.Owned)
        assertThat(gateway.acknowledgedTokens).isEqualTo(listOf("tok-restore"))
        val entitlement = repo.observeEntitlement().first()
        assertThat(entitlement.isSupporter).isTrue()
        assertThat(entitlement.purchaseState).isEqualTo(SupporterPurchaseState.PURCHASED)
        assertThat(entitlement.error).isNull()
    }

    @Test
    fun `user initiated refresh with no purchase resets from loading to idle with NO_PURCHASE_FOUND`() = runTest(
        UnconfinedTestDispatcher()
    ) {
        val appearanceStore = InMemoryPreferencesDataStore()
        val gateway = FakePlayBillingGateway().apply {
            queryStatus = BillingQueryStatus.OK
            purchases = emptyList()
        }
        val repo = PlayBillingSupporterRepository(
            dataStore = InMemoryPreferencesDataStore(),
            billingGateway = gateway,
            themePreferencesRepository = DataStoreThemePreferencesRepository(appearanceStore),
            widgetAppearancePreferencesRepository = DataStoreWidgetAppearancePreferencesRepository(appearanceStore),
            appIconRepository = FakeAppIconRepository(),
            appBuildInfo = AppBuildInfo(versionName = "1.0.4", isDebug = false),
            scope = backgroundScope
        )

        val outcome = repo.refreshEntitlement(isUserInitiated = true)
        assertThat(outcome).isEqualTo(SupporterRefreshOutcome.NotOwned(downgraded = false))
        val entitlement = repo.observeEntitlement().first()
        assertThat(entitlement.isSupporter).isFalse()
        assertThat(entitlement.purchaseState).isEqualTo(SupporterPurchaseState.IDLE)
        assertThat(entitlement.error).isEqualTo(SupporterError.NO_PURCHASE_FOUND)
    }

    @Test
    fun `user initiated refresh recovers from unexpected exception without staying in loading`() = runTest(
        UnconfinedTestDispatcher()
    ) {
        val appearanceStore = InMemoryPreferencesDataStore()
        val throwingGateway = object : PlayBillingGateway {
            override val purchaseUpdates: Flow<BillingPurchaseUpdate> = MutableSharedFlow()
            override suspend fun queryProductInfo(productId: String): BillingProductInfo? = null
            override suspend fun queryPurchases(): Pair<BillingQueryStatus, List<BillingPurchaseRecord>> {
                throw IllegalStateException("Unexpected billing crash")
            }

            override suspend fun acknowledgePurchase(purchaseToken: String): Boolean = false
            override suspend fun launchBillingFlow(
                activity: Activity,
                productId: String
            ): SupporterPurchaseLaunchResult = SupporterPurchaseLaunchResult.Error
        }
        val repo = PlayBillingSupporterRepository(
            dataStore = InMemoryPreferencesDataStore(),
            billingGateway = throwingGateway,
            themePreferencesRepository = DataStoreThemePreferencesRepository(appearanceStore),
            widgetAppearancePreferencesRepository = DataStoreWidgetAppearancePreferencesRepository(appearanceStore),
            appIconRepository = FakeAppIconRepository(),
            appBuildInfo = AppBuildInfo(versionName = "1.0.4", isDebug = false),
            scope = backgroundScope
        )

        val outcome = repo.refreshEntitlement(isUserInitiated = true)
        assertThat(outcome).isEqualTo(SupporterRefreshOutcome.Error(SupporterError.BILLING_UNAVAILABLE))
        val entitlement = repo.observeEntitlement().first()
        assertThat(entitlement.purchaseState).isEqualTo(SupporterPurchaseState.ERROR)
        assertThat(entitlement.error).isEqualTo(SupporterError.BILLING_UNAVAILABLE)
    }
}
