# Studio model staging
Use the independent model preflight before placing new art in a studio scene. Example:
`python3 tools/check_imported_glb.py my-camera.glb --slot soundstage --stage content-packs/models/staging`

The preflight supports static, untextured, embedded GLB 2.0 meshes up to 2 MiB; it rejects external resources, extensions, animation, invalid ranges and cyclic links. It stages a copy without overwriting existing files. Use separate source folders for buildings, film sets and cameras. A successful preflight is not a guarantee of renderer compatibility. Android import and runtime replacement require a separate validated preview pipeline, so no staged files are loaded into gameplay yet.
