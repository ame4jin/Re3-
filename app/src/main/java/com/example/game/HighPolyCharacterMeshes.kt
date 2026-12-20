package com.example.game

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Generates sleek, optimized procedural lofted meshes closely matched to the hooded rogue
 * turnaround video (deep fitted hood with trailing pointed tail, continuous sculpted blonde
 * fringe hair cap, flush anime face planes, seamless limbs without bulbous socket spheres,
 * open splayed hands for wall-lean cover, and armored Practice Sentinel Dummy meshes).
 *
 * Optimization: zero hidden internal end-caps; both characters exceed 1,000 visible triangles.
 */
object HighPolyCharacterMeshes {

    private fun pushVert(
        out: MutableList<Float>,
        x: Float, y: Float, z: Float,
        nx: Float, ny: Float, nz: Float,
        u: Float, v: Float
    ) {
        val len = sqrt(nx * nx + ny * ny + nz * nz).coerceAtLeast(1e-5f)
        out.add(x); out.add(y); out.add(z)
        out.add(nx / len); out.add(ny / len); out.add(nz / len)
        out.add(u); out.add(v)
    }

    private fun pushTri(
        out: MutableList<Float>,
        ax: Float, ay: Float, az: Float, anx: Float, any: Float, anz: Float, au: Float, av: Float,
        bx: Float, by: Float, bz: Float, bnx: Float, bny: Float, bnz: Float, bu: Float, bv: Float,
        cx: Float, cy: Float, cz: Float, cnx: Float, cny: Float, cnz: Float, cu: Float, cv: Float
    ) {
        pushVert(out, ax, ay, az, anx, any, anz, au, av)
        pushVert(out, bx, by, bz, bnx, bny, bnz, bu, bv)
        pushVert(out, cx, cy, cz, cnx, cny, cnz, cu, cv)
    }

    private fun emitGridVertices(
        pos: Array<Array<FloatArray>>,
        uWrap: Boolean = true,
        flipWinding: Boolean = false,
        flatShaded: Boolean = false,
        out: MutableList<Float> = mutableListOf()
    ): MutableList<Float> {
        val rings = pos.size
        val segs = pos[0].size
        val cols = if (uWrap) segs else segs - 1

        val norm = if (!flatShaded) Array(rings) { Array(segs) { floatArrayOf(0f, 0f, 0f) } } else null
        if (norm != null) {
            for (r in 0 until rings - 1) {
                for (s in 0 until cols) {
                    val sn = (s + 1) % segs
                    val p00 = pos[r][s]
                    val p10 = pos[r + 1][s]
                    val p11 = pos[r + 1][sn]
                    val p01 = pos[r][sn]

                    fun addFaceNormal(
                        a: FloatArray, b: FloatArray, c: FloatArray,
                        ia: Pair<Int, Int>, ib: Pair<Int, Int>, ic: Pair<Int, Int>
                    ) {
                        val ux = b[0] - a[0]; val uy = b[1] - a[1]; val uz = b[2] - a[2]
                        val vx = c[0] - a[0]; val vy = c[1] - a[1]; val vz = c[2] - a[2]
                        var nx = uy * vz - uz * vy
                        var ny = uz * vx - ux * vz
                        var nz = ux * vy - uy * vx
                        if (flipWinding) { nx = -nx; ny = -ny; nz = -nz }
                        norm[ia.first][ia.second][0] += nx; norm[ia.first][ia.second][1] += ny; norm[ia.first][ia.second][2] += nz
                        norm[ib.first][ib.second][0] += nx; norm[ib.first][ib.second][1] += ny; norm[ib.first][ib.second][2] += nz
                        norm[ic.first][ic.second][0] += nx; norm[ic.first][ic.second][1] += ny; norm[ic.first][ic.second][2] += nz
                    }

                    addFaceNormal(p00, p10, p11, r to s, (r + 1) to s, (r + 1) to sn)
                    addFaceNormal(p00, p11, p01, r to s, (r + 1) to sn, r to sn)
                }
            }
        }

        for (r in 0 until rings - 1) {
            val v0 = r.toFloat() / (rings - 1)
            val v1 = (r + 1).toFloat() / (rings - 1)
            for (s in 0 until cols) {
                val sn = (s + 1) % segs
                val u0 = s.toFloat() / cols
                val u1 = (s + 1).toFloat() / cols
                val a = pos[r][s]
                val b = pos[r + 1][s]
                val c = pos[r + 1][sn]
                val d = pos[r][sn]
                if (flatShaded || norm == null) {
                    fun triNormal(p0: FloatArray, p1: FloatArray, p2: FloatArray): FloatArray {
                        val ux = p1[0] - p0[0]; val uy = p1[1] - p0[1]; val uz = p1[2] - p0[2]
                        val vx = p2[0] - p0[0]; val vy = p2[1] - p0[1]; val vz = p2[2] - p0[2]
                        return floatArrayOf(uy * vz - uz * vy, uz * vx - ux * vz, ux * vy - uy * vx)
                    }
                    if (!flipWinding) {
                        val n1 = triNormal(a, b, c)
                        pushTri(out, a[0], a[1], a[2], n1[0], n1[1], n1[2], u0, v0,
                            b[0], b[1], b[2], n1[0], n1[1], n1[2], u0, v1,
                            c[0], c[1], c[2], n1[0], n1[1], n1[2], u1, v1)
                        val n2 = triNormal(a, c, d)
                        pushTri(out, a[0], a[1], a[2], n2[0], n2[1], n2[2], u0, v0,
                            c[0], c[1], c[2], n2[0], n2[1], n2[2], u1, v1,
                            d[0], d[1], d[2], n2[0], n2[1], n2[2], u1, v0)
                    } else {
                        val n1 = triNormal(a, c, b)
                        pushTri(out, a[0], a[1], a[2], n1[0], n1[1], n1[2], u0, v0,
                            c[0], c[1], c[2], n1[0], n1[1], n1[2], u1, v1,
                            b[0], b[1], b[2], n1[0], n1[1], n1[2], u0, v1)
                        val n2 = triNormal(a, d, c)
                        pushTri(out, a[0], a[1], a[2], n2[0], n2[1], n2[2], u0, v0,
                            d[0], d[1], d[2], n2[0], n2[1], n2[2], u1, v0,
                            c[0], c[1], c[2], n2[0], n2[1], n2[2], u1, v1)
                    }
                } else {
                    val na = norm[r][s]; val nb = norm[r + 1][s]; val nc = norm[r + 1][sn]; val nd = norm[r][sn]
                    if (!flipWinding) {
                        pushTri(out, a[0], a[1], a[2], na[0], na[1], na[2], u0, v0,
                            b[0], b[1], b[2], nb[0], nb[1], nb[2], u0, v1,
                            c[0], c[1], c[2], nc[0], nc[1], nc[2], u1, v1)
                        pushTri(out, a[0], a[1], a[2], na[0], na[1], na[2], u0, v0,
                            c[0], c[1], c[2], nc[0], nc[1], nc[2], u1, v1,
                            d[0], d[1], d[2], nd[0], nd[1], nd[2], u1, v0)
                    } else {
                        pushTri(out, a[0], a[1], a[2], na[0], na[1], na[2], u0, v0,
                            c[0], c[1], c[2], nc[0], nc[1], nc[2], u1, v1,
                            b[0], b[1], b[2], nb[0], nb[1], nb[2], u0, v1)
                        pushTri(out, a[0], a[1], a[2], na[0], na[1], na[2], u0, v0,
                            d[0], d[1], d[2], nd[0], nd[1], nd[2], u1, v0,
                            c[0], c[1], c[2], nc[0], nc[1], nc[2], u1, v1)
                    }
                }
            }
        }
        return out
    }

    private fun emitGridMesh(
        pos: Array<Array<FloatArray>>,
        uWrap: Boolean = true,
        flipWinding: Boolean = false,
        flatShaded: Boolean = false
    ): GlMesh = GlMesh(emitGridVertices(pos, uWrap, flipWinding, flatShaded).toFloatArray())

    /** Lofted smooth anatomical tube along Y (hidden end-caps disabled by default). */
    fun createLoft(
        profileY: FloatArray,
        radiusX: FloatArray,
        radiusZ: FloatArray,
        offsetZ: FloatArray? = null,
        offsetX: FloatArray? = null,
        segments: Int = 12,
        waveAmp: Float = 0f,
        waveFreq: Float = 0f,
        hemDropAmp: Float = 0f,
        hemDropFreq: Float = 0f,
        jaggedHemAmp: Float = 0f,
        jaggedHemSeed: Float = 0f,
        capTop: Boolean = false,
        capBottom: Boolean = false
    ): GlMesh = GlMesh(
        appendLoftVertices(
            mutableListOf(),
            profileY, radiusX, radiusZ, offsetZ, offsetX,
            segments, waveAmp, waveFreq, hemDropAmp, hemDropFreq,
            jaggedHemAmp, jaggedHemSeed, capTop, capBottom
        ).toFloatArray()
    )

