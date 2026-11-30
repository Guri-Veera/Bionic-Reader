package com.example.bionic.core.pdf

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import com.example.bionic.core.bionic.BionicCore
import com.example.bionic.core.model.Article
import com.example.bionic.core.model.BionicBoldStyle
import com.example.bionic.core.model.SourceType
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.text.PDFTextStripper
import com.tom_roush.pdfbox.text.TextPosition
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

object PdfExtractor {

    @Volatile
    private var initialized = false

    private fun ensureInit(context: Context) {
        if (!initialized) {
            synchronized(this) {
                if (!initialized) {
                    PDFBoxResourceLoader.init(context.applicationContext)
                    initialized = true
                }
            }
        }
    }

    data class PdfWordBox(
        val x: Float,
        val yTop: Float,
        val charEndOffsets: List<Float>,
        val height: Float
    )

    private data class WordPrefixBox(
        val x: Float,
        val yTop: Float,
        val width: Float,
        val height: Float
    )

    suspend fun extractFromUri(
        context: Context,
        uri: Uri,
        displayName: String? = null,
        intensity: Float = 0.45f
    ): Result<Article> = withContext(Dispatchers.IO) {
        runCatching {
            ensureInit(context)
            val id = UUID.randomUUID().toString()
            val pdfDir = File(context.filesDir, "pdfs").apply { mkdirs() }
            val origFile = File(pdfDir, "${id}_orig.pdf")
            val bionicFile = File(pdfDir, "${id}_bionic.pdf")

            val inputStream = context.contentResolver.openInputStream(uri)
                ?: throw IllegalStateException("Could not open PDF file")

            inputStream.use { input ->
                FileOutputStream(origFile).use { output ->
                    input.copyTo(output)
                }
            }

            val paragraphs: List<String>
            val docTitle: String?
            val pageBoxes = mutableMapOf<Int, List<WordPrefixBox>>()

            PDDocument.load(origFile).use { document ->
                val stripper = PDFTextStripper()
                val rawText = stripper.getText(document).orEmpty()
                paragraphs = rawText
                    .replace("\r\n", "\n")
                    .split(Regex("\\n\\s*\\n"))
                    .map { it.replace(Regex("\\s+"), " ").trim() }
                    .filter { it.isNotBlank() }

                docTitle = document.documentInformation?.title?.takeIf { it.isNotBlank() }

                val totalPages = document.numberOfPages
                for (pageIndex in 1..totalPages) {
                    val boxes = mutableListOf<WordPrefixBox>()
                    val boxStripper = object : PDFTextStripper() {
                        override fun writeString(text: String?, textPositions: MutableList<TextPosition>?) {
                            if (textPositions.isNullOrEmpty()) return
                            // Group textPositions into words
                            var i = 0
                            while (i < textPositions.size) {
                                val ch = textPositions[i].unicode
                                if (ch.isNotEmpty() && ch[0].isLetterOrDigit()) {
                                    var j = i
                                    while (j < textPositions.size) {
                                        val c = textPositions[j].unicode
                                        if (c.isEmpty() || (!c[0].isLetterOrDigit() && c[0] != '\'' && c[0] != '’')) break
                                        j++
                                    }
                                    val wordLen = j - i
                                    val boldCount = BionicCore.boldLength(wordLen, intensity).coerceAtLeast(1)
                                    val prefixPositions = textPositions.subList(i, (i + boldCount).coerceAtMost(j))
                                    if (prefixPositions.isNotEmpty()) {
                                        val first = prefixPositions.first()
                                        val last = prefixPositions.last()
                                        val x = first.xDirAdj
                                        val width = (last.xDirAdj + last.widthDirAdj) - x
                                        val height = prefixPositions.maxOf { it.heightDir }.coerceAtLeast(4f)
                                        val yTop = first.yDirAdj - height
                                        if (width > 0f) {
                                            boxes.add(WordPrefixBox(x, yTop, width, height))
                                        }
                                    }
                                    i = j
                                } else {
                                    i++
                                }
                            }
                        }
                    }
                    boxStripper.startPage = pageIndex
                    boxStripper.endPage = pageIndex
                    boxStripper.getText(document)
                    pageBoxes[pageIndex - 1] = boxes
                }
            }

            require(paragraphs.isNotEmpty()) {
                origFile.delete()
                "This PDF appears to be scanned or has no selectable text. Try OCR capture instead."
            }

            // Render original pages and draw bionic emphasis into internal bionic PDF (keep origFile for live re-bionification)
            generateBionicPdf(origFile, bionicFile, pageBoxes, BionicBoldStyle.WEIGHT)

            val title = displayName?.removeSuffix(".pdf")?.ifBlank { "PDF Document" }
                ?: docTitle
                ?: "PDF Document"

            Article(
                id = id,
                title = title,
                sourceUrl = uri.toString(),
                sourceType = SourceType.PDF,
                paragraphs = paragraphs,
                localFilePath = bionicFile.absolutePath
            )
        }
    }

