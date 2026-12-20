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
    val cobbleTex: Int,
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
    val vikingFaceTex: Int
) {
    class BitmapBundle(
        val cobble: Bitmap,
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
        val vikingFace: Bitmap
    )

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
                cobbleTex = uploadBitmap(bundle.cobble, repeat = true, mipmap = true),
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
                vikingFaceTex = uploadBitmap(bundle.vikingFace, repeat = false, mipmap = true)
            )
        }

        fun buildBitmapBundle(): BitmapBundle {
            return BitmapBundle(
                cobble = createCobbleBitmap(),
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
                vikingFace = createVikingFaceBitmap()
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

    private fun createCobbleBitmap(): Bitmap {
        val size = 256
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.rgb(96, 94, 82)) // warm mossy mortar
        val rng = Random(42)
        val rows = 8
        val cols = 6
        val rh = size.toFloat() / rows
        val cw = size.toFloat() / cols
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        for (r in 0 until rows) {
            val offset = if (r % 2 == 0) 0f else cw * 0.5f
            for (col in -1..cols) {
                val x0 = col * cw + offset + 3f
                val y0 = r * rh + 3f
                val x1 = x0 + cw - 6f
                val y1 = y0 + rh - 6f
                val shade = 152 + rng.nextInt(-18, 22)
                val warm = rng.nextInt(4, 16)
                paint.color = Color.rgb(
                    (shade + warm).coerceIn(104, 218),
                    (shade + warm / 2).coerceIn(102, 212),
                    (shade - warm / 2).coerceIn(84, 188)
                )
                c.drawRoundRect(x0, y0, x1, y1, 6f, 6f, paint)
                paint.color = Color.argb(46, 250, 240, 220)
                c.drawRoundRect(x0 + 2f, y0 + 2f, x1 - 4f, y0 + 7f, 3f, 3f, paint)
                if (rng.nextFloat() < 0.34f) {
                    paint.color = Color.argb(78, 92, 126, 68)
                    c.drawCircle(x0 + rng.nextFloat() * 16f, y1 - 2f, 6f, paint)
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

        // Crisp front laced V-neck opening at u = 0.25 (+Z front of createTorso)
        val cx = size * 0.25f
        val vPath = Path().apply {
            moveTo(cx - 14f, 6f)
            lineTo(cx, 72f)
            lineTo(cx + 14f, 6f)
            close()
        }
        // Deep charcoal V-neck collar opening shadow at u = 0.25 (+Z front of createTorso)
        paint.style = Paint.Style.FILL
        paint.color = Color.rgb(66, 58, 52)
        c.drawPath(vPath, paint)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 4.5f
        paint.color = Color.rgb(38, 30, 24)
        c.drawPath(vPath, paint)
        // Brighter cream-tan lacing cords so they remain clear when tinted with colTunic
        paint.strokeWidth = 3.6f
        paint.color = Color.rgb(240, 198, 152)
        c.drawLine(cx - 11f, 22f, cx + 10f, 36f, paint)
        c.drawLine(cx + 11f, 22f, cx - 10f, 36f, paint)
        c.drawLine(cx - 9f, 38f, cx + 8f, 52f, paint)
        c.drawLine(cx + 9f, 38f, cx - 8f, 52f, paint)
        // Eyelets
        paint.style = Paint.Style.FILL
        paint.color = Color.rgb(48, 38, 30)
        for (ey in floatArrayOf(22f, 37f, 52f)) {
            c.drawCircle(cx - 10f, ey, 2.8f, paint)
            c.drawCircle(cx + 10f, ey, 2.8f, paint)
        }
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

        // Deeper soft hood/bang cast shadow across forehead down past brow line
        paint.shader = LinearGradient(
            0f, h * 0.18f, 0f, h * 0.78f,
            intArrayOf(Color.argb(165, 42, 26, 20), Color.argb(88, 76, 46, 34), Color.argb(0, 0, 0, 0), Color.argb(46, 134, 82, 60)),
            floatArrayOf(0f, 0.48f, 0.66f, 1f),
            Shader.TileMode.CLAMP
        )
        c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), paint)
        paint.shader = null

        val fcx = w * 0.25f // exact +Z front center (128px)
        val eyeY = h * 0.525f
        val eyeOffset = w * 0.068f // crisp anime spacing matching video frame 00:04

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

    /** Muted golden-honey painted anime hair texture with deep shaded roots & soft sheen. */
    private fun createHairStrandBitmap(): Bitmap {
        val size = 256
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        // Deeper muted golden-honey blonde so bangs blend naturally under the dark hood
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        paint.shader = LinearGradient(
            0f, 0f, 0f, size.toFloat(),
            intArrayOf(
                Color.rgb(122, 86, 42),
                Color.rgb(198, 154, 78),
                Color.rgb(232, 192, 108),
                Color.rgb(164, 122, 58)
            ),
            floatArrayOf(0f, 0.28f, 0.62f, 1f),
            Shader.TileMode.CLAMP
        )
        c.drawRect(0f, 0f, size.toFloat(), size.toFloat(), paint)
        paint.shader = null

        val rng = Random(83)
        // Individual vertical dark separator strands & bright golden highlights
        for (i in 0 until 72) {
            val x = rng.nextFloat() * size
            val dark = i % 2 == 0
            paint.color = if (dark) Color.argb(82, 88, 58, 26) else Color.argb(72, 248, 224, 156)
            paint.strokeWidth = 2f + rng.nextFloat() * 4.5f
            c.drawLine(x, 0f, x + rng.nextFloat() * 14f - 7f, size.toFloat(), paint)
        }
        // Soft horizontal anime hair halo shine band
        paint.shader = LinearGradient(
            0f, size * 0.30f, 0f, size * 0.58f,
            intArrayOf(Color.TRANSPARENT, Color.argb(84, 255, 238, 184), Color.TRANSPARENT),
            floatArrayOf(0f, 0.5f, 1f),
            Shader.TileMode.CLAMP
        )
        c.drawRect(0f, size * 0.30f, size.toFloat(), size * 0.58f, paint)
        return bmp
    }

    /** Crisp criss-cross cloth bandage wrapping texture for forearms & shins. */
    private fun createBandageWrapBitmap(): Bitmap {
        val size = 256
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.rgb(218, 206, 186))
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val rng = Random(17)
        // Horizontal wrap bands with shadowed overlap seams
        val bandH = 38f
        var y = 0f
        while (y < size + bandH) {
            val shade = 205 + rng.nextInt(-18, 16)
            paint.color = Color.rgb(shade + 8, shade, shade - 14)
            paint.style = Paint.Style.FILL
            c.drawRect(0f, y, size.toFloat(), y + bandH - 4f, paint)
            // Soft shadow line under each wrap edge
            paint.color = Color.rgb(88, 72, 56)
            c.drawRect(0f, y + bandH - 5f, size.toFloat(), y + bandH, paint)
            y += bandH
        }
        // Bold diagonal criss-cross dark leather lace strips like the concept art
        paint.style = Paint.Style.STROKE
        paint.strokeCap = Paint.Cap.ROUND
        val step = 64f
        var x = -size.toFloat()
        while (x < size * 2f) {
            paint.color = Color.argb(185, 62, 48, 36)
            paint.strokeWidth = 9f
            c.drawLine(x, 0f, x + size.toFloat(), size.toFloat(), paint)
            c.drawLine(x + size.toFloat(), 0f, x, size.toFloat(), paint)
            // Crisp dark edge line
            paint.color = Color.argb(140, 34, 26, 19)
            paint.strokeWidth = 2.5f
            c.drawLine(x + 5f, 0f, x + size.toFloat() + 5f, size.toFloat(), paint)
            c.drawLine(x + size.toFloat() - 5f, 0f, x - 5f, size.toFloat(), paint)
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
                Color.rgb(92, 128, 172),  // crisp daytime sky blue zenith
                Color.rgb(134, 166, 200), // upper sky slate-blue
                Color.rgb(184, 196, 204), // misty light horizon
                Color.rgb(226, 212, 188), // warm sunlit horizon glow
                Color.rgb(174, 166, 150)  // soft distant stone haze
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
    }
}
