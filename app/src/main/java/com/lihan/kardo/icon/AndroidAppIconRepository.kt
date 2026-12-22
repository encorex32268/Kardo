package com.lihan.kardo.icon

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import com.lihan.kardo.core.domain.AppIcon
import com.lihan.kardo.core.domain.AppIconRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

internal object AppIconAliasResolver {
    const val COMPONENT_STATE_DEFAULT = PackageManager.COMPONENT_ENABLED_STATE_DEFAULT
    const val COMPONENT_STATE_ENABLED = PackageManager.COMPONENT_ENABLED_STATE_ENABLED
    const val COMPONENT_STATE_DISABLED = PackageManager.COMPONENT_ENABLED_STATE_DISABLED

    private val aliasSuffixes: Map<AppIcon, String> = mapOf(
        AppIcon.DEFAULT to "MainActivityDefault",
        AppIcon.CHAMPAGNE to "MainActivityChampagne",
        AppIcon.MIDNIGHT to "MainActivityMidnight",
        AppIcon.NOIR_GOLD to "MainActivityNoirGold",
        AppIcon.PIXEL to "MainActivityPixel",
        AppIcon.STEALTH to "MainActivityStealth",
        AppIcon.SUPPORTER to "MainActivitySupporter"
    )

    fun aliasClassName(packageName: String, icon: AppIcon): String {
        val suffix = aliasSuffixes.getValue(icon)
        return "$packageName.$suffix"
    }

    fun resolveActiveIcon(states: Map<AppIcon, Int>): AppIcon {
        val explicitlyEnabled = AppIcon.entries.firstOrNull { icon ->
            states[icon] == COMPONENT_STATE_ENABLED
        }
        if (explicitlyEnabled != null) {
            return explicitlyEnabled
        }
        return if (states[AppIcon.DEFAULT] == COMPONENT_STATE_DEFAULT) {
            AppIcon.DEFAULT
        } else {
            AppIcon.DEFAULT
        }
    }

    fun isEffectivelyEnabled(icon: AppIcon, state: Int): Boolean {
        return when (state) {
            COMPONENT_STATE_ENABLED -> true
            COMPONENT_STATE_DEFAULT -> icon == AppIcon.DEFAULT
            else -> false
        }
    }
}

class AndroidAppIconRepository(
    context: Context
) : AppIconRepository {

    private val appContext = context.applicationContext
    private val packageManager = appContext.packageManager
    private val packageName = appContext.packageName
    private val activeIcon = MutableStateFlow(readCurrentIcon())

    override fun observeAppIcon(): Flow<AppIcon> = activeIcon.asStateFlow()

    override suspend fun setAppIcon(icon: AppIcon) {
        val targetComponent = componentNameFor(icon)
        val targetState = packageManager.getComponentEnabledSetting(targetComponent)
        if (!AppIconAliasResolver.isEffectivelyEnabled(icon, targetState)) {
            packageManager.setComponentEnabledSetting(
                targetComponent,
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                PackageManager.DONT_KILL_APP
            )
        }

        AppIcon.entries.forEach { candidate ->
            if (candidate == icon) return@forEach
            val candidateComponent = componentNameFor(candidate)
            val candidateState = packageManager.getComponentEnabledSetting(candidateComponent)
            if (candidateState != PackageManager.COMPONENT_ENABLED_STATE_DISABLED) {
                packageManager.setComponentEnabledSetting(
                    candidateComponent,
                    PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                    PackageManager.DONT_KILL_APP
                )
            }
        }

        activeIcon.value = icon
    }

    override suspend fun resetToDefault() {
        setAppIcon(AppIcon.DEFAULT)
    }

    private fun readCurrentIcon(): AppIcon {
        val states = AppIcon.entries.associateWith { icon ->
            packageManager.getComponentEnabledSetting(componentNameFor(icon))
        }
        return AppIconAliasResolver.resolveActiveIcon(states)
    }

    private fun componentNameFor(icon: AppIcon): ComponentName {
        return ComponentName(
            packageName,
            AppIconAliasResolver.aliasClassName(packageName, icon)
        )
    }
}
