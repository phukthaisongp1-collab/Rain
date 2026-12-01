package com.rain.browser.library

import android.app.Activity
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import com.rain.browser.R
import com.rain.browser.data.SavedPageRepository
import com.rain.browser.data.SqliteStorage

/**
 * A minimal, isolated WebView used only for viewing app-owned MHTML archives.
 * It intentionally has no native bridge, JavaScript, site permissions, or file access.
 */
class SavedPageViewerActivity : Activity() {
    private var viewer: WebView? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val id = intent.getStringExtra(EXTRA_SAVED_PAGE_ID)
        if (id.isNullOrBlank()) {
            finish()
            return
        }

        val repository = SavedPageRepository(this, SqliteStorage(this))
        val page = repository.get(id)
        val archiveUri = repository.contentUri(id)
        if (page == null || archiveUri == null) {
            Toast.makeText(this, R.string.saved_page_missing, Toast.LENGTH_LONG).show()
            finish()
            return
        }

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundResource(R.drawable.rain_cyberpunk_background)
        }
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = android.view.Gravity.CENTER_VERTICAL
            setBackgroundResource(R.drawable.rain_toolbar_background)
            minimumHeight = dp(68)
            setPadding(dp(12), dp(8), dp(12), dp(8))
        }
        val back = Button(this).apply {
            text = getString(R.string.dialog_close)
            setBackgroundResource(R.drawable.rain_toolbar_button_pink)
            setTextColor(Color.WHITE)
            textSize = 13f
            isAllCaps = false
            minHeight = dp(48)
            minWidth = dp(64)
            setOnClickListener { finish() }
        }
        val title = TextView(this).apply {
            text = page.title
            textSize = 15f
            setTextColor(Color.rgb(73, 242, 255))
            setTypeface(typeface, Typeface.BOLD)
            setPadding(dp(12), 0, 0, 0)
            maxLines = 2
        }
        header.addView(back)
        header.addView(title, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        root.addView(header, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ))

        val webView = WebView(this)
        viewer = webView
        webView.settings.apply {
            javaScriptEnabled = false
            domStorageEnabled = false
            allowFileAccess = false
            allowContentAccess = true
            allowFileAccessFromFileURLs = false
            allowUniversalAccessFromFileURLs = false
            mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
            javaScriptCanOpenWindowsAutomatically = false
            setSupportMultipleWindows(false)
            safeBrowsingEnabled = true
            blockNetworkLoads = true
        }
        webView.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                return true
            }

            override fun shouldInterceptRequest(view: WebView, request: WebResourceRequest): WebResourceResponse? {
                val uri = request.url
                if (uri.scheme == "content" &&
                    uri.authority == SavedPageRepository.CONTENT_AUTHORITY &&
                    uri.path == archiveUri.path &&
                    uri.query == null &&
                    uri.fragment == null
                ) return null
                return WebResourceResponse(
                    "text/plain",
                    "utf-8",
                    403,
                    "Forbidden",
                    mapOf("Cache-Control" to "no-store"),
                    ByteArray(0).inputStream()
                )
            }
        }
        webView.isVerticalScrollBarEnabled = true
        root.addView(
            webView,
            LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f)
        )
        setContentView(root)
        webView.loadUrl(archiveUri.toString())
    }

    override fun onDestroy() {
        viewer?.apply {
            stopLoading()
            webChromeClient = null
            webViewClient = WebViewClient()
            loadUrl("about:blank")
            clearHistory()
            removeAllViews()
            destroy()
        }
        viewer = null
        super.onDestroy()
    }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt().coerceAtLeast(1)

    companion object {
        const val EXTRA_SAVED_PAGE_ID = "com.rain.browser.extra.SAVED_PAGE_ID"
    }
}
