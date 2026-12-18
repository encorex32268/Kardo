package com.lihan.kardo.core.presentation

import android.app.Activity
import com.lihan.kardo.core.domain.SupporterPurchaseLaunchResult

fun interface SupporterPurchaseLauncher {
    suspend fun launchPurchase(activity: Activity): SupporterPurchaseLaunchResult
}
