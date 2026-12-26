package com.coc.th18ai.vision

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import com.coc.th18ai.data.model.ScannedStructure
import com.coc.th18ai.data.model.VillageScanOutput
import com.coc.th18ai.data.model.VillageStructureType
import com.coc.th18ai.domain.FarmingPlannerEngine
import org.tensorflow.lite.Interpreter
import java.io.FileInputStream
import java.nio.MappedByteBuffer
import java.nio.channels.FileChannel
import kotlin.math.hypot
import kotlin.math.min

/**
 * Optional TensorFlow Lite model wrapper.
 * Safely loads `assets/models/th18_defenses.tflite` when provided by the user.
 * Never crashes or fabricates detections when no trained model file is bundled.
 */
class TfliteDefenseDetector(private val context: Context) {
    private var interpreter: Interpreter? = null
    val isModelLoaded: Boolean get() = interpreter != null

    init {
        runCatching {
            val fd = context.assets.openFd("models/th18_defenses.tflite")
            FileInputStream(fd.fileDescriptor).use { fis ->
                val buffer: MappedByteBuffer = fis.channel.map(
                    FileChannel.MapMode.READ_ONLY,
                    fd.startOffset,
                    fd.declaredLength
                )
                interpreter = Interpreter(buffer)
            }
        }
    }

    fun close() {
        runCatching { interpreter?.close() }
        interpreter = null
    }
}

/**
 * On-device Village Screen Analyzer (HSV grid clustering parity with Python backend).
 * All detections carry heuristic confidence scores and `verified = false` until the player
 * manually reviews/corrects them.
 */
object VillageScreenAnalyzer {

    fun analyzeBitmap(bitmap: Bitmap, tfliteAvailable: Boolean = false): VillageScanOutput {
        val gridW = 16
        val gridH = 10
        val scaled = Bitmap.createScaledBitmap(bitmap, gridW * 4, gridH * 4, true)
        val cellW = scaled.width / gridW
        val cellH = scaled.height / gridH
        val hsv = FloatArray(3)

        val structures = mutableListOf<ScannedStructure>()
        var wallCells = 0
        var thBest: Triple<Float, Float, Float>? = null
        val counts = mutableMapOf<VillageStructureType, Int>()

        for (gy in 1 until gridH - 1) {
            for (gx in 0 until gridW) {
                var green = 0
                var gold = 0
                var elixir = 0
                var redDef = 0
                var cyanTh = 0
                var wall = 0
                var total = 0

                for (py in gy * cellH until (gy + 1) * cellH) {
                    for (px in gx * cellW until (gx + 1) * cellW) {
                        Color.colorToHSV(scaled.getPixel(px, py), hsv)
                        val deg = hsv[0]
                        val s = hsv[1]
                        val v = hsv[2]
                        total++
                        when {
                            deg in 72f..145f && s > 0.25f && v > 0.25f -> green++
                            deg in 34f..58f && s > 0.55f && v > 0.58f -> gold++
                            deg in 265f..325f && s > 0.42f && v > 0.42f -> elixir++
                            (deg <= 18f || deg >= 342f) && s > 0.50f && v > 0.40f -> redDef++
                            deg in 185f..232f && s > 0.35f && v > 0.50f -> cyanTh++
                            s < 0.20f && v in 0.26f..0.72f -> wall++
                        }
                    }
                }
                if (total == 0 || green.toFloat() / total > 0.68f) continue
                if (wall.toFloat() / total > 0.38f) wallCells++

                val cx = (gx + 0.5f) / gridW
                val cy = (gy + 0.5f) / gridH
                val distCenter = hypot(cx - 0.5f, cy - 0.5f)

                val thScore = (cyanTh.toFloat() / total) * (1.2f - distCenter)
                if (thScore > 0.16f && distCenter < 0.34f && (thBest == null || thScore > thBest.third)) {
                    thBest = Triple(cx, cy, thScore)
                }

                fun addIfUnderCap(type: VillageStructureType, cap: Int, conf: Float) {
                    val cur = counts[type] ?: 0
                    if (cur < cap) {
                        val next = cur + 1
                        counts[type] = next
                        structures.add(
                            ScannedStructure(
                                id = "${type.apiKey}_$next",
                                type = type,
                                label = "${type.displayName} #$next",
                                x = cx,
                                y = cy,
                                confidence = min(0.78f, conf),
                                verified = false
                            )
                        )
                    }
                }

                when {
                    gold.toFloat() / total > 0.24f -> addIfUnderCap(VillageStructureType.GOLD_STORAGE, 4, 0.38f + gold.toFloat() / total)
                    elixir.toFloat() / total > 0.24f -> addIfUnderCap(VillageStructureType.ELIXIR_STORAGE, 4, 0.38f + elixir.toFloat() / total)
                    redDef.toFloat() / total > 0.20f -> addIfUnderCap(VillageStructureType.DEFENSE, 12, 0.35f + redDef.toFloat() / total)
                    distCenter > 0.24f && (gold + elixir).toFloat() / total > 0.18f -> addIfUnderCap(VillageStructureType.COLLECTOR_MINE, 8, 0.42f)
                    wall.toFloat() / total > 0.44f -> addIfUnderCap(VillageStructureType.WALL, 8, 0.36f)
                }
            }
        }

        val thNode = if (thBest != null) {
            ScannedStructure(
                id = "town_hall_1",
                type = VillageStructureType.TOWN_HALL,
                label = "Town Hall (Estimated)",
                x = thBest.first,
                y = thBest.second,
                confidence = min(0.78f, 0.40f + thBest.third),
                verified = false
            )
        } else {
            ScannedStructure(
                id = "town_hall_1",
                type = VillageStructureType.TOWN_HALL,
                label = "Town Hall (Verify Position)",
                x = 0.50f,
                y = 0.48f,
                confidence = 0.28f,
                verified = false
            )
        }
        structures.add(0, thNode)

        if (scaled != bitmap) scaled.recycle()

        val (gold, elixir, dark) = FarmingPlannerEngine.estimateLoot(structures)
        val avgConf = if (structures.isNotEmpty()) structures.map { it.confidence }.average().toFloat() else 0f
        val entryPoints = FarmingPlannerEngine.computeEntryPoints(structures)
        val wallRatio = wallCells.toFloat() / (gridW * (gridH - 2))

        return VillageScanOutput(
            engineUsed = if (tfliteAvailable) "tflite+kotlin-hsv-heuristic" else "kotlin-hsv-heuristic",
            imageWidth = bitmap.width,
            imageHeight = bitmap.height,
            structures = structures,
            wallCoverageRatio = wallRatio,
            estimatedGold = gold,
            estimatedElixir = elixir,
            estimatedDarkElixir = dark,
            detectionConfidence = avgConf,
            entryPoints = entryPoints,
            isEstimated = true
        )
    }

