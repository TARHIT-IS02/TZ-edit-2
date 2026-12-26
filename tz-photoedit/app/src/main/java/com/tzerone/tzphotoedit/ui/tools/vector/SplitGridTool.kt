package com.tzerone.tzphotoedit.ui.tools.vector

import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import com.tzerone.tzphotoedit.engine.SplitGridEngine
import com.tzerone.tzphotoedit.model.CanvasLayer
import com.tzerone.tzphotoedit.model.ProjectState
import com.tzerone.tzphotoedit.model.ShapeLayer
import com.tzerone.tzphotoedit.ui.ThemeManager
import com.tzerone.tzphotoedit.ui.tools.ToolPanelHost
import com.tzerone.tzphotoedit.ui.tools.addPixelLabSlider
import com.tzerone.tzphotoedit.ui.tools.buildPopupShell
import com.tzerone.tzphotoedit.ui.tools.cardPillDrawable
import com.tzerone.tzphotoedit.ui.tools.dp
import com.tzerone.tzphotoedit.ui.tools.isDark
import com.tzerone.tzphotoedit.ui.tools.tealColor

/**
 * Adobe Illustrator "Object -> Path -> Split Into Grid..." panel.
 * Live preview + Rows/Columns/Gutter/Add Guides/Fill/Stroke controls.
 * Selecting "Apply Split" generates editable grid ShapeLayers and auto-selects them
 * so the user can proceed directly into Shape Builder or Corner Radius editing.
 */
