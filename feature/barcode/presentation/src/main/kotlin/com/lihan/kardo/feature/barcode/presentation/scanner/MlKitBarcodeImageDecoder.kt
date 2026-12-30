package com.lihan.kardo.feature.barcode.presentation.scanner

import android.content.Context
import android.net.Uri
import com.google.mlkit.common.MlKitException
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import com.lihan.kardo.core.domain.Result
import com.lihan.kardo.feature.barcode.domain.model.BarcodeScanError
import com.lihan.kardo.feature.barcode.domain.model.ScannedBarcodeCandidate
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

class MlKitBarcodeImageDecoder(
    private val context: Context
) : BarcodeImageDecoder {

    private val options = BarcodeScannerOptions.Builder()
        .setBarcodeFormats(
            Barcode.FORMAT_CODE_39,
            Barcode.FORMAT_CODE_128,
            Barcode.FORMAT_EAN_13
        )
        .build()

    override suspend fun decode(
        uriString: String
    ): Result<List<ScannedBarcodeCandidate>, BarcodeScanError> = withContext(Dispatchers.IO) {
        val scanner = BarcodeScanning.getClient(options)
        try {
            val image = InputImage.fromFilePath(context, Uri.parse(uriString))
            val barcodes = scanner.process(image).await()
            val candidates = barcodes.mapNotNull { barcode ->
                val rawValue = barcode.rawValue?.trim().orEmpty()
                val format = mapMlKitBarcodeFormat(barcode.format)
                if (rawValue.isEmpty() || format == null) {
                    null
                } else {
                    ScannedBarcodeCandidate(rawValue = rawValue, format = format)
                }
            }.distinct()

            if (candidates.isEmpty()) {
                Result.Error(BarcodeScanError.NO_SUPPORTED_BARCODE_FOUND)
            } else {
                Result.Success(candidates)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: MlKitException) {
            if (e.errorCode == MlKitException.UNAVAILABLE) {
                Result.Error(BarcodeScanError.SCANNER_UNAVAILABLE)
            } else {
                Result.Error(BarcodeScanError.IMAGE_DECODE_FAILED)
            }
        } catch (_: Exception) {
            Result.Error(BarcodeScanError.IMAGE_DECODE_FAILED)
        } finally {
            scanner.close()
        }
    }
}
