package com.lihan.kardo.core.domain

/**
 * Configuration for the top brand pill shown on both [KardoHomeScreen] and [KardoWidget].
 */
data class WidgetBrandPillConfig(
    val showBrandPill: Boolean = true,
    val customText: String = ""
) {
    fun resolvedText(defaultText: String = DEFAULT_TEXT): String {
        return customText.trim().ifEmpty { defaultText }
    }

    companion object {
        const val MAX_LENGTH = 16
        const val DEFAULT_TEXT = "KARDO"

        /**
         * Normalizes user input into a single line and caps it at [MAX_LENGTH] characters.
         */
        fun sanitize(raw: String): String {
            return raw
                .replace('\r', ' ')
                .replace('\n', ' ')
                .take(MAX_LENGTH)
        }
    }
}
