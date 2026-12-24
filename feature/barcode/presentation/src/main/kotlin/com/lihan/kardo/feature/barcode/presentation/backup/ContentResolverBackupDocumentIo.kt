package com.lihan.kardo.feature.barcode.presentation.backup

import android.content.Context
import android.net.Uri
import com.lihan.kardo.core.domain.Result
import com.lihan.kardo.feature.barcode.domain.model.BarcodeBackupError
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream

class ContentResolverBackupDocumentIo(
    private val context: Context,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) : BackupDocumentIo {

    override suspend fun writeText(uri: Uri, content: String): Result<Unit, BarcodeBackupError> {
        return withContext(ioDispatcher) {
            try {
                val stream = context.contentResolver.openOutputStream(uri, "wt")
                    ?: context.contentResolver.openOutputStream(uri)
                    ?: return@withContext Result.Error(BarcodeBackupError.IO_ERROR)
                stream.use { output ->
                    output.write(content.toByteArray(Charsets.UTF_8))
                    output.flush()
                }
                Result.Success(Unit)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                Result.Error(BarcodeBackupError.IO_ERROR)
            }
        }
    }

    override suspend fun readText(uri: Uri): Result<String, BarcodeBackupError> {
        return withContext(ioDispatcher) {
            try {
                val stream = context.contentResolver.openInputStream(uri)
                    ?: return@withContext Result.Error(BarcodeBackupError.IO_ERROR)
                stream.use { input ->
                    val buffer = ByteArray(READ_BUFFER_SIZE_BYTES)
                    val output = ByteArrayOutputStream()
                    var totalBytesRead = 0
                    while (true) {
                        val bytesRead = input.read(buffer)
                        if (bytesRead == -1) break
                        totalBytesRead += bytesRead
                        if (totalBytesRead > MAX_BACKUP_BYTES) {
                            return@withContext Result.Error(BarcodeBackupError.IO_ERROR)
                        }
                        output.write(buffer, 0, bytesRead)
                    }
                    Result.Success(output.toString(Charsets.UTF_8.name()))
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                Result.Error(BarcodeBackupError.IO_ERROR)
            }
        }
    }

    private companion object {
        const val READ_BUFFER_SIZE_BYTES = 8 * 1024
        const val MAX_BACKUP_BYTES = 5 * 1024 * 1024
    }
}