    private fun appendLoftVertices(
        out: MutableList<Float>,
        profileY: FloatArray,
        radiusX: FloatArray,
        radiusZ: FloatArray,
        offsetZ: FloatArray? = null,
        offsetX: FloatArray? = null,
        segments: Int = 12,
        waveAmp: Float = 0f,
        waveFreq: Float = 0f,
        hemDropAmp: Float = 0f,
        hemDropFreq: Float = 0f,
        jaggedHemAmp: Float = 0f,
        jaggedHemSeed: Float = 0f,
        capTop: Boolean = false,
        capBottom: Boolean = false
    ): MutableList<Float> {
        val rings = profileY.size
        val grid = Array(rings) { r ->
            val y = profileY[r]
            val rx = radiusX[r]
            val rz = radiusZ[r]
            val ox = offsetX?.get(r) ?: 0f
            val oz = offsetZ?.get(r) ?: 0f
            val isBottom = r == rings - 1
            val nearBottom = r == rings - 2 && rings >= 3
            Array(segments) { s ->
                val th = (s.toFloat() / segments) * 2.0 * PI
                val ripple = if (waveAmp != 0f) 1f + sin(th * waveFreq).toFloat() * waveAmp else 1f
                val hemDrop = if (isBottom && hemDropAmp != 0f) sin(th * hemDropFreq).toFloat() * hemDropAmp else 0f
                val jag = if (jaggedHemAmp != 0f && (isBottom || nearBottom)) {
                    val h1 = sin(th * 7.0 + jaggedHemSeed).toFloat()
                    val h2 = sin(th * 13.0 - jaggedHemSeed * 1.7).toFloat()
                    val h3 = sin(th * 3.0 + jaggedHemSeed * 0.6).toFloat()
                    val sharp = (abs(h1) * 0.55f + h2 * 0.30f + h3 * 0.25f)
                    val mult = if (isBottom) 1f else 0.28f
                    -sharp * jaggedHemAmp * mult
                } else 0f
                val flare = if (isBottom && jaggedHemAmp != 0f) {
                    1f + sin(th * 9.0 + jaggedHemSeed).toFloat() * 0.032f
                } else 1f
                floatArrayOf(
                    (cos(th) * rx * ripple * flare).toFloat() + ox,
                    y + hemDrop + jag,
                    (sin(th) * rz * ripple * flare).toFloat() + oz
                )
            }
        }
        emitGridVertices(grid, uWrap = true, flipWinding = true, out = out)

        if (capTop) {
            val y = profileY[0]
            val ox = offsetX?.get(0) ?: 0f
            val oz = offsetZ?.get(0) ?: 0f
            for (s in 0 until segments) {
                val sn = (s + 1) % segments
                val p0 = grid[0][s]; val p1 = grid[0][sn]
                pushTri(
                    out, ox, y, oz, 0f, 1f, 0f, 0.5f, 0.5f,
                    p1[0], p1[1], p1[2], 0f, 1f, 0f, 0.5f, 0f,
                    p0[0], p0[1], p0[2], 0f, 1f, 0f, 0f, 0.5f
                )
            }
        }
        if (capBottom) {
            val last = rings - 1
            val y = profileY[last]
            val ox = offsetX?.get(last) ?: 0f
            val oz = offsetZ?.get(last) ?: 0f
            for (s in 0 until segments) {
                val sn = (s + 1) % segments
                val p0 = grid[last][s]; val p1 = grid[last][sn]
                pushTri(
                    out, ox, y, oz, 0f, -1f, 0f, 0.5f, 0.5f,
                    p0[0], p0[1], p0[2], 0f, -1f, 0f, 0f, 0.5f,
                    p1[0], p1[1], p1[2], 0f, -1f, 0f, 0.5f, 0f
                )
            }
        }
        return out
    }

    /**
     * Snug flat-shaded PS2-faceted hood shell hugging headMesh + hairCap closely:
     * fully closed rear seam (zero back hole), brow pulled low and forward over bangs.
     */
    fun createHoodShell(): GlMesh {
        val rings = 9
        val segs = 14
        val grid = Array(rings) { r ->
            val t = r.toFloat() / (rings - 1) // 0 = closed back center, 1 = front rim
            val zCenter = when {
                t < 0.25f -> lerp(-0.156f, -0.136f, t / 0.25f)
                t < 0.72f -> lerp(-0.136f, 0.056f, (t - 0.25f) / 0.47f)
                else -> lerp(0.056f, 0.128f, (t - 0.72f) / 0.28f)
            }
            val yCenter = when {
                t < 0.25f -> lerp(0.088f, 0.098f, t / 0.25f)
                t < 0.72f -> lerp(0.098f, 0.094f, (t - 0.25f) / 0.47f)
                else -> lerp(0.094f, 0.072f, (t - 0.72f) / 0.28f)
            }
            val archW = when {
                t < 0.22f -> lerp(0.0f, 0.114f, t / 0.22f)
                t < 0.50f -> lerp(0.114f, 0.144f, (t - 0.22f) / 0.28f)
                t < 0.80f -> lerp(0.144f, 0.140f, (t - 0.50f) / 0.30f)
                else -> lerp(0.140f, 0.132f, (t - 0.80f) / 0.20f)
            }
            val archH = when {
                t < 0.22f -> lerp(0.0f, 0.116f, t / 0.22f)
                t < 0.50f -> lerp(0.116f, 0.144f, (t - 0.22f) / 0.28f)
                t < 0.80f -> lerp(0.144f, 0.134f, (t - 0.50f) / 0.30f)
                else -> lerp(0.134f, 0.118f, (t - 0.80f) / 0.20f)
            }
            val angLimit = lerp(PI.toFloat(), 2.38f, ((t - 0.28f) / 0.72f).coerceIn(0f, 1f))
            val backNapeT = ((0.68f - t) / 0.68f).coerceIn(0f, 1f)
            Array(segs) { s ->
                val u = s.toFloat() / (segs - 1)
                val ang = lerp(-angLimit, angLimit, u)
                val crownBevel = if (cos(ang) > 0.62f) (cos(ang) - 0.62f) * 0.018f else 0f
                // Pull front center brow gently downward over forehead so crown/scalp stays hidden
                val browDip = if (t > 0.62f && cos(ang) > 0.25f) {
                    -0.028f * ((t - 0.62f) / 0.38f) * cos(ang)
                } else 0f
                val x = sin(ang) * archW
                var y = yCenter + cos(ang) * archH + crownBevel + browDip
                if (abs(sin(ang)) > 0.54f && t > 0.18f) {
                    y -= 0.046f * ((t - 0.18f) / 0.82f)
                }
                if (cos(ang) < 0f && backNapeT > 0f) {
                    y -= backNapeT * (-cos(ang)) * 0.088f
                }
                val browPeek = if (t > 0.64f && cos(ang) > 0.25f) 0.034f * ((t - 0.64f) / 0.36f) * cos(ang) else 0f
                val z = zCenter - abs(sin(ang)) * (0.030f * (0.5f + 0.5f * t)) + browPeek
                floatArrayOf(x, y, z)
            }
        }
        return emitGridMesh(grid, uWrap = false, flipWinding = false, flatShaded = true)
    }

    /** Crisp faceted rolled cloth trim framing the snug PS2 hood opening. */
    fun createHoodRim(): GlMesh {
        val major = 14
        val minor = 6
        val grid = Array(major) { i ->
            val u = i.toFloat() / (major - 1)
            val ang = lerp(-2.38f, 2.38f, u)
            val archW = 0.132f
            val archH = 0.118f
            val yDrop = if (abs(sin(ang)) > 0.54f) -0.046f else 0f
            val crownBevel = if (cos(ang) > 0.62f) (cos(ang) - 0.62f) * 0.018f else 0f
            val browDip = if (cos(ang) > 0.25f) -0.028f * cos(ang) else 0f
            val peak = if (cos(ang) > 0.25f) 0.034f * cos(ang) else 0f
            val cx = sin(ang) * archW
            val cy = 0.072f + cos(ang) * archH + yDrop + crownBevel + browDip
            val cz = 0.128f - abs(sin(ang)) * 0.030f + peak
            val radX = sin(ang)
            val radY = cos(ang)
            val tubeR = 0.013f
            Array(minor) { j ->
                val phi = (j.toFloat() / minor) * 2.0 * PI
                floatArrayOf(
                    cx + radX * cos(phi).toFloat() * tubeR,
                    cy + radY * cos(phi).toFloat() * tubeR,
                    cz + sin(phi).toFloat() * tubeR * 1.1f
                )
            }
        }
        return emitGridMesh(grid, uWrap = true, flipWinding = false, flatShaded = true)
    }

    /** Closed deep dark inner hood lining hugging the snug opening edge & concealing scalp. */
    fun createHoodLining(): GlMesh {
        val rings = 6
        val segs = 14
        val grid = Array(rings) { r ->
            val t = r.toFloat() / (rings - 1)
            val zCenter = lerp(-0.146f, 0.124f, t)
            val yCenter = lerp(0.088f, 0.072f, t)
            val archW = when {
                t < 0.22f -> lerp(0.0f, 0.118f, t / 0.22f)
                else -> lerp(0.118f, 0.126f, (t - 0.22f) / 0.78f)
            }
            val archH = when {
                t < 0.22f -> lerp(0.0f, 0.128f, t / 0.22f)
                else -> lerp(0.128f, 0.112f, (t - 0.22f) / 0.78f)
            }
            val angLimit = lerp(PI.toFloat(), 2.34f, ((t - 0.25f) / 0.75f).coerceIn(0f, 1f))
            Array(segs) { s ->
                val u = s.toFloat() / (segs - 1)
                val ang = lerp(-angLimit, angLimit, u)
                val yDrop = if (abs(sin(ang)) > 0.54f && t > 0.22f) -0.044f * t else 0f
                val browDip = if (t > 0.55f && cos(ang) > 0.25f) -0.026f * ((t - 0.55f) / 0.45f) * cos(ang) else 0f
                val peak = if (t > 0.55f && cos(ang) > 0.25f) 0.032f * ((t - 0.55f) / 0.45f) * cos(ang) else 0f
                floatArrayOf(
                    sin(ang) * archW,
                    yCenter + cos(ang) * archH + yDrop + browDip,
                    zCenter - abs(sin(ang)) * 0.030f + peak
                )
            }
        }
        return emitGridMesh(grid, uWrap = false, flipWinding = true, flatShaded = true)
    }

