package com.example.game

import android.opengl.GLES20
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * GPU-backed interleaved vertex mesh (pos XYZ, normal XYZ, uv UV) -> stride 32 bytes.
 */
class GlMesh(vertices: FloatArray) {
    val vboId: Int
    val vertexCount: Int = vertices.size / 8

    init {
        val ids = IntArray(1)
        GLES20.glGenBuffers(1, ids, 0)
        vboId = ids[0]
        val bb = ByteBuffer.allocateDirect(vertices.size * 4)
        bb.order(ByteOrder.nativeOrder())
        val buffer: FloatBuffer = bb.asFloatBuffer()
        buffer.put(vertices)
        buffer.position(0)
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, vboId)
        GLES20.glBufferData(GLES20.GL_ARRAY_BUFFER, vertices.size * 4, buffer, GLES20.GL_STATIC_DRAW)
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
    }

    fun drawLit(shaders: GlShaders) = shaders.drawVboLit(vboId, vertexCount)

    fun drawUnlit(shaders: GlShaders) = shaders.drawVboUnlit(vboId, vertexCount)
}

object MeshFactory {
    private fun pushVert(out: MutableList<Float>, x: Float, y: Float, z: Float, nx: Float, ny: Float, nz: Float, u: Float, v: Float) {
        out.add(x); out.add(y); out.add(z)
        out.add(nx); out.add(ny); out.add(nz)
        out.add(u); out.add(v)
    }

    private fun pushQuad(
        out: MutableList<Float>,
        x0: Float, y0: Float, z0: Float,
        x1: Float, y1: Float, z1: Float,
        x2: Float, y2: Float, z2: Float,
        x3: Float, y3: Float, z3: Float,
        nx: Float, ny: Float, nz: Float
    ) {
        pushVert(out, x0, y0, z0, nx, ny, nz, 0f, 1f)
        pushVert(out, x1, y1, z1, nx, ny, nz, 1f, 1f)
        pushVert(out, x2, y2, z2, nx, ny, nz, 1f, 0f)
        pushVert(out, x0, y0, z0, nx, ny, nz, 0f, 1f)
        pushVert(out, x2, y2, z2, nx, ny, nz, 1f, 0f)
        pushVert(out, x3, y3, z3, nx, ny, nz, 0f, 0f)
    }

    /** Unit cube centered at origin (-0.5..0.5). */
    fun createUnitBox(): GlMesh {
        val o = mutableListOf<Float>()
        val h = 0.5f
        // Front (+Z)
        pushQuad(o, -h, -h, h, h, -h, h, h, h, h, -h, h, h, 0f, 0f, 1f)
        // Back (-Z)
        pushQuad(o, h, -h, -h, -h, -h, -h, -h, h, -h, h, h, -h, 0f, 0f, -1f)
        // Right (+X)
        pushQuad(o, h, -h, h, h, -h, -h, h, h, -h, h, h, h, 1f, 0f, 0f)
        // Left (-X)
        pushQuad(o, -h, -h, -h, -h, -h, h, -h, h, h, -h, h, -h, -1f, 0f, 0f)
        // Top (+Y)
        pushQuad(o, -h, h, h, h, h, h, h, h, -h, -h, h, -h, 0f, 1f, 0f)
        // Bottom (-Y)
        pushQuad(o, -h, -h, -h, h, -h, -h, h, -h, h, -h, -h, h, 0f, -1f, 0f)
        return GlMesh(o.toFloatArray())
    }

    /** Flat horizontal quad on XZ plane (y=0), centered at origin. */
    fun createGroundQuad(halfSize: Float = 0.5f, uvRepeat: Float = 1f): GlMesh {
        val o = mutableListOf<Float>()
        pushVert(o, -halfSize, 0f, halfSize, 0f, 1f, 0f, 0f, uvRepeat)
        pushVert(o, halfSize, 0f, halfSize, 0f, 1f, 0f, uvRepeat, uvRepeat)
        pushVert(o, halfSize, 0f, -halfSize, 0f, 1f, 0f, uvRepeat, 0f)
        pushVert(o, -halfSize, 0f, halfSize, 0f, 1f, 0f, 0f, uvRepeat)
        pushVert(o, halfSize, 0f, -halfSize, 0f, 1f, 0f, uvRepeat, 0f)
        pushVert(o, -halfSize, 0f, -halfSize, 0f, 1f, 0f, 0f, 0f)
        return GlMesh(o.toFloatArray())
    }

