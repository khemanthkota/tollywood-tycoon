package com.cinematycoonbid.game

import android.Manifest
import android.content.BroadcastReceiver
import android.content.Context
import android.content.IntentFilter
import android.os.BatteryManager
import android.content.pm.PackageManager
import android.webkit.PermissionRequest
import android.webkit.RenderProcessGoneDetail
import androidx.activity.result.contract.ActivityResultContracts
import android.annotation.SuppressLint
import android.os.Bundle
import android.view.WindowManager
import android.content.Intent
import android.webkit.JavascriptInterface
import android.webkit.WebResourceRequest
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import java.util.Locale
import org.json.JSONObject
import android.app.AlertDialog
import android.webkit.JsResult
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.core.graphics.createBitmap
import androidx.core.graphics.set
import androidx.core.net.toUri
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.khemanthkota.tollywoodtycoon.R
import com.khemanthkota.tollywoodtycoon.useCinemaEdgeToEdge

class MainActivity : ComponentActivity() {

    private lateinit var webView: WebView
    private var rendererGone = false
    private var lastGameUrl: String? = null

    private fun bundledGameUrl(url: String?): String? =
        url?.takeIf { it.startsWith("file:///android_asset/") && it.toUri().pathSegments.size == 2 }

    private val castRelay = CastStateRelay()
    private var castRoom: Triple<String, String, String?>? = null
    private var castManager: com.google.android.gms.cast.framework.SessionManager? = null
    private var castPicker: AlertDialog? = null
    private val castListener = object : com.google.android.gms.cast.framework.SessionManagerListener<com.google.android.gms.cast.framework.CastSession> {
        override fun onSessionStarted(s: com.google.android.gms.cast.framework.CastSession, id: String) { startCastRelay(s) }
        override fun onSessionResumed(s: com.google.android.gms.cast.framework.CastSession, suspended: Boolean) { startCastRelay(s) }
        override fun onSessionEnded(s: com.google.android.gms.cast.framework.CastSession, error: Int) { castRelay.stop() }
        override fun onSessionSuspended(s: com.google.android.gms.cast.framework.CastSession, reason: Int) { castRelay.stop() }
        override fun onSessionStarting(s: com.google.android.gms.cast.framework.CastSession) {}
        override fun onSessionStartFailed(s: com.google.android.gms.cast.framework.CastSession, error: Int) { castRelay.stop() }
        override fun onSessionEnding(s: com.google.android.gms.cast.framework.CastSession) {}
        override fun onSessionResuming(s: com.google.android.gms.cast.framework.CastSession, id: String) {}
        override fun onSessionResumeFailed(s: com.google.android.gms.cast.framework.CastSession, error: Int) { castRelay.stop() }
    }
    private fun startCastRelay(session: com.google.android.gms.cast.framework.CastSession) {
        castRoom?.let { (mode, code, origin) -> castRelay.start(session, mode, code, origin) }
    }
    private var localParty: LocalPartyServer? = null
    private val publicTvOutput by lazy { PublicTvOutput(this) }
    private val wifiDirectScan by lazy { WirelessDisplayDiscovery(this) }
    private var wirelessDialog: AlertDialog? = null
    private val wifiDirectPermission = registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { _ ->
        val allowed = checkSelfPermission(WirelessDisplayDiscovery.permission()) == PackageManager.PERMISSION_GRANTED
        wirelessDialog?.takeIf { it.isShowing }?.let { dialog ->
            if (allowed) wifiDirectScan.scan { message -> if (dialog.isShowing) dialog.setMessage(message) }
            else dialog.setMessage("Nearby devices permission was declined. Use Smart View or the TV browser instead.")
        }
    }

