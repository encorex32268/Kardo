package com.lihan.kardo.icon

import com.lihan.kardo.core.domain.AppIcon
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppIconAliasResolverTest {

    @Test
    fun resolveActiveIcon_allDefault_returnsDefault() {
        val states = AppIcon.entries.associateWith { AppIconAliasResolver.COMPONENT_STATE_DEFAULT }
        assertEquals(AppIcon.DEFAULT, AppIconAliasResolver.resolveActiveIcon(states))
    }

    @Test
    fun resolveActiveIcon_limitedAliasEnabled_returnsLimitedIcon() {
        val states = AppIcon.entries.associateWith { AppIconAliasResolver.COMPONENT_STATE_DISABLED }
            .toMutableMap()
            .apply { put(AppIcon.NOIR_GOLD, AppIconAliasResolver.COMPONENT_STATE_ENABLED) }

        assertEquals(AppIcon.NOIR_GOLD, AppIconAliasResolver.resolveActiveIcon(states))
    }

    @Test
    fun resolveActiveIcon_allDisabled_fallsBackToDefault() {
        val states = AppIcon.entries.associateWith { AppIconAliasResolver.COMPONENT_STATE_DISABLED }
        assertEquals(AppIcon.DEFAULT, AppIconAliasResolver.resolveActiveIcon(states))
    }

    @Test
    fun resolveActiveIcon_multipleEnabled_returnsFirstInEnumOrder() {
        val states = mapOf(
            AppIcon.DEFAULT to AppIconAliasResolver.COMPONENT_STATE_DISABLED,
            AppIcon.CHAMPAGNE to AppIconAliasResolver.COMPONENT_STATE_ENABLED,
            AppIcon.SUPPORTER to AppIconAliasResolver.COMPONENT_STATE_ENABLED
        )
        assertEquals(AppIcon.CHAMPAGNE, AppIconAliasResolver.resolveActiveIcon(states))
    }

    @Test
    fun isEffectivelyEnabled_defaultStateOnlyTrueForDefaultIcon() {
        assertTrue(
            AppIconAliasResolver.isEffectivelyEnabled(
                AppIcon.DEFAULT,
                AppIconAliasResolver.COMPONENT_STATE_DEFAULT
            )
        )
        assertFalse(
            AppIconAliasResolver.isEffectivelyEnabled(
                AppIcon.PIXEL,
                AppIconAliasResolver.COMPONENT_STATE_DEFAULT
            )
        )
        assertTrue(
            AppIconAliasResolver.isEffectivelyEnabled(
                AppIcon.PIXEL,
                AppIconAliasResolver.COMPONENT_STATE_ENABLED
            )
        )
        assertFalse(
            AppIconAliasResolver.isEffectivelyEnabled(
                AppIcon.DEFAULT,
                AppIconAliasResolver.COMPONENT_STATE_DISABLED
            )
        )
    }

    @Test
    fun aliasClassName_usesPackagePrefixAndExpectedSuffixes() {
        assertEquals(
            "com.lihan.kardo.MainActivityDefault",
            AppIconAliasResolver.aliasClassName("com.lihan.kardo", AppIcon.DEFAULT)
        )
        assertEquals(
            "com.lihan.kardo.MainActivityNoirGold",
            AppIconAliasResolver.aliasClassName("com.lihan.kardo", AppIcon.NOIR_GOLD)
        )
        assertEquals(
            "com.lihan.kardo.MainActivitySupporter",
            AppIconAliasResolver.aliasClassName("com.lihan.kardo", AppIcon.SUPPORTER)
        )
    }
}