    /** Tapered cylinder centered along Y (-0.5..0.5) for limbs, hood, torso, tunic, boots. */
    fun createCylinder(topRadius: Float = 0.5f, bottomRadius: Float = 0.5f, segments: Int = 12): GlMesh {
        val o = mutableListOf<Float>()
        val hy = 0.5f
        for (i in 0 until segments) {
            val a0 = (i.toFloat() / segments) * 2.0 * PI
            val a1 = ((i + 1).toFloat() / segments) * 2.0 * PI
            val c0 = cos(a0).toFloat(); val s0 = sin(a0).toFloat()
            val c1 = cos(a1).toFloat(); val s1 = sin(a1).toFloat()
            val u0 = i.toFloat() / segments
            val u1 = (i + 1).toFloat() / segments

            val x0t = c0 * topRadius; val z0t = s0 * topRadius
            val x1t = c1 * topRadius; val z1t = s1 * topRadius
            val x0b = c0 * bottomRadius; val z0b = s0 * bottomRadius
            val x1b = c1 * bottomRadius; val z1b = s1 * bottomRadius

            pushVert(o, x0b, -hy, z0b, c0, 0f, s0, u0, 1f)
            pushVert(o, x1b, -hy, z1b, c1, 0f, s1, u1, 1f)
            pushVert(o, x1t, hy, z1t, c1, 0f, s1, u1, 0f)
            pushVert(o, x0b, -hy, z0b, c0, 0f, s0, u0, 1f)
            pushVert(o, x1t, hy, z1t, c1, 0f, s1, u1, 0f)
            pushVert(o, x0t, hy, z0t, c0, 0f, s0, u0, 0f)

            // Top cap
            if (topRadius > 0.001f) {
                pushVert(o, 0f, hy, 0f, 0f, 1f, 0f, 0.5f, 0.5f)
                pushVert(o, x1t, hy, z1t, 0f, 1f, 0f, c1 * 0.5f + 0.5f, s1 * 0.5f + 0.5f)
                pushVert(o, x0t, hy, z0t, 0f, 1f, 0f, c0 * 0.5f + 0.5f, s0 * 0.5f + 0.5f)
            }
            // Bottom cap
            if (bottomRadius > 0.001f) {
                pushVert(o, 0f, -hy, 0f, 0f, -1f, 0f, 0.5f, 0.5f)
                pushVert(o, x0b, -hy, z0b, 0f, -1f, 0f, c0 * 0.5f + 0.5f, s0 * 0.5f + 0.5f)
                pushVert(o, x1b, -hy, z1b, 0f, -1f, 0f, c1 * 0.5f + 0.5f, s1 * 0.5f + 0.5f)
            }
        }
        return GlMesh(o.toFloatArray())
    }

    /** UV sphere (radius 0.5), useful for head, shoulders, hood dome, brazier flame. */
    fun createSphere(stacks: Int = 10, slices: Int = 14, insideOut: Boolean = false): GlMesh {
        val o = mutableListOf<Float>()
        val r = 0.5f
        for (st in 0 until stacks) {
            val phi0 = (st.toFloat() / stacks) * PI
            val phi1 = ((st + 1).toFloat() / stacks) * PI
            val y0 = cos(phi0).toFloat() * r
            val y1 = cos(phi1).toFloat() * r
            val r0 = sin(phi0).toFloat() * r
            val r1 = sin(phi1).toFloat() * r
            val v0 = st.toFloat() / stacks
            val v1 = (st + 1).toFloat() / stacks

            for (sl in 0 until slices) {
                val th0 = (sl.toFloat() / slices) * 2.0 * PI
                val th1 = ((sl + 1).toFloat() / slices) * 2.0 * PI
                val u0 = sl.toFloat() / slices
                val u1 = (sl + 1).toFloat() / slices

                val x00 = (cos(th0) * r0).toFloat(); val z00 = (sin(th0) * r0).toFloat()
                val x10 = (cos(th1) * r0).toFloat(); val z10 = (sin(th1) * r0).toFloat()
                val x01 = (cos(th0) * r1).toFloat(); val z01 = (sin(th0) * r1).toFloat()
                val x11 = (cos(th1) * r1).toFloat(); val z11 = (sin(th1) * r1).toFloat()

                val nSign = if (insideOut) -1f else 1f
                if (!insideOut) {
                    pushVert(o, x00, y0, z00, x00 * 2f * nSign, y0 * 2f * nSign, z00 * 2f * nSign, u0, v0)
                    pushVert(o, x01, y1, z01, x01 * 2f * nSign, y1 * 2f * nSign, z01 * 2f * nSign, u0, v1)
                    pushVert(o, x11, y1, z11, x11 * 2f * nSign, y1 * 2f * nSign, z11 * 2f * nSign, u1, v1)

                    pushVert(o, x00, y0, z00, x00 * 2f * nSign, y0 * 2f * nSign, z00 * 2f * nSign, u0, v0)
                    pushVert(o, x11, y1, z11, x11 * 2f * nSign, y1 * 2f * nSign, z11 * 2f * nSign, u1, v1)
                    pushVert(o, x10, y0, z10, x10 * 2f * nSign, y0 * 2f * nSign, z10 * 2f * nSign, u1, v0)
                } else {
                    pushVert(o, x00, y0, z00, x00 * 2f * nSign, y0 * 2f * nSign, z00 * 2f * nSign, u0, v0)
                    pushVert(o, x11, y1, z11, x11 * 2f * nSign, y1 * 2f * nSign, z11 * 2f * nSign, u1, v1)
                    pushVert(o, x01, y1, z01, x01 * 2f * nSign, y1 * 2f * nSign, z01 * 2f * nSign, u0, v1)

                    pushVert(o, x00, y0, z00, x00 * 2f * nSign, y0 * 2f * nSign, z00 * 2f * nSign, u0, v0)
                    pushVert(o, x10, y0, z10, x10 * 2f * nSign, y0 * 2f * nSign, z10 * 2f * nSign, u1, v0)
                    pushVert(o, x11, y1, z11, x11 * 2f * nSign, y1 * 2f * nSign, z11 * 2f * nSign, u1, v1)
                }
            }
        }
        return GlMesh(o.toFloatArray())
    }

