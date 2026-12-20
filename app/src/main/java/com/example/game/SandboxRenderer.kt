package com.example.game

import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import java.util.concurrent.FutureTask
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.sin

/**
 * Full 3D OpenGL ES 2.0 renderer for the Shade Step twilight stealth sandbox.
 */
class SandboxRenderer(
    private val engine: GameEngine,
    private val onHudUpdate: (HudSnapshot) -> Unit
) : GLSurfaceView.Renderer {

    private lateinit var shaders: GlShaders
    private lateinit var textures: TextureGenerator
    private lateinit var boxMesh: GlMesh
    private lateinit var groundMesh: GlMesh
    private lateinit var quadMesh: GlMesh
    private lateinit var cylMesh: GlMesh
    private lateinit var sphereMesh: GlMesh
    private lateinit var lowSphereMesh: GlMesh
    private lateinit var skySphere: GlMesh
    private lateinit var coneMesh: GlMesh
    private lateinit var playerRenderer: PlayerMeshRenderer

    private data class CachedBlockRender(
        val block: WorldBlock,
        val texId: Int,
        val color: FloatArray,
        val uvX: Float,
        val uvY: Float
    )
    private lateinit var sortedBlocks: List<CachedBlockRender>
    private lateinit var climbGuideBlocks: List<WorldBlock>
    private lateinit var ladderBlocks: List<WorldBlock>

    private val projMat = FloatArray(16)
    private val viewMat = FloatArray(16)
    private val vpMat = FloatArray(16)
    private val modelMat = FloatArray(16)
    private val mvpMat = FloatArray(16)

    private var aspect = 16f / 9f
    private var lastTimeNs = System.nanoTime()
    private var hudAccum = 0f
    private var lastHudSnapshot: HudSnapshot? = null
    private var skyTexId = 0
    private var firstSkyFrameSwapped = false
    private var initStage = 0
    private var assetsReady = false
    private var prewarmTask: FutureTask<TextureGenerator.BitmapBundle>? =
        TextureGenerator.startPrewarmAsync()

    // Warm daylight ruined castle atmosphere palette matching concept art
    private val fogColor = floatArrayOf(0.68f, 0.72f, 0.74f)
    private val sunDir = Vec3(0.45f, 0.62f, 0.64f).normalized()
    private val fillDir = Vec3(-sunDir.x, 0.35f, -sunDir.z).normalized()
    private val sunColor = floatArrayOf(1.00f, 0.94f, 0.82f)
    private val ambientTop = floatArrayOf(0.68f, 0.74f, 0.82f)
    private val ambientBot = floatArrayOf(0.46f, 0.43f, 0.36f)

    private val whiteColor = floatArrayOf(1f, 1f, 1f, 1f)
    private val zeroEmissive = floatArrayOf(0f, 0f, 0f)
    private val climbGuideColor = floatArrayOf(0.88f, 0.81f, 0.56f, 1f)
    private val climbGuideEmissive = floatArrayOf(0.10f, 0.09f, 0.04f)
    private val woodLadderColor = floatArrayOf(0.64f, 0.47f, 0.30f, 1f)
    private val woodFenceColor = floatArrayOf(0.62f, 0.44f, 0.28f, 1f)
    private val woodScaffoldColor = floatArrayOf(0.66f, 0.48f, 0.30f, 1f)
    private val brazierIronColor = floatArrayOf(0.22f, 0.23f, 0.25f, 1f)
    private val ironPortcullisColor = floatArrayOf(0.24f, 0.25f, 0.27f, 1f)
    private val greyWallColor = floatArrayOf(0.90f, 0.86f, 0.78f, 1f)
    private val climbGreyColor = floatArrayOf(0.95f, 0.90f, 0.80f, 1f)
    private val darkGreyWallColor = floatArrayOf(0.58f, 0.57f, 0.54f, 1f)
    private val stoneCapColor = floatArrayOf(0.84f, 0.80f, 0.72f, 1f)
    private val hallFloorTint = floatArrayOf(0.82f, 0.78f, 0.70f, 1f)
    private val bushDarkColor = floatArrayOf(0.28f, 0.42f, 0.20f, 1f)
    private val bushMidColor = floatArrayOf(0.38f, 0.54f, 0.25f, 1f)
    private val bushLightColor = floatArrayOf(0.48f, 0.64f, 0.30f, 1f)
    private val bombBodyColor = floatArrayOf(0.18f, 0.19f, 0.22f, 1f)
    private val dustTieColor = floatArrayOf(0.36f, 0.24f, 0.14f, 1f)
    private val bombSparkEmissive = floatArrayOf(1.0f, 0.58f, 0.14f)

    // Packed xyz puff offsets (7 lobes x 3 floats) to avoid per-frame allocations
    private val puffDirs = floatArrayOf(
        0.55f, 0.25f, 0.15f,
        -0.52f, 0.18f, 0.30f,
        0.18f, 0.42f, -0.48f,
        -0.22f, -0.18f, -0.54f,
        0.42f, -0.12f, -0.42f,
        -0.38f, 0.45f, -0.22f,
        0.08f, -0.10f, 0.58f
    )

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        GLES20.glEnable(GLES20.GL_CULL_FACE)
        GLES20.glCullFace(GLES20.GL_BACK)
        GLES20.glClearColor(fogColor[0], fogColor[1], fogColor[2], 1f)

        firstSkyFrameSwapped = false
        initStage = 0
        assetsReady = false
        shaders = GlShaders()
        skyTexId = TextureGenerator.uploadSkyTextureOnly()
        skySphere = MeshFactory.createSphere(stacks = 12, slices = 20, insideOut = true)
        if (prewarmTask == null) {
            prewarmTask = TextureGenerator.startPrewarmAsync()
        }
        lastTimeNs = System.nanoTime()
    }

    private fun renderSkyOnlyFrame() {
        Matrix.perspectiveM(projMat, 0, engine.currentFov, aspect, 0.24f, 110f)
        val cp = engine.camPos
        val lk = engine.camLookAt
        Matrix.setLookAtM(viewMat, 0, cp.x, cp.y, cp.z, lk.x, lk.y, lk.z, 0f, 1f, 0f)
        Matrix.multiplyMM(vpMat, 0, projMat, 0, viewMat, 0)
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)
        drawSkyDome()
    }

    private fun initializeTexturesAndWorldMeshes() {
        val bundle = try {
            val task = prewarmTask
            prewarmTask = null
            task?.get() ?: TextureGenerator.buildBitmapBundle()
        } catch (_: Throwable) {
            TextureGenerator.buildBitmapBundle()
        }
        textures = TextureGenerator.fromBundle(skyTexId, bundle)
        boxMesh = MeshFactory.createUnitBox()
        groundMesh = MeshFactory.createGroundQuad(LevelData.ARENA_HALF_SIZE + 0.6f, uvRepeat = 5f)
        quadMesh = MeshFactory.createGroundQuad(0.5f, uvRepeat = 1f)
        cylMesh = MeshFactory.createCylinder(topRadius = 0.5f, bottomRadius = 0.5f, segments = 10)
        sphereMesh = MeshFactory.createSphere(stacks = 10, slices = 14, insideOut = false)
        lowSphereMesh = MeshFactory.createSphere(stacks = 5, slices = 8, insideOut = false)
        coneMesh = MeshFactory.createVisionCone(halfAngleDeg = 38f, segments = 18)

        sortedBlocks = LevelData.blocks
            .filter {
                it.id != "hall_east_gate_bars" &&
                    it.id != "fence_sw_rail_1" &&
                    it.id != "fence_sw_rail_2" &&
                    it.id != "fence_se_rail" &&
                    it.id != "fence_sw_return_rail" &&
                    it.id != "fence_sw_corner_post"
            } // portcullis & fence rails drawn with custom open geometry while keeping solid colliders
            .map { block ->
                val b = block.bounds
                val texId = when (block.material) {
                    BlockMaterial.WOOD_CRATE -> textures.woodCrateTex
                    BlockMaterial.WOOD_BRIDGE -> textures.woodBridgeTex
                    else -> textures.stoneWallTex
                }
                val color = when (block.material) {
                    BlockMaterial.STONE_WALL, BlockMaterial.LOW_COVER, BlockMaterial.PILLAR -> greyWallColor
                    BlockMaterial.CLIMB_STONE -> climbGreyColor
                    BlockMaterial.DARK_STONE -> darkGreyWallColor
                    BlockMaterial.ROOF_CAP -> stoneCapColor
                    BlockMaterial.WOOD_CRATE, BlockMaterial.WOOD_BRIDGE -> whiteColor
                }
                val uvX = when (block.material) {
                    BlockMaterial.WOOD_CRATE -> 1f
                    BlockMaterial.WOOD_BRIDGE -> maxOf(1f, b.sizeX * 0.5f)
                    else -> maxOf(1f, maxOf(b.sizeX, b.sizeZ) * 0.48f)
                }
                val uvY = when (block.material) {
                    BlockMaterial.WOOD_CRATE -> 1f
                    BlockMaterial.WOOD_BRIDGE -> maxOf(1f, b.sizeZ * 0.5f)
                    else -> maxOf(1f, b.sizeY * 0.52f)
                }
                CachedBlockRender(block, texId, color, uvX, uvY)
            }.sortedBy { it.texId }
        climbGuideBlocks = LevelData.blocks.filter {
            it.climbFaces.isNotEmpty() && it.material != BlockMaterial.LOW_COVER
        }
        ladderBlocks = LevelData.blocks.filter { it.hasLadder }
    }

    private fun initializePlayerRenderer() {
        playerRenderer = PlayerMeshRenderer(
            boxMesh = boxMesh,
            cylMesh = cylMesh,
            sphereMesh = sphereMesh,
            clothTex = textures.tunicClothTex,
            tunicChestTex = textures.tunicChestTex,
            faceTex = textures.faceTex,
            hairTex = textures.hairTex,
            bandageTex = textures.bandageWrapTex,
            leatherTex = textures.leatherTex,
            chainmailTex = textures.chainmailTex,
            vikingShieldTex = textures.vikingShieldTex,
            vikingBrigandineTex = textures.vikingBrigandineTex,
            vikingFaceTex = textures.vikingFaceTex
        )
        engine.playerTriangleCount = playerRenderer.playerTriangleCount
        engine.dummyTriangleCount = playerRenderer.dummyTriangleCount
        assetsReady = true
        lastTimeNs = System.nanoTime()
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        GLES20.glViewport(0, 0, width, height)
        aspect = if (height > 0) width.toFloat() / height.toFloat() else 16f / 9f
    }

    override fun onDrawFrame(gl: GL10?) {
        val nowNs = System.nanoTime()
        val dt = ((nowNs - lastTimeNs) * 1e-9f).coerceIn(0.001f, 0.05f)
        lastTimeNs = nowNs

        if (!assetsReady) {
            if (!firstSkyFrameSwapped) {
                firstSkyFrameSwapped = true
                engine.update(0.016f)
                renderSkyOnlyFrame()
                return
            }
            when (initStage) {
                0 -> {
                    if (prewarmTask?.isDone == false) {
                        renderSkyOnlyFrame()
                        return
                    }
                    initializeTexturesAndWorldMeshes()
                    initStage = 1
                    renderSkyOnlyFrame()
                    return
                }
                1 -> {
                    initializePlayerRenderer()
                    initStage = 2
                }
            }
        }

        // Advance simulation
        engine.update(dt)

        hudAccum += dt
        if (hudAccum >= 0.05f) {
            hudAccum = 0f
            val snap = engine.getHudSnapshot()
            if (snap != lastHudSnapshot) {
                lastHudSnapshot = snap
                onHudUpdate(snap)
            }
        }

        // Camera matrices (0.24m near plane maximizes depth-buffer precision to stop flickering)
        Matrix.perspectiveM(projMat, 0, engine.currentFov, aspect, 0.24f, 110f)
        val cp = engine.camPos
        val lk = engine.camLookAt
        Matrix.setLookAtM(viewMat, 0, cp.x, cp.y, cp.z, lk.x, lk.y, lk.z, 0f, 1f, 0f)
        Matrix.multiplyMM(vpMat, 0, projMat, 0, viewMat, 0)

        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)

        // 1. Sky dome (unlit, depth write off)
        drawSkyDome()

        // 2. Setup lit shader uniforms once per frame
        shaders.useLit()
        GLES20.glUniform3f(shaders.litSunDirLoc, sunDir.x, sunDir.y, sunDir.z)
        GLES20.glUniform3f(shaders.litFillDirLoc, fillDir.x, fillDir.y, fillDir.z)
        GLES20.glUniform3fv(shaders.litSunColorLoc, 1, sunColor, 0)
        GLES20.glUniform3fv(shaders.litFogColorLoc, 1, fogColor, 0)
        GLES20.glUniform1f(shaders.litFogDensityLoc, 0.017f)
        GLES20.glUniform3f(shaders.litCamPosLoc, cp.x, cp.y, cp.z)
        GLES20.glUniform3fv(shaders.litAmbientTopLoc, 1, ambientTop, 0)
        GLES20.glUniform3fv(shaders.litAmbientBotLoc, 1, ambientBot, 0)
        GLES20.glUniform1f(shaders.litSpecularLoc, 0.04f)

        // 3. Cobblestone courtyard ground
        drawGround()

        // 4. Sandbox structures, climbable blocks, ladders & static handhold highlights
        drawLevelBlocks()

        // 5. Brazier pedestals
        drawBrazierPedestals()

        // 6. Player hooded rogue model
        playerRenderer.drawPlayer(shaders, vpMat, engine)

        // 7. Optional patrol sentinel guards
        if (engine.settings.guardsEnabled) {
            for (g in engine.guards) {
                playerRenderer.drawGuard(shaders, vpMat, g)
            }
        }

        // 7.2 Flying dust bag projectiles (lit static shading)
        drawDustProjectiles()

        // 7.5 Transparent yellow silhouette preview of the player at the locked cover-to-cover edge
        if (!engine.isAimingDustBag) {
            engine.coverDashTarget?.let { target ->
                playerRenderer.drawCoverGhost(shaders, vpMat, target, engine.crouching)
            }
        }

        // 8. Transparent & unlit layer: vision cones, shadows, footstep ripples, aim arcs, dust screens, flames
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)
        shaders.setCullFace(false)
        GLES20.glDepthMask(false)

        GLES20.glEnable(GLES20.GL_POLYGON_OFFSET_FILL)
        GLES20.glPolygonOffset(-2f, -4f)
        drawContactShadows()
        drawFootstepRipples()
        drawCoverDashIndicator()
        drawDustAimArc()
        if (engine.settings.guardsEnabled) drawGuardVisionCones()
        GLES20.glDisable(GLES20.GL_POLYGON_OFFSET_FILL)
        drawBrazierFlames()
        drawDustClouds()

        GLES20.glDepthMask(true)
        shaders.setCullFace(true)
        GLES20.glDisable(GLES20.GL_BLEND)
    }

    private fun drawSkyDome() {
        GLES20.glDepthMask(false)
        shaders.useUnlit()
        modelMat[0] = 65f; modelMat[1] = 0f; modelMat[2] = 0f; modelMat[3] = 0f
        modelMat[4] = 0f; modelMat[5] = 65f; modelMat[6] = 0f; modelMat[7] = 0f
        modelMat[8] = 0f; modelMat[9] = 0f; modelMat[10] = 65f; modelMat[11] = 0f
        modelMat[12] = engine.camPos.x; modelMat[13] = engine.camPos.y; modelMat[14] = engine.camPos.z; modelMat[15] = 1f
        Matrix.multiplyMM(mvpMat, 0, vpMat, 0, modelMat, 0)
        GLES20.glUniformMatrix4fv(shaders.unlitMvpLoc, 1, false, mvpMat, 0)
        GLES20.glUniform4fv(shaders.unlitColorLoc, 1, whiteColor, 0)
        GLES20.glUniform1f(shaders.unlitUseTexLoc, 1f)
        shaders.bindTexture0(skyTexId)
        skySphere.drawUnlit(shaders)
        GLES20.glDepthMask(true)
    }

    private fun drawGround() {
        Matrix.setIdentityM(modelMat, 0)
        GLES20.glUniformMatrix4fv(shaders.litMvpLoc, 1, false, vpMat, 0)
        GLES20.glUniformMatrix4fv(shaders.litModelLoc, 1, false, modelMat, 0)
        GLES20.glUniform4fv(shaders.litColorLoc, 1, whiteColor, 0)
        GLES20.glUniform1f(shaders.litUseTexLoc, 1f)
        GLES20.glUniform2f(shaders.litUvScaleLoc, 1f, 1f)
        GLES20.glUniform3fv(shaders.litEmissiveLoc, 1, zeroEmissive, 0)
        shaders.bindTexture0(textures.cobbleTex)
        groundMesh.drawLit(shaders)
    }

    private fun drawLevelBlocks() {
        // Textured static blocks sorted by texture ID to eliminate redundant glBindTexture switches
        for (i in sortedBlocks.indices) {
            val entry = sortedBlocks[i]
            val b = entry.block.bounds
            drawLitBox(b.centerX, b.centerY, b.centerZ, b.sizeX, b.sizeY, b.sizeZ, entry.texId, entry.color, entry.uvX, entry.uvY)
        }

        // Raised flagstone inner floor inside the ruined hall enclosure
        drawLitBox(6.0f, 0.015f, -1.72f, 4.9f, 0.03f, 7.6f, textures.stoneWallTex, hallFloorTint, 2.5f, 3.8f)

        // Weathered timber top wall trim beams on right hall enclosure (concept art top-right!)
        drawLitBox(5.95f, 3.56f, -5.60f, 5.85f, 0.14f, 0.24f, textures.woodBridgeTex, woodScaffoldColor, 2.5f, 1f)
        drawLitBox(8.40f, 3.56f, -4.20f, 0.24f, 0.14f, 2.85f, textures.woodBridgeTex, woodScaffoldColor, 1f, 2f)

        // Watchtower wooden ladder (fixed ID from legacy "tower_base" -> "watch_tower"!)
        for (i in ladderBlocks.indices) {
            val block = ladderBlocks[i]
            val b = block.bounds
            if (block.id == "watch_tower") {
                drawLadder(b.centerX + 0.90f, b.minY, b.maxY, b.maxZ + 0.08f, alongZ = false)
            }
        }

        // Concept-art architectural details: fences, merlons, handholds, X-braces, archways, portcullis, bushes
        drawEntranceFences()
        drawWatchtowerDetails()
        drawScaffoldingFrame()
        drawDoorwayAndPortcullis()
        drawLeaningPlanks()
        drawCornerBushes()

        // Static pale-brass climb ledge guides
        if (engine.settings.highlightClimbLedges) {
            for (i in climbGuideBlocks.indices) {
                val block = climbGuideBlocks[i]
                val b = block.bounds
                for (face in block.climbFaces) {
                    when (face) {
                        ClimbFace.SOUTH -> drawLitBox(b.centerX, b.maxY - 0.05f, b.maxZ + 0.025f, b.sizeX * 0.86f, 0.06f, 0.04f, 0, climbGuideColor, 1f, 1f, climbGuideEmissive)
                        ClimbFace.NORTH -> drawLitBox(b.centerX, b.maxY - 0.05f, b.minZ - 0.025f, b.sizeX * 0.86f, 0.06f, 0.04f, 0, climbGuideColor, 1f, 1f, climbGuideEmissive)
                        ClimbFace.EAST -> drawLitBox(b.maxX + 0.025f, b.maxY - 0.05f, b.centerZ, 0.04f, 0.06f, b.sizeZ * 0.86f, 0, climbGuideColor, 1f, 1f, climbGuideEmissive)
                        ClimbFace.WEST -> drawLitBox(b.minX - 0.025f, b.maxY - 0.05f, b.centerZ, 0.04f, 0.06f, b.sizeZ * 0.86f, 0, climbGuideColor, 1f, 1f, climbGuideEmissive)
                    }
                }
            }
        }
    }

    private fun drawEntranceFences() {
        // Left entrance post-and-rail fence (between (-8.3, 6.2) and (-8.0, 4.4))
        drawLitBoxRotated(-8.15f, 0.42f, 5.30f, 0.08f, 0.10f, 1.92f, 0f, -9.5f, 0f, textures.woodBridgeTex, woodFenceColor)
        drawLitBoxRotated(-8.15f, 0.82f, 5.30f, 0.08f, 0.10f, 1.92f, 0f, -9.5f, 0f, textures.woodBridgeTex, woodFenceColor)
        // Right entrance post-and-rail fence (between (-4.4, 7.6) and (-2.5, 7.6))
        drawLitBox(-3.45f, 0.42f, 7.60f, 1.95f, 0.10f, 0.08f, textures.woodBridgeTex, woodFenceColor)
        drawLitBox(-3.45f, 0.82f, 7.60f, 1.95f, 0.10f, 0.08f, textures.woodBridgeTex, woodFenceColor)
        // Extra corner return rails matching concept art foreground fence silhouette (colliders live in LevelData)
        drawLitBox(-8.95f, 0.42f, 6.20f, 1.25f, 0.10f, 0.08f, textures.woodBridgeTex, woodFenceColor)
        drawLitBox(-8.95f, 0.82f, 6.20f, 1.25f, 0.10f, 0.08f, textures.woodBridgeTex, woodFenceColor)
        drawLitBox(-9.50f, 0.525f, 6.20f, 0.24f, 1.05f, 0.24f, textures.woodBridgeTex, woodFenceColor)
    }

    private fun drawWatchtowerDetails() {
        // Crenellations / Merlons crowning watchtower (-3.6, 4.3, -3.2, size 3.4 x 3.4)
        val topY = 4.55f
        for (ox in floatArrayOf(-1.35f, -0.45f, 0.45f, 1.35f)) {
            // North & South edges
            drawLitBox(-3.6f + ox, topY, -4.65f, 0.52f, 0.54f, 0.48f, textures.stoneWallTex, stoneCapColor, 0.6f, 0.6f)
            if (ox < 0.8f) {
                drawLitBox(-3.6f + ox, topY, -1.75f, 0.52f, 0.54f, 0.48f, textures.stoneWallTex, stoneCapColor, 0.6f, 0.6f)
            }
        }
        for (oz in floatArrayOf(-0.45f, 0.45f)) {
            // West edge merlons
            drawLitBox(-5.05f, topY, -3.2f + oz, 0.48f, 0.54f, 0.52f, textures.stoneWallTex, stoneCapColor, 0.6f, 0.6f)
        }
        // Wooden deck planks crowning top of watchtower
        drawLitBox(-3.55f, 4.34f, -3.2f, 2.75f, 0.10f, 2.75f, textures.woodBridgeTex, woodScaffoldColor, 2.0f, 2.0f)

        // Protruding climbable stone handholds on SOUTH face (z = -1.50) & WEST side edge
        val handholdCoords = arrayOf(
            floatArrayOf(-4.55f, 1.05f, 0.34f, 0.18f),
            floatArrayOf(-4.05f, 1.55f, 0.28f, 0.18f),
            floatArrayOf(-4.62f, 2.15f, 0.32f, 0.20f),
            floatArrayOf(-3.92f, 2.65f, 0.30f, 0.18f),
            floatArrayOf(-4.48f, 3.25f, 0.34f, 0.20f),
            floatArrayOf(-3.58f, 1.85f, 0.32f, 0.18f),
            floatArrayOf(-3.50f, 3.05f, 0.28f, 0.18f),
            floatArrayOf(-3.45f, 3.72f, 0.30f, 0.18f)
        )
        for (h in handholdCoords) {
            drawLitBox(h[0], h[1], -1.44f, h[2], h[3], 0.18f, textures.stoneWallTex, climbGreyColor, 0.5f, 0.5f)
        }
    }

    private fun drawScaffoldingFrame() {
        // Horizontal timber ledgers connecting watchtower wall (-1.9) to outer posts (-0.42)
        for (y in floatArrayOf(1.10f, 2.15f, 3.05f)) {
            drawLitBox(-0.42f, y, -3.0f, 0.16f, 0.14f, 2.55f, textures.woodBridgeTex, woodScaffoldColor)
            drawLitBox(-1.16f, y, -4.22f, 1.56f, 0.14f, 0.14f, textures.woodBridgeTex, woodScaffoldColor)
            drawLitBox(-1.16f, y, -1.78f, 1.56f, 0.14f, 0.14f, textures.woodBridgeTex, woodScaffoldColor)
        }
        // Signature X-bracing diagonal timbers across outer east scaffolding face (x = -0.34)
        drawLitBoxRotated(-0.34f, 1.62f, -3.0f, 0.10f, 0.10f, 3.12f, 39f, 0f, 0f, textures.woodBridgeTex, woodScaffoldColor)
        drawLitBoxRotated(-0.34f, 1.62f, -3.0f, 0.10f, 0.10f, 3.12f, -39f, 0f, 0f, textures.woodBridgeTex, woodScaffoldColor)
        // Upper wooden handrail posts & rail atop scaffold deck
        drawLitBox(-0.42f, 3.60f, -4.22f, 0.14f, 0.96f, 0.14f, textures.woodBridgeTex, woodScaffoldColor)
        drawLitBox(-0.42f, 3.60f, -1.78f, 0.14f, 0.96f, 0.14f, textures.woodBridgeTex, woodScaffoldColor)
        drawLitBox(-0.42f, 4.02f, -3.0f, 0.12f, 0.10f, 2.56f, textures.woodBridgeTex, woodScaffoldColor)
    }

    private fun drawDoorwayAndPortcullis() {
        // Semicircular stone voussoir arch stones framing OPEN west hall doorway (x = 3.6, z = -2.0)
        for (i in 0..8) {
            val ang = (i.toFloat() / 8f) * Math.PI.toFloat()
            val az = -2.0f + kotlin.math.cos(ang) * 0.90f
            val ay = 1.62f + kotlin.math.sin(ang) * 0.80f
            val tiltX = (ang * 57.2958f) - 90f
            drawLitBoxRotated(3.15f, ay, az, 0.24f, 0.24f, 0.26f, tiltX, 0f, 0f, textures.stoneWallTex, stoneCapColor)
        }
        // Decorative stone jamb columns framing west doorway
        drawLitBox(3.16f, 0.82f, -2.90f, 0.24f, 1.64f, 0.24f, textures.stoneWallTex, stoneCapColor)
        drawLitBox(3.16f, 0.82f, -1.10f, 0.24f, 1.64f, 0.24f, textures.stoneWallTex, stoneCapColor)

        // East arched iron portcullis gate (x = 8.4, Z in [-2.8, -0.4], Y in [0, 2.45])
        var gz = -2.62f
        while (gz <= -0.58f) {
            drawLitBox(8.40f, 1.22f, gz, 0.08f, 2.44f, 0.08f, 0, ironPortcullisColor)
            gz += 0.34f
        }
        for (gy in floatArrayOf(0.65f, 1.35f, 2.05f)) {
            drawLitBox(8.40f, gy, -1.60f, 0.11f, 0.08f, 2.38f, 0, ironPortcullisColor)
        }
        // Arched stone voussoir ring crowning the east portcullis gate
        for (i in 0..10) {
            val ang = (i.toFloat() / 10f) * Math.PI.toFloat()
            val az = -1.60f + kotlin.math.cos(ang) * 1.18f
            val ay = 1.65f + kotlin.math.sin(ang) * 0.90f
            val tiltX = (ang * 57.2958f) - 90f
            drawLitBoxRotated(7.92f, ay, az, 0.28f, 0.28f, 0.28f, tiltX, 0f, 0f, textures.stoneWallTex, stoneCapColor)
        }
    }

    private fun drawLeaningPlanks() {
        // Two weathered wooden planks leaning against the inside of the left stepped ruined wall
        drawLitBoxRotated(-6.12f, 0.68f, 1.45f, 0.07f, 1.42f, 0.24f, 0f, 0f, 22f, textures.woodBridgeTex, woodFenceColor)
        drawLitBoxRotated(-6.18f, 0.62f, 1.12f, 0.07f, 1.28f, 0.22f, 6f, 0f, 20f, textures.woodBridgeTex, woodScaffoldColor)
    }

    private fun drawCornerBushes() {
        // Clustered mossy olive-green bushes tucked in ruined wall corners (matching concept art!)
        val bushClusters = arrayOf(
            floatArrayOf(-5.85f, 0.25f, -0.75f, 0.56f),
            floatArrayOf(-0.20f, 0.22f, -1.15f, 0.48f),
            floatArrayOf(2.85f, 0.28f, 2.50f, 0.62f),
            floatArrayOf(7.85f, 0.26f, 2.85f, 0.52f),
            floatArrayOf(-3.10f, 0.22f, 5.25f, 0.42f),
            floatArrayOf(-7.55f, 0.24f, 3.85f, 0.46f)
        )
        for (bc in bushClusters) {
            val x = bc[0]; val y = bc[1]; val z = bc[2]; val s = bc[3]
            drawLitSphere(x, y, z, s * 1.15f, s * 0.72f, s * 1.05f, bushDarkColor)
            drawLitSphere(x - s * 0.40f, y + s * 0.14f, z + s * 0.18f, s * 0.72f, s * 0.62f, s * 0.68f, bushMidColor)
            drawLitSphere(x + s * 0.36f, y + s * 0.18f, z - s * 0.15f, s * 0.65f, s * 0.56f, s * 0.62f, bushLightColor)
        }
    }

    private fun drawLitSphere(cx: Float, cy: Float, cz: Float, sx: Float, sy: Float, sz: Float, color: FloatArray) {
        modelMat[0] = sx; modelMat[1] = 0f; modelMat[2] = 0f; modelMat[3] = 0f
        modelMat[4] = 0f; modelMat[5] = sy; modelMat[6] = 0f; modelMat[7] = 0f
        modelMat[8] = 0f; modelMat[9] = 0f; modelMat[10] = sz; modelMat[11] = 0f
        modelMat[12] = cx; modelMat[13] = cy; modelMat[14] = cz; modelMat[15] = 1f
        Matrix.multiplyMM(mvpMat, 0, vpMat, 0, modelMat, 0)
        GLES20.glUniformMatrix4fv(shaders.litMvpLoc, 1, false, mvpMat, 0)
        GLES20.glUniformMatrix4fv(shaders.litModelLoc, 1, false, modelMat, 0)
        GLES20.glUniform4fv(shaders.litColorLoc, 1, color, 0)
        GLES20.glUniform1f(shaders.litUseTexLoc, 0f)
        GLES20.glUniform2f(shaders.litUvScaleLoc, 1f, 1f)
        GLES20.glUniform3fv(shaders.litEmissiveLoc, 1, zeroEmissive, 0)
        lowSphereMesh.drawLit(shaders)
    }

    private fun drawLitBoxRotated(
        cx: Float, cy: Float, cz: Float,
        sx: Float, sy: Float, sz: Float,
        rx: Float, ry: Float, rz: Float,
        texId: Int,
        color: FloatArray
    ) {
        Matrix.setIdentityM(modelMat, 0)
        Matrix.translateM(modelMat, 0, cx, cy, cz)
        if (ry != 0f) Matrix.rotateM(modelMat, 0, ry, 0f, 1f, 0f)
        if (rx != 0f) Matrix.rotateM(modelMat, 0, rx, 1f, 0f, 0f)
        if (rz != 0f) Matrix.rotateM(modelMat, 0, rz, 0f, 0f, 1f)
        Matrix.scaleM(modelMat, 0, sx, sy, sz)
        Matrix.multiplyMM(mvpMat, 0, vpMat, 0, modelMat, 0)
        GLES20.glUniformMatrix4fv(shaders.litMvpLoc, 1, false, mvpMat, 0)
        GLES20.glUniformMatrix4fv(shaders.litModelLoc, 1, false, modelMat, 0)
        GLES20.glUniform4fv(shaders.litColorLoc, 1, color, 0)
        GLES20.glUniform1f(shaders.litUseTexLoc, if (texId != 0) 1f else 0f)
        GLES20.glUniform2f(shaders.litUvScaleLoc, 1f, 1f)
        GLES20.glUniform3fv(shaders.litEmissiveLoc, 1, zeroEmissive, 0)
        if (texId != 0) shaders.bindTexture0(texId)
        boxMesh.drawLit(shaders)
    }

    private fun drawLadder(xOrZ: Float, minY: Float, maxY: Float, fixedCoord: Float, alongZ: Boolean) {
        val h = maxY - minY
        val cy = (minY + maxY) * 0.5f
        val halfW = 0.36f
        if (!alongZ) {
            drawLitBox(xOrZ - halfW, cy, fixedCoord, 0.08f, h, 0.08f, 0, woodLadderColor)
            drawLitBox(xOrZ + halfW, cy, fixedCoord, 0.08f, h, 0.08f, 0, woodLadderColor)
            var y = minY + 0.32f
            while (y < maxY - 0.1f) {
                drawLitBox(xOrZ, y, fixedCoord + 0.02f, halfW * 2f, 0.06f, 0.05f, 0, woodLadderColor)
                y += 0.38f
            }
        } else {
            drawLitBox(xOrZ, cy, fixedCoord - halfW, 0.08f, h, 0.08f, 0, woodLadderColor)
            drawLitBox(xOrZ, cy, fixedCoord + halfW, 0.08f, h, 0.08f, 0, woodLadderColor)
            var y = minY + 0.32f
            while (y < maxY - 0.1f) {
                drawLitBox(xOrZ - 0.02f, y, fixedCoord, 0.05f, 0.06f, halfW * 2f, 0, woodLadderColor)
                y += 0.38f
            }
        }
    }

    private fun drawBrazierPedestals() {
        for (br in LevelData.braziers) {
            drawLitBox(br.x, br.y - 0.52f, br.z, 0.36f, 1.04f, 0.36f, 0, darkGreyWallColor)
            drawLitBox(br.x, br.y + 0.05f, br.z, 0.54f, 0.16f, 0.54f, 0, brazierIronColor)
        }
    }

    private fun drawLitBox(
        cx: Float, cy: Float, cz: Float,
        sx: Float, sy: Float, sz: Float,
        texId: Int,
        color: FloatArray,
        uvX: Float = 1f,
        uvY: Float = 1f,
        emissive: FloatArray = zeroEmissive
    ) {
        modelMat[0] = sx; modelMat[1] = 0f; modelMat[2] = 0f; modelMat[3] = 0f
        modelMat[4] = 0f; modelMat[5] = sy; modelMat[6] = 0f; modelMat[7] = 0f
        modelMat[8] = 0f; modelMat[9] = 0f; modelMat[10] = sz; modelMat[11] = 0f
        modelMat[12] = cx; modelMat[13] = cy; modelMat[14] = cz; modelMat[15] = 1f
        Matrix.multiplyMM(mvpMat, 0, vpMat, 0, modelMat, 0)
        GLES20.glUniformMatrix4fv(shaders.litMvpLoc, 1, false, mvpMat, 0)
        GLES20.glUniformMatrix4fv(shaders.litModelLoc, 1, false, modelMat, 0)
        GLES20.glUniform4fv(shaders.litColorLoc, 1, color, 0)
        GLES20.glUniform1f(shaders.litUseTexLoc, if (texId != 0) 1f else 0f)
        GLES20.glUniform2f(shaders.litUvScaleLoc, uvX, uvY)
        GLES20.glUniform3fv(shaders.litEmissiveLoc, 1, emissive, 0)
        if (texId != 0) shaders.bindTexture0(texId)
        boxMesh.drawLit(shaders)
    }

    private fun drawContactShadows() {
        shaders.useUnlit()
        shaders.bindTexture0(textures.shadowTex)
        GLES20.glUniform1f(shaders.unlitUseTexLoc, 1f)
        GLES20.glUniform4f(shaders.unlitColorLoc, 1f, 1f, 1f, 0.72f)

        // Player shadow projected directly beneath feet
        val sc = if (engine.crouching) 1.28f else 1.05f
        modelMat[0] = sc; modelMat[1] = 0f; modelMat[2] = 0f; modelMat[3] = 0f
        modelMat[4] = 0f; modelMat[5] = 1f; modelMat[6] = 0f; modelMat[7] = 0f
        modelMat[8] = 0f; modelMat[9] = 0f; modelMat[10] = sc; modelMat[11] = 0f
        modelMat[12] = engine.playerPos.x; modelMat[13] = engine.playerPos.y + 0.026f; modelMat[14] = engine.playerPos.z; modelMat[15] = 1f
        Matrix.multiplyMM(mvpMat, 0, vpMat, 0, modelMat, 0)
        GLES20.glUniformMatrix4fv(shaders.unlitMvpLoc, 1, false, mvpMat, 0)
        quadMesh.drawUnlit(shaders)

        if (engine.settings.guardsEnabled) {
            for (g in engine.guards) {
                modelMat[0] = 1.15f; modelMat[1] = 0f; modelMat[2] = 0f; modelMat[3] = 0f
                modelMat[4] = 0f; modelMat[5] = 1f; modelMat[6] = 0f; modelMat[7] = 0f
                modelMat[8] = 0f; modelMat[9] = 0f; modelMat[10] = 1.15f; modelMat[11] = 0f
                modelMat[12] = g.pos.x; modelMat[13] = g.pos.y + 0.026f; modelMat[14] = g.pos.z; modelMat[15] = 1f
                Matrix.multiplyMM(mvpMat, 0, vpMat, 0, modelMat, 0)
                GLES20.glUniformMatrix4fv(shaders.unlitMvpLoc, 1, false, mvpMat, 0)
                quadMesh.drawUnlit(shaders)
            }
        }
    }

    private fun drawFootstepRipples() {
        val ripples = engine.ripples
        if (ripples.isEmpty()) return
        shaders.useUnlit()
        shaders.bindTexture0(textures.ringTex)
        GLES20.glUniform1f(shaders.unlitUseTexLoc, 1f)

        for (i in ripples.indices) {
            val r = ripples[i]
            val t = (r.age / r.maxAge).coerceIn(0f, 1f)
            val rad = 0.25f + r.maxRadius * t
            val alpha = (1f - t) * (if (r.loud) 0.55f else 0.28f)
            if (r.loud) {
                GLES20.glUniform4f(shaders.unlitColorLoc, 0.92f, 0.72f, 0.36f, alpha)
            } else {
                GLES20.glUniform4f(shaders.unlitColorLoc, 0.85f, 0.88f, 0.82f, alpha)
            }
            modelMat[0] = rad; modelMat[1] = 0f; modelMat[2] = 0f; modelMat[3] = 0f
            modelMat[4] = 0f; modelMat[5] = 1f; modelMat[6] = 0f; modelMat[7] = 0f
            modelMat[8] = 0f; modelMat[9] = 0f; modelMat[10] = rad; modelMat[11] = 0f
            modelMat[12] = r.x; modelMat[13] = r.y; modelMat[14] = r.z; modelMat[15] = 1f
            Matrix.multiplyMM(mvpMat, 0, vpMat, 0, modelMat, 0)
            GLES20.glUniformMatrix4fv(shaders.unlitMvpLoc, 1, false, mvpMat, 0)
            quadMesh.drawUnlit(shaders)
        }
    }

    private fun drawGuardVisionCones() {
        shaders.useUnlit()
        GLES20.glUniform1f(shaders.unlitUseTexLoc, 0f)
        for (g in engine.guards) {
            val alpha = 0.14f + g.alertLevel * 0.18f
            when {
                g.alertLevel >= 0.8f -> GLES20.glUniform4f(shaders.unlitColorLoc, 0.92f, 0.28f, 0.22f, alpha)
                g.alertLevel >= 0.18f -> GLES20.glUniform4f(shaders.unlitColorLoc, 0.94f, 0.68f, 0.22f, alpha)
                else -> GLES20.glUniform4f(shaders.unlitColorLoc, 0.96f, 0.88f, 0.58f, alpha)
            }
            Matrix.setIdentityM(modelMat, 0)
            Matrix.translateM(modelMat, 0, g.pos.x, g.pos.y + 0.045f, g.pos.z)
            Matrix.rotateM(modelMat, 0, g.yawDeg, 0f, 1f, 0f)
            val range = g.def.viewDistance * 0.95f
            Matrix.scaleM(modelMat, 0, range, 1f, range)
            Matrix.multiplyMM(mvpMat, 0, vpMat, 0, modelMat, 0)
            GLES20.glUniformMatrix4fv(shaders.unlitMvpLoc, 1, false, mvpMat, 0)
            coneMesh.drawUnlit(shaders)
        }
    }

    private fun drawBrazierFlames() {
        shaders.useUnlit()
        GLES20.glUniform1f(shaders.unlitUseTexLoc, 0f)
        for (br in LevelData.braziers) {
            // Steady outer amber glow
            GLES20.glUniform4f(shaders.unlitColorLoc, 1.0f, 0.56f, 0.16f, 0.36f)
            modelMat[0] = 0.44f; modelMat[1] = 0f; modelMat[2] = 0f; modelMat[3] = 0f
            modelMat[4] = 0f; modelMat[5] = 0.58f; modelMat[6] = 0f; modelMat[7] = 0f
            modelMat[8] = 0f; modelMat[9] = 0f; modelMat[10] = 0.44f; modelMat[11] = 0f
            modelMat[12] = br.x; modelMat[13] = br.y + 0.34f; modelMat[14] = br.z; modelMat[15] = 1f
            Matrix.multiplyMM(mvpMat, 0, vpMat, 0, modelMat, 0)
            GLES20.glUniformMatrix4fv(shaders.unlitMvpLoc, 1, false, mvpMat, 0)
            lowSphereMesh.drawUnlit(shaders)
            // Steady flame core
            GLES20.glUniform4f(shaders.unlitColorLoc, 1.0f, 0.88f, 0.46f, 0.86f)
            modelMat[0] = 0.22f; modelMat[5] = 0.42f; modelMat[10] = 0.22f
            modelMat[13] = br.y + 0.28f
            Matrix.multiplyMM(mvpMat, 0, vpMat, 0, modelMat, 0)
            GLES20.glUniformMatrix4fv(shaders.unlitMvpLoc, 1, false, mvpMat, 0)
            lowSphereMesh.drawUnlit(shaders)
        }
    }

    private fun drawCoverDashIndicator() {
        val target = engine.coverDashTarget
        val hints = engine.reachableDashTargets
        if (target == null && hints.isEmpty()) return
        shaders.useUnlit()
        shaders.bindTexture0(textures.ringTex)
        GLES20.glUniform1f(shaders.unlitUseTexLoc, 1f)

        // Subtle pale-yellow hint rings on alternate reachable cover edges
        if (hints.isNotEmpty()) {
            GLES20.glUniform4f(shaders.unlitColorLoc, 0.98f, 0.88f, 0.45f, 0.28f)
            for (i in hints.indices) {
                val h = hints[i]
                modelMat[0] = 0.42f; modelMat[1] = 0f; modelMat[2] = 0f; modelMat[3] = 0f
                modelMat[4] = 0f; modelMat[5] = 1f; modelMat[6] = 0f; modelMat[7] = 0f
                modelMat[8] = 0f; modelMat[9] = 0f; modelMat[10] = 0.42f; modelMat[11] = 0f
                modelMat[12] = h.landPos.x; modelMat[13] = h.landPos.y + 0.038f; modelMat[14] = h.landPos.z; modelMat[15] = 1f
                Matrix.multiplyMM(mvpMat, 0, vpMat, 0, modelMat, 0)
                GLES20.glUniformMatrix4fv(shaders.unlitMvpLoc, 1, false, mvpMat, 0)
                quadMesh.drawUnlit(shaders)
            }
        }

        // Ground landing ring beneath the transparent yellow silhouette preview
        if (target != null) {
            GLES20.glUniform4f(shaders.unlitColorLoc, 1.0f, 0.84f, 0.20f, 0.62f)
            modelMat[0] = 0.68f; modelMat[1] = 0f; modelMat[2] = 0f; modelMat[3] = 0f
            modelMat[4] = 0f; modelMat[5] = 1f; modelMat[6] = 0f; modelMat[7] = 0f
            modelMat[8] = 0f; modelMat[9] = 0f; modelMat[10] = 0.68f; modelMat[11] = 0f
            modelMat[12] = target.landPos.x; modelMat[13] = target.landPos.y + 0.042f; modelMat[14] = target.landPos.z; modelMat[15] = 1f
            Matrix.multiplyMM(mvpMat, 0, vpMat, 0, modelMat, 0)
            GLES20.glUniformMatrix4fv(shaders.unlitMvpLoc, 1, false, mvpMat, 0)
            quadMesh.drawUnlit(shaders)
        }
    }

    private fun drawDustProjectiles() {
        val projs = engine.dustProjectiles
        if (projs.isEmpty()) return
        shaders.useLit()
        GLES20.glUniform1f(shaders.litSpecularLoc, 0.16f)
        for (i in projs.indices) {
            val p = projs[i]
            // Spinning dark bomb sphere
            Matrix.setIdentityM(modelMat, 0)
            Matrix.translateM(modelMat, 0, p.px, p.py, p.pz)
            Matrix.rotateM(modelMat, 0, p.spin * 57.3f, 1f, 0.4f, 0.2f)
            Matrix.scaleM(modelMat, 0, 0.21f, 0.22f, 0.21f)
            Matrix.multiplyMM(mvpMat, 0, vpMat, 0, modelMat, 0)
            GLES20.glUniformMatrix4fv(shaders.litMvpLoc, 1, false, mvpMat, 0)
            GLES20.glUniformMatrix4fv(shaders.litModelLoc, 1, false, modelMat, 0)
            GLES20.glUniform4fv(shaders.litColorLoc, 1, bombBodyColor, 0)
            GLES20.glUniform1f(shaders.litUseTexLoc, 0f)
            GLES20.glUniform2f(shaders.litUvScaleLoc, 1f, 1f)
            GLES20.glUniform3fv(shaders.litEmissiveLoc, 1, zeroEmissive, 0)
            lowSphereMesh.drawLit(shaders)

            // Fuse collar + glowing spark
            Matrix.setIdentityM(modelMat, 0)
            Matrix.translateM(modelMat, 0, p.px, p.py, p.pz)
            Matrix.rotateM(modelMat, 0, p.spin * 57.3f, 1f, 0.4f, 0.2f)
            Matrix.translateM(modelMat, 0, 0f, 0.13f, 0f)
            Matrix.scaleM(modelMat, 0, 0.06f, 0.06f, 0.06f)
            Matrix.multiplyMM(mvpMat, 0, vpMat, 0, modelMat, 0)
            GLES20.glUniformMatrix4fv(shaders.litMvpLoc, 1, false, mvpMat, 0)
            GLES20.glUniformMatrix4fv(shaders.litModelLoc, 1, false, modelMat, 0)
            GLES20.glUniform4fv(shaders.litColorLoc, 1, dustTieColor, 0)
            GLES20.glUniform3fv(shaders.litEmissiveLoc, 1, bombSparkEmissive, 0)
            boxMesh.drawLit(shaders)
        }
    }

    private fun drawDustAimArc() {
        val total = engine.dustAimCount
        if (!engine.isAimingDustBag || total < 2) return
        val coords = engine.dustAimCoords
        val hitEnemy = engine.dustAimHitEnemy

        shaders.useUnlit()
        GLES20.glUniform1f(shaders.unlitUseTexLoc, 0f)

        // Curvy parabolic dotted trajectory arc (zero allocations)
        val r = if (hitEnemy) 0.98f else 0.96f
        val g = if (hitEnemy) 0.44f else 0.84f
        val b = if (hitEnemy) 0.26f else 0.56f
        val step = 2
        for (i in 1 until total step step) {
            val base = i * 3
            val frac = i.toFloat() / total.toFloat()
            val alpha = 0.78f - frac * 0.22f
            val sz = 0.085f + (1f - frac) * 0.03f
            GLES20.glUniform4f(shaders.unlitColorLoc, r, g, b, alpha)
            modelMat[0] = sz; modelMat[1] = 0f; modelMat[2] = 0f; modelMat[3] = 0f
            modelMat[4] = 0f; modelMat[5] = sz; modelMat[6] = 0f; modelMat[7] = 0f
            modelMat[8] = 0f; modelMat[9] = 0f; modelMat[10] = sz; modelMat[11] = 0f
            modelMat[12] = coords[base]; modelMat[13] = coords[base + 1]; modelMat[14] = coords[base + 2]; modelMat[15] = 1f
            Matrix.multiplyMM(mvpMat, 0, vpMat, 0, modelMat, 0)
            GLES20.glUniformMatrix4fv(shaders.unlitMvpLoc, 1, false, mvpMat, 0)
            lowSphereMesh.drawUnlit(shaders)
        }

        if (engine.dustAimHasHit) {
            val hx = engine.dustAimHitX
            val hy = engine.dustAimHitY
            val hz = engine.dustAimHitZ
            val centerY = maxOf(hy, 0.55f)
            GLES20.glUniform4f(shaders.unlitColorLoc, r, g, b, if (hitEnemy) 0.24f else 0.16f)
            modelMat[0] = 1.3f; modelMat[1] = 0f; modelMat[2] = 0f; modelMat[3] = 0f
            modelMat[4] = 0f; modelMat[5] = 1.3f; modelMat[6] = 0f; modelMat[7] = 0f
            modelMat[8] = 0f; modelMat[9] = 0f; modelMat[10] = 1.3f; modelMat[11] = 0f
            modelMat[12] = hx; modelMat[13] = centerY; modelMat[14] = hz; modelMat[15] = 1f
            Matrix.multiplyMM(mvpMat, 0, vpMat, 0, modelMat, 0)
            GLES20.glUniformMatrix4fv(shaders.unlitMvpLoc, 1, false, mvpMat, 0)
            lowSphereMesh.drawUnlit(shaders)

            // Crisp impact ring + outer blast-radius preview ring on ground
            shaders.bindTexture0(textures.ringTex)
            GLES20.glUniform1f(shaders.unlitUseTexLoc, 1f)

            val ringY = maxOf(0.045f, hy + 0.03f)
            GLES20.glUniform4f(shaders.unlitColorLoc, r, g, b, 0.85f)
            modelMat[0] = 0.72f; modelMat[5] = 1f; modelMat[10] = 0.72f
            modelMat[13] = ringY
            Matrix.multiplyMM(mvpMat, 0, vpMat, 0, modelMat, 0)
            GLES20.glUniformMatrix4fv(shaders.unlitMvpLoc, 1, false, mvpMat, 0)
            quadMesh.drawUnlit(shaders)

            GLES20.glUniform4f(shaders.unlitColorLoc, r, g, b, 0.30f)
            val blastScale = GameEngine.DUST_CLOUD_RADIUS * 2.0f
            modelMat[0] = blastScale; modelMat[5] = 1f; modelMat[10] = blastScale
            modelMat[13] = 0.040f
            Matrix.multiplyMM(mvpMat, 0, vpMat, 0, modelMat, 0)
            GLES20.glUniformMatrix4fv(shaders.unlitMvpLoc, 1, false, mvpMat, 0)
            quadMesh.drawUnlit(shaders)
        }

        // Subtle lock-on ring under the guard when dust bag aim assist is active
        engine.dustAimAssistedGuard?.let { guard ->
            shaders.bindTexture0(textures.ringTex)
            GLES20.glUniform1f(shaders.unlitUseTexLoc, 1f)
            GLES20.glUniform4f(shaders.unlitColorLoc, 1.0f, 0.42f, 0.24f, 0.72f)
            modelMat[0] = 1.15f; modelMat[1] = 0f; modelMat[2] = 0f; modelMat[3] = 0f
            modelMat[4] = 0f; modelMat[5] = 1f; modelMat[6] = 0f; modelMat[7] = 0f
            modelMat[8] = 0f; modelMat[9] = 0f; modelMat[10] = 1.15f; modelMat[11] = 0f
            modelMat[12] = guard.pos.x; modelMat[13] = guard.pos.y + 0.052f; modelMat[14] = guard.pos.z; modelMat[15] = 1f
            Matrix.multiplyMM(mvpMat, 0, vpMat, 0, modelMat, 0)
            GLES20.glUniformMatrix4fv(shaders.unlitMvpLoc, 1, false, mvpMat, 0)
            quadMesh.drawUnlit(shaders)
        }
    }

    private fun drawDustClouds() {
        val clouds = engine.dustClouds
        if (clouds.isEmpty()) return
        shaders.useUnlit()
        GLES20.glUniform1f(shaders.unlitUseTexLoc, 0f)

        for (i in clouds.indices) {
            val cloud = clouds[i]
            val rad = cloud.radius
            val a = cloud.alpha
            if (a <= 0.01f) continue
            val c = cloud.center
            val swell = (cloud.age / cloud.maxAge).coerceIn(0f, 1f)
            val orbit = 0.65f + swell * 0.28f

            // 1. Dense inner warm-chalk core sphere
            GLES20.glUniform4f(shaders.unlitColorLoc, 0.80f, 0.72f, 0.58f, 0.48f * a)
            val coreD = rad * 1.48f
            modelMat[0] = coreD; modelMat[1] = 0f; modelMat[2] = 0f; modelMat[3] = 0f
            modelMat[4] = 0f; modelMat[5] = coreD; modelMat[6] = 0f; modelMat[7] = 0f
            modelMat[8] = 0f; modelMat[9] = 0f; modelMat[10] = coreD; modelMat[11] = 0f
            modelMat[12] = c.x; modelMat[13] = c.y; modelMat[14] = c.z; modelMat[15] = 1f
            Matrix.multiplyMM(mvpMat, 0, vpMat, 0, modelMat, 0)
            GLES20.glUniformMatrix4fv(shaders.unlitMvpLoc, 1, false, mvpMat, 0)
            lowSphereMesh.drawUnlit(shaders)

            // 2. Billowing spherical puff lobes around perimeter
            GLES20.glUniform4f(shaders.unlitColorLoc, 0.72f, 0.64f, 0.50f, 0.32f * a)
            for (idx in 0 until 7) {
                val base = idx * 3
                val driftY = sin(cloud.age * 1.4f + idx * 1.3f) * 0.08f
                val lobeR = rad * (0.96f + (idx % 3) * 0.14f)
                modelMat[0] = lobeR; modelMat[5] = lobeR * 0.94f; modelMat[10] = lobeR
                modelMat[12] = c.x + puffDirs[base] * rad * orbit
                modelMat[13] = c.y + puffDirs[base + 1] * rad * orbit + driftY
                modelMat[14] = c.z + puffDirs[base + 2] * rad * orbit
                Matrix.multiplyMM(mvpMat, 0, vpMat, 0, modelMat, 0)
                GLES20.glUniformMatrix4fv(shaders.unlitMvpLoc, 1, false, mvpMat, 0)
                lowSphereMesh.drawUnlit(shaders)
            }

            // 3. Outer enveloping translucent spherical dust screen shell
            GLES20.glUniform4f(shaders.unlitColorLoc, 0.68f, 0.60f, 0.46f, 0.34f * a)
            val outerD = rad * 2.0f
            modelMat[0] = outerD; modelMat[5] = outerD; modelMat[10] = outerD
            modelMat[12] = c.x; modelMat[13] = c.y; modelMat[14] = c.z
            Matrix.multiplyMM(mvpMat, 0, vpMat, 0, modelMat, 0)
            GLES20.glUniformMatrix4fv(shaders.unlitMvpLoc, 1, false, mvpMat, 0)
            lowSphereMesh.drawUnlit(shaders)
        }
    }
}