    private fun openWirelessPicker(mode: String, code: String) {
        if (localParty?.publicTvState(mode, code) == null) return
        wirelessDialog?.dismiss()
        val dialog = AlertDialog.Builder(this)
            .setTitle("Smart View / Wi-Fi Direct")
            .setMessage("Find displays even when they do not advertise a LAN receiver. Device pairing is handled by Android / Samsung.")
            .setPositiveButton("Open public screen") { _, _ ->
                localParty?.address()?.let { publicTvOutput.open(mode, code, it) }
            }
            .setNeutralButton("Connect with Smart View") { _, _ ->
                localParty?.address()?.let { publicTvOutput.open(mode, code, it); PublicTvOutput.openSystemPicker(this) }
            }
            .setNegativeButton("Close", null).create()
        wirelessDialog = dialog
        dialog.setOnDismissListener { wifiDirectScan.stop(); if (wirelessDialog === dialog) wirelessDialog = null }
        dialog.show()
        val permission = WirelessDisplayDiscovery.permission()
        if (checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED)
            wifiDirectScan.scan { message -> if (dialog.isShowing) dialog.setMessage(message) }
        else wifiDirectPermission.launch(if (android.os.Build.VERSION.SDK_INT >= 33) arrayOf(permission) else arrayOf(Manifest.permission.ACCESS_COARSE_LOCATION, permission))
    }
    private inner class LocalPartyBridge {
        @JavascriptInterface fun findWirelessDisplays(mode: String, code: String) {
            runOnUiThread { openWirelessPicker(mode, code) }
        }
        @JavascriptInterface fun openPublicTv(mode: String, code: String) {
            runOnUiThread {
                val server = localParty ?: return@runOnUiThread
                if (server.publicTvState(mode, code) == null) return@runOnUiThread
                val address = server.address() ?: return@runOnUiThread
                publicTvOutput.open(mode, code, address)
            }
        }
        @JavascriptInterface fun stopPublicTv() { runOnUiThread { publicTvOutput.release() } }
        @JavascriptInterface fun isPublicTvOpen(): Boolean = publicTvOutput.isOpen()

        @JavascriptInterface fun openCastPicker(mode: String, code: String) {
            if (mode !in setOf("bid", "code", "trivia", "party") || !code.matches(Regex("[0-9]{6}"))) return
            showCastPicker(mode, code, null,
                smartView = { localParty?.address()?.let { publicTvOutput.open(mode, code, it); PublicTvOutput.openSystemPicker(this@MainActivity) } },
                copyLink = { copyTvLink(mode, code) })
        }
        @JavascriptInterface fun openOnlineCast(origin: String, code: String) {
            if (!code.matches(Regex("[0-9]{6}")) || origin != onlineOrigin() && !(isTestBuild() && origin.matches(Regex("https?://[A-Za-z0-9.:-]{1,200}")))) return
            showCastPicker("party", code, origin,
                smartView = { PublicTvOutput.openSystemPicker(this@MainActivity) },
                copyLink = { copyText("Cinema TV link", "$origin/tv?code=$code", "TV link copied") })
        }
        private fun showCastPicker(mode: String, code: String, origin: String?, smartView: () -> Unit, copyLink: () -> Unit) {
            runOnUiThread {
                try {
                    val context = com.google.android.gms.cast.framework.CastContext.getSharedInstance(this@MainActivity)
                    castRoom = Triple(mode, code, origin)
                    if (castManager == null) {
                        castManager = context.sessionManager
                        castManager?.addSessionManagerListener(castListener, com.google.android.gms.cast.framework.CastSession::class.java)
                    }
                    castManager?.currentCastSession?.takeIf { it.isConnected }?.let { startCastRelay(it) }
                    castPicker?.dismiss()
                    castPicker = CastPicker.show(this@MainActivity, getString(R.string.cinema_cast_receiver_id),
                        smartView = smartView, copyLink = copyLink,
                        closed = { if (castPicker === it) castPicker = null })
                } catch (_: Exception) {
                    AlertDialog.Builder(this@MainActivity).setMessage("Google Cast unavailable on this device. Use the TV browser option.").setPositiveButton("OK", null).show()
                }
            }
        }
        private fun copyText(label: String, text: String, message: String) {
            runOnUiThread {
                val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                clipboard.setPrimaryClip(android.content.ClipData.newPlainText(label, text))
                android.widget.Toast.makeText(this@MainActivity, message, android.widget.Toast.LENGTH_SHORT).show()
            }
        }
        private var discoveredAddresses = emptySet<String>()
        @JavascriptInterface fun launchLgTv(address: String, code: String, mode: String): String = try {
            require(address in discoveredAddresses && code.matches(Regex("[0-9]{6}")) && mode in setOf("bid", "code", "trivia", "party"))
            val host = localParty?.address()?.takeIf { it.matches(Regex("[0-9.]{7,15}")) } ?: error("Start a local room first")
            LgTvLauncher.launch(address, "http://$host:8080/tv.html?mode=$mode&code=$code")
        } catch (_: Exception) { "Unable to launch TV. Use the browser link." }
        @JavascriptInterface fun start(): String = try {
            val ip = party().start()
            if(ip.isBlank()) "ERROR: Connect the host to Wi-Fi or a hotspot first" else ip
        } catch (e: Exception) { "ERROR: " + (e.message ?: "Cannot start local server") }
        private fun party() = localParty ?: LocalPartyServer(this@MainActivity).also { localParty = it }
        @JavascriptInterface fun savedParty(): String = try { party().savedParty()?.toString() ?: "" } catch (_: Exception) { "" }
        @JavascriptInterface fun resumeParty(): String = try { party().resumeParty() } catch (e: Exception) { "ERROR: " + (e.message ?: "Cannot resume the party") }
        @JavascriptInterface fun discardSavedParty() { try { party().discardSavedParty() } catch (_: Exception) { } }
        @JavascriptInterface fun address(): String = localParty?.address() ?: ""
        @JavascriptInterface fun discoverTvs(): String {
            val errors = org.json.JSONArray()
            discoveredAddresses = emptySet()
            val wifi = applicationContext.getSystemService(Context.WIFI_SERVICE) as? android.net.wifi.WifiManager
            val lock = runCatching {
                wifi?.createMulticastLock("cinema-tv-discovery")?.apply {
                    setReferenceCounted(false)
                    acquire()
                }
            }.getOrNull()
            try {
                // Each protocol can fail independently (VPN, guest network, missing multicast support).
                val devices = runCatching { TvDiscovery.scan() }.getOrElse {
                    errors.put("Local TV scan unavailable")
                    org.json.JSONArray()
                }
                discoveredAddresses = (0 until devices.length()).map { devices.getJSONObject(it).getString("address") }.toSet()
                val castDevices = runCatching { CastDiscovery.scan(this@MainActivity) }.getOrElse {
                    errors.put("Cast/AirPlay discovery unavailable")
                    org.json.JSONArray()
                }
                for (i in 0 until castDevices.length()) devices.put(castDevices.getJSONObject(i))
                return JSONObject().put("devices", devices).put("warnings", errors).toString()
            } finally {
                runCatching { if (lock?.isHeld == true) lock.release() }
            }
        }
        @JavascriptInterface fun isVpnOn(): Boolean = VpnCheck.isOn(this@MainActivity)
        @JavascriptInterface fun networkDiagnostics(): String =
            localParty?.diagnostics()?.toString() ?: JSONObject().put("addresses", org.json.JSONArray()).put("running", false).toString()
        @JavascriptInterface fun setPartyActive(active: Boolean) {
            runOnUiThread { partyScreenAwake = active; syncScreenAwake() }
        }
        @JavascriptInterface fun openHotspotSettings() {
            runOnUiThread {
                try { startActivity(Intent("android.settings.TETHER_SETTINGS")) }
                catch (_: Exception) {
                    try { startActivity(Intent(android.provider.Settings.ACTION_WIRELESS_SETTINGS)) }
                    catch (_: Exception) { android.widget.Toast.makeText(this@MainActivity, "Open Settings > Hotspot & tethering.", android.widget.Toast.LENGTH_LONG).show() }
                }
            }
        }
        @JavascriptInterface fun copyPartyLink(code: String, address: String) {
            if (!code.matches(Regex("[0-9]{6}")) || address !in (localParty?.addresses() ?: emptyList())) return
            if (localParty?.publicTvState("party", code) == null) return
            runOnUiThread {
                val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                clipboard.setPrimaryClip(android.content.ClipData.newPlainText("Cinema Party player link", "http://$address:8080/party-modes.html?code=$code"))
                android.widget.Toast.makeText(this@MainActivity, "Player link copied", android.widget.Toast.LENGTH_SHORT).show()
            }
        }
        /** The online party server this build uses. Empty until the owner has set one up. */
        @JavascriptInterface fun onlineOrigin(): String = getString(R.string.online_party_origin)
        @JavascriptInterface fun isTestBuild(): Boolean =
            applicationInfo.flags and android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE != 0
        private fun isInvite(link: String) = link.matches(Regex("https?://[A-Za-z0-9.:-]{1,200}/[0-9]{6}"))
        @JavascriptInterface fun copyInvite(link: String) {
            if (isInvite(link)) copyText("Cinema Party player link", link, "Link copied")
        }
        @JavascriptInterface fun shareInvite(link: String) {
            if (!isInvite(link)) return
            runOnUiThread {
                val send = Intent(Intent.ACTION_SEND).setType("text/plain")
                    .putExtra(Intent.EXTRA_TEXT, "Join my Cinema Tycoon party: $link")
                try { startActivity(Intent.createChooser(send, "Invite friends")) } catch (_: Exception) { copyInvite(link) }
            }
        }
        /** The movie poster of a finished mystery, drawn by the game page. */
        @JavascriptInterface fun sharePoster(jpeg: String, title: String) {
            if (jpeg.length > 4_000_000) return
            val picture = try { android.util.Base64.decode(jpeg, android.util.Base64.DEFAULT).let { android.graphics.BitmapFactory.decodeByteArray(it, 0, it.size) } } catch (_: Exception) { null } ?: return
            runOnUiThread {
                try { startActivity(com.khemanthkota.tollywoodtycoon.empire.PosterSharing.shareIntent(this@MainActivity, picture, "Cinema Mystery " + title.take(60))) }
                catch (_: Exception) { android.widget.Toast.makeText(this@MainActivity, "Could not share the poster", android.widget.Toast.LENGTH_SHORT).show() }
            }
        }
        @JavascriptInterface fun copyTvLink(mode: String, code: String) {
            val host = localParty?.address() ?: return
            copyTvAddress(mode, code, host)
        }
        @JavascriptInterface fun copyTvAddress(mode: String, code: String, address: String) {
            if (mode !in setOf("bid", "code", "trivia", "party") || !code.matches(Regex("[0-9]{6}"))) return
            if (address !in (localParty?.addresses() ?: emptyList())) return
            runOnUiThread {
                val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                clipboard.setPrimaryClip(android.content.ClipData.newPlainText("Cinema TV link", "http://$address:8080/tv.html?mode=$mode&code=$code"))
                android.widget.Toast.makeText(this@MainActivity, "TV link copied", android.widget.Toast.LENGTH_SHORT).show()
            }
        }
        @JavascriptInterface fun openSystemCastSettings() {
            runOnUiThread {
                AlertDialog.Builder(this@MainActivity)
                    .setTitle("Screen sharing")
                    .setMessage("Screen sharing mirrors everything on the device. For games with private cards or answers, open the TV link on a separate phone or laptop and mirror only that public display. On Samsung, use Smart View in Quick Settings if the system Cast menu is unavailable.")
                    .setPositiveButton("Open Cast settings") { _, _ ->
                        try { startActivity(Intent(android.provider.Settings.ACTION_CAST_SETTINGS)) }
                        catch (_: Exception) {
                            android.widget.Toast.makeText(this@MainActivity, "Open Quick Settings and look for Smart View, Cast or Screen sharing.", android.widget.Toast.LENGTH_LONG).show()
                        }
                    }
                    .setNegativeButton("Cancel", null).show()
            }
        }
        @JavascriptInterface fun qr(url: String): String = try {
            val matrix = com.google.zxing.MultiFormatWriter().encode(url.take(1024), com.google.zxing.BarcodeFormat.QR_CODE, 300, 300, mapOf(com.google.zxing.EncodeHintType.CHARACTER_SET to "UTF-8"))
            val bmp = createBitmap(matrix.width, matrix.height)
            for (y in 0 until matrix.height) {
                for (x in 0 until matrix.width) {
                    bmp[x, y] = if (matrix[x, y]) android.graphics.Color.BLACK else android.graphics.Color.WHITE
                }
            }
            val bytes=java.io.ByteArrayOutputStream()
            bmp.compress(android.graphics.Bitmap.CompressFormat.PNG,100,bytes)
            bmp.recycle()
            "data:image/png;base64,"+android.util.Base64.encodeToString(bytes.toByteArray(),android.util.Base64.NO_WRAP)
        } catch (_:Exception) { "" }
    }
    private var speech: TextToSpeech? = null
    private var speechReady = false
    private var foreground = false
    private inner class BatteryBridge {
        @JavascriptInterface fun refresh() { runOnUiThread {
            val battery = registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            batteryReceiver.onReceive(this@MainActivity, battery)
        } }
    }
    private var batteryReceiverRegistered = false
    private val batteryReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
            val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
            if (level < 0 || scale <= 0 || !::webView.isInitialized || rendererGone) return
            val status = intent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
            val charging = status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL
            val percent = (100.0 * level / scale).toInt().coerceIn(0, 100)
            webView.evaluateJavascript("window.CinemaBattery && window.CinemaBattery.update($percent, $charging)", null)
        }
    }
    private var auctionScreenAwake = false
    private var partyScreenAwake = false
    private fun syncScreenAwake() {
        if (foreground && (auctionScreenAwake || partyScreenAwake)) window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        else window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    }
    private inner class TriviaBankBridge {
        @JavascriptInterface fun load(): String = try {
            TriviaRoundRules.bundle { assets.open(it) }
        } catch (_: Exception) { "" }
    }
    /** The story files of Cinema Mystery, for the host page. Guests and TVs never receive them. */
    private inner class MysteryStoryBridge {
        @JavascriptInterface fun load(): String = try { MysteryStories.bundle { assets.open(it) } } catch (_: Exception) { "" }
    }
    private inner class ScreenBridge {
        @JavascriptInterface fun setAuctionActive(active: Boolean) {
            runOnUiThread { auctionScreenAwake = active; syncScreenAwake() }
        }
    }
    private var pendingMicRequest: PermissionRequest? = null
    private val microphonePermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { allowed ->
        val request = pendingMicRequest
        pendingMicRequest = null
        if (allowed) request?.grant(arrayOf(PermissionRequest.RESOURCE_AUDIO_CAPTURE)) else request?.deny()
    }
    private fun audioEvent(status: String) {
        runOnUiThread {
            if (!isDestroyed && !rendererGone) webView.evaluateJavascript("window.CinemaAudio && window.CinemaAudio.status(" + JSONObject.quote(status) + ")", null)
        }
    }
    private inner class VoiceBridge {
        @JavascriptInterface fun stop() { runOnUiThread { speech?.stop(); audioEvent("idle") } }
        @JavascriptInterface fun speak(text: String, language: String, volume: Double, fallback: String, voiceStyle: String) {
            runOnUiThread {
                if (!foreground) return@runOnUiThread
                val engine = speech
                if (!speechReady || engine == null) { audioEvent("Voice engine is not ready. Check Android text-to-speech settings."); return@runOnUiThread }
                var locale = Locale.forLanguageTag(language)
                var message = text.take(500)
                if (engine.isLanguageAvailable(locale) < TextToSpeech.LANG_AVAILABLE) {
                    locale = Locale.US; message = fallback.take(500)
                    audioEvent("Selected voice unavailable; using English. Install its voice in Android text-to-speech settings.")
                }
                if (engine.setLanguage(locale) < TextToSpeech.LANG_AVAILABLE) { audioEvent("No supported voice installed. Check Android text-to-speech settings."); return@runOnUiThread }
                // Prefer an installed offline voice; otherwise use the engine's selected voice.
                engine.voices?.firstOrNull { it.locale.language == locale.language && !it.isNetworkConnectionRequired }?.let { engine.voice = it }
                // Android TTS does not provide a standardized voice gender field. Adjust pitch for the requested style.
                engine.setPitch(when (voiceStyle) { "male" -> 0.82f; "female" -> 1.18f; else -> 1.0f })
                val params = Bundle().apply { putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, volume.toFloat().coerceIn(0f, 1f)) }
                audioEvent("speaking")
                if (engine.speak(message, TextToSpeech.QUEUE_FLUSH, params, "auction-" + System.nanoTime()) == TextToSpeech.ERROR) audioEvent("Voice playback failed. Check installed voice data.")
            }
        }
    }

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.useCinemaEdgeToEdge()
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() = returnToGames()
        })

        webView = WebView(this)

        webView.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            databaseEnabled = true
            allowFileAccess = true
            allowContentAccess = true
            mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
            cacheMode = WebSettings.LOAD_DEFAULT
            builtInZoomControls = false
            displayZoomControls = false
            setSupportZoom(false)
        }

        webView.addJavascriptInterface(VoiceBridge(), "CinemaVoice")
        webView.addJavascriptInterface(LocalPartyBridge(), "CinemaLocalParty")
        webView.addJavascriptInterface(ScreenBridge(), "CinemaScreen")
        webView.addJavascriptInterface(TriviaBankBridge(), "CinemaTriviaBank")
        webView.addJavascriptInterface(MysteryStoryBridge(), "CinemaMysteryStories")
        webView.addJavascriptInterface(BatteryBridge(), "CinemaBatteryNative")
        speech = TextToSpeech(this) { status -> speechReady = status == TextToSpeech.SUCCESS }
        speech?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(id: String?) { audioEvent("speaking") }
            override fun onDone(id: String?) { audioEvent("idle") }
            @Deprecated("Deprecated in Java") override fun onError(id: String?) { audioEvent("Voice playback failed.") }
        })
        webView.webViewClient = object : WebViewClient() {
            override fun onPageFinished(view: WebView, url: String) {
                super.onPageFinished(view, url)
                if (bundledGameUrl(url) == null) return
                val theme = getSharedPreferences("empire_audio", MODE_PRIVATE)
                    .getString("visualTheme", "CINEMATIC")
                    ?.takeIf { it in setOf("CINEMATIC", "MIDNIGHT", "GOLDEN") } ?: "CINEMATIC"
                view.evaluateJavascript("document.documentElement.setAttribute('data-cinema-theme'," +
                    JSONObject.quote(theme) + ")", null)
            }

            override fun onPageStarted(view: WebView, url: String, favicon: android.graphics.Bitmap?) {
                lastGameUrl = bundledGameUrl(url) ?: lastGameUrl
                if (!url.endsWith("/party-modes.html") && !url.contains("/party-modes.html?")) { partyScreenAwake = false; syncScreenAwake() }
            }

            override fun onRenderProcessGone(view: WebView, detail: RenderProcessGoneDetail): Boolean {
                rendererGone = true
                partyScreenAwake = false; syncScreenAwake()
                (view.parent as? android.view.ViewGroup)?.removeView(view)
                view.destroy()
                if (isFinishing || isDestroyed) return true
                val recovery = android.widget.LinearLayout(this@MainActivity).apply {
                    orientation = android.widget.LinearLayout.VERTICAL
                    gravity = android.view.Gravity.CENTER
                    setPadding(32, 32, 32, 32)
                    addView(android.widget.TextView(context).apply {
                        setText(R.string.game_load_failed)
                    })
                    addView(android.widget.Button(context).apply {
                        setText(R.string.game_retry)
                        setOnClickListener { recreate() }
                    })
                    addView(android.widget.Button(context).apply {
                        setText(R.string.games_menu)
                        setOnClickListener { finish() }
                    })
                }
                setContentView(recovery)
                return true
            }

            override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                val uri = request?.url ?: return true
                if (request.isForMainFrame && uri.toString() == "file:///android_asset/index.html" &&
                    view?.url?.substringBefore('?') in setOf(
                        "file:///android_asset/trivia.html",
                        "file:///android_asset/cinema-codewords.html",
                        "file:///android_asset/privacy.html",
                        "file:///android_asset/how-to-play.html",
                        "file:///android_asset/party-modes.html",
                    )) {
                    if (partyScreenAwake) returnToGames() else finish()
                    return true
                }
                if (uri.scheme == "file" && uri.path?.startsWith("/android_asset/") == true) return false
                if (uri.scheme == "https" || uri.scheme == "http") {
                    try { startActivity(Intent(Intent.ACTION_VIEW, uri)) } catch (_: Exception) { }
                }
                return true
            }
        }
        webView.webChromeClient = object : WebChromeClient() {
            override fun onPermissionRequest(request: PermissionRequest) {
                runOnUiThread {
                    if (request.origin.scheme != "file" || !request.resources.contains(PermissionRequest.RESOURCE_AUDIO_CAPTURE)) {
                        request.deny()
                    } else if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
                        request.grant(arrayOf(PermissionRequest.RESOURCE_AUDIO_CAPTURE))
                    } else {
                        pendingMicRequest?.deny()
                        pendingMicRequest = request
                        microphonePermission.launch(Manifest.permission.RECORD_AUDIO)
                    }
                }
            }
            override fun onPermissionRequestCanceled(request: PermissionRequest) {
                if (pendingMicRequest === request) pendingMicRequest = null
            }
            override fun onJsAlert(view: WebView?, url: String?, message: String?, result: JsResult): Boolean {
                AlertDialog.Builder(this@MainActivity)
                    .setTitle(R.string.app_name)
                    .setMessage(message)
                    .setPositiveButton(android.R.string.ok) { _, _ -> result.confirm() }
                    .setOnCancelListener { result.cancel() }
                    .show()
                return true
            }

            override fun onJsConfirm(view: WebView?, url: String?, message: String?, result: JsResult): Boolean {
                AlertDialog.Builder(this@MainActivity)
                    .setTitle(R.string.app_name)
                    .setMessage(message)
                    .setPositiveButton(android.R.string.ok) { _, _ -> result.confirm() }
                    .setNegativeButton(android.R.string.cancel) { _, _ -> result.cancel() }
                    .setOnCancelListener { result.cancel() }
                    .show()
                return true
            }
        }

        val page = intent.getStringExtra("game_page")
            ?.takeIf { it in setOf("index.html", "trivia.html", "cinema-codewords.html", "mystery.html?solo=1", "party-modes.html", "party-modes.html?online=1", "privacy.html", "how-to-play.html") }
            ?: "index.html"
        val restartUrl = bundledGameUrl(savedInstanceState?.getString("last_game_url")) ?: "file:///android_asset/$page"
        val history = savedInstanceState?.getBundle("web_history")
        if (history == null || webView.restoreState(history) == null) webView.loadUrl(restartUrl)

        val root = android.widget.LinearLayout(this).apply {
            orientation = android.widget.LinearLayout.VERTICAL
            setBackgroundColor(0xFF241A30.toInt())
            addView(android.widget.TextView(context).apply {
                setText(R.string.games_back)
                contentDescription = getString(R.string.games)
                setTextColor(0xFFF4C778.toInt())
                textSize = 17f
                gravity = android.view.Gravity.CENTER_VERTICAL
                val inset = (16 * resources.displayMetrics.density).toInt()
                setPadding(inset, 0, inset, 0)
                minHeight = (48 * resources.displayMetrics.density).toInt()
                isFocusable = true
                setBackgroundResource(android.R.drawable.list_selector_background)
                setOnClickListener { returnToGames() }
            }, android.widget.LinearLayout.LayoutParams(-1, -2))
            addView(webView, android.widget.LinearLayout.LayoutParams(-1, 0, 1f))
        }
        ViewCompat.setOnApplyWindowInsetsListener(root) { view, insets ->
            val safeArea = insets.getInsets(
                WindowInsetsCompat.Type.systemBars() or
                    WindowInsetsCompat.Type.displayCutout() or WindowInsetsCompat.Type.ime()
            )
            view.setPadding(safeArea.left, safeArea.top, safeArea.right, safeArea.bottom)
            WindowInsetsCompat.CONSUMED
        }
        setContentView(root)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putString("last_game_url", lastGameUrl)
        if (!rendererGone) outState.putBundle("web_history", Bundle().also { webView.saveState(it) })
        super.onSaveInstanceState(outState)
    }

    private fun returnToGames() {
        if (!::webView.isInitialized || rendererGone) { finish(); return }
        // Reading pages have nothing to lose, so they close without a warning.
        if (webView.url?.substringAfterLast('/')?.substringBefore('?') in setOf("how-to-play.html", "privacy.html")) {
            if (webView.canGoBack()) webView.goBack() else finish()
            return
        }
        // Back closes the help sheet first, before asking about leaving the game.
        webView.evaluateJavascript("Boolean(window.CinemaHelp && window.CinemaHelp.close())") { closed ->
            if (closed != "true" && !isFinishing && !isDestroyed) askToLeaveGame()
        }
    }

    private fun askToLeaveGame() {
        webView.evaluateJavascript("Boolean(window.CinemaGameLifecycle && window.CinemaGameLifecycle.isAuctionActive())") { active ->
            if (active == "true") {
                webView.evaluateJavascript("window.CinemaGameLifecycle.pauseAuction()", null)
                AlertDialog.Builder(this)
                    .setTitle(R.string.leave_auction_title)
                    .setMessage(R.string.leave_auction_message)
                    .setNegativeButton(R.string.stay_in_auction, null)
                    .setPositiveButton(R.string.leave_auction) { _, _ ->
                        webView.evaluateJavascript("window.CinemaGameLifecycle.leaveAuction()") { finish() }
                    }
                    .show()
            } else if (webView.url?.contains("/android_asset/index.html") == false) {
                AlertDialog.Builder(this)
                    .setTitle(if (partyScreenAwake && webView.url?.contains("party-modes.html?online=1") == true) R.string.leave_online_party_title else if (partyScreenAwake) R.string.leave_party_title else R.string.leave_game_title)
                    .setMessage(when {
                        !partyScreenAwake -> R.string.leave_game_message
                        webView.url?.contains("party-modes.html?online=1") == true -> R.string.leave_online_party_message
                        else -> R.string.leave_party_message
                    })
                    .setNegativeButton(R.string.stay_in_game, null)
                    .setPositiveButton(R.string.leave_game) { _, _ -> finish() }
                    .show()
            } else {
                finish()
            }
        }
    }

    override fun onResume() {
        super.onResume(); foreground = true; syncScreenAwake()
        if (!batteryReceiverRegistered) { registerReceiver(batteryReceiver, IntentFilter(Intent.ACTION_BATTERY_CHANGED)); batteryReceiverRegistered = true }
        if (::webView.isInitialized && !rendererGone) { webView.onResume(); webView.evaluateJavascript("window.CinemaAudio && window.CinemaAudio.resume()", null) }
    }
    override fun onPause() {
        foreground = false
        if (batteryReceiverRegistered) { unregisterReceiver(batteryReceiver); batteryReceiverRegistered = false }
        syncScreenAwake()
        speech?.stop()
        if (::webView.isInitialized && !rendererGone) { webView.evaluateJavascript("window.CinemaGameLifecycle && window.CinemaGameLifecycle.pauseAuction(); window.CinemaAudio && window.CinemaAudio.pause()", null); webView.onPause() }
        super.onPause()
    }
    override fun onDestroy() {
        wirelessDialog?.dismiss()
        wifiDirectScan.stop()
        publicTvOutput.release()
        castPicker?.dismiss()
        castRelay.stop()
        castManager?.removeSessionManagerListener(castListener, com.google.android.gms.cast.framework.CastSession::class.java)
        pendingMicRequest?.deny(); pendingMicRequest = null
        speech?.stop(); speech?.shutdown(); speech = null
        localParty?.stop()
        if (::webView.isInitialized && !rendererGone) webView.destroy()
        super.onDestroy()
    }
}
