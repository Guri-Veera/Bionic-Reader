package com.example.bionic.core.ocr

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ImageDecoder
import android.graphics.Paint
import android.net.Uri
import android.os.Build
import com.example.bionic.core.bionic.BionicCore
import com.example.bionic.core.model.Article
import com.example.bionic.core.model.BionicBoldStyle
import com.example.bionic.core.model.SourceType
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.Text
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

object OcrExtractor {

    data class OcrWordBox(
        val left: Int,
        val top: Int,
        val right: Int,
        val bottom: Int,
        val charCount: Int
    )

    suspend fun extractFromUri(
        context: Context,
        uri: Uri,
        intensity: Float = 0.45f
    ): Result<Article> = withContext(Dispatchers.IO) {
        runCatching {
            val bitmap = decodeSoftwareBitmap(context, uri)
            val visionText = recognizeBitmapRaw(bitmap)

            val paragraphs = visionText.textBlocks
                .map { block -> block.text.replace("\n", " ").trim() }
                .filter { it.isNotBlank() }

            require(paragraphs.isNotEmpty()) {
                bitmap.recycle()
                "No readable text detected in this image"
            }

            val wordBoxes = extractWordBoxes(visionText)
            val id = UUID.randomUUID().toString()
            val imgDir = File(context.filesDir, "images").apply { mkdirs() }
            val origFile = File(imgDir, "${id}_orig.png")
            val bionicFile = File(imgDir, "${id}_bionic.png")
            val boxesFile = File(imgDir, "${id}_boxes.json")

            FileOutputStream(origFile).use { fos ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, fos)
            }
            saveBoxesJson(boxesFile, wordBoxes)
            renderBionicImage(bitmap, bionicFile, wordBoxes, intensity, BionicBoldStyle.WEIGHT)
            bitmap.recycle()

            Article(
                id = id,
                title = "Scanned Image",
                sourceUrl = uri.toString(),
                sourceType = SourceType.OCR,
                paragraphs = paragraphs,
                localFilePath = bionicFile.absolutePath
            )
        }
    }

    suspend fun loadWordBoxes(bionicImagePath: String): List<OcrWordBox> = withContext(Dispatchers.IO) {
        runCatching {
            val boxesFile = File(bionicImagePath.replace("_bionic.png", "_boxes.json"))
            if (!boxesFile.exists()) return@runCatching emptyList()
            val arr = JSONArray(boxesFile.readText())
            List(arr.length()) { i ->
                val obj = arr.getJSONObject(i)
                OcrWordBox(
                    left = obj.getInt("l"),
                    top = obj.getInt("t"),
                    right = obj.getInt("r"),
                    bottom = obj.getInt("b"),
                    charCount = obj.getInt("n")
                )
            }
        }.getOrDefault(emptyList())
    }

    suspend fun regenerateBionicImage(
        bionicImagePath: String,
        bionicEnabled: Boolean,
        intensity: Float,
        boldStyle: BionicBoldStyle
    ): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val bionicFile = File(bionicImagePath)
            val origFile = File(bionicImagePath.replace("_bionic.png", "_orig.png"))
            if (!origFile.exists()) return@runCatching false

            if (!bionicEnabled) {
                origFile.copyTo(bionicFile, overwrite = true)
                return@runCatching true
            }

            val origBitmap = BitmapFactory.decodeFile(origFile.absolutePath) ?: return@runCatching false
            val boxes = loadWordBoxes(bionicImagePath)
            renderBionicImage(origBitmap, bionicFile, boxes, intensity, boldStyle)
            origBitmap.recycle()
            true
        }.getOrDefault(false)
    }

    private fun decodeSoftwareBitmap(context: Context, uri: Uri): Bitmap {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val source = ImageDecoder.createSource(context.contentResolver, uri)
            ImageDecoder.decodeBitmap(source) { decoder, _, _ ->
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                decoder.isMutableRequired = true
            }
        } else {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream)
            } ?: throw IllegalStateException("Could not decode image")
        }
    }

    private suspend fun recognizeBitmapRaw(bitmap: Bitmap): Text =
        suspendCancellableCoroutine { cont ->
            val image = InputImage.fromBitmap(bitmap, 0)
            val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
            recognizer.process(image)
                .addOnSuccessListener { visionText -> cont.resume(visionText) }
                .addOnFailureListener { e -> cont.resumeWithException(e) }
        }

    private fun extractWordBoxes(visionText: Text): List<OcrWordBox> {
        val boxes = mutableListOf<OcrWordBox>()
        for (block in visionText.textBlocks) {
            for (line in block.lines) {
                for (element in line.elements) {
                    val rect = element.boundingBox ?: continue
                    val len = element.text.length
                    if (len > 0 && rect.width() > 0 && rect.height() > 0) {
                        boxes.add(OcrWordBox(rect.left, rect.top, rect.right, rect.bottom, len))
                    }
                }
            }
        }
        return boxes
    }

    private fun saveBoxesJson(file: File, boxes: List<OcrWordBox>) {
        val arr = JSONArray()
        for (b in boxes) {
            arr.put(
                JSONObject().apply {
                    put("l", b.left)
                    put("t", b.top)
                    put("r", b.right)
                    put("b", b.bottom)
                    put("n", b.charCount)
                }
            )
        }
        file.writeText(arr.toString())
    }

    private fun renderBionicImage(
        origBitmap: Bitmap,
        outFile: File,
        boxes: List<OcrWordBox>,
        intensity: Float,
        boldStyle: BionicBoldStyle
    ) {
        val outBmp = origBitmap.copy(Bitmap.Config.ARGB_8888, true)
        if (boxes.isNotEmpty()) {
            val canvas = Canvas(outBmp)
            val highlightPaint = Paint().apply {
                color = when (boldStyle) {
                    BionicBoldStyle.WEIGHT -> Color.argb(58, 32, 30, 29)
                    BionicBoldStyle.COLOR_TINT -> Color.argb(66, 198, 113, 57)
                    BionicBoldStyle.UNDERLINE -> Color.TRANSPARENT
                }
                style = Paint.Style.FILL
                isAntiAlias = true
            }
            val underlinePaint = Paint().apply {
                color = when (boldStyle) {
                    BionicBoldStyle.WEIGHT -> Color.argb(190, 32, 30, 29)
                    BionicBoldStyle.COLOR_TINT -> Color.argb(215, 198, 113, 57)
                    BionicBoldStyle.UNDERLINE -> Color.argb(235, 32, 30, 29)
                }
                style = Paint.Style.STROKE
                isAntiAlias = true
            }

            for (box in boxes) {
                val boldCount = BionicCore.boldLength(box.charCount, intensity).coerceIn(1, box.charCount)
                val prefixWidth = (box.right - box.left) * (boldCount.toFloat() / box.charCount)
                val left = box.left.toFloat()
                val top = box.top.toFloat()
                val right = left + prefixWidth
                val bottom = box.bottom.toFloat()
                if (highlightPaint.color != Color.TRANSPARENT) {
                    canvas.drawRoundRect(left, top, right, bottom, 4f, 4f, highlightPaint)
                }
                underlinePaint.strokeWidth = ((bottom - top) * 0.14f).coerceIn(2f, 6f)
                canvas.drawLine(left, bottom, right, bottom, underlinePaint)
            }
        }
        FileOutputStream(outFile).use { fos ->
            outBmp.compress(Bitmap.CompressFormat.PNG, 100, fos)
        }
        outBmp.recycle()
    }
}
