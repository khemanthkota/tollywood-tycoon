package com.khemanthkota.tollywoodtycoon

import android.os.Build
import android.view.Window
import androidx.core.view.WindowCompat

internal fun Window.useCinemaEdgeToEdge() {
    // Android 15 and later already enforce edge-to-edge for this app's target SDK.
    if (Build.VERSION.SDK_INT < 35) WindowCompat.setDecorFitsSystemWindows(this, false)
}