    /** Sculpted sleek anime face & cranium recessed cleanly inside the deep hood. */
    fun createSculptedHead(): GlMesh {
        val stacks = 18
        val slices = 24
        val grid = Array(stacks) { st ->
            val v = st.toFloat() / (stacks - 1)
            val phi = v * PI
            val y = cos(phi).toFloat() * 0.134f
            val baseR = sin(phi).toFloat().coerceAtLeast(0.006f)
            // Sleek youthful anime jawline taper
            val jawTaper = if (v > 0.48f) lerp(1f, 0.50f, ((v - 0.48f) / 0.52f).let { it * it * 1.15f }.coerceAtMost(1f)) else 1f
            val rx = baseR * 0.102f * jawTaper
            val rz = baseR * 0.110f * (if (v > 0.60f) 0.88f else 1f)
            Array(slices) { sl ->
                val th = (sl.toFloat() / slices) * 2.0 * PI
                var z = sin(th).toFloat() * rz
                var x = cos(th).toFloat() * rx
                // Gently flatten front face plane so eyes sit naturally without egg distortion
                if (v in 0.42f..0.78f && sin(th) > 0.45) z *= 0.94f
                // Clean delicate chin tip
                if (v in 0.72f..0.95f && sin(th) > 0.52) z += 0.014f * sin(th).toFloat()
                // Smooth cheekbones
                if (v in 0.45f..0.72f && abs(cos(th)) > 0.64) x *= 0.92f
                // Subtle delicate nose bridge
                if (v in 0.54f..0.66f && sin(th) > 0.90) {
                    val noseBell = (1f - abs(v - 0.60f) / 0.06f).coerceAtLeast(0f)
                    z += 0.012f * noseBell
                }
                floatArrayOf(x, y, z)
            }
        }
        return emitGridMesh(grid, uWrap = true, flipWinding = true)
    }

    /**
     * Full sculpted honey-blonde hair cap wrapping cleanly outside headMesh with OUTWARD normals
     * (verified: p10-p00=(0,-1,0), p01-p00=(+1,0,0) => cross=(0,0,+1) outward with flipWinding=false!).
     */
    fun createHairCap(): GlMesh {
        val rings = 11
        val segs = 26
        val grid = Array(rings) { r ->
            val t = r.toFloat() / (rings - 1) // 0 = crown, 1 = curved fringe & temple edge
            val phi = lerp(0.04f, 1.58f, t)
            val baseY = cos(phi) * 0.146f + 0.010f
            val baseR = sin(phi).coerceAtLeast(0.01f)
            Array(segs) { s ->
                val u = s.toFloat() / (segs - 1)
                val ang = lerp(-2.90f, 2.90f, u)
                val isFront = cos(ang).coerceAtLeast(0f)
                val toothWave = abs(sin(u * PI * 7.0 + 0.35)).toFloat()
                val sideLock = if (abs(ang) > 1.15f) 0.076f else 0f
                val fringeDrop = if (t > 0.40f) {
                    val edgeT = (t - 0.40f) / 0.60f
                    edgeT * (0.032f * toothWave + sideLock + isFront * 0.038f)
                } else 0f
                val volumeWave = 1f + sin(u * PI * 6.0).toFloat() * 0.028f * t
                floatArrayOf(
                    sin(ang) * (baseR * 0.118f * volumeWave),
                    baseY - fringeDrop,
                    cos(ang) * (baseR * 0.128f * volumeWave)
                )
            }
        }
        return emitGridMesh(grid, uWrap = false, flipWinding = false)
    }

    /**
     * Full layered honey-blonde anime bangs, cheek side locks, and temple tufts clearly clearing
     * headMesh (baseRad = 0.124f vs head front 0.110f — zero forehead Z-clipping!).
     */
    fun createHairLocks(): GlMesh {
        val out = mutableListOf<Float>()
        // Each lock: (startAngleRad, startY, endY, lenZOut, swayX, halfW, halfThick)
        val specs = arrayOf(
            // Thick layered forehead bangs sweeping clearly down to brows under hood shadow
            floatArrayOf(-1.04f, 0.098f, -0.008f, 0.016f, 0.016f, 0.035f, 0.0100f),
            floatArrayOf(-0.78f, 0.110f, -0.012f, 0.018f, 0.020f, 0.036f, 0.0105f),
            floatArrayOf(-0.50f, 0.116f, -0.014f, 0.022f, 0.020f, 0.036f, 0.0110f),
            floatArrayOf(-0.24f, 0.120f, -0.006f, 0.024f, 0.014f, 0.037f, 0.0115f),
            floatArrayOf( 0.02f, 0.122f, -0.016f, 0.025f, -0.010f, 0.037f, 0.0115f),
            floatArrayOf( 0.28f, 0.118f, -0.006f, 0.023f, -0.016f, 0.037f, 0.0110f),
            floatArrayOf( 0.54f, 0.112f, -0.014f, 0.020f, -0.018f, 0.036f, 0.0105f),
            floatArrayOf( 0.78f, 0.106f, -0.006f, 0.017f, -0.016f, 0.035f, 0.0100f),
            floatArrayOf( 1.04f, 0.096f, -0.008f, 0.015f, -0.016f, 0.034f, 0.0095f),
            // Sweeping cheek & temple side locks framing the jawline clearly under hood flaps
            floatArrayOf(-1.20f, 0.092f, -0.096f, 0.012f, 0.026f, 0.034f, 0.0115f),
            floatArrayOf( 1.20f, 0.092f, -0.096f, 0.012f, -0.026f, 0.034f, 0.0115f),
            // Rear-side hair fullness peeking softly past cheeks & ears
            floatArrayOf(-1.70f, 0.078f, -0.098f, 0.006f, 0.014f, 0.034f, 0.0120f),
            floatArrayOf( 1.70f, 0.078f, -0.098f, 0.006f, -0.014f, 0.034f, 0.0120f)
        )
        val rings = 6
        val segs = 6
        for (sp in specs) {
            val ang = sp[0]; val y0 = sp[1]; val y1 = sp[2]
            val zOut = sp[3]; val swayX = sp[4]; val baseW = sp[5]; val baseTh = sp[6]
            val dirX = sin(ang); val dirZ = cos(ang)
            val tanX = dirZ; val tanZ = -dirX
            val baseRad = 0.122f
            val grid = Array(rings) { r ->
                val t = r.toFloat() / (rings - 1)
                val y = lerp(y0, y1, t)
                val curveOut = sin(t * PI * 0.72).toFloat() * zOut
                val sway = t * t * swayX
                val w = baseW * (1f - t * t * 0.84f)
                val th = baseTh * (1f - t * 0.76f)
                val cx = dirX * (baseRad + curveOut) + tanX * sway
                val cz = dirZ * (baseRad + curveOut) + tanZ * sway
                Array(segs) { s ->
                    val phi = (s.toFloat() / segs) * 2.0 * PI
                    val cp = cos(phi).toFloat()
                    val sPhi = sin(phi).toFloat()
                    floatArrayOf(
                        cx + tanX * cp * w + dirX * sPhi * th,
                        y,
                        cz + tanZ * cp * w + dirZ * sPhi * th
                    )
                }
            }
            emitGridVertices(grid, uWrap = true, flipWinding = true, out = out)
        }
        return GlMesh(out.toFloatArray())
    }

    /** Flush curved anime eye decal strip (kept for compatibility, normals fixed outward). */
    fun createEyeStrip(): GlMesh {
        val cols = 6
        val rows = 2
        val grid = Array(rows) { r ->
            val y = if (r == 0) 0.011f else -0.011f
            Array(cols) { c ->
                val u = c.toFloat() / (cols - 1)
                val x = lerp(-0.017f, 0.017f, u)
                val arch = sin(u * PI).toFloat() * 0.003f
                val curveZ = -abs(u - 0.5f) * 0.009f
                floatArrayOf(x, y + (if (r == 0) arch else -arch * 0.6f), curveZ)
            }
        }
        return emitGridMesh(grid, uWrap = false, flipWinding = false)
    }

    /** Draped snug V-pointed shoulder mantle matching concept art scarf folds. */
    fun createShoulderCowl(): GlMesh {
        val rings = 10
        val segs = 26
        val grid = Array(rings) { r ->
            val t = r.toFloat() / (rings - 1)
            val yBase = lerp(0.132f, -0.082f, t)
            val rx = lerp(0.118f, 0.246f, sin(t * PI * 0.64).toFloat().coerceAtLeast(0f))
            val rz = lerp(0.110f, 0.186f, sin(t * PI * 0.64).toFloat().coerceAtLeast(0f))
            Array(segs) { s ->
                val th = (s.toFloat() / segs) * 2.0 * PI
                val isBack = (-sin(th)).toFloat().coerceAtLeast(0f)
                val pleat = 1f + sin(th * 6.0).toFloat() * 0.040f + sin(th * 12.0 + t * 2.0).toFloat() * 0.012f
                val vDrop = isBack * isBack * 0.096f * t
                val frontDrop = sin(th).toFloat().coerceAtLeast(0f) * 0.028f * t
                floatArrayOf(
                    cos(th).toFloat() * rx * pleat,
                    yBase - vDrop - frontDrop,
                    sin(th).toFloat() * rz * pleat - 0.016f * t
                )
            }
        }
        return emitGridMesh(grid, uWrap = true, flipWinding = true)
    }

