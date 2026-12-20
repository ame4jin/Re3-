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
        out: MutableList<Float> = mutableListOf()
    ): MutableList<Float> {
        val rings = pos.size
        val segs = pos[0].size
        val cols = if (uWrap) segs else segs - 1

        val norm = Array(rings) { Array(segs) { floatArrayOf(0f, 0f, 0f) } }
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

        for (r in 0 until rings - 1) {
            val v0 = r.toFloat() / (rings - 1)
            val v1 = (r + 1).toFloat() / (rings - 1)
            for (s in 0 until cols) {
                val sn = (s + 1) % segs
                val u0 = s.toFloat() / cols
                val u1 = (s + 1).toFloat() / cols
                val a = pos[r][s]; val na = norm[r][s]
                val b = pos[r + 1][s]; val nb = norm[r + 1][s]
                val c = pos[r + 1][sn]; val nc = norm[r + 1][sn]
                val d = pos[r][sn]; val nd = norm[r][sn]
                if (!flipWinding) {
                    pushTri(
                        out,
                        a[0], a[1], a[2], na[0], na[1], na[2], u0, v0,
                        b[0], b[1], b[2], nb[0], nb[1], nb[2], u0, v1,
                        c[0], c[1], c[2], nc[0], nc[1], nc[2], u1, v1
                    )
                    pushTri(
                        out,
                        a[0], a[1], a[2], na[0], na[1], na[2], u0, v0,
                        c[0], c[1], c[2], nc[0], nc[1], nc[2], u1, v1,
                        d[0], d[1], d[2], nd[0], nd[1], nd[2], u1, v0
                    )
                } else {
                    pushTri(
                        out,
                        a[0], a[1], a[2], na[0], na[1], na[2], u0, v0,
                        c[0], c[1], c[2], nc[0], nc[1], nc[2], u1, v1,
                        b[0], b[1], b[2], nb[0], nb[1], nb[2], u0, v1
                    )
                    pushTri(
                        out,
                        a[0], a[1], a[2], na[0], na[1], na[2], u0, v0,
                        d[0], d[1], d[2], nd[0], nd[1], nd[2], u1, v0,
                        c[0], c[1], c[2], nc[0], nc[1], nc[2], u1, v1
                    )
                }
            }
        }
        return out
    }

    private fun emitGridMesh(
        pos: Array<Array<FloatArray>>,
        uWrap: Boolean = true,
        flipWinding: Boolean = false
    ): GlMesh = GlMesh(emitGridVertices(pos, uWrap, flipWinding).toFloatArray())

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
     * Smoothly rounded medieval hood shell matching the concept art images:
     * gently drapes over the crown with subtle cloth folds and a natural rounded back,
     * with no pointed spike at the rear.
     */
    fun createHoodShell(): GlMesh {
        val rings = 24
        val segs = 30
        val grid = Array(rings) { r ->
            val t = r.toFloat() / (rings - 1) // 0 = rounded back dome center, 1 = front face opening
            val domeEnd = 0.40f
            val domeAngle = ((t / domeEnd).coerceIn(0f, 1f) * (PI * 0.5)).toFloat()
            val zCenter = when {
                t < domeEnd -> -0.152f + (1f - cos(domeAngle)) * 0.092f
                t < 0.72f -> lerp(-0.060f, 0.056f, (t - domeEnd) / (0.72f - domeEnd))
                else -> lerp(0.056f, 0.154f, (t - 0.72f) / 0.28f)
            }
            val yCenter = when {
                t < domeEnd -> lerp(0.092f, 0.119f, sin(domeAngle))
                t < 0.70f -> lerp(0.119f, 0.125f, (t - domeEnd) / (0.70f - domeEnd))
                else -> lerp(0.125f, 0.090f, (t - 0.70f) / 0.30f)
            }
            val archW = when {
                t < domeEnd -> lerp(0.002f, 0.165f, sin(domeAngle))
                t < 0.70f -> lerp(0.165f, 0.172f, (t - domeEnd) / (0.70f - domeEnd))
                else -> lerp(0.172f, 0.156f, (t - 0.70f) / 0.30f)
            }
            val archH = when {
                t < domeEnd -> lerp(0.002f, 0.173f, sin(domeAngle))
                t < 0.70f -> lerp(0.173f, 0.179f, (t - domeEnd) / (0.70f - domeEnd))
                else -> lerp(0.179f, 0.158f, (t - 0.70f) / 0.30f)
            }
            // Full 360-degree closure behind the skull/nape, opening smoothly to the +/-2.48 front arch
            val angLimit = lerp(PI.toFloat(), 2.48f, ((t - 0.22f) / 0.78f).coerceIn(0f, 1f))
            val backNapeT = ((0.72f - t) / 0.72f).coerceIn(0f, 1f)
            Array(segs) { s ->
                val u = s.toFloat() / (segs - 1)
                val ang = lerp(-angLimit, angLimit, u)
                val roundFactor = sin(domeAngle)
                val pleat = (sin(u * PI * 7.0).toFloat() * 0.0055f * (1f - t * 0.35f) +
                    sin(u * PI * 3.0 + 0.6).toFloat() * 0.0045f) * roundFactor
                val x = sin(ang) * (archW + pleat)
                var y = yCenter + cos(ang) * (archH + pleat)
                // Taper lower cheek & neck flaps smoothly onto the shoulder cowl
                if (abs(sin(ang)) > 0.56f && t > 0.18f) {
                    y -= 0.050f * ((t - 0.18f) / 0.82f)
                }
                // Drape the bottom back of the hood smoothly down over the nape into the collar
                if (cos(ang) < 0f && backNapeT > 0f) {
                    val bottomWeight = (-cos(ang)).coerceIn(0f, 1f)
                    y -= backNapeT * bottomWeight * 0.076f * roundFactor
                }
                // Subtle visor peak so honey-blonde bangs & eyes stay cleanly readable under rim
                val foreheadPeak = if (t > 0.64f && cos(ang) > 0.18f) 0.022f * ((t - 0.64f) / 0.36f) * cos(ang) else 0f
                val sideCurveZ = abs(sin(ang)) * (0.016f * roundFactor * (1f - t * 0.5f))
                val z = zCenter - sideCurveZ + foreheadPeak
                floatArrayOf(x, y, z)
            }
        }
        return emitGridMesh(grid, uWrap = false, flipWinding = false)
    }

    /** Thick tailored rolled cloth rim tracing the hood's deep front face opening. */
    fun createHoodRim(): GlMesh {
        val major = 28
        val minor = 9
        val grid = Array(major) { i ->
            val u = i.toFloat() / (major - 1)
            val ang = lerp(-2.48f, 2.48f, u)
            val archW = 0.156f
            val archH = 0.158f
            val yDrop = if (abs(sin(ang)) > 0.58f) -0.052f else 0f
            val peak = if (cos(ang) > 0.18f) 0.022f * cos(ang) else 0f
            val cx = sin(ang) * archW
            val cy = 0.090f + cos(ang) * archH + yDrop
            val cz = 0.153f - abs(sin(ang)) * 0.014f + peak
            val radX = sin(ang)
            val radY = cos(ang)
            val tubeR = 0.0155f * (1f - 0.18f * abs(u - 0.5f) * 2f)
            Array(minor) { j ->
                val phi = (j.toFloat() / minor) * 2.0 * PI
                val cPhi = cos(phi).toFloat()
                val sPhi = sin(phi).toFloat()
                floatArrayOf(
                    cx + radX * cPhi * tubeR,
                    cy + radY * cPhi * tubeR,
                    cz + sPhi * tubeR * 1.15f
                )
            }
        }
        return emitGridMesh(grid, uWrap = true, flipWinding = false)
    }

    /** Deep dark inner hood lining hugging the opening edge cleanly. */
    fun createHoodLining(): GlMesh {
        val rings = 6
        val segs = 20
        val grid = Array(rings) { r ->
            val t = r.toFloat() / (rings - 1)
            val zCenter = lerp(-0.085f, 0.144f, t)
            val yCenter = lerp(0.114f, 0.088f, t)
            val archW = lerp(0.148f, 0.146f, t)
            val archH = lerp(0.158f, 0.152f, t)
            Array(segs) { s ->
                val u = s.toFloat() / (segs - 1)
                val ang = lerp(-2.38f, 2.38f, u)
                val yDrop = if (abs(sin(ang)) > 0.58f) -0.044f * t else 0f
                val peak = if (cos(ang) > 0.18f) 0.018f * t * cos(ang) else 0f
                floatArrayOf(
                    sin(ang) * archW,
                    yCenter + cos(ang) * archH + yDrop,
                    zCenter - abs(sin(ang)) * (0.022f * (1f - t)) + peak
                )
            }
        }
        return emitGridMesh(grid, uWrap = false, flipWinding = true)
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
     * Full sculpted honey-blonde hair cap wrapping cleanly outside headMesh with outward normals
     * (verified cross product: u=(0,-1,0), v=(+1,0,0) => u x v = (0,0,-1), flipWinding = true => +Z!).
     */
    fun createHairCap(): GlMesh {
        val rings = 11
        val segs = 26
        val grid = Array(rings) { r ->
            val t = r.toFloat() / (rings - 1) // 0 = crown, 1 = curved fringe & temple edge
            val phi = lerp(0.06f, 1.54f, t)
            val baseY = cos(phi) * 0.148f + 0.014f
            val baseR = sin(phi).coerceAtLeast(0.01f)
            Array(segs) { s ->
                val u = s.toFloat() / (segs - 1)
                val ang = lerp(-2.65f, 2.65f, u)
                val isFront = cos(ang).coerceAtLeast(0f)
                val toothWave = abs(sin(u * PI * 7.0 + 0.35)).toFloat()
                val sideLock = if (abs(ang) > 1.15f) 0.072f else 0f
                val fringeDrop = if (t > 0.45f) {
                    val edgeT = (t - 0.45f) / 0.55f
                    edgeT * (0.030f * toothWave + sideLock + isFront * 0.026f)
                } else 0f
                val volumeWave = 1f + sin(u * PI * 6.0).toFloat() * 0.028f * t
                floatArrayOf(
                    sin(ang) * (baseR * 0.114f * volumeWave),
                    baseY - fringeDrop,
                    cos(ang) * (baseR * 0.125f * volumeWave)
                )
            }
        }
        return emitGridMesh(grid, uWrap = false, flipWinding = true)
    }

    /**
     * Full layered honey-blonde anime bangs, cheek side locks, and temple tufts clearly clearing
     * headMesh (baseRad = 0.122f vs head front 0.110f — zero forehead Z-clipping!).
     */
    fun createHairLocks(): GlMesh {
        val out = mutableListOf<Float>()
        // Each lock: (startAngleRad, startY, endY, lenZOut, swayX, halfW, halfThick)
        val specs = arrayOf(
            // Thick layered forehead bangs sweeping clearly down to brows under hood shadow
            floatArrayOf(-1.02f, 0.096f, 0.000f, 0.016f, 0.016f, 0.033f, 0.0090f),
            floatArrayOf(-0.76f, 0.108f, -0.004f, 0.018f, 0.020f, 0.034f, 0.0095f),
            floatArrayOf(-0.48f, 0.114f, -0.008f, 0.022f, 0.020f, 0.034f, 0.0100f),
            floatArrayOf(-0.22f, 0.118f, 0.002f, 0.024f, 0.014f, 0.035f, 0.0105f),
            floatArrayOf( 0.05f, 0.120f, -0.010f, 0.025f, -0.010f, 0.035f, 0.0105f),
            floatArrayOf( 0.30f, 0.116f, 0.002f, 0.023f, -0.016f, 0.035f, 0.0100f),
            floatArrayOf( 0.56f, 0.110f, -0.006f, 0.020f, -0.018f, 0.034f, 0.0095f),
            floatArrayOf( 0.80f, 0.104f, 0.002f, 0.017f, -0.016f, 0.033f, 0.0090f),
            floatArrayOf( 1.04f, 0.094f, 0.000f, 0.015f, -0.016f, 0.032f, 0.0085f),
            // Sweeping cheek & temple side locks framing the jawline clearly under hood flaps
            floatArrayOf(-1.20f, 0.092f, -0.092f, 0.012f, 0.026f, 0.032f, 0.0110f),
            floatArrayOf( 1.20f, 0.092f, -0.092f, 0.012f, -0.026f, 0.032f, 0.0110f),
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

    // ===== High-Poly VIKING 1 Sentinel Meshes (inspired by Gjermundbu Norse warrior reference) =====

    /** Authentic weathered iron Gjermundbu Viking spectacle helmet: domed bowl, center ridge,
     *  riveted brow band, nasal bar, and curved twin spectacle eye-guard mask (no mohawk, no horns). */
    fun createVikingHelm(): GlMesh {
        val out = mutableListOf<Float>()
        // 1. Slightly pointed iron bowl dome with subtle front-to-back & side ridge seams
        val rings = 11
        val segs = 28
        val yProf = floatArrayOf(
            0.215f, 0.202f, 0.180f, 0.150f, 0.118f, 0.086f, 0.056f, 0.032f, 0.012f, -0.002f, -0.014f
        )
        val rxProf = floatArrayOf(
            0.016f, 0.058f, 0.094f, 0.118f, 0.132f, 0.141f, 0.146f, 0.150f, 0.154f, 0.157f, 0.159f
        )
        val rzProf = floatArrayOf(
            0.016f, 0.064f, 0.104f, 0.128f, 0.142f, 0.151f, 0.156f, 0.160f, 0.164f, 0.167f, 0.169f
        )
        val dome = Array(rings) { r ->
            val y = yProf[r]; val rx = rxProf[r]; val rz = rzProf[r]
            Array(segs) { s ->
                val th = (s.toFloat() / segs) * 2.0 * PI
                val c = cos(th).toFloat(); val sn = sin(th).toFloat()
                // Center iron spangenhelm ridge along midline (x ≈ 0) and cross band (z ≈ 0)
                val midRidge = if (abs(c) < 0.18f) 0.012f * (1f - abs(c) / 0.18f) else 0f
                val crossBand = if (abs(sn) < 0.14f) 0.007f * (1f - abs(sn) / 0.14f) else 0f
                val browBand = if (r >= 8) 0.010f else 0f
                floatArrayOf(
                    c * (rx + browBand + crossBand),
                    y + (if (r <= 1) 0.008f else 0f),
                    sn * (rz + browBand + midRidge)
                )
            }
        }
        emitGridVertices(dome, uWrap = true, flipWinding = true, out = out)

        // 2. Sculpted curved Viking spectacle eye-guard face plate (brow + twin eye rims + nasal bar)
        val maskRows = 7
        val maskCols = 22
        val mask = Array(maskRows) { r ->
            val v = r.toFloat() / (maskRows - 1)
            val y = lerp(0.014f, -0.072f, v)
            Array(maskCols) { s ->
                val u = s.toFloat() / (maskCols - 1)
                val ang = lerp(-1.12f, 1.12f, u) // front arc (-X .. +Z .. +X)
                val isCenter = (1f - (abs(ang) / 0.18f)).coerceIn(0f, 1f)
                val isCheekEdge = ((abs(ang) - 0.78f) / 0.34f).coerceIn(0f, 1f)
                val eyeArch = sin(clamp01((abs(ang) - 0.15f) / 0.65f) * PI.toFloat())
                // Sculpt the mask down sharply at the nose bridge & cheek guards, arching up below eyes
                val shapeY = y + eyeArch * 0.014f * v - isCenter * 0.022f * v - isCheekEdge * 0.056f * v
                val bulge = 0.012f * (1f - v * 0.4f) + isCenter * 0.016f
                floatArrayOf(
                    sin(ang) * (0.162f + bulge),
                    shapeY,
                    cos(ang) * (0.172f + bulge)
                )
            }
        }
        emitGridVertices(mask, uWrap = false, flipWinding = true, out = out)

        // 3. Protruding rounded iron eye-guard rim rings framing both eye sockets
        for (side in floatArrayOf(-1f, 1f)) {
            val major = 14
            val minor = 6
            val eAng = side * 0.34f
            val ex = sin(eAng) * 0.176f
            val ez = cos(eAng) * 0.184f
            val ey = -0.024f
            val rxEye = 0.044f
            val ryEye = 0.024f
            val tube = 0.0085f
            val ringGrid = Array(major + 1) { i ->
                val th = ((i % major).toFloat() / major) * 2.0 * PI
                val cx = cos(th).toFloat() * rxEye
                val cy = sin(th).toFloat() * ryEye
                val nx = cos(th).toFloat(); val ny = sin(th).toFloat()
                Array(minor) { j ->
                    val phi = (j.toFloat() / minor) * 2.0 * PI
                    val lx = ex + cx + nx * cos(phi).toFloat() * tube
                    val ly = ey + cy + ny * cos(phi).toFloat() * tube
                    val lz = ez + sin(phi).toFloat() * tube * 1.15f - abs(cx) * 0.35f
                    floatArrayOf(lx, ly, lz)
                }
            }
            emitGridVertices(ringGrid, uWrap = true, flipWinding = false, out = out)
        }

        // 4. Sculpted flared nape mail-guard lip behind back of helmet
        val napeRows = 5
        val napeCols = 14
        val nape = Array(napeRows) { r ->
            val v = r.toFloat() / (napeRows - 1)
            val y = lerp(0.002f, -0.095f, v)
            val flare = v * 0.024f
            Array(napeCols) { s ->
                val u = s.toFloat() / (napeCols - 1)
                val ang = lerp(1.65f, (2.0 * PI - 1.65).toFloat(), u) // back hemisphere
                floatArrayOf(
                    sin(ang) * (0.160f + flare),
                    y,
                    cos(ang) * (0.166f + flare)
                )
            }
        }
        emitGridVertices(nape, uWrap = false, flipWinding = true, out = out)
        return GlMesh(out.toFloatArray())
    }

    /** Full bushy sculpted Viking beard, mustache, and twin hanging braided strands draping over chest. */
    fun createVikingBeard(): GlMesh {
        val out = mutableListOf<Float>()
        // Main full rugged beard volume
        val rings = 10
        val segs = 16
        val beardGrid = Array(rings) { r ->
            val t = r.toFloat() / (rings - 1)
            val y = lerp(-0.020f, -0.320f, t)
            val widthArc = lerp(1.18f, 0.42f, t * t)
            val rx = lerp(0.128f, 0.088f, t * t)
            val rz = lerp(0.145f, 0.130f, t) + sin(t * PI.toFloat()) * 0.040f
            Array(segs) { s ->
                val u = s.toFloat() / (segs - 1)
                val ang = lerp(-widthArc, widthArc, u)
                val furrow = 1f + sin(u * PI * 9.0 + t * 2.5).toFloat() * 0.09f
                val droop = if (r == rings - 1) abs(sin(u * PI * 3.0).toFloat()) * 0.045f else 0f
                floatArrayOf(
                    sin(ang) * rx * furrow,
                    y - droop,
                    cos(ang) * rz * furrow
                )
            }
        }
        emitGridVertices(beardGrid, uWrap = false, flipWinding = true, out = out)

        // Heavy sweeping Viking mustache under nasal bar
        val musRings = 6
        val musSegs = 6
        for (side in floatArrayOf(-1f, 1f)) {
            val grid = Array(musRings) { r ->
                val t = r.toFloat() / (musRings - 1)
                val x = side * lerp(0.008f, 0.088f, t)
                val y = lerp(-0.042f, -0.092f, t * t)
                val z = lerp(0.158f, 0.132f, t)
                val rad = lerp(0.028f, 0.012f, t)
                Array(musSegs) { s ->
                    val th = (s.toFloat() / musSegs) * 2.0 * PI
                    floatArrayOf(x, y + sin(th).toFloat() * rad, z + cos(th).toFloat() * rad * 0.9f)
                }
            }
            emitGridVertices(grid, uWrap = true, flipWinding = (side < 0f), out = out)
        }

        // Twin thick hanging beard braids framing chest
        for (side in floatArrayOf(-1f, 1f)) {
            appendLoftVertices(
                out,
                profileY = floatArrayOf(-0.09f, -0.17f, -0.25f, -0.34f, -0.41f),
                radiusX = floatArrayOf(0.032f, 0.028f, 0.026f, 0.021f, 0.010f),
                radiusZ = floatArrayOf(0.030f, 0.028f, 0.025f, 0.020f, 0.010f),
                offsetX = floatArrayOf(side * 0.068f, side * 0.072f, side * 0.068f, side * 0.056f, side * 0.046f),
                offsetZ = floatArrayOf(0.128f, 0.145f, 0.156f, 0.152f, 0.142f),
                segments = 8,
                waveAmp = 0.16f,
                waveFreq = 4f,
                capBottom = true
            )
        }
        return GlMesh(out.toFloatArray())
    }

    /** Rugged shoulder-length wavy Norse hair spilling out from under sides and rear of spectacle helm. */
    fun createVikingHair(): GlMesh {
        val out = mutableListOf<Float>()
        val locks = arrayOf(
            // (angle around head, startY, endY, outRad, width, thick)
            floatArrayOf(-1.26f, 0.01f, -0.28f, 0.146f, 0.048f, 0.028f),
            floatArrayOf(-1.68f, 0.01f, -0.26f, 0.152f, 0.050f, 0.030f),
            floatArrayOf(-2.12f, 0.00f, -0.24f, 0.152f, 0.052f, 0.030f),
            floatArrayOf(-2.60f, 0.00f, -0.25f, 0.154f, 0.052f, 0.030f),
            floatArrayOf( 3.10f, 0.00f, -0.26f, 0.156f, 0.054f, 0.030f),
            floatArrayOf( 2.60f, 0.00f, -0.25f, 0.154f, 0.052f, 0.030f),
            floatArrayOf( 2.12f, 0.00f, -0.24f, 0.152f, 0.052f, 0.030f),
            floatArrayOf( 1.68f, 0.01f, -0.26f, 0.152f, 0.050f, 0.030f),
            floatArrayOf( 1.26f, 0.01f, -0.28f, 0.146f, 0.048f, 0.028f)
        )
        val rings = 6
        val segs = 6
        for (lk in locks) {
            val ang = lk[0]; val y0 = lk[1]; val y1 = lk[2]; val rad = lk[3]; val hw = lk[4]; val ht = lk[5]
            val dx = sin(ang); val dz = cos(ang)
            val tx = dz; val tz = -dx
            val grid = Array(rings) { r ->
                val t = r.toFloat() / (rings - 1)
                val y = lerp(y0, y1, t)
                val flare = rad + t * t * 0.055f + sin(t * PI * 2.0).toFloat() * 0.010f
                val w = hw * (1f - t * 0.55f)
                val th = ht * (1f - t * 0.45f)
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

    /** Large curved round wooden Viking shield disc facing -Z (strapped on guard's back). */
    fun createVikingRoundShield(radius: Float = 0.44f): GlMesh {
        val out = mutableListOf<Float>()
        val segs = 32
        // Back face (facing -Z away from guard's back) & inner wood face (+Z)
        for (dir in floatArrayOf(-1f, 1f)) {
            val zBase = dir * 0.018f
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

    /** Heavy hammered iron outer rim encircling the round Viking shield. */
    fun createVikingShieldRim(radius: Float = 0.44f): GlMesh {
        val major = 32
        val minor = 6
        val grid = Array(major + 1) { i ->
            val th = ((i % major).toFloat() / major) * 2.0 * PI
            val cx = cos(th).toFloat() * radius
            val cy = sin(th).toFloat() * radius
            val rx = cos(th).toFloat(); val ry = sin(th).toFloat()
            Array(minor) { j ->
                val phi = (j.toFloat() / minor) * 2.0 * PI
                floatArrayOf(
                    cx + rx * cos(phi).toFloat() * 0.022f,
                    cy + ry * cos(phi).toFloat() * 0.022f,
                    sin(phi).toFloat() * 0.032f
                )
            }
        }
        return emitGridMesh(grid, uWrap = true, flipWinding = false)
    }

    /** Protruding hammered steel dome boss (umbo) at center of Viking round shield. */
    fun createVikingShieldBoss(): GlMesh {
        val stacks = 7
        val slices = 18
        val grid = Array(stacks) { r ->
            val t = r.toFloat() / (stacks - 1)
            val phi = t * (PI * 0.5).toFloat()
            val rad = sin(phi) * 0.115f
            val z = -0.020f - cos(phi) * 0.072f
            Array(slices) { s ->
                val th = (s.toFloat() / slices) * 2.0 * PI
                floatArrayOf(cos(th).toFloat() * rad, sin(th).toFloat() * rad, z)
            }
        }
        return emitGridMesh(grid, uWrap = true, flipWinding = true)
    }

    /** Rugged Norse shoulder fur pelt collar sitting beneath the Viking's hair and lamellar shoulders. */
    fun createVikingFurMantle(): GlMesh {
        val rings = 8
        val segs = 28
        val grid = Array(rings) { r ->
            val t = r.toFloat() / (rings - 1)
            val y = lerp(0.115f, -0.105f, t)
            val rx = lerp(0.145f, 0.305f, sin(t * PI * 0.65).toFloat().coerceAtLeast(0f))
            val rz = lerp(0.130f, 0.215f, sin(t * PI * 0.65).toFloat().coerceAtLeast(0f))
            Array(segs) { s ->
                val th = (s.toFloat() / segs) * 2.0 * PI
                val tuft = 1f + sin(th * 11.0 + t * 2.2).toFloat() * 0.085f + abs(cos(th * 7.0)).toFloat() * 0.045f
                val droop = if (r == rings - 1) abs(sin(th * 9.0).toFloat()) * 0.055f else 0f
                floatArrayOf(
                    cos(th).toFloat() * rx * tuft,
                    y - droop,
                    sin(th).toFloat() * rz * tuft
                )
            }
        }
        return emitGridMesh(grid, uWrap = true, flipWinding = true)
    }

    /** Overlapping 3-tier scalloped lamellar iron/leather Viking shoulder guard (matches VIKING 1!). */
    fun createVikingScaleShoulder(): GlMesh {
        val out = mutableListOf<Float>()
        for (tier in 0..2) {
            val yTop = 0.065f - tier * 0.062f
            val yBot = yTop - 0.088f
            val radBaseX = 0.095f + tier * 0.024f
            val radBaseZ = 0.110f + tier * 0.022f
            val rings = 4
            val segs = 18
            val grid = Array(rings) { r ->
                val t = r.toFloat() / (rings - 1)
                val y = lerp(yTop, yBot, t)
                val flare = t * 0.018f
                Array(segs) { s ->
                    val u = s.toFloat() / (segs - 1)
                    val ang = lerp(-1.35f, 1.35f, u)
                    // Crisp scalloped scale plate tips along bottom edge of each row
                    val scallop = if (r == rings - 1) abs(sin(u * PI * 5.0)).toFloat() * 0.032f else 0f
                    val rib = 1f + abs(sin(u * PI * 5.0)).toFloat() * 0.045f
                    floatArrayOf(
                        cos(ang) * (radBaseX + flare) * rib,
                        y - scallop,
                        sin(ang) * (radBaseZ + flare * 0.7f) * rib
                    )
                }
            }
            emitGridVertices(grid, uWrap = false, flipWinding = false, out = out)
        }
        return GlMesh(out.toFloatArray())
    }

    /** Ragged weathered Viking loin apron / chainmail skirt hanging below the studded belt. */
    fun createVikingLoinApron(): GlMesh {
        val rings = 8
        val segs = 16
        val grid = Array(rings) { r ->
            val t = r.toFloat() / (rings - 1)
            val y = lerp(0.05f, -0.44f, t)
            val halfW = lerp(0.140f, 0.178f, t)
            val zOff = lerp(0.148f, 0.172f, t)
            Array(segs) { s ->
                val u = s.toFloat() / (segs - 1)
                val x = lerp(-halfW, halfW, u)
                val curveZ = (1f - abs(u - 0.5f) * 2f) * 0.032f
                val ragged = if (r == rings - 1) abs(sin(u * PI * 5.0 + 0.4)).toFloat() * 0.068f else 0f
                floatArrayOf(x, y - ragged, zOff + curveZ)
            }
        }
        return emitGridMesh(grid, uWrap = false, flipWinding = false)
    }

    /** Long diamond-section steel Viking spearhead with tapered iron socket ferrule. */
    fun createVikingSpearHead(): GlMesh {
        val out = mutableListOf<Float>()
        appendLoftVertices(
            out,
            profileY = floatArrayOf(0.56f, 0.36f, 0.18f, 0.06f, -0.02f, -0.14f),
            radiusX = floatArrayOf(0.002f, 0.026f, 0.044f, 0.032f, 0.024f, 0.028f),
            radiusZ = floatArrayOf(0.002f, 0.010f, 0.015f, 0.016f, 0.024f, 0.028f),
            segments = 10,
            capTop = false,
            capBottom = false
        )
        return GlMesh(out.toFloatArray())
    }

    /** Curved bearded Norse hand-axe blade & iron eye socket (carried in Viking's left hand). */
    fun createVikingHandAxeHead(): GlMesh {
        val out = mutableListOf<Float>()
        // Socket collar wrapping around axe handle
        appendLoftVertices(
            out,
            profileY = floatArrayOf(0.055f, 0.0f, -0.055f),
            radiusX = floatArrayOf(0.026f, 0.030f, 0.026f),
            radiusZ = floatArrayOf(0.034f, 0.042f, 0.034f),
            segments = 8,
            capTop = true,
            capBottom = true
        )
        // Sweeping bearded axe blade extending forward along +Z and hooking downward (-Y)
        val rings = 7
        val segs = 10
        val blade = Array(rings) { r ->
            val u = r.toFloat() / (rings - 1)
            val z = lerp(0.030f, 0.215f, u)
            val yTop = lerp(0.042f, 0.088f, u)
            val yBot = lerp(-0.042f, -0.165f, u * u) // signature bearded Norse droop!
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
