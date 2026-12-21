# Studio model staging
Use the independent model preflight before placing new art in a studio scene. Example:
`python3 tools/check_imported_glb.py my-camera.glb --slot soundstage --stage content-packs/models/staging`

The preflight supports static, untextured, embedded GLB 2.0 meshes up to 2 MiB; it rejects external resources, extensions, animation, invalid ranges and cyclic links. It stages a copy without overwriting existing files. Use separate source folders for buildings, film sets and cameras. A successful preflight is not a guarantee of renderer compatibility. Android import and runtime replacement require a separate validated preview pipeline, so no staged files are loaded into gameplay yet.

## On-device preview library (phase 9)
Open Theme → 3D model library. Choose Building, Film set or Camera, then import a GLB from storage. Each category keeps one encrypted model in a separate app-private file. Rotate and tilt the wireframe; replace or remove independently. The much narrower device preview accepts flat static triangle meshes (max 2 MiB, 8,000 triangles), one embedded buffer, FLOAT VEC3 positions and optional unsigned indices, local TRS only. Flatten hierarchies and apply matrix transforms before export. Texture, animation and external resources are unsupported. The offline preflight may accept files that the device preview rejects. No actual studio scene replacement yet. Keep your original GLB files: clearing app data or changing device loses the local encryption key and library.

## Live CPU scene option (phase 10)
After checking your preview, enable Use in gameplay. At most 1,200 triangles per live model; larger models remain preview-only. Building applies to the existing Set Construction workshop exterior (only owned structures are drawn on the campus); Film set replaces shooting scenery; Camera replaces the live shooting camera rig. The scene envelope preserves scale, grounding and existing picking/ownership. Built-in visuals return when toggled off, removed, damaged or oversized; reopen Cinema Empire after changes. Replacing a model turns its live option off for review. No imported GLB is passed to a native renderer.