internal fun ToolPanelHost.populateSplitGridTool(
    body: LinearLayout,
    sel: CanvasLayer?,
    @Suppress("UNUSED_PARAMETER") proj: ProjectState
) {
    val d = isDark()
    val fg = ThemeManager.textPrimary(d)
    val sub = ThemeManager.textSecondary(d)
    val sourceShape = sel as? ShapeLayer

    var options = SplitGridEngine.SplitOptions()
    var previewBmp: Bitmap? = null

    fun recyclePreview() {
        val old = previewBmp
        previewBmp = null
        if (old != null && !old.isRecycled) runCatching { old.recycle() }
    }

    buildPopupShell(
        body = body,
        centerVertically = false,
        onReset = {
            options = SplitGridEngine.SplitOptions()
            refreshActiveTool()
        }
    ) { left ->
        var previewIv: ImageView? = null
        var statsTv: TextView? = null
        var guidesPill: TextView? = null
        var fillPill: TextView? = null
        var strokePill: TextView? = null

        fun refreshPreview() {
            val bmp = runCatching {
                SplitGridEngine.renderPreviewBitmap(420, 180, options, d)
            }.getOrNull()
            if (bmp != null) {
                previewIv?.setImageBitmap(bmp)
                recyclePreview()
                previewBmp = bmp
            }
            statsTv?.text = "${options.rows} × ${options.cols} grid (${options.rows * options.cols} cells) · Gutter ${options.gutterX.toInt()}px"
        }

        fun syncToggle(tv: TextView?, label: String, active: Boolean) {
            tv ?: return
            tv.text = label
            tv.background = cardPillDrawable(active)
            tv.setTextColor(if (active) Color.WHITE else fg)
        }

        // Top action row
        val actionRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dp(8) }
        }

        val applyBtn = TextView(context).apply {
            text = "Apply Split"
            textSize = 12f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            setPadding(dp(12), dp(9), dp(12), dp(9))
            background = GradientDrawable().apply {
                setColor(tealColor())
                cornerRadius = dp(10).toFloat()
            }
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginEnd = dp(5)
            }
            setOnClickListener {
                val curProj = getProject()
                pushHistory(curProj)
                val (updated, cellIds) = SplitGridEngine.applySplit(curProj, sourceShape, options)
                updateProjectLive(updated)
                onSelectLayerIds(cellIds)
                commitCurrentTool()
            }
        }

        val splitAndBuildBtn = TextView(context).apply {
            text = "Split & Shape Builder"
            textSize = 11.2f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setTextColor(fg)
            setPadding(dp(10), dp(9), dp(10), dp(9))
            background = GradientDrawable().apply {
                setColor(if (d) Color.parseColor("#2A2A2E") else Color.parseColor("#EDF1F0"))
                cornerRadius = dp(10).toFloat()
                setStroke(dp(1), ThemeManager.borderColor(d))
            }
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.1f).apply {
                marginStart = dp(5)
            }
            setOnClickListener {
                val curProj = getProject()
                pushHistory(curProj)
                val (updated, cellIds) = SplitGridEngine.applySplit(curProj, sourceShape, options)
                updateProjectLive(updated)
                onSelectLayerIds(cellIds)
                openTool("shape_builder", "Shape Builder", snapshotOverride = curProj)
            }
        }
        actionRow.addView(applyBtn)
        actionRow.addView(splitAndBuildBtn)
        left.addView(actionRow)

        // Live preview box
        val previewBox = FrameLayout(context).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(108)
            ).apply { bottomMargin = dp(4) }
            background = GradientDrawable().apply {
                setColor(if (d) Color.parseColor("#1B1B1E") else Color.parseColor("#F3F6F5"))
                cornerRadius = dp(12).toFloat()
                setStroke(dp(1), ThemeManager.borderColor(d))
            }
        }
        previewIv = ImageView(context).apply {
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
            scaleType = ImageView.ScaleType.FIT_CENTER
            setPadding(dp(6), dp(6), dp(6), dp(6))
        }
        previewBox.addView(previewIv)
        left.addView(previewBox)

        statsTv = TextView(context).apply {
            textSize = 10.5f
            setTextColor(sub)
            gravity = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dp(6) }
        }
        left.addView(statsTv)

        // Sliders
        addPixelLabSlider(
            parent = left,
            label = "Rows",
            min = 1,
            max = 12,
            current = options.rows,
            formatValue = { "$it" }
        ) { v ->
            options = options.copy(rows = v.coerceIn(1, 12))
            refreshPreview()
        }

        addPixelLabSlider(
            parent = left,
            label = "Columns",
            min = 1,
            max = 12,
            current = options.cols,
            formatValue = { "$it" }
        ) { v ->
            options = options.copy(cols = v.coerceIn(1, 12))
            refreshPreview()
        }

        addPixelLabSlider(
            parent = left,
            label = "Gutter",
            min = 0,
            max = 60,
            current = options.gutterX.toInt(),
            formatValue = { "${it}px" }
        ) { v ->
            val g = v.toFloat().coerceIn(0f, 60f)
            options = options.copy(gutterX = g, gutterY = g)
            refreshPreview()
        }

        // Toggle pills row
        val toggleRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(4) }
        }
        guidesPill = TextView(context).apply {
            textSize = 10.8f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setPadding(dp(8), dp(7), dp(8), dp(7))
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginEnd = dp(4) }
            setOnClickListener {
                options = options.copy(addGuides = !options.addGuides)
                syncToggle(guidesPill, "Add Guides", options.addGuides)
                refreshPreview()
            }
        }
        fillPill = TextView(context).apply {
            textSize = 10.8f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setPadding(dp(8), dp(7), dp(8), dp(7))
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginStart = dp(2); marginEnd = dp(2)
            }
            setOnClickListener {
                options = options.copy(fillEnabled = !options.fillEnabled)
                syncToggle(fillPill, "Fill", options.fillEnabled)
                refreshPreview()
            }
        }
        strokePill = TextView(context).apply {
            textSize = 10.8f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setPadding(dp(8), dp(7), dp(8), dp(7))
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginStart = dp(4) }
            setOnClickListener {
                options = options.copy(strokeEnabled = !options.strokeEnabled)
                syncToggle(strokePill, "Stroke", options.strokeEnabled)
                refreshPreview()
            }
        }
        toggleRow.addView(guidesPill)
        toggleRow.addView(fillPill)
        toggleRow.addView(strokePill)
        left.addView(toggleRow)

        syncToggle(guidesPill, "Add Guides", options.addGuides)
        syncToggle(fillPill, "Fill", options.fillEnabled)
        syncToggle(strokePill, "Stroke", options.strokeEnabled)
        refreshPreview()
    }
}
