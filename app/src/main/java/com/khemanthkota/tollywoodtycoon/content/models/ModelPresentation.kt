package com.khemanthkota.tollywoodtycoon.content

import android.content.Context
import androidx.compose.runtime.compositionLocalOf

/** Only opt-in, bounded, validated meshes may be used in the CPU-rendered game scenes. */
internal object ModelPresentation {
    const val MAX_LIVE_TRIANGLES = 1_200
    fun eligible(mesh: StaticModelPreview.Mesh) = mesh.triangles in 1..MAX_LIVE_TRIANGLES
    fun target(slot: ModelSlot): String = when (slot) {
        ModelSlot.BUILDING -> "Set Construction workshop exterior"
        ModelSlot.FILM_SET -> "Shooting stage scenery"
        ModelSlot.CAMERA -> "Shooting stage camera rig"
    }
    fun isEnabled(context: Context, slot: ModelSlot) =
        context.getSharedPreferences("cinema_model_presentation", Context.MODE_PRIVATE).getBoolean(slot.fileId,false)
    fun setEnabled(context: Context, slot: ModelSlot, enabled: Boolean) {
        check(context.getSharedPreferences("cinema_model_presentation", Context.MODE_PRIVATE).edit()
            .putBoolean(slot.fileId,enabled).commit()) { "Could not update model preference" }
    }
    fun load(context: Context): Map<ModelSlot, StaticModelPreview.Mesh> {
        return load(ModelPreviewStore(context)) { isEnabled(context,it) }
    }
    fun load(store:ModelPreviewStore, enabled:(ModelSlot)->Boolean): Map<ModelSlot,StaticModelPreview.Mesh> =
        ModelSlot.entries.mapNotNull { slot ->
            if (!enabled(slot)) null else
                runCatching { store.load(slot) }.getOrNull()?.takeIf(::eligible)?.let { slot to it }
        }.toMap()
}

internal val LocalModelPresentation = compositionLocalOf<Map<ModelSlot,StaticModelPreview.Mesh>> { emptyMap() }
