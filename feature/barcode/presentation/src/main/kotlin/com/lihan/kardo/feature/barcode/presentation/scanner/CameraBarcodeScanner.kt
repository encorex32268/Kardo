package com.lihan.kardo.feature.barcode.presentation.scanner

import android.content.Context
import com.google.android.gms.common.api.CommonStatusCodes
import com.google.mlkit.common.MlKitException
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.codescanner.GmsBarcodeScannerOptions
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning
import com.lihan.kardo.feature.barcode.domain.model.BarcodeScanError
import com.lihan.kardo.feature.barcode.domain.model.ScannedBarcodeCandidate

/**
 * 封裝 Google Code Scanner（免 `CAMERA` 權限），限定掃描 `CODE_39`、`CODE_128` 與 `EAN_13`。
 */
class CameraBarcodeScanner(
    private val context: Context
) {

    private val scanner by lazy {
        GmsBarcodeScanning.getClient(
            context,
            GmsBarcodeScannerOptions.Builder()
                .setBarcodeFormats(
                    Barcode.FORMAT_CODE_39,
                    Barcode.FORMAT_CODE_128,
                    Barcode.FORMAT_EAN_13
                )
                .enableAutoZoom()
                .build()
        )
    }

    fun startScan(
        onSuccess: (ScannedBarcodeCandidate) -> Unit,
        onError: (BarcodeScanError) -> Unit,
        onCanceled: () -> Unit = {}
    ) {
        scanner.startScan()
            .addOnSuccessListener { barcode ->
                val rawValue = barcode.rawValue?.trim().orEmpty()
                val format = mapMlKitBarcodeFormat(barcode.format)
                if (rawValue.isEmpty() || format == null) {
                    onError(BarcodeScanError.NO_SUPPORTED_BARCODE_FOUND)
                } else {
                    onSuccess(ScannedBarcodeCandidate(rawValue = rawValue, format = format))
                }
            }
            .addOnCanceledListener {
                onCanceled()
            }
            .addOnFailureListener { exception ->
                val error = when {
                    exception is MlKitException && exception.errorCode == MlKitException.UNAVAILABLE -> {
                        BarcodeScanError.SCANNER_UNAVAILABLE
                    }

                    exception is MlKitException && exception.errorCode == CommonStatusCodes.API_NOT_CONNECTED -> {
                        BarcodeScanError.SCANNER_UNAVAILABLE
                    }

                    else -> BarcodeScanError.SCAN_FAILED
                }
                onError(error)
            }
    }
}
