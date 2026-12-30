package com.lihan.kardo.feature.barcode.presentation

object KardoTestTags {
    const val HOME_BARCODE_CARD = "home_barcode_card"
    const val HOME_EMPTY_BOX = "home_empty_box"
    const val HOME_ADD_SLOT = "home_add_slot"
    const val HOME_SETTINGS_BUTTON = "home_settings_button"

    const val LIST_ADD_FAB = "list_add_fab"
    const val LIST_SCAN_FAB = "list_scan_fab"
    const val LIST_IMPORT_IMAGE_FAB = "list_import_image_fab"
    const val LIST_EMPTY_IMPORT_BUTTON = "list_empty_import_button"
    fun listItem(code: String) = "list_item_$code"
    fun listCheckbox(code: String) = "list_checkbox_$code"

    const val CREATE_TITLE_FIELD = "create_title_field"
    const val CREATE_CODE_FIELD = "create_code_field"
    const val CREATE_SCAN_BUTTON = "create_scan_button"
    const val CREATE_IMPORT_IMAGE_BUTTON = "create_import_image_button"
    const val CREATE_DECODING_STATUS = "create_decoding_status"
    const val CREATE_SAVE_BUTTON = "create_save_button"
    const val CREATE_AUTO_DETECT_BADGE = "create_auto_detect_badge"

    const val PREVIEW_BARCODE_CARD = "preview_barcode_card"
    const val PREVIEW_NOT_FOUND = "preview_not_found"

    const val SETTINGS_BACKUP_EXPORT_BUTTON = "settings_backup_export_button"
    const val SETTINGS_BACKUP_IMPORT_BUTTON = "settings_backup_import_button"
}
