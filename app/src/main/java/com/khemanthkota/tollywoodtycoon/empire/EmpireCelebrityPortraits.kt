package com.khemanthkota.tollywoodtycoon.empire

import androidx.annotation.DrawableRes
import com.khemanthkota.tollywoodtycoon.R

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

@DrawableRes
internal fun CelebrityProfile.portraitAt(gameDay: Int): Int? {
    val age = ageAt(gameDay)
    if (age < 45) return portrait()

    return when (talent) {
        Talent.NEWCOMER -> if (age >= 60) R.drawable.empire_portrait_aadi_senior else R.drawable.empire_portrait_aadi_mature
        Talent.ESTABLISHED -> if (age >= 60) R.drawable.empire_portrait_sahiti_senior else R.drawable.empire_portrait_sahiti_mature
        Talent.SRAVYA_GUMMADI -> if (age >= 60) R.drawable.empire_portrait_sravya_senior else R.drawable.empire_portrait_sravya_mature
        Talent.VIHAN_RAYAPUDI -> if (age >= 60) R.drawable.empire_portrait_vihan_senior else R.drawable.empire_portrait_vihan_mature
        else -> portrait()
    }
}
