package com.khemanthkota.tollywoodtycoon.content

import org.json.JSONArray
import org.json.JSONObject
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.abs
import kotlin.math.sqrt

/** CPU-only, bounded triangle reader. Never hands untrusted files to a native GLB renderer. */
internal object StaticModelPreview {
    const val MAX_BYTES = 2 * 1024 * 1024
    const val MAX_TRIANGLES = 8_000
    private const val MAX_JSON = 256 * 1024
    data class Mesh(val coordinates: FloatArray) {
        val triangles: Int get() = coordinates.size / 9
    }

    private fun JSONObject.integer(key: String, default: Int? = null): Int {
        if (!has(key) && default != null) return default
        val n = get(key) as? Number ?: error("Expected integer: $key")
        val d = n.toDouble()
        require(d.isFinite() && d >= 0 && d <= Int.MAX_VALUE && d == d.toInt().toDouble()) { "Invalid integer: $key" }
        return d.toInt()
    }
    private fun JSONArray.index(i: Int): Int {
        val n = get(i) as? Number ?: error("Invalid index")
        val d = n.toDouble()
        require(d.isFinite() && d >= 0 && d <= Int.MAX_VALUE && d == d.toInt().toDouble()) { "Invalid index" }
        return d.toInt()
    }
    private fun JSONObject.array(key: String, max: Int): JSONArray {
        val a = getJSONArray(key)
        require(a.length() in 1..max) { "Invalid $key count" }
        return a
    }
    private fun JSONObject.vector(key: String, defaults: DoubleArray): DoubleArray {
        if (!has(key)) return defaults
        val a = getJSONArray(key)
        require(a.length() == defaults.size)
        return DoubleArray(defaults.size) { i ->
            val n = a.get(i) as? Number ?: error("Invalid $key")
            n.toDouble().also { require(it.isFinite() && abs(it) <= 100_000.0) { "Invalid $key value" } }
        }
    }
    // Bound nesting before JSONObject parses, even for deliberately malformed documents.
    private fun checkDepth(text: String) {
        var depth = 0
        var quoted = false
        var escaped = false
        for (c in text) {
            if (quoted) {
                if (escaped) escaped = false
                else if (c == '\\') escaped = true
                else if (c == '"') quoted = false
            } else when (c) {
                '"' -> quoted = true
                '{','[' -> { depth++; require(depth <= 32) { "GLB JSON is too deeply nested" } }
                '}',']' -> { depth--; require(depth >= 0) { "Invalid GLB JSON" } }
            }
        }
        require(depth == 0 && !quoted) { "Invalid GLB JSON" }
    }

