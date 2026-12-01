package com.khemanthkota.tollywoodtycoon.empire

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.khemanthkota.tollywoodtycoon.R
import kotlinx.coroutines.launch

internal enum class CelebrityAlbum(val label: String) {
    HEADSHOTS("Headshots"), ACTION("Action"), ROMANCE("Romance"), COMEDY("Comedy"), HISTORICAL("Historical"), SCI_FI("Sci-fi"), DRAMA("Drama"),
    MATURE("Mature portrait"), SENIOR("Senior portrait"), ON_SET("On set"), RED_CARPET("Red carpet"), CANDID("Candid")
}

internal data class CelebrityPhoto(val album: CelebrityAlbum, @DrawableRes val image: Int)

@DrawableRes
internal fun CelebrityProfile.portrait(): Int? = when (talent) {
    Talent.GAUTAM_SIRIGIRI -> R.drawable.empire_portrait_gautam
    Talent.NIKHIL_JALLURI -> R.drawable.empire_portrait_nikhil
    Talent.PARTHIV_ALAPATI -> R.drawable.empire_portrait_parthiv
    Talent.HARSHA_JADAPALLI -> R.drawable.empire_portrait_harsha
    Talent.KARTHIK_YARABATI -> R.drawable.empire_portrait_karthik
    Talent.ANIRUDH_TALASILA -> R.drawable.empire_portrait_anirudh
    Talent.KEERTHI_POLAKI -> R.drawable.empire_portrait_keerthi
    Talent.TARA_KAKINADA -> R.drawable.empire_portrait_tara
    Talent.MANASA_TALAPULA -> R.drawable.empire_portrait_manasa
    Talent.NILA_PERAVALI -> R.drawable.empire_portrait_nila
    Talent.LASYA_PONNURU -> R.drawable.empire_portrait_lasya
    Talent.EESHA_DATTALA -> R.drawable.empire_portrait_eesha
    Talent.RAVI_ANGARAJU -> R.drawable.empire_portrait_ravi
    Talent.DHEERAJ_VENIGALLA -> R.drawable.empire_portrait_dheeraj
    Talent.ISHAAN_BODAPATI -> R.drawable.empire_portrait_ishaan
    Talent.AVANI_MANEPALLI -> R.drawable.empire_portrait_avani
    Talent.SIRI_KOTAGIRI -> R.drawable.empire_portrait_siri
    Talent.DIVYA_RAVURI -> R.drawable.empire_portrait_divya
    Talent.MALINI_DANTULURI -> R.drawable.empire_portrait_malini
    Talent.MAYA_CHAGANTI -> R.drawable.empire_portrait_maya
    Talent.AAROHI_DODDA -> R.drawable.empire_portrait_aarohi
    Talent.ISHITA_YANAMANDRA -> R.drawable.empire_portrait_ishita
    Talent.SANJANA_KOLAKALURI -> R.drawable.empire_portrait_sanjana
    Talent.IRA_PASUMARTI -> R.drawable.empire_portrait_ira
    Talent.NAVEEN_CHERUVU -> R.drawable.empire_portrait_naveen
    Talent.AMAR_KORLAKUNTA -> R.drawable.empire_portrait_amar
    Talent.TARUN_VUDATA -> R.drawable.empire_portrait_tarun
    Talent.NISHANTH_NEREDU -> R.drawable.empire_portrait_nishanth
    Talent.MADHAV_KARAMSETTI -> R.drawable.empire_portrait_madhav
    Talent.SARATH_VELLANKI -> R.drawable.empire_portrait_sarath
    Talent.SRAVYA_GUMMADI -> R.drawable.empire_portrait_sravya
    Talent.KAVYA_PEDDANA -> R.drawable.empire_portrait_kavya
    Talent.VIHAN_RAYAPUDI -> R.drawable.empire_portrait_vihan
    Talent.NEWCOMER -> R.drawable.empire_portrait_aadi
    Talent.ESTABLISHED -> R.drawable.empire_portrait_sahiti
    Talent.STAR -> R.drawable.empire_portrait_rayan
    Talent.ANIKA_VELURI -> R.drawable.empire_portrait_anika
    Talent.DEV_MARLAPUDI -> R.drawable.empire_portrait_dev
    Talent.MEERA_VANAM -> R.drawable.empire_portrait_meera
    Talent.KIRAN_TELAGAM -> R.drawable.empire_portrait_kiran
    null -> when (director) {
        Director.KIRAN_SUDDALA -> R.drawable.empire_portrait_kiran_suddala
        Director.NAVYA_GAJULA -> R.drawable.empire_portrait_navya
        Director.KALYAN_APPIKONDA -> R.drawable.empire_portrait_kalyan
        Director.POOJA_BARRAM -> R.drawable.empire_portrait_pooja
        Director.SURESH_KURAPATI -> R.drawable.empire_portrait_suresh
        Director.DEVI_KATAKAM -> R.drawable.empire_portrait_devi
        Director.GIRI_RAMANENI -> R.drawable.empire_portrait_giri
        Director.SUJATA_MUTYALA -> R.drawable.empire_portrait_sujata
        Director.ANYA_TATINENI -> R.drawable.empire_portrait_anya
        Director.SUMAN_PATURI -> R.drawable.empire_portrait_suman
        Director.DEBUT -> R.drawable.empire_portrait_leela
        Director.EXPERIENCED -> R.drawable.empire_portrait_rohan
        Director.PREMIUM -> R.drawable.empire_portrait_veda
        else -> null
    }
    else -> null
}

