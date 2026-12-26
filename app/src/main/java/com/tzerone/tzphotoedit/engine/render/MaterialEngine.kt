package com.tzerone.tzphotoedit.engine

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import java.io.File
import java.io.FileOutputStream
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * Procedural metallic & shiny Material library (zero network dependencies, zero crashes).
 * Generates crisp 512x512 lossless PNG textures cached in filesDir/materials/
 * so materials work natively across Text, Shape, and Image layers, undo/redo,
 * project save/reload, and full-res export.
 */
object MaterialEngine {

    data class MaterialPreset(
        val id: String,
        val name: String,
        val colors: IntArray,
        val positions: FloatArray,
        val brushedAlpha: Int = 26,
        val specularColor: Int = Color.WHITE,
        val isCustom: Boolean = false,
        val customFilePath: String? = null
    ) {
        override fun equals(other: Any?): Boolean {
            if (this === other) return true
            if (other !is MaterialPreset) return false
            return id == other.id
        }
        override fun hashCode(): Int = id.hashCode()
    }

    val builtInPresets: List<MaterialPreset> = listOf(
        MaterialPreset(
            id = "mat_gold",
            name = "Gold",
            colors = intArrayOf(
                Color.parseColor("#8A5A0A"),
                Color.parseColor("#D4A024"),
                Color.parseColor("#FFF0A6"),
                Color.parseColor("#C68B17"),
                Color.parseColor("#FBE07D"),
                Color.parseColor("#734804")
            ),
            positions = floatArrayOf(0f, 0.22f, 0.42f, 0.62f, 0.80f, 1f),
            brushedAlpha = 28
        ),
        MaterialPreset(
            id = "mat_rose_gold",
            name = "Rose Gold",
            colors = intArrayOf(
                Color.parseColor("#7D4440"),
                Color.parseColor("#C9837C"),
                Color.parseColor("#FFD9D2"),
                Color.parseColor("#B56A64"),
                Color.parseColor("#F6C2B8"),
                Color.parseColor("#6B3835")
            ),
            positions = floatArrayOf(0f, 0.22f, 0.42f, 0.62f, 0.82f, 1f),
            brushedAlpha = 24
        ),
        MaterialPreset(
            id = "mat_silver",
            name = "Silver",
            colors = intArrayOf(
                Color.parseColor("#666D75"),
                Color.parseColor("#B8C0C8"),
                Color.parseColor("#FFFFFF"),
                Color.parseColor("#8B959F"),
                Color.parseColor("#E8EEF2"),
                Color.parseColor("#545B63")
            ),
            positions = floatArrayOf(0f, 0.20f, 0.40f, 0.60f, 0.80f, 1f),
            brushedAlpha = 22
        ),
        MaterialPreset(
            id = "mat_steel",
            name = "Steel",
            colors = intArrayOf(
                Color.parseColor("#3E464E"),
                Color.parseColor("#8E99A4"),
                Color.parseColor("#DCE3EA"),
                Color.parseColor("#6C7680"),
                Color.parseColor("#B5BEC7"),
                Color.parseColor("#333A42")
            ),
            positions = floatArrayOf(0f, 0.24f, 0.44f, 0.64f, 0.82f, 1f),
            brushedAlpha = 44
        ),
        MaterialPreset(
            id = "mat_iron",
            name = "Iron",
            colors = intArrayOf(
                Color.parseColor("#1B1E23"),
                Color.parseColor("#474D56"),
                Color.parseColor("#7D8590"),
                Color.parseColor("#2E333B"),
                Color.parseColor("#5E6672"),
                Color.parseColor("#14171B")
            ),
            positions = floatArrayOf(0f, 0.22f, 0.42f, 0.62f, 0.82f, 1f),
            brushedAlpha = 48
        ),
        MaterialPreset(
            id = "mat_copper",
            name = "Copper",
            colors = intArrayOf(
                Color.parseColor("#5A2710"),
                Color.parseColor("#B95F31"),
                Color.parseColor("#F5B891"),
                Color.parseColor("#9C4820"),
                Color.parseColor("#E09163"),
                Color.parseColor("#471E0B")
            ),
            positions = floatArrayOf(0f, 0.22f, 0.43f, 0.63f, 0.82f, 1f),
            brushedAlpha = 32
        ),
        MaterialPreset(
            id = "mat_bronze",
            name = "Bronze",
            colors = intArrayOf(
                Color.parseColor("#4A3418"),
                Color.parseColor("#9E743C"),
                Color.parseColor("#E3C28D"),
                Color.parseColor("#7E5827"),
                Color.parseColor("#C7A064"),
                Color.parseColor("#3A2710")
            ),
            positions = floatArrayOf(0f, 0.24f, 0.44f, 0.64f, 0.82f, 1f),
            brushedAlpha = 36
        ),
        MaterialPreset(
            id = "mat_titanium",
            name = "Titanium",
            colors = intArrayOf(
                Color.parseColor("#474C54"),
                Color.parseColor("#8A909A"),
                Color.parseColor("#D6DCE5"),
                Color.parseColor("#656C78"),
                Color.parseColor("#AEB6C2"),
                Color.parseColor("#3A3F47")
            ),
            positions = floatArrayOf(0f, 0.22f, 0.42f, 0.62f, 0.82f, 1f),
            brushedAlpha = 34
        ),
        MaterialPreset(
            id = "mat_platinum",
            name = "Platinum",
            colors = intArrayOf(
                Color.parseColor("#7E8691"),
                Color.parseColor("#C5CCD4"),
                Color.parseColor("#F8FAFC"),
                Color.parseColor("#9DA5B0"),
                Color.parseColor("#E6ECF2"),
                Color.parseColor("#6B737E")
            ),
            positions = floatArrayOf(0f, 0.20f, 0.40f, 0.62f, 0.82f, 1f),
            brushedAlpha = 18
        ),
        MaterialPreset(
            id = "mat_emerald",
            name = "Emerald",
            colors = intArrayOf(
                Color.parseColor("#043B28"),
                Color.parseColor("#0D8A5E"),
                Color.parseColor("#7AF5C4"),
                Color.parseColor("#066141"),
                Color.parseColor("#36C990"),
                Color.parseColor("#022A1C")
            ),
            positions = floatArrayOf(0f, 0.22f, 0.42f, 0.62f, 0.82f, 1f),
            brushedAlpha = 20
        ),
        MaterialPreset(
            id = "mat_sapphire",
            name = "Sapphire",
            colors = intArrayOf(
                Color.parseColor("#0A1F4D"),
                Color.parseColor("#1D56B8"),
                Color.parseColor("#92C5FF"),
                Color.parseColor("#123C8A"),
                Color.parseColor("#4D90F5"),
                Color.parseColor("#061536")
            ),
            positions = floatArrayOf(0f, 0.22f, 0.42f, 0.62f, 0.82f, 1f),
            brushedAlpha = 20
        ),
        MaterialPreset(
            id = "mat_ruby",
            name = "Ruby",
            colors = intArrayOf(
                Color.parseColor("#4B0718"),
                Color.parseColor("#B8143E"),
                Color.parseColor("#FF8AA8"),
                Color.parseColor("#8A0B2B"),
                Color.parseColor("#EA4871"),
                Color.parseColor("#33030F")
            ),
            positions = floatArrayOf(0f, 0.22f, 0.42f, 0.62f, 0.82f, 1f),
            brushedAlpha = 20
        ),
        MaterialPreset(
            id = "mat_holographic",
            name = "Holo",
            colors = intArrayOf(
                Color.parseColor("#A5B4FC"),
                Color.parseColor("#F9A8D4"),
                Color.parseColor("#FDE68A"),
                Color.parseColor("#6EE7B7"),
                Color.parseColor("#67E8F9"),
                Color.parseColor("#C4B5FD")
            ),
            positions = floatArrayOf(0f, 0.20f, 0.40f, 0.60f, 0.80f, 1f),
            brushedAlpha = 14
        ),
        MaterialPreset(
            id = "mat_carbon",
            name = "Carbon",
            colors = intArrayOf(
                Color.parseColor("#121417"),
                Color.parseColor("#2A2F36"),
                Color.parseColor("#4B535E"),
                Color.parseColor("#1A1E23"),
                Color.parseColor("#383E47"),
                Color.parseColor("#0E1012")
            ),
            positions = floatArrayOf(0f, 0.22f, 0.44f, 0.64f, 0.84f, 1f),
            brushedAlpha = 40
        )
    )