    suspend fun extractPageWords(context: Context, pdfPath: String): Map<Int, List<PdfWordBox>> =
        withContext(Dispatchers.IO) {
            runCatching {
                ensureInit(context)
                val orig = File(pdfPath.replace("_bionic.pdf", "_orig.pdf"))
                val target = if (orig.exists()) orig else File(pdfPath)
                if (!target.exists()) return@runCatching emptyMap()

                val result = mutableMapOf<Int, List<PdfWordBox>>()
                PDDocument.load(target).use { document ->
                    for (pageIndex in 1..document.numberOfPages) {
                        val boxes = mutableListOf<PdfWordBox>()
                        val boxStripper = object : PDFTextStripper() {
                            override fun writeString(text: String?, textPositions: MutableList<TextPosition>?) {
                                if (textPositions.isNullOrEmpty()) return
                                var i = 0
                                while (i < textPositions.size) {
                                    val ch = textPositions[i].unicode
                                    if (ch.isNotEmpty() && ch[0].isLetterOrDigit()) {
                                        var j = i
                                        while (j < textPositions.size) {
                                            val c = textPositions[j].unicode
                                            if (c.isEmpty() || (!c[0].isLetterOrDigit() && c[0] != '\'' && c[0] != '’')) break
                                            j++
                                        }
                                        val wordPositions = textPositions.subList(i, j)
                                        if (wordPositions.isNotEmpty()) {
                                            val first = wordPositions.first()
                                            val x = first.xDirAdj
                                            val height = wordPositions.maxOf { it.heightDir }.coerceAtLeast(4f)
                                            val yTop = first.yDirAdj - height
                                            val offsets = wordPositions.map { pos ->
                                                ((pos.xDirAdj + pos.widthDirAdj) - x).coerceAtLeast(0f)
                                            }
                                            if (offsets.lastOrNull() ?: 0f > 0f) {
                                                boxes.add(PdfWordBox(x, yTop, offsets, height))
                                            }
                                        }
                                        i = j
                                    } else {
                                        i++
                                    }
                                }
                            }
                        }
                        boxStripper.startPage = pageIndex
                        boxStripper.endPage = pageIndex
                        boxStripper.getText(document)
                        result[pageIndex - 1] = boxes
                    }
                }
                result
            }.getOrDefault(emptyMap())
        }

    suspend fun regenerateBionicPdf(
        context: Context,
        bionicPath: String,
        bionicEnabled: Boolean,
        intensity: Float,
        boldStyle: BionicBoldStyle
    ): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            ensureInit(context)
            val bionicFile = File(bionicPath)
            val origFile = File(bionicPath.replace("_bionic.pdf", "_orig.pdf"))
            if (!origFile.exists()) return@runCatching false

            if (!bionicEnabled) {
                origFile.copyTo(bionicFile, overwrite = true)
                return@runCatching true
            }