private fun CelebrityProfile.agedPortraits(): List<CelebrityPhoto> = when (talent) {
    Talent.NEWCOMER -> listOf(
        CelebrityPhoto(CelebrityAlbum.MATURE, R.drawable.empire_portrait_aadi_mature),
        CelebrityPhoto(CelebrityAlbum.SENIOR, R.drawable.empire_portrait_aadi_senior),
    )
    Talent.ESTABLISHED -> listOf(
        CelebrityPhoto(CelebrityAlbum.MATURE, R.drawable.empire_portrait_sahiti_mature),
        CelebrityPhoto(CelebrityAlbum.SENIOR, R.drawable.empire_portrait_sahiti_senior),
    )
    Talent.SRAVYA_GUMMADI -> listOf(
        CelebrityPhoto(CelebrityAlbum.MATURE, R.drawable.empire_portrait_sravya_mature),
        CelebrityPhoto(CelebrityAlbum.SENIOR, R.drawable.empire_portrait_sravya_senior),
    )
    Talent.VIHAN_RAYAPUDI -> listOf(
        CelebrityPhoto(CelebrityAlbum.MATURE, R.drawable.empire_portrait_vihan_mature),
        CelebrityPhoto(CelebrityAlbum.SENIOR, R.drawable.empire_portrait_vihan_senior),
    )
    else -> emptyList()
}

private fun CelebrityProfile.agedPhotosAt(gameDay: Int): List<CelebrityPhoto> {
    val age = ageAt(gameDay)
    return agedPortraits().filter { age >= if (it.album == CelebrityAlbum.SENIOR) 60 else 45 }
}

internal fun CelebrityProfile.portraitAt(gameDay: Int): Int? =
    agedPhotosAt(gameDay).lastOrNull()?.image ?: portrait()

internal fun CelebrityProfile.galleryAt(gameDay: Int): List<CelebrityPhoto> =
    agedPhotosAt(gameDay).asReversed() + albumPhotos()