    private fun materialsDir(context: Context): File = File(context.filesDir, "materials").apply { mkdirs() }
    private fun customDir(context: Context): File = File(materialsDir(context), "custom").apply { mkdirs() }

    fun getOrCreatePresetFile(context: Context, preset: MaterialPreset, size: Int = 512): String {
        if (preset.isCustom && !preset.customFilePath.isNullOrBlank()) {
            val f = File(preset.customFilePath)
            if (f.exists()) return f.absolutePath
        }
        val outFile = File(materialsDir(context), "${preset.id}.png")
        if (outFile.exists() && outFile.length() > 1024L) {
            return outFile.absolutePath
        }
        val bmp = renderMaterialBitmap(preset, size)
        try {
            FileOutputStream(outFile).use { fos ->
                bmp.compress(Bitmap.CompressFormat.PNG, 100, fos)
            }
        } finally {
            if (!bmp.isRecycled) bmp.recycle()
        }
        return outFile.absolutePath
    }

    fun loadCustomPresets(context: Context): List<MaterialPreset> {
        val dir = customDir(context)
        val files = dir.listFiles { f -> f.isFile && f.extension.equals("png", ignoreCase = true) }
            ?.sortedByDescending { it.lastModified() }
            ?: return emptyList()
        return files.mapIndexed { idx, f ->
            MaterialPreset(
                id = "custom_${f.nameWithoutExtension}",
                name = "Custom ${idx + 1}",
                colors = intArrayOf(Color.DKGRAY, Color.LTGRAY),
                positions = floatArrayOf(0f, 1f),
                isCustom = true,
                customFilePath = f.absolutePath
            )
        }
    }

