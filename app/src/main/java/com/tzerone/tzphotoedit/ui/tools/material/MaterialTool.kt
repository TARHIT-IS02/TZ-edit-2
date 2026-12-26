package com.tzerone.tzphotoedit.ui.tools.material

import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import com.tzerone.tzphotoedit.R
import com.tzerone.tzphotoedit.engine.MaterialEngine
import com.tzerone.tzphotoedit.engine.RenderCacheManager
import com.tzerone.tzphotoedit.model.CanvasLayer
import com.tzerone.tzphotoedit.model.EmbossConfig
import com.tzerone.tzphotoedit.model.ImageLayer
import com.tzerone.tzphotoedit.model.ShapeLayer
import com.tzerone.tzphotoedit.model.ShiningConfig
import com.tzerone.tzphotoedit.model.TextLayer
import com.tzerone.tzphotoedit.ui.ThemeManager
import com.tzerone.tzphotoedit.ui.tools.ToolPanelHost
import com.tzerone.tzphotoedit.ui.tools.addPixelLabSlider
import com.tzerone.tzphotoedit.ui.tools.buildPopupShell
import com.tzerone.tzphotoedit.ui.tools.cardPillDrawable
import com.tzerone.tzphotoedit.ui.tools.createProBoxyCard
import com.tzerone.tzphotoedit.ui.tools.dp
import com.tzerone.tzphotoedit.ui.tools.isDark
import com.tzerone.tzphotoedit.ui.tools.styleProBoxyCard

/**
 * Shiny / metallic Material tool panel shared by Text, Shape, and Image tabs.
 * Provides:
 * - `+` button to save any custom material image persistently to `filesDir/materials/custom/`
 * - `None` card to remove material finish cleanly
 * - 14 procedural metallic templates (Gold, Rose Gold, Silver, Steel, Iron, Copper, Bronze,
 *   Titanium, Platinum, Emerald, Sapphire, Ruby, Holo, Carbon)
 * - Saved custom material templates (long-press to delete)
 * - Live Shine/Gloss slider and 3D Emboss toggle
 */