internal fun CelebrityProfile.albumPhotos(): List<CelebrityPhoto> = buildList {
    val cover = portrait() ?: return@buildList
    add(CelebrityPhoto(CelebrityAlbum.HEADSHOTS, cover))
    when (talent) {
        Talent.GAUTAM_SIRIGIRI -> add(CelebrityPhoto(CelebrityAlbum.ACTION, R.drawable.empire_gallery_gautam_action))
        Talent.NIKHIL_JALLURI -> add(CelebrityPhoto(CelebrityAlbum.HISTORICAL, R.drawable.empire_gallery_nikhil_historical))
        Talent.PARTHIV_ALAPATI -> add(CelebrityPhoto(CelebrityAlbum.SCI_FI, R.drawable.empire_gallery_parthiv_sci_fi))
        Talent.HARSHA_JADAPALLI -> add(CelebrityPhoto(CelebrityAlbum.RED_CARPET, R.drawable.empire_gallery_harsha_red_carpet))
        Talent.KARTHIK_YARABATI -> add(CelebrityPhoto(CelebrityAlbum.COMEDY, R.drawable.empire_gallery_karthik_comedy))
        Talent.ANIRUDH_TALASILA -> add(CelebrityPhoto(CelebrityAlbum.ROMANCE, R.drawable.empire_gallery_anirudh_romance))
        Talent.NAVEEN_CHERUVU -> add(CelebrityPhoto(CelebrityAlbum.COMEDY, R.drawable.empire_gallery_naveen_comedy))
        Talent.AMAR_KORLAKUNTA -> add(CelebrityPhoto(CelebrityAlbum.ACTION, R.drawable.empire_gallery_amar_action))
        Talent.TARUN_VUDATA -> add(CelebrityPhoto(CelebrityAlbum.HISTORICAL, R.drawable.empire_gallery_tarun_historical))
        Talent.NISHANTH_NEREDU -> add(CelebrityPhoto(CelebrityAlbum.CANDID, R.drawable.empire_gallery_nishanth_candid))
        null -> when (director) {
            Director.GIRI_RAMANENI -> add(CelebrityPhoto(CelebrityAlbum.ON_SET, R.drawable.empire_gallery_giri_on_set))
            Director.SUJATA_MUTYALA -> add(CelebrityPhoto(CelebrityAlbum.RED_CARPET, R.drawable.empire_gallery_sujata_red_carpet))
            else -> Unit
        }
        Talent.SRAVYA_GUMMADI -> {
            add(CelebrityPhoto(CelebrityAlbum.ACTION, R.drawable.empire_gallery_sravya_action))
            add(CelebrityPhoto(CelebrityAlbum.ROMANCE, R.drawable.empire_gallery_sravya_romance))
            add(CelebrityPhoto(CelebrityAlbum.COMEDY, R.drawable.empire_gallery_sravya_comedy))
            add(CelebrityPhoto(CelebrityAlbum.HISTORICAL, R.drawable.empire_gallery_sravya_historical))
            add(CelebrityPhoto(CelebrityAlbum.SCI_FI, R.drawable.empire_gallery_sravya_sci_fi))
            add(CelebrityPhoto(CelebrityAlbum.DRAMA, R.drawable.empire_gallery_sravya_drama))
        }
        Talent.VIHAN_RAYAPUDI -> {
            add(CelebrityPhoto(CelebrityAlbum.ACTION, R.drawable.empire_gallery_vihan_action))
            add(CelebrityPhoto(CelebrityAlbum.ROMANCE, R.drawable.empire_gallery_vihan_romance))
            add(CelebrityPhoto(CelebrityAlbum.COMEDY, R.drawable.empire_gallery_vihan_comedy))
            add(CelebrityPhoto(CelebrityAlbum.HISTORICAL, R.drawable.empire_gallery_vihan_historical))
            add(CelebrityPhoto(CelebrityAlbum.SCI_FI, R.drawable.empire_gallery_vihan_sci_fi))
            add(CelebrityPhoto(CelebrityAlbum.DRAMA, R.drawable.empire_gallery_vihan_drama))
        }
        Talent.NEWCOMER -> {
            add(CelebrityPhoto(CelebrityAlbum.ACTION, R.drawable.empire_gallery_aadi_action))
            add(CelebrityPhoto(CelebrityAlbum.ROMANCE, R.drawable.empire_gallery_aadi_romance))
            add(CelebrityPhoto(CelebrityAlbum.COMEDY, R.drawable.empire_gallery_aadi_comedy))
            add(CelebrityPhoto(CelebrityAlbum.HISTORICAL, R.drawable.empire_gallery_aadi_historical))
            add(CelebrityPhoto(CelebrityAlbum.SCI_FI, R.drawable.empire_gallery_aadi_sci_fi))
        }
        Talent.ESTABLISHED -> {
            add(CelebrityPhoto(CelebrityAlbum.ACTION, R.drawable.empire_gallery_sahiti_action))
            add(CelebrityPhoto(CelebrityAlbum.ROMANCE, R.drawable.empire_gallery_sahiti_romance))
            add(CelebrityPhoto(CelebrityAlbum.COMEDY, R.drawable.empire_gallery_sahiti_comedy))
            add(CelebrityPhoto(CelebrityAlbum.HISTORICAL, R.drawable.empire_gallery_sahiti_historical))
            add(CelebrityPhoto(CelebrityAlbum.SCI_FI, R.drawable.empire_gallery_sahiti_sci_fi))
        }
        else -> Unit
    }
}