    fun saveCustomMaterialFromFile(context: Context, sourcePath: String): MaterialPreset? {
        return try {
            val src = BitmapFactory.decodeFile(sourcePath) ?: return null
            val outSize = 512
            val bmp = Bitmap.createBitmap(outSize, outSize, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)
            val scaled = Bitmap.createScaledBitmap(src, outSize, outSize, true)
            canvas.drawBitmap(scaled, 0f, 0f, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
            if (scaled !== src && !scaled.isRecycled) scaled.recycle()
            if (!src.isRecycled) src.recycle()

            // Subtle specular sheen overlay so custom image feels like a glossy material
            val sheen = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    0f, 0f, outSize.toFloat(), outSize.toFloat(),
                    intArrayOf(
                        Color.argb(60, 255, 255, 255),
                        Color.argb(0, 255, 255, 255),
                        Color.argb(85, 255, 255, 255),
                        Color.argb(0, 255, 255, 255)
                    ),
                    floatArrayOf(0f, 0.35f, 0.55f, 1f),
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(0f, 0f, outSize.toFloat(), outSize.toFloat(), sheen)

            val stamp = System.currentTimeMillis()
            val outFile = File(customDir(context), "mat_$stamp.png")
            FileOutputStream(outFile).use { fos ->
                bmp.compress(Bitmap.CompressFormat.PNG, 100, fos)
            }
            if (!bmp.isRecycled) bmp.recycle()
            MaterialPreset(
                id = "custom_mat_$stamp",
                name = "Custom",
                colors = intArrayOf(Color.DKGRAY, Color.LTGRAY),
                positions = floatArrayOf(0f, 1f),
                isCustom = true,
                customFilePath = outFile.absolutePath
            )
        } catch (_: Throwable) {
            null
        }
    }

    fun deleteCustomPreset(preset: MaterialPreset): Boolean {
        val path = preset.customFilePath ?: return false
        return try {
            File(path).delete()
        } catch (_: Throwable) {
            false
        }
    }

    fun renderMaterialBitmap(preset: MaterialPreset, size: Int, angleDeg: Float = 38f): Bitmap {
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val s = size.toFloat()

        // 1. Multi-stop diagonal metallic reflection gradient
        val rad = Math.toRadians(angleDeg.toDouble())
        val dx = (cos(rad) * s * 0.72f).toFloat()
        val dy = (sin(rad) * s * 0.72f).toFloat()
        val cx = s * 0.5f
        val cy = s * 0.5f
        val basePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                cx - dx, cy - dy, cx + dx, cy + dy,
                preset.colors, preset.positions,
                Shader.TileMode.MIRROR
            )
        }
        canvas.drawRect(0f, 0f, s, s, basePaint)

        // 2. Soft glossy radial highlight for depth & chrome pop
        val specPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                s * 0.28f, s * 0.22f, s * 0.65f,
                intArrayOf(
                    Color.argb(115, Color.red(preset.specularColor), Color.green(preset.specularColor), Color.blue(preset.specularColor)),
                    Color.argb(0, 255, 255, 255)
                ),
                floatArrayOf(0f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, s, s, specPaint)

        // 3. Brushed metal grain / carbon weave micro-texture
        if (preset.id == "mat_carbon") {
            val weavePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(58, 255, 255, 255)
            }
            val step = (size / 24).coerceAtLeast(8)
            var row = 0
            var y = 0
            while (y < size) {
                var x = if (row % 2 == 0) 0 else step / 2
                while (x < size) {
                    canvas.drawRect(
                        x.toFloat(),
                        y.toFloat(),
                        (x + step * 0.48f),
                        (y + step * 0.48f),
                        weavePaint
                    )
                    x += step
                }
                row++
                y += step / 2
            }
        } else if (preset.brushedAlpha > 0) {
            val rnd = Random(preset.id.hashCode())
            val linePaint = Paint().apply { strokeWidth = 1.2f }
            val lines = size / 2
            for (i in 0 until lines) {
                val yPos = rnd.nextFloat() * s
                val bright = rnd.nextBoolean()
                val alpha = rnd.nextInt(preset.brushedAlpha / 2, preset.brushedAlpha + 1)
                linePaint.color = if (bright) Color.argb(alpha, 255, 255, 255) else Color.argb(alpha, 0, 0, 0)
                canvas.drawLine(0f, yPos, s, yPos + (rnd.nextFloat() - 0.5f) * 3f, linePaint)
            }
        }

        // 4. Secondary crisp diagonal specular streak
        val streakPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, s * 0.1f, s, s * 0.9f,
                intArrayOf(
                    Color.argb(0, 255, 255, 255),
                    Color.argb(65, 255, 255, 255),
                    Color.argb(0, 255, 255, 255)
                ),
                floatArrayOf(0.42f, 0.50f, 0.58f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, s, s, streakPaint)
        return bmp
    }

    fun primarySwatchColor(preset: MaterialPreset): Int {
        return preset.colors.getOrNull(preset.colors.size / 2) ?: preset.colors.firstOrNull() ?: Color.GRAY
    }
}
