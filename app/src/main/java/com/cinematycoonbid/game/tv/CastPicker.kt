package com.cinematycoonbid.game

import android.app.Activity
import android.app.AlertDialog
import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Handler
import android.os.Looper
import android.widget.ArrayAdapter
import android.widget.LinearLayout
import android.widget.ListView
import android.widget.TextView
import androidx.mediarouter.media.MediaRouteSelector
import androidx.mediarouter.media.MediaRouter
import com.google.android.gms.cast.CastMediaControlIntent

internal object CastPickerStatus {
    /** What to tell the host. [others] are Cast TVs on this Wi-Fi that Google does not let open this game. */
    fun text(ready: Int, others: List<String>, vpn: Boolean, searchedLong: Boolean): String = when {
        ready > 0 -> "Choose your TV."
        others.isNotEmpty() -> "Found ${others.joinToString()}, but Google Cast cannot open this game on it yet. Use Smart View or the TV link instead."
        vpn -> "A VPN is on, and it can hide your TV. Turn it off, or use the TV link."
        searchedLong -> "No Cast TV found. Check that the TV is on and on the same Wi-Fi. Many TVs do not have Google Cast: use Smart View or the TV link instead."
        else -> "Searching for Cast TVs…"
    }
}

internal object VpnCheck {
    fun isOn(context: Context): Boolean = runCatching {
        val manager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        manager.getNetworkCapabilities(manager.activeNetwork)?.hasTransport(NetworkCapabilities.TRANSPORT_VPN) == true
    }.getOrDefault(false)
}

/** Lists Cast TVs that can open the game, and always offers the two ways that work without Cast. */
internal object CastPicker {
    private const val LONG_SEARCH_MS = 10_000L

    fun show(activity: Activity, receiverId: String, smartView: () -> Unit, copyLink: () -> Unit, closed: (AlertDialog) -> Unit): AlertDialog {
        val game = MediaRouteSelector.Builder().addControlCategory(CastMediaControlIntent.categoryForCast(receiverId)).build()
        val anyCast = MediaRouteSelector.Builder()
            .addControlCategory(CastMediaControlIntent.categoryForCast(CastMediaControlIntent.DEFAULT_MEDIA_RECEIVER_APPLICATION_ID)).build()
        val both = MediaRouteSelector.Builder().addSelector(game).addSelector(anyCast).build()
        val router = MediaRouter.getInstance(activity)
        val routes = mutableListOf<MediaRouter.RouteInfo>()
        val adapter = ArrayAdapter<String>(activity, android.R.layout.simple_list_item_1)
        val status = TextView(activity).apply { textSize = 16f }
        val list = ListView(activity).apply { this.adapter = adapter }
        val space = (20 * activity.resources.displayMetrics.density).toInt()
        val dialog = AlertDialog.Builder(activity).setTitle("Google Cast")
            .setView(LinearLayout(activity).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(space, space / 2, space, 0)
                addView(status)
                addView(list)
            })
            .setPositiveButton("Smart View") { _, _ -> smartView() }
            .setNeutralButton("Copy TV link") { _, _ -> copyLink() }
            .setNegativeButton("Close", null).create()
        var searchedLong = false
        fun refresh() {
            val available = router.routes.filter { it.isEnabled && !it.isDefault }
            routes.clear()
            routes.addAll(available.filter { it.matchesSelector(game) })
            adapter.clear()
            adapter.addAll(routes.map { it.name })
            val others = available.filter { it !in routes && it.matchesSelector(anyCast) }.map { it.name }.distinct()
            status.text = CastPickerStatus.text(routes.size, others, VpnCheck.isOn(activity), searchedLong)
        }
        list.setOnItemClickListener { _, _, index, _ ->
            routes.getOrNull(index)?.let { router.selectRoute(it) }
            dialog.dismiss()
        }
        val callback = object : MediaRouter.Callback() {
            override fun onRouteAdded(router: MediaRouter, route: MediaRouter.RouteInfo) = refresh()
            override fun onRouteRemoved(router: MediaRouter, route: MediaRouter.RouteInfo) = refresh()
            override fun onRouteChanged(router: MediaRouter, route: MediaRouter.RouteInfo) = refresh()
        }
        val timer = Handler(Looper.getMainLooper())
        dialog.setOnDismissListener {
            timer.removeCallbacksAndMessages(null)
            router.removeCallback(callback)
            closed(dialog)
        }
        dialog.show()
        try {
            router.addCallback(both, callback, MediaRouter.CALLBACK_FLAG_PERFORM_ACTIVE_SCAN)
            refresh()
        } catch (e: Exception) {
            dialog.dismiss()
            throw e
        }
        timer.postDelayed({ searchedLong = true; refresh() }, LONG_SEARCH_MS)
        return dialog
    }
}