    /** Flat ground-level fan sector pointing along +Z for guard vision cones. */
    fun createVisionCone(halfAngleDeg: Float = 35f, segments: Int = 18): GlMesh {
        val o = mutableListOf<Float>()
        val start = -halfAngleDeg
        val step = (halfAngleDeg * 2f) / segments
        for (i in 0 until segments) {
            val a0 = degToRad(start + i * step)
            val a1 = degToRad(start + (i + 1) * step)
            pushVert(o, 0f, 0f, 0f, 0f, 1f, 0f, 0.5f, 0f)
            pushVert(o, sin(a0), 0f, cos(a0), 0f, 1f, 0f, 0f, 1f)
            pushVert(o, sin(a1), 0f, cos(a1), 0f, 1f, 0f, 1f, 1f)
        }
        return GlMesh(o.toFloatArray())
    }

    /**
     * Curved 3D ribbon sweeping around the local Y axis for shadow-slash arcs & vortices.
     * UV layout: u = 0 (trailing tail) .. 1 (leading blade tip), v = 0 (inner) .. 1 (outer).
     */
    fun createSweepRibbonMesh(
        startAngleDeg: Float,
        endAngleDeg: Float,
        innerRadius: Float,
        outerRadius: Float,
        yStart: Float,
        yEnd: Float,
        yArch: Float = 0f,
        tiltDeg: Float = 0f,
        segments: Int = 28
    ): GlMesh {
        val o = mutableListOf<Float>()
        val tiltRad = degToRad(tiltDeg)
        val ct = cos(tiltRad)
        val st = sin(tiltRad)

        fun point(t: Float, radialFrac: Float): Triple<Float, Float, Float> {
            val ang = degToRad(startAngleDeg + (endAngleDeg - startAngleDeg) * t)
            // Organic ribbon taper: slim at tail, broad through body, sharpened at tip
            val widthEnv = sin(t * PI).toFloat().let { it * 0.65f + 0.35f }
            val midR = (innerRadius + outerRadius) * 0.5f
            val halfW = (outerRadius - innerRadius) * 0.5f * widthEnv
            val r = midR + (radialFrac - 0.5f) * 2f * halfW
            val arch = sin(t * PI).toFloat() * yArch
            val baseY = yStart + (yEnd - yStart) * t + arch
            val lx = sin(ang) * r
            val lz = cos(ang) * r
            // Bank/tilt ribbon subtly along Z so cross-section has 3D thickness from low angles
            val ry = baseY * ct - lx * st * 0.25f + (radialFrac - 0.5f) * sin(t * PI).toFloat() * 0.08f
            val rx = lx * ct + baseY * st * 0.12f
            return Triple(rx, ry, lz)
        }

        for (i in 0 until segments) {
            val t0 = i.toFloat() / segments
            val t1 = (i + 1).toFloat() / segments
            val (x00, y00, z00) = point(t0, 0f)
            val (x01, y01, z01) = point(t0, 1f)
            val (x10, y10, z10) = point(t1, 0f)
            val (x11, y11, z11) = point(t1, 1f)

            pushVert(o, x00, y00, z00, 0f, 1f, 0f, t0, 0f)
            pushVert(o, x01, y01, z01, 0f, 1f, 0f, t0, 1f)
            pushVert(o, x11, y11, z11, 0f, 1f, 0f, t1, 1f)

            pushVert(o, x00, y00, z00, 0f, 1f, 0f, t0, 0f)
            pushVert(o, x11, y11, z11, 0f, 1f, 0f, t1, 1f)
            pushVert(o, x10, y10, z10, 0f, 1f, 0f, t1, 0f)
        }
        return GlMesh(o.toFloatArray())
    }
}