internal fun Talent.matchingPremierePhoto(genre: Genre?, historical: Boolean = false, sciFi: Boolean = false): CelebrityPhoto? {
    val album = when {
        sciFi -> CelebrityAlbum.SCI_FI
        historical -> CelebrityAlbum.HISTORICAL
        else -> when (genre) {
            Genre.ACTION -> CelebrityAlbum.ACTION
            Genre.COMEDY -> CelebrityAlbum.COMEDY
            Genre.ROMANCE -> CelebrityAlbum.ROMANCE
            Genre.DRAMA -> CelebrityAlbum.DRAMA
            Genre.THRILLER, null -> return null
        }
    }
    return profile().albumPhotos().firstOrNull { it.album == album }
}

@Composable
internal fun EmpireCelebrityGallery(name: String, photos: List<CelebrityPhoto>, firstPage: Int, onDismiss: () -> Unit) {
    val pager = rememberPagerState(initialPage = firstPage) { photos.size }
    val scope = rememberCoroutineScope()
    val active = photos[pager.currentPage]
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        Surface(Modifier.fillMaxSize(), color = Color.Black, contentColor = Color.White) {
            Column(Modifier.windowInsetsPadding(WindowInsets.safeDrawing).padding(horizontal = 12.dp)) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(name, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                    TextButton(onClick = onDismiss) { Text("Back to profile", color = Color.White) }
                }
                HorizontalPager(
                    state = pager,
                    modifier = Modifier.weight(1f).fillMaxWidth().testTag("celebrity-photo-pager")
                ) { page ->
                    val photo = photos[page]
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Image(
                            painterResource(photo.image),
                            contentDescription = "${photo.album.label} photo of $name",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
                Text(
                    "${active.album.label} · ${pager.currentPage + 1} of ${photos.size}",
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                )
                if (photos.size > 1) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        TextButton(
                            enabled = pager.currentPage > 0,
                            onClick = { scope.launch { pager.animateScrollToPage((pager.currentPage - 1).coerceAtLeast(0)) } }
                        ) { Text("Previous photo", color = if (pager.currentPage > 0) Color.White else Color.LightGray) }
                        TextButton(
                            enabled = pager.currentPage < photos.lastIndex,
                            onClick = { scope.launch { pager.animateScrollToPage((pager.currentPage + 1).coerceAtMost(photos.lastIndex)) } }
                        ) { Text("Next photo", color = if (pager.currentPage < photos.lastIndex) Color.White else Color.LightGray) }
                    }
                }
            }
        }
    }
}
