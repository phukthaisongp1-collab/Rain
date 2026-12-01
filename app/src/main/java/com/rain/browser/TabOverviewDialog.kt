package com.rain.browser

import android.app.AlertDialog
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.GridLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.rain.browser.browser.BrowserTab
import kotlin.math.abs
import kotlin.math.min

class TabOverviewDialog(
    private val context: Context,
    private val tabsProvider: () -> List<BrowserTab>,
    private val activeTabIdProvider: () -> Long?,
    private val onSelectTab: (BrowserTab) -> Unit,
    private val onCloseTab: (BrowserTab) -> Unit,
    private val onNewTab: () -> Unit
) {
    fun show() {
        val root = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(14), dp(14), dp(14), dp(10))
            setBackgroundResource(R.drawable.rain_cyberpunk_background)
        }
        val header = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val countLabel = TextView(context).apply {
            textSize = 20f
            letterSpacing = 0.02f
            setTextColor(Color.rgb(73, 242, 255))
            setTypeface(typeface, Typeface.BOLD)
            layoutParams = LinearLayout.LayoutParams(0, dp(48), 1f)
        }
        val newTabButton = TextView(context).apply {
            text = "+"
            textSize = 30f
            gravity = Gravity.CENTER
            setTextColor(Color.rgb(236, 247, 255))
            contentDescription = context.getString(R.string.action_new_tab)
            background = neonButton()
            layoutParams = LinearLayout.LayoutParams(dp(48), dp(48))
        }
        header.addView(ImageView(context).apply {
            setImageResource(R.drawable.ic_popup_mascot)
            contentDescription = context.getString(R.string.app_name)
            scaleType = ImageView.ScaleType.FIT_CENTER
        }, LinearLayout.LayoutParams(dp(48), dp(48)).apply { marginEnd = dp(8) })
        header.addView(countLabel)
        header.addView(newTabButton)
        root.addView(header)

        val scroll = ScrollView(context).apply {
            isFillViewport = true
            clipToPadding = false
            setPadding(dp(2), dp(10), dp(2), dp(10))
        }
        val grid = GridLayout(context).apply {
            columnCount = 2
            useDefaultMargins = false
            alignmentMode = GridLayout.ALIGN_BOUNDS
        }
        scroll.addView(grid, FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ))
        root.addView(scroll, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            0,
            1f
        ))

        val footer = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(4), dp(4), dp(4), dp(2))
            background = GradientDrawable().apply {
                setColor(0xCC0B102B.toInt())
                setStroke(dp(1), 0x8849F2FF.toInt())
                cornerRadius = dp(12).toFloat()
            }
        }
        footer.addView(ImageView(context).apply {
            setImageResource(R.drawable.ic_popup_mascot)
            scaleType = ImageView.ScaleType.FIT_CENTER
            contentDescription = context.getString(R.string.app_name)
        }, LinearLayout.LayoutParams(dp(44), dp(44)))
        footer.addView(ImageView(context).apply {
            setImageResource(R.drawable.ic_rain_heart)
            scaleType = ImageView.ScaleType.FIT_CENTER
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
        }, LinearLayout.LayoutParams(dp(30), dp(30)))
        footer.addView(View(context), LinearLayout.LayoutParams(0, dp(1), 1f))
        footer.addView(ImageView(context).apply {
            setImageResource(R.drawable.ic_rain_skull_cat)
            scaleType = ImageView.ScaleType.FIT_CENTER
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
        }, LinearLayout.LayoutParams(dp(44), dp(44)))
        root.addView(footer, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            dp(52)
        ).apply { topMargin = dp(4) })

        val dialog = RainAlertDialogBuilder(context)
            .setTitle(R.string.menu_section_tabs)
            .setView(root)
            .setNegativeButton(R.string.dialog_close, null)
            .create()

        lateinit var refreshCards: () -> Unit
        refreshCards = {
            val tabs = tabsProvider()
            countLabel.text = context.getString(R.string.tabs_count, tabs.size)
            grid.removeAllViews()
            grid.rowCount = (tabs.size + 1) / 2
            tabs.forEachIndexed { index, tab ->
                val card = createCard(tab, tab.id == activeTabIdProvider())
                val params = GridLayout.LayoutParams(
                    GridLayout.spec(index / 2),
                    GridLayout.spec(index % 2, 1f)
                ).apply {
                    width = 0
                    height = ViewGroup.LayoutParams.WRAP_CONTENT
                    setMargins(dp(5), dp(5), dp(5), dp(5))
                }
                grid.addView(card, params)
                card.setOnClickListener {
                    onSelectTab(tab)
                    dialog.dismiss()
                }
                var downX = 0f
                var downY = 0f
                card.setOnTouchListener { view, event ->
                    when (event.actionMasked) {
                        MotionEvent.ACTION_DOWN -> {
                            downX = event.rawX
                            downY = event.rawY
                            true
                        }
                        MotionEvent.ACTION_UP -> {
                            val deltaX = event.rawX - downX
                            val deltaY = event.rawY - downY
                            if (abs(deltaX) > dp(64) && abs(deltaX) > abs(deltaY)) {
                                onCloseTab(tab)
                                refreshCards()
                            } else {
                                view.performClick()
                            }
                            true
                        }
                        MotionEvent.ACTION_CANCEL -> true
                        else -> true
                    }
                }
                card.findViewWithTag<View>("tab_close")?.setOnClickListener {
                    onCloseTab(tab)
                    refreshCards()
                }
            }
        }

        newTabButton.setOnClickListener {
            dialog.dismiss()
            onNewTab()
        }
        dialog.setOnShowListener {
            dialog.window?.setLayout(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            refreshCards()
        }
        dialog.setOnDismissListener { grid.removeAllViews() }
        dialog.show()
        dialog.window?.setLayout(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT
        )
    }

    private fun createCard(tab: BrowserTab, isActive: Boolean): View {
        val card = FrameLayout(context).apply {
            background = GradientDrawable().apply {
                setColor(Color.rgb(14, 22, 48))
                cornerRadius = dp(18).toFloat()
                setStroke(dp(if (isActive) 2 else 1), if (isActive) Color.rgb(73, 242, 255) else Color.rgb(255, 89, 214))
            }
            isClickable = true
            isFocusable = true
            contentDescription = tab.title.ifBlank { tab.url }
        }
        val content = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
        }
        val preview = ImageView(context).apply {
            scaleType = ImageView.ScaleType.CENTER_CROP
            setBackgroundColor(Color.rgb(24, 36, 73))
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                dp(116)
            )
            createThumbnail(tab)?.let { setImageBitmap(it) }
        }
        val title = TextView(context).apply {
            text = tab.title.ifBlank { tab.url.ifBlank { "New Tab" } }
            textSize = 14f
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(Color.rgb(236, 247, 255))
            maxLines = 2
            ellipsize = android.text.TextUtils.TruncateAt.END
            setPadding(dp(9), dp(8), dp(9), dp(2))
        }
        val url = TextView(context).apply {
            text = tab.url
            textSize = 10.5f
            setTextColor(Color.rgb(167, 184, 216))
            maxLines = 1
            ellipsize = android.text.TextUtils.TruncateAt.END
            setPadding(dp(9), 0, dp(9), dp(9))
        }
        content.addView(preview)
        content.addView(title)
        content.addView(url)
        card.addView(content, FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ))
        val close = TextView(context).apply {
            tag = "tab_close"
            text = "×"
            textSize = 21f
            gravity = Gravity.CENTER
            setTextColor(Color.rgb(255, 89, 214))
            background = rounded(Color.rgb(17, 26, 56), dp(18)).apply { setStroke(dp(1), Color.rgb(255, 89, 214)) }
            elevation = dp(3).toFloat()
            contentDescription = context.getString(R.string.dialog_close)
            layoutParams = FrameLayout.LayoutParams(dp(48), dp(48), Gravity.END or Gravity.TOP).apply {
                setMargins(0, dp(5), dp(5), 0)
            }
        }
        card.addView(close)
        return card
    }

    private fun createThumbnail(tab: BrowserTab): Bitmap? = runCatching {
        val source = tab.webView
        val sourceWidth = source.width.takeIf { it > 0 } ?: return@runCatching null
        val sourceHeight = source.height.takeIf { it > 0 } ?: return@runCatching null
        val bitmapWidth = dp(320)
        val bitmapHeight = dp(180)
        val bitmap = Bitmap.createBitmap(bitmapWidth, bitmapHeight, Bitmap.Config.RGB_565)
        val canvas = Canvas(bitmap)
        canvas.drawColor(Color.rgb(7, 11, 32))
        val scale = min(bitmapWidth.toFloat() / sourceWidth, bitmapHeight.toFloat() / sourceHeight)
        val offsetX = (bitmapWidth - sourceWidth * scale) / 2f
        val offsetY = (bitmapHeight - sourceHeight * scale) / 2f
        canvas.save()
        canvas.translate(offsetX, offsetY)
        canvas.scale(scale, scale)
        source.draw(canvas)
        canvas.restore()
        bitmap
    }.getOrNull()

    private fun neonButton() = GradientDrawable().apply {
        shape = GradientDrawable.RECTANGLE
        setColor(Color.rgb(20, 58, 82))
        setStroke(dp(1), Color.rgb(73, 242, 255))
        cornerRadius = dp(16).toFloat()
    }

    private fun rounded(color: Int, radius: Int) = GradientDrawable().apply {
        shape = GradientDrawable.RECTANGLE
        setColor(color)
        cornerRadius = radius.toFloat()
    }

    private fun dp(value: Int): Int =
        (value * context.resources.displayMetrics.density).toInt().coerceAtLeast(1)
}