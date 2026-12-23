package com.cinematycoonbid.game

import android.os.Bundle
import android.view.ViewGroup
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.*
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback

class PartyTvReceiverActivity : ComponentActivity() {
    private var web: WebView? = null
    // Enabled only while a room is on screen; otherwise Back leaves the app as usual.
    private val backToPairing = object : OnBackPressedCallback(false) {
        override fun handleOnBackPressed() = showPairing()
    }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        onBackPressedDispatcher.addCallback(this, backToPairing)
        showPairing()
    }
    private fun showPairing() {
        web?.destroy()
        web = null
        backToPairing.isEnabled = false
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 32, 48, 32)
        }
        val title = TextView(this).apply { text = "Cinema Tycoon Bid — TV display"; textSize = 28f }
        val host = EditText(this).apply { hint = "Organizer IP address"; setSingleLine(true) }
        val code = EditText(this).apply { hint = "Six-digit room code"; inputType = 2; setSingleLine(true) }
        val modes = Spinner(this).apply {
            adapter = ArrayAdapter(this@PartyTvReceiverActivity, android.R.layout.simple_spinner_dropdown_item, listOf("All party games", "Auction", "Codewords", "Trivia"))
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
                    val mode = listOf("party", "bid", "code", "trivia")[modes.selectedItemPosition]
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
                        if (found.isEmpty()) Toast.makeText(this@PartyTvReceiverActivity, "No organizer found. Enter the IP shown on the host, or check that both devices share the same Wi-Fi.", Toast.LENGTH_LONG).show()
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
        val advertised = PartyLanDiscovery.discover(this).filter(::isOrganizer)
        if (advertised.isNotEmpty()) return advertised.sorted()
        val targets = LanAddresses.current(this).take(2).flatMap(LanAddresses::scanTargets).distinct()
        val pool = java.util.concurrent.Executors.newFixedThreadPool(24)
        val found = java.util.Collections.synchronizedList(mutableListOf<String>())
        try {
            val jobs = targets.map { ip ->
                java.util.concurrent.Callable<Unit> {
                    if (isOrganizer(ip)) found.add(ip)
                    Unit
                }
            }
            pool.invokeAll(jobs, 12, java.util.concurrent.TimeUnit.SECONDS)
        } finally { pool.shutdownNow() }
        return synchronized(found) { found.distinct().sorted() }
    }
    private fun isOrganizer(ip: String): Boolean {
        var conn: java.net.HttpURLConnection? = null
        return try {
            conn = java.net.URL("http://$ip:8080/tv-discovery.json").openConnection(java.net.Proxy.NO_PROXY) as java.net.HttpURLConnection
            conn.connectTimeout = 450
            conn.readTimeout = 450
            conn.instanceFollowRedirects = false
            if (conn.responseCode != 200) false else {
                val body = conn.inputStream.bufferedReader().use { reader ->
                    val buffer = CharArray(2048)
                    val count = reader.read(buffer)
                    if (count > 0) String(buffer,0,count) else ""
                }
                val json = org.json.JSONObject(body)
                json.optString("service") == "cinema-party" && (json.optJSONArray("rooms")?.length() ?: 0) > 0
            }
        } catch (_: Exception) { false } finally { conn?.disconnect() }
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
        backToPairing.isEnabled = true
        setContentView(display, ViewGroup.LayoutParams(-1, -1))
        display.loadUrl(url)
    }
    override fun onDestroy() {
        web?.destroy()
        super.onDestroy()
    }
}
