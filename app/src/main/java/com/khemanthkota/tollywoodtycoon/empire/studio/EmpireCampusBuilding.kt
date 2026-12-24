package com.khemanthkota.tollywoodtycoon.empire

internal enum class EmpireCampusBuilding(val label: String, val title: String, val x: Float, val y: Float, val crafts: Set<FilmCraft>) {
    SOUNDSTAGE("Soundstage", "Soundstage & set workshop", .25f, .20f, setOf(FilmCraft.ART_DIRECTION, FilmCraft.ACTING, FilmCraft.STUNTS, FilmCraft.CHOREOGRAPHY, FilmCraft.SET_CONSTRUCTION, FilmCraft.PROPS, FilmCraft.PRACTICAL_EFFECTS)),
    CAMERA("Camera", "Camera & lighting", .75f, .20f, setOf(FilmCraft.CINEMATOGRAPHY, FilmCraft.CAMERA_OPERATIONS, FilmCraft.LIGHTING)),
    SOUND("Sound", "Sound & music studio", .17f, .48f, setOf(FilmCraft.PRODUCTION_SOUND, FilmCraft.MUSIC, FilmCraft.SOUND_DESIGN, FilmCraft.DUBBING, FilmCraft.SINGING)),
    OFFICE("Office", "Director & production office", .50f, .48f, setOf(FilmCraft.WRITING, FilmCraft.DIRECTION, FilmCraft.CASTING, FilmCraft.PRODUCTION_MANAGEMENT, FilmCraft.LOCATION, FilmCraft.TRANSPORTATION)),
    COSTUME("Costume", "Costume & makeup", .83f, .48f, setOf(FilmCraft.COSTUME, FilmCraft.MAKEUP, FilmCraft.HAIR_STYLING)),
    EDITING("Editing", "Editing & VFX", .25f, .76f, setOf(FilmCraft.EDITING, FilmCraft.VISUAL_EFFECTS, FilmCraft.COLOR_GRADING)),
    RELEASE("Release", "Publicity & distribution", .75f, .76f, setOf(FilmCraft.PUBLICITY, FilmCraft.DISTRIBUTION));
}

internal val FilmCraft.campusBuilding: EmpireCampusBuilding get() = EmpireCampusBuilding.entries.first { this in it.crafts }
