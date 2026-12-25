package com.cinematycoonbid.game

import android.app.Activity
import android.app.AlertDialog
import android.app.Dialog
import android.app.Presentation
import android.content.Context
import android.content.Intent
import android.hardware.display.DisplayManager
import android.os.Bundle
import android.provider.Settings
import android.view.Display
import android.view.ViewGroup
import android.view.WindowManager
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast

internal object PublicTvLink {
    fun url(mode: String, code: String, lan: String, preview: Boolean): String? {
        if (mode !in setOf("party", "bid", "trivia", "code") || !code.matches(Regex("[0-9]{6}"))) return null
        if (!lan.matches(Regex("[0-9]{1,3}(\\.[0-9]{1,3}){3}")) ||
            lan.split('.').any { (it.toIntOrNull() ?: 256) > 255 }) return null
        return "http://127.0.0.1:8080/tv.html?mode=$mode&code=$code&public=1&joinHost=$lan&preview=" + if (preview) "1" else "0"
    }
}

/** Separate, bridge-free public display. No private game UI is loaded into this WebView. */
internal class PublicTvOutput(private val activity: Activity) {
    private var dialog: Dialog? = null
    private var preview: WebView? = null
    private var presentation: Presentation? = null
    private var protectedByUs = false
    @Volatile private var active = false
    fun isActive(): Boolean = active
    private val displays = activity.getSystemService(Context.DISPLAY_SERVICE) as DisplayManager

    fun open(mode: String, code: String, address: String) {
        val phoneUrl = PublicTvLink.url(mode, code, address, true) ?: return
        val outputUrl = PublicTvLink.url(mode, code, address, false) ?: return
        closePreview(); closePresentation()
        if (!active) {
            protectedByUs = activity.window.attributes.flags and WindowManager.LayoutParams.FLAG_SECURE == 0
            activity.window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
            active = true
        }
        val d = Dialog(activity, android.R.style.Theme_Material_NoActionBar)
        dialog = d
        val root = LinearLayout(activity).apply { orientation = LinearLayout.VERTICAL }
        val bar = LinearLayout(activity).apply { orientation = LinearLayout.HORIZONTAL }
        fun action(label: String, call: () -> Unit) = Button(activity).apply {
            text = label; setOnClickListener { call() }
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        }
        bar.addView(action("Smart View / Cast") { openSystemPicker(activity) })
        bar.addView(action("Use separate TV display") { choosePresentation(outputUrl) })
        bar.addView(action("Phone controls") { closePreview() })
        root.addView(bar)
        root.addView(TextView(activity).apply {
            text = "Public screen only. For mirroring, keep this screen open. If the TV supports a separate display, select it to use phone controls privately."
            setPadding(12, 6, 12, 6)
        })
        val view = publicView(activity, phoneUrl)
        preview = view
        root.addView(view, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        d.setContentView(root)
        d.setOnDismissListener { if (dialog === d) { dialog = null; preview?.destroy(); preview = null } }
        d.show()
        d.window?.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
        d.window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    }

    private fun choosePresentation(url: String) {
        val available = displays.getDisplays(DisplayManager.DISPLAY_CATEGORY_PRESENTATION).filter { it.isValid && it.displayId != Display.DEFAULT_DISPLAY }
        if (available.isEmpty()) {
            AlertDialog.Builder(activity).setTitle("No separate display available")
                .setMessage("Connect with Smart View or Cast first, then retry. Some TVs only mirror the phone; in that case keep the public screen open and use another phone for private controls.")
                .setPositiveButton("Open Cast settings") { _, _ -> openSystemPicker(activity) }
                .setNegativeButton("Close", null).show()
            return
        }
        AlertDialog.Builder(activity).setTitle("Choose separate public display")
            .setItems(available.map { it.name }.toTypedArray()) { _, index ->
                closePresentation()
                val target = available[index]
                var view: WebView? = null
                val p = object : Presentation(activity, target) {
                    override fun onCreate(savedInstanceState: Bundle?) {
                        super.onCreate(savedInstanceState)
                        window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                        val displayView = publicView(context, url)
                        view = displayView
                        setContentView(displayView)
                    }
                }
                p.setOnDismissListener { view?.destroy(); view = null; if (presentation === p) presentation = null }
                try {
                    p.show()
                    presentation = p
                    closePreview()
                    Toast.makeText(activity, "Separate public display opened", Toast.LENGTH_LONG).show()
                } catch (_: Exception) {
                    runCatching { p.dismiss() }; view?.destroy(); view = null
                    Toast.makeText(activity, "Unable to open a separate display. Keep the public mirror screen open.", Toast.LENGTH_LONG).show()
                }
            }.setNegativeButton("Cancel", null).show()
    }

    private fun publicView(context: Context, url: String): WebView = WebView(context).apply {
        settings.javaScriptEnabled = true
        settings.domStorageEnabled = true
        settings.allowFileAccess = false
        settings.allowContentAccess = false
        webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean =
                request.url.toString() != url
        }
        loadUrl(url)
    }

    private fun closePreview() {
        val old = dialog; dialog = null; old?.dismiss()
        preview?.destroy(); preview = null
    }
    private fun closePresentation() { val old = presentation; presentation = null; old?.dismiss() }
    fun stopWithConfirmation() {
        if (!active) return
        AlertDialog.Builder(activity).setTitle("Stop public TV output?")
            .setMessage("Disconnect Smart View / system mirroring first. Returning to private screens while mirroring may expose them. Screen protection applies to this organizer window only.")
            .setPositiveButton("Mirroring disconnected") { _, _ -> release() }
            .setNegativeButton("Keep protection", null).show()
    }
    fun release() {
        closePreview(); closePresentation()
        if (protectedByUs) activity.window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        protectedByUs = false; active = false
    }

    companion object {
        fun openSystemPicker(activity: Activity) {
            AlertDialog.Builder(activity).setTitle("Connect using Smart View")
                .setMessage("On Samsung: swipe down twice, tap Smart View, select your TV and accept the TV prompt. On other Android phones: open Cast or Screen sharing in Quick Settings. The system owns wireless-display pairing; this app cannot silently connect a TV.")
                .setPositiveButton("Find TVs") { _, _ ->
                    // Samsung keeps its TV list behind its own action; other phones use the Android one.
                    val opened = listOf("com.samsung.wfd.LAUNCH_WFD_PICKER_DLG", Settings.ACTION_CAST_SETTINGS).any { action ->
                        runCatching { activity.startActivity(Intent(action)) }.isSuccess
                    }
                    if (!opened) Toast.makeText(activity, "Use Smart View or Cast in Quick Settings.", Toast.LENGTH_LONG).show()
                }.setNegativeButton("Use Quick Settings", null).show()
        }
    }
}