    /** Generates a clean synthetic TH18 village preview bitmap for instant testing without screenshots. */
    fun createSampleTh18VillageBitmap(width: Int = 640, height: Int = 400): Bitmap {
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.rgb(58, 128, 52))

        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        // Dark outer lawn gradient accents
        p.color = Color.rgb(44, 102, 42)
        c.drawRect(0f, 0f, width.toFloat(), 54f, p)
        c.drawRect(0f, height - 54f, width.toFloat(), height.toFloat(), p)

        // Stone/Meteorite wall rings
        p.style = Paint.Style.STROKE
        p.strokeWidth = 10f
        p.color = Color.rgb(148, 156, 172)
        c.drawRect(RectF(118f, 76f, 522f, 324f), p)
        p.strokeWidth = 6f
        p.color = Color.rgb(112, 122, 138)
        c.drawRect(RectF(212f, 130f, 428f, 270f), p)

        // Town Hall 18 Meteorite Blue Core
        p.style = Paint.Style.FILL
        p.color = Color.rgb(44, 172, 232)
        c.drawRect(RectF(288f, 168f, 352f, 232f), p)
        p.color = Color.rgb(245, 210, 72)
        c.drawCircle(320f, 200f, 12f, p)

        // Gold storages
        p.color = Color.rgb(250, 210, 44)
        c.drawCircle(188f, 148f, 22f, p)
        c.drawCircle(452f, 252f, 22f, p)
        c.drawCircle(178f, 260f, 18f, p)

        // Elixir storages
        p.color = Color.rgb(198, 66, 216)
        c.drawCircle(452f, 148f, 22f, p)
        c.drawCircle(318f, 290f, 19f, p)

        // Defense clusters (Red: AD / Scatter / Revenge / Inferno)
        p.color = Color.rgb(218, 52, 48)
        val defs = listOf(
            245f to 118f, 395f to 118f, 245f to 272f, 395f to 272f,
            320f to 105f, 152f to 204f, 488f to 204f
        )
        defs.forEach { (dx, dy) ->
            c.drawRect(dx - 16f, dy - 16f, dx + 16f, dy + 16f, p)
        }
        return bmp
    }
}
