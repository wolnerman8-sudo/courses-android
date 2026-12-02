package com.wolnerman.courses

import android.content.Context
import android.net.Uri
import com.google.android.gms.tasks.Tasks
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.concurrent.TimeUnit

data class PhotoRead(
    val lines: List<PhotoLine> = emptyList(),
    val barcodes: List<String> = emptyList(),
)

/** Lecture hors ligne d'une photo figée : codes-barres ML Kit + OCR latin embarqué. */
object PhotoAnalyzer {

    suspend fun read(ctx: Context, file: File): PhotoRead = withContext(Dispatchers.IO) {
        if (!file.exists() || file.length() == 0L) return@withContext PhotoRead()
        val image = try {
            InputImage.fromFilePath(ctx, Uri.fromFile(file))
        } catch (_: Throwable) {
            return@withContext PhotoRead()
        }
        val barcodes = readBarcodes(image)
        val lines = readText(image)
        PhotoRead(lines = lines, barcodes = barcodes)
    }

    private fun readBarcodes(image: InputImage): List<String> {
        val options = BarcodeScannerOptions.Builder()
            .setBarcodeFormats(
                Barcode.FORMAT_EAN_13,
                Barcode.FORMAT_EAN_8,
                Barcode.FORMAT_UPC_A,
                Barcode.FORMAT_UPC_E,
                Barcode.FORMAT_ITF,
                Barcode.FORMAT_QR_CODE,
            )
            .build()
        val scanner = BarcodeScanning.getClient(options)
        return try {
            val result = Tasks.await(scanner.process(image), 15, TimeUnit.SECONDS)
            result.mapNotNull { bc ->
                PhotoLabelLogic.normalizeBarcode(bc.rawValue)
            }.distinct()
        } catch (_: Throwable) {
            emptyList()
        } finally {
            runCatching { scanner.close() }
        }
    }

    private fun readText(image: InputImage): List<PhotoLine> {
        val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        return try {
            val result = Tasks.await(recognizer.process(image), 20, TimeUnit.SECONDS)
            result.textBlocks.flatMap { block ->
                block.lines.map { line ->
                    val box = line.boundingBox
                    PhotoLine(
                        text = line.text.trim(),
                        height = box?.height(),
                        width = box?.width(),
                        top = box?.top,
                    )
                }
            }.filter { it.text.isNotBlank() }
        } catch (_: Throwable) {
            emptyList()
        } finally {
            runCatching { recognizer.close() }
        }
    }
}
