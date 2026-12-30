package com.lihan.kardo.feature.barcode.presentation.di

import com.lihan.kardo.feature.barcode.presentation.backup.BackupDocumentIo
import com.lihan.kardo.feature.barcode.presentation.backup.ContentResolverBackupDocumentIo
import com.lihan.kardo.feature.barcode.presentation.createedit.CreateEditViewModel
import com.lihan.kardo.feature.barcode.presentation.home.KardoHomeViewModel
import com.lihan.kardo.feature.barcode.presentation.list.KardoListViewModel
import com.lihan.kardo.feature.barcode.presentation.preview.BarcodePreviewViewModel
import com.lihan.kardo.feature.barcode.presentation.scanner.BarcodeImageDecoder
import com.lihan.kardo.feature.barcode.presentation.scanner.MlKitBarcodeImageDecoder
import com.lihan.kardo.feature.barcode.presentation.settings.SettingsViewModel
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val barcodePresentationModule = module {
    single<BackupDocumentIo> { ContentResolverBackupDocumentIo(androidContext()) }
    single<BarcodeImageDecoder> { MlKitBarcodeImageDecoder(androidContext()) }
    viewModelOf(::KardoHomeViewModel)
    viewModelOf(::KardoListViewModel)
    viewModelOf(::CreateEditViewModel)
    viewModelOf(::BarcodePreviewViewModel)
    viewModelOf(::SettingsViewModel)
}
