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
import java.nio.FloatBuffer
import java.util.concurrent.FutureTask
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToLong
import kotlin.math.sqrt

/**
 * Runtime glTF 2.0 binary (.glb) loader, texture uploader, and lightweight linear-blend skinning
 * animator for the user-provided 3D player character model (`assets/player_model.glb`).
 *
 * Computes smooth spatially welded vertex normals if the GLB lacks a NORMAL attribute,
 * normalizes standing soles to y = 0 at 1.62m height centered under the ankles, and builds
 * an 11-bone anatomical weight map so all game locomotion, combat, climb, and stealth
 * poses drive the uploaded character smoothly at 60 FPS.
 */
class GlbPlayerModel private constructor(
    private val data: ParsedGlbData
) {
    class ParsedGlbData(
        val vertexCount: Int,
        val indexCount: Int,
        val triangleCount: Int,
        val restPos: FloatArray,
        val restNormal: FloatArray,
        val uvs: FloatArray,
        val indices: ShortArray,
        val bone0: IntArray,
        val bone1: IntArray,
        val weight0: FloatArray,
        val textureBitmap: Bitmap?
    )

    private val vboId: Int
    private val eboId: Int
    val textureId: Int
    val triangleCount: Int = data.triangleCount

    private val interleavedVerts = FloatArray(data.vertexCount * 8)
    private val vertexFloatBuf: FloatBuffer
    private val boneMats = FloatArray(BONE_COUNT * 16)
    private val matStack = Array(8) { FloatArray(16) }
    private val curMat = FloatArray(16)
    private val tmpMat = FloatArray(16)
    private var sp = 0

    init {
        // Initialize UVs once into CPU interleaved buffer (stride = 8 floats: x,y,z,nx,ny,nz,u,v)
        for (i in 0 until data.vertexCount) {
            val vBase = i * 8
            val uvBase = i * 2
            interleavedVerts[vBase] = data.restPos[i * 3]
            interleavedVerts[vBase + 1] = data.restPos[i * 3 + 1]
            interleavedVerts[vBase + 2] = data.restPos[i * 3 + 2]
            interleavedVerts[vBase + 3] = data.restNormal[i * 3]
            interleavedVerts[vBase + 4] = data.restNormal[i * 3 + 1]
            interleavedVerts[vBase + 5] = data.restNormal[i * 3 + 2]
            interleavedVerts[vBase + 6] = data.uvs[uvBase]
            interleavedVerts[vBase + 7] = data.uvs[uvBase + 1]
        }

        val vboBb = ByteBuffer.allocateDirect(interleavedVerts.size * 4).order(ByteOrder.nativeOrder())
        vertexFloatBuf = vboBb.asFloatBuffer()
        vertexFloatBuf.put(interleavedVerts)
        vertexFloatBuf.position(0)

        val eboBb = ByteBuffer.allocateDirect(data.indices.size * 2).order(ByteOrder.nativeOrder())
        val indexShortBuf = eboBb.asShortBuffer()
        indexShortBuf.put(data.indices)
        indexShortBuf.position(0)

        val bufIds = IntArray(2)
        GLES20.glGenBuffers(2, bufIds, 0)
        vboId = bufIds[0]
        eboId = bufIds[1]

        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, vboId)
        GLES20.glBufferData(GLES20.GL_ARRAY_BUFFER, interleavedVerts.size * 4, vertexFloatBuf, GLES20.GL_DYNAMIC_DRAW)
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)

        GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, eboId)
        GLES20.glBufferData(GLES20.GL_ELEMENT_ARRAY_BUFFER, data.indices.size * 2, indexShortBuf, GLES20.GL_STATIC_DRAW)
        GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, 0)

        textureId = uploadTexture(data.textureBitmap)
        data.textureBitmap?.recycle()
    }

    private fun push() {
        System.arraycopy(curMat, 0, matStack[sp], 0, 16)
        sp++
    }

    private fun pop() {
        sp--
        System.arraycopy(matStack[sp], 0, curMat, 0, 16)
    }

    private fun writeBone(boneIdx: Int, px: Float, py: Float, pz: Float) {
        // M_skin[b] = curMat * Translate(-px, -py, -pz)
        System.arraycopy(curMat, 0, tmpMat, 0, 16)
        Matrix.translateM(tmpMat, 0, -px, -py, -pz)
        System.arraycopy(tmpMat, 0, boneMats, boneIdx * 16, 16)
    }

    fun updatePose(
        hipX: Float,
        pelvisY: Float,
        hipZ: Float,
        hipYaw: Float,
        hipRoll: Float,
        torsoPitch: Float,
        torsoYaw: Float,
        torsoRoll: Float,
        headPitch: Float,
        headYaw: Float,
        lLegSwing: Float,
        lKneeBend: Float,
        lLegSpread: Float,
        rLegSwing: Float,
        rKneeBend: Float,
        rLegSpread: Float,
        lArmPitch: Float,
        lArmSpread: Float,
        lArmYaw: Float,
        lElbowBend: Float,
        rArmPitch: Float,
        rArmSpread: Float,
        rArmYaw: Float,
        rElbowBend: Float,
        shieldBlock: Float = 0f
    ) {
        sp = 0
        Matrix.setIdentityM(curMat, 0)
        Matrix.translateM(curMat, 0, hipX, pelvisY, hipZ)
        if (hipYaw != 0f) Matrix.rotateM(curMat, 0, hipYaw, 0f, 1f, 0f)
        if (hipRoll != 0f) Matrix.rotateM(curMat, 0, hipRoll, 0f, 0f, 1f)

        // Bone 0: Pelvis
        writeBone(BONE_PELVIS, 0f, PIVOT_PELVIS_Y, 0f)

        // Bone 7 & 8: Left Leg (+X)
        push()
        Matrix.translateM(curMat, 0, HIP_OFFSET_X, PIVOT_HIP_Y - PIVOT_PELVIS_Y, 0f)
        val clampedLSpread = (lLegSpread - 1.6f).coerceIn(-25f, 35f)
        if (clampedLSpread != 0f) Matrix.rotateM(curMat, 0, clampedLSpread, 0f, 0f, 1f)
        val clampedLSwing = lLegSwing.coerceIn(-68f, 92f)
        if (clampedLSwing != 0f) Matrix.rotateM(curMat, 0, -clampedLSwing, 1f, 0f, 0f)
        writeBone(BONE_L_THIGH, HIP_OFFSET_X, PIVOT_HIP_Y, 0f)

        Matrix.translateM(curMat, 0, 0f, PIVOT_KNEE_Y - PIVOT_HIP_Y, 0f)
        val clampedLKnee = lKneeBend.coerceIn(-5f, 134f)
        if (clampedLKnee != 0f) Matrix.rotateM(curMat, 0, clampedLKnee, 1f, 0f, 0f)
        writeBone(BONE_L_SHIN, HIP_OFFSET_X, PIVOT_KNEE_Y, 0f)
        pop()

        // Bone 9 & 10: Right Leg (-X)
        push()
        Matrix.translateM(curMat, 0, -HIP_OFFSET_X, PIVOT_HIP_Y - PIVOT_PELVIS_Y, 0f)
        val clampedRSpread = (rLegSpread + 1.6f).coerceIn(-35f, 25f)
        if (clampedRSpread != 0f) Matrix.rotateM(curMat, 0, clampedRSpread, 0f, 0f, 1f)
        val clampedRSwing = rLegSwing.coerceIn(-68f, 92f)
        if (clampedRSwing != 0f) Matrix.rotateM(curMat, 0, -clampedRSwing, 1f, 0f, 0f)
        writeBone(BONE_R_THIGH, -HIP_OFFSET_X, PIVOT_HIP_Y, 0f)

        Matrix.translateM(curMat, 0, 0f, PIVOT_KNEE_Y - PIVOT_HIP_Y, 0f)
        val clampedRKnee = rKneeBend.coerceIn(-5f, 134f)
        if (clampedRKnee != 0f) Matrix.rotateM(curMat, 0, clampedRKnee, 1f, 0f, 0f)
        writeBone(BONE_R_SHIN, -HIP_OFFSET_X, PIVOT_KNEE_Y, 0f)
        pop()

        // Bone 1: Torso
        Matrix.translateM(curMat, 0, 0f, PIVOT_TORSO_Y - PIVOT_PELVIS_Y, 0f)
        val clampedTPitch = torsoPitch.coerceIn(-32f, 64f)
        val clampedTYaw = torsoYaw.coerceIn(-65f, 65f)
        val clampedTRoll = torsoRoll.coerceIn(-32f, 32f)
        if (clampedTPitch != 0f) Matrix.rotateM(curMat, 0, clampedTPitch, 1f, 0f, 0f)
        if (clampedTYaw != 0f) Matrix.rotateM(curMat, 0, clampedTYaw, 0f, 1f, 0f)
        if (clampedTRoll != 0f) Matrix.rotateM(curMat, 0, clampedTRoll, 0f, 0f, 1f)
        writeBone(BONE_TORSO, 0f, PIVOT_TORSO_Y, 0f)

        // Bone 11: Shield (on guard's back, or unslung and swung to front of left arm/chest to block incoming attacks)
        push()
        Matrix.translateM(curMat, 0, PIVOT_SHIELD_X, PIVOT_SHIELD_Y - PIVOT_TORSO_Y, PIVOT_SHIELD_Z)
        if (shieldBlock > 0.001f) {
            val sb = shieldBlock.coerceIn(0f, 1f)
            // Arc shield around left flank to front of chest & left forearm
            Matrix.translateM(curMat, 0, 0.14f * sb, 0.05f * sb, 0.56f * sb)
            Matrix.rotateM(curMat, 0, 180f * sb, 0f, 1f, 0f)
            Matrix.rotateM(curMat, 0, -12f * sb, 1f, 0f, 0f)
            Matrix.rotateM(curMat, 0, 12f * sb, 0f, 0f, 1f)
        }
        writeBone(BONE_SHIELD, PIVOT_SHIELD_X, PIVOT_SHIELD_Y, PIVOT_SHIELD_Z)
        pop()

        // Bone 2: Head / Hood
        push()
        Matrix.translateM(curMat, 0, 0f, PIVOT_HEAD_Y - PIVOT_TORSO_Y, 0f)
        val clampedHYaw = headYaw.coerceIn(-48f, 48f)
        val clampedHPitch = headPitch.coerceIn(-48f, 34f)
        if (clampedHYaw != 0f) Matrix.rotateM(curMat, 0, clampedHYaw, 0f, 1f, 0f)
        if (clampedHPitch != 0f) Matrix.rotateM(curMat, 0, clampedHPitch, 1f, 0f, 0f)
        writeBone(BONE_HEAD, 0f, PIVOT_HEAD_Y, 0f)
        pop()

        // Bone 3 & 4: Left Arm (+X) — adjusted cleanly from the GLB's relaxed combat rest pose
        push()
        Matrix.translateM(curMat, 0, SHOULDER_OFFSET_X, PIVOT_SHOULDER_Y - PIVOT_TORSO_Y, SHOULDER_OFFSET_Z)
        val dLArmSpread = (lArmSpread - 13f).coerceIn(-36f, 88f)
        val dLArmPitch = (lArmPitch - 8f).coerceIn(-75f, 138f)
        val dLArmYaw = lArmYaw.coerceIn(-45f, 45f)
        if (dLArmSpread != 0f) Matrix.rotateM(curMat, 0, dLArmSpread, 0f, 0f, 1f)
        if (dLArmPitch != 0f) Matrix.rotateM(curMat, 0, -dLArmPitch, 1f, 0f, 0f)
        if (dLArmYaw != 0f) Matrix.rotateM(curMat, 0, dLArmYaw, 0f, 1f, 0f)
        writeBone(BONE_L_ARM, SHOULDER_OFFSET_X, PIVOT_SHOULDER_Y, SHOULDER_OFFSET_Z)

        Matrix.translateM(curMat, 0, ELBOW_OFFSET_X - SHOULDER_OFFSET_X, PIVOT_ELBOW_Y - PIVOT_SHOULDER_Y, ELBOW_OFFSET_Z - SHOULDER_OFFSET_Z)
        val dLElbow = (lElbowBend - 18f).coerceIn(-14f, 96f)
        if (dLElbow != 0f) Matrix.rotateM(curMat, 0, -dLElbow, 1f, 0f, 0f)
        writeBone(BONE_L_FOREARM, ELBOW_OFFSET_X, PIVOT_ELBOW_Y, ELBOW_OFFSET_Z)
        pop()

        // Bone 5 & 6: Right Arm (-X)
        push()
        Matrix.translateM(curMat, 0, -SHOULDER_OFFSET_X, PIVOT_SHOULDER_Y - PIVOT_TORSO_Y, SHOULDER_OFFSET_Z)
        val dRArmSpread = (rArmSpread + 13f).coerceIn(-88f, 36f)
        val dRArmPitch = (rArmPitch - 8f).coerceIn(-75f, 138f)
        val dRArmYaw = rArmYaw.coerceIn(-45f, 45f)
        if (dRArmSpread != 0f) Matrix.rotateM(curMat, 0, dRArmSpread, 0f, 0f, 1f)
        if (dRArmPitch != 0f) Matrix.rotateM(curMat, 0, -dRArmPitch, 1f, 0f, 0f)
        if (dRArmYaw != 0f) Matrix.rotateM(curMat, 0, -dRArmYaw, 0f, 1f, 0f)
        writeBone(BONE_R_ARM, -SHOULDER_OFFSET_X, PIVOT_SHOULDER_Y, SHOULDER_OFFSET_Z)

        Matrix.translateM(curMat, 0, -(ELBOW_OFFSET_X - SHOULDER_OFFSET_X), PIVOT_ELBOW_Y - PIVOT_SHOULDER_Y, ELBOW_OFFSET_Z - SHOULDER_OFFSET_Z)
        val dRElbow = (rElbowBend - 18f).coerceIn(-14f, 96f)
        if (dRElbow != 0f) Matrix.rotateM(curMat, 0, -dRElbow, 1f, 0f, 0f)
        writeBone(BONE_R_FOREARM, -ELBOW_OFFSET_X, PIVOT_ELBOW_Y, ELBOW_OFFSET_Z)
        pop()

        skinVerticesToGpu()
    }

    private fun skinVerticesToGpu() {
        val count = data.vertexCount
        val rp = data.restPos
        val rn = data.restNormal
        val b0Arr = data.bone0
        val b1Arr = data.bone1
        val w0Arr = data.weight0
        val out = interleavedVerts
        val bm = boneMats

        for (i in 0 until count) {
            val pIdx = i * 3
            val px = rp[pIdx]
            val py = rp[pIdx + 1]
            val pz = rp[pIdx + 2]
            val nx = rn[pIdx]
            val ny = rn[pIdx + 1]
            val nz = rn[pIdx + 2]

            val b0 = b0Arr[i] * 16
            val w0 = w0Arr[i]

            var fx = bm[b0] * px + bm[b0 + 4] * py + bm[b0 + 8] * pz + bm[b0 + 12]
            var fy = bm[b0 + 1] * px + bm[b0 + 5] * py + bm[b0 + 9] * pz + bm[b0 + 13]
            var fz = bm[b0 + 2] * px + bm[b0 + 6] * py + bm[b0 + 10] * pz + bm[b0 + 14]

            var fnx = bm[b0] * nx + bm[b0 + 4] * ny + bm[b0 + 8] * nz
            var fny = bm[b0 + 1] * nx + bm[b0 + 5] * ny + bm[b0 + 9] * nz
            var fnz = bm[b0 + 2] * nx + bm[b0 + 6] * ny + bm[b0 + 10] * nz

            if (w0 < 0.999f) {
                val b1 = b1Arr[i] * 16
                val w1 = 1f - w0
                val p1x = bm[b1] * px + bm[b1 + 4] * py + bm[b1 + 8] * pz + bm[b1 + 12]
                val p1y = bm[b1 + 1] * px + bm[b1 + 5] * py + bm[b1 + 9] * pz + bm[b1 + 13]
                val p1z = bm[b1 + 2] * px + bm[b1 + 6] * py + bm[b1 + 10] * pz + bm[b1 + 14]

                val n1x = bm[b1] * nx + bm[b1 + 4] * ny + bm[b1 + 8] * nz
                val n1y = bm[b1 + 1] * nx + bm[b1 + 5] * ny + bm[b1 + 9] * nz
                val n1z = bm[b1 + 2] * nx + bm[b1 + 6] * ny + bm[b1 + 10] * nz

                fx = fx * w0 + p1x * w1
                fy = fy * w0 + p1y * w1
                fz = fz * w0 + p1z * w1
                fnx = fnx * w0 + n1x * w1
                fny = fny * w0 + n1y * w1
                fnz = fnz * w0 + n1z * w1
            }

            val nLenSq = fnx * fnx + fny * fny + fnz * fnz
            if (nLenSq > 1e-8f) {
                val invLen = 1f / sqrt(nLenSq)
                fnx *= invLen
                fny *= invLen
                fnz *= invLen
            } else {
                fnx = 0f; fny = 1f; fnz = 0f
            }

            val oIdx = i * 8
            out[oIdx] = fx
            out[oIdx + 1] = fy
            out[oIdx + 2] = fz
            out[oIdx + 3] = fnx
            out[oIdx + 4] = fny
            out[oIdx + 5] = fnz
        }

        vertexFloatBuf.position(0)
        vertexFloatBuf.put(out)
        vertexFloatBuf.position(0)
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, vboId)
        GLES20.glBufferSubData(GLES20.GL_ARRAY_BUFFER, 0, out.size * 4, vertexFloatBuf)
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
    }

    fun drawLit(shaders: GlShaders, modelMat: FloatArray, vpMat: FloatArray, mvpScratch: FloatArray, shadowMul: Float, tintScratch: FloatArray) {
        shaders.useLit()
        Matrix.multiplyMM(mvpScratch, 0, vpMat, 0, modelMat, 0)
        GLES20.glUniformMatrix4fv(shaders.litMvpLoc, 1, false, mvpScratch, 0)
        GLES20.glUniformMatrix4fv(shaders.litModelLoc, 1, false, modelMat, 0)
        if (shadowMul < 0.999f) {
            tintScratch[0] = shadowMul * 0.92f
            tintScratch[1] = shadowMul * 0.95f
            tintScratch[2] = shadowMul
            tintScratch[3] = 1f
            GLES20.glUniform4fv(shaders.litColorLoc, 1, tintScratch, 0)
        } else {
            tintScratch[0] = 1f; tintScratch[1] = 1f; tintScratch[2] = 1f; tintScratch[3] = 1f
            GLES20.glUniform4fv(shaders.litColorLoc, 1, tintScratch, 0)
        }
        if (textureId != 0) {
            shaders.bindTexture0(textureId)
            GLES20.glUniform1f(shaders.litUseTexLoc, 1f)
        } else {
            GLES20.glUniform1f(shaders.litUseTexLoc, 0f)
        }
        GLES20.glUniform2f(shaders.litUvScaleLoc, 1f, 1f)
        GLES20.glUniform3f(shaders.litEmissiveLoc, 0f, 0f, 0f)
        GLES20.glUniform1f(shaders.litSpecularLoc, 0.14f)
        shaders.drawIndexedLit(vboId, eboId, data.indexCount)
    }

    fun drawUnlit(shaders: GlShaders, modelMat: FloatArray, vpMat: FloatArray, mvpScratch: FloatArray) {
        shaders.useUnlit()
        Matrix.multiplyMM(mvpScratch, 0, vpMat, 0, modelMat, 0)
        GLES20.glUniformMatrix4fv(shaders.unlitMvpLoc, 1, false, mvpScratch, 0)
        shaders.drawIndexedUnlit(vboId, eboId, data.indexCount)
    }

    companion object {
        const val ASSET_FILENAME = "player_model.glb"
        const val TARGET_HEIGHT = 1.52f
        const val THIGH_LEN = 0.31f
        const val SHIN_LEN = 0.38f

        private const val BONE_PELVIS = 0
        private const val BONE_TORSO = 1
        private const val BONE_HEAD = 2
        private const val BONE_L_ARM = 3
        private const val BONE_L_FOREARM = 4
        private const val BONE_R_ARM = 5
        private const val BONE_R_FOREARM = 6
        private const val BONE_L_THIGH = 7
        private const val BONE_L_SHIN = 8
        private const val BONE_R_THIGH = 9
        private const val BONE_R_SHIN = 10
        private const val BONE_SHIELD = 11
        private const val BONE_COUNT = 12

        private const val PIVOT_PELVIS_Y = 0.74f
        private const val PIVOT_HIP_Y = 0.73f
        private const val PIVOT_KNEE_Y = 0.40f
        private const val PIVOT_TORSO_Y = 0.78f
        private const val PIVOT_HEAD_Y = 1.21f
        private const val PIVOT_SHOULDER_Y = 1.13f
        private const val PIVOT_ELBOW_Y = 0.86f
        private const val PIVOT_SHIELD_X = 0.011f
        private const val PIVOT_SHIELD_Y = 0.916f
        private const val PIVOT_SHIELD_Z = -0.239f
        private const val HIP_OFFSET_X = 0.095f
        private const val SHOULDER_OFFSET_X = 0.180f
        private const val SHOULDER_OFFSET_Z = -0.02f
        private const val ELBOW_OFFSET_X = 0.285f
        private const val ELBOW_OFFSET_Z = 0.02f

        fun startPreloadAsync(assets: AssetManager, fileName: String = ASSET_FILENAME): FutureTask<ParsedGlbData?> {
            val task = FutureTask<ParsedGlbData?> {
                try {
                    parseFromAssets(assets, fileName)
                } catch (_: Throwable) {
                    null
                }
            }
            Thread(task, "ShadeStep-GlbLoad").apply {
                isDaemon = true
                priority = Thread.NORM_PRIORITY - 1
                start()
            }
            return task
        }

        fun fromParsed(parsed: ParsedGlbData): GlbPlayerModel = GlbPlayerModel(parsed)

        fun parseFromAssets(assets: AssetManager, fileName: String = ASSET_FILENAME): ParsedGlbData {
            val bytes = assets.open(fileName).use { it.readBytes() }
            val bb = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
            val magic = bb.getInt(0)
            val version = bb.getInt(4)
            require(magic == 0x46546C67 && version == 2) { "Invalid GLB header" }

            var jsonRoot: JSONObject? = null
            var binStart = 0
            var binLength = 0
            var offset = 12
            while (offset + 8 <= bytes.size) {
                val chunkLen = bb.getInt(offset)
                val chunkType = bb.getInt(offset + 4)
                val payloadStart = offset + 8
                if (chunkType == 0x4E4F534A) { // JSON
                    val jsonStr = String(bytes, payloadStart, chunkLen, Charsets.UTF_8)
                    jsonRoot = JSONObject(jsonStr)
                } else if (chunkType == 0x004E4942) { // BIN
                    binStart = payloadStart
                    binLength = chunkLen
                }
                offset = payloadStart + ((chunkLen + 3) and 3.inv())
            }
            val gltf = requireNotNull(jsonRoot) { "Missing JSON chunk in GLB" }
            val bufferViews = gltf.getJSONArray("bufferViews")
            val accessors = gltf.getJSONArray("accessors")
            val prim = gltf.getJSONArray("meshes").getJSONObject(0).getJSONArray("primitives").getJSONObject(0)
            val attrs = prim.getJSONObject("attributes")

            // Read POSITION
            val posAcc = accessors.getJSONObject(attrs.getInt("POSITION"))
            val vCount = posAcc.getInt("count")
            val posBv = bufferViews.getJSONObject(posAcc.getInt("bufferView"))
            val posByteOff = binStart + posBv.optInt("byteOffset", 0) + posAcc.optInt("byteOffset", 0)
            val posStride = posBv.optInt("byteStride", 12).let { if (it <= 0) 12 else it }
            val rawPos = FloatArray(vCount * 3)
            for (i in 0 until vCount) {
                val o = posByteOff + i * posStride
                rawPos[i * 3] = bb.getFloat(o)
                rawPos[i * 3 + 1] = bb.getFloat(o + 4)
                rawPos[i * 3 + 2] = bb.getFloat(o + 8)
            }

            // Read TEXCOORD_0
            val uvs = FloatArray(vCount * 2)
            if (attrs.has("TEXCOORD_0")) {
                val uvAcc = accessors.getJSONObject(attrs.getInt("TEXCOORD_0"))
                val uvBv = bufferViews.getJSONObject(uvAcc.getInt("bufferView"))
                val uvByteOff = binStart + uvBv.optInt("byteOffset", 0) + uvAcc.optInt("byteOffset", 0)
                val uvStride = uvBv.optInt("byteStride", 8).let { if (it <= 0) 8 else it }
                for (i in 0 until vCount) {
                    val o = uvByteOff + i * uvStride
                    uvs[i * 2] = bb.getFloat(o)
                    uvs[i * 2 + 1] = bb.getFloat(o + 4)
                }
            }

            // Read indices (converting UINT32/UINT16/UINT8 into GLES2-safe UNSIGNED_SHORT)
            val idxAcc = accessors.getJSONObject(prim.getInt("indices"))
            val iCount = idxAcc.getInt("count")
            val idxCompType = idxAcc.getInt("componentType")
            val idxBv = bufferViews.getJSONObject(idxAcc.getInt("bufferView"))
            val idxByteOff = binStart + idxBv.optInt("byteOffset", 0) + idxAcc.optInt("byteOffset", 0)
            val indices = ShortArray(iCount)
            when (idxCompType) {
                5123 -> { // UNSIGNED_SHORT
                    for (i in 0 until iCount) indices[i] = bb.getShort(idxByteOff + i * 2)
                }
                5125 -> { // UNSIGNED_INT
                    for (i in 0 until iCount) indices[i] = bb.getInt(idxByteOff + i * 4).toShort()
                }
                5121 -> { // UNSIGNED_BYTE
                    for (i in 0 until iCount) indices[i] = (bytes[idxByteOff + i].toInt() and 0xFF).toShort()
                }
            }

            // Normalize to standing soles at y = 0, height = TARGET_HEIGHT, centered on body/ankles
            var minY = Float.POSITIVE_INFINITY
            var maxY = Float.NEGATIVE_INFINITY
            for (i in 0 until vCount) {
                val y = rawPos[i * 3 + 1]
                if (y < minY) minY = y
                if (y > maxY) maxY = y
            }
            val heightSpan = max(1e-4f, maxY - minY)
            val normScale = TARGET_HEIGHT / heightSpan

            var sumX = 0f
            var footSumZ = 0f
            var footCnt = 0
            for (i in 0 until vCount) {
                val x = rawPos[i * 3]
                val y = (rawPos[i * 3 + 1] - minY) * normScale
                val z = rawPos[i * 3 + 2]
                sumX += x
                if (y <= 0.30f) {
                    footSumZ += z
                    footCnt++
                }
            }
            val centerX = sumX / max(1, vCount)
            val centerZ = if (footCnt > 0) footSumZ / footCnt else {
                var sZ = 0f
                for (i in 0 until vCount) sZ += rawPos[i * 3 + 2]
                sZ / max(1, vCount)
            }

            val restPos = FloatArray(vCount * 3)
            for (i in 0 until vCount) {
                restPos[i * 3] = (rawPos[i * 3] - centerX) * normScale
                restPos[i * 3 + 1] = (rawPos[i * 3 + 1] - minY) * normScale
                restPos[i * 3 + 2] = (rawPos[i * 3 + 2] - centerZ) * normScale
            }

            // Read normals if supplied; otherwise compute spatially welded smooth normals across UV seams
            val restNormal = FloatArray(vCount * 3)
            if (attrs.has("NORMAL")) {
                val nAcc = accessors.getJSONObject(attrs.getInt("NORMAL"))
                val nBv = bufferViews.getJSONObject(nAcc.getInt("bufferView"))
                val nOff = binStart + nBv.optInt("byteOffset", 0) + nAcc.optInt("byteOffset", 0)
                val nStride = nBv.optInt("byteStride", 12).let { if (it <= 0) 12 else it }
                for (i in 0 until vCount) {
                    val o = nOff + i * nStride
                    restNormal[i * 3] = bb.getFloat(o)
                    restNormal[i * 3 + 1] = bb.getFloat(o + 4)
                    restNormal[i * 3 + 2] = bb.getFloat(o + 8)
                }
            } else {
                val accumMap = HashMap<Long, FloatArray>(vCount)
                val vertKeys = LongArray(vCount)
                for (i in 0 until vCount) {
                    val kx = ((restPos[i * 3] * 2000f).roundToLong() + 1048576L) and 0x1FFFFFL
                    val ky = ((restPos[i * 3 + 1] * 2000f).roundToLong() + 1048576L) and 0x1FFFFFL
                    val kz = ((restPos[i * 3 + 2] * 2000f).roundToLong() + 1048576L) and 0x1FFFFFL
                    val key = (kx shl 42) or (ky shl 21) or kz
                    vertKeys[i] = key
                    if (!accumMap.containsKey(key)) {
                        accumMap[key] = FloatArray(3)
                    }
                }
                for (t in 0 until iCount step 3) {
                    val i0 = indices[t].toInt() and 0xFFFF
                    val i1 = indices[t + 1].toInt() and 0xFFFF
                    val i2 = indices[t + 2].toInt() and 0xFFFF
                    val p0x = restPos[i0 * 3]; val p0y = restPos[i0 * 3 + 1]; val p0z = restPos[i0 * 3 + 2]
                    val ux = restPos[i1 * 3] - p0x; val uy = restPos[i1 * 3 + 1] - p0y; val uz = restPos[i1 * 3 + 2] - p0z
                    val vx = restPos[i2 * 3] - p0x; val vy = restPos[i2 * 3 + 1] - p0y; val vz = restPos[i2 * 3 + 2] - p0z
                    val fnx = uy * vz - uz * vy
                    val fny = uz * vx - ux * vz
                    val fnz = ux * vy - uy * vx

                    val a0 = accumMap[vertKeys[i0]]!!
                    val a1 = accumMap[vertKeys[i1]]!!
                    val a2 = accumMap[vertKeys[i2]]!!
                    a0[0] += fnx; a0[1] += fny; a0[2] += fnz
                    if (a1 !== a0) {
                        a1[0] += fnx; a1[1] += fny; a1[2] += fnz
                    }
                    if (a2 !== a0 && a2 !== a1) {
                        a2[0] += fnx; a2[1] += fny; a2[2] += fnz
                    }
                }
                for (i in 0 until vCount) {
                    val a = accumMap[vertKeys[i]]!!
                    val len = hypot(hypot(a[0], a[1]), a[2])
                    if (len > 1e-7f) {
                        restNormal[i * 3] = a[0] / len
                        restNormal[i * 3 + 1] = a[1] / len
                        restNormal[i * 3 + 2] = a[2] / len
                    } else {
                        restNormal[i * 3] = 0f
                        restNormal[i * 3 + 1] = 1f
                        restNormal[i * 3 + 2] = 0f
                    }
                }
            }

            // Build anatomical 2-bone LBS weights
            val bone0 = IntArray(vCount)
            val bone1 = IntArray(vCount)
            val weight0 = FloatArray(vCount)
            assignAnatomicalSkinWeights(vCount, restPos, bone0, bone1, weight0, isGuard = fileName.contains("guard"))

            // Decode baseColor texture if present
            var texBitmap: Bitmap? = null
            if (gltf.has("images") && gltf.getJSONArray("images").length() > 0) {
                var imgIdx = 0
                if (prim.has("material") && gltf.has("materials")) {
                    val mat = gltf.getJSONArray("materials").getJSONObject(prim.getInt("material"))
                    val pbr = mat.optJSONObject("pbrMetallicRoughness")
                    val bct = pbr?.optJSONObject("baseColorTexture")
                    if (bct != null && gltf.has("textures")) {
                        val texObj = gltf.getJSONArray("textures").getJSONObject(bct.getInt("index"))
                        imgIdx = texObj.optInt("source", 0)
                    }
                }
                val imgObj = gltf.getJSONArray("images").getJSONObject(imgIdx)
                if (imgObj.has("bufferView")) {
                    val imgBv = bufferViews.getJSONObject(imgObj.getInt("bufferView"))
                    val imgOff = binStart + imgBv.optInt("byteOffset", 0)
                    val imgLen = min(imgBv.getInt("byteLength"), binLength - imgBv.optInt("byteOffset", 0))
                    texBitmap = BitmapFactory.decodeByteArray(bytes, imgOff, imgLen)
                }
            }

            return ParsedGlbData(
                vertexCount = vCount,
                indexCount = iCount,
                triangleCount = iCount / 3,
                restPos = restPos,
                restNormal = restNormal,
                uvs = uvs,
                indices = indices,
                bone0 = bone0,
                bone1 = bone1,
                weight0 = weight0,
                textureBitmap = texBitmap
            )
        }

        private fun smoothstep(edge0: Float, edge1: Float, x: Float): Float {
            val t = ((x - edge0) / (edge1 - edge0)).coerceIn(0f, 1f)
            return t * t * (3f - 2f * t)
        }

        private fun assignAnatomicalSkinWeights(
            vCount: Int,
            pos: FloatArray,
            bone0: IntArray,
            bone1: IntArray,
            weight0: FloatArray,
            isGuard: Boolean = false
        ) {
            for (i in 0 until vCount) {
                val x = pos[i * 3]
                val y = pos[i * 3 + 1]
                val z = pos[i * 3 + 2]
                val ax = abs(x)

                if (isGuard) {
                    // 1. Shield on guard's back: round disc spanning x in [-0.32, 0.34], y in [0.58, 1.26], z < -0.135m
                    if (y in 0.58f..1.26f && z < -0.135f) {
                        bone0[i] = BONE_SHIELD
                        bone1[i] = BONE_SHIELD
                        weight0[i] = 1f
                        continue
                    }

                    // 2. Spear in guard's right hand: tall vertical rod on right side (x < -0.21f, z >= -0.135f)
                    if (x < -0.21f && z >= -0.135f) {
                        bone0[i] = BONE_R_FOREARM
                        bone1[i] = BONE_R_FOREARM
                        weight0[i] = 1f
                        continue
                    }

                    // 3. Helmet & head:
                    if (y > 1.22f) {
                        val hW = smoothstep(1.20f, 1.28f, y)
                        bone0[i] = BONE_HEAD
                        bone1[i] = BONE_TORSO
                        weight0[i] = hW
                        continue
                    }

                    // 4. Arms:
                    // Left arm: x > 0.14f, y in 0.70f..1.22f
                    if (x > 0.14f && y in 0.70f..1.22f) {
                        val fW = smoothstep(0.95f, 0.82f, y)
                        bone0[i] = BONE_L_FOREARM
                        bone1[i] = BONE_L_ARM
                        weight0[i] = fW
                        continue
                    }
                    // Right arm: -0.21f <= x < -0.11f, y in 0.70f..1.22f
                    if (x in -0.21f..-0.11f && y in 0.70f..1.22f) {
                        val fW = smoothstep(0.95f, 0.82f, y)
                        bone0[i] = BONE_R_FOREARM
                        bone1[i] = BONE_R_ARM
                        weight0[i] = fW
                        continue
                    }

                    // 5. Legs (y <= 0.74f, excluding spear which was x < -0.21f):
                    if (y <= 0.74f) {
                        val left = x >= 0f
                        val thighBone = if (left) BONE_L_THIGH else BONE_R_THIGH
                        val shinBone = if (left) BONE_L_SHIN else BONE_R_SHIN
                        if (y < 0.42f) {
                            val shinW = smoothstep(0.42f, 0.35f, y)
                            bone0[i] = shinBone
                            bone1[i] = thighBone
                            weight0[i] = shinW
                        } else {
                            val thighMask = smoothstep(0.74f, 0.60f, y)
                            bone0[i] = thighBone
                            bone1[i] = BONE_PELVIS
                            weight0[i] = thighMask
                        }
                        continue
                    }

                    // 6. Torso & belt
                    val torsoW = smoothstep(0.72f, 0.84f, y)
                    bone0[i] = BONE_TORSO
                    bone1[i] = BONE_PELVIS
                    weight0[i] = torsoW
                    continue
                }

                // Check forward-held daggers & arms (y in 0.62..1.18)
                val armCutX = 0.195f - 0.030f * ((y - 0.74f) / 0.40f).coerceIn(0f, 1f)
                val isHeldBlade = z > 0.16f && y in 0.62f..0.80f && ax > 0.04f
                val armMask = when {
                    isHeldBlade -> 1f
                    y in 0.63f..1.18f -> smoothstep(armCutX - 0.025f, armCutX + 0.040f, ax)
                    else -> 0f
                }

                if (armMask >= 0.55f) {
                    val left = x >= 0f
                    val upperBone = if (left) BONE_L_ARM else BONE_R_ARM
                    val foreBone = if (left) BONE_L_FOREARM else BONE_R_FOREARM
                    if (isHeldBlade) {
                        bone0[i] = foreBone
                        bone1[i] = foreBone
                        weight0[i] = 1f
                    } else if (y < 0.88f) {
                        val fW = smoothstep(0.92f, 0.80f, y)
                        bone0[i] = foreBone
                        bone1[i] = upperBone
                        weight0[i] = fW
                    } else if (armMask < 0.99f && y > 0.98f) {
                        bone0[i] = upperBone
                        bone1[i] = BONE_TORSO
                        weight0[i] = armMask
                    } else {
                        bone0[i] = upperBone
                        bone1[i] = foreBone
                        weight0[i] = 1f
                    }
                    continue
                }

                // Head + hood (y > 1.15)
                if (y > 1.15f) {
                    val hW = smoothstep(1.14f, 1.26f, y)
                    bone0[i] = BONE_HEAD
                    bone1[i] = BONE_TORSO
                    weight0[i] = hW
                    continue
                }

                // Legs (y <= 0.74)
                if (y <= 0.74f) {
                    val thighMask = smoothstep(0.76f, 0.61f, y)
                    val left = x >= 0f
                    val thighBone = if (left) BONE_L_THIGH else BONE_R_THIGH
                    val shinBone = if (left) BONE_L_SHIN else BONE_R_SHIN
                    if (y < 0.45f) {
                        val shinW = smoothstep(0.45f, 0.35f, y)
                        bone0[i] = shinBone
                        bone1[i] = thighBone
                        weight0[i] = shinW
                    } else {
                        bone0[i] = thighBone
                        bone1[i] = BONE_PELVIS
                        weight0[i] = thighMask
                    }
                    continue
                }

                // Core spine & tunic torso (0.74 < y <= 1.15)
                val torsoW = smoothstep(0.72f, 0.84f, y)
                bone0[i] = BONE_TORSO
                bone1[i] = BONE_PELVIS
                weight0[i] = torsoW
            }
        }

        private fun uploadTexture(bitmap: Bitmap?): Int {
            if (bitmap == null) return 0
            val ids = IntArray(1)
            GLES20.glGenTextures(1, ids, 0)
            val id = ids[0]
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, id)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR_MIPMAP_LINEAR)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_REPEAT)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_REPEAT)
            GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, bitmap, 0)
            GLES20.glGenerateMipmap(GLES20.GL_TEXTURE_2D)
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, 0)
            return id
        }
    }
}