internal fun ToolPanelHost.populateMaterialTool(
    body: LinearLayout,
    sel: CanvasLayer?
) {
    val d = isDark()
    val fg = ThemeManager.textPrimary(d)
    val mainHandler = Handler(Looper.getMainLooper())

    var shineStrength = when (sel) {
        is TextLayer -> if (sel.shining.enabled) sel.shining.intensity else 72
        is ShapeLayer -> if (sel.shining.enabled) sel.shining.intensity else 72
        is ImageLayer -> if (sel.shining.enabled) sel.shining.intensity else 72
        else -> 72
    }
    var embossOn = when (sel) {
        is TextLayer -> sel.emboss.enabled
        is ShapeLayer -> sel.emboss.enabled
        is ImageLayer -> sel.emboss.enabled
        else -> true
    }
    var activePresetId: String? = null
    var lastAppliedPath: String? = when (sel) {
        is TextLayer -> sel.textureUri
        is ShapeLayer -> sel.textureUri
        else -> null
    }

    fun applyMaterialToTargets(texPath: String?, tintColor: Int?) {
        lastAppliedPath = texPath
        updateTargetLayersLive { layer ->
            val nextShining = if (texPath != null || tintColor != null) {
                ShiningConfig(
                    enabled = shineStrength > 0,
                    intensity = shineStrength,
                    specularBoost = (shineStrength * 0.78f).toInt().coerceIn(0, 100),
                    opacity = (45 + (shineStrength * 0.55f).toInt()).coerceIn(0, 100)
                )
            } else {
                ShiningConfig(enabled = false)
            }
            val nextEmboss: (EmbossConfig) -> EmbossConfig = { cur ->
                if (texPath != null || tintColor != null) {
                    cur.copy(
                        enabled = embossOn,
                        intensity = (40 + (shineStrength * 0.35f).toInt()).coerceIn(20, 95),
                        ambient = 42,
                        hardness = 58
                    )
                } else {
                    cur.copy(enabled = false)
                }
            }
            when (layer) {
                is TextLayer -> layer.copy(
                    textureUri = texPath,
                    shining = nextShining,
                    emboss = nextEmboss(layer.emboss)
                )
                is ShapeLayer -> layer.copy(
                    textureUri = texPath,
                    shining = nextShining,
                    emboss = nextEmboss(layer.emboss)
                )
                is ImageLayer -> {
                    val nextGrading = if (tintColor != null) {
                        layer.colorGrading.copy(
                            enabled = true,
                            highlightSat = 28,
                            midtoneSat = 18
                        )
                    } else {
                        layer.colorGrading.copy(enabled = false)
                    }
                    layer.copy(
                        shining = nextShining,
                        emboss = nextEmboss(layer.emboss),
                        colorGrading = nextGrading
                    )
                }
                else -> layer
            }
        }
    }

    fun selectAndApplyPreset(preset: MaterialEngine.MaterialPreset) {
        activePresetId = preset.id
        val tint = MaterialEngine.primarySwatchColor(preset)
        RenderCacheManager.ioExecutor.execute {
            val path = try {
                MaterialEngine.getOrCreatePresetFile(context, preset, size = 512)
            } catch (_: Throwable) {
                null
            }
            mainHandler.post {
                if (path != null) {
                    applyMaterialToTargets(path, tint)
                } else {
                    Toast.makeText(context, "Could not apply material", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    buildPopupShell(
        body = body,
        centerVertically = false,
        onReset = {
            activePresetId = null
            applyMaterialToTargets(null, null)
            refreshActiveTool()
        }
    ) { left ->
        val cardScroll = HorizontalScrollView(context).apply {
            isHorizontalScrollBarEnabled = false
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dp(8) }
        }
        val cardRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(2), dp(2), dp(2), dp(2))
        }


        fun styleSwatchCard(card: LinearLayout, active: Boolean) {
            val bgCol = when {
                d && active -> Color.parseColor("#3A3A40")
                d -> Color.parseColor("#262628")
                active -> Color.parseColor("#DCECE9")
                else -> ThemeManager.cardElevatedBg(false)
            }
            val strokeCol = when {
                active && d -> Color.parseColor("#A5F3FC")
                active -> Color.parseColor("#5FA399")
                d -> Color.parseColor("#37363B")
                else -> ThemeManager.borderColor(false)
            }
            card.background = GradientDrawable().apply {
                setColor(bgCol)
                cornerRadius = dp(12).toFloat()
                setStroke(if (active) dp(2) else dp(1), strokeCol)
            }
            (card.getChildAt(1) as? TextView)?.setTextColor(fg)
        }

        val cardViews = LinkedHashMap<String, LinearLayout>()

        fun updateCardSelection() {
            cardViews.forEach { (id, card) ->
                val isSelected = (id == "none" && activePresetId == null && lastAppliedPath == null) ||
                    (id == activePresetId)
                if (id == "none") {
                    styleProBoxyCard(card, active = isSelected)
                } else {
                    styleSwatchCard(card, active = isSelected)
                }
            }
        }

        fun buildMaterialCard(preset: MaterialEngine.MaterialPreset): LinearLayout {
            val card = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                isClickable = true
                isFocusable = true
                setPadding(dp(6), dp(7), dp(6), dp(6))
                layoutParams = LinearLayout.LayoutParams(dp(74), dp(74)).apply {
                    setMargins(dp(3), dp(2), dp(3), dp(2))
                }
            }
            val swatch = ImageView(context).apply {
                layoutParams = LinearLayout.LayoutParams(dp(42), dp(36)).apply {
                    bottomMargin = dp(4)
                }
                scaleType = ImageView.ScaleType.CENTER_CROP
                clipToOutline = true
                background = GradientDrawable().apply {
                    cornerRadius = dp(8).toFloat()
                    setColor(MaterialEngine.primarySwatchColor(preset))
                }
            }
            RenderCacheManager.ioExecutor.execute {
                val thumb = try {
                    if (preset.isCustom && !preset.customFilePath.isNullOrBlank()) {
                        BitmapFactory.decodeFile(preset.customFilePath)
                    } else {
                        MaterialEngine.renderMaterialBitmap(preset, 96)
                    }
                } catch (_: Throwable) {
                    null
                }
                mainHandler.post {
                    if (thumb != null && !thumb.isRecycled) {
                        swatch.setImageBitmap(thumb)
                    }
                }
            }
            val tv = TextView(context).apply {
                text = preset.name
                textSize = 10f
                typeface = Typeface.DEFAULT_BOLD
                gravity = Gravity.CENTER
                isSingleLine = true
                includeFontPadding = false
                setTextColor(fg)
            }
            card.addView(swatch)
            card.addView(tv)
            card.setOnClickListener {
                selectAndApplyPreset(preset)
                updateCardSelection()
            }
            if (preset.isCustom) {
                card.setOnLongClickListener {
                    MaterialEngine.deleteCustomPreset(preset)
                    Toast.makeText(context, "Removed custom material", Toast.LENGTH_SHORT).show()
                    refreshActiveTool()
                    true
                }
            }
            styleSwatchCard(card, active = activePresetId == preset.id)
            return card
        }

        // "+" Add custom material card
        val addCard = createProBoxyCard(
            iconRes = R.drawable.ic_add,
            label = "Add",
            active = false,
            widthDp = 64,
            heightDp = 74
        ) {
            onPickPaletteAnalyzeImage { path ->
                if (path.isBlank()) return@onPickPaletteAnalyzeImage
                RenderCacheManager.ioExecutor.execute {
                    val saved = MaterialEngine.saveCustomMaterialFromFile(context, path)
                    mainHandler.post {
                        if (saved != null) {
                            activePresetId = saved.id
                            applyMaterialToTargets(saved.customFilePath, null)
                            refreshActiveTool()
                        } else {
                            Toast.makeText(context, "Could not add custom material", Toast.LENGTH_SHORT).show()
                        }
                    }
                }
            }
        }
        cardRow.addView(addCard)

        // "None" card
        val noneCard = createProBoxyCard(
            iconRes = R.drawable.ic_close,
            label = "None",
            active = activePresetId == null && lastAppliedPath == null,
            widthDp = 64,
            heightDp = 74
        ) {
            activePresetId = null
            applyMaterialToTargets(null, null)
            updateCardSelection()
        }
        cardViews["none"] = noneCard
        cardRow.addView(noneCard)

        // Saved custom materials first so user sees them right away
        val customPresets = MaterialEngine.loadCustomPresets(context)
        for (preset in customPresets) {
            val c = buildMaterialCard(preset)
            cardViews[preset.id] = c
            cardRow.addView(c)
        }

        // 14 built-in metallic / shiny templates
        for (preset in MaterialEngine.builtInPresets) {
            val c = buildMaterialCard(preset)
            cardViews[preset.id] = c
            cardRow.addView(c)
        }

        cardScroll.addView(cardRow)
        left.addView(cardScroll)

        // Controls below strip: Shine/Gloss slider + 3D Emboss toggle
        addPixelLabSlider(
            parent = left,
            label = "Shine / Gloss",
            min = 0,
            max = 100,
            current = shineStrength,
            formatValue = { "$it%" }
        ) { v ->
            shineStrength = v.coerceIn(0, 100)
            if (lastAppliedPath != null || activePresetId != null) {
                applyMaterialToTargets(lastAppliedPath, null)
            }
        }

        val embossRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(4) }
        }
        val embossPill = TextView(context).apply {
            text = if (embossOn) "3D Emboss: ON" else "3D Emboss: OFF"
            textSize = 11.2f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setPadding(dp(12), dp(7), dp(12), dp(7))
            background = cardPillDrawable(embossOn)
            setTextColor(if (embossOn) Color.WHITE else fg)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            setOnClickListener {
                embossOn = !embossOn
                text = if (embossOn) "3D Emboss: ON" else "3D Emboss: OFF"
                background = cardPillDrawable(embossOn)
                setTextColor(if (embossOn) Color.WHITE else fg)
                if (lastAppliedPath != null || activePresetId != null) {
                    applyMaterialToTargets(lastAppliedPath, null)
                }
            }
        }
        embossRow.addView(embossPill)
        left.addView(embossRow)
    }
}
