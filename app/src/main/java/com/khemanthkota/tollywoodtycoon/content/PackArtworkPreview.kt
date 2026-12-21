package com.khemanthkota.tollywoodtycoon.content

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp

/** Optional preview only. No changes to the represented facility or equipment. */
@Composable
internal fun PackArtworkPreview(id: String, description: String) {
    val image = rememberPackImage(LocalContentPack.current?.artwork?.get(id), 768)
    if (image != null) Image(image, contentDescription = description,
        modifier = Modifier.fillMaxWidth().heightIn(max = 150.dp), contentScale = ContentScale.Fit)
}
