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
        setTextColor(Color.rgb(57, 43, 47))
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
            styleActionButton(dialog, AlertDialog.BUTTON_POSITIVE, Color.rgb(112, 166, 218))
            styleActionButton(dialog, AlertDialog.BUTTON_NEGATIVE, Color.rgb(222, 164, 177))
            styleActionButton(dialog, AlertDialog.BUTTON_NEUTRAL, Color.rgb(112, 166, 218))
        }
        return dialog
    }

    override fun show(): AlertDialog {
        val dialog = super.show()
        styleActionButton(dialog, AlertDialog.BUTTON_POSITIVE, Color.rgb(112, 166, 218))
        styleActionButton(dialog, AlertDialog.BUTTON_NEGATIVE, Color.rgb(222, 164, 177))
        styleActionButton(dialog, AlertDialog.BUTTON_NEUTRAL, Color.rgb(112, 166, 218))
        return dialog
    }

    private fun createHeader(): View {
        val header = LinearLayout(appContext).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(18), dp(12), dp(18), dp(4))
        }

        val decorations = TextView(appContext).apply {
            text = "☁   ♡   ✦   ♡   ☁"
            textSize = 15f
            gravity = Gravity.CENTER
            setTextColor(Color.rgb(205, 151, 170))
        }

        val mascot = ImageView(appContext).apply {
            setImageResource(R.drawable.ic_popup_mascot)
            contentDescription = appContext.getString(R.string.app_name)
            scaleType = ImageView.ScaleType.FIT_CENTER
            layoutParams = LinearLayout.LayoutParams(dp(76), dp(68)).apply {
                topMargin = dp(2)
                bottomMargin = dp(2)
            }
        }

        header.addView(decorations, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ))
        header.addView(mascot)
        header.addView(titleView, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ))
        return header
    }

    private fun styleActionButton(dialog: AlertDialog, which: Int, color: Int) {
        dialog.getButton(which)?.apply {
            val isNegative = which == AlertDialog.BUTTON_NEGATIVE
            val fillColor = if (isNegative) Color.rgb(255, 239, 243) else Color.rgb(225, 240, 252)
            val strokeColor = if (isNegative) Color.rgb(230, 194, 204) else Color.rgb(151, 190, 224)
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                setColor(fillColor)
                setStroke(dp(1), strokeColor)
                cornerRadius = dp(18).toFloat()
            }
            setTextColor(Color.rgb(76, 64, 68))
            textSize = 14f
            typeface = Typeface.create(typeface, Typeface.BOLD)
            isAllCaps = false
            setPadding(dp(16), dp(9), dp(16), dp(9))
            minHeight = dp(46)
            minWidth = dp(104)
        }
    }

    private fun dp(value: Int): Int =
        (value * appContext.resources.displayMetrics.density).toInt().coerceAtLeast(1)
}