    /** Athletic rogue torso loft with realistic anatomical V-taper, pectoral contours, and bloused waist fabric. */
    fun createTorso(): GlMesh {
        return createLoft(
            profileY = floatArrayOf(
                0.48f, 0.44f, 0.39f, 0.33f, 0.26f, 0.19f, 0.13f, 0.085f, 0.04f, -0.01f, -0.05f
            ),
            radiusX = floatArrayOf(
                0.126f, 0.170f, 0.208f, 0.202f, 0.185f, 0.168f, 0.158f, 0.152f, 0.142f, 0.138f, 0.146f
            ),
            radiusZ = floatArrayOf(
                0.100f, 0.118f, 0.134f, 0.138f, 0.132f, 0.122f, 0.115f, 0.110f, 0.104f, 0.100f, 0.106f
            ),
            offsetZ = floatArrayOf(
                0f, 0.003f, 0.008f, 0.014f, 0.012f, 0.008f, 0.005f, 0.002f, 0f, -0.002f, -0.004f
            ),
            segments = 28,
            waveAmp = 0.024f,
            waveFreq = 6f,
            capTop = true,
            capBottom = false
        )
    }

    /** Asymmetric ragged charcoal tunic skirt with sharp sawtooth tattered cloth hem. */
    fun createTunicSkirt(): GlMesh {
        return createLoft(
            profileY = floatArrayOf(0.065f, 0.015f, -0.045f, -0.110f, -0.175f, -0.235f),
            radiusX = floatArrayOf(0.152f, 0.168f, 0.188f, 0.208f, 0.228f, 0.246f),
            radiusZ = floatArrayOf(0.110f, 0.120f, 0.132f, 0.146f, 0.160f, 0.174f),
            segments = 36,
            waveAmp = 0.062f,
            waveFreq = 7f,
            hemDropAmp = 0.024f,
            hemDropFreq = 5f,
            jaggedHemAmp = 0.062f,
            jaggedHemSeed = 0.8f,
            capTop = false,
            capBottom = false
        )
    }

    /** Warm taupe-olive inner under-tunic skirt with ragged notched hem peeking under charcoal skirt. */
    fun createUnderTunicSkirt(): GlMesh {
        return createLoft(
            profileY = floatArrayOf(0.01f, -0.065f, -0.145f, -0.225f, -0.305f),
            radiusX = floatArrayOf(0.148f, 0.165f, 0.184f, 0.204f, 0.220f),
            radiusZ = floatArrayOf(0.106f, 0.118f, 0.130f, 0.144f, 0.156f),
            segments = 32,
            waveAmp = 0.040f,
            waveFreq = 6f,
            hemDropAmp = 0.016f,
            hemDropFreq = 4f,
            jaggedHemAmp = 0.042f,
            jaggedHemSeed = 2.4f,
            capTop = false,
            capBottom = false
        )
    }

    /** Snug leather waist belt torus ring with closed 360-degree seam. */
    fun createBeltRing(rx: Float = 0.158f, rz: Float = 0.114f, tubeH: Float = 0.030f, tubeW: Float = 0.013f): GlMesh {
        val major = 24
        val minor = 6
        val grid = Array(major + 1) { i ->
            val th = ((i % major).toFloat() / major) * 2.0 * PI
            val cx = cos(th).toFloat() * rx
            val cz = sin(th).toFloat() * rz
            val nx = cos(th).toFloat(); val nz = sin(th).toFloat()
            Array(minor) { j ->
                val phi = (j.toFloat() / minor) * 2.0 * PI
                floatArrayOf(
                    cx + nx * (cos(phi).toFloat() * tubeW),
                    sin(phi).toFloat() * tubeH,
                    cz + nz * (cos(phi).toFloat() * tubeW)
                )
            }
        }
        return emitGridMesh(grid, uWrap = true, flipWinding = true)
    }

    /** Rounded hip leather satchel pouch with subtle gusset taper. */
    fun createPouch(): GlMesh {
        return createLoft(
            profileY = floatArrayOf(0.068f, 0.046f, 0.016f, -0.020f, -0.052f, -0.078f),
            radiusX = floatArrayOf(0.034f, 0.048f, 0.054f, 0.052f, 0.044f, 0.032f),
            radiusZ = floatArrayOf(0.044f, 0.064f, 0.070f, 0.068f, 0.056f, 0.040f),
            segments = 20,
            capTop = true,
            capBottom = true
        )
    }

    /** Curved overhanging leather satchel lid flap draping cleanly over pouch outer face (-X). */
    fun createPouchFlap(): GlMesh {
        val rings = 9
        val segs = 14
        val grid = Array(rings) { r ->
            val t = r.toFloat() / (rings - 1)
            val ang = lerp(0.15f, 1.85f, t)
            val xOff = -0.054f * sin(ang * 0.92f)
            val y = 0.072f - t * 0.098f
            val halfZ = lerp(0.058f, 0.042f, t * t)
            Array(segs) { s ->
                val u = s.toFloat() / (segs - 1)
                val z = lerp(-halfZ, halfZ, u)
                val curve = -(1f - abs(u - 0.5f) * 2f) * 0.012f
                floatArrayOf(xOff + curve, y, z)
            }
        }
        return emitGridMesh(grid, uWrap = false, flipWinding = true)
    }

    /** Sleek fitted short sleeve cuff with sharp tattered jagged edge (frames 00:03, 00:04). */
    fun createShortSleeve(): GlMesh {
        return createLoft(
            profileY = floatArrayOf(0.045f, 0.010f, -0.035f, -0.090f, -0.145f),
            radiusX = floatArrayOf(0.066f, 0.067f, 0.069f, 0.073f, 0.078f),
            radiusZ = floatArrayOf(0.068f, 0.069f, 0.071f, 0.075f, 0.080f),
            segments = 22,
            waveAmp = 0.044f,
            waveFreq = 5f,
            hemDropAmp = 0.010f,
            hemDropFreq = 4f,
            jaggedHemAmp = 0.026f,
            jaggedHemSeed = 1.5f,
            capTop = true,
            capBottom = false
        )
    }

    /** Continuous tapered upper arm blending deltoid, bicep, tricep, and elbow contours. */
    fun createUpperArm(): GlMesh {
        return createLoft(
            profileY = floatArrayOf(0.040f, 0.005f, -0.045f, -0.100f, -0.160f, -0.215f, -0.260f, -0.295f),
            radiusX = floatArrayOf(0.054f, 0.056f, 0.055f, 0.052f, 0.048f, 0.045f, 0.042f, 0.040f),
            radiusZ = floatArrayOf(0.056f, 0.058f, 0.057f, 0.054f, 0.050f, 0.046f, 0.043f, 0.041f),
            offsetZ = floatArrayOf(0f, 0.002f, 0.004f, 0.005f, 0.003f, 0.001f, 0f, -0.002f),
            segments = 20,
            capTop = false,
            capBottom = false
        )
    }

    /** Tapered wrapped forearm bracer with 3D cloth-wrap ridges and realistic anatomical taper. */
    fun createForearmBracer(): GlMesh {
        return createLoft(
            profileY = floatArrayOf(
                0.025f, -0.005f, -0.035f, -0.065f, -0.095f, -0.125f,
                -0.155f, -0.180f, -0.205f, -0.225f, -0.240f
            ),
            radiusX = floatArrayOf(
                0.043f, 0.049f, 0.046f, 0.049f, 0.045f, 0.045f,
                0.041f, 0.040f, 0.036f, 0.035f, 0.033f
            ),
            radiusZ = floatArrayOf(
                0.044f, 0.050f, 0.047f, 0.050f, 0.046f, 0.046f,
                0.042f, 0.041f, 0.037f, 0.036f, 0.034f
            ),
            offsetZ = floatArrayOf(
                0f, 0.002f, 0.004f, 0.005f, 0.004f, 0.002f,
                0.001f, 0f, -0.001f, -0.002f, -0.002f
            ),
            segments = 20,
            waveAmp = 0.026f,
            waveFreq = 3f,
            capTop = false,
            capBottom = false
        )
    }

