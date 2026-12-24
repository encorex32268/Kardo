package com.lihan.kardo.feature.barcode.data.backup

import kotlinx.serialization.Serializable

const val CURRENT_BACKUP_SCHEMA_VERSION = 1

/**
 * 條碼備份檔 JSON 根物件 DTO（僅包含條碼清單，不含外觀設定與贊助狀態）。
 *
 * `schemaVersion` 與 `barcodes` 允許預設 `null`，以便區分「格式錯誤」與「版本不支援」。
 */
@Serializable
data class BarcodeBackupDocumentDto(
    val schemaVersion: Int? = null,
    val exportedAtEpochMillis: Long = 0L,
    val barcodes: List<BarcodeBackupItemDto>? = null
)
