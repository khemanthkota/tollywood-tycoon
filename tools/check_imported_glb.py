"""Preflight a local, static, self-contained GLB before staging it for studio QA.
Not a sandbox or a native-renderer safety certification. Does not replace shipped models.
"""
import argparse
import json
import math
from pathlib import Path
import struct
import os
import tempfile

MAX_BYTES = 2 * 1024 * 1024
SLOTS = ("backlot", "soundstage", "editing", "recording", "wardrobe", "effects")
JSON = 0x4E4F534A
BIN = 0x004E4942

def require(ok, reason):
    if not ok:
        raise ValueError(reason)

def integer(value, minimum=0):
    return type(value) is int and value >= minimum

def count_array(doc, name, limit):
    result = doc.get(name, [])
    require(isinstance(result, list) and len(result) <= limit, "Invalid or oversized " + name)
    require(all(isinstance(row, dict) for row in result), "Invalid " + name + " entry")
    return result

def no_external(value, depth=0):
    require(depth <= 48, "JSON nesting too deep")
    if isinstance(value, dict):
        for key, child in value.items():
            require(key not in ("uri", "extensions", "extensionsUsed", "extensionsRequired"), "External resources and extensions are not supported")
            no_external(child, depth + 1)
    elif isinstance(value, list):
        for child in value:
            no_external(child, depth + 1)
    elif isinstance(value, float):
        require(math.isfinite(value), "Non-finite value")

def validate(data):
    require(20 <= len(data) <= MAX_BYTES, "GLB must be at most 2 MiB")
    magic, version, length = struct.unpack_from("<4sII", data)
    require(magic == b"glTF" and version == 2 and length == len(data), "Invalid GLB 2.0 header")
    offset, chunks = 12, []
    while offset < len(data):
        require(offset + 8 <= len(data), "Truncated chunk header")
        size, kind = struct.unpack_from("<II", data, offset)
        offset += 8
        require(size % 4 == 0 and offset + size <= len(data), "Invalid chunk size")
        chunks.append((kind, data[offset:offset + size]))
        offset += size
    require([kind for kind, _ in chunks] == [JSON, BIN], "Expected only JSON and embedded BIN chunks")
    doc = json.loads(chunks[0][1].decode("utf-8"))
    require(isinstance(doc, dict) and isinstance(doc.get("asset"), dict) and doc["asset"].get("version") == "2.0", "Invalid glTF document")
    no_external(doc)
    for key in ("animations", "skins", "images", "textures", "cameras"):
        require(not doc.get(key), "Static untextured models only: " + key)
    buffers = count_array(doc, "buffers", 1)
    require(len(buffers) == 1, "Exactly one embedded buffer required")
    buffer_len = buffers[0].get("byteLength")
    require(integer(buffer_len, 1) and 0 <= len(chunks[1][1]) - buffer_len <= 3, "Invalid embedded buffer length")
    views = count_array(doc, "bufferViews", 512)
    for view in views:
        start, size = view.get("byteOffset", 0), view.get("byteLength")
        require(view.get("buffer") == 0 and integer(start) and integer(size, 1) and start + size <= buffer_len, "Buffer view out of range")
        stride = view.get("byteStride")
        require(stride is None or (integer(stride, 4) and stride <= 252 and stride % 4 == 0), "Unsupported byte stride")
    accessors = count_array(doc, "accessors", 512)
    for acc in accessors:
        index, count = acc.get("bufferView"), acc.get("count")
        component = {5120:1,5121:1,5122:2,5123:2,5125:4,5126:4}.get(acc.get("componentType"))
        components = {"SCALAR":1,"VEC2":2,"VEC3":3,"VEC4":4}.get(acc.get("type"))
        require("sparse" not in acc and integer(index) and index < len(views) and integer(count, 1) and count <= 100000 and component and components, "Unsupported accessor")
        view = views[index]
        size = component * components
        start = acc.get("byteOffset", 0)
        stride = view.get("byteStride", size)
        require(integer(start) and stride >= size and (start + view.get("byteOffset", 0)) % component == 0 and start + stride * (count - 1) + size <= view["byteLength"], "Accessor out of range")
    meshes = count_array(doc, "meshes", 128)
    require(bool(meshes), "Model needs at least one mesh")
    primitives = 0
    for mesh in meshes:
        rows = count_array(mesh, "primitives", 128)
        require(bool(rows), "Empty mesh")
        for primitive in rows:
            require(primitive.get("mode", 4) == 4 and not primitive.get("targets"), "Triangles only; no morph targets")
            attrs = primitive.get("attributes")
            require(isinstance(attrs, dict) and "POSITION" in attrs, "Mesh needs positions")
            for index in list(attrs.values()) + ([primitive["indices"]] if "indices" in primitive else []):
                require(integer(index) and index < len(accessors), "Invalid mesh accessor")
            primitives += 1
    require(primitives <= 256, "Too many mesh primitives")
    nodes = count_array(doc, "nodes", 256)
    require(bool(nodes), "Model needs scene nodes")
    # Check all node links and reject cycles, including nodes outside selected scene.
    visiting, visited = set(), set()
    def walk(i):
        require(integer(i) and i < len(nodes), "Invalid node index")
        require(i not in visiting, "Cyclic node graph")
        if i in visited:
            return
        visiting.add(i)
        node = nodes[i]
        if "mesh" in node:
            require(integer(node["mesh"]) and node["mesh"] < len(meshes), "Invalid mesh link")
        children = node.get("children", [])
        require(isinstance(children, list), "Invalid children")
        for child in children:
            walk(child)
        visiting.remove(i)
        visited.add(i)
    for i in range(len(nodes)):
        walk(i)
    scenes = count_array(doc, "scenes", 16)
    selected = doc.get("scene", 0)
    require(integer(selected) and selected < len(scenes), "Invalid active scene")
    for scene in scenes:
        roots = scene.get("nodes", [])
        require(isinstance(roots, list) and roots, "Empty scene")
        for i in roots:
            walk(i)
    return {"bytes": len(data), "meshes": len(meshes), "nodes": len(nodes), "primitives": primitives}

def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("model", type=Path)
    parser.add_argument("--slot", choices=SLOTS, required=True)
    parser.add_argument("--stage", type=Path, help="Optional empty or existing staging directory, not runtime assets")
    args = parser.parse_args()
    with args.model.open("rb") as source:
        data = source.read(MAX_BYTES + 1)
    result = validate(data)
    if args.stage:
        args.stage.mkdir(parents=True, exist_ok=True)
        dest = args.stage / (args.slot + ".glb")
        require(not dest.exists(), "Staging slot already exists; choose an empty folder")
        with tempfile.NamedTemporaryFile(dir=args.stage, delete=False) as tmp:
            tmp.write(data)
            name = tmp.name
        try:
            # No overwrite: stage only under the requested test directory.
            os.link(name, dest)
        finally:
            os.unlink(name)
        result["staged"] = str(dest)
    print(json.dumps(result))

if __name__ == "__main__":
    main()
