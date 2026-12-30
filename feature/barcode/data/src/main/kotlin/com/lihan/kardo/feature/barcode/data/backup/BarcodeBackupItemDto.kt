package com.lihan.kardo.feature.barcode.data.backup

import kotlinx.serialization.Serializable

/**
 * 單筆條碼的備份 JSON DTO。
 *
 * 解碼時未知的 `iconKey` / `toneKey` 會回退預設值；空白 `id` 或非正數 `createdAtEpochMillis` 會自動補齊；
 * `formatKey` 為可選欄位（舊版備份缺少時回退 `null` 自動偵測），若已知 `formatKey` 與內容驗證不符會丟棄後改用自動偵測重試。
 */
@Serializable
data class BarcodeBackupItemDto(
    val id: String = "",
    val title: String = "",
    val code: String = "",
    val iconKey: String = "",
    val toneKey: String = "",
    val isSelectedForWidget: Boolean = false,
    val createdAtEpochMillis: Long = 0L,
    val formatKey: String? = null
)
