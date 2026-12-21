# Presentation artwork uploads

Import a JSON pack through Theme → Content packs. Use a standard base64 PNG, JPEG or WebP (no data URI) for each image. The decoded image must be at most 768 KiB and up to 2048 × 2048. The combined imported content remains limited to 5 MiB. No actual model, ownership, pricing, equipment or production rules are changed.

Supported artwork IDs:
- Building previews in studio district details: building:SOUNDSTAGE, building:CAMERA, building:SOUND, building:OFFICE, building:COSTUME, building:EDITING, building:RELEASE.
- Equipment previews in Asset marketplace: asset:digital4k, asset:largeformat, asset:ledstage, etc. Use actual existing technology IDs in EmpireAssetCatalog / EmpireTechnologyRoadmap.
- Production stage backgrounds: stage:planning, stage:shooting, stage:editing, stage:premiere.

Format: `{"formatVersion":1,"id":"studio-art","name":"Studio art","artwork":[{"id":"asset:digital4k","image":"BASE64_IMAGE_HERE"}]}`. Replace the placeholder with your own authorized image before import.

Artwork is two-dimensional presentation only. 3D meshes use the separate limited [model library](../models/README.md); textures are not supported.
