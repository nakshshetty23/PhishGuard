package com.phishguard.app

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.annotation.RequiresApi
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.util.Date

sealed interface ReportDownloadResult {
    data class Success(
        val uri: Uri?,
        val fileName: String,
        val savedLocation: String,
    ) : ReportDownloadResult

    data class Failure(val message: String) : ReportDownloadResult
}

object ReportDownloader {

    suspend fun saveReport(
        context: Context,
        response: CheckResponse,
        timestamp: Date = Date(),
    ): ReportDownloadResult = withContext(Dispatchers.IO) {
        val fileName = ReportFileHelper.buildReportFileName(response.url, timestamp)
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                saveViaMediaStore(context, response, fileName, timestamp)
            } else {
                saveToAppDownloads(context, response, fileName, timestamp)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            ReportDownloadResult.Failure(e.message ?: "Unable to save PDF report.")
        }
    }

    @RequiresApi(Build.VERSION_CODES.Q)
    private suspend fun saveViaMediaStore(
        context: Context,
        response: CheckResponse,
        fileName: String,
        timestamp: Date,
    ): ReportDownloadResult {
        val resolver = context.contentResolver
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
            put(MediaStore.MediaColumns.MIME_TYPE, "application/pdf")
            put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
            put(MediaStore.MediaColumns.IS_PENDING, 1)
        }

        val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
            ?: throw IOException("MediaStore failed to create download entry.")

        try {
            val stream = resolver.openOutputStream(uri)
                ?: throw IOException("Could not open output stream for download.")
            stream.use { out ->
                ReportPdfGenerator.writePdf(response, out, timestamp)
            }
            val publishValues = ContentValues().apply {
                put(MediaStore.MediaColumns.IS_PENDING, 0)
            }
            resolver.update(uri, publishValues, null, null)
            return ReportDownloadResult.Success(
                uri = uri,
                fileName = fileName,
                savedLocation = "Downloads/$fileName",
            )
        } catch (e: Exception) {
            runCatching { resolver.delete(uri, null, null) }
            throw e
        }
    }

    private suspend fun saveToAppDownloads(
        context: Context,
        response: CheckResponse,
        fileName: String,
        timestamp: Date,
    ): ReportDownloadResult {
        val dir = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS) ?: context.filesDir
        if (!dir.exists() && !dir.mkdirs()) {
            throw IOException("Could not create downloads directory.")
        }
        val target = File(dir, fileName)
        FileOutputStream(target).use { out ->
            ReportPdfGenerator.writePdf(response, out, timestamp)
        }
        // Without a configured FileProvider, do not expose raw file:// URIs across apps.
        return ReportDownloadResult.Success(
            uri = null,
            fileName = fileName,
            savedLocation = target.absolutePath,
        )
    }
}
