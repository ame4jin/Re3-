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
                t < 0.72f -> lerp(-0.060f, 0.058f, (t - domeEnd) / (0.72f - domeEnd))
                else -> lerp(0.058f, 0.166f, (t - 0.72f) / 0.28f)
            }
            val yCenter = when {
                t < domeEnd -> lerp(0.092f, 0.119f, sin(domeAngle))
                t < 0.70f -> lerp(0.119f, 0.125f, (t - domeEnd) / (0.70f - domeEnd))
                else -> lerp(0.125f, 0.086f, (t - 0.70f) / 0.30f)
            }
            val archW = when {
                t < domeEnd -> lerp(0.002f, 0.165f, sin(domeAngle))
                t < 0.70f -> lerp(0.165f, 0.172f, (t - domeEnd) / (0.70f - domeEnd))
                else -> lerp(0.172f, 0.154f, (t - 0.70f) / 0.30f)
            }
            val archH = when {
                t < domeEnd -> lerp(0.002f, 0.173f, sin(domeAngle))
                t < 0.70f -> lerp(0.173f, 0.179f, (t - domeEnd) / (0.70f - domeEnd))
                else -> lerp(0.179f, 0.155f, (t - 0.70f) / 0.30f)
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
                // Sculpted visor brow peak shielding forehead in shadow
                val foreheadPeak = if (t > 0.64f && cos(ang) > 0.18f) 0.035f * ((t - 0.64f) / 0.36f) * cos(ang) else 0f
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
            val archW = 0.154f
            val archH = 0.156f
            val yDrop = if (abs(sin(ang)) > 0.58f) -0.052f else 0f
            val peak = if (cos(ang) > 0.18f) 0.035f * cos(ang) else 0f
            val cx = sin(ang) * archW
            val cy = 0.086f + cos(ang) * archH + yDrop
            val cz = 0.165f - abs(sin(ang)) * 0.014f + peak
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
            val zCenter = lerp(-0.085f, 0.156f, t)
            val yCenter = lerp(0.114f, 0.084f, t)
            val archW = lerp(0.148f, 0.145f, t)
            val archH = lerp(0.158f, 0.150f, t)
            Array(segs) { s ->
                val u = s.toFloat() / (segs - 1)
                val ang = lerp(-2.38f, 2.38f, u)
                val yDrop = if (abs(sin(ang)) > 0.58f) -0.044f * t else 0f
                val peak = if (cos(ang) > 0.18f) 0.028f * t * cos(ang) else 0f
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
     * Continuous sculpted honey-blonde anime hair cap (normals FIXED outward: flipWinding = false!).
     */
    fun createHairCap(): GlMesh {
        val rings = 9
        val segs = 24
        val grid = Array(rings) { r ->
            val t = r.toFloat() / (rings - 1) // 0 = crown, 1 = curved fringe edge
            val phi = lerp(0.08f, 1.40f, t)
            val baseY = cos(phi) * 0.140f + 0.012f
            val baseR = sin(phi).coerceAtLeast(0.01f)
            Array(segs) { s ->
                val u = s.toFloat() / (segs - 1)
                val ang = lerp(-2.34f, 2.34f, u)
                val isFront = cos(ang).coerceAtLeast(0f)
                val toothWave = abs(sin(u * PI * 6.5 + 0.35)).toFloat()
                val sideLock = if (abs(ang) > 1.24f) 0.056f else 0f
                val fringeDrop = if (t > 0.50f) {
                    val edgeT = (t - 0.50f) / 0.50f
                    edgeT * (0.026f * toothWave + sideLock + isFront * 0.014f)
                } else 0f
                floatArrayOf(
                    sin(ang) * (baseR * 0.106f),
                    baseY - fringeDrop,
                    cos(ang) * (baseR * 0.115f)
                )
            }
        }
        return emitGridMesh(grid, uWrap = false, flipWinding = false)
    }

    /**
     * Sleek layered flat-ribbon anime curtain bangs & side locks hugging smoothly beneath the hood
     * shadow (avoiding thick protruding cone spikes for a clean modern anime silhouette).
     */
    fun createHairLocks(): GlMesh {
        val out = mutableListOf<Float>()
        // Each lock: (startAngleRad, startY, endY, lenZOut, swayX, halfW, halfThick)
        val specs = arrayOf(
            // Soft layered asymmetric forehead curtain strands brushing gently above brows
            floatArrayOf(-0.96f, 0.088f, 0.008f, 0.008f, 0.014f, 0.028f, 0.0055f),
            floatArrayOf(-0.72f, 0.098f, 0.010f, 0.010f, 0.016f, 0.029f, 0.0055f),
            floatArrayOf(-0.46f, 0.104f, 0.004f, 0.012f, 0.018f, 0.028f, 0.0060f),
            floatArrayOf(-0.20f, 0.108f, 0.012f, 0.013f, 0.012f, 0.029f, 0.0060f),
            floatArrayOf( 0.06f, 0.110f, 0.002f, 0.013f, -0.008f, 0.028f, 0.0060f),
            floatArrayOf( 0.30f, 0.106f, 0.012f, 0.012f, -0.014f, 0.029f, 0.0060f),
            floatArrayOf( 0.56f, 0.100f, 0.006f, 0.010f, -0.016f, 0.028f, 0.0055f),
            floatArrayOf( 0.80f, 0.094f, 0.012f, 0.009f, -0.014f, 0.028f, 0.0055f),
            floatArrayOf( 1.00f, 0.086f, 0.008f, 0.007f, -0.014f, 0.026f, 0.0050f),
            // Tapered sweeping sideburn locks framing both temples snugly down toward jawline
            floatArrayOf(-1.14f, 0.084f, -0.072f, 0.003f, 0.022f, 0.026f, 0.0075f),
            floatArrayOf( 1.14f, 0.084f, -0.072f, 0.003f, -0.022f, 0.026f, 0.0075f)
        )
        val rings = 5
        val segs = 6
        for (sp in specs) {
            val ang = sp[0]; val y0 = sp[1]; val y1 = sp[2]
            val zOut = sp[3]; val swayX = sp[4]; val baseW = sp[5]; val baseTh = sp[6]
            val dirX = sin(ang); val dirZ = cos(ang)
            val tanX = dirZ; val tanZ = -dirX
            val baseRad = 0.111f
            val grid = Array(rings) { r ->
                val t = r.toFloat() / (rings - 1)
                val y = lerp(y0, y1, t)
                val curveOut = sin(t * PI * 0.72).toFloat() * zOut
                val sway = t * t * swayX
                val w = baseW * (1f - t * t * 0.88f)
                val th = baseTh * (1f - t * 0.82f)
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

    // ===== Dedicated Practice Sentinel Dummy Armor Meshes (400+ added polygons) =====

    /** Sculpted medieval sallet-style guard helm with flared lobster-tail neck guard & brow visor. */
    fun createDummyHelmet(): GlMesh {
        val rings = 14
        val segs = 28
        val yProf = floatArrayOf(
            0.220f, 0.195f, 0.160f, 0.120f, 0.080f, 0.042f, 0.008f,
            -0.024f, -0.052f, -0.078f, -0.100f, -0.118f, -0.134f, -0.146f
        )
        val rxProf = floatArrayOf(
            0.018f, 0.082f, 0.124f, 0.142f, 0.150f, 0.154f, 0.156f,
            0.164f, 0.174f, 0.186f, 0.198f, 0.208f, 0.216f, 0.222f
        )
        val rzProf = floatArrayOf(
            0.018f, 0.090f, 0.134f, 0.154f, 0.162f, 0.166f, 0.168f,
            0.176f, 0.188f, 0.200f, 0.212f, 0.224f, 0.234f, 0.240f
        )
        val zOffProf = floatArrayOf(
            0f, -0.003f, 0f, 0.004f, 0.008f, 0.010f, 0.006f,
            -0.006f, -0.018f, -0.030f, -0.042f, -0.052f, -0.060f, -0.066f
        )
        val grid = Array(rings) { r ->
            val y = yProf[r]
            val rx = rxProf[r]
            val rz = rzProf[r]
            val oz = zOffProf[r]
            Array(segs) { s ->
                val th = (s.toFloat() / segs) * 2.0 * PI
                val sinTh = sin(th).toFloat()
                val cosTh = cos(th).toFloat()
                val isFront = sinTh.coerceAtLeast(0f)
                val isBack = (-sinTh).coerceAtLeast(0f)
                val visorForward = if (r in 4..7) isFront * isFront * 0.028f else 0f
                val tailFlareZ = if (r >= 7) -isBack * (r - 6) * 0.012f else 0f
                val cheekNotchY = if (r >= 7 && isFront > 0.45f) 0.016f * isFront else 0f
                val ridgeY = if (r in 7..13 && isBack > 0.25f) ((r % 2) * 0.004f) else 0f
                floatArrayOf(
                    cosTh * rx,
                    y + cheekNotchY - ridgeY,
                    sinTh * rz + oz + visorForward + tailFlareZ
                )
            }
        }
        return emitGridMesh(grid, uWrap = true, flipWinding = true)
    }

    fun createHelmetCrest(): GlMesh {
        val rings = 14
        val segs = 12
        val grid = Array(rings) { r ->
            val t = r.toFloat() / (rings - 1)
            val angle = lerp(-0.58f, 2.38f, t)
            val cy = 0.082f + sin(angle) * 0.190f
            val cz = -0.02f + cos(angle) * 0.180f
            val halfW = lerp(0.011f, 0.026f, sin(t * PI).toFloat())
            val height = lerp(0.018f, 0.080f, sin(t * PI).toFloat())
            val ny = sin(angle)
            val nz = cos(angle)
            Array(segs) { s ->
                val th = (s.toFloat() / segs) * 2.0 * PI
                floatArrayOf(
                    cos(th).toFloat() * halfW,
                    cy + ny * ((sin(th).toFloat() * 0.5f + 0.5f) * height),
                    cz + nz * ((sin(th).toFloat() * 0.5f + 0.5f) * height)
                )
            }
        }
        return emitGridMesh(grid, uWrap = true, flipWinding = true)
    }

    /** Articulated multi-lame knight shoulder pauldron with raised bevel ridges. */
    fun createPauldron(): GlMesh {
        val rings = 10
        val segs = 18
        val grid = Array(rings) { r ->
            val t = r.toFloat() / (rings - 1)
            val y = lerp(0.065f, -0.125f, t)
            val radX = lerp(0.072f, 0.138f, sin(t * PI * 0.65).toFloat().coerceAtLeast(0f))
            val radZ = lerp(0.095f, 0.134f, sin(t * PI * 0.65).toFloat().coerceAtLeast(0f))
            val ridge = if (r == 3 || r == 6) 0.014f else 0f
            Array(segs) { s ->
                val u = s.toFloat() / (segs - 1)
                val ang = lerp(-1.32f, 1.32f, u)
                floatArrayOf(
                    cos(ang) * (radX + ridge),
                    y - (1f - cos(ang)) * 0.028f,
                    sin(ang) * (radZ + ridge * 0.55f)
                )
            }
        }
        return emitGridMesh(grid, uWrap = false, flipWinding = false)
    }

    /** Plated steel chest & back cuirass shell with center pectoral keel and flared waist fauld. */
    fun createGuardCuirass(): GlMesh {
        val rings = 10
        val segs = 26
        val yProf = floatArrayOf(
            0.46f, 0.39f, 0.31f, 0.23f, 0.16f, 0.10f, 0.04f, -0.01f, -0.05f, -0.08f
        )
        val rxProf = floatArrayOf(
            0.180f, 0.245f, 0.268f, 0.252f, 0.234f, 0.218f, 0.208f, 0.204f, 0.214f, 0.226f
        )
        val rzProf = floatArrayOf(
            0.132f, 0.158f, 0.170f, 0.165f, 0.154f, 0.144f, 0.136f, 0.134f, 0.142f, 0.152f
        )
        val grid = Array(rings) { r ->
            val y = yProf[r]
            val rx = rxProf[r]
            val rz = rzProf[r]
            Array(segs) { s ->
                val th = (s.toFloat() / segs) * 2.0 * PI
                val sinTh = sin(th).toFloat()
                val cosTh = cos(th).toFloat()
                val keel = if (r in 2..5 && sinTh > 0.30f) (sinTh - 0.30f) * 0.034f else 0f
                val spineGroove = if (r in 1..6 && sinTh < -0.65f) -(-sinTh - 0.65f) * 0.016f else 0f
                val lipFlare = if (r >= 8) (r - 7) * 0.008f else 0f
                floatArrayOf(
                    cosTh * (rx + lipFlare),
                    y,
                    sinTh * (rz + lipFlare) + keel + spineGroove
                )
            }
        }
        return emitGridMesh(grid, uWrap = true, flipWinding = true)
    }

    /** Articulated hip tasset armor plate hanging cleanly beside the tabard. */
    fun createGuardTasset(): GlMesh {
        val rings = 8
        val segs = 14
        val grid = Array(rings) { r ->
            val t = r.toFloat() / (rings - 1)
            val y = lerp(0.06f, -0.25f, t)
            val x = lerp(0.185f, 0.240f, t) + (if (r == 3 || r == 5) 0.008f else 0f)
            val halfZ = lerp(0.105f, 0.134f, t)
            Array(segs) { s ->
                val u = s.toFloat() / (segs - 1)
                val z = lerp(-halfZ, halfZ, u)
                val curveX = (1f - abs(u - 0.5f) * 2f) * 0.024f
                floatArrayOf(x + curveX, y, z)
            }
        }
        return emitGridMesh(grid, uWrap = false, flipWinding = false)
    }

    fun createDummyTabard(): GlMesh {
        val rings = 9
        val segs = 14
        val grid = Array(rings) { r ->
            val t = r.toFloat() / (rings - 1)
            val y = lerp(0.05f, -0.46f, t)
            val halfW = lerp(0.118f, 0.158f, t)
            val zOff = lerp(0.144f, 0.176f, t)
            Array(segs) { s ->
                val u = s.toFloat() / (segs - 1)
                val x = lerp(-halfW, halfW, u)
                val curveZ = (1f - abs(u - 0.5f) * 2f) * 0.032f + sin(u * PI * 3.0).toFloat() * 0.006f * t
                val hemNotch = if (r == rings - 1) abs(u - 0.5f) * 0.055f else 0f
                floatArrayOf(x, y + hemNotch, zOff + curveZ)
            }
        }
        return emitGridMesh(grid, uWrap = false, flipWinding = false)
    }

    /** Detailed halberd with diamond-section top pike, curved crescent axe blade, and rear fluke beak. */
    fun createHalberdHead(): GlMesh {
        val out = mutableListOf<Float>()
        // Tapered diamond spear tip + ferrule socket
        appendLoftVertices(
            out,
            profileY = floatArrayOf(0.48f, 0.32f, 0.18f, 0.06f, -0.06f),
            radiusX = floatArrayOf(0.003f, 0.024f, 0.038f, 0.044f, 0.028f),
            radiusZ = floatArrayOf(0.003f, 0.012f, 0.016f, 0.020f, 0.028f),
            segments = 12,
            capTop = false,
            capBottom = false
        )

        // Curved front crescent axe blade
        val rings = 8
        val segs = 12
        val bladeGrid = Array(rings) { r ->
            val u = r.toFloat() / (rings - 1)
            val z = lerp(0.02f, 0.260f, u)
            val halfH = lerp(0.045f, 0.165f, u)
            val halfT = lerp(0.015f, 0.0025f, u)
            Array(segs) { s ->
                val th = (s.toFloat() / segs) * 2.0 * PI
                floatArrayOf(
                    cos(th).toFloat() * halfT,
                    0.045f + sin(th).toFloat() * halfH,
                    z + cos(sin(th).toFloat() * 1.1f) * 0.030f * u
                )
            }
        }
        emitGridVertices(bladeGrid, uWrap = true, flipWinding = true, out = out)

        // Rear armor-piercing fluke spike (-Z)
        val flukeRings = 6
        val flukeSegs = 8
        val flukeGrid = Array(flukeRings) { r ->
            val u = r.toFloat() / (flukeRings - 1)
            val z = lerp(-0.02f, -0.160f, u)
            val h = lerp(0.026f, 0.003f, u)
            val tThick = lerp(0.011f, 0.002f, u)
            val yOff = 0.08f - u * u * 0.042f
            Array(flukeSegs) { s ->
                val th = (s.toFloat() / flukeSegs) * 2.0 * PI
                floatArrayOf(cos(th).toFloat() * tThick, yOff + sin(th).toFloat() * h, z)
            }
        }
        emitGridVertices(flukeGrid, uWrap = true, flipWinding = true, out = out)
        return GlMesh(out.toFloatArray())
    }
}
