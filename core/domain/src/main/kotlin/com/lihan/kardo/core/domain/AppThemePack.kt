package com.lihan.kardo.core.domain

enum class AppThemePack {
    CLASSIC,
    RETRO_RECEIPT,
    POCKET_CONSOLE,
    MATCHA_PAPER,
    CYBER_POP,
    BERRY_SODA;

    companion object {
        fun fromStorageValue(value: String?): AppThemePack {
            return entries.firstOrNull { it.name == value } ?: CLASSIC
        }
    }
}
