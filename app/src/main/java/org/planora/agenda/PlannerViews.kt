package org.planora.agenda

import android.app.Activity
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

internal object Palette {
    val canvas = Color.rgb(248, 247, 242)
    val paper = Color.WHITE
    val navy = Color.rgb(38, 42, 71)
    val ink = Color.rgb(44, 49, 64)
    val subtle = Color.rgb(107, 110, 125)
    val violet = Color.rgb(69, 74, 139)
    val lilac = Color.rgb(235, 234, 248)
    val orange = Color.rgb(197, 112, 52)
    val rule = Color.rgb(230, 229, 224)
    val red = Color.rgb(170, 61, 64)
}

internal fun Activity.dp(n: Int) = (n * resources.displayMetrics.density + 0.5f).toInt()

internal fun Activity.rounded(color: Int, radius: Int, outline: Int? = null) =
    GradientDrawable().apply {
        setColor(color)
        cornerRadius = dp(radius).toFloat()
        if (outline != null) setStroke(dp(1), outline)
    }

internal fun Activity.label(value: String, size: Float, color: Int = Palette.ink, bold: Boolean = false) =
    TextView(this).apply {
        text = value
        textSize = size
        setTextColor(color)
        if (bold) typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
    }

internal fun Activity.action(text: String, filled: Boolean = true, color: Int = Palette.violet) =
    Button(this).apply {
        this.text = text
        isAllCaps = false
        textSize = 14f
        setTextColor(if (filled) Color.WHITE else color)
        background = rounded(if (filled) color else Palette.lilac, 12)
        minHeight = dp(44)
        minimumHeight = dp(44)
        setPadding(dp(12), dp(6), dp(12), dp(6))
    }

internal fun Activity.page(): LinearLayout {
    val scroll = ScrollView(this).apply {
        isFillViewport = true
        setBackgroundColor(Palette.canvas)
        clipToPadding = false
        setOnApplyWindowInsetsListener { view, insets ->
            @Suppress("DEPRECATION")
            view.setPadding(insets.systemWindowInsetLeft, insets.systemWindowInsetTop,
                insets.systemWindowInsetRight, insets.systemWindowInsetBottom)
            insets
        }
    }
    val column = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(20), dp(22), dp(20), dp(30))
    }
    scroll.addView(column, android.widget.FrameLayout.LayoutParams(-1, -2))
    setContentView(scroll)
    return column
}

internal fun Activity.column() = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }

internal fun Activity.row() = LinearLayout(this).apply {
    orientation = LinearLayout.HORIZONTAL
    gravity = Gravity.CENTER_VERTICAL
}

internal fun Activity.gap(height: Int) = View(this).apply {
    layoutParams = LinearLayout.LayoutParams(1, dp(height))
}

internal fun LinearLayout.fill(view: View) {
    addView(view, LinearLayout.LayoutParams(-1, -2))
}

internal fun LinearLayout.weighted(view: View) {
    addView(view, LinearLayout.LayoutParams(0, -2, 1f))
}
