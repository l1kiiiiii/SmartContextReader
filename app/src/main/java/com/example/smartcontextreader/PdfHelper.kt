package com.example.smartcontextreader

import android.content.Context
import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.text.PDFTextStripper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

object PdfHelper {

    // 1. RENDERER: Turns a PDF page into an Image for your eyes
    suspend fun renderPage(context: Context, uri: Uri, pageIndex: Int): Bitmap? = withContext(Dispatchers.IO) {
        try {
            val fileDescriptor = context.contentResolver.openFileDescriptor(uri, "r") ?: return@withContext null
            val pdfRenderer = PdfRenderer(fileDescriptor)

            // Safety check
            if (pageIndex >= pdfRenderer.pageCount) return@withContext null

            val page = pdfRenderer.openPage(pageIndex)

            // Create a high-res bitmap
            val bitmap = Bitmap.createBitmap(page.width * 2, page.height * 2, Bitmap.Config.ARGB_8888)
            page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)

            page.close()
            pdfRenderer.close()
            fileDescriptor.close()

            return@withContext bitmap
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    // 2. EXTRACTOR: Rips the text string for the AI
    suspend fun getTextFromPage(context: Context, uri: Uri, pageIndex: Int): String = withContext(Dispatchers.IO) {
        try {
            // PDFBox needs a raw file, so we copy the URI stream to a temp file
            val inputStream = context.contentResolver.openInputStream(uri)
            val tempFile = File(context.cacheDir, "temp_pdf_for_ai.pdf")
            val outputStream = FileOutputStream(tempFile)
            inputStream?.copyTo(outputStream)
            inputStream?.close()
            outputStream.close()

            // Load document
            val document = PDDocument.load(tempFile)
            val stripper = PDFTextStripper()

            // Set the range to ONLY the current page
            // Note: PDFBox is 1-indexed, so we add 1
            stripper.startPage = pageIndex + 1
            stripper.endPage = pageIndex + 1

            val text = stripper.getText(document)
            document.close()

            return@withContext text
        } catch (e: Exception) {
            "Error reading text: ${e.message}"
        }
    }
}