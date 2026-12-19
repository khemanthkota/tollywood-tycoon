package com.cinematycoonbid.game

import android.app.Activity
import android.os.Bundle
import android.view.ViewGroup
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.*

class PartyTvReceiverActivity : Activity() {
    private var web: WebView? = null
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        showPairing()
    }
    private fun showPairing() {
        web?.destroy()
        web = null
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 32, 48, 32)
        }
        val title = TextView(this).apply { text = "Cinema Tycoon Bid — TV display"; textSize = 28f }
        val host = EditText(this).apply { hint = "Organizer IP address"; setSingleLine(true) }
        val code = EditText(this).apply { hint = "Six-digit room code"; inputType = 2; setSingleLine(true) }
        val modes = Spinner(this).apply {
            adapter = ArrayAdapter(this@PartyTvReceiverActivity, android.R.layout.simple_spinner_dropdown_item, listOf("Auction", "Codewords", "Trivia"))
        }
        val connect = Button(this).apply {
            text = "Connect to room"
            setOnClickListener {
                val address = host.text.toString().trim()
                val room = code.text.toString().trim()
                if (!address.matches(Regex("[0-9]{1,3}(\\.[0-9]{1,3}){3}")) ||
                    address.split(".").any { (it.toIntOrNull() ?: 256) > 255 } ||
                    !room.matches(Regex("[0-9]{6}"))) {
                    Toast.makeText(this@PartyTvReceiverActivity, "Check IP address and room code", Toast.LENGTH_LONG).show()
                } else {
                    val mode = listOf("bid", "code", "trivia")[modes.selectedItemPosition]
                    openDisplay("http://$address:8080/tv.html?mode=$mode&code=$room")
                }
            }
        }
        listOf(title, host, code, modes, connect).forEach { layout.addView(it) }
        setContentView(layout)
        host.requestFocus()
    }
    private fun openDisplay(url: String) {
        val display = WebView(this).apply {
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.allowFileAccess = false
            settings.allowContentAccess = false
            webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(view: WebView, request: android.webkit.WebResourceRequest): Boolean =
                    request.url.toString() != url
            }
        }
        web = display
        setContentView(display, ViewGroup.LayoutParams(-1, -1))
        display.loadUrl(url)
    }
    override fun onBackPressed() {
        if (web != null) showPairing() else super.onBackPressed()
    }
    override fun onDestroy() {
        web?.destroy()
        super.onDestroy()
    }
}