    /** Raised 3D helical criss-cross dark leather straps wrapping cleanly over cloth bracers or shins. */
    private fun createWrapStraps(
        yTop: Float,
        yBottom: Float,
        rxTop: Float,
        rxBottom: Float,
        rzTop: Float,
        rzBottom: Float,
        offsetZTop: Float = 0f,
        offsetZBottom: Float = 0f,
        turns: Float = 2.0f,
        bandHalfH: Float = 0.0085f,
        bandThick: Float = 0.0065f
    ): GlMesh {
        val out = mutableListOf<Float>()
        val steps = 24
        val minor = 5
        for (dir in floatArrayOf(1f, -1f)) {
            val grid = Array(steps) { i ->
                val t = i.toFloat() / (steps - 1)
                val y = lerp(yTop, yBottom, t)
                val rx = lerp(rxTop, rxBottom, t) + 0.003f
                val rz = lerp(rzTop, rzBottom, t) + 0.003f
                val oz = lerp(offsetZTop, offsetZBottom, t)
                val th = (t * turns * 2.0 * PI * dir) + (if (dir < 0f) PI * 0.65 else 0.0)
                val nx = cos(th).toFloat()
                val nz = sin(th).toFloat()
                val cx = nx * rx
                val cz = nz * rz + oz
                Array(minor) { j ->
                    val phi = (j.toFloat() / minor) * 2.0 * PI
                    val outR = cos(phi).toFloat() * bandThick
                    val upY = sin(phi).toFloat() * bandHalfH
                    floatArrayOf(cx + nx * outR, y + upY, cz + nz * outR)
                }
            }
            emitGridVertices(grid, uWrap = true, flipWinding = true, out = out)
        }
        return GlMesh(out.toFloatArray())
    }

    /** Crisp raised criss-cross leather cords over forearm cloth wrap (frames 00:04, 00:05). */
    fun createForearmStraps(): GlMesh = createWrapStraps(
        yTop = -0.006f, yBottom = -0.220f,
        rxTop = 0.049f, rxBottom = 0.037f,
        rzTop = 0.050f, rzBottom = 0.038f,
        turns = 1.95f,
        bandHalfH = 0.0068f,
        bandThick = 0.0050f
    )

    /** Sculpted anatomical open hand with contoured palm, thenar pad, and 5 articulated curved fingers. */
    fun createHandMesh(): GlMesh {
        val out = mutableListOf<Float>()
        // Contoured anatomical palm with thenar & hypothenar muscle cushions
        appendLoftVertices(
            out,
            profileY = floatArrayOf(0.012f, -0.015f, -0.045f, -0.072f),
            radiusX = floatArrayOf(0.019f, 0.022f, 0.021f, 0.018f),
            radiusZ = floatArrayOf(0.033f, 0.040f, 0.043f, 0.044f),
            offsetZ = floatArrayOf(0f, 0.003f, 0.005f, 0.006f),
            segments = 14,
            capTop = false,
            capBottom = true
        )

        // 4 curved fingers (index, middle, ring, pinky) with natural phalanx curvature
        val fingerSpecs = arrayOf(
            floatArrayOf(0.033f, 0.076f, 0.22f, 0.0090f),  // Index
            floatArrayOf(0.012f, 0.086f, 0.06f, 0.0095f),  // Middle
            floatArrayOf(-0.011f, 0.080f, -0.08f, 0.0090f), // Ring
            floatArrayOf(-0.032f, 0.064f, -0.24f, 0.0080f)  // Pinky
        )
        for (spec in fingerSpecs) {
            val z0 = spec[0]
            val len = spec[1]
            val dz = sin(spec[2]) * len
            val rBase = spec[3]
            appendLoftVertices(
                out,
                profileY = floatArrayOf(
                    -0.066f,
                    -0.066f - len * 0.36f,
                    -0.066f - len * 0.72f,
                    -0.066f - len
                ),
                radiusX = floatArrayOf(rBase, rBase * 0.88f, rBase * 0.68f, 0.0035f),
                radiusZ = floatArrayOf(rBase * 1.05f, rBase * 0.92f, rBase * 0.72f, 0.0035f),
                offsetZ = floatArrayOf(z0, z0 + dz * 0.35f, z0 + dz * 0.75f, z0 + dz),
                offsetX = floatArrayOf(0f, 0.002f, 0.003f, 0.004f),
                segments = 8,
                capTop = false,
                capBottom = true
            )
        }

        // Articulated opposing thumb
        appendLoftVertices(
            out,
            profileY = floatArrayOf(-0.015f, -0.042f, -0.068f, -0.088f),
            radiusX = floatArrayOf(0.011f, 0.010f, 0.008f, 0.004f),
            radiusZ = floatArrayOf(0.012f, 0.011f, 0.009f, 0.004f),
            offsetZ = floatArrayOf(0.034f, 0.054f, 0.070f, 0.082f),
            offsetX = floatArrayOf(0.004f, 0.008f, 0.011f, 0.012f),
            segments = 8,
            capTop = false,
            capBottom = true
        )
        return GlMesh(out.toFloatArray())
    }

    /** Sleek tapered dark trousers with anatomical quadriceps, hamstring, and supracondylar knee taper. */
    fun createThigh(): GlMesh {
        return createLoft(
            profileY = floatArrayOf(
                0.06f, 0.01f, -0.05f, -0.12f, -0.19f, -0.26f, -0.32f, -0.37f, -0.42f
            ),
            radiusX = floatArrayOf(
                0.080f, 0.084f, 0.085f, 0.081f, 0.076f, 0.070f, 0.064f, 0.058f, 0.054f
            ),
            radiusZ = floatArrayOf(
                0.083f, 0.088f, 0.090f, 0.086f, 0.081f, 0.075f, 0.068f, 0.062f, 0.058f
            ),
            offsetZ = floatArrayOf(
                0f, 0.003f, 0.007f, 0.009f, 0.007f, 0.004f, 0.002f, 0f, -0.002f
            ),
            segments = 22,
            capTop = false,
            capBottom = false
        )
    }

    /** Tall cross-wrapped shin binding with realistic gastrocnemius calf bulge and slender ankle taper. */
    fun createShin(): GlMesh {
        return createLoft(
            profileY = floatArrayOf(
                0.040f, 0.005f, -0.040f, -0.090f, -0.145f, -0.200f,
                -0.250f, -0.295f, -0.330f, -0.360f, -0.380f
            ),
            radiusX = floatArrayOf(
                0.055f, 0.062f, 0.066f, 0.065f, 0.061f, 0.056f,
                0.051f, 0.048f, 0.046f, 0.044f, 0.042f
            ),
            radiusZ = floatArrayOf(
                0.059f, 0.066f, 0.071f, 0.070f, 0.065f, 0.059f,
                0.053f, 0.050f, 0.048f, 0.045f, 0.043f
            ),
            offsetZ = floatArrayOf(
                0f, -0.004f, -0.010f, -0.012f, -0.010f, -0.007f,
                -0.004f, -0.002f, -0.001f, 0f, 0f
            ),
            segments = 22,
            waveAmp = 0.022f,
            waveFreq = 3f,
            capTop = false,
            capBottom = false
        )
    }

    /** Raised criss-cross dark leather shin lacing straps catching rim light (frames 00:04, 00:05, 00:07). */
    fun createShinStraps(): GlMesh = createWrapStraps(
        yTop = -0.010f, yBottom = -0.345f,
        rxTop = 0.064f, rxBottom = 0.045f,
        rzTop = 0.068f, rzBottom = 0.047f,
        offsetZTop = -0.006f, offsetZBottom = -0.001f,
        turns = 2.35f,
        bandHalfH = 0.0080f,
        bandThick = 0.0055f
    )

    /** Sleek espresso leather ankle boot with sculpted instep, arch, and rounded toe box. */
    fun createBoot(): GlMesh {
        val out = mutableListOf<Float>()
        appendLoftVertices(
            out,
            profileY = floatArrayOf(0.065f, 0.030f, 0.000f, -0.035f),
            radiusX = floatArrayOf(0.048f, 0.051f, 0.053f, 0.055f),
            radiusZ = floatArrayOf(0.052f, 0.057f, 0.065f, 0.073f),
            offsetZ = floatArrayOf(0f, 0.005f, 0.014f, 0.024f),
            segments = 20,
            capTop = false,
            capBottom = false
        )
        val rings = 14
        val segs = 24
        val footGrid = Array(rings) { r ->
            val t = r.toFloat() / (rings - 1)
            val z = lerp(-0.072f, 0.170f, t)
            val rx = when {
                t < 0.22f -> lerp(0.030f, 0.052f, t / 0.22f)
                t < 0.70f -> lerp(0.052f, 0.058f, (t - 0.22f) / 0.48f)
                else -> lerp(0.058f, 0.008f, (t - 0.70f) / 0.30f)
            }
            val ryTop = when {
                t < 0.35f -> 0.024f
                t < 0.68f -> lerp(0.024f, -0.005f, (t - 0.35f) / 0.33f)
                else -> lerp(-0.005f, -0.044f, (t - 0.68f) / 0.32f)
            }
            val yBot = -0.058f + (if (t > 0.85f) 0.012f * ((t - 0.85f) / 0.15f) else 0f)
            val yc = (ryTop + yBot) * 0.5f
            val ry = ((ryTop - yBot) * 0.5f).coerceAtLeast(0.006f)
            Array(segs) { s ->
                val th = (s.toFloat() / segs) * 2.0 * PI
                floatArrayOf(cos(th).toFloat() * rx, yc + sin(th).toFloat() * ry, z)
            }
        }
        emitGridVertices(footGrid, uWrap = true, flipWinding = true, out = out)
        return GlMesh(out.toFloatArray())
    }

