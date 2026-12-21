# Built-in artwork

The categories below are independent source roots for artwork. Android combines the `res/` roots during builds, so existing `R.drawable.*` names stay unchanged. Replace an image with another authorized image of the same resource name and qualifier to avoid changing references; build and validate afterward.

- `characters/actors/`, `characters/actresses/`, `characters/directors/`: existing portraits, including age variants.
- `buildings/`: existing campus artwork and materials.
- `film-sets/stage-art/`: existing planning, shooting, editing and premiere scene artwork.
- `film-sets/designs/`, `cameras/`, `equipment/`, `theaters/`: reserved for future dedicated visuals. Current procedural/engine-defined designs remain where they are; no pictures were generated.
- `posters/`: existing film posters.
- `themes/default/`: built-in launcher and game tile artwork.
- `audio/`, `animations/`: reserved for future file assets; current synthesized audio and coded animations remain in their respective controllers.
- `../assets/models/studio/`: existing backlot, soundstage and editing GLB models.

Seasonal import packs live under `content-packs/themes/` at repository root. The native Content Manager supports launcher themes, existing profile presentation and supported building/equipment/stage artwork overrides; the separate model library supports limited GLB previews and optional CPU scene visuals. Other categories need explicit import/rendering adapters before they can be changed without rebuilding the APK. These are source folders, not runtime upload support for everything. Keep the application icon and Android OS resources in `../res/`. Maintain `catalog.json` when adding or renaming built-in assets. No engine prices, ratings, IDs, save schemas or gameplay logic change here.
