package com.khemanthkota.tollywoodtycoon.empire

fun Talent.ageAt(gameDay: Int): Int = ageInCareerYear(careerYear(gameDay))

fun Talent.ageInCareerYear(year: Int): Int {
    val startingAge = when (this) {
        Talent.NAVEEN_CHERUVU -> 27
        Talent.AMAR_KORLAKUNTA -> 29
        Talent.TARUN_VUDATA -> 28
        Talent.NISHANTH_NEREDU -> 26
        Talent.GAUTAM_SIRIGIRI -> 32
        Talent.NIKHIL_JALLURI -> 33
        Talent.PARTHIV_ALAPATI -> 28
        Talent.HARSHA_JADAPALLI -> 32
        Talent.KARTHIK_YARABATI -> 30
        Talent.ANIRUDH_TALASILA -> 27
        Talent.KEERTHI_POLAKI -> 26
        Talent.TARA_KAKINADA -> 30
        Talent.MANASA_TALAPULA -> 32
        Talent.NILA_PERAVALI -> 37
        Talent.LASYA_PONNURU -> 33
        Talent.EESHA_DATTALA -> 28
        Talent.RAVI_ANGARAJU -> 29
        Talent.DHEERAJ_VENIGALLA -> 27
        Talent.ISHAAN_BODAPATI -> 26
        Talent.AVANI_MANEPALLI -> 24
        Talent.SIRI_KOTAGIRI -> 26
        Talent.IRA_PASUMARTI -> 29
        Talent.DIVYA_RAVURI -> 30
        Talent.MALINI_DANTULURI -> 29
        Talent.MAYA_CHAGANTI -> 33
        Talent.AAROHI_DODDA -> 27
        Talent.ISHITA_YANAMANDRA -> 32
        Talent.SANJANA_KOLAKALURI -> 35
        Talent.STAR -> 49
        else -> when {
            debutYear == 0 && requiredFilms > 0 && Math.floorMod(displayName.hashCode(), 7) == 0 ->
                60 + Math.floorMod(displayName.hashCode(), 5)
            debutYear > 0 && Math.floorMod(displayName.hashCode(), 5) == 0 ->
                39 + Math.floorMod(displayName.hashCode(), 8)
            else -> 22 + Math.floorMod(displayName.hashCode(), 13)
        }
    }
    return startingAge + (year - debutYear).coerceAtLeast(0)
}

fun Director.ageAt(gameDay: Int): Int = ageInCareerYear(careerYear(gameDay))

fun Director.ageInCareerYear(year: Int): Int = when (this) {
    Director.KIRAN_SUDDALA -> 34
    Director.NAVYA_GAJULA -> 35
    Director.KALYAN_APPIKONDA -> 40
    Director.POOJA_BARRAM -> 36
    Director.SURESH_KURAPATI -> 39
    Director.DEVI_KATAKAM -> 32
    Director.GIRI_RAMANENI -> 33
    Director.SUJATA_MUTYALA -> 35
    else -> 30 + Math.floorMod(displayName.hashCode(), 13)
} + (year - debutYear).coerceAtLeast(0)

