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
        val discover = Button(this).apply {
            text = "Find organizer on Wi-Fi"
            setOnClickListener {
                isEnabled = false
                Thread {
                    val found = findOrganizers()
                    runOnUiThread {
                        if (isFinishing || isDestroyed) return@runOnUiThread
                        isEnabled = true
                        if (found.isEmpty()) Toast.makeText(this@PartyTvReceiverActivity, "No organizer found. Enter IP manually.", Toast.LENGTH_LONG).show()
                        else android.app.AlertDialog.Builder(this@PartyTvReceiverActivity)
                            .setTitle("Select organizer")
                            .setItems(found.toTypedArray()) { _, index -> host.setText(found[index]); code.requestFocus() }.show()
                    }
                }.start()
            }
        }
        listOf(title, discover, host, code, modes, connect).forEach { layout.addView(it) }
        setContentView(layout)
        host.requestFocus()
    }
    private fun findOrganizers(): List<String> {
        val prefixes = try {
            java.util.Collections.list(java.net.NetworkInterface.getNetworkInterfaces())
                .filter { it.isUp && !it.isLoopback }
                .flatMap { it.interfaceAddresses }
                .filter { it.address is java.net.Inet4Address && it.networkPrefixLength.toInt() == 24 && it.address.isSiteLocalAddress }
                .mapNotNull { it.address.hostAddress?.substringBeforeLast('.') }.distinct().take(2)
        } catch (_: Exception) { emptyList() }
        val pool = java.util.concurrent.Executors.newFixedThreadPool(24)
        val found = java.util.Collections.synchronizedList(mutableListOf<String>())
        try {
            val jobs = prefixes.flatMap { prefix -> (1..254).map { n ->
                java.util.concurrent.Callable<Unit> {
                    val ip = "$prefix.$n"
                    var conn: java.net.HttpURLConnection? = null
                    try {
                        conn = java.net.URL("http://$ip:8080/tv-discovery.json").openConnection() as java.net.HttpURLConnection
                        conn.connectTimeout = 350
                        conn.readTimeout = 350
                        conn.instanceFollowRedirects = false
                        if (conn.responseCode == 200) {
                            val body = conn.inputStream.bufferedReader().use { reader ->
                                val buffer = CharArray(2048)
                                val count = reader.read(buffer)
                                if (count > 0) String(buffer, 0, count) else ""
                            }
                            val json = org.json.JSONObject(body)
                            if (json.optString("service") == "cinema-party" && (json.optJSONArray("rooms")?.length() ?: 0) > 0) found.add(ip)
                        }
                    } catch (_: Exception) {} finally { conn?.disconnect() }
                    Unit
                }
            } }
            pool.invokeAll(jobs, 12, java.util.concurrent.TimeUnit.SECONDS)
        } finally { pool.shutdownNow() }
        return synchronized(found) { found.distinct().sorted() }
    }
    private fun openDisplay(url: String) {
        val display = WebView(this).apply {
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.allowFileAccess = false
            settings.allowContentAccess = false
            webViewClient = object : WebViewClient() {
                override fun onPageFinished(view: WebView, url: String) {
                    view.evaluateJavascript("(function(){var e=document.getElementById('tvControls');if(e){e.style.setProperty('display','none','important');}})()", null)
                }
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
