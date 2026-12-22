package com.lihan.kardo.core.data.billing

import android.app.Activity
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import com.lihan.kardo.core.domain.AppBuildInfo
import com.lihan.kardo.core.domain.AppIcon
import com.lihan.kardo.core.domain.AppIconRepository
import com.lihan.kardo.core.domain.AppThemePack
import com.lihan.kardo.core.domain.SupporterEntitlement
import com.lihan.kardo.core.domain.SupporterError
import com.lihan.kardo.core.domain.SupporterProductIds
import com.lihan.kardo.core.domain.SupporterPurchaseLaunchResult
import com.lihan.kardo.core.domain.SupporterPurchaseState
import com.lihan.kardo.core.domain.SupporterRefreshOutcome
import com.lihan.kardo.core.domain.SupporterRepository
import com.lihan.kardo.core.domain.ThemePreferencesRepository
import com.lihan.kardo.core.domain.WidgetAppearancePreferencesRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import java.io.IOException

class PlayBillingSupporterRepository internal constructor(
    private val dataStore: DataStore<Preferences>,
    private val billingGateway: PlayBillingGateway,
    private val themePreferencesRepository: ThemePreferencesRepository,
    private val widgetAppearancePreferencesRepository: WidgetAppearancePreferencesRepository,
    private val appIconRepository: AppIconRepository,
    private val appBuildInfo: AppBuildInfo,
    scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
) : SupporterRepository {

    private data class TransientBillingState(
        val localizedPrice: String? = null,
        val purchaseState: SupporterPurchaseState = SupporterPurchaseState.IDLE,
        val error: SupporterError? = null
    )

    private val isSupporterKey = booleanPreferencesKey("is_supporter")
    private val debugOverrideKey = booleanPreferencesKey("debug_supporter_override")
    private val transientState = MutableStateFlow(TransientBillingState())

    init {
        billingGateway.purchaseUpdates
            .onEach { update -> handlePurchaseUpdate(update) }
            .launchIn(scope)
    }

    override fun observeEntitlement(): Flow<SupporterEntitlement> {
        val prefsFlow = dataStore.data
            .catch { exception ->
                if (exception is IOException) {
                    emit(emptyPreferences())
                } else {
                    throw exception
                }
            }

        return combine(prefsFlow, transientState) { prefs, transient ->
            val cachedSupporter = prefs[isSupporterKey] ?: false
            val debugOverride = appBuildInfo.isDebug && (prefs[debugOverrideKey] ?: false)
            SupporterEntitlement(
                isSupporter = cachedSupporter || debugOverride,
                localizedPrice = transient.localizedPrice,
                purchaseState = transient.purchaseState,
                isDebugOverrideEnabled = debugOverride,
                error = transient.error
            )
        }
    }

    override suspend fun refreshEntitlement(isUserInitiated: Boolean): SupporterRefreshOutcome {
        if (isUserInitiated) {
            transientState.update {
                it.copy(purchaseState = SupporterPurchaseState.LOADING, error = null)
            }
        }

        return try {
            val productInfo = billingGateway.queryProductInfo(SupporterProductIds.SUPPORTER_UNLOCK)
            if (productInfo != null) {
                transientState.update { it.copy(localizedPrice = productInfo.formattedPrice) }
            }

            val (status, purchases) = billingGateway.queryPurchases()
            if (status != BillingQueryStatus.OK) {
                transientState.update {
                    it.copy(
                        purchaseState = if (isUserInitiated) SupporterPurchaseState.ERROR else SupporterPurchaseState.IDLE,
                        error = if (isUserInitiated) SupporterError.BILLING_UNAVAILABLE else null
                    )
                }
                return SupporterRefreshOutcome.Error(SupporterError.BILLING_UNAVAILABLE)
            }

            val matchingPurchase = purchases.firstOrNull {
                SupporterProductIds.SUPPORTER_UNLOCK in it.productIds
            }

            when (matchingPurchase?.state) {
                BillingPurchaseState.PURCHASED -> {
                    val acknowledged = if (matchingPurchase.isAcknowledged) {
                        true
                    } else {
                        billingGateway.acknowledgePurchase(matchingPurchase.purchaseToken)
                    }
                    if (!acknowledged) {
                        transientState.update {
                            it.copy(
                                purchaseState = SupporterPurchaseState.ERROR,
                                error = SupporterError.ACKNOWLEDGE_FAILED
                            )
                        }
                        SupporterRefreshOutcome.Error(SupporterError.ACKNOWLEDGE_FAILED)
                    } else {
                        setCachedSupporter(true)
                        transientState.update {
                            it.copy(
                                purchaseState = SupporterPurchaseState.PURCHASED,
                                error = null
                            )
                        }
                        SupporterRefreshOutcome.Owned
                    }
                }

                BillingPurchaseState.PENDING -> {
                    transientState.update {
                        it.copy(
                            purchaseState = SupporterPurchaseState.PENDING,
                            error = null
                        )
                    }
                    SupporterRefreshOutcome.Pending
                }

                else -> {
                    val prefs = dataStore.data
                        .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
                        .first()
                    val wasCachedSupporter = prefs[isSupporterKey] ?: false
                    val debugOverride = appBuildInfo.isDebug && (prefs[debugOverrideKey] ?: false)
                    val hasNonDefaultAppearance =
                        themePreferencesRepository.observeThemePack().first() != AppThemePack.CLASSIC ||
                            widgetAppearancePreferencesRepository.observeBrandPillConfig().first() !=
                            com.lihan.kardo.core.domain.WidgetBrandPillConfig() ||
                            appIconRepository.observeAppIcon().first() != AppIcon.DEFAULT

                    val downgraded = if (!debugOverride && (wasCachedSupporter || hasNonDefaultAppearance)) {
                        setCachedSupporter(false)
                        themePreferencesRepository.setThemePack(AppThemePack.CLASSIC)
                        widgetAppearancePreferencesRepository.resetToDefault()
                        appIconRepository.resetToDefault()
                        true
                    } else {
                        false
                    }

                    transientState.update {
                        it.copy(
                            purchaseState = SupporterPurchaseState.IDLE,
                            error = if (isUserInitiated) SupporterError.NO_PURCHASE_FOUND else null
                        )
                    }
                    SupporterRefreshOutcome.NotOwned(downgraded = downgraded)
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            transientState.update {
                it.copy(
                    purchaseState = if (isUserInitiated) SupporterPurchaseState.ERROR else SupporterPurchaseState.IDLE,
                    error = if (isUserInitiated) SupporterError.BILLING_UNAVAILABLE else null
                )
            }
            SupporterRefreshOutcome.Error(SupporterError.BILLING_UNAVAILABLE)
        }
    }

    suspend fun launchPurchase(activity: Activity): SupporterPurchaseLaunchResult {
        transientState.update { it.copy(error = null) }
        val result = billingGateway.launchBillingFlow(activity, SupporterProductIds.SUPPORTER_UNLOCK)
        when (result) {
            SupporterPurchaseLaunchResult.AlreadyOwned -> {
                refreshEntitlement(isUserInitiated = true)
            }

            SupporterPurchaseLaunchResult.Unavailable -> {
                transientState.update {
                    it.copy(
                        purchaseState = SupporterPurchaseState.ERROR,
                        error = SupporterError.BILLING_UNAVAILABLE
                    )
                }
            }

            SupporterPurchaseLaunchResult.Error -> {
                transientState.update {
                    it.copy(
                        purchaseState = SupporterPurchaseState.ERROR,
                        error = SupporterError.PURCHASE_FAILED
                    )
                }
            }

            SupporterPurchaseLaunchResult.Launched -> Unit
        }
        return result
    }

    override suspend fun setDebugSupporterOverride(enabled: Boolean) {
        if (!appBuildInfo.isDebug) return
        dataStore.edit { prefs ->
            prefs[debugOverrideKey] = enabled
        }
        if (!enabled) {
            val prefs = dataStore.data
                .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
                .first()
            val cachedSupporter = prefs[isSupporterKey] ?: false
            if (!cachedSupporter) {
                themePreferencesRepository.setThemePack(AppThemePack.CLASSIC)
                widgetAppearancePreferencesRepository.resetToDefault()
                appIconRepository.resetToDefault()
            }
        }
    }

    override fun clearError() {
        transientState.update {
            it.copy(
                purchaseState = if (it.purchaseState == SupporterPurchaseState.ERROR) {
                    SupporterPurchaseState.IDLE
                } else {
                    it.purchaseState
                },
                error = null
            )
        }
    }

    private suspend fun handlePurchaseUpdate(update: BillingPurchaseUpdate) {
        when (update) {
            is BillingPurchaseUpdate.Updated -> {
                val target = update.purchases.firstOrNull {
                    SupporterProductIds.SUPPORTER_UNLOCK in it.productIds
                } ?: return

                when (target.state) {
                    BillingPurchaseState.PURCHASED -> {
                        val acknowledged = if (target.isAcknowledged) {
                            true
                        } else {
                            billingGateway.acknowledgePurchase(target.purchaseToken)
                        }
                        if (acknowledged) {
                            setCachedSupporter(true)
                            transientState.update {
                                it.copy(
                                    purchaseState = SupporterPurchaseState.PURCHASED,
                                    error = null
                                )
                            }
                        } else {
                            transientState.update {
                                it.copy(
                                    purchaseState = SupporterPurchaseState.ERROR,
                                    error = SupporterError.ACKNOWLEDGE_FAILED
                                )
                            }
                        }
                    }

                    BillingPurchaseState.PENDING -> {
                        transientState.update {
                            it.copy(
                                purchaseState = SupporterPurchaseState.PENDING,
                                error = null
                            )
                        }
                    }

                    BillingPurchaseState.UNSPECIFIED -> Unit
                }
            }

            BillingPurchaseUpdate.UserCancelled -> {
                transientState.update {
                    it.copy(
                        purchaseState = SupporterPurchaseState.IDLE,
                        error = SupporterError.PURCHASE_CANCELLED
                    )
                }
            }

            is BillingPurchaseUpdate.Error -> {
                transientState.update {
                    it.copy(
                        purchaseState = SupporterPurchaseState.ERROR,
                        error = SupporterError.PURCHASE_FAILED
                    )
                }
            }
        }
    }

    private suspend fun setCachedSupporter(value: Boolean) {
        dataStore.edit { prefs ->
            prefs[isSupporterKey] = value
        }
    }
}
