package com.rain.browser

import android.app.AlertDialog
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView

/**
 * Shared visual builder for app-owned alert dialogs.
 *
 * Dialog content and button callbacks remain owned by each caller.
 * Only the presentation layer is standardized here.
 */
internal class RainAlertDialogBuilder(
    private val appContext: Context
) : AlertDialog.Builder(appContext, R.style.RainAlertDialogTheme) {

    private val titleView = TextView(appContext).apply {
        gravity = Gravity.CENTER
        textSize = 20f
        setTextColor(Color.rgb(236, 247, 255))
        setTypeface(typeface, Typeface.BOLD)
        setPadding(dp(12), dp(2), dp(12), dp(4))
    }

    init {
        setCustomTitle(createHeader())
    }

    override fun setTitle(title: CharSequence?): AlertDialog.Builder {
        titleView.text = title ?: ""
        titleView.visibility = if (title.isNullOrBlank()) View.GONE else View.VISIBLE
        return this
    }

    override fun setTitle(titleId: Int): AlertDialog.Builder {
        titleView.setText(titleId)
        titleView.visibility = View.VISIBLE
        return this
    }

    override fun create(): AlertDialog {
        val dialog = super.create()
        dialog.setOnShowListener {
            styleActionButton(dialog, AlertDialog.BUTTON_POSITIVE)
            styleActionButton(dialog, AlertDialog.BUTTON_NEGATIVE)
            styleActionButton(dialog, AlertDialog.BUTTON_NEUTRAL)
        }
        return dialog
    }

    override fun show(): AlertDialog {
        val dialog = super.show()
        styleActionButton(dialog, AlertDialog.BUTTON_POSITIVE)
        styleActionButton(dialog, AlertDialog.BUTTON_NEGATIVE)
        styleActionButton(dialog, AlertDialog.BUTTON_NEUTRAL)
        return dialog
    }

    private fun createHeader(): View {
        val header = LinearLayout(appContext).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(16), dp(10), dp(16), dp(6))
        }

        val decorations = TextView(appContext).apply {
            text = "✦  R A I N  •  C Y B E R  ✦"
            textSize = 10f
            letterSpacing = 0.12f
            gravity = Gravity.CENTER
            setTextColor(Color.rgb(255, 89, 214))
        }

        val characterRow = LinearLayout(appContext).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(0, dp(4), 0, dp(4))
        }
        characterRow.addView(ImageView(appContext).apply {
            setImageResource(R.drawable.ic_popup_mascot)
            contentDescription = appContext.getString(R.string.app_name)
            scaleType = ImageView.ScaleType.FIT_CENTER
        }, LinearLayout.LayoutParams(dp(58), dp(58)))
        characterRow.addView(View(appContext), LinearLayout.LayoutParams(dp(20), dp(1)))
        characterRow.addView(ImageView(appContext).apply {
            setImageResource(R.drawable.ic_rain_skull_cat)
            contentDescription = null
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
            scaleType = ImageView.ScaleType.FIT_CENTER
        }, LinearLayout.LayoutParams(dp(58), dp(58)))

        header.addView(decorations, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ))
        header.addView(characterRow)
        header.addView(View(appContext).apply { background = GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT, intArrayOf(Color.rgb(73, 242, 255), Color.rgb(169, 139, 255), Color.rgb(255, 89, 214))) }, LinearLayout.LayoutParams(dp(92), dp(2)).apply { bottomMargin = dp(8) })
        header.addView(titleView, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ))
        return header
    }

    private fun styleActionButton(dialog: AlertDialog, which: Int) {
        dialog.getButton(which)?.apply {
            val isNegative = which == AlertDialog.BUTTON_NEGATIVE
            val fillColors = if (isNegative) intArrayOf(Color.rgb(82, 24, 91), Color.rgb(53, 19, 63)) else intArrayOf(Color.rgb(23, 91, 119), Color.rgb(18, 60, 86))
            val strokeColor = if (isNegative) Color.rgb(255, 89, 214) else Color.rgb(73, 242, 255)
            background = GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT, fillColors).apply { shape = GradientDrawable.RECTANGLE; setStroke(dp(1), strokeColor); cornerRadius = dp(16).toFloat() }
            setTextColor(if (isNegative) Color.rgb(255, 229, 250) else Color.rgb(236, 247, 255))
            textSize = 14f
            typeface = Typeface.create(typeface, Typeface.BOLD)
            isAllCaps = false
            setPadding(dp(16), dp(9), dp(16), dp(9))
            minHeight = dp(48)
            minWidth = dp(104)
        }
    }

    private fun dp(value: Int): Int =
        (value * appContext.resources.displayMetrics.density).toInt().coerceAtLeast(1)
}