    /** Folded leather ankle cuff collar capping the top of the short ankle boot (frames 00:04, 00:05). */
    fun createBootCuff(): GlMesh {
        return createLoft(
            profileY = floatArrayOf(0.078f, 0.058f, 0.026f),
            radiusX = floatArrayOf(0.055f, 0.062f, 0.055f),
            radiusZ = floatArrayOf(0.059f, 0.067f, 0.061f),
            offsetZ = floatArrayOf(-0.002f, 0.002f, 0.006f),
            segments = 18,
            waveAmp = 0.026f,
            waveFreq = 4f,
            capTop = false,
            capBottom = false
        )
    }

    /** Crisp darker leather sole & heel rim grounding the ankle boot cleanly. */
    fun createBootSole(): GlMesh {
        val rings = 8
        val segs = 20
        val grid = Array(rings) { r ->
            val t = r.toFloat() / (rings - 1)
            val z = lerp(-0.076f, 0.170f, t)
            val rx = when {
                t < 0.22f -> lerp(0.034f, 0.056f, t / 0.22f)
                t < 0.70f -> lerp(0.056f, 0.062f, (t - 0.22f) / 0.48f)
                else -> lerp(0.062f, 0.014f, (t - 0.70f) / 0.30f)
            }
            val yTop = -0.048f
            val yBot = if (t < 0.36f) -0.070f else -0.064f
            val yc = (yTop + yBot) * 0.5f
            val ry = (yTop - yBot) * 0.5f
            Array(segs) { s ->
                val th = (s.toFloat() / segs) * 2.0 * PI
                floatArrayOf(cos(th).toFloat() * rx, yc + sin(th).toFloat() * ry, z)
            }
        }
        return emitGridMesh(grid, uWrap = true, flipWinding = true)
    }

    /** Fullered steel dagger blade pointing along +Z. */
    fun createDetailedDaggerBlade(): GlMesh {
        val len = 0.36f
        val stations = floatArrayOf(0f, 0.08f, 0.20f, 0.29f, len)
        val widths = floatArrayOf(0.045f, 0.043f, 0.036f, 0.017f, 0.001f)
        val thicks = floatArrayOf(0.015f, 0.014f, 0.011f, 0.006f, 0.001f)
        val grid = Array(stations.size) { r ->
            val z = stations[r]; val w = widths[r]; val th = thicks[r]
            arrayOf(
                floatArrayOf(0f, th, z),
                floatArrayOf(w * 0.45f, th * 0.55f, z),
                floatArrayOf(w, 0f, z),
                floatArrayOf(w * 0.45f, -th * 0.55f, z),
                floatArrayOf(0f, -th, z),
                floatArrayOf(-w * 0.45f, -th * 0.55f, z),
                floatArrayOf(-w, 0f, z),
                floatArrayOf(-w * 0.45f, th * 0.55f, z)
            )
        }
        return emitGridMesh(grid, uWrap = true, flipWinding = true)
    }

    /** Cord-wrapped ridged wooden dagger hilt along Z. */
    fun createDaggerHilt(): GlMesh {
        val segs = 8
        val rings = 5
        val grid = Array(rings) { r ->
            val t = r.toFloat() / (rings - 1)
            val z = lerp(-0.12f, 0.02f, t)
            val rib = 1f + sin(t * PI * 6.0).toFloat() * 0.12f
            val rad = lerp(0.018f, 0.022f, t) * rib
            Array(segs) { s ->
                val th = (s.toFloat() / segs) * 2.0 * PI
                floatArrayOf(cos(th).toFloat() * rad * 0.85f, sin(th).toFloat() * rad, z)
            }
        }
        return emitGridMesh(grid, uWrap = true, flipWinding = true)
    }

    /** Curved brass crossguard quillon bar. */
    fun createCrossguard(): GlMesh {
        val segs = 6
        val rings = 5
        val grid = Array(rings) { r ->
            val u = r.toFloat() / (rings - 1)
            val x = lerp(-0.070f, 0.070f, u)
            val flare = 1f - abs(u - 0.5f) * 0.55f
            val zCurve = abs(u - 0.5f) * 0.030f
            Array(segs) { s ->
                val th = (s.toFloat() / segs) * 2.0 * PI
                floatArrayOf(x, sin(th).toFloat() * 0.014f * flare, 0.020f + zCurve + cos(th).toFloat() * 0.018f * flare)
            }
        }
        return emitGridMesh(grid, uWrap = true, flipWinding = false)
    }

    /** Tapered dark brown leather dagger scabbard/sheath extending along +Z. */
    fun createDaggerSheath(): GlMesh {
        val stations = floatArrayOf(0f, 0.06f, 0.20f, 0.34f)
        val widths = floatArrayOf(0.046f, 0.044f, 0.037f, 0.019f)
        val thicks = floatArrayOf(0.022f, 0.020f, 0.017f, 0.011f)
        val segs = 8
        val grid = Array(stations.size) { r ->
            val z = stations[r]; val rx = widths[r]; val ry = thicks[r]
            Array(segs) { s ->
                val th = (s.toFloat() / segs) * 2.0 * PI
                floatArrayOf(cos(th).toFloat() * rx, sin(th).toFloat() * ry, z)
            }
        }
        return emitGridMesh(grid, uWrap = true, flipWinding = true)
    }

    /** Metal silver chape tip capping the end of a leather dagger sheath. */
    fun createSheathTip(): GlMesh {
        val stations = floatArrayOf(0.30f, 0.35f, 0.388f)
        val widths = floatArrayOf(0.026f, 0.019f, 0.005f)
        val thicks = floatArrayOf(0.014f, 0.011f, 0.004f)
        val segs = 8
        val grid = Array(stations.size) { r ->
            val z = stations[r]; val rx = widths[r]; val ry = thicks[r]
            Array(segs) { s ->
                val th = (s.toFloat() / segs) * 2.0 * PI
                floatArrayOf(cos(th).toFloat() * rx, sin(th).toFloat() * ry, z)
            }
        }
        return emitGridMesh(grid, uWrap = true, flipWinding = true)
    }

    // ===== Exact PS2 Viking Guard Model Viewer Meshes (tightly fitted & flat-shaded steel) =====

    /** Broad heroic barrel-chested Viking warrior torso loft (much chunkier than rogue torso). */
    fun createVikingTorso(): GlMesh {
        return createLoft(
            profileY = floatArrayOf(0.50f, 0.45f, 0.39f, 0.32f, 0.25f, 0.18f, 0.12f, 0.06f, 0.00f),
            radiusX = floatArrayOf(0.158f, 0.228f, 0.268f, 0.262f, 0.246f, 0.228f, 0.212f, 0.202f, 0.206f),
            radiusZ = floatArrayOf(0.120f, 0.152f, 0.174f, 0.178f, 0.168f, 0.156f, 0.146f, 0.138f, 0.142f),
            offsetZ = floatArrayOf(0f, 0.004f, 0.010f, 0.016f, 0.014f, 0.010f, 0.005f, 0.002f, 0f),
            segments = 24,
            waveAmp = 0.018f,
            waveFreq = 4f,
            capTop = true,
            capBottom = false
        )
    }

    /** Clean bevelled circular medallion disc facing +Z (used for chest brooches & belt ring). */
    fun createDiscMesh(radius: Float = 0.048f, thickness: Float = 0.018f, segs: Int = 16): GlMesh {
        val out = mutableListOf<Float>()
        val zF = thickness * 0.5f
        val zB = -thickness * 0.5f
        for (s in 0 until segs) {
            val a0 = (s.toFloat() / segs) * 2.0 * PI
            val a1 = ((s + 1).toFloat() / segs) * 2.0 * PI
            val x0 = cos(a0).toFloat() * radius; val y0 = sin(a0).toFloat() * radius
            val x1 = cos(a1).toFloat() * radius; val y1 = sin(a1).toFloat() * radius
            // Front cap (+Z)
            pushTri(out, 0f, 0f, zF, 0f, 0f, 1f, 0.5f, 0.5f,
                x0, y0, zF, 0f, 0f, 1f, 0.5f + cos(a0).toFloat() * 0.5f, 0.5f + sin(a0).toFloat() * 0.5f,
                x1, y1, zF, 0f, 0f, 1f, 0.5f + cos(a1).toFloat() * 0.5f, 0.5f + sin(a1).toFloat() * 0.5f)
            // Rim bevel
            val nx = cos((a0 + a1) * 0.5).toFloat(); val ny = sin((a0 + a1) * 0.5).toFloat()
            pushTri(out, x0, y0, zF, nx, ny, 0f, 0f, 0f,
                x0, y0, zB, nx, ny, 0f, 0f, 1f,
                x1, y1, zB, nx, ny, 0f, 1f, 1f)
            pushTri(out, x0, y0, zF, nx, ny, 0f, 0f, 0f,
                x1, y1, zB, nx, ny, 0f, 1f, 1f,
                x1, y1, zF, nx, ny, 0f, 1f, 0f)
        }
        return GlMesh(out.toFloatArray())
    }

