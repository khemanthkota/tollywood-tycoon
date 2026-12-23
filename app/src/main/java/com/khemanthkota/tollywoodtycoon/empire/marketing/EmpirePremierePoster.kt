package com.khemanthkota.tollywoodtycoon.empire

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.khemanthkota.tollywoodtycoon.R

@Composable
internal fun EmpirePremierePoster(film: FilmResult) {
    val backdrop = remember(film.posterGenre, film.posterStory, film.posterPremise, film.genre) { film.posterBackdrop() }
    val artwork = when (backdrop) {
        EmpirePosterBackdrop.CITY -> R.drawable.empire_poster_city
        EmpirePosterBackdrop.MARKET -> R.drawable.empire_poster_market
        EmpirePosterBackdrop.COUNTRYSIDE -> null
        EmpirePosterBackdrop.ORBIT -> R.drawable.empire_poster_orbit
        EmpirePosterBackdrop.PERIOD -> R.drawable.empire_poster_period
    }
    val credits = film.credits
    val leads = remember(credits) { listOfNotNull(credits?.leadActor, credits?.leadActress).distinct().map { it.profile() } }
    Box(
        Modifier.fillMaxWidth().heightIn(min = if (leads.isEmpty()) 170.dp else 220.dp).clip(RoundedCornerShape(12.dp)),
        contentAlignment = Alignment.BottomCenter,
    ) {
        if (artwork == null) {
            Canvas(Modifier.matchParentSize()) {
                drawRect(Brush.verticalGradient(listOf(Color(0xFF596D8B), Color(0xFFE8AA80), Color(0xFF496B7B))))
                val hills = Path().apply {
                    moveTo(0f, size.height * .70f)
                    lineTo(size.width * .24f, size.height * .36f)
                    lineTo(size.width * .52f, size.height * .62f)
                    lineTo(size.width * .73f, size.height * .37f)
                    lineTo(size.width, size.height * .54f)
                    lineTo(size.width, size.height)
                    lineTo(0f, size.height)
                    close()
                }
                drawPath(hills, Color(0xFF253C48))
            }
        } else {
            Image(painterResource(artwork), contentDescription = null,
                modifier = Modifier.matchParentSize(), contentScale = ContentScale.Crop)
        }
        Box(Modifier.matchParentSize().background(
            Brush.verticalGradient(listOf(Color(0x55100E19), Color(0xB5100E19), Color(0xFF100E19)))
        ))
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            if (leads.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    leads.forEachIndexed { index, profile ->
                        PosterLead(profile, film.actualReleaseDay,
                            Modifier.weight(1f, fill = false).widthIn(max = 112.dp),
                            index)
                    }
                }
            }
            Text(film.studioIdentity.name, color = Color(0xFFFFE5BE),
                style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center,
                maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(film.title, color = Color.White, fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center,
                maxLines = 2, overflow = TextOverflow.Ellipsis)
            credits?.let {
                Text("Directed by ${it.director.displayName}", color = Color(0xFFFFE5BE),
                    style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.Center,
                    maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            film.posterStory?.takeIf { it.title != film.title }?.let { story ->
                Text("Based on ${story.title}", color = Color.White, style = MaterialTheme.typography.labelSmall,
                    textAlign = TextAlign.Center, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun PosterLead(profile: CelebrityProfile, releaseDay: Int, modifier: Modifier, index: Int) {
    val artwork = remember(profile, releaseDay) { profile.portraitAt(releaseDay) }
    val custom = rememberCustomPortrait(profile)
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        val frame = Modifier.widthIn(max = 86.dp).fillMaxWidth().height(88.dp)
            .clip(RoundedCornerShape(8.dp)).testTag("poster-lead-portrait-$index")
        if (custom != null) Image(custom, contentDescription = null, modifier = frame, contentScale = ContentScale.Crop)
        else artwork?.let { resource ->
            Image(painterResource(resource), contentDescription = null, modifier = frame, contentScale = ContentScale.Crop)
        }
        Text(profile.name, color = Color.White, style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center,
            maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}
