package com.example.game

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Shader
import android.opengl.GLES20
import android.opengl.GLUtils
import kotlin.random.Random

import java.util.concurrent.FutureTask

/**
 * Generates crisp procedural mipmapped textures once on GL surface creation.
 * CPU bitmap painting is decoupled into [BitmapBundle] so it can run off-thread
 * before/during GL initialization without blocking the first SurfaceView frame.
 */
class TextureGenerator private constructor(
    val skyGradientTex: Int,
    val dirtGrassTex: Int,
    val woodCrateTex: Int,
    val woodBridgeTex: Int,
    val tunicClothTex: Int,
    val tunicChestTex: Int,
    val faceTex: Int,
    val hairTex: Int,
    val bandageWrapTex: Int,
    val leatherTex: Int,
    val shadowTex: Int,
    val ringTex: Int,
    val stoneWallTex: Int,
    val chainmailTex: Int,
    val vikingShieldTex: Int,
    val vikingBrigandineTex: Int,
    val vikingFaceTex: Int,
    val shadowArcTex: Int,
    val shadowBurstTex: Int,
    val shadowWispTex: Int
) {
    class BitmapBundle(
        val dirtGrass: Bitmap,
        val woodCrate: Bitmap,
        val woodBridge: Bitmap,
        val tunicCloth: Bitmap,
        val tunicChest: Bitmap,
        val face: Bitmap,
        val hair: Bitmap,
        val bandageWrap: Bitmap,
        val leather: Bitmap,
        val shadow: Bitmap,
        val ring: Bitmap,
        val stoneWall: Bitmap,
        val chainmail: Bitmap,
        val vikingShield: Bitmap,
        val vikingBrigandine: Bitmap,
        val vikingFace: Bitmap,
        val shadowArc: Bitmap,
        val shadowBurst: Bitmap,
        val shadowWisp: Bitmap
    )

    class IncrementalUploader(
        private val skyTexId: Int,
        private val bundle: BitmapBundle
    ) {
        private var step = 0
        private var dirtGrassTex = 0
        private var woodCrateTex = 0
        private var woodBridgeTex = 0
        private var tunicClothTex = 0
        private var tunicChestTex = 0
        private var faceTex = 0
        private var hairTex = 0
        private var bandageWrapTex = 0
        private var leatherTex = 0
        private var shadowTex = 0
        private var ringTex = 0
        private var stoneWallTex = 0
        private var chainmailTex = 0
        private var vikingShieldTex = 0
        private var vikingBrigandineTex = 0
        private var vikingFaceTex = 0
        private var shadowArcTex = 0
        private var shadowBurstTex = 0
        private var shadowWispTex = 0

        fun uploadNextBatch(count: Int = 4): TextureGenerator? {
            val target = (step + count).coerceAtMost(19)
            while (step < target) {
                when (step) {
                    0 -> dirtGrassTex = uploadBitmap(bundle.dirtGrass, repeat = true, mipmap = true)
                    1 -> woodCrateTex = uploadBitmap(bundle.woodCrate, repeat = false, mipmap = true)
                    2 -> woodBridgeTex = uploadBitmap(bundle.woodBridge, repeat = true, mipmap = true)
                    3 -> tunicClothTex = uploadBitmap(bundle.tunicCloth, repeat = true, mipmap = true)
                    4 -> tunicChestTex = uploadBitmap(bundle.tunicChest, repeat = true, mipmap = true)
                    5 -> faceTex = uploadBitmap(bundle.face, repeat = false, mipmap = true)
                    6 -> hairTex = uploadBitmap(bundle.hair, repeat = true, mipmap = true)
                    7 -> bandageWrapTex = uploadBitmap(bundle.bandageWrap, repeat = true, mipmap = true)
                    8 -> leatherTex = uploadBitmap(bundle.leather, repeat = true, mipmap = true)
                    9 -> shadowTex = uploadBitmap(bundle.shadow, repeat = false, mipmap = false)
                    10 -> ringTex = uploadBitmap(bundle.ring, repeat = false, mipmap = false)
                    11 -> stoneWallTex = uploadBitmap(bundle.stoneWall, repeat = true, mipmap = true)
                    12 -> chainmailTex = uploadBitmap(bundle.chainmail, repeat = true, mipmap = true)
                    13 -> vikingShieldTex = uploadBitmap(bundle.vikingShield, repeat = false, mipmap = true)
                    14 -> vikingBrigandineTex = uploadBitmap(bundle.vikingBrigandine, repeat = true, mipmap = true)
                    15 -> vikingFaceTex = uploadBitmap(bundle.vikingFace, repeat = false, mipmap = true)
                    16 -> shadowArcTex = uploadBitmap(bundle.shadowArc, repeat = false, mipmap = false)
                    17 -> shadowBurstTex = uploadBitmap(bundle.shadowBurst, repeat = false, mipmap = false)
                    18 -> shadowWispTex = uploadBitmap(bundle.shadowWisp, repeat = false, mipmap = false)
                }
                step++
            }
            if (step < 19) return null
            return TextureGenerator(
                skyGradientTex = skyTexId,
                dirtGrassTex = dirtGrassTex,
                woodCrateTex = woodCrateTex,
                woodBridgeTex = woodBridgeTex,
                tunicClothTex = tunicClothTex,
                tunicChestTex = tunicChestTex,
                faceTex = faceTex,
                hairTex = hairTex,
                bandageWrapTex = bandageWrapTex,
                leatherTex = leatherTex,
                shadowTex = shadowTex,
                ringTex = ringTex,
                stoneWallTex = stoneWallTex,
                chainmailTex = chainmailTex,
                vikingShieldTex = vikingShieldTex,
                vikingBrigandineTex = vikingBrigandineTex,
                vikingFaceTex = vikingFaceTex,
                shadowArcTex = shadowArcTex,
                shadowBurstTex = shadowBurstTex,
                shadowWispTex = shadowWispTex
            )
        }
    }

    companion object {
        fun startPrewarmAsync(): FutureTask<BitmapBundle> {
            val task = FutureTask { buildBitmapBundle() }
            Thread(task, "ShadeStep-TexPrewarm").apply {
                isDaemon = true
                priority = Thread.NORM_PRIORITY - 1
                start()
            }
            return task
        }

        fun uploadSkyTextureOnly(): Int {
            return uploadBitmap(createSkyGradientBitmap(), repeat = false, mipmap = false)
        }

        fun fromBundle(skyTexId: Int, bundle: BitmapBundle): TextureGenerator {
            return TextureGenerator(
                skyGradientTex = skyTexId,
                dirtGrassTex = uploadBitmap(bundle.dirtGrass, repeat = true, mipmap = true),
                woodCrateTex = uploadBitmap(bundle.woodCrate, repeat = false, mipmap = true),
                woodBridgeTex = uploadBitmap(bundle.woodBridge, repeat = true, mipmap = true),
                tunicClothTex = uploadBitmap(bundle.tunicCloth, repeat = true, mipmap = true),
                tunicChestTex = uploadBitmap(bundle.tunicChest, repeat = true, mipmap = true),
                faceTex = uploadBitmap(bundle.face, repeat = false, mipmap = true),
                hairTex = uploadBitmap(bundle.hair, repeat = true, mipmap = true),
                bandageWrapTex = uploadBitmap(bundle.bandageWrap, repeat = true, mipmap = true),
                leatherTex = uploadBitmap(bundle.leather, repeat = true, mipmap = true),
                shadowTex = uploadBitmap(bundle.shadow, repeat = false, mipmap = false),
                ringTex = uploadBitmap(bundle.ring, repeat = false, mipmap = false),
                stoneWallTex = uploadBitmap(bundle.stoneWall, repeat = true, mipmap = true),
                chainmailTex = uploadBitmap(bundle.chainmail, repeat = true, mipmap = true),
                vikingShieldTex = uploadBitmap(bundle.vikingShield, repeat = false, mipmap = true),
                vikingBrigandineTex = uploadBitmap(bundle.vikingBrigandine, repeat = true, mipmap = true),
                vikingFaceTex = uploadBitmap(bundle.vikingFace, repeat = false, mipmap = true),
                shadowArcTex = uploadBitmap(bundle.shadowArc, repeat = false, mipmap = false),
                shadowBurstTex = uploadBitmap(bundle.shadowBurst, repeat = false, mipmap = false),
                shadowWispTex = uploadBitmap(bundle.shadowWisp, repeat = false, mipmap = false)
            )
        }

        fun buildBitmapBundle(): BitmapBundle {
            return BitmapBundle(
                dirtGrass = createDirtGrassBitmap(),
                woodCrate = createWoodCrateBitmap(),
                woodBridge = createWoodPlanksBitmap(),
                tunicCloth = createWeatheredTunicBitmap(),
                tunicChest = createTunicChestBitmap(),
                face = createAnimeFaceBitmap(),
                hair = createHairStrandBitmap(),
                bandageWrap = createBandageWrapBitmap(),
                leather = createLeatherBitmap(),
                shadow = createShadowBitmap(),
                ring = createRippleRingBitmap(),
                stoneWall = createStoneWallBitmap(),
                chainmail = createChainmailBitmap(),
                vikingShield = createVikingShieldBitmap(),
                vikingBrigandine = createVikingBrigandineBitmap(),
                vikingFace = createVikingFaceBitmap(),
                shadowArc = createShadowArcBitmap(),
                shadowBurst = createShadowBurstBitmap(),
                shadowWisp = createShadowWispBitmap()
            )
        }

        private fun uploadBitmap(bmp: Bitmap, repeat: Boolean, mipmap: Boolean): Int {
            val ids = IntArray(1)
            GLES20.glGenTextures(1, ids, 0)
            val id = ids[0]
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, id)
            val wrap = if (repeat) GLES20.GL_REPEAT else GLES20.GL_CLAMP_TO_EDGE
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, wrap)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, wrap)
            GLES20.glTexParameteri(
                GLES20.GL_TEXTURE_2D,
                GLES20.GL_TEXTURE_MIN_FILTER,
                if (mipmap) GLES20.GL_LINEAR_MIPMAP_LINEAR else GLES20.GL_LINEAR
            )
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
            GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, bmp, 0)
            if (mipmap) {
                GLES20.glGenerateMipmap(GLES20.GL_TEXTURE_2D)
            }
            bmp.recycle()
            return id
        }

    /** Seamless tileable packed earth, soil pebbles, and mossy grass turf ground texture. */
    private fun createDirtGrassBitmap(): Bitmap {
        val size = 256
        val s = size.toFloat()
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.rgb(88, 67, 46)) // packed dark earth base
        val rng = Random(42)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val wrapOffsets = floatArrayOf(-s, 0f, s)

        // 1. Subtle packed dirt tone variations (warm clay & damp earth pockets)
        for (i in 0 until 26) {
            val bx = rng.nextFloat() * s
            val by = rng.nextFloat() * s
            val r = 20f + rng.nextFloat() * 34f
            val warm = rng.nextBoolean()
            val col = if (warm) Color.argb(95, 110, 84, 56) else Color.argb(105, 62, 46, 32)
            for (ox in wrapOffsets) {
                for (oy in wrapOffsets) {
                    val cx = bx + ox
                    val cy = by + oy
                    if (cx + r < 0f || cx - r > s || cy + r < 0f || cy - r > s) continue
                    paint.shader = RadialGradient(
                        cx, cy, r,
                        intArrayOf(col, Color.TRANSPARENT),
                        floatArrayOf(0f, 1f),
                        Shader.TileMode.CLAMP
                    )
                    c.drawCircle(cx, cy, r, paint)
                }
            }
        }
        paint.shader = null

        // 2. Organic mossy forest-grass islands wrapping seamlessly across tile boundaries
        for (i in 0 until 22) {
            val bx = rng.nextFloat() * s
            val by = rng.nextFloat() * s
            val r = 24f + rng.nextFloat() * 44f
            val gTone = rng.nextInt(3)
            val centerCol = when (gTone) {
                0 -> Color.argb(215, 58, 84, 39)
                1 -> Color.argb(205, 70, 96, 46)
                else -> Color.argb(195, 48, 70, 34)
            }
            val midCol = Color.argb(130, 56, 76, 38)
            for (ox in wrapOffsets) {
                for (oy in wrapOffsets) {
                    val cx = bx + ox
                    val cy = by + oy
                    if (cx + r < 0f || cx - r > s || cy + r < 0f || cy - r > s) continue
                    paint.shader = RadialGradient(
                        cx, cy, r,
                        intArrayOf(centerCol, midCol, Color.TRANSPARENT),
                        floatArrayOf(0f, 0.56f, 1f),
                        Shader.TileMode.CLAMP
                    )
                    c.drawCircle(cx, cy, r, paint)
                }
            }
        }
        paint.shader = null

        // 3. Fine dirt grain, pebbles & small turf tufts
        paint.style = Paint.Style.FILL
        for (i in 0 until 240) {
            val px = rng.nextFloat() * s
            val py = rng.nextFloat() * s
            val rad = 1.1f + rng.nextFloat() * 2.4f
            paint.color = when (rng.nextInt(4)) {
                0 -> Color.argb(145, 52, 38, 26)
                1 -> Color.argb(130, 126, 110, 88)
                2 -> Color.argb(135, 98, 80, 58)
                else -> Color.argb(120, 62, 86, 42)
            }
            for (ox in wrapOffsets) {
                for (oy in wrapOffsets) {
                    val cx = px + ox
                    val cy = py + oy
                    if (cx + rad < 0f || cx - rad > s || cy + rad < 0f || cy - rad > s) continue
                    c.drawCircle(cx, cy, rad, paint)
                }
            }
        }

        // 4. Short grass blade tufts for crisp ground texture detail
        paint.style = Paint.Style.STROKE
        paint.strokeCap = Paint.Cap.ROUND
        for (i in 0 until 135) {
            val gx = rng.nextFloat() * s
            val gy = rng.nextFloat() * s
            val len = 4f + rng.nextFloat() * 6f
            val lean = (rng.nextFloat() - 0.5f) * 6f
            paint.strokeWidth = 1.5f + rng.nextFloat() * 1.1f
            paint.color = if (rng.nextBoolean()) {
                Color.argb(160, 84, 112, 54)
            } else {
                Color.argb(150, 42, 62, 30)
            }
            for (ox in wrapOffsets) {
                for (oy in wrapOffsets) {
                    val x0 = gx + ox
                    val y0 = gy + oy
                    if (x0 < -10f || x0 > s + 10f || y0 < -10f || y0 > s + 10f) continue
                    c.drawLine(x0, y0, x0 + lean, y0 - len, paint)
                }
            }
        }
        return bmp
    }

    private fun createWoodCrateBitmap(): Bitmap {
        val size = 256
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.rgb(122, 86, 54))
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val rng = Random(21)
        // horizontal inner planks
        for (i in 0..5) {
            val y = i * (size / 6f)
            paint.color = Color.rgb(128 + rng.nextInt(-12, 12), 90 + rng.nextInt(-10, 10), 56 + rng.nextInt(-8, 8))
            c.drawRect(0f, y + 2f, size.toFloat(), y + size / 6f - 2f, paint)
            paint.color = Color.rgb(66, 44, 28)
            c.drawRect(0f, y, size.toFloat(), y + 3f, paint)
        }
        // diagonal brace
        paint.color = Color.rgb(148, 106, 68)
        paint.strokeWidth = 24f
        c.drawLine(24f, size - 24f, size - 24f, 24f, paint)
        // outer frame
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 26f
        paint.color = Color.rgb(98, 68, 42)
        c.drawRect(13f, 13f, size - 13f, size - 13f, paint)
        // iron corner nails
        paint.style = Paint.Style.FILL
        paint.color = Color.rgb(44, 42, 40)
        for (px in listOf(22f, size - 22f)) {
            for (py in listOf(22f, size - 22f)) {
                c.drawCircle(px, py, 5f, paint)
            }
        }
        return bmp
    }

    private fun createWoodPlanksBitmap(): Bitmap {
        val size = 256
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.rgb(92, 62, 38))
        val paint = Paint()
        val rng = Random(77)
        val count = 6
        val ph = size.toFloat() / count
        for (i in 0 until count) {
            val y = i * ph
            paint.color = Color.rgb(174 + rng.nextInt(-16, 16), 124 + rng.nextInt(-12, 12), 78 + rng.nextInt(-10, 10))
            c.drawRect(0f, y + 3f, size.toFloat(), y + ph - 3f, paint)
            paint.color = Color.argb(46, 255, 232, 192)
            c.drawRect(0f, y + 5f, size.toFloat(), y + 9f, paint)
        }
        return bmp
    }

    /** Weathered charcoal cloth with subtle warm dirt mottling, fold streaks, and stitched seams. */
    private fun createWeatheredTunicBitmap(): Bitmap {
        val size = 256
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.rgb(220, 218, 214))
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val rng = Random(31)
        // Fine linen weave
        for (i in 0 until size step 4) {
            val v = 205 + rng.nextInt(-14, 14)
            paint.color = Color.rgb(v, v - 1, v - 3)
            c.drawLine(0f, i.toFloat(), size.toFloat(), i.toFloat(), paint)
            c.drawLine(i.toFloat(), 0f, i.toFloat(), size.toFloat(), paint)
        }
        // Subtle warm grime / wear mottling matching the concept art
        for (i in 0 until 26) {
            val cx = rng.nextFloat() * size
            val cy = rng.nextFloat() * size
            val r = 18f + rng.nextFloat() * 34f
            paint.shader = RadialGradient(
                cx, cy, r,
                intArrayOf(Color.argb(46, 118, 92, 68), Color.TRANSPARENT),
                floatArrayOf(0f, 1f),
                Shader.TileMode.CLAMP
            )
            c.drawCircle(cx, cy, r, paint)
        }
        paint.shader = null
        // Subtle vertical cloth fold shading streaks + belt contact AO gradient at top & warm wear at bottom
        paint.shader = LinearGradient(
            0f, 0f, 0f, size.toFloat(),
            intArrayOf(Color.argb(65, 16, 18, 22), Color.argb(0, 0, 0, 0), Color.argb(56, 78, 62, 46)),
            floatArrayOf(0f, 0.24f, 1f),
            Shader.TileMode.CLAMP
        )
        c.drawRect(0f, 0f, size.toFloat(), size.toFloat(), paint)
        paint.shader = null
        for (i in 0 until 12) {
            val x = i * (size / 12f) + rng.nextFloat() * 12f
            paint.color = Color.argb(42, 26, 28, 32)
            paint.strokeWidth = 6f + rng.nextFloat() * 6f
            c.drawLine(x, 0f, x + rng.nextFloat() * 10f - 5f, size.toFloat(), paint)
        }
        // Subtle hand-stitched seam dashes
        paint.color = Color.argb(95, 40, 34, 28)
        paint.strokeWidth = 2.8f
        for (y in 8 until size step 14) {
            c.drawLine(size * 0.25f - 5f, y.toFloat(), size * 0.25f + 5f, y.toFloat(), paint)
            c.drawLine(size * 0.75f - 5f, y.toFloat(), size * 0.75f + 5f, y.toFloat(), paint)
        }
        return bmp
    }

    /**
     * Hand-painted anime rogue tunic texture (matches frames 00:03–00:04 & concept art):
     * soft charcoal linen weave, vertical fold shadows, warm lower-hem grime, shoulder stitching,
     * and crisp laced leather V-neck cord centered on the front (+Z = u = 0.25 on createLoft!).
     */
    private fun createTunicChestBitmap(): Bitmap {
        val size = 256
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.rgb(218, 218, 222))
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val rng = Random(47)

        // Subtle weave
        for (i in 0 until size step 4) {
            val v = 204 + rng.nextInt(-14, 14)
            paint.color = Color.rgb(v, v, v + 2)
            c.drawLine(0f, i.toFloat(), size.toFloat(), i.toFloat(), paint)
            c.drawLine(i.toFloat(), 0f, i.toFloat(), size.toFloat(), paint)
        }
        // Subtle lower-hem warm dirt gradient & ambient darkening
        paint.shader = LinearGradient(
            0f, 0f, 0f, size.toFloat(),
            intArrayOf(Color.argb(18, 20, 22, 26), Color.argb(8, 255, 255, 255), Color.argb(72, 74, 58, 44)),
            floatArrayOf(0f, 0.35f, 1f),
            Shader.TileMode.CLAMP
        )
        c.drawRect(0f, 0f, size.toFloat(), size.toFloat(), paint)
        paint.shader = null

        // Vertical fabric drape folds around chest/waist
        for (i in 0 until 12) {
            val x = i * (size / 12f) + rng.nextFloat() * 10f
            paint.color = Color.argb(38, 28, 30, 34)
            paint.strokeWidth = 7f + rng.nextFloat() * 5f
            c.drawLine(x, 0f, x + rng.nextFloat() * 8f - 4f, size.toFloat(), paint)
        }
        // Warm subtle grime mottling
        for (i in 0 until 24) {
            val cx = rng.nextFloat() * size
            val cy = size * 0.25f + rng.nextFloat() * size * 0.7f
            val r = 16f + rng.nextFloat() * 28f
            paint.shader = RadialGradient(
                cx, cy, r,
                intArrayOf(Color.argb(46, 112, 86, 62), Color.TRANSPARENT),
                floatArrayOf(0f, 1f),
                Shader.TileMode.CLAMP
            )
            c.drawCircle(cx, cy, r, paint)
        }
        paint.shader = null

        // Hand-stitched diagonal shoulder seams & side seams
        paint.color = Color.argb(120, 52, 42, 34)
        paint.strokeWidth = 2.6f
        for (y in 12 until size step 14) {
            c.drawLine(size * 0.0f + 4f, y.toFloat(), size * 0.0f + 12f, y.toFloat(), paint)
            c.drawLine(size * 0.50f - 4f, y.toFloat(), size * 0.50f + 4f, y.toFloat(), paint)
        }

        // Clean matte slate-charcoal open U/V tunic neck slit at u = 0.25 (+Z front) matching PROT_BOY_01
        val cx = size * 0.25f
        val vPath = Path().apply {
            moveTo(cx - 16f, 4f)
            lineTo(cx - 6f, 52f)
            quadTo(cx, 58f, cx + 6f, 52f)
            lineTo(cx + 16f, 4f)
            close()
        }
        paint.style = Paint.Style.FILL
        paint.color = Color.rgb(120, 122, 128)
        c.drawPath(vPath, paint)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 5.5f
        paint.color = Color.rgb(58, 60, 66)
        c.drawPath(vPath, paint)
        return bmp
    }

    /**
     * Hand-painted 512x512 Anime Rogue Face Texture mapped directly onto createSculptedHead() UV layout:
     *   u = 0.25 is straight forward (+Z)
     *   Left eye (+X) ≈ u = 0.184, Right eye (-X) ≈ u = 0.316
     *   Eye level ≈ v = 0.523, Brows ≈ v = 0.468, Nose ≈ v = 0.60, Mouth ≈ v = 0.655
     */
    private fun createAnimeFaceBitmap(): Bitmap {
        val w = 512
        val h = 512
        val bmp = Bitmap.createBitmap(256, 256, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.scale(0.5f, 0.5f)
        // Base warm anime skin tone (multiplied by near-white vertex color so colors stay exact)
        c.drawColor(Color.rgb(236, 194, 162))
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        val fcx = w * 0.25f // exact +Z front center (128px)
        val eyeY = h * 0.525f
        val eyeOffset = w * 0.068f // crisp anime spacing matching video frame 00:04

        // Shaded wheat-blonde scalp/forehead hair coverage + dark under-hood shadow so no bare bald skin shows
        paint.style = Paint.Style.FILL
        paint.shader = LinearGradient(
            0f, h * 0.05f, 0f, h * 0.45f,
            intArrayOf(Color.rgb(86, 68, 44), Color.rgb(154, 122, 78), Color.rgb(194, 158, 102)),
            floatArrayOf(0f, 0.55f, 1f),
            Shader.TileMode.CLAMP
        )
        // Upper crown & sides completely covered in hair tone
        c.drawRect(0f, 0f, w.toFloat(), h * 0.375f, paint)
        // Swept bang silhouette across upper forehead & down temples
        val hairEdge = Path().apply {
            moveTo(0f, h * 0.37f)
            lineTo(fcx - 74f, h * 0.55f)
            quadTo(fcx - 42f, h * 0.44f, fcx - 12f, h * 0.42f)
            lineTo(fcx, h * 0.455f)
            lineTo(fcx + 14f, h * 0.42f)
            quadTo(fcx + 44f, h * 0.44f, fcx + 76f, h * 0.55f)
            lineTo(w.toFloat(), h * 0.37f)
            lineTo(w.toFloat(), 0f)
            lineTo(0f, 0f)
            close()
        }
        c.drawPath(hairEdge, paint)
        paint.shader = null

        // Deeper soft hood/bang cast shadow across forehead down past brow line
        paint.shader = LinearGradient(
            0f, h * 0.16f, 0f, h * 0.78f,
            intArrayOf(Color.argb(215, 28, 22, 18), Color.argb(98, 66, 44, 32), Color.argb(0, 0, 0, 0), Color.argb(46, 134, 82, 60)),
            floatArrayOf(0f, 0.48f, 0.66f, 1f),
            Shader.TileMode.CLAMP
        )
        c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), paint)
        paint.shader = null

        // Soft cheek blush & under-eye warmth
        for (side in floatArrayOf(-1f, 1f)) {
            val bx = fcx + side * (eyeOffset + 4f)
            val by = eyeY + 28f
            paint.shader = RadialGradient(
                bx, by, 24f,
                intArrayOf(Color.argb(58, 214, 114, 94), Color.TRANSPARENT),
                floatArrayOf(0f, 1f),
                Shader.TileMode.CLAMP
            )
            c.drawCircle(bx, by, 24f, paint)
        }
        paint.shader = null

        // Subtle small cheek battle scrape / dirt mark (matching concept art!)
        paint.color = Color.argb(78, 122, 82, 58)
        paint.strokeWidth = 2.6f
        c.drawLine(fcx + 42f, eyeY + 24f, fcx + 51f, eyeY + 29f, paint)
        paint.color = Color.argb(60, 168, 100, 78)
        c.drawLine(fcx - 46f, eyeY + 19f, fcx - 38f, eyeY + 24f, paint)

        // Draw sleek, narrower determined anime almond eyes matching the video turnaround
        for (side in floatArrayOf(-1f, 1f)) {
            val ex = fcx + side * eyeOffset
            val ew = 19.0f
            val eh = 13.0f

            // Subtle upper eyelid crease shadow
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 2.2f
            paint.color = Color.argb(140, 108, 68, 48)
            val crease = Path().apply {
                moveTo(ex - ew * 0.85f, eyeY - eh * 0.96f)
                quadTo(ex, eyeY - eh * 1.24f, ex + ew * 0.85f, eyeY - eh * 0.86f)
            }
            c.drawPath(crease, paint)

            // Crisp off-white sclera shaped to sleek determined almond eye
            val sclera = Path().apply {
                moveTo(ex - ew, eyeY + 1.8f)
                quadTo(ex, eyeY - eh * 1.04f, ex + ew, eyeY + 0.4f)
                quadTo(ex, eyeY + eh * 0.90f, ex - ew, eyeY + 1.8f)
                close()
            }
            paint.style = Paint.Style.FILL
            paint.color = Color.rgb(240, 240, 244)
            c.drawPath(sclera, paint)

            // Layered darker muted slate-steel blue iris clipped inside sclera
            c.save()
            c.clipPath(sclera)
            val ix = ex - side * 1.1f
            val iy = eyeY + 0.8f
            val ir = 10.6f
            paint.shader = LinearGradient(
                ix, iy - ir, ix, iy + ir,
                intArrayOf(Color.rgb(16, 28, 44), Color.rgb(38, 72, 102), Color.rgb(98, 138, 168)),
                floatArrayOf(0f, 0.56f, 1f),
                Shader.TileMode.CLAMP
            )
            c.drawOval(ix - ir * 0.88f, iy - ir, ix + ir * 0.88f, iy + ir, paint)
            paint.shader = null

            // Dark iris ring
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 2.2f
            paint.color = Color.rgb(16, 22, 34)
            c.drawOval(ix - ir * 0.88f, iy - ir, ix + ir * 0.88f, iy + ir, paint)

            // Deep dark pupil
            paint.style = Paint.Style.FILL
            paint.color = Color.rgb(14, 18, 26)
            c.drawOval(ix - 4.4f, iy - 5.4f, ix + 4.4f, iy + 5.4f, paint)

            // Upper eyelid cast shadow over top of iris
            paint.color = Color.argb(120, 16, 20, 30)
            c.drawRect(ex - ew, eyeY - eh, ex + ew, eyeY - 2.8f, paint)

            // Slightly softer twin white anime catchlights
            paint.color = Color.argb(232, 248, 250, 255)
            c.drawCircle(ix - 3.8f, iy - 3.8f, 2.8f, paint)
            c.drawCircle(ix + 3.9f, iy + 3.4f, 1.4f, paint)
            c.restore()

            // Sharp slightly flatter upper eyelash line
            paint.style = Paint.Style.STROKE
            paint.strokeCap = Paint.Cap.ROUND
            paint.strokeWidth = 5.2f
            paint.color = Color.rgb(26, 18, 14)
            val lash = Path().apply {
                moveTo(ex - ew * 1.08f, eyeY + (if (side < 0) -0.4f else 1.8f))
                quadTo(ex, eyeY - eh * 1.02f, ex + ew * 1.08f, eyeY + (if (side > 0) -0.4f else 1.8f))
            }
            c.drawPath(lash, paint)

            // Thin subtle lower lash line
            paint.strokeWidth = 1.8f
            paint.color = Color.argb(145, 62, 40, 28)
            val lowerLash = Path().apply {
                moveTo(ex - ew * 0.65f, eyeY + eh * 0.64f)
                quadTo(ex, eyeY + eh * 0.86f, ex + ew * 0.65f, eyeY + eh * 0.64f)
            }
            c.drawPath(lowerLash, paint)

            // Clean serious angled brow
            paint.strokeWidth = 4.4f
            paint.color = Color.rgb(74, 48, 26)
            val brow = Path().apply {
                val innerX = fcx + side * (eyeOffset - 18f)
                val outerX = fcx + side * (eyeOffset + 21f)
                moveTo(innerX, eyeY - 19f)
                quadTo(ex, eyeY - 26f, outerX, eyeY - 25.5f)
            }
            c.drawPath(brow, paint)
        }

        // Delicate anime nose shadow & subtle bridge highlight
        val noseY = h * 0.600f
        paint.style = Paint.Style.FILL
        paint.color = Color.argb(92, 134, 86, 62)
        val noseShadow = Path().apply {
            moveTo(fcx + 2f, noseY - 12f)
            lineTo(fcx + 6f, noseY + 2f)
            lineTo(fcx - 3f, noseY + 4f)
            close()
        }
        c.drawPath(noseShadow, paint)
        paint.color = Color.argb(110, 255, 240, 224)
        c.drawCircle(fcx - 2f, noseY - 2f, 2.2f, paint)

        // Subtle determined mouth line + soft lower-lip shadow
        val mouthY = h * 0.658f
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 2.6f
        paint.color = Color.rgb(122, 72, 58)
        val mouth = Path().apply {
            moveTo(fcx - 14f, mouthY + 1f)
            quadTo(fcx, mouthY - 1.5f, fcx + 14f, mouthY + 1.5f)
        }
        c.drawPath(mouth, paint)
        paint.color = Color.argb(75, 168, 108, 86)
        paint.strokeWidth = 2.0f
        c.drawLine(fcx - 6f, mouthY + 6.5f, fcx + 6f, mouthY + 6.5f, paint)

        return bmp
    }

    /** Wheat-blonde hair texture calibrated to #D9B782 with shaded roots & soft sheen. */
    private fun createHairStrandBitmap(): Bitmap {
        val size = 256
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        paint.shader = LinearGradient(
            0f, 0f, 0f, size.toFloat(),
            intArrayOf(
                Color.rgb(154, 124, 78),
                Color.rgb(208, 174, 120),
                Color.rgb(232, 198, 146),
                Color.rgb(186, 152, 102)
            ),
            floatArrayOf(0f, 0.28f, 0.62f, 1f),
            Shader.TileMode.CLAMP
        )
        c.drawRect(0f, 0f, size.toFloat(), size.toFloat(), paint)
        paint.shader = null

        val rng = Random(83)
        for (i in 0 until 64) {
            val x = rng.nextFloat() * size
            val dark = i % 2 == 0
            paint.color = if (dark) Color.argb(64, 118, 92, 54) else Color.argb(60, 246, 226, 184)
            paint.strokeWidth = 2f + rng.nextFloat() * 4.0f
            c.drawLine(x, 0f, x + rng.nextFloat() * 12f - 6f, size.toFloat(), paint)
        }
        paint.shader = LinearGradient(
            0f, size * 0.30f, 0f, size * 0.56f,
            intArrayOf(Color.TRANSPARENT, Color.argb(72, 252, 238, 206), Color.TRANSPARENT),
            floatArrayOf(0f, 0.5f, 1f),
            Shader.TileMode.CLAMP
        )
        c.drawRect(0f, size * 0.30f, size.toFloat(), size * 0.56f, paint)
        return bmp
    }

    /** Crisp PS2 khaki-tan cloth wrap texture for fingerless forearm/hand wraps and boot lace highlights. */
    private fun createBandageWrapBitmap(): Bitmap {
        val size = 256
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.rgb(224, 214, 198))
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val rng = Random(17)
        val bandH = 38f
        var y = 0f
        while (y < size + bandH) {
            val shade = 212 + rng.nextInt(-14, 14)
            paint.color = Color.rgb(shade + 6, shade, shade - 10)
            paint.style = Paint.Style.FILL
            c.drawRect(0f, y, size.toFloat(), y + bandH - 4f, paint)
            paint.color = Color.rgb(122, 102, 78)
            c.drawRect(0f, y + bandH - 4.5f, size.toFloat(), y + bandH, paint)
            y += bandH
        }
        // Subtle woven cross-grain lines (3D straps provide crisp geometric criss-crossing)
        paint.style = Paint.Style.STROKE
        paint.strokeCap = Paint.Cap.ROUND
        val step = 64f
        var x = -size.toFloat()
        while (x < size * 2f) {
            paint.color = Color.argb(85, 86, 68, 50)
            paint.strokeWidth = 6f
            c.drawLine(x, 0f, x + size.toFloat(), size.toFloat(), paint)
            c.drawLine(x + size.toFloat(), 0f, x, size.toFloat(), paint)
            x += step
        }
        return bmp
    }

    /** Rich warm stitched leather texture for belt, pouch, sheaths, and boots. */
    private fun createLeatherBitmap(): Bitmap {
        val size = 128
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.rgb(212, 198, 184))
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val rng = Random(53)
        for (i in 0 until 120) {
            val shade = 190 + rng.nextInt(-22, 24)
            paint.color = Color.rgb(shade + 6, shade, shade - 8)
            c.drawCircle(rng.nextFloat() * size, rng.nextFloat() * size, 3f + rng.nextFloat() * 5f, paint)
        }
        // Subtle seam stitching along borders
        paint.color = Color.argb(120, 62, 40, 26)
        paint.strokeWidth = 2f
        for (i in 6 until size step 12) {
            c.drawLine(i.toFloat(), 8f, i + 5f, 8f, paint)
            c.drawLine(i.toFloat(), size - 8f, i + 5f, size - 8f, paint)
        }
        return bmp
    }

    private fun createShadowBitmap(): Bitmap {
        val size = 128
        val bmp = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.scale(0.5f, 0.5f)
        val r = size * 0.5f
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.shader = RadialGradient(
            r, r, r,
            intArrayOf(Color.argb(145, 10, 12, 16), Color.argb(72, 10, 12, 16), Color.TRANSPARENT),
            floatArrayOf(0f, 0.55f, 1f),
            Shader.TileMode.CLAMP
        )
        c.drawCircle(r, r, r, p)
        return bmp
    }

    private fun createSkyGradientBitmap(): Bitmap {
        val bmp = Bitmap.createBitmap(16, 256, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val paint = Paint()
        paint.shader = LinearGradient(
            0f, 0f, 0f, 256f,
            intArrayOf(
                Color.rgb(34, 45, 68),   // deep dusk slate-indigo zenith
                Color.rgb(54, 68, 94),   // overcast twilight upper sky
                Color.rgb(84, 94, 110),  // cool moody slate mist
                Color.rgb(118, 108, 98), // muted dusk horizon glow
                Color.rgb(72, 70, 68)    // darkened distant castle haze
            ),
            floatArrayOf(0f, 0.34f, 0.62f, 0.85f, 1f),
            Shader.TileMode.CLAMP
        )
        c.drawRect(0f, 0f, 16f, 256f, paint)
        return bmp
    }

    private fun createRippleRingBitmap(): Bitmap {
        val size = 128
        val bmp = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.scale(0.5f, 0.5f)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.style = Paint.Style.STROKE
        p.strokeWidth = 7f
        p.color = Color.argb(200, 238, 224, 195)
        c.drawCircle(size * 0.5f, size * 0.5f, size * 0.42f, p)
        return bmp
    }

    /** Sunlit warm weathered limestone ashlar masonry with olive moss matching the castle concept art. */
    private fun createStoneWallBitmap(): Bitmap {
        val size = 256
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.rgb(112, 106, 94)) // warm recessed mortar
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val rng = Random(109)
        val rows = 6
        val rh = size.toFloat() / rows
        for (r in 0 until rows) {
            val cols = if (r % 2 == 0) 4 else 3
            val cw = size.toFloat() / cols
            val off = if (r % 2 == 0) 0f else cw * 0.36f
            for (col in -1..cols) {
                val jitterW = rng.nextInt(-6, 7).toFloat()
                val x0 = col * cw + off + 3f
                val y0 = r * rh + 3f
                val x1 = x0 + cw - 6f + jitterW
                val y1 = y0 + rh - 6f
                val base = 200 + rng.nextInt(-18, 22)
                val warm = rng.nextInt(4, 16)
                paint.style = Paint.Style.FILL
                paint.color = Color.rgb(
                    (base + warm).coerceIn(148, 240),
                    (base + warm / 2).coerceIn(144, 234),
                    (base - warm / 2).coerceIn(124, 214)
                )
                c.drawRoundRect(x0, y0, x1, y1, 5f, 5f, paint)
                paint.color = Color.argb(54, 255, 248, 234)
                c.drawRoundRect(x0 + 2f, y0 + 2f, x1 - 4f, y0 + 8f, 3f, 3f, paint)
                paint.color = Color.argb(46, 56, 50, 42)
                c.drawRect(x0 + 2f, y1 - 6f, x1 - 2f, y1, paint)
                if (rng.nextFloat() < 0.35f) {
                    paint.color = Color.argb(85, 78, 72, 62)
                    paint.strokeWidth = 1.6f
                    val cx0 = x0 + rng.nextFloat() * (x1 - x0) * 0.7f
                    val cy0 = y0 + rng.nextFloat() * (y1 - y0) * 0.5f
                    c.drawLine(cx0, cy0, cx0 + rng.nextFloat() * 18f - 9f, cy0 + rng.nextFloat() * 16f, paint)
                }
                if (rng.nextFloat() < 0.44f) {
                    paint.color = Color.argb(86, 94, 126, 62)
                    c.drawCircle(x0 + rng.nextFloat() * (x1 - x0), y1 - 4f, 6f + rng.nextFloat() * 9f, paint)
                }
            }
        }
        return bmp
    }

    /** Interlocking iron chainmail ring pattern for the Viking warrior's hauberk & loin apron. */
    private fun createChainmailBitmap(): Bitmap {
        val size = 128
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.rgb(42, 44, 48))
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        paint.style = Paint.Style.STROKE
        val stepX = 12f
        val stepY = 8f
        val r = 5.4f
        var row = 0
        var y = 0f
        while (y <= size + stepY) {
            val ox = if (row % 2 == 0) 0f else stepX * 0.5f
            var x = -stepX
            while (x <= size + stepX) {
                paint.strokeWidth = 2.6f
                paint.color = Color.rgb(22, 24, 28)
                c.drawCircle(x + ox, y + 1.2f, r, paint)
                paint.strokeWidth = 2.0f
                paint.color = Color.rgb(154, 158, 166)
                c.drawCircle(x + ox, y, r, paint)
                paint.strokeWidth = 1.0f
                paint.color = Color.argb(170, 224, 228, 235)
                c.drawArc(x + ox - r, y - r, x + ox + r, y + r, 200f, 110f, false, paint)
                x += stepX
            }
            y += stepY
            row++
        }
        return bmp
    }

    /** Warm weathered vertical oak shield planks matching the PS2 Viking Guard back view. */
    private fun createVikingShieldBitmap(): Bitmap {
        val size = 256
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val rng = Random(77)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        // Base warm golden-oak wood boards
        c.drawColor(Color.rgb(154, 118, 78))
        val planks = 6
        val pw = size.toFloat() / planks
        for (i in 0 until planks) {
            val x = i * pw
            val delta = rng.nextInt(-18, 18)
            paint.color = Color.rgb(
                (156 + delta).coerceIn(96, 200),
                (118 + delta).coerceIn(72, 162),
                (76 + delta).coerceIn(48, 118)
            )
            c.drawRect(x + 1.5f, 0f, x + pw - 1.5f, size.toFloat(), paint)
            // Crisp dark wood plank groove seam
            paint.color = Color.rgb(52, 36, 24)
            c.drawRect(x, 0f, x + 3.0f, size.toFloat(), paint)
            // Wood grain streaks
            for (g in 0..10) {
                val gx = x + 3f + rng.nextFloat() * (pw - 6f)
                paint.color = Color.argb(46, 68, 44, 24)
                paint.strokeWidth = 1.6f
                c.drawLine(gx, 0f, gx + rng.nextFloat() * 5f - 2.5f, size.toFloat(), paint)
            }
        }
        // Subtle darker rim bevel shading around shield perimeter
        val cx = size * 0.5f
        val cy = size * 0.5f
        paint.shader = RadialGradient(
            cx, cy, size * 0.52f,
            intArrayOf(
                Color.argb(20, 0, 0, 0),
                Color.argb(0, 255, 232, 196),
                Color.argb(95, 42, 28, 18),
                Color.argb(170, 24, 18, 12)
            ),
            floatArrayOf(0f, 0.58f, 0.85f, 1f),
            Shader.TileMode.CLAMP
        )
        c.drawCircle(cx, cy, size * 0.52f, paint)
        return bmp
    }

    /** Riveted square brown-leather lamellar/brigandine plates matching PS2 Viking Guard sheet. */
    private fun createVikingBrigandineBitmap(): Bitmap {
        val size = 256
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.rgb(66, 40, 26)) // dark seam backing
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val rng = Random(91)
        val rows = 6
        val cols = 6
        val rh = size.toFloat() / rows
        val cw = size.toFloat() / cols
        for (r in 0 until rows) {
            for (col in 0 until cols) {
                val x0 = col * cw + 2.5f
                val y0 = r * rh + 2.5f
                val x1 = (col + 1) * cw - 2.5f
                val y1 = (r + 1) * rh - 2.5f
                val d = rng.nextInt(-14, 14)
                paint.style = Paint.Style.FILL
                paint.color = Color.rgb(
                    (156 + d).coerceIn(108, 194),
                    (104 + d * 2 / 3).coerceIn(68, 138),
                    (70 + d / 2).coerceIn(44, 98)
                )
                c.drawRoundRect(x0, y0, x1, y1, 3f, 3f, paint)
                paint.color = Color.argb(66, 236, 194, 148)
                c.drawRect(x0 + 2f, y0 + 2f, x1 - 2f, y0 + 5.5f, paint)
                paint.color = Color.argb(74, 34, 18, 10)
                c.drawRect(x0 + 2f, y1 - 5f, x1 - 2f, y1 - 2f, paint)
                val rx = (x0 + x1) * 0.5f
                val ry = (y0 + y1) * 0.5f
                paint.color = Color.rgb(38, 28, 22)
                c.drawCircle(rx, ry + 1.0f, 3.9f, paint)
                paint.color = Color.rgb(218, 210, 194)
                c.drawCircle(rx, ry, 3.0f, paint)
                paint.color = Color.argb(136, 190, 148, 104)
                paint.strokeWidth = 1.8f
                c.drawLine(x0 + 1f, ry, x0 + 5f, ry, paint)
                c.drawLine(x1 - 5f, ry, x1 - 1f, ry, paint)
            }
        }
        return bmp
    }

    /** Stern fair-skinned Norse warrior face painted directly onto headMesh UV layout (u = 0.25 = +Z). */
    private fun createVikingFaceBitmap(): Bitmap {
        val w = 256
        val h = 256
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.rgb(208, 162, 130))
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        // Shadow under helmet brow & spectacle eye guard
        paint.shader = LinearGradient(
            0f, h * 0.25f, 0f, h * 0.72f,
            intArrayOf(Color.argb(190, 32, 22, 18), Color.argb(110, 56, 36, 26), Color.argb(0, 0, 0, 0)),
            floatArrayOf(0f, 0.52f, 1f),
            Shader.TileMode.CLAMP
        )
        c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), paint)
        paint.shader = null
        val fcx = w * 0.25f
        val eyeY = h * 0.525f
        val eyeOff = w * 0.064f
        for (side in floatArrayOf(-1f, 1f)) {
            val ex = fcx + side * eyeOff
            // Deep-set shadowed eye socket
            paint.shader = RadialGradient(
                ex, eyeY, 13f,
                intArrayOf(Color.argb(150, 34, 22, 18), Color.TRANSPARENT),
                floatArrayOf(0f, 1f),
                Shader.TileMode.CLAMP
            )
            c.drawCircle(ex, eyeY, 13f, paint)
            paint.shader = null
            // Narrow stern warrior eye
            paint.style = Paint.Style.FILL
            paint.color = Color.rgb(228, 222, 212)
            c.drawOval(ex - 7f, eyeY - 3.6f, ex + 7f, eyeY + 3.6f, paint)
            paint.color = Color.rgb(46, 56, 68)
            c.drawCircle(ex, eyeY, 3.2f, paint)
            paint.color = Color.rgb(16, 18, 22)
            c.drawCircle(ex, eyeY, 1.8f, paint)
            // Furrowed golden-brown brow
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 3.2f
            paint.color = Color.rgb(108, 72, 42)
            c.drawLine(ex - side * 8f, eyeY - 5.5f, ex + side * 8f, eyeY - 8.5f, paint)
        }
        return bmp
    }

    /** Multi-ribbon ink-black shadow sweep slash texture (u=0 tail fades out, u=1 sharp leading tip). */
    private fun createShadowArcBitmap(): Bitmap {
        val w = 256
        val h = 128
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.TRANSPARENT)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val rng = Random(309)

        // Soft smoky charcoal base wake spanning along the ribbon
        val basePath = Path().apply {
            moveTo(0f, h * 0.54f)
            cubicTo(w * 0.28f, h * 0.22f, w * 0.68f, h * 0.16f, w.toFloat(), h * 0.48f)
            cubicTo(w * 0.72f, h * 0.80f, w * 0.26f, h * 0.78f, 0f, h * 0.54f)
            close()
        }
        paint.style = Paint.Style.FILL
        paint.shader = LinearGradient(
            0f, 0f, w.toFloat(), 0f,
            intArrayOf(
                Color.argb(0, 14, 14, 18),
                Color.argb(95, 22, 22, 28),
                Color.argb(145, 16, 16, 20),
                Color.argb(185, 8, 8, 12),
                Color.argb(0, 8, 8, 12)
            ),
            floatArrayOf(0.0f, 0.22f, 0.62f, 0.88f, 1.0f),
            Shader.TileMode.CLAMP
        )
        c.drawPath(basePath, paint)
        paint.shader = null

        // Layered sharp obsidian ink brushstroke ribbons (matching concept sheet curves)
        val strokeDefs = arrayOf(
            floatArrayOf(0.50f, 0.14f, 13f, 235f),
            floatArrayOf(0.30f, -0.06f, 7f, 210f),
            floatArrayOf(0.70f, 0.08f, 6.5f, 195f),
            floatArrayOf(0.18f, 0.03f, 4f, 165f),
            floatArrayOf(0.84f, -0.05f, 3.8f, 155f)
        )
        paint.style = Paint.Style.STROKE
        paint.strokeCap = Paint.Cap.ROUND
        for (def in strokeDefs) {
            val yMid = h * def[0]
            val arch = h * def[1]
            val sw = def[2]
            val maxA = def[3].toInt()
            val segments = 22
            for (s in 0 until segments) {
                val t0 = s.toFloat() / segments
                val t1 = (s + 1).toFloat() / segments
                val env = kotlin.math.sin(t1 * Math.PI).toFloat().coerceIn(0f, 1f)
                val headBias = (t1 * 0.82f + 0.18f).coerceIn(0f, 1f)
                val alpha = (maxA * env * headBias).toInt().coerceIn(0, 255)
                if (alpha <= 4) continue
                val x0 = t0 * w
                val x1 = t1 * w
                val y0 = yMid - kotlin.math.sin(t0 * Math.PI).toFloat() * arch + kotlin.math.sin(t0 * 11f) * 2.2f
                val y1 = yMid - kotlin.math.sin(t1 * Math.PI).toFloat() * arch + kotlin.math.sin(t1 * 11f) * 2.2f
                paint.strokeWidth = (sw * (0.30f + env * 0.90f)).coerceAtLeast(1.2f)
                paint.color = Color.argb(alpha, 10, 10, 14)
                c.drawLine(x0, y0, x1, y1, paint)
            }
        }

        // Subtle crisp cold-slate highlight streak riding the leading edge of the main slash
        paint.shader = LinearGradient(
            w * 0.35f, 0f, w.toFloat(), 0f,
            intArrayOf(
                Color.argb(0, 180, 185, 198),
                Color.argb(90, 190, 196, 210),
                Color.argb(120, 224, 230, 240),
                Color.argb(0, 224, 230, 240)
            ),
            floatArrayOf(0.0f, 0.48f, 0.86f, 1.0f),
            Shader.TileMode.CLAMP
        )
        paint.strokeWidth = 2.6f
        val glint = Path().apply {
            moveTo(w * 0.36f, h * 0.50f)
            quadTo(w * 0.68f, h * 0.38f, w * 0.96f, h * 0.48f)
        }
        c.drawPath(glint, paint)
        paint.shader = null

        // Tiny scattered black soot flecks trailing off the wake
        paint.style = Paint.Style.FILL
        for (i in 0 until 26) {
            val fx = rng.nextFloat() * w * 0.86f
            val fy = h * (0.14f + rng.nextFloat() * 0.72f)
            val rad = 1.4f + rng.nextFloat() * 3.0f
            val a = (60 + rng.nextInt(155)) * (fx / w).coerceIn(0.2f, 1f)
            paint.color = Color.argb(a.toInt().coerceIn(0, 230), 10, 10, 14)
            c.drawCircle(fx, fy, rad, paint)
        }
        return bmp
    }

    /** Jagged ink-black shadow impact starburst with cold pale-silver center core (Step 4 Hell Sweep Contact). */
    private fun createShadowBurstBitmap(): Bitmap {
        val size = 256
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.TRANSPARENT)
        val cx = size * 0.5f
        val cy = size * 0.5f
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val rng = Random(404)

        // Outer soft smoky shadow halo
        paint.shader = RadialGradient(
            cx, cy, size * 0.46f,
            intArrayOf(
                Color.argb(215, 22, 22, 28),
                Color.argb(140, 18, 18, 22),
                Color.argb(0, 10, 10, 14)
            ),
            floatArrayOf(0.0f, 0.48f, 1.0f),
            Shader.TileMode.CLAMP
        )
        c.drawCircle(cx, cy, size * 0.46f, paint)
        paint.shader = null

        // Outer jagged obsidian ink spikes (24 irregular radiating darts)
        val outerPath = Path()
        val spikeCount = 24
        for (i in 0 until spikeCount * 2) {
            val ang = (i.toFloat() / (spikeCount * 2)) * 2.0 * Math.PI
            val isTip = i % 2 == 0
            val r = if (isTip) {
                val longSpike = i % 4 == 0
                size * (if (longSpike) 0.36f + rng.nextFloat() * 0.13f else 0.25f + rng.nextFloat() * 0.09f)
            } else {
                size * (0.12f + rng.nextFloat() * 0.07f)
            }
            val px = cx + (kotlin.math.cos(ang) * r).toFloat()
            val py = cy + (kotlin.math.sin(ang) * r).toFloat()
            if (i == 0) outerPath.moveTo(px, py) else outerPath.lineTo(px, py)
        }
        outerPath.close()
        paint.style = Paint.Style.FILL
        paint.color = Color.argb(242, 8, 8, 12)
        c.drawPath(outerPath, paint)

        // Mid-layer charcoal-slate jagged shock ring (echoes the concept burst framing)
        val midPath = Path()
        val midCount = 18
        for (i in 0 until midCount * 2) {
            val ang = (i.toFloat() / (midCount * 2)) * 2.0 * Math.PI + 0.11
            val isTip = i % 2 == 0
            val r = if (isTip) size * (0.20f + rng.nextFloat() * 0.11f) else size * (0.09f + rng.nextFloat() * 0.04f)
            val px = cx + (kotlin.math.cos(ang) * r).toFloat()
            val py = cy + (kotlin.math.sin(ang) * r).toFloat()
            if (i == 0) midPath.moveTo(px, py) else midPath.lineTo(px, py)
        }
        midPath.close()
        paint.color = Color.argb(225, 118, 122, 134)
        c.drawPath(midPath, paint)

        // Crisp cold pale-silver / white flash core
        val corePath = Path()
        val coreCount = 14
        for (i in 0 until coreCount * 2) {
            val ang = (i.toFloat() / (coreCount * 2)) * 2.0 * Math.PI + 0.24
            val isTip = i % 2 == 0
            val r = if (isTip) size * (0.12f + rng.nextFloat() * 0.07f) else size * (0.055f + rng.nextFloat() * 0.025f)
            val px = cx + (kotlin.math.cos(ang) * r).toFloat()
            val py = cy + (kotlin.math.sin(ang) * r).toFloat()
            if (i == 0) corePath.moveTo(px, py) else corePath.lineTo(px, py)
        }
        corePath.close()
        paint.color = Color.argb(250, 232, 236, 246)
        c.drawPath(corePath, paint)

        // Scattered flying obsidian shards & droplets beyond spike tips
        paint.color = Color.argb(230, 8, 8, 12)
        for (i in 0 until 22) {
            val ang = rng.nextFloat() * 2.0 * Math.PI
            val dist = size * (0.31f + rng.nextFloat() * 0.17f)
            val sx = cx + (kotlin.math.cos(ang) * dist).toFloat()
            val sy = cy + (kotlin.math.sin(ang) * dist).toFloat()
            val rad = 1.8f + rng.nextFloat() * 4.2f
            c.drawCircle(sx, sy, rad, paint)
        }
        return bmp
    }

    /** Organic dark charcoal shadow smoke wisp with curling ink tendrils (used across Steps 1–10). */
    private fun createShadowWispBitmap(): Bitmap {
        val size = 128
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.TRANSPARENT)
        val cx = size * 0.5f
        val cy = size * 0.5f
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val rng = Random(512)

        // Soft diffused outer dark vapor puff
        paint.shader = RadialGradient(
            cx, cy, size * 0.44f,
            intArrayOf(
                Color.argb(185, 16, 16, 22),
                Color.argb(105, 24, 24, 30),
                Color.argb(0, 16, 16, 20)
            ),
            floatArrayOf(0.0f, 0.46f, 1.0f),
            Shader.TileMode.CLAMP
        )
        c.drawCircle(cx, cy, size * 0.44f, paint)
        paint.shader = null

        // Irregular dark ink lobe puffs for smoky silhouette
        paint.style = Paint.Style.FILL
        for (i in 0 until 8) {
            val ang = (i.toFloat() / 8f) * 2.0 * Math.PI + rng.nextFloat() * 0.45
            val dist = size * (0.10f + rng.nextFloat() * 0.16f)
            val r = size * (0.12f + rng.nextFloat() * 0.10f)
            paint.color = Color.argb(95 + rng.nextInt(70), 12, 12, 16)
            c.drawCircle(
                cx + (kotlin.math.cos(ang) * dist).toFloat(),
                cy + (kotlin.math.sin(ang) * dist).toFloat(),
                r,
                paint
            )
        }

        // Tiny drifting soot specks
        paint.color = Color.argb(195, 8, 8, 12)
        for (i in 0 until 10) {
            val ang = rng.nextFloat() * 2.0 * Math.PI
            val dist = size * (0.24f + rng.nextFloat() * 0.22f)
            c.drawCircle(
                cx + (kotlin.math.cos(ang) * dist).toFloat(),
                cy + (kotlin.math.sin(ang) * dist).toFloat(),
                1.2f + rng.nextFloat() * 2.4f,
                paint
            )
        }
        return bmp
    }
    }
}