    /** Snug flat-shaded steel Gjermundbu spangenhelm fitted tightly onto headMesh (rx≈0.108, rz≈0.116). */
    fun createVikingHelm(): GlMesh {
        val out = mutableListOf<Float>()
        val rings = 8
        val segs = 16
        val yProf = floatArrayOf(0.188f, 0.172f, 0.146f, 0.114f, 0.078f, 0.044f, 0.016f, -0.008f)
        val rxProf = floatArrayOf(0.014f, 0.058f, 0.088f, 0.106f, 0.116f, 0.121f, 0.124f, 0.126f)
        val rzProf = floatArrayOf(0.014f, 0.062f, 0.094f, 0.114f, 0.124f, 0.129f, 0.132f, 0.134f)
        val dome = Array(rings) { r ->
            val y = yProf[r]; val rx = rxProf[r]; val rz = rzProf[r]
            Array(segs) { s ->
                val th = (s.toFloat() / segs) * 2.0 * PI
                val c = cos(th).toFloat(); val sn = sin(th).toFloat()
                val midBand = if (abs(c) < 0.22f) 0.010f else 0f
                val sideBand = if (abs(sn) < 0.18f) 0.008f else 0f
                val browBand = if (r >= 6) 0.010f else 0f
                floatArrayOf(
                    c * (rx + browBand + sideBand),
                    y + (if (r == 0) 0.006f else 0f),
                    sn * (rz + browBand + midBand)
                )
            }
        }
        emitGridVertices(dome, uWrap = true, flipWinding = true, flatShaded = true, out = out)

        // Snug curved spectacle eye-guard face mask hugging brows & nose bridge
        val maskRows = 6
        val maskCols = 18
        val mask = Array(maskRows) { r ->
            val v = r.toFloat() / (maskRows - 1)
            val y = lerp(0.010f, -0.062f, v)
            Array(maskCols) { s ->
                val u = s.toFloat() / (maskCols - 1)
                val ang = lerp(-1.02f, 1.02f, u)
                val isCenter = (1f - (abs(ang) / 0.18f)).coerceIn(0f, 1f)
                val isSide = ((abs(ang) - 0.68f) / 0.34f).coerceIn(0f, 1f)
                val eyeArch = sin(clamp01((abs(ang) - 0.16f) / 0.56f) * PI.toFloat())
                val shapeY = y + eyeArch * 0.016f * v - isCenter * 0.026f * v - isSide * 0.044f * v
                val bulge = 0.006f + isCenter * 0.012f
                floatArrayOf(
                    sin(ang) * (0.124f + bulge),
                    shapeY,
                    cos(ang) * (0.130f + bulge)
                )
            }
        }
        emitGridVertices(mask, uWrap = false, flipWinding = true, flatShaded = true, out = out)

        // Snug raised steel spectacle eye rims
        for (side in floatArrayOf(-1f, 1f)) {
            val major = 10
            val minor = 5
            val eAng = side * 0.36f
            val ex = sin(eAng) * 0.128f
            val ez = cos(eAng) * 0.134f
            val ey = -0.022f
            val ringGrid = Array(major + 1) { i ->
                val th = ((i % major).toFloat() / major) * 2.0 * PI
                val cx = cos(th).toFloat() * 0.032f
                val cy = sin(th).toFloat() * 0.019f
                val nx = cos(th).toFloat(); val ny = sin(th).toFloat()
                Array(minor) { j ->
                    val phi = (j.toFloat() / minor) * 2.0 * PI
                    floatArrayOf(
                        ex + cx + nx * cos(phi).toFloat() * 0.007f,
                        ey + cy + ny * cos(phi).toFloat() * 0.007f,
                        ez + sin(phi).toFloat() * 0.008f - abs(cx) * 0.32f
                    )
                }
            }
            emitGridVertices(ringGrid, uWrap = true, flipWinding = false, flatShaded = true, out = out)
        }

        // Snug hinged steel cheek guards hugging jawline
        for (side in floatArrayOf(-1f, 1f)) {
            val cheek = Array(4) { r ->
                val v = r.toFloat() / 3f
                val y = lerp(0.00f, -0.130f, v)
                Array(4) { s ->
                    val u = s.toFloat() / 3f
                    val ang = side * lerp(0.96f, 1.54f, u)
                    floatArrayOf(
                        sin(ang) * (0.126f - v * 0.008f),
                        y,
                        cos(ang) * (0.130f - v * 0.008f)
                    )
                }
            }
            emitGridVertices(cheek, uWrap = false, flipWinding = (side < 0f), flatShaded = true, out = out)
        }
        return GlMesh(out.toFloatArray())
    }

    /** Snug chainmail aventail neck curtain draping tightly around sides/back below the helmet. */
    fun createVikingAventail(): GlMesh {
        val rings = 5
        val segs = 14
        val grid = Array(rings) { r ->
            val t = r.toFloat() / (rings - 1)
            val y = lerp(0.00f, -0.165f, t)
            val flare = t * 0.036f
            Array(segs) { s ->
                val u = s.toFloat() / (segs - 1)
                val ang = lerp(1.36f, (2.0 * PI - 1.36).toFloat(), u)
                floatArrayOf(
                    sin(ang) * (0.116f + flare),
                    y,
                    cos(ang) * (0.122f + flare)
                )
            }
        }
        return emitGridMesh(grid, uWrap = false, flipWinding = true)
    }

    /** Snug full golden-ochre Norse beard hugging cheeks/jaw and converging into ONE central braid. */
    fun createVikingBeard(): GlMesh {
        val out = mutableListOf<Float>()
        val rings = 8
        val segs = 14
        val beardGrid = Array(rings) { r ->
            val t = r.toFloat() / (rings - 1)
            val y = lerp(-0.022f, -0.220f, t)
            val widthArc = lerp(1.10f, 0.34f, t * t)
            val rx = lerp(0.108f, 0.056f, t * t)
            val rz = lerp(0.114f, 0.112f, t) + sin(t * PI.toFloat()) * 0.024f
            Array(segs) { s ->
                val u = s.toFloat() / (segs - 1)
                val ang = lerp(-widthArc, widthArc, u)
                val furrow = 1f + sin(u * PI * 7.0).toFloat() * 0.08f
                floatArrayOf(sin(ang) * rx * furrow, y, cos(ang) * rz * furrow)
            }
        }
        emitGridVertices(beardGrid, uWrap = false, flipWinding = true, flatShaded = true, out = out)

        // Heavy sweeping mustache framing upper lip
        for (side in floatArrayOf(-1f, 1f)) {
            val grid = Array(5) { r ->
                val t = r.toFloat() / 4f
                val x = side * lerp(0.006f, 0.076f, t)
                val y = lerp(-0.036f, -0.095f, t * t)
                val z = lerp(0.124f, 0.098f, t)
                val rad = lerp(0.024f, 0.012f, t)
                Array(6) { s ->
                    val th = (s.toFloat() / 6f) * 2.0 * PI
                    floatArrayOf(x, y + sin(th).toFloat() * rad, z + cos(th).toFloat() * rad * 0.9f)
                }
            }
            emitGridVertices(grid, uWrap = true, flipWinding = (side < 0f), out = out)
        }

        // Single thick central braided beard tail ending neatly over upper chest
        appendLoftVertices(
            out,
            profileY = floatArrayOf(-0.15f, -0.21f, -0.27f, -0.32f, -0.36f),
            radiusX = floatArrayOf(0.048f, 0.040f, 0.034f, 0.024f, 0.009f),
            radiusZ = floatArrayOf(0.040f, 0.036f, 0.030f, 0.022f, 0.009f),
            offsetZ = floatArrayOf(0.114f, 0.122f, 0.126f, 0.122f, 0.116f),
            segments = 8,
            waveAmp = 0.15f,
            waveFreq = 4f,
            capBottom = true
        )
        return GlMesh(out.toFloatArray())
    }

    /** Straight shoulder-length golden-ochre hair hugging behind the cheek guards. */
    fun createVikingHair(): GlMesh {
        val out = mutableListOf<Float>()
        val locks = arrayOf(
            floatArrayOf(-1.26f, 0.00f, -0.25f, 0.116f, 0.042f, 0.024f),
            floatArrayOf(-1.72f, 0.00f, -0.24f, 0.122f, 0.044f, 0.026f),
            floatArrayOf(-2.22f, -0.01f, -0.23f, 0.122f, 0.046f, 0.026f),
            floatArrayOf( 2.22f, -0.01f, -0.23f, 0.122f, 0.046f, 0.026f),
            floatArrayOf( 1.72f, 0.00f, -0.24f, 0.122f, 0.044f, 0.026f),
            floatArrayOf( 1.26f, 0.00f, -0.25f, 0.116f, 0.042f, 0.024f)
        )
        val rings = 5
        val segs = 6
        for (lk in locks) {
            val ang = lk[0]; val y0 = lk[1]; val y1 = lk[2]; val rad = lk[3]; val hw = lk[4]; val ht = lk[5]
            val dx = sin(ang); val dz = cos(ang)
            val tx = dz; val tz = -dx
            val grid = Array(rings) { r ->
                val t = r.toFloat() / (rings - 1)
                val y = lerp(y0, y1, t)
                val flare = rad + t * t * 0.036f
                val w = hw * (1f - t * 0.42f)
                val th = ht * (1f - t * 0.36f)
                val cx = dx * flare; val cz = dz * flare
                Array(segs) { s ->
                    val phi = (s.toFloat() / segs) * 2.0 * PI
                    floatArrayOf(
                        cx + tx * cos(phi).toFloat() * w + dx * sin(phi).toFloat() * th,
                        y,
                        cz + tz * cos(phi).toFloat() * w + dz * sin(phi).toFloat() * th
                    )
                }
            }
            emitGridVertices(grid, uWrap = true, flipWinding = true, out = out)
        }
        return GlMesh(out.toFloatArray())
    }

