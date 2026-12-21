package com.example.game

import android.content.res.AssetManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.opengl.GLES20
import android.opengl.GLUtils
import android.opengl.Matrix
import org.json.JSONObject
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.FutureTask
import kotlin.math.roundToLong
import kotlin.math.sqrt

/**
 * Static glTF 2.0 binary (.glb) loader & renderer for rigid props such as `assets/daggers.glb`.
 *
 * Computes smooth spatially welded vertex normals when the GLB omits a NORMAL attribute,
 * shifts the mesh origin to the requested grip pivot along Z, and uploads immutable
 * GL_STATIC_DRAW VBO/EBO buffers plus an embedded mipmapped baseColorTexture.
 */
class GlbPropModel private constructor(
    private val data: ParsedPropData
) {
    class ParsedPropData(
        val indexCount: Int,
        val triangleCount: Int,
        val interleavedVerts: FloatArray,
        val indices: ShortArray,
        val textureBitmap: Bitmap?
    )

    private val vboId: Int
    private val eboId: Int
    val textureId: Int
    val triangleCount: Int = data.triangleCount

    init {
        val vboBb = ByteBuffer.allocateDirect(data.interleavedVerts.size * 4).order(ByteOrder.nativeOrder())
        val vboBuf = vboBb.asFloatBuffer()
        vboBuf.put(data.interleavedVerts)
        vboBuf.position(0)

        val eboBb = ByteBuffer.allocateDirect(data.indices.size * 2).order(ByteOrder.nativeOrder())
        val eboBuf = eboBb.asShortBuffer()
        eboBuf.put(data.indices)
        eboBuf.position(0)

        val ids = IntArray(2)
        GLES20.glGenBuffers(2, ids, 0)
        vboId = ids[0]
        eboId = ids[1]

        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, vboId)
        GLES20.glBufferData(GLES20.GL_ARRAY_BUFFER, data.interleavedVerts.size * 4, vboBuf, GLES20.GL_STATIC_DRAW)
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)

        GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, eboId)
        GLES20.glBufferData(GLES20.GL_ELEMENT_ARRAY_BUFFER, data.indices.size * 2, eboBuf, GLES20.GL_STATIC_DRAW)
        GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, 0)

        textureId = uploadTexture(data.textureBitmap)
        data.textureBitmap?.recycle()
    }

    fun drawLit(
        shaders: GlShaders,
        modelMat: FloatArray,
        vpMat: FloatArray,
        mvpScratch: FloatArray,
        tint: FloatArray,
        emissive: FloatArray,
        specular: Float
    ) {
        shaders.useLit()
        Matrix.multiplyMM(mvpScratch, 0, vpMat, 0, modelMat, 0)
        GLES20.glUniformMatrix4fv(shaders.litMvpLoc, 1, false, mvpScratch, 0)
        GLES20.glUniformMatrix4fv(shaders.litModelLoc, 1, false, modelMat, 0)
        GLES20.glUniform4fv(shaders.litColorLoc, 1, tint, 0)
        if (textureId != 0) {
            shaders.bindTexture0(textureId)
            GLES20.glUniform1f(shaders.litUseTexLoc, 1f)
        } else {
            GLES20.glUniform1f(shaders.litUseTexLoc, 0f)
        }
        GLES20.glUniform2f(shaders.litUvScaleLoc, 1f, 1f)
        GLES20.glUniform3fv(shaders.litEmissiveLoc, 1, emissive, 0)
        GLES20.glUniform1f(shaders.litSpecularLoc, specular)
        shaders.drawIndexedLit(vboId, eboId, data.indexCount)
    }

    companion object {
        const val DAGGER_ASSET = "daggers.glb"
        // Measured grip midpoint in daggers.glb local Z (blade tip=-0.501, guard=+0.11, grip=+0.17..+0.43, pommel=+0.50)
        private const val DAGGER_GRIP_PIVOT_Z = 0.30f

        fun startPreloadAsync(
            assets: AssetManager,
            fileName: String = DAGGER_ASSET,
            pivotZ: Float = DAGGER_GRIP_PIVOT_Z
        ): FutureTask<ParsedPropData?> {
            val task = FutureTask<ParsedPropData?> {
                try {
                    parseFromAssets(assets, fileName, pivotZ)
                } catch (_: Throwable) {
                    null
                }
            }
            Thread(task, "ShadeStep-PropLoad").apply {
                isDaemon = true
                priority = Thread.NORM_PRIORITY - 1
                start()
            }
            return task
        }

        fun fromParsed(parsed: ParsedPropData): GlbPropModel = GlbPropModel(parsed)

        private fun parseFromAssets(
            assets: AssetManager,
            fileName: String,
            pivotZ: Float
        ): ParsedPropData {
            val bytes = assets.open(fileName).use { it.readBytes() }
            val bb = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
            require(bb.getInt(0) == 0x46546C67 && bb.getInt(4) == 2) { "Invalid GLB header" }

            var jsonRoot: JSONObject? = null
            var binStart = 0
            var binLength = 0
            var offset = 12
            while (offset + 8 <= bytes.size) {
                val chunkLen = bb.getInt(offset)
                val chunkType = bb.getInt(offset + 4)
                val payload = offset + 8
                if (chunkType == 0x4E4F534A) { // JSON
                    jsonRoot = JSONObject(String(bytes, payload, chunkLen, Charsets.UTF_8))
                } else if (chunkType == 0x004E4942) { // BIN
                    binStart = payload
                    binLength = chunkLen
                }
                offset = payload + chunkLen
            }

            val root = requireNotNull(jsonRoot) { "GLB missing JSON chunk" }
            require(binLength > 0) { "GLB missing BIN chunk" }
            val bufferViews = root.getJSONArray("bufferViews")
            val accessors = root.getJSONArray("accessors")
            val prim = root.getJSONArray("meshes").getJSONObject(0).getJSONArray("primitives").getJSONObject(0)
            val attrs = prim.getJSONObject("attributes")

            // Read positions and shift pivotZ -> 0
            val posAcc = accessors.getJSONObject(attrs.getInt("POSITION"))
            val posBv = bufferViews.getJSONObject(posAcc.getInt("bufferView"))
            val posCount = posAcc.getInt("count")
            val posStride = posBv.optInt("byteStride", 12).takeIf { it > 0 } ?: 12
            val posBase = binStart + posBv.optInt("byteOffset", 0) + posAcc.optInt("byteOffset", 0)
            val pos = FloatArray(posCount * 3)
            for (i in 0 until posCount) {
                val o = posBase + i * posStride
                pos[i * 3] = bb.getFloat(o)
                pos[i * 3 + 1] = bb.getFloat(o + 4)
                pos[i * 3 + 2] = bb.getFloat(o + 8) - pivotZ
            }

            // Read UVs (if present)
            val uvs = FloatArray(posCount * 2)
            if (attrs.has("TEXCOORD_0")) {
                val uvAcc = accessors.getJSONObject(attrs.getInt("TEXCOORD_0"))
                val uvBv = bufferViews.getJSONObject(uvAcc.getInt("bufferView"))
                val uvStride = uvBv.optInt("byteStride", 8).takeIf { it > 0 } ?: 8
                val uvBase = binStart + uvBv.optInt("byteOffset", 0) + uvAcc.optInt("byteOffset", 0)
                for (i in 0 until posCount) {
                    val o = uvBase + i * uvStride
                    uvs[i * 2] = bb.getFloat(o)
                    uvs[i * 2 + 1] = bb.getFloat(o + 4)
                }
            }

            // Read indices (supports UNSIGNED_INT & UNSIGNED_SHORT)
            val idxAcc = accessors.getJSONObject(prim.getInt("indices"))
            val idxBv = bufferViews.getJSONObject(idxAcc.getInt("bufferView"))
            val idxCount = idxAcc.getInt("count")
            val idxCompType = idxAcc.getInt("componentType")
            val idxBase = binStart + idxBv.optInt("byteOffset", 0) + idxAcc.optInt("byteOffset", 0)
            val indices = ShortArray(idxCount)
            when (idxCompType) {
                5125 -> for (i in 0 until idxCount) indices[i] = bb.getInt(idxBase + i * 4).toShort()
                5123 -> for (i in 0 until idxCount) indices[i] = bb.getShort(idxBase + i * 2)
                5121 -> for (i in 0 until idxCount) indices[i] = (bytes[idxBase + i].toInt() and 0xFF).toShort()
                else -> error("Unsupported index componentType: $idxCompType")
            }

            // Smooth spatially welded normals (since daggers.glb has no NORMAL attribute)
            val normals = FloatArray(posCount * 3)
            if (attrs.has("NORMAL")) {
                val nAcc = accessors.getJSONObject(attrs.getInt("NORMAL"))
                val nBv = bufferViews.getJSONObject(nAcc.getInt("bufferView"))
                val nStride = nBv.optInt("byteStride", 12).takeIf { it > 0 } ?: 12
                val nBase = binStart + nBv.optInt("byteOffset", 0) + nAcc.optInt("byteOffset", 0)
                for (i in 0 until posCount) {
                    val o = nBase + i * nStride
                    normals[i * 3] = bb.getFloat(o)
                    normals[i * 3 + 1] = bb.getFloat(o + 4)
                    normals[i * 3 + 2] = bb.getFloat(o + 8)
                }
            } else {
                val weldAccum = HashMap<Long, FloatArray>(posCount)
                fun keyOf(x: Float, y: Float, z: Float): Long {
                    val qx = (x * 4000f).roundToLong() and 0x1FFFFFL
                    val qy = (y * 4000f).roundToLong() and 0x1FFFFFL
                    val qz = (z * 4000f).roundToLong() and 0x1FFFFFL
                    return (qx shl 42) or (qy shl 21) or qz
                }
                for (t in 0 until idxCount step 3) {
                    val i0 = indices[t].toInt() and 0xFFFF
                    val i1 = indices[t + 1].toInt() and 0xFFFF
                    val i2 = indices[t + 2].toInt() and 0xFFFF
                    val ax = pos[i0 * 3]; val ay = pos[i0 * 3 + 1]; val az = pos[i0 * 3 + 2]
                    val e1x = pos[i1 * 3] - ax; val e1y = pos[i1 * 3 + 1] - ay; val e1z = pos[i1 * 3 + 2] - az
                    val e2x = pos[i2 * 3] - ax; val e2y = pos[i2 * 3 + 1] - ay; val e2z = pos[i2 * 3 + 2] - az
                    val nx = e1y * e2z - e1z * e2y
                    val ny = e1z * e2x - e1x * e2z
                    val nz = e1x * e2y - e1y * e2x
                    for (vi in intArrayOf(i0, i1, i2)) {
                        val k = keyOf(pos[vi * 3], pos[vi * 3 + 1], pos[vi * 3 + 2])
                        val acc = weldAccum.getOrPut(k) { FloatArray(3) }
                        acc[0] += nx; acc[1] += ny; acc[2] += nz
                    }
                }
                for (i in 0 until posCount) {
                    val acc = weldAccum[keyOf(pos[i * 3], pos[i * 3 + 1], pos[i * 3 + 2])]
                    if (acc != null) {
                        val len = sqrt(acc[0] * acc[0] + acc[1] * acc[1] + acc[2] * acc[2])
                        if (len > 1e-6f) {
                            normals[i * 3] = acc[0] / len
                            normals[i * 3 + 1] = acc[1] / len
                            normals[i * 3 + 2] = acc[2] / len
                        } else {
                            normals[i * 3 + 1] = 1f
                        }
                    } else {
                        normals[i * 3 + 1] = 1f
                    }
                }
            }

            // Interleave (x,y,z,nx,ny,nz,u,v)
            val interleaved = FloatArray(posCount * 8)
            for (i in 0 until posCount) {
                val o = i * 8
                interleaved[o] = pos[i * 3]
                interleaved[o + 1] = pos[i * 3 + 1]
                interleaved[o + 2] = pos[i * 3 + 2]
                interleaved[o + 3] = normals[i * 3]
                interleaved[o + 4] = normals[i * 3 + 1]
                interleaved[o + 5] = normals[i * 3 + 2]
                interleaved[o + 6] = uvs[i * 2]
                interleaved[o + 7] = uvs[i * 2 + 1]
            }

            // Decode embedded baseColorTexture PNG/JPEG
            var bmp: Bitmap? = null
            if (root.has("images") && root.getJSONArray("images").length() > 0) {
                val imgObj = root.getJSONArray("images").getJSONObject(0)
                if (imgObj.has("bufferView")) {
                    val imgBv = bufferViews.getJSONObject(imgObj.getInt("bufferView"))
                    val imgOff = binStart + imgBv.optInt("byteOffset", 0)
                    val imgLen = imgBv.getInt("byteLength")
                    val opts = BitmapFactory.Options().apply {
                        inPreferredConfig = Bitmap.Config.ARGB_8888
                        inSampleSize = 2 // 512x512 crisp & fast for a 36-44cm dagger prop
                    }
                    bmp = BitmapFactory.decodeByteArray(bytes, imgOff, imgLen, opts)
                }
            }

            return ParsedPropData(
                indexCount = idxCount,
                triangleCount = idxCount / 3,
                interleavedVerts = interleaved,
                indices = indices,
                textureBitmap = bmp
            )
        }

        private fun uploadTexture(bmp: Bitmap?): Int {
            if (bmp == null) return 0
            val ids = IntArray(1)
            GLES20.glGenTextures(1, ids, 0)
            val texId = ids[0]
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texId)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR_MIPMAP_LINEAR)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE)
            GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, bmp, 0)
            GLES20.glGenerateMipmap(GLES20.GL_TEXTURE_2D)
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, 0)
            return texId
        }
    }
}
