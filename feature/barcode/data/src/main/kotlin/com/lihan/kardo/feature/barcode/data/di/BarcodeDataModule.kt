package com.lihan.kardo.feature.barcode.data.di

import com.lihan.kardo.feature.barcode.data.repository.OfflineFirstBarcodeRepository
import com.lihan.kardo.feature.barcode.domain.BarcodeMatrixEncoder
import com.lihan.kardo.feature.barcode.domain.BarcodeRepository
import com.lihan.kardo.feature.barcode.domain.ZxingBarcodeMatrixEncoder
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.bind
import org.koin.dsl.module

val barcodeDataModule = module {
    singleOf(::OfflineFirstBarcodeRepository) bind BarcodeRepository::class
    singleOf(::ZxingBarcodeMatrixEncoder) bind BarcodeMatrixEncoder::class
}