    /** Crisp 12-sided PS2-faceted round wooden oak shield disc facing -Z. */
    fun createVikingRoundShield(radius: Float = 0.44f): GlMesh {
        val out = mutableListOf<Float>()
        val segs = 12
        for (dir in floatArrayOf(-1f, 1f)) {
            val zBase = dir * 0.022f
            val nz = dir
            for (s in 0 until segs) {
                val a0 = (s.toFloat() / segs) * 2.0 * PI
                val a1 = ((s + 1).toFloat() / segs) * 2.0 * PI
                val x0 = cos(a0).toFloat() * radius; val y0 = sin(a0).toFloat() * radius
                val x1 = cos(a1).toFloat() * radius; val y1 = sin(a1).toFloat() * radius
                val u0 = 0.5f + cos(a0).toFloat() * 0.49f; val v0 = 0.5f + sin(a0).toFloat() * 0.49f
                val u1 = 0.5f + cos(a1).toFloat() * 0.49f; val v1 = 0.5f + sin(a1).toFloat() * 0.49f
                if (dir < 0f) {
                    pushTri(out, 0f, 0f, zBase, 0f, 0f, nz, 0.5f, 0.5f,
                        x1, y1, zBase, 0f, 0f, nz, u1, v1,
                        x0, y0, zBase, 0f, 0f, nz, u0, v0)
                } else {
                    pushTri(out, 0f, 0f, zBase, 0f, 0f, nz, 0.5f, 0.5f,
                        x0, y0, zBase, 0f, 0f, nz, u0, v0,
                        x1, y1, zBase, 0f, 0f, nz, u1, v1)
                }
            }
        }
        return GlMesh(out.toFloatArray())
    }

    /** Thick beveled 12-sided flat-shaded steel outer rim encircling the PS2 Viking shield. */
    fun createVikingShieldRim(radius: Float = 0.44f): GlMesh {
        val major = 12
        val minor = 6
        val grid = Array(major + 1) { i ->
            val th = ((i % major).toFloat() / major) * 2.0 * PI
            val cx = cos(th).toFloat() * radius
            val cy = sin(th).toFloat() * radius
            val rx = cos(th).toFloat(); val ry = sin(th).toFloat()
            Array(minor) { j ->
                val phi = (j.toFloat() / minor) * 2.0 * PI
                floatArrayOf(
                    cx + rx * cos(phi).toFloat() * 0.040f,
                    cy + ry * cos(phi).toFloat() * 0.040f,
                    sin(phi).toFloat() * 0.042f
                )
            }
        }
        return emitGridMesh(grid, uWrap = true, flipWinding = false, flatShaded = true)
    }

    /** Crisp faceted octagonal steel dome boss (umbo) at center of shield back. */
    fun createVikingShieldBoss(): GlMesh {
        val stacks = 5
        val slices = 8
        val grid = Array(stacks) { r ->
            val t = r.toFloat() / (stacks - 1)
            val rad = lerp(0.152f, 0.008f, t)
            val z = lerp(-0.022f, -0.104f, sin(t * PI * 0.5).toFloat())
            Array(slices) { s ->
                val th = (s.toFloat() / slices) * 2.0 * PI
                floatArrayOf(cos(th).toFloat() * rad, sin(th).toFloat() * rad, z)
            }
        }
        return emitGridMesh(grid, uWrap = true, flipWinding = true, flatShaded = true)
    }

    /** Clean shoulder mantle collar sitting snugly beneath the Viking helmet & pauldrons. */
    fun createVikingFurMantle(): GlMesh {
        val rings = 5
        val segs = 16
        val grid = Array(rings) { r ->
            val t = r.toFloat() / (rings - 1)
            val y = lerp(0.088f, -0.048f, t)
            val rx = lerp(0.148f, 0.285f, sin(t * PI * 0.65).toFloat().coerceAtLeast(0f))
            val rz = lerp(0.132f, 0.212f, sin(t * PI * 0.65).toFloat().coerceAtLeast(0f))
            Array(segs) { s ->
                val th = (s.toFloat() / segs) * 2.0 * PI
                floatArrayOf(cos(th).toFloat() * rx, y, sin(th).toFloat() * rz)
            }
        }
        return emitGridMesh(grid, uWrap = true, flipWinding = true)
    }

    /** Solid 3D thick 3-tier overlapping riveted brown-leather pauldron lames (zero paper gaps!). */
    fun createVikingScaleShoulder(): GlMesh {
        val out = mutableListOf<Float>()
        for (tier in 0..2) {
            val yTop = 0.068f - tier * 0.072f
            val yBot = yTop - 0.084f
            val radXOut = 0.118f + tier * 0.022f
            val radZOut = 0.148f + tier * 0.018f
            val thick = 0.020f
            val segs = 10
            val grid = Array(4) { r ->
                val (y, radAdd) = when (r) {
                    0 -> yTop to -thick
                    1 -> yTop to 0f
                    2 -> yBot to 0.014f
                    else -> yBot to (0.014f - thick)
                }
                Array(segs) { s ->
                    val u = s.toFloat() / (segs - 1)
                    val ang = lerp(-1.32f, 1.32f, u)
                    floatArrayOf(
                        cos(ang) * (radXOut + radAdd),
                        y,
                        sin(ang) * (radZOut + radAdd * 0.7f)
                    )
                }
            }
            emitGridVertices(grid, uWrap = false, flipWinding = false, flatShaded = true, out = out)
        }
        return GlMesh(out.toFloatArray())
    }

    /** Weathered chainmail skirt hem hanging beneath the split leather brigandine tassets. */
    fun createVikingLoinApron(): GlMesh {
        val rings = 6
        val segs = 12
        val grid = Array(rings) { r ->
            val t = r.toFloat() / (rings - 1)
            val y = lerp(0.05f, -0.44f, t)
            val halfW = lerp(0.185f, 0.228f, t)
            val zOff = lerp(0.158f, 0.184f, t)
            Array(segs) { s ->
                val u = s.toFloat() / (segs - 1)
                val x = lerp(-halfW, halfW, u)
                val curveZ = (1f - abs(u - 0.5f) * 2f) * 0.032f
                val hem = if (r == rings - 1) abs(sin(u * PI * 4.0)).toFloat() * 0.030f else 0f
                floatArrayOf(x, y - hem, zOff + curveZ)
            }
        }
        return emitGridMesh(grid, uWrap = false, flipWinding = false)
    }

    /** Riveted brown-leather lamellar thigh panel (front/back split vent & hip sides). */
    fun createVikingBrigandinePanel(halfWTop: Float = 0.112f, halfWBot: Float = 0.146f, height: Float = 0.36f): GlMesh {
        val rings = 5
        val segs = 6
        val grid = Array(rings) { r ->
            val t = r.toFloat() / (rings - 1)
            val y = lerp(0.05f, 0.05f - height, t)
            val hw = lerp(halfWTop, halfWBot, t)
            val zOff = lerp(0.174f, 0.214f, t)
            Array(segs) { s ->
                val u = s.toFloat() / (segs - 1)
                val x = lerp(-hw, hw, u)
                val curveZ = (1f - abs(u - 0.5f) * 2f) * 0.028f
                floatArrayOf(x, y, zOff + curveZ)
            }
        }
        return emitGridMesh(grid, uWrap = false, flipWinding = false, flatShaded = true)
    }

    /** Sleek faceted diamond-leaf Viking spearhead with socket ferrule. */
    fun createVikingSpearHead(): GlMesh {
        val out = mutableListOf<Float>()
        appendLoftVertices(
            out,
            profileY = floatArrayOf(0.54f, 0.34f, 0.16f, 0.04f, -0.04f, -0.14f),
            radiusX = floatArrayOf(0.002f, 0.030f, 0.052f, 0.030f, 0.024f, 0.028f),
            radiusZ = floatArrayOf(0.002f, 0.011f, 0.017f, 0.016f, 0.024f, 0.028f),
            segments = 6,
            capTop = false,
            capBottom = false
        )
        return GlMesh(out.toFloatArray())
    }

    /** Classic curved bearded Norse hand-axe blade & eye socket (exact match to sheet). */
    fun createVikingHandAxeHead(): GlMesh {
        val out = mutableListOf<Float>()
        appendLoftVertices(
            out,
            profileY = floatArrayOf(0.052f, 0.0f, -0.052f),
            radiusX = floatArrayOf(0.026f, 0.030f, 0.026f),
            radiusZ = floatArrayOf(0.034f, 0.042f, 0.034f),
            segments = 8,
            capTop = true,
            capBottom = true
        )
        val rings = 6
        val segs = 8
        val blade = Array(rings) { r ->
            val u = r.toFloat() / (rings - 1)
            val z = lerp(0.030f, 0.230f, u)
            val yTop = lerp(0.042f, 0.095f, u)
            val yBot = lerp(-0.042f, -0.175f, u * u)
            val halfT = lerp(0.016f, 0.002f, u)
            Array(segs) { s ->
                val th = (s.toFloat() / segs) * 2.0 * PI
                val cy = (yTop + yBot) * 0.5f
                val hy = (yTop - yBot) * 0.5f
                floatArrayOf(
                    cos(th).toFloat() * halfT,
                    cy + sin(th).toFloat() * hy,
                    z + cos(sin(th).toFloat() * 0.9f) * 0.022f * u
                )
            }
        }
        emitGridVertices(blade, uWrap = true, flipWinding = true, out = out)
        return GlMesh(out.toFloatArray())
    }

    private fun clamp01(v: Float): Float = v.coerceIn(0f, 1f)
}
