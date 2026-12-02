package com.rain.browser

import android.app.Dialog
import android.content.Context
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

/**
 * A dependency-free, scrollable browser menu presented from the bottom edge.
 */
internal class BrowserMenuSheet(
    context: Context,
    private val title: String,
    private val quickActions: List<QuickAction>,
    private val sections: List<Section>,
    private val onAction: (String) -> Unit
) {
    data class QuickAction(
        val id: String,
        val label: String,
        val iconRes: Int,
        val enabled: Boolean = true
    )

    data class MenuItem(
        val id: String,
        val label: String,
        val enabled: Boolean = true
    )

    data class Section(
        val title: String,
        val items: List<MenuItem>
    )

    private val dialog = Dialog(context)
    private val density = context.resources.displayMetrics.density

    fun show() {
        val context = dialog.context
        val root = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(10), dp(20), dp(12))
            background = GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                intArrayOf(0xFF172449.toInt(), 0xFF101A38.toInt(), 0xFF070B20.toInt())
            ).apply {
                setStroke(dp(2), 0xFFFF59D6.toInt())
                cornerRadii = floatArrayOf(
                    dp(22).toFloat(), dp(22).toFloat(),
                    dp(22).toFloat(), dp(22).toFloat(),
                    0f, 0f, 0f, 0f
                )
            }
        }

        val handle = View(context).apply {
            background = GradientDrawable().apply {
                setColor(0xFFFF59D6.toInt())
                cornerRadius = dp(3).toFloat()
            }
        }
        root.addView(handle, LinearLayout.LayoutParams(dp(38), dp(5)).apply {
            gravity = Gravity.CENTER_HORIZONTAL
            bottomMargin = dp(10)
        })

        val decorationRow = TextView(context).apply {
            text = "✦   ◇   ✧   ◇   ✦"
            textSize = 15f
            gravity = Gravity.CENTER
            setTextColor(0xFFFF59D6.toInt())
        }
        root.addView(decorationRow, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            dp(24)
        ))

        val characterRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }
        characterRow.addView(ImageView(context).apply {
            setImageResource(R.drawable.ic_popup_mascot)
            contentDescription = context.getString(R.string.app_name)
            scaleType = ImageView.ScaleType.FIT_CENTER
        }, LinearLayout.LayoutParams(dp(54), dp(50)))
        characterRow.addView(ImageView(context).apply {
            setImageResource(R.drawable.ic_rain_skull_cat)
            contentDescription = null
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
            scaleType = ImageView.ScaleType.FIT_CENTER
        }, LinearLayout.LayoutParams(dp(48), dp(48)))
        root.addView(characterRow, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, dp(52)
        ).apply { bottomMargin = dp(2) })

        val header = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        header.addView(TextView(context).apply {
            text = title
            setTextColor(0xFFECF7FF.toInt())
            textSize = 20f
            setTypeface(typeface, android.graphics.Typeface.BOLD)
            contentDescription = title
            maxLines = 2
            minimumHeight = dp(48)
            setPadding(0, dp(8), dp(8), dp(8))
            gravity = Gravity.CENTER_VERTICAL
        }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        header.addView(TextView(context).apply {
            text = "×"
            textSize = 28f
            gravity = Gravity.CENTER
            setTextColor(0xFFECF7FF.toInt())
            contentDescription = context.getString(R.string.dialog_close)
            minimumWidth = dp(48)
            minimumHeight = dp(48)
            isClickable = true
            isFocusable = true
            setOnClickListener { dialog.dismiss() }
        }, LinearLayout.LayoutParams(dp(48), dp(48)))
        root.addView(header)

        val quickActionsContainer = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
        }
        val availableWidthDp = context.resources.configuration.screenWidthDp - 40
        val fontScale = context.resources.configuration.fontScale
        val actionsPerRow = if (
            quickActions.isNotEmpty() &&
            (availableWidthDp / quickActions.size < 76 || fontScale >= 1.3f)
        ) 2 else maxOf(1, quickActions.size)

        quickActions.chunked(actionsPerRow).forEach { rowActions ->
            val quickRow = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER
            }
            rowActions.forEach { action ->
                val cell = LinearLayout(context).apply {
                    orientation = LinearLayout.VERTICAL
                    gravity = Gravity.CENTER
                    minimumHeight = dp(62)
                    setPadding(dp(6), dp(6), dp(6), dp(6))
                    background = GradientDrawable().apply {
                        setColor(0xFF17213F.toInt())
                        setStroke(dp(1), 0xFF3F6F9C.toInt())
                        cornerRadius = dp(14).toFloat()
                    }
                    isEnabled = action.enabled
                    alpha = if (action.enabled) 1f else 0.38f
                    isClickable = action.enabled
                    isFocusable = action.enabled
                    contentDescription = action.label
                    setOnClickListener {
                        if (action.enabled) {
                            dialog.dismiss()
                            onAction(action.id)
                        }
                    }
                }
                val icon = ImageView(context).apply {
                    setImageResource(action.iconRes)
                    imageTintList = android.content.res.ColorStateList.valueOf(0xFF49F2FF.toInt())
                    importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
                    scaleType = ImageView.ScaleType.CENTER_INSIDE
                }
                cell.addView(icon, LinearLayout.LayoutParams(dp(25), dp(25)))
                cell.addView(TextView(context).apply {
                    text = action.label
                    setTextColor(0xFFECF7FF.toInt())
                    textSize = 12f
                    gravity = Gravity.CENTER
                    maxLines = 2
                    importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
                }, LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                ))
                quickRow.addView(cell, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            }
            quickActionsContainer.addView(quickRow, LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ))
        }
        root.addView(quickActionsContainer, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { bottomMargin = dp(6) })

        val divider = View(context).apply { setBackgroundColor(0xCCFF59D6.toInt()) }
        root.addView(divider, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            dp(1)
        ).apply { bottomMargin = dp(4) })

        val scroll = ScrollView(context).apply {
            isFillViewport = false
            overScrollMode = View.OVER_SCROLL_IF_CONTENT_SCROLLS
        }
        val content = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
        sections.forEach { section ->
            content.addView(TextView(context).apply {
                text = section.title.uppercase()
                setTextColor(0xFF49F2FF.toInt())
                textSize = 11f
                setTypeface(typeface, android.graphics.Typeface.BOLD)
                gravity = Gravity.CENTER_VERTICAL
                letterSpacing = 0.06f
                minimumHeight = dp(34)
                setPadding(dp(2), dp(12), dp(2), dp(5))
            }, LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ))

            section.items.forEach { item ->
                val row = TextView(context).apply {
                    text = item.label
                    textSize = 15f
                    setTextColor(0xFFECF7FF.toInt())
                    gravity = Gravity.CENTER_VERTICAL
                    setPadding(dp(12), dp(10), dp(12), dp(10))
                    minimumHeight = dp(48)
                    maxLines = 3
                    isEnabled = item.enabled
                    alpha = if (item.enabled) 1f else 0.38f
                    contentDescription = item.label
                    isClickable = item.enabled
                    isFocusable = item.enabled
                    setOnClickListener {
                        if (item.enabled) {
                            dialog.dismiss()
                            onAction(item.id)
                        }
                    }
                }
                content.addView(row, LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                ))
            }
        }
        scroll.addView(content)
        root.addView(scroll, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            0,
            1f
        ))

        dialog.setContentView(root)
        dialog.setCanceledOnTouchOutside(true)
        dialog.setOnShowListener {
            dialog.window?.apply {
                setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
                setDimAmount(0.62f)
                addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
                setLayout(
                    WindowManager.LayoutParams.MATCH_PARENT,
                    (context.resources.displayMetrics.heightPixels * 0.84f).toInt()
                )
                setGravity(Gravity.BOTTOM)
            }
        }
        dialog.show()
        dialog.window?.apply {
            setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            setDimAmount(0.62f)
            addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
            setLayout(
                WindowManager.LayoutParams.MATCH_PARENT,
                (context.resources.displayMetrics.heightPixels * 0.84f).toInt()
            )
            setGravity(Gravity.BOTTOM)
        }
    }

    private fun dp(value: Int): Int = (value * density).toInt()
}