            val pageBoxes = mutableMapOf<Int, List<WordPrefixBox>>()
            PDDocument.load(origFile).use { document ->
                for (pageIndex in 1..document.numberOfPages) {
                    val boxes = mutableListOf<WordPrefixBox>()
                    val boxStripper = object : PDFTextStripper() {
                        override fun writeString(text: String?, textPositions: MutableList<TextPosition>?) {
                            if (textPositions.isNullOrEmpty()) return
                            var i = 0
                            while (i < textPositions.size) {
                                val ch = textPositions[i].unicode
                                if (ch.isNotEmpty() && ch[0].isLetterOrDigit()) {
                                    var j = i
                                    while (j < textPositions.size) {
                                        val c = textPositions[j].unicode
                                        if (c.isEmpty() || (!c[0].isLetterOrDigit() && c[0] != '\'' && c[0] != '’')) break
                                        j++
                                    }
                                    val wordLen = j - i
                                    val boldCount = BionicCore.boldLength(wordLen, intensity).coerceAtLeast(1)
                                    val prefixPositions = textPositions.subList(i, (i + boldCount).coerceAtMost(j))
                                    if (prefixPositions.isNotEmpty()) {
                                        val first = prefixPositions.first()
                                        val last = prefixPositions.last()
                                        val x = first.xDirAdj
                                        val width = (last.xDirAdj + last.widthDirAdj) - x
                                        val height = prefixPositions.maxOf { it.heightDir }.coerceAtLeast(4f)
                                        val yTop = first.yDirAdj - height
                                        if (width > 0f) {
                                            boxes.add(WordPrefixBox(x, yTop, width, height))
                                        }
                                    }
                                    i = j
                                } else {
                                    i++
                                }
                            }
                        }
                    }
                    boxStripper.startPage = pageIndex
                    boxStripper.endPage = pageIndex
                    boxStripper.getText(document)
                    pageBoxes[pageIndex - 1] = boxes
                }
            }
            generateBionicPdf(origFile, bionicFile, pageBoxes, boldStyle)
            true
        }.getOrDefault(false)
    }

    private fun generateBionicPdf(
        origFile: File,
        outFile: File,
        pageBoxes: Map<Int, List<WordPrefixBox>>,
        boldStyle: BionicBoldStyle = BionicBoldStyle.WEIGHT
    ) {
        val pfd = ParcelFileDescriptor.open(origFile, ParcelFileDescriptor.MODE_READ_ONLY)
        val renderer = PdfRenderer(pfd)
        val outDoc = PdfDocument()

        val highlightPaint = Paint().apply {
            color = when (boldStyle) {
                BionicBoldStyle.WEIGHT -> Color.argb(52, 32, 30, 29)
                BionicBoldStyle.COLOR_TINT -> Color.argb(62, 198, 113, 57)
                BionicBoldStyle.UNDERLINE -> Color.TRANSPARENT
            }
            style = Paint.Style.FILL
            isAntiAlias = true
        }
        val underlinePaint = Paint().apply {
            color = when (boldStyle) {
                BionicBoldStyle.WEIGHT -> Color.argb(180, 32, 30, 29)
                BionicBoldStyle.COLOR_TINT -> Color.argb(200, 198, 113, 57)
                BionicBoldStyle.UNDERLINE -> Color.argb(230, 32, 30, 29)
            }
            style = Paint.Style.STROKE
            isAntiAlias = true
        }

        try {
            val scale = 2f
            for (i in 0 until renderer.pageCount) {
                renderer.openPage(i).use { page ->
                    val pageWidth = page.width
                    val pageHeight = page.height
                    val bmpWidth = (pageWidth * scale).toInt().coerceAtLeast(1)
                    val bmpHeight = (pageHeight * scale).toInt().coerceAtLeast(1)

                    val bitmap = Bitmap.createBitmap(bmpWidth, bmpHeight, Bitmap.Config.ARGB_8888)
                    val canvas = Canvas(bitmap)
                    canvas.drawColor(Color.WHITE)
                    page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)

                    // Draw bionic prefix anchors at exact PDFBox coordinates
                    val boxes = pageBoxes[i].orEmpty()
                    for (box in boxes) {
                        val left = box.x * scale
                        val top = box.yTop * scale
                        val right = (box.x + box.width) * scale
                        val bottom = (box.yTop + box.height * 1.15f) * scale
                        if (highlightPaint.color != Color.TRANSPARENT) {
                            canvas.drawRoundRect(left, top, right, bottom, 3f, 3f, highlightPaint)
                        }
                        underlinePaint.strokeWidth = (box.height * scale * 0.14f).coerceIn(1.5f, 4.5f)
                        canvas.drawLine(left, bottom, right, bottom, underlinePaint)
                    }

                    val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, i + 1).create()
                    val outPage = outDoc.startPage(pageInfo)
                    outPage.canvas.drawBitmap(
                        bitmap,
                        null,
                        android.graphics.Rect(0, 0, pageWidth, pageHeight),
                        null
                    )
                    outDoc.finishPage(outPage)
                    bitmap.recycle()
                }
            }

            FileOutputStream(outFile).use { fos ->
                outDoc.writeTo(fos)
            }
        } finally {
            outDoc.close()
            renderer.close()
            pfd.close()
        }
    }
}