    private fun safeJson(value: Any) {
        when (value) {
            is JSONObject -> {
                val keys = value.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    require(key !in setOf("uri", "extensions", "extensionsUsed", "extensionsRequired", "sparse")) { "External resources and extensions are unsupported" }
                    safeJson(value.get(key))
                }
            }
            is JSONArray -> for (i in 0 until value.length()) safeJson(value.get(i))
            is Number -> require(value.toDouble().isFinite()) { "Non-finite JSON value" }
        }
    }

    fun read(raw: ByteArray): Mesh {
        require(raw.size in 28..MAX_BYTES) { "Model must be a GLB of at most 2 MiB" }
        val b = ByteBuffer.wrap(raw).order(ByteOrder.LITTLE_ENDIAN)
        require(b.int == 0x46546c67 && b.int == 2 && b.int == raw.size) { "Expected GLB 2.0" }
        val jsonSize = b.int
        require(b.int == 0x4e4f534a && jsonSize in 4..MAX_JSON && jsonSize % 4 == 0 && jsonSize <= b.remaining()-8) { "Invalid JSON chunk" }
        val jsonBytes = ByteArray(jsonSize).also { b.get(it) }
        val json = jsonBytes.toString(Charsets.UTF_8)
        checkDepth(json)
        val doc = JSONObject(json)
        safeJson(doc)
        require(doc.getJSONObject("asset").optString("version") == "2.0")
        val binSize = b.int
        require(b.int == 0x004e4942 && binSize > 0 && binSize % 4 == 0 && binSize == b.remaining()) { "Expected one embedded BIN chunk" }
        val binStart = b.position()
        for (name in listOf("animations","skins","images","textures","cameras")) {
            require(!doc.has(name) || doc.getJSONArray(name).length() == 0) { "Only static untextured geometry is supported" }
        }
        val buffers = doc.array("buffers",1)
        val length = buffers.getJSONObject(0).integer("byteLength")
        require(length > 0 && binSize-length in 0..3)
        val views = doc.array("bufferViews",512)
        val accessors = doc.array("accessors",512)
        val meshes = doc.array("meshes",128)
        val nodes = doc.array("nodes",256)
        val scenes = doc.array("scenes",16)
        val scene = scenes.getJSONObject(doc.integer("scene",0))
        val roots = scene.array("nodes",256)
        data class Access(val start: Int, val stride: Int, val count: Int, val component: Int)
        fun accessor(index: Int, position: Boolean): Access {
            val a = accessors.getJSONObject(index)
            val view = views.getJSONObject(a.integer("bufferView"))
            require(view.integer("buffer") == 0)
            val start = view.integer("byteOffset",0)
            val size = view.integer("byteLength")
            require(size > 0 && start.toLong()+size <= length)
            val component = a.integer("componentType")
            val sizeOf = if (position) {
                require(component == 5126 && a.getString("type") == "VEC3" && !a.optBoolean("normalized"))
                12
            } else {
                require(a.getString("type") == "SCALAR" && !a.optBoolean("normalized"))
                when (component) { 5121 -> 1; 5123 -> 2; 5125 -> 4; else -> error("Unsupported index type") }
            }
            val stride = view.integer("byteStride",sizeOf)
            val offset = a.integer("byteOffset",0)
            val count = a.integer("count")
            require(count in 1..MAX_TRIANGLES*3 && stride in sizeOf..252 &&
                (start.toLong()+offset) % (if(position) 4 else sizeOf) == 0L &&
                offset.toLong()+stride.toLong()*(count-1)+sizeOf <= size) { "Accessor outside embedded buffer" }
            return Access(binStart+start+offset,stride,count,component)
        }
        // Flat geometry, with local translation/rotation/scale. No executable extensions or hierarchy.
        val visited = mutableSetOf<Int>()
        val coordinates = FloatArray(MAX_TRIANGLES*9)
        var used = 0
        for (r in 0 until roots.length()) {
            val idx = roots.index(r)
            require(visited.add(idx)) { "Duplicate scene node" }
            val node = nodes.getJSONObject(idx)
            require(!node.has("matrix") && (!node.has("children") || node.getJSONArray("children").length() == 0) &&
                !node.has("skin") && !node.has("weights")) { "Flatten hierarchy and matrix transforms before export" }
            if (!node.has("mesh")) continue
            val scale = node.vector("scale",doubleArrayOf(1.0,1.0,1.0))
            val translation = node.vector("translation",doubleArrayOf(0.0,0.0,0.0))
            val q = node.vector("rotation",doubleArrayOf(0.0,0.0,0.0,1.0))
            val norm = sqrt(q.sumOf { it*it })
            require(norm in 0.99..1.01) { "Invalid node rotation" }
            for (i in q.indices) q[i] /= norm
            val primitives = meshes.getJSONObject(node.integer("mesh")).array("primitives",128)
            for (p in 0 until primitives.length()) {
                val primitive = primitives.getJSONObject(p)
                require(primitive.integer("mode",4) == 4 && !primitive.has("targets")) { "Only triangle meshes are supported" }
                val pos = accessor(primitive.getJSONObject("attributes").integer("POSITION"),true)
                val indices = if (primitive.has("indices")) accessor(primitive.integer("indices"),false) else null
                val count = indices?.count ?: pos.count
                require(count % 3 == 0 && used.toLong()+count*3L <= coordinates.size) { "Model exceeds 8,000 triangles" }
                for (i in 0 until count) {
                    val vi = if (indices == null) i else {
                        val address=indices.start+i*indices.stride
                        when(indices.component) {
                            5121 -> b.get(address).toInt() and 255
                            5123 -> b.getShort(address).toInt() and 65535
                            else -> b.getInt(address)
                        }
                    }
                    require(vi in 0 until pos.count) { "Index outside positions" }
                    val a=pos.start+vi*pos.stride
                    val x=b.getFloat(a).toDouble()*scale[0]
                    val y=b.getFloat(a+4).toDouble()*scale[1]
                    val z=b.getFloat(a+8).toDouble()*scale[2]
                    // Unit quaternion rotation.
                    val tx=2*(q[1]*z-q[2]*y); val ty=2*(q[2]*x-q[0]*z); val tz=2*(q[0]*y-q[1]*x)
                    val v=doubleArrayOf(x+q[3]*tx+q[1]*tz-q[2]*ty+translation[0],
                        y+q[3]*ty+q[2]*tx-q[0]*tz+translation[1],
                        z+q[3]*tz+q[0]*ty-q[1]*tx+translation[2])
                    for (value in v) {
                        require(value.isFinite() && abs(value) <= 1_000_000) { "Invalid vertex" }
                        coordinates[used++]=value.toFloat()
                    }
                }
            }
        }
        require(used > 0) { "No previewable triangles" }
        val lo=FloatArray(3){Float.POSITIVE_INFINITY}; val hi=FloatArray(3){Float.NEGATIVE_INFINITY}
        for (i in 0 until used) { val axis=i%3; lo[axis]=minOf(lo[axis],coordinates[i]); hi[axis]=maxOf(hi[axis],coordinates[i]) }
        val span=(0..2).maxOf { hi[it]-lo[it] }
        require(span.isFinite() && span > 1e-6f) { "Empty model bounds" }
        for (i in 0 until used) { val axis=i%3; coordinates[i]=(coordinates[i]-(lo[axis]+hi[axis])/2)/span }
        return Mesh(coordinates.copyOf(used))
    }
}
