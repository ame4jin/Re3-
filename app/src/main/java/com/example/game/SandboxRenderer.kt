package com.example.game

import android.content.res.AssetManager
import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import java.util.concurrent.FutureTask
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.cos
import kotlin.math.sin

/**
 * Full 3D OpenGL ES 2.0 renderer for the Shade Step twilight stealth sandbox.
 */
class SandboxRenderer(
    private val engine: GameEngine,
    private val assets: AssetManager,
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
    private lateinit var shadowGroundRibbon: GlMesh
    private lateinit var shadowWaistRibbon: GlMesh
    private lateinit var shadowSpiralRibbon: GlMesh
    private lateinit var flameTongueMesh: GlMesh
    private lateinit var brazierBowlMesh: GlMesh
    private lateinit var playerRenderer: PlayerMeshRenderer
    // Dynamic real-time wall-clipped vision cone buffer (center + 33 spokes = 34 verts, 8 floats/vert)
    private var wallConeVbo = 0
    private val wallConeSpokes = 32
    private val wallConeFloats = FloatArray((wallConeSpokes + 2) * 8)
    private lateinit var wallConeBuffer: java.nio.FloatBuffer
    // Batched static tall grass blade meshes (3 draw calls total instead of ~200+)
    private lateinit var grassDarkMesh: GlMesh
    private lateinit var grassMidMesh: GlMesh
    private lateinit var grassTipMesh: GlMesh
    private lateinit var visionOccluderBlocks: List<WorldBlock>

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
    private var initialClearFrames = 0
    private var initStage = 0
    private var assetsReady = false
    private var shadersReady = false
    private var prewarmTask: FutureTask<TextureGenerator.BitmapBundle>? = null
    private var glbPreloadTask: FutureTask<GlbPlayerModel.ParsedGlbData?>? = null
    private var glbGuardPreloadTask: FutureTask<GlbPlayerModel.ParsedGlbData?>? = null
    private var glbDaggerPreloadTask: FutureTask<GlbPropModel.ParsedPropData?>? = null
    private var texUploader: TextureGenerator.IncrementalUploader? = null
    private var uploadedGlbPlayer: GlbPlayerModel? = null
    private var uploadedGlbGuard: GlbPlayerModel? = null
    private var uploadedGlbDagger: GlbPropModel? = null

    // Moody torch-lit dungeon indoors + bright moonlit courtyard & escape arena outdoors
    private val fogColor = floatArrayOf(0.032f, 0.040f, 0.058f)
    private val sunDir = Vec3(0.42f, 0.50f, 0.68f).normalized()
    private val fillDir = Vec3(-sunDir.x, 0.35f, -sunDir.z).normalized()
    private val sunColor = floatArrayOf(0.075f, 0.092f, 0.135f)
    private val ambientTop = floatArrayOf(0.055f, 0.064f, 0.090f)
    private val ambientBot = floatArrayOf(0.024f, 0.026f, 0.034f)
    private val torchColor = floatArrayOf(1.0f, 0.56f, 0.22f)
    private val torchPosArray = FloatArray(8 * 3)
    private val torchIntensityArray = FloatArray(8)

    private val whiteColor = floatArrayOf(1f, 1f, 1f, 1f)
    private val zeroEmissive = floatArrayOf(0f, 0f, 0f)
    private val climbGuideColor = floatArrayOf(0.84f, 0.76f, 0.50f, 1f)
    private val climbGuideEmissive = floatArrayOf(0.11f, 0.09f, 0.04f)
    private val woodLadderColor = floatArrayOf(0.54f, 0.39f, 0.25f, 1f)
    private val woodFenceColor = floatArrayOf(0.52f, 0.37f, 0.24f, 1f)
    private val woodScaffoldColor = floatArrayOf(0.56f, 0.41f, 0.26f, 1f)
    private val brazierIronColor = floatArrayOf(0.18f, 0.19f, 0.21f, 1f)
    private val ironPortcullisColor = floatArrayOf(0.20f, 0.21f, 0.23f, 1f)
    private val greyWallColor = floatArrayOf(0.74f, 0.71f, 0.66f, 1f)
    private val climbGreyColor = floatArrayOf(0.80f, 0.76f, 0.69f, 1f)
    private val darkGreyWallColor = floatArrayOf(0.45f, 0.45f, 0.44f, 1f)
    private val stoneCapColor = floatArrayOf(0.70f, 0.67f, 0.62f, 1f)
    private val hallFloorTint = floatArrayOf(0.68f, 0.65f, 0.59f, 1f)
    private val cellFloorTint = floatArrayOf(0.54f, 0.53f, 0.51f, 1f)
    private val guardRoomFloorTint = floatArrayOf(0.50f, 0.43f, 0.35f, 1f)
    private val courtyardGrassTint = floatArrayOf(0.46f, 0.58f, 0.30f, 1f)
    private val courtyardBaseTint = floatArrayOf(0.76f, 0.74f, 0.64f, 1f)
    private val courtyardDirtTint = floatArrayOf(0.58f, 0.45f, 0.31f, 1f)
    private val tallGrassDarkColor = floatArrayOf(0.22f, 0.35f, 0.14f, 1f)
    private val tallGrassMidColor = floatArrayOf(0.32f, 0.48f, 0.20f, 1f)
    private val tallGrassTipColor = floatArrayOf(0.46f, 0.62f, 0.26f, 1f)
    private val sewerFloorTint = floatArrayOf(0.45f, 0.47f, 0.49f, 1f)
    private val breakableBrickColor = floatArrayOf(0.74f, 0.71f, 0.66f, 1f)
    private val breakableCrackColor = floatArrayOf(0.32f, 0.30f, 0.28f, 1f)
    private val prisonKeyGoldColor = floatArrayOf(0.98f, 0.80f, 0.26f, 1f)
    private val prisonKeyEmissive = floatArrayOf(0.68f, 0.46f, 0.08f)
    private val sewerGlowLockedColor = floatArrayOf(0.86f, 0.62f, 0.22f, 1f)
    private val sewerGlowLockedEmissive = floatArrayOf(0.32f, 0.20f, 0.04f)
    private val sewerGlowReadyColor = floatArrayOf(0.24f, 0.90f, 0.62f, 1f)
    private val sewerGlowReadyEmissive = floatArrayOf(0.12f, 0.58f, 0.34f)
    private val sewerShaftColor = floatArrayOf(0.08f, 0.10f, 0.12f, 1f)
    private val parchmentColor = floatArrayOf(0.86f, 0.79f, 0.62f, 1f)
    private val bushDarkColor = floatArrayOf(0.20f, 0.31f, 0.15f, 1f)
    private val bushMidColor = floatArrayOf(0.28f, 0.41f, 0.19f, 1f)
    private val bushLightColor = floatArrayOf(0.36f, 0.50f, 0.23f, 1f)
    private val bombBodyColor = floatArrayOf(0.18f, 0.19f, 0.22f, 1f)
    private val dustTieColor = floatArrayOf(0.36f, 0.24f, 0.14f, 1f)
    private val bombSparkEmissive = floatArrayOf(1.0f, 0.58f, 0.14f)
    private val coalColor = floatArrayOf(0.28f, 0.08f, 0.02f, 1f)
    private val coalEmissive = floatArrayOf(0.95f, 0.30f, 0.03f)
    private val tmpPulseEmissive = floatArrayOf(0f, 0f, 0f)
    private val tmpDustColor = floatArrayOf(0.68f, 0.66f, 0.62f, 1f)
    private val cellDoorBarYs = floatArrayOf(0.55f, 1.25f, 1.95f)
    private val breakableSideOffsets = floatArrayOf(0.305f, -0.305f)
    private val watchtowerCrenelXs = floatArrayOf(11.0f, 12.1f, 13.2f, 14.4f)
    private val watchtowerCrenelZs = floatArrayOf(-15.2f, -16.6f)
    private val escCrenelXs = floatArrayOf(-18.0f, -16.9f, -15.8f, -14.8f)
    private val escCrenelZs = floatArrayOf(-10.1f, -11.5f)
    private val escScaffoldPostXs = floatArrayOf(-14.22f, -12.08f)
    private val escScaffoldPostZs = floatArrayOf(-12.22f, -9.58f)
    private val sewerBarOffsets = floatArrayOf(-0.62f, -0.31f, 0f, 0.31f, 0.62f)
    private val breakableRubbleBoxes = arrayOf(
        floatArrayOf(0.28f, 0.09f, 10.75f, 0.34f, 0.18f, 0.26f, 18f),
        floatArrayOf(0.75f, 0.07f, 11.35f, 0.28f, 0.14f, 0.24f, -22f),
        floatArrayOf(1.52f, 0.10f, 11.12f, 0.38f, 0.20f, 0.28f, 11f),
        floatArrayOf(1.68f, 0.07f, 10.48f, 0.28f, 0.14f, 0.22f, -35f),
        floatArrayOf(0.48f, 0.06f, 11.42f, 0.24f, 0.12f, 0.20f, 40f)
    )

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

    fun startPreloadNow() {
        startPreloadTasksIfNeeded()
    }

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        GLES20.glEnable(GLES20.GL_CULL_FACE)
        GLES20.glCullFace(GLES20.GL_BACK)
        GLES20.glClearColor(fogColor[0], fogColor[1], fogColor[2], 1f)

        initialClearFrames = 0
        shadersReady = false
        initStage = 0
        assetsReady = false
        texUploader = null
        uploadedGlbPlayer = null
        uploadedGlbGuard = null
        uploadedGlbDagger = null
        lastTimeNs = System.nanoTime()
        startPreloadTasksIfNeeded()
    }

    @Synchronized
    private fun startPreloadTasksIfNeeded() {
        if (prewarmTask == null) {
            prewarmTask = TextureGenerator.startPrewarmAsync()
        }
        if (glbPreloadTask == null) {
            glbPreloadTask = GlbPlayerModel.startPreloadAsync(assets, "player_model.glb")
        }
        if (glbGuardPreloadTask == null) {
            glbGuardPreloadTask = GlbPlayerModel.startPreloadAsync(assets, "guard_model.glb")
        }
        if (glbDaggerPreloadTask == null) {
            glbDaggerPreloadTask = GlbPropModel.startPreloadAsync(assets, GlbPropModel.DAGGER_ASSET)
        }
    }

    private fun initializeShadersAndSky() {
        shaders = GlShaders()
        skyTexId = TextureGenerator.uploadSkyTextureOnly()
        skySphere = MeshFactory.createSphere(stacks = 12, slices = 20, insideOut = true)
        shadersReady = true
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

    private fun initializeWorldMeshesOnly() {
        boxMesh = MeshFactory.createUnitBox()
        groundMesh = MeshFactory.createGroundQuad(LevelData.ARENA_HALF_SIZE + 0.6f, uvRepeat = 8f)
        quadMesh = MeshFactory.createGroundQuad(0.5f, uvRepeat = 1f)
        cylMesh = MeshFactory.createCylinder(topRadius = 0.5f, bottomRadius = 0.5f, segments = 10)
        sphereMesh = MeshFactory.createSphere(stacks = 10, slices = 14, insideOut = false)
        lowSphereMesh = MeshFactory.createSphere(stacks = 5, slices = 8, insideOut = false)
        flameTongueMesh = HighPolyCharacterMeshes.createFlameTongueMesh()
        brazierBowlMesh = HighPolyCharacterMeshes.createBrazierBowlMesh()
        coneMesh = MeshFactory.createVisionCone(halfAngleDeg = 22f, segments = wallConeSpokes)
        val bb = java.nio.ByteBuffer.allocateDirect(wallConeFloats.size * 4).order(java.nio.ByteOrder.nativeOrder())
        wallConeBuffer = bb.asFloatBuffer()
        val ids = IntArray(1)
        GLES20.glGenBuffers(1, ids, 0)
        wallConeVbo = ids[0]
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, wallConeVbo)
        GLES20.glBufferData(GLES20.GL_ARRAY_BUFFER, wallConeFloats.size * 4, null, GLES20.GL_DYNAMIC_DRAW)
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
        // Curved 3D shadow slash ribbons for the 10-step Hell Sweep dark effect
        shadowGroundRibbon = MeshFactory.createSweepRibbonMesh(
            startAngleDeg = -195f,
            endAngleDeg = 42f,
            innerRadius = 0.34f,
            outerRadius = 1.48f,
            yStart = 0.05f,
            yEnd = 0.17f,
            yArch = 0.09f,
            tiltDeg = 4f,
            segments = 30
        )
        shadowWaistRibbon = MeshFactory.createSweepRibbonMesh(
            startAngleDeg = -180f,
            endAngleDeg = 32f,
            innerRadius = 0.24f,
            outerRadius = 0.78f,
            yStart = 0.28f,
            yEnd = 0.62f,
            yArch = 0.14f,
            tiltDeg = 12f,
            segments = 24
        )
        shadowSpiralRibbon = MeshFactory.createSweepRibbonMesh(
            startAngleDeg = -240f,
            endAngleDeg = 55f,
            innerRadius = 0.38f,
            outerRadius = 1.32f,
            yStart = 0.10f,
            yEnd = 1.02f,
            yArch = 0.28f,
            tiltDeg = 30f,
            segments = 34
        )

        sortedBlocks = LevelData.blocks
            .filter {
                it.id != "sewer_gate_bars" &&
                    it.id != "hall_east_gate_bars" &&
                    !it.id.endsWith("_door_bars")
            } // prison gate & locked cell door bars drawn with custom open iron portcullis geometry while keeping solid colliders
            .map { block ->
                val b = block.bounds
                val texId = when (block.material) {
                    BlockMaterial.WOOD_CRATE -> textures.woodCrateTex
                    BlockMaterial.WOOD_BRIDGE -> textures.woodBridgeTex
                    else -> textures.stoneWallTex
                }
                val color = when (block.material) {
                    BlockMaterial.STONE_WALL, BlockMaterial.LOW_COVER, BlockMaterial.PILLAR, BlockMaterial.BREAKABLE_WALL -> greyWallColor
                    BlockMaterial.CLIMB_STONE -> climbGreyColor
                    BlockMaterial.DARK_STONE -> darkGreyWallColor
                    BlockMaterial.ROOF_CAP -> stoneCapColor
                    BlockMaterial.WOOD_CRATE, BlockMaterial.WOOD_BRIDGE -> whiteColor
                }
                val uvX = when (block.material) {
                    BlockMaterial.WOOD_CRATE -> 1f
                    BlockMaterial.WOOD_BRIDGE -> maxOf(0.5f, b.sizeX * 0.5f)
                    else -> maxOf(0.25f, maxOf(b.sizeX, b.sizeZ) * 0.48f)
                }
                val uvY = when (block.material) {
                    BlockMaterial.WOOD_CRATE -> 1f
                    BlockMaterial.WOOD_BRIDGE -> maxOf(0.5f, b.sizeZ * 0.5f)
                    else -> maxOf(0.25f, b.sizeY * 0.52f)
                }
                CachedBlockRender(block, texId, color, uvX, uvY)
            }.sortedBy { it.texId }
        climbGuideBlocks = LevelData.blocks.filter {
            it.climbFaces.isNotEmpty() && it.material != BlockMaterial.LOW_COVER
        }
        ladderBlocks = LevelData.blocks.filter { it.hasLadder }
        visionOccluderBlocks = LevelData.blocks.filter { block ->
            !block.id.endsWith("_door_bars") &&
                block.id != "sewer_gate_bars" &&
                block.bounds.minY <= 1.3f &&
                block.bounds.maxY >= 0.45f
        }
        buildBatchedGrassMeshes()
    }

    private fun buildBatchedGrassMeshes() {
        val darkVerts = ArrayList<Float>(1600)
        val midVerts = ArrayList<Float>(2400)
        val tipVerts = ArrayList<Float>(2400)

        fun addGrassBlade(out: MutableList<Float>, cx: Float, cz: Float, h: Float, halfW: Float, yawRad: Float, lean: Float) {
            val dx = cos(yawRad) * halfW
            val dz = sin(yawRad) * halfW
            val nx = -sin(yawRad)
            val nz = cos(yawRad)
            val tipX = cx + nx * lean
            val tipZ = cz + nz * lean
            // Front triangle (base -> tip)
            out.add(cx - dx); out.add(0f); out.add(cz - dz); out.add(nx); out.add(0.22f); out.add(nz); out.add(0f); out.add(1f)
            out.add(cx + dx); out.add(0f); out.add(cz + dz); out.add(nx); out.add(0.22f); out.add(nz); out.add(1f); out.add(1f)
            out.add(tipX); out.add(h); out.add(tipZ); out.add(nx); out.add(0.35f); out.add(nz); out.add(0.5f); out.add(0f)
            // Back triangle (double-sided without disabling cull face)
            out.add(cx + dx); out.add(0f); out.add(cz + dz); out.add(-nx); out.add(0.22f); out.add(-nz); out.add(1f); out.add(1f)
            out.add(cx - dx); out.add(0f); out.add(cz - dz); out.add(-nx); out.add(0.22f); out.add(-nz); out.add(0f); out.add(1f)
            out.add(tipX); out.add(h); out.add(tipZ); out.add(-nx); out.add(0.35f); out.add(-nz); out.add(0.5f); out.add(0f)
        }

        for (i in LevelData.grassPatches.indices) {
            val gp = LevelData.grassPatches[i]
            val bladeCount = 14
            for (b in 0 until bladeCount) {
                val fb = b.toFloat()
                val ang = fb * (6.28318f / bladeCount) + (i * 0.47f)
                val ringDist = gp.radius * (0.48f + 0.44f * ((b * 37) % 10) * 0.1f)
                val bx = gp.cx + cos(ang) * ringDist
                val bz = gp.cz + sin(ang) * ringDist
                val h = 0.48f + 0.28f * ((b * 19 + i * 7) % 10) * 0.1f
                val yaw = ang + b * 0.506f
                val lean = 0.05f + 0.04f * ((b + i) % 3)
                val target = when (b % 3) {
                    0 -> darkVerts
                    1 -> midVerts
                    else -> tipVerts
                }
                addGrassBlade(target, bx, bz, h, 0.042f, yaw, lean)
            }
        }

        val tuftCoords = floatArrayOf(
            // Enlarged Courtyard borders & crates
            -6.10f, -4.35f, -5.95f, -11.95f, -3.85f, -13.10f, -1.45f, -12.90f,
            -2.45f, -6.55f, -0.35f, -8.85f, -0.45f, -6.30f, 0.35f, -1.60f,
            4.25f, -13.15f, 7.45f, -12.90f, 11.45f, -11.65f, 11.65f, -6.20f,
            11.55f, -2.75f, 4.10f, -0.40f,
            // Ruined Escape Arena tufts around tower, pillars & walls
            -10.90f, -11.40f, -13.80f, -12.95f, -16.80f, -13.15f, -20.90f, -12.60f,
            -21.85f, -9.80f, -21.65f, -2.35f, -17.60f, -2.10f, -14.30f, -1.95f,
            -9.10f, -2.45f
        )
        var ti = 0
        while (ti < tuftCoords.size) {
            val tx = tuftCoords[ti]
            val tz = tuftCoords[ti + 1]
            val idx = ti / 2
            for (b in 0 until 5) {
                val fb = b.toFloat()
                val ang = fb * 1.2566f + idx * 0.7f
                val bx = tx + cos(ang) * 0.14f
                val bz = tz + sin(ang) * 0.14f
                val h = 0.34f + 0.24f * ((b * 23 + idx * 5) % 10) * 0.1f
                val lean = 0.04f + 0.03f * (b % 3)
                addGrassBlade(if (b % 2 == 0) midVerts else tipVerts, bx, bz, h, 0.036f, ang, lean)
            }
            ti += 2
        }

        grassDarkMesh = GlMesh(darkVerts.toFloatArray())
        grassMidMesh = GlMesh(midVerts.toFloatArray())
        grassTipMesh = GlMesh(tipVerts.toFloatArray())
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
            vikingFaceTex = textures.vikingFaceTex,
            glbPlayerModel = uploadedGlbPlayer,
            glbGuardModel = uploadedGlbGuard,
            glbDaggerModel = uploadedGlbDagger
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
            if (initialClearFrames < 5) {
                // Swap quick clear buffers so initial WMS / SurfaceSyncGroup finishes immediately
                initialClearFrames++
                GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)
                return
            }
            if (!shadersReady) {
                startPreloadTasksIfNeeded()
                initializeShadersAndSky()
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
                    val bundle = try {
                        val task = prewarmTask
                        prewarmTask = null
                        task?.get() ?: TextureGenerator.buildBitmapBundle()
                    } catch (_: Throwable) {
                        TextureGenerator.buildBitmapBundle()
                    }
                    texUploader = TextureGenerator.IncrementalUploader(skyTexId, bundle)
                    initStage = 1
                    renderSkyOnlyFrame()
                    return
                }
                1 -> {
                    val doneTex = texUploader?.uploadNextBatch(4)
                    if (doneTex == null) {
                        renderSkyOnlyFrame()
                        return
                    }
                    textures = doneTex
                    texUploader = null
                    initStage = 2
                    renderSkyOnlyFrame()
                    return
                }
                2 -> {
                    initializeWorldMeshesOnly()
                    initStage = 3
                    renderSkyOnlyFrame()
                    return
                }
                3 -> {
                    if (glbPreloadTask?.isDone == false) {
                        renderSkyOnlyFrame()
                        return
                    }
                    uploadedGlbPlayer = try {
                        val parsed = glbPreloadTask?.get()
                        glbPreloadTask = null
                        if (parsed != null) GlbPlayerModel.fromParsed(parsed) else null
                    } catch (_: Throwable) {
                        glbPreloadTask = null
                        null
                    }
                    initStage = 4
                    renderSkyOnlyFrame()
                    return
                }
                4 -> {
                    if (glbGuardPreloadTask?.isDone == false) {
                        renderSkyOnlyFrame()
                        return
                    }
                    uploadedGlbGuard = try {
                        val parsed = glbGuardPreloadTask?.get()
                        glbGuardPreloadTask = null
                        if (parsed != null) GlbPlayerModel.fromParsed(parsed) else null
                    } catch (_: Throwable) {
                        glbGuardPreloadTask = null
                        null
                    }
                    initStage = 5
                    renderSkyOnlyFrame()
                    return
                }
                5 -> {
                    if (glbDaggerPreloadTask?.isDone == false) {
                        renderSkyOnlyFrame()
                        return
                    }
                    uploadedGlbDagger = try {
                        val parsed = glbDaggerPreloadTask?.get()
                        glbDaggerPreloadTask = null
                        if (parsed != null) GlbPropModel.fromParsed(parsed) else null
                    } catch (_: Throwable) {
                        glbDaggerPreloadTask = null
                        null
                    }
                    initStage = 6
                    renderSkyOnlyFrame()
                    return
                }
                else -> {
                    initializePlayerRenderer()
                    initStage = 7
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
        GLES20.glUniform1f(shaders.litFogDensityLoc, 0.036f)
        GLES20.glUniform3f(shaders.litCamPosLoc, cp.x, cp.y, cp.z)
        GLES20.glUniform3fv(shaders.litAmbientTopLoc, 1, ambientTop, 0)
        GLES20.glUniform3fv(shaders.litAmbientBotLoc, 1, ambientBot, 0)
        GLES20.glUniform1f(shaders.litSpecularLoc, 0.04f)
        val torchCount = minOf(LevelData.braziers.size, 8)
        val wt = engine.worldTime
        for (i in 0 until torchCount) {
            val br = LevelData.braziers[i]
            val flicker = 0.90f + 0.12f * sin(wt * 6.4f + br.phaseOffset) + 0.06f * cos(wt * 13.7f + br.phaseOffset * 1.9f)
            val base = i * 3
            torchPosArray[base] = br.x
            torchPosArray[base + 1] = br.y + 0.56f
            torchPosArray[base + 2] = br.z
            torchIntensityArray[i] = 2.95f * flicker
        }
        GLES20.glUniform1i(shaders.litTorchCountLoc, torchCount)
        GLES20.glUniform3fv(shaders.litTorchPosLoc, torchCount, torchPosArray, 0)
        GLES20.glUniform1fv(shaders.litTorchIntensityLoc, torchCount, torchIntensityArray, 0)
        GLES20.glUniform3fv(shaders.litTorchColorLoc, 1, torchColor, 0)
        GLES20.glUniform3f(
            shaders.litPlayerLightPosLoc,
            engine.playerPos.x,
            engine.playerPos.y + 1.05f,
            engine.playerPos.z
        )

        // 3. Dirt & grass courtyard ground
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
        drawHellSweepEffects()
        drawDustAimArc()
        if (engine.settings.guardsEnabled) drawGuardVisionCones()
        GLES20.glDisable(GLES20.GL_POLYGON_OFFSET_FILL)
        drawBrazierFlames()
        drawDustClouds()
        drawHellSweepShadowAtmosphere()
        drawSpinKickShadowFx()
        drawBackJumpShadowFx()
        drawGatherDustFx()
        drawDustThrowConeFx()
        drawGuardBlindedFx()
        drawGuardShieldBreakFx()
        drawFinisherShadowFx()
        drawHellSweepSlamDust()
        drawEnemyLockOnReticle()
        drawEnemyStatusBars()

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
        shaders.bindTexture0(textures.dirtGrassTex)
        groundMesh.drawLit(shaders)
    }

    private fun drawLevelBlocks() {
        // Textured static blocks sorted by texture ID to eliminate redundant glBindTexture switches
        for (i in sortedBlocks.indices) {
            val entry = sortedBlocks[i]
            if (entry.block.breakable && engine.breakableWallBroken) continue
            val b = entry.block.bounds
            drawLitBox(b.centerX, b.centerY, b.centerZ, b.sizeX, b.sizeY, b.sizeZ, entry.texId, entry.color, entry.uvX, entry.uvY)
        }

        // Distinct Prison Block 4 floor surfaces (skipping inaccessible locked cells 6, 11, and 12/13!)
        // 1. Player Cell (1) floor
        drawLitBox(-0.80f, 0.012f, 13.60f, 6.20f, 0.024f, 4.80f, textures.stoneWallTex, cellFloorTint, 3.8f, 3.0f)
        // 2. Main Corridor (E-W) floor (Z: 4.6..7.6, X: -5.2..3.6)
        drawLitBox(-0.80f, 0.012f, 6.10f, 8.80f, 0.024f, 3.00f, textures.stoneWallTex, cellFloorTint, 5.2f, 1.8f)
        // 3. Entry hall between Cell 6 & Cell 7 (Z: 7.6..10.6, X: -2.4..-0.4)
        drawLitBox(-1.40f, 0.012f, 9.10f, 2.00f, 0.024f, 3.00f, textures.stoneWallTex, cellFloorTint, 1.2f, 1.8f)
        // 4. Open Cell 7 interior floor (accessible via breakable wall & open doorway!)
        drawLitBox(1.20f, 0.012f, 9.10f, 2.20f, 0.024f, 3.00f, textures.stoneWallTex, cellFloorTint, 1.4f, 1.8f)
        // 5. Open North Hall into Courtyard (Z: 0.6..4.6, X: 0.75..3.6)
        drawLitBox(2.18f, 0.012f, 2.60f, 2.85f, 0.024f, 4.00f, textures.stoneWallTex, cellFloorTint, 1.8f, 2.4f)
        // 6. Guard Room worn warm-timber / slate floor
        drawLitBox(7.20f, 0.014f, 5.90f, 6.00f, 0.028f, 9.00f, textures.stoneWallTex, guardRoomFloorTint, 3.6f, 5.4f)
        // 7. Enlarged Outdoor Courtyard (X: -6.8..12.6, Z: -14.2..0.6): natural dirt & grass blend + worn footpaths
        drawLitBox(2.90f, 0.008f, -6.80f, 19.40f, 0.016f, 14.80f, textures.dirtGrassTex, courtyardBaseTint, 7.8f, 6.0f)
        // Packed dirt walkways connecting Main Hall, crates, West archway, and Watchtower perimeter
        drawLitBox(2.18f, 0.014f, -2.00f, 2.85f, 0.016f, 5.20f, textures.dirtGrassTex, courtyardDirtTint, 1.8f, 2.8f)
        drawLitBox(-4.45f, 0.014f, -7.30f, 6.10f, 0.016f, 2.60f, textures.dirtGrassTex, courtyardDirtTint, 3.0f, 1.6f)
        drawLitBox(2.60f, 0.014f, -4.00f, 13.60f, 0.016f, 2.40f, textures.dirtGrassTex, courtyardDirtTint, 5.8f, 1.4f)
        drawLitBox(5.05f, 0.014f, -10.30f, 9.10f, 0.016f, 2.20f, textures.dirtGrassTex, courtyardDirtTint, 4.2f, 1.4f)
        drawLitBox(9.00f, 0.014f, -7.00f, 2.20f, 0.016f, 8.80f, textures.dirtGrassTex, courtyardDirtTint, 1.6f, 4.2f)
        // Rich grassy beds around stealth corners & perimeter walls
        drawLitBox(-4.50f, 0.016f, -1.60f, 4.60f, 0.016f, 4.40f, textures.dirtGrassTex, courtyardGrassTint, 2.6f, 2.4f)
        drawLitBox(11.20f, 0.016f, -4.80f, 2.80f, 0.016f, 10.80f, textures.dirtGrassTex, courtyardGrassTint, 2.0f, 5.4f)
        drawLitBox(3.80f, 0.016f, -12.90f, 6.80f, 0.016f, 2.60f, textures.dirtGrassTex, courtyardGrassTint, 3.6f, 1.6f)
        drawLitBox(5.80f, 0.016f, -0.50f, 2.80f, 0.016f, 2.20f, textures.dirtGrassTex, courtyardGrassTint, 1.8f, 1.4f)
        // 8. Ruined Castle Escape Arena (X: -23.0..-7.5, Z: -14.2..-1.2): open-air dirt & grass
        drawLitBox(-15.25f, 0.008f, -7.70f, 15.50f, 0.016f, 13.00f, textures.dirtGrassTex, courtyardBaseTint, 6.4f, 5.4f)
        drawLitBox(-14.00f, 0.014f, -6.50f, 13.00f, 0.016f, 2.80f, textures.dirtGrassTex, courtyardDirtTint, 5.4f, 1.4f)
        drawLitBox(-20.40f, 0.015f, -5.60f, 3.80f, 0.016f, 3.60f, textures.dirtGrassTex, courtyardDirtTint, 2.0f, 2.0f)
        drawLitBox(-14.80f, 0.014f, -3.10f, 7.20f, 0.016f, 2.00f, textures.dirtGrassTex, courtyardDirtTint, 3.2f, 1.2f)
        drawLitBox(-15.60f, 0.016f, -11.20f, 7.80f, 0.016f, 5.60f, textures.dirtGrassTex, courtyardGrassTint, 3.4f, 2.4f)
        drawLitBox(-20.40f, 0.016f, -2.60f, 4.80f, 0.016f, 2.60f, textures.dirtGrassTex, courtyardGrassTint, 2.2f, 1.4f)
        drawLitBox(-11.40f, 0.016f, -2.30f, 3.20f, 0.016f, 2.20f, textures.dirtGrassTex, courtyardGrassTint, 1.6f, 1.2f)

        // Watchtower & Ruined Escape Tower wooden ladders
        for (i in ladderBlocks.indices) {
            val block = ladderBlocks[i]
            val b = block.bounds
            if (block.id == "watch_tower") {
                drawLadder(11.75f, b.minY, b.maxY, b.maxZ + 0.08f, alongZ = false)
            } else if (block.id == "esc_tower") {
                drawLadder(b.centerX + 0.85f, b.minY, b.maxY, b.maxZ + 0.08f, alongZ = false)
            }
        }

        // Architectural details & Prison Block 4 landmarks
        drawCellDoors()
        drawBreakableWallDetails()
        drawGuardRoomDetails()
        drawWatchtowerDetails()
        drawEscapeSewerAndGate()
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

    private fun drawCellDoors() {
        // Locked iron-barred cell doors on ALL cells except Cell 7 (which stays open).
        // Cells 6, 11, and 12/13 are inaccessible so they get a dark unrendered occlusion plane behind the bars.
        drawIronCellDoor(minX = -2.40f, maxX = -0.40f, z = 10.90f, height = 2.35f, sealedDarkBehind = false) // Player Cell 1
        drawIronCellDoor(minX = -4.60f, maxX = -3.10f, z = 7.87f, height = 2.35f, sealedDarkBehind = true, darkBehindZ = 8.18f) // Cell 6
        drawIronCellDoor(minX = -4.60f, maxX = -3.10f, z = 4.32f, height = 2.35f, sealedDarkBehind = true, darkBehindZ = 4.02f) // Cell 11
        drawIronCellDoor(minX = -1.60f, maxX = -0.10f, z = 4.32f, height = 2.35f, sealedDarkBehind = true, darkBehindZ = 4.02f) // Cell 12/13
    }

    private fun drawIronCellDoor(
        minX: Float,
        maxX: Float,
        z: Float,
        height: Float,
        sealedDarkBehind: Boolean,
        darkBehindZ: Float = z
    ) {
        val cx = (minX + maxX) * 0.5f
        val width = maxX - minX
        if (sealedDarkBehind) {
            drawLitBox(cx, height * 0.5f, darkBehindZ, width + 0.04f, height + 0.04f, 0.06f, 0, sewerShaftColor)
        }
        var bx = minX + 0.14f
        while (bx <= maxX - 0.12f) {
            drawLitBox(bx, height * 0.5f, z, 0.055f, height, 0.055f, 0, ironPortcullisColor)
            bx += 0.24f
        }
        for (by in cellDoorBarYs) {
            drawLitBox(cx, by, z, width, 0.065f, 0.08f, 0, ironPortcullisColor)
        }
        // Forged iron lock box on the right stile
        drawLitBox(maxX - 0.16f, 1.12f, z, 0.18f, 0.24f, 0.12f, 0, brazierIronColor)
    }

    private fun drawBreakableWallDetails() {
        val cx = 1.00f
        val cz = 10.90f
        if (!engine.breakableWallBroken) {
            // Subtle weathered stone hairline fractures on both faces so the breakable panel blends naturally with surrounding walls
            for (sideZ in breakableSideOffsets) {
                val z = cz + sideZ
                drawLitBoxRotated(cx - 0.16f, 1.56f, z, 0.022f, 0.78f, 0.014f, 0f, 0f, 20f, 0, breakableCrackColor)
                drawLitBoxRotated(cx + 0.04f, 1.06f, z, 0.024f, 0.72f, 0.014f, 0f, 0f, -24f, 0, breakableCrackColor)
                drawLitBoxRotated(cx - 0.12f, 0.58f, z, 0.020f, 0.58f, 0.014f, 0f, 0f, 16f, 0, breakableCrackColor)
                drawLitBoxRotated(cx + 0.30f, 1.48f, z, 0.016f, 0.62f, 0.012f, 0f, 0f, -36f, 0, breakableCrackColor)
                drawLitBoxRotated(cx - 0.40f, 1.16f, z, 0.016f, 0.54f, 0.012f, 0f, 0f, -32f, 0, breakableCrackColor)
                drawLitBoxRotated(cx + 0.28f, 0.76f, z, 0.016f, 0.46f, 0.012f, 0f, 0f, 30f, 0, breakableCrackColor)
            }
            // Crisp brass lock-on diamond reticle when player targets the breakable wall for a Kick
            if (engine.lockedOnBreakableWall) {
                val targetZ = if (engine.playerPos.z >= cz) cz + 0.33f else cz - 0.33f
                val pulse = 0.85f + 0.15f * sin(engine.worldTime * 6.0f)
                tmpPulseEmissive[0] = 0.85f * pulse
                tmpPulseEmissive[1] = 0.62f * pulse
                tmpPulseEmissive[2] = 0.22f * pulse
                val sz = 0.24f * pulse
                drawLitBoxRotated(cx, 1.18f, targetZ, sz, sz, 0.02f, 0f, 0f, 45f, 0, prisonKeyGoldColor)
                drawLitBoxRotated(cx, 1.18f, targetZ + (if (engine.playerPos.z >= cz) 0.01f else -0.01f), sz * 0.62f, sz * 0.62f, 0.02f, 0f, 0f, 45f, 0, breakableCrackColor)
                drawLitBox(cx, 1.18f, targetZ, 0.04f, 0.04f, 0.03f, 0, prisonKeyGoldColor, 1f, 1f, tmpPulseEmissive)
            }
        } else {
            // Scattered fallen stone rubble bricks matching the regular wall texture
            for (r in breakableRubbleBoxes) {
                drawLitBoxRotated(r[0], r[1], r[2], r[3], r[4], r[5], 0f, r[6], 0f, textures.stoneWallTex, greyWallColor)
            }
            if (engine.breakableWallDustTimer > 0f) {
                val f = (engine.breakableWallDustTimer / 1.05f).coerceIn(0f, 1f)
                val r = 0.55f + (1f - f) * 1.15f
                drawLitSphere(cx, 0.65f + (1f - f) * 0.45f, cz, r, r * 0.72f, r, tmpDustColor)
            }
        }
    }

    private fun drawGuardRoomDetails() {
        // Maps / blueprint paper sheets on the central Guard Room table
        drawLitBoxRotated(6.58f, 0.855f, 4.42f, 0.62f, 0.02f, 0.44f, 0f, 11f, 0f, 0, parchmentColor)
        drawLitBoxRotated(6.95f, 0.86f, 4.58f, 0.32f, 0.02f, 0.26f, 0f, -14f, 0f, 0, parchmentColor)

        // Barred window between Guard Room and Courtyard (X: 5.8..8.1, Z: 1.0, Y: 1.05..2.25)
        var wx = 6.08f
        while (wx <= 7.88f) {
            drawLitBox(wx, 1.65f, 1.00f, 0.055f, 1.22f, 0.055f, 0, ironPortcullisColor)
            wx += 0.36f
        }
        drawLitBox(6.95f, 1.65f, 1.00f, 2.30f, 0.055f, 0.07f, 0, ironPortcullisColor)

        // Guard Room doorway stone surround framing (X: 3.9, Z: 5.1..7.3)
        drawLitBox(3.90f, 1.18f, 5.10f, 0.66f, 2.36f, 0.14f, textures.stoneWallTex, stoneCapColor)
        drawLitBox(3.90f, 1.18f, 7.30f, 0.66f, 2.36f, 0.14f, textures.stoneWallTex, stoneCapColor)

        // Spinning golden PRISON KEYS hovering above East pedestal until collected
        if (!engine.hasPrisonKeys) {
            val kPos = LevelData.PRISON_KEYS_POS
            val t = engine.worldTime
            val bobY = kPos.y + 0.10f * sin(t * 3.1f)
            val spinYaw = (t * 82f) % 360f
            val pulse = 0.72f + 0.28f * sin(t * 5.0f)
            tmpPulseEmissive[0] = prisonKeyEmissive[0] * pulse
            tmpPulseEmissive[1] = prisonKeyEmissive[1] * pulse
            tmpPulseEmissive[2] = prisonKeyEmissive[2] * pulse
            // Sculpted key: bow ring + long shaft + dual key teeth
            drawLitBoxRotated(kPos.x, bobY + 0.16f, kPos.z, 0.22f, 0.22f, 0.055f, 0f, spinYaw, 0f, 0, prisonKeyGoldColor)
            drawLitBoxRotated(kPos.x, bobY - 0.05f, kPos.z, 0.065f, 0.34f, 0.055f, 0f, spinYaw, 0f, 0, prisonKeyGoldColor)
            drawLitBoxRotated(kPos.x + 0.06f * kotlin.math.cos(spinYaw * 0.01745f), bobY - 0.16f, kPos.z - 0.06f * kotlin.math.sin(spinYaw * 0.01745f), 0.12f, 0.06f, 0.05f, 0f, spinYaw, 0f, 0, prisonKeyGoldColor)
            // Soft golden beacon halo pedestal ring
            drawLitBox(kPos.x, 0.84f, kPos.z, 0.56f, 0.04f, 0.56f, 0, prisonKeyGoldColor, 1f, 1f, tmpPulseEmissive)
        }
    }

    private fun drawWatchtowerDetails() {
        // Watchtower corner bounds: X [10.6, 14.8], Z [-18.2, -13.8], maxY = 5.40f
        val topY = 5.66f
        for (ox in watchtowerCrenelXs) {
            drawLitBox(ox, topY, -14.02f, 0.54f, 0.54f, 0.44f, textures.stoneWallTex, stoneCapColor, 0.6f, 0.6f)
            drawLitBox(ox, topY, -17.98f, 0.54f, 0.54f, 0.44f, textures.stoneWallTex, stoneCapColor, 0.6f, 0.6f)
        }
        for (oz in watchtowerCrenelZs) {
            drawLitBox(10.82f, topY, oz, 0.44f, 0.54f, 0.54f, textures.stoneWallTex, stoneCapColor, 0.6f, 0.6f)
            drawLitBox(14.58f, topY, oz, 0.44f, 0.54f, 0.54f, textures.stoneWallTex, stoneCapColor, 0.6f, 0.6f)
        }
        drawLitBox(12.70f, 5.44f, -16.00f, 3.80f, 0.10f, 3.80f, textures.woodBridgeTex, woodScaffoldColor, 2.8f, 2.8f)

        // Recessed south wooden door base facing into the watchtower blindspot
        drawLitBox(11.65f, 1.05f, -13.77f, 1.25f, 2.10f, 0.08f, textures.woodBridgeTex, woodFenceColor)
    }

    private fun drawEscapeSewerAndGate() {
        // Ruined Castle Escape Arena props: crenellated tower, timber scaffold, & leaning planks
        val escTopY = 5.46f
        for (ox in escCrenelXs) {
            drawLitBox(ox, escTopY, -9.02f, 0.52f, 0.52f, 0.42f, textures.stoneWallTex, stoneCapColor, 0.6f, 0.6f)
            drawLitBox(ox, escTopY, -12.58f, 0.52f, 0.52f, 0.42f, textures.stoneWallTex, stoneCapColor, 0.6f, 0.6f)
        }
        for (oz in escCrenelZs) {
            drawLitBox(-18.18f, escTopY, oz, 0.42f, 0.52f, 0.52f, textures.stoneWallTex, stoneCapColor, 0.6f, 0.6f)
            drawLitBox(-14.62f, escTopY, oz, 0.42f, 0.52f, 0.52f, textures.stoneWallTex, stoneCapColor, 0.6f, 0.6f)
        }
        drawLitBox(-16.40f, 5.24f, -10.80f, 3.60f, 0.10f, 3.60f, textures.woodBridgeTex, woodScaffoldColor, 2.6f, 2.6f)
        drawLitBox(-17.10f, 1.05f, -8.77f, 1.15f, 2.10f, 0.08f, textures.woodBridgeTex, woodFenceColor)

        // Timber scaffold support posts & cross-bracing under esc_scaffold_deck (X: -14.4..-11.9, Z: -12.4..-9.4)
        for (px in escScaffoldPostXs) {
            for (pz in escScaffoldPostZs) {
                drawLitBox(px, 1.45f, pz, 0.18f, 2.90f, 0.18f, textures.woodBridgeTex, woodScaffoldColor, 0.5f, 2.2f)
            }
        }
        // Horizontal beams & diagonal X-braces
        drawLitBox(-13.15f, 1.50f, -9.58f, 2.16f, 0.12f, 0.12f, textures.woodBridgeTex, woodFenceColor)
        drawLitBoxRotated(-13.15f, 1.45f, -9.58f, 0.11f, 3.20f, 0.11f, 0f, 0f, 36f, textures.woodBridgeTex, woodFenceColor)
        drawLitBoxRotated(-13.15f, 1.45f, -9.58f, 0.11f, 3.20f, 0.11f, 0f, 0f, -36f, textures.woodBridgeTex, woodFenceColor)
        drawLitBoxRotated(-12.08f, 1.45f, -10.90f, 0.11f, 3.45f, 0.11f, 40f, 0f, 0f, textures.woodBridgeTex, woodFenceColor)
        drawLitBox(-13.15f, 3.48f, -12.30f, 2.40f, 0.10f, 0.10f, textures.woodBridgeTex, woodFenceColor)

        // Leaning wooden planks against the west ruined wall near the escape trap
        drawLitBoxRotated(-22.62f, 1.05f, -8.85f, 0.10f, 2.25f, 0.42f, 0f, 0f, 18f, textures.woodBridgeTex, woodScaffoldColor)
        drawLitBoxRotated(-22.62f, 0.98f, -9.48f, 0.10f, 2.08f, 0.36f, 0f, 0f, 21f, textures.woodBridgeTex, woodFenceColor)

        // Circular recessed EXIT / SEWER GRATE in center of chamber floor
        val ex = LevelData.SEWER_EXIT_POS.x
        val ez = LevelData.SEWER_EXIT_POS.z
        val ready = engine.hasPrisonKeys
        val pulse = 0.65f + 0.35f * sin(engine.worldTime * 3.8f)
        val glowCol = if (ready) sewerGlowReadyColor else sewerGlowLockedColor
        val glowBase = if (ready) sewerGlowReadyEmissive else sewerGlowLockedEmissive
        tmpPulseEmissive[0] = glowBase[0] * pulse
        tmpPulseEmissive[1] = glowBase[1] * pulse
        tmpPulseEmissive[2] = glowBase[2] * pulse
        // Outer glowing status rim + dark shaft pit
        drawLitCylinder(ex, 0.025f, ez, 2.28f, 0.03f, 2.28f, glowCol, tmpPulseEmissive)
        drawLitCylinder(ex, 0.035f, ez, 1.98f, 0.03f, 1.98f, sewerShaftColor, zeroEmissive)
        // Heavy iron grate crossbars over the sewer shaft
        for (off in sewerBarOffsets) {
            val len = 1.84f * kotlin.math.sqrt((1f - (off * off) / 0.96f).coerceAtLeast(0.15f))
            drawLitBox(ex + off, 0.055f, ez, 0.07f, 0.04f, len, 0, ironPortcullisColor)
        }
        drawLitBox(ex, 0.06f, ez - 0.32f, 1.80f, 0.035f, 0.07f, 0, ironPortcullisColor)
        drawLitBox(ex, 0.06f, ez + 0.32f, 1.80f, 0.035f, 0.07f, 0, ironPortcullisColor)
    }

    private fun drawLitCylinder(cx: Float, cy: Float, cz: Float, sx: Float, sy: Float, sz: Float, color: FloatArray, emissive: FloatArray) {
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
        GLES20.glUniform3fv(shaders.litEmissiveLoc, 1, emissive, 0)
        cylMesh.drawLit(shaders)
    }

    private fun drawCornerBushes() {
        val t = engine.worldTime
        // Bush shrubs rendered directly from LevelData.grassPatches
        for (i in LevelData.grassPatches.indices) {
            val gp = LevelData.grassPatches[i]
            val x = gp.cx
            val z = gp.cz
            val rad = gp.radius * 0.72f
            val y = 0.28f
            drawLitSphere(x, y, z, rad * 1.12f, rad * 0.70f, rad * 1.02f, bushDarkColor)
            drawLitSphere(x - rad * 0.40f, y + rad * 0.12f, z + rad * 0.16f, rad * 0.70f, rad * 0.58f, rad * 0.66f, bushMidColor)
            drawLitSphere(x + rad * 0.36f, y + rad * 0.16f, z - rad * 0.14f, rad * 0.64f, rad * 0.52f, rad * 0.60f, bushLightColor)
        }

        // Batched tall grass blades (3 draw calls total!) with ground-pinned Y-shear wind sway
        GLES20.glUniform1f(shaders.litUseTexLoc, 0f)
        GLES20.glUniform2f(shaders.litUvScaleLoc, 1f, 1f)
        GLES20.glUniform3fv(shaders.litEmissiveLoc, 1, zeroEmissive, 0)
        drawBatchedGrassLayer(grassDarkMesh, tallGrassDarkColor, sin(t * 1.8f) * 0.08f, cos(t * 1.3f) * 0.05f)
        drawBatchedGrassLayer(grassMidMesh, tallGrassMidColor, sin(t * 2.1f + 0.9f) * 0.10f, cos(t * 1.6f + 0.5f) * 0.06f)
        drawBatchedGrassLayer(grassTipMesh, tallGrassTipColor, sin(t * 2.4f + 1.8f) * 0.12f, cos(t * 1.9f + 1.2f) * 0.07f)
    }

    private fun drawBatchedGrassLayer(mesh: GlMesh, color: FloatArray, shearX: Float, shearZ: Float) {
        modelMat[0] = 1f; modelMat[1] = 0f; modelMat[2] = 0f; modelMat[3] = 0f
        modelMat[4] = shearX; modelMat[5] = 1f; modelMat[6] = shearZ; modelMat[7] = 0f
        modelMat[8] = 0f; modelMat[9] = 0f; modelMat[10] = 1f; modelMat[11] = 0f
        modelMat[12] = 0f; modelMat[13] = 0f; modelMat[14] = 0f; modelMat[15] = 1f
        Matrix.multiplyMM(mvpMat, 0, vpMat, 0, modelMat, 0)
        GLES20.glUniformMatrix4fv(shaders.litMvpLoc, 1, false, mvpMat, 0)
        GLES20.glUniformMatrix4fv(shaders.litModelLoc, 1, false, modelMat, 0)
        GLES20.glUniform4fv(shaders.litColorLoc, 1, color, 0)
        mesh.drawLit(shaders)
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
        val t = engine.worldTime
        for (br in LevelData.braziers) {
            val pulse = 0.88f + 0.16f * sin(t * 5.2f + br.phaseOffset) + 0.08f * sin(t * 11.7f + br.phaseOffset * 2.1f)
            // Carved dark stone plinth + pedestal cap
            drawLitBox(br.x, br.y - 0.62f, br.z, 0.36f, 0.86f, 0.36f, textures.stoneWallTex, darkGreyWallColor, 1f, 1.4f)
            drawLitBox(br.x, br.y - 0.15f, br.z, 0.45f, 0.10f, 0.45f, textures.stoneWallTex, darkGreyWallColor, 1f, 0.4f)

            // Forged iron bowl support stem & 4 cross ribs
            GLES20.glUniform1f(shaders.litSpecularLoc, 0.42f)
            drawLitBox(br.x, br.y - 0.04f, br.z, 0.18f, 0.14f, 0.18f, 0, brazierIronColor)
            drawLitBoxRotated(br.x, br.y + 0.04f, br.z, 0.56f, 0.045f, 0.055f, 0f, 45f, 0f, 0, brazierIronColor)
            drawLitBoxRotated(br.x, br.y + 0.04f, br.z, 0.56f, 0.045f, 0.055f, 0f, -45f, 0f, 0, brazierIronColor)

            // Sculpted flared forged-iron brazier bowl
            Matrix.setIdentityM(modelMat, 0)
            Matrix.translateM(modelMat, 0, br.x, br.y + 0.08f, br.z)
            Matrix.multiplyMM(mvpMat, 0, vpMat, 0, modelMat, 0)
            GLES20.glUniformMatrix4fv(shaders.litMvpLoc, 1, false, mvpMat, 0)
            GLES20.glUniformMatrix4fv(shaders.litModelLoc, 1, false, modelMat, 0)
            GLES20.glUniform4fv(shaders.litColorLoc, 1, brazierIronColor, 0)
            GLES20.glUniform1f(shaders.litUseTexLoc, 0f)
            GLES20.glUniform2f(shaders.litUvScaleLoc, 1f, 1f)
            GLES20.glUniform3fv(shaders.litEmissiveLoc, 1, zeroEmissive, 0)
            shaders.setCullFace(false)
            brazierBowlMesh.drawLit(shaders)
            shaders.setCullFace(true)
            GLES20.glUniform1f(shaders.litSpecularLoc, 0.04f)

            // Glowing bed of hot coals seated inside the iron bowl
            coalEmissive[0] = (0.96f * pulse).coerceAtMost(1.25f)
            coalEmissive[1] = (0.30f * pulse).coerceAtMost(0.45f)
            coalEmissive[2] = 0.03f
            modelMat[0] = 0.28f; modelMat[1] = 0f; modelMat[2] = 0f; modelMat[3] = 0f
            modelMat[4] = 0f; modelMat[5] = 0.075f; modelMat[6] = 0f; modelMat[7] = 0f
            modelMat[8] = 0f; modelMat[9] = 0f; modelMat[10] = 0.28f; modelMat[11] = 0f
            modelMat[12] = br.x; modelMat[13] = br.y + 0.22f; modelMat[14] = br.z; modelMat[15] = 1f
            Matrix.multiplyMM(mvpMat, 0, vpMat, 0, modelMat, 0)
            GLES20.glUniformMatrix4fv(shaders.litMvpLoc, 1, false, mvpMat, 0)
            GLES20.glUniformMatrix4fv(shaders.litModelLoc, 1, false, modelMat, 0)
            GLES20.glUniform4fv(shaders.litColorLoc, 1, coalColor, 0)
            GLES20.glUniform1f(shaders.litUseTexLoc, 0f)
            GLES20.glUniform3fv(shaders.litEmissiveLoc, 1, coalEmissive, 0)
            lowSphereMesh.drawLit(shaders)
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
                if (g.fallState == GuardFallState.STANDING) {
                    modelMat[0] = 1.15f; modelMat[1] = 0f; modelMat[2] = 0f; modelMat[3] = 0f
                    modelMat[4] = 0f; modelMat[5] = 1f; modelMat[6] = 0f; modelMat[7] = 0f
                    modelMat[8] = 0f; modelMat[9] = 0f; modelMat[10] = 1.15f; modelMat[11] = 0f
                    modelMat[12] = g.pos.x; modelMat[13] = g.pos.y + 0.026f; modelMat[14] = g.pos.z; modelMat[15] = 1f
                } else {
                    val flat = if (g.fallState == GuardFallState.SWEPT_FALLING) g.fallAnimProgress
                        else if (g.fallState == GuardFallState.GETTING_UP) 1f - g.fallAnimProgress
                        else 1f
                    Matrix.setIdentityM(modelMat, 0)
                    Matrix.translateM(modelMat, 0, g.pos.x - sinDeg(g.yawDeg) * flat * 0.62f, g.pos.y + 0.026f, g.pos.z - cosDeg(g.yawDeg) * flat * 0.62f)
                    Matrix.rotateM(modelMat, 0, g.yawDeg, 0f, 1f, 0f)
                    Matrix.scaleM(modelMat, 0, 1.15f + flat * 0.30f, 1f, 1.15f + flat * 1.15f)
                }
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
        Matrix.setIdentityM(modelMat, 0)
        GLES20.glUniformMatrix4fv(shaders.unlitMvpLoc, 1, false, vpMat, 0)

        val camX = engine.camPos.x
        val camZ = engine.camPos.z
        for (g in engine.guards) {
            if (g.fallState != GuardFallState.STANDING) continue
            val gdx = g.pos.x - camX
            val gdz = g.pos.z - camZ
            if (gdx * gdx + gdz * gdz > 28f * 28f) continue
            val alpha = 0.055f + g.alertLevel * 0.105f
            when {
                g.alertLevel >= 0.8f -> GLES20.glUniform4f(shaders.unlitColorLoc, 0.92f, 0.28f, 0.22f, alpha)
                g.alertLevel >= 0.18f -> GLES20.glUniform4f(shaders.unlitColorLoc, 0.94f, 0.68f, 0.22f, alpha)
                else -> GLES20.glUniform4f(shaders.unlitColorLoc, 0.96f, 0.88f, 0.58f, alpha)
            }

            val ox = g.pos.x
            val oy = g.pos.y + 0.045f
            val oz = g.pos.z
            val rayY = g.pos.y + 0.92f
            val maxR = g.def.viewDistance
            val halfAng = g.def.viewHalfAngleDeg

            // Vertex 0: guard center
            wallConeFloats[0] = ox; wallConeFloats[1] = oy; wallConeFloats[2] = oz
            wallConeFloats[3] = 0f; wallConeFloats[4] = 1f; wallConeFloats[5] = 0f
            wallConeFloats[6] = 0.5f; wallConeFloats[7] = 0f

            for (i in 0..wallConeSpokes) {
                val frac = i.toFloat() / wallConeSpokes.toFloat()
                val angDeg = g.yawDeg - halfAng + frac * (halfAng * 2f)
                val dx = sinDeg(angDeg)
                val dz = cosDeg(angDeg)
                var dist = maxR
                // Clip spoke strictly against pre-filtered solid occluder walls & furniture
                for (bi in visionOccluderBlocks.indices) {
                    val block = visionOccluderBlocks[bi]
                    if (block.breakable && engine.breakableWallBroken) continue
                    val b = block.bounds
                    val hit = b.rayIntersectF(ox, rayY, oz, dx, 0f, dz, dist)
                    if (hit >= 0f && hit < dist) {
                        dist = hit
                    }
                }
                // Clip against brazier pedestals
                for (ci in LevelData.brazierColliders.indices) {
                    val b = LevelData.brazierColliders[ci]
                    if (b.minY > rayY || b.maxY < g.pos.y + 0.45f) continue
                    val hit = b.rayIntersectF(ox, rayY, oz, dx, 0f, dz, dist)
                    if (hit >= 0f && hit < dist) {
                        dist = hit
                    }
                }
                // Clip against active dust smoke clouds (2D XZ ray-circle)
                for (di in engine.dustClouds.indices) {
                    val cloud = engine.dustClouds[di]
                    if (cloud.alpha < 0.25f) continue
                    val ocX = ox - cloud.center.x
                    val ocZ = oz - cloud.center.z
                    val rad = cloud.radius * 0.92f
                    val cVal = ocX * ocX + ocZ * ocZ - rad * rad
                    if (cVal <= 0f) {
                        if (0.65f < dist) dist = 0.65f
                    } else {
                        val bDot = ocX * dx + ocZ * dz
                        val disc = bDot * bDot - cVal
                        if (disc >= 0f) {
                            val hit = -bDot - kotlin.math.sqrt(disc)
                            if (hit >= 0f && hit < dist) {
                                dist = hit
                            }
                        }
                    }
                }
                val base = (i + 1) * 8
                wallConeFloats[base] = ox + dx * dist
                wallConeFloats[base + 1] = oy
                wallConeFloats[base + 2] = oz + dz * dist
                wallConeFloats[base + 3] = 0f
                wallConeFloats[base + 4] = 1f
                wallConeFloats[base + 5] = 0f
                wallConeFloats[base + 6] = frac
                wallConeFloats[base + 7] = 1f
            }

            wallConeBuffer.position(0)
            wallConeBuffer.put(wallConeFloats)
            wallConeBuffer.position(0)
            GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, wallConeVbo)
            GLES20.glBufferSubData(GLES20.GL_ARRAY_BUFFER, 0, wallConeFloats.size * 4, wallConeBuffer)
            GLES20.glVertexAttribPointer(shaders.unlitPosLoc, 3, GLES20.GL_FLOAT, false, 32, 0)
            GLES20.glVertexAttribPointer(shaders.unlitUvLoc, 2, GLES20.GL_FLOAT, false, 32, 24)
            GLES20.glDrawArrays(GLES20.GL_TRIANGLE_FAN, 0, wallConeSpokes + 2)
        }
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
        // Re-sync shader VBO cache after direct dynamic fan draw
        shaders.useLit()
        shaders.useUnlit()
    }

    private fun drawBrazierFlames() {
        val t = engine.worldTime
        shaders.useUnlit()

        // 1. Warm amber light pool on ground around each brazier base
        shaders.bindTexture0(textures.shadowTex)
        GLES20.glUniform1f(shaders.unlitUseTexLoc, 1f)
        for (br in LevelData.braziers) {
            val flicker = 0.90f + 0.12f * sin(t * 7.8f + br.phaseOffset)
            GLES20.glUniform4f(shaders.unlitColorLoc, 1.0f, 0.46f, 0.12f, 0.24f * flicker)
            val glowSize = 3.2f * flicker
            modelMat[0] = glowSize; modelMat[1] = 0f; modelMat[2] = 0f; modelMat[3] = 0f
            modelMat[4] = 0f; modelMat[5] = 1f; modelMat[6] = 0f; modelMat[7] = 0f
            modelMat[8] = 0f; modelMat[9] = 0f; modelMat[10] = glowSize; modelMat[11] = 0f
            modelMat[12] = br.x; modelMat[13] = (br.y - 1.025f).coerceAtLeast(0.025f); modelMat[14] = br.z; modelMat[15] = 1f
            Matrix.multiplyMM(mvpMat, 0, vpMat, 0, modelMat, 0)
            GLES20.glUniformMatrix4fv(shaders.unlitMvpLoc, 1, false, mvpMat, 0)
            quadMesh.drawUnlit(shaders)
        }

        // 2. Additive multi-tongue volumetric flames, ambient glow halo & rising sparks
        GLES20.glUniform1f(shaders.unlitUseTexLoc, 0f)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE)

        for (br in LevelData.braziers) {
            val ph = br.phaseOffset
            val fireY = br.y + 0.23f
            val basePulse = 1.0f + 0.10f * sin(t * 9.5f + ph) + 0.06f * cos(t * 15.2f + ph * 1.7f)

            // Soft additive outer fire glow sphere
            GLES20.glUniform4f(shaders.unlitColorLoc, 1.0f, 0.36f, 0.06f, 0.18f * basePulse)
            modelMat[0] = 0.44f * basePulse; modelMat[1] = 0f; modelMat[2] = 0f; modelMat[3] = 0f
            modelMat[4] = 0f; modelMat[5] = 0.48f * basePulse; modelMat[6] = 0f; modelMat[7] = 0f
            modelMat[8] = 0f; modelMat[9] = 0f; modelMat[10] = 0.44f * basePulse; modelMat[11] = 0f
            modelMat[12] = br.x; modelMat[13] = fireY + 0.22f; modelMat[14] = br.z; modelMat[15] = 1f
            Matrix.multiplyMM(mvpMat, 0, vpMat, 0, modelMat, 0)
            GLES20.glUniformMatrix4fv(shaders.unlitMvpLoc, 1, false, mvpMat, 0)
            lowSphereMesh.drawUnlit(shaders)

            // 4 Outer deep orange-crimson flame tongues licking upward around bowl rim
            for (i in 0 until 4) {
                val fi = i.toFloat()
                val ringAng = fi * (Math.PI.toFloat() * 0.5f) + ph * 0.8f + sin(t * 2.2f + fi) * 0.22f
                val rad = 0.115f
                val sway = sin(t * (7.2f + fi * 1.1f) + ph + fi * 1.7f)
                val flickH = (0.44f + 0.13f * sin(t * 10.4f + fi * 2.3f + ph)) * basePulse
                val flickW = 0.32f + 0.05f * cos(t * 8.1f + fi * 1.4f)
                GLES20.glUniform4f(shaders.unlitColorLoc, 1.0f, 0.32f + (i % 2) * 0.08f, 0.05f, 0.72f)
                Matrix.setIdentityM(modelMat, 0)
                Matrix.translateM(modelMat, 0, br.x + cos(ringAng) * rad, fireY - 0.01f, br.z + sin(ringAng) * rad)
                Matrix.rotateM(modelMat, 0, (ringAng * 180f / Math.PI.toFloat()) + t * 24f, 0f, 1f, 0f)
                Matrix.rotateM(modelMat, 0, 10f + sway * 11f, 0f, 0f, 1f)
                Matrix.rotateM(modelMat, 0, sway * 7f, 1f, 0f, 0f)
                Matrix.scaleM(modelMat, 0, flickW, flickH, flickW)
                Matrix.multiplyMM(mvpMat, 0, vpMat, 0, modelMat, 0)
                GLES20.glUniformMatrix4fv(shaders.unlitMvpLoc, 1, false, mvpMat, 0)
                flameTongueMesh.drawUnlit(shaders)
            }

            // 2 Tall central amber-gold swirling main flames
            for (j in 0 until 2) {
                val fj = j.toFloat()
                val flickH = (0.64f + 0.16f * sin(t * (11.5f + fj * 2.3f) + ph + fj * 2.1f)) * basePulse
                val flickW = 0.38f - fj * 0.05f
                val swayX = sin(t * (6.8f + fj * 1.7f) + ph) * 10f
                val swayZ = cos(t * (7.9f + fj * 1.3f) + ph) * 9f
                GLES20.glUniform4f(shaders.unlitColorLoc, 1.0f, 0.62f + fj * 0.14f, 0.14f, 0.84f)
                Matrix.setIdentityM(modelMat, 0)
                Matrix.translateM(modelMat, 0, br.x + (j - 0.5f) * 0.03f, fireY, br.z + (0.5f - j) * 0.03f)
                Matrix.rotateM(modelMat, 0, fj * 115f - t * (32f + fj * 14f), 0f, 1f, 0f)
                Matrix.rotateM(modelMat, 0, swayX, 0f, 0f, 1f)
                Matrix.rotateM(modelMat, 0, swayZ, 1f, 0f, 0f)
                Matrix.scaleM(modelMat, 0, flickW, flickH, flickW)
                Matrix.multiplyMM(mvpMat, 0, vpMat, 0, modelMat, 0)
                GLES20.glUniformMatrix4fv(shaders.unlitMvpLoc, 1, false, mvpMat, 0)
                flameTongueMesh.drawUnlit(shaders)
            }

            // 1 Incandescent yellow-white inner core tongue
            val coreH = (0.40f + 0.09f * cos(t * 14.2f + ph)) * basePulse
            GLES20.glUniform4f(shaders.unlitColorLoc, 1.0f, 0.94f, 0.58f, 0.94f)
            Matrix.setIdentityM(modelMat, 0)
            Matrix.translateM(modelMat, 0, br.x, fireY + 0.01f, br.z)
            Matrix.rotateM(modelMat, 0, t * 48f, 0f, 1f, 0f)
            Matrix.rotateM(modelMat, 0, sin(t * 9.8f + ph) * 6f, 1f, 0f, 0f)
            Matrix.scaleM(modelMat, 0, 0.25f, coreH, 0.25f)
            Matrix.multiplyMM(mvpMat, 0, vpMat, 0, modelMat, 0)
            GLES20.glUniformMatrix4fv(shaders.unlitMvpLoc, 1, false, mvpMat, 0)
            flameTongueMesh.drawUnlit(shaders)

            // 6 Rising spiraling hot embers / sparks above the flame
            for (k in 0 until 6) {
                val fk = k.toFloat()
                val rawLife = (t * (0.68f + (k % 3) * 0.14f) + ph * 0.31f + fk / 6f)
                val life = rawLife - kotlin.math.floor(rawLife)
                val spiralAng = fk * 1.15f + life * 4.8f + t * 1.4f
                val driftR = 0.06f + sin(life * Math.PI.toFloat()) * 0.15f
                val sx = br.x + cos(spiralAng) * driftR
                val sz = br.z + sin(spiralAng) * driftR
                val sy = fireY + 0.16f + life * 1.12f
                val alpha = ((1f - life) * 1.25f).coerceIn(0f, 1f) * 0.88f
                val szSpark = 0.018f * (1f - life * 0.45f)
                GLES20.glUniform4f(shaders.unlitColorLoc, 1.0f, 0.72f - life * 0.32f, 0.20f, alpha)
                modelMat[0] = szSpark; modelMat[1] = 0f; modelMat[2] = 0f; modelMat[3] = 0f
                modelMat[4] = 0f; modelMat[5] = szSpark * 1.6f; modelMat[6] = 0f; modelMat[7] = 0f
                modelMat[8] = 0f; modelMat[9] = 0f; modelMat[10] = szSpark; modelMat[11] = 0f
                modelMat[12] = sx; modelMat[13] = sy; modelMat[14] = sz; modelMat[15] = 1f
                Matrix.multiplyMM(mvpMat, 0, vpMat, 0, modelMat, 0)
                GLES20.glUniformMatrix4fv(shaders.unlitMvpLoc, 1, false, mvpMat, 0)
                boxMesh.drawUnlit(shaders)
            }
        }

        // Restore standard alpha blending cleanly for dust clouds & FX passes after flames
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)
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

    /** Draws a camera-facing quad billboard centered at (wx, wy, wz) with exact screen-aligned axes. */
    private fun drawBillboardQuad(
        wx: Float, wy: Float, wz: Float,
        width: Float, height: Float,
        rollDeg: Float = 0f
    ) {
        val rx = viewMat[0]; val ry = viewMat[4]; val rz = viewMat[8]
        val ux = viewMat[1]; val uy = viewMat[5]; val uz = viewMat[9]
        val fx = viewMat[2]; val fy = viewMat[6]; val fz = viewMat[10]
        val rad = degToRad(rollDeg)
        val c = kotlin.math.cos(rad)
        val s = sin(rad)
        val ax = (rx * c + ux * s) * width
        val ay = (ry * c + uy * s) * width
        val az = (rz * c + uz * s) * width
        val bx = (-rx * s + ux * c) * (-height)
        val by = (-ry * s + uy * c) * (-height)
        val bz = (-rz * s + uz * c) * (-height)
        modelMat[0] = ax; modelMat[1] = ay; modelMat[2] = az; modelMat[3] = 0f
        modelMat[4] = fx; modelMat[5] = fy; modelMat[6] = fz; modelMat[7] = 0f
        modelMat[8] = bx; modelMat[9] = by; modelMat[10] = bz; modelMat[11] = 0f
        modelMat[12] = wx; modelMat[13] = wy; modelMat[14] = wz; modelMat[15] = 1f
        Matrix.multiplyMM(mvpMat, 0, vpMat, 0, modelMat, 0)
        GLES20.glUniformMatrix4fv(shaders.unlitMvpLoc, 1, false, mvpMat, 0)
        quadMesh.drawUnlit(shaders)
    }

    private fun drawHellSweepEffects() {
        shaders.useUnlit()
        // 1. Ground lock-on ring beneath locked enemy (crimson) or sweepable guard (warm amber)
        val locked = engine.lockedGuard
        if (locked != null && engine.settings.guardsEnabled) {
            val pulse = 1.0f + sin(engine.worldTime * 7.2f) * 0.08f
            shaders.bindTexture0(textures.ringTex)
            GLES20.glUniform1f(shaders.unlitUseTexLoc, 1f)
            GLES20.glUniform4f(shaders.unlitColorLoc, 0.98f, 0.30f, 0.22f, 0.88f)
            val rad = 1.38f * pulse
            modelMat[0] = rad; modelMat[1] = 0f; modelMat[2] = 0f; modelMat[3] = 0f
            modelMat[4] = 0f; modelMat[5] = 1f; modelMat[6] = 0f; modelMat[7] = 0f
            modelMat[8] = 0f; modelMat[9] = 0f; modelMat[10] = rad; modelMat[11] = 0f
            modelMat[12] = locked.pos.x; modelMat[13] = locked.pos.y + 0.055f; modelMat[14] = locked.pos.z; modelMat[15] = 1f
            Matrix.multiplyMM(mvpMat, 0, vpMat, 0, modelMat, 0)
            GLES20.glUniformMatrix4fv(shaders.unlitMvpLoc, 1, false, mvpMat, 0)
            quadMesh.drawUnlit(shaders)
        }
        engine.sweepTargetGuard?.let { target ->
            if (target !== locked) {
                val pulse = 1.0f + sin(engine.worldTime * 8.5f) * 0.07f
                shaders.bindTexture0(textures.ringTex)
                GLES20.glUniform1f(shaders.unlitUseTexLoc, 1f)
                GLES20.glUniform4f(shaders.unlitColorLoc, 0.96f, 0.44f, 0.22f, 0.78f)
                val rad = 1.25f * pulse
                modelMat[0] = rad; modelMat[1] = 0f; modelMat[2] = 0f; modelMat[3] = 0f
                modelMat[4] = 0f; modelMat[5] = 1f; modelMat[6] = 0f; modelMat[7] = 0f
                modelMat[8] = 0f; modelMat[9] = 0f; modelMat[10] = rad; modelMat[11] = 0f
                modelMat[12] = target.pos.x; modelMat[13] = target.pos.y + 0.052f; modelMat[14] = target.pos.z; modelMat[15] = 1f
                Matrix.multiplyMM(mvpMat, 0, vpMat, 0, modelMat, 0)
                GLES20.glUniformMatrix4fv(shaders.unlitMvpLoc, 1, false, mvpMat, 0)
                quadMesh.drawUnlit(shaders)
            }
        }

        // 2. Subtle ground-hugging shadow wisp under the spinning player (toned down)
        if (engine.isHellSweeping) {
            val p = engine.hellSweepProgress.coerceIn(0f, 1f)
            val poolEnv = sin(p * Math.PI.toFloat()).coerceIn(0f, 1f)
            val poolSize = 0.95f + poolEnv * 0.65f
            shaders.bindTexture0(textures.shadowWispTex)
            GLES20.glUniform1f(shaders.unlitUseTexLoc, 1f)
            GLES20.glUniform4f(shaders.unlitColorLoc, 0.05f, 0.05f, 0.08f, 0.22f * poolEnv)
            Matrix.setIdentityM(modelMat, 0)
            Matrix.translateM(modelMat, 0, engine.playerPos.x, engine.playerPos.y + 0.036f, engine.playerPos.z)
            Matrix.rotateM(modelMat, 0, engine.playerYaw + engine.hellSweepSpinYaw * 0.6f, 0f, 1f, 0f)
            Matrix.scaleM(modelMat, 0, poolSize, 1f, poolSize)
            Matrix.multiplyMM(mvpMat, 0, vpMat, 0, modelMat, 0)
            GLES20.glUniformMatrix4fv(shaders.unlitMvpLoc, 1, false, mvpMat, 0)
            quadMesh.drawUnlit(shaders)
        }
    }

    /** Toned-down shadow wind accent matching Hell Sweep motion without obscuring combat. */
    private fun drawHellSweepShadowAtmosphere() {
        val sweeping = engine.isHellSweeping
        val p = engine.hellSweepProgress.coerceIn(0f, 1f)
        val contactTimer = engine.hellSweepContactFlashTimer
        val aftermathTimer = engine.hellSweepAftermathTimer
        if (!sweeping && contactTimer <= 0f && aftermathTimer <= 0f) return

        shaders.useUnlit()
        val px = engine.playerPos.x
        val py = engine.playerPos.y
        val pz = engine.playerPos.z
        val spinYaw = engine.playerYaw + engine.hellSweepSpinYaw

        if (sweeping) {
            // A. Soft waist-height wind ribbon
            val waistAlpha = when {
                p in 0.08f..0.36f -> sin(((p - 0.08f) / 0.28f) * Math.PI.toFloat()).coerceIn(0f, 1f) * 0.26f
                p in 0.74f..0.98f -> sin(((p - 0.74f) / 0.24f) * Math.PI.toFloat()).coerceIn(0f, 1f) * 0.16f
                else -> 0f
            }
            if (waistAlpha > 0.02f) {
                shaders.bindTexture0(textures.shadowArcTex)
                GLES20.glUniform1f(shaders.unlitUseTexLoc, 1f)
                GLES20.glUniform4f(shaders.unlitColorLoc, 0.06f, 0.06f, 0.09f, waistAlpha)
                val ws = 0.88f + (1f - waistAlpha) * 0.12f
                Matrix.setIdentityM(modelMat, 0)
                Matrix.translateM(modelMat, 0, px, py + 0.04f, pz)
                Matrix.rotateM(modelMat, 0, spinYaw + p * 260f, 0f, 1f, 0f)
                Matrix.scaleM(modelMat, 0, ws, 1.0f, ws)
                Matrix.multiplyMM(mvpMat, 0, vpMat, 0, modelMat, 0)
                GLES20.glUniformMatrix4fv(shaders.unlitMvpLoc, 1, false, mvpMat, 0)
                shadowWaistRibbon.drawUnlit(shaders)
            }

            // B. Subtle sweeping ground slash ribbon + crisp silver wind edge
            if (p in 0.18f..0.82f) {
                val u = ((p - 0.18f) / 0.64f).coerceIn(0f, 1f)
                val arcEnv = sin(u * Math.PI.toFloat()).coerceIn(0f, 1f)
                shaders.bindTexture0(textures.shadowArcTex)
                GLES20.glUniform1f(shaders.unlitUseTexLoc, 1f)

                GLES20.glUniform4f(shaders.unlitColorLoc, 0.08f, 0.09f, 0.12f, 0.32f * arcEnv)
                val rScale = 0.90f + u * 0.18f
                Matrix.setIdentityM(modelMat, 0)
                Matrix.translateM(modelMat, 0, px, py + 0.05f, pz)
                Matrix.rotateM(modelMat, 0, spinYaw + 24f, 0f, 1f, 0f)
                Matrix.scaleM(modelMat, 0, rScale, 1.0f, rScale)
                Matrix.multiplyMM(mvpMat, 0, vpMat, 0, modelMat, 0)
                GLES20.glUniformMatrix4fv(shaders.unlitMvpLoc, 1, false, mvpMat, 0)
                shadowGroundRibbon.drawUnlit(shaders)

                GLES20.glUniform4f(shaders.unlitColorLoc, 0.12f, 0.13f, 0.16f, 0.18f * arcEnv)
                Matrix.setIdentityM(modelMat, 0)
                Matrix.translateM(modelMat, 0, px, py + 0.12f, pz)
                Matrix.rotateM(modelMat, 0, spinYaw - 42f, 0f, 1f, 0f)
                Matrix.scaleM(modelMat, 0, rScale * 0.78f, 1.05f, rScale * 0.78f)
                Matrix.multiplyMM(mvpMat, 0, vpMat, 0, modelMat, 0)
                GLES20.glUniformMatrix4fv(shaders.unlitMvpLoc, 1, false, mvpMat, 0)
                shadowGroundRibbon.drawUnlit(shaders)

                GLES20.glUniform4f(shaders.unlitColorLoc, 0.78f, 0.82f, 0.90f, 0.16f * arcEnv)
                Matrix.setIdentityM(modelMat, 0)
                Matrix.translateM(modelMat, 0, px, py + 0.10f, pz)
                Matrix.rotateM(modelMat, 0, spinYaw + 32f, 0f, 1f, 0f)
                Matrix.scaleM(modelMat, 0, rScale * 0.90f, 0.65f, rScale * 0.90f)
                Matrix.multiplyMM(mvpMat, 0, vpMat, 0, modelMat, 0)
                GLES20.glUniformMatrix4fv(shaders.unlitMvpLoc, 1, false, mvpMat, 0)
                shadowGroundRibbon.drawUnlit(shaders)
            }

            // C. Light rising vortex spiral
            if (p in 0.48f..0.88f) {
                val u = ((p - 0.48f) / 0.40f).coerceIn(0f, 1f)
                val spiralEnv = sin(u * Math.PI.toFloat()).coerceIn(0f, 1f)
                shaders.bindTexture0(textures.shadowArcTex)
                GLES20.glUniform1f(shaders.unlitUseTexLoc, 1f)
                GLES20.glUniform4f(shaders.unlitColorLoc, 0.06f, 0.07f, 0.10f, 0.28f * spiralEnv)
                val sScale = 0.86f + u * 0.20f
                Matrix.setIdentityM(modelMat, 0)
                Matrix.translateM(modelMat, 0, px, py + 0.08f, pz)
                Matrix.rotateM(modelMat, 0, spinYaw + 10f, 0f, 1f, 0f)
                Matrix.rotateM(modelMat, 0, 14f, 0f, 0f, 1f)
                Matrix.scaleM(modelMat, 0, sScale, 0.90f + u * 0.22f, sScale)
                Matrix.multiplyMM(mvpMat, 0, vpMat, 0, modelMat, 0)
                GLES20.glUniformMatrix4fv(shaders.unlitMvpLoc, 1, false, mvpMat, 0)
                shadowSpiralRibbon.drawUnlit(shaders)

                GLES20.glUniform4f(shaders.unlitColorLoc, 0.10f, 0.11f, 0.14f, 0.18f * spiralEnv)
                Matrix.setIdentityM(modelMat, 0)
                Matrix.translateM(modelMat, 0, px, py + 0.18f, pz)
                Matrix.rotateM(modelMat, 0, spinYaw + 165f, 0f, 1f, 0f)
                Matrix.rotateM(modelMat, 0, -18f, 1f, 0f, 0f)
                Matrix.scaleM(modelMat, 0, sScale * 0.78f, 0.82f, sScale * 0.78f)
                Matrix.multiplyMM(mvpMat, 0, vpMat, 0, modelMat, 0)
                GLES20.glUniformMatrix4fv(shaders.unlitMvpLoc, 1, false, mvpMat, 0)
                shadowSpiralRibbon.drawUnlit(shaders)
            }

            // D. Subtle trailing wisps & flecks
            shaders.bindTexture0(textures.shadowWispTex)
            GLES20.glUniform1f(shaders.unlitUseTexLoc, 1f)
            val wispCount = 5
            val bodyEnv = when {
                p < 0.15f -> 0.45f + (p / 0.15f) * 0.35f
                p > 0.82f -> 0.80f - ((p - 0.82f) / 0.18f) * 0.42f
                else -> 0.80f
            }
            for (k in 0 until wispCount) {
                val frac = k.toFloat() / wispCount
                val ang = spinYaw + 20f - frac * 215f + engine.worldTime * 42f
                val rad = when {
                    p < 0.20f -> 0.24f + frac * 0.30f
                    p < 0.76f -> 0.40f + (k % 3) * 0.22f
                    else -> 0.26f + frac * 0.26f
                }
                val wy = py + when {
                    p < 0.18f -> 0.18f + frac * 0.72f
                    p in 0.48f..0.82f -> 0.16f + (k % 4) * 0.22f
                    else -> 0.14f + (k % 3) * 0.26f
                }
                val wSz = (0.24f + (k % 3) * 0.10f) * (0.72f + bodyEnv * 0.28f)
                val wa = bodyEnv * (0.14f + (1f - frac) * 0.14f)
                GLES20.glUniform4f(shaders.unlitColorLoc, 0.08f, 0.09f, 0.12f, wa)
                drawBillboardQuad(
                    px + sinDeg(ang) * rad,
                    wy,
                    pz + cosDeg(ang) * rad,
                    wSz, wSz * 0.86f,
                    rollDeg = k * 47f + engine.worldTime * 65f
                )
            }

            if (p in 0.20f..0.84f) {
                GLES20.glUniform1f(shaders.unlitUseTexLoc, 0f)
                GLES20.glUniform4f(shaders.unlitColorLoc, 0.08f, 0.09f, 0.12f, 0.36f * bodyEnv)
                for (s in 0 until 4) {
                    val sa = spinYaw + 28f - s * 36f
                    val sr = 0.60f + (s % 2) * 0.22f
                    val sz = 0.026f + (s % 2) * 0.014f
                    modelMat[0] = sz * 1.25f; modelMat[1] = 0f; modelMat[2] = 0f; modelMat[3] = 0f
                    modelMat[4] = 0f; modelMat[5] = sz; modelMat[6] = 0f; modelMat[7] = 0f
                    modelMat[8] = 0f; modelMat[9] = 0f; modelMat[10] = sz * 1.25f; modelMat[11] = 0f
                    modelMat[12] = px + sinDeg(sa) * sr
                    modelMat[13] = py + 0.14f + (s % 3) * 0.12f + sin(engine.worldTime * 14f + s) * 0.04f
                    modelMat[14] = pz + cosDeg(sa) * sr
                    modelMat[15] = 1f
                    Matrix.multiplyMM(mvpMat, 0, vpMat, 0, modelMat, 0)
                    GLES20.glUniformMatrix4fv(shaders.unlitMvpLoc, 1, false, mvpMat, 0)
                    lowSphereMesh.drawUnlit(shaders)
                }
            }
        }

        // E. Contact starburst (toned down)
        if (contactTimer > 0f) {
            val f = (contactTimer / 0.42f).coerceIn(0f, 1f)
            val u = 1f - f
            val c = engine.hellSweepContactPos
            shaders.bindTexture0(textures.shadowBurstTex)
            GLES20.glUniform1f(shaders.unlitUseTexLoc, 1f)
            val burstSz = 0.50f + kotlin.math.sqrt(u) * 0.80f
            GLES20.glUniform4f(shaders.unlitColorLoc, 1f, 1f, 1f, (f * 0.65f).coerceIn(0f, 1f))
            drawBillboardQuad(c.x, c.y + 0.08f, c.z, burstSz, burstSz, rollDeg = u * 28f)

            GLES20.glUniform4f(shaders.unlitColorLoc, 0.12f, 0.12f, 0.16f, f * 0.30f)
            drawBillboardQuad(c.x, c.y + 0.06f, c.z, burstSz * 1.15f, burstSz * 1.15f, rollDeg = -22f - u * 18f)

            if (f > 0.62f) {
                val coreA = ((f - 0.62f) / 0.38f).coerceIn(0f, 1f)
                GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE)
                GLES20.glUniform1f(shaders.unlitUseTexLoc, 0f)
                val coreD = 0.18f + (1f - coreA) * 0.24f
                GLES20.glUniform4f(shaders.unlitColorLoc, 0.90f, 0.94f, 1.0f, 0.52f * coreA)
                modelMat[0] = coreD; modelMat[1] = 0f; modelMat[2] = 0f; modelMat[3] = 0f
                modelMat[4] = 0f; modelMat[5] = coreD; modelMat[6] = 0f; modelMat[7] = 0f
                modelMat[8] = 0f; modelMat[9] = 0f; modelMat[10] = coreD; modelMat[11] = 0f
                modelMat[12] = c.x; modelMat[13] = c.y + 0.06f; modelMat[14] = c.z; modelMat[15] = 1f
                Matrix.multiplyMM(mvpMat, 0, vpMat, 0, modelMat, 0)
                GLES20.glUniformMatrix4fv(shaders.unlitMvpLoc, 1, false, mvpMat, 0)
                lowSphereMesh.drawUnlit(shaders)
                GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)
            }

            GLES20.glUniform1f(shaders.unlitUseTexLoc, 0f)
            GLES20.glUniform4f(shaders.unlitColorLoc, 0.08f, 0.09f, 0.12f, 0.48f * f)
            for (d in 0 until 5) {
                val ang = d * 72f + 12f
                val dist = 0.14f + u * 0.72f
                val lift = 0.08f + sin(u * Math.PI.toFloat()) * (0.22f + (d % 3) * 0.08f)
                val sz = 0.028f + (1f - u) * 0.016f
                modelMat[0] = sz; modelMat[1] = 0f; modelMat[2] = 0f; modelMat[3] = 0f
                modelMat[4] = 0f; modelMat[5] = sz; modelMat[6] = 0f; modelMat[7] = 0f
                modelMat[8] = 0f; modelMat[9] = 0f; modelMat[10] = sz; modelMat[11] = 0f
                modelMat[12] = c.x + sinDeg(ang) * dist
                modelMat[13] = c.y + lift
                modelMat[14] = c.z + cosDeg(ang) * dist
                modelMat[15] = 1f
                Matrix.multiplyMM(mvpMat, 0, vpMat, 0, modelMat, 0)
                GLES20.glUniformMatrix4fv(shaders.unlitMvpLoc, 1, false, mvpMat, 0)
                lowSphereMesh.drawUnlit(shaders)
            }
        }

        // F. Light re-stance aftermath wisps
        if (!sweeping && aftermathTimer > 0f) {
            val af = (aftermathTimer / 0.60f).coerceIn(0f, 1f)
            val rise = 1f - af
            shaders.bindTexture0(textures.shadowWispTex)
            GLES20.glUniform1f(shaders.unlitUseTexLoc, 1f)
            for (k in 0 until 3) {
                val ang = engine.playerYaw + k * 120f + rise * 30f
                val rad = 0.20f + rise * 0.22f
                val wy = py + 0.18f + (k % 2) * 0.30f + rise * 0.30f
                val sz = 0.24f + rise * 0.18f
                GLES20.glUniform4f(shaders.unlitColorLoc, 0.08f, 0.09f, 0.12f, 0.18f * af * af)
                drawBillboardQuad(
                    px + sinDeg(ang) * rad,
                    wy,
                    pz + cosDeg(ang) * rad,
                    sz, sz,
                    rollDeg = k * 54f + rise * 36f
                )
            }
        }
    }

    private fun drawHellSweepSlamDust() {
        val dtLeft = engine.guardSlamDustTimer
        if (dtLeft <= 0f) return
        val u = 1f - (dtLeft / 0.65f).coerceIn(0f, 1f)
        val alpha = (1f - u) * (1f - u)
        val c = engine.guardSlamDustPos
        shaders.useUnlit()

        // Warm cobblestone dust puffs
        GLES20.glUniform1f(shaders.unlitUseTexLoc, 0f)
        GLES20.glUniform4f(shaders.unlitColorLoc, 0.78f, 0.71f, 0.58f, 0.42f * alpha)
        for (idx in 0 until 6) {
            val ang = idx * 60f + 15f
            val spread = 0.22f + u * 0.74f
            val r = 0.26f + u * 0.28f
            modelMat[0] = r; modelMat[1] = 0f; modelMat[2] = 0f; modelMat[3] = 0f
            modelMat[4] = 0f; modelMat[5] = r * 0.68f; modelMat[6] = 0f; modelMat[7] = 0f
            modelMat[8] = 0f; modelMat[9] = 0f; modelMat[10] = r; modelMat[11] = 0f
            modelMat[12] = c.x + sinDeg(ang) * spread
            modelMat[13] = c.y + u * 0.22f
            modelMat[14] = c.z + cosDeg(ang) * spread
            modelMat[15] = 1f
            Matrix.multiplyMM(mvpMat, 0, vpMat, 0, modelMat, 0)
            GLES20.glUniformMatrix4fv(shaders.unlitMvpLoc, 1, false, mvpMat, 0)
            lowSphereMesh.drawUnlit(shaders)
        }

        // Light dark dust wisps mixed into impact
        shaders.bindTexture0(textures.shadowWispTex)
        GLES20.glUniform1f(shaders.unlitUseTexLoc, 1f)
        GLES20.glUniform4f(shaders.unlitColorLoc, 0.08f, 0.09f, 0.12f, 0.24f * alpha)
        for (idx in 0 until 3) {
            val ang = idx * 120f + 30f
            val spread = 0.14f + u * 0.52f
            val sz = 0.36f + u * 0.28f
            drawBillboardQuad(
                c.x + sinDeg(ang) * spread,
                c.y + 0.16f + u * 0.28f,
                c.z + cosDeg(ang) * spread,
                sz, sz * 0.85f,
                rollDeg = idx * 41f + u * 50f
            )
        }
    }

    /** Crisp rotating diamond target reticle floating over the currently locked-on enemy. */
    private fun drawEnemyLockOnReticle() {
        val target = engine.lockedGuard ?: return
        if (!engine.settings.guardsEnabled) return
        val hOff = if (target.fallState == GuardFallState.KNOCKED_DOWN) 0.48f else 1.24f
        val pulse = 1.0f + sin(engine.worldTime * 8.0f) * 0.10f
        shaders.useUnlit()
        shaders.bindTexture0(textures.ringTex)
        GLES20.glUniform1f(shaders.unlitUseTexLoc, 1f)
        GLES20.glUniform4f(shaders.unlitColorLoc, 1.0f, 0.34f, 0.24f, 0.92f)
        val sz = 0.56f * pulse
        drawBillboardQuad(target.pos.x, target.pos.y + hOff, target.pos.z, sz, sz, rollDeg = engine.worldTime * 48f)

        // Bright center pinpoint
        GLES20.glUniform1f(shaders.unlitUseTexLoc, 0f)
        val dot = 0.085f
        GLES20.glUniform4f(shaders.unlitColorLoc, 1.0f, 0.92f, 0.72f, 0.95f)
        drawBillboardQuad(target.pos.x, target.pos.y + hOff, target.pos.z, dot, dot, rollDeg = 45f)
    }

    /** Crisp overhead HP and Balance bars rendered above every active guard. */
    private fun drawEnemyStatusBars() {
        if (!engine.settings.guardsEnabled) return
        shaders.useUnlit()
        GLES20.glUniform1f(shaders.unlitUseTexLoc, 0f)
        val camX = engine.camPos.x
        val camZ = engine.camPos.z
        val rx = viewMat[0]; val ry = viewMat[4]; val rz = viewMat[8]
        val ux = viewMat[1]; val uy = viewMat[5]; val uz = viewMat[9]
        val barWidth = 0.86f
        val hpHeight = 0.072f
        val balHeight = 0.056f
        val gap = 0.036f
        val pulse = 0.5f + 0.5f * sin(engine.worldTime * 11f)

        for (i in engine.guards.indices) {
            val g = engine.guards[i]
            if (g.fallState == GuardFallState.DEFEATED) continue
            val dx = g.pos.x - camX
            val dz = g.pos.z - camZ
            if (dx * dx + dz * dz > 26f * 26f) continue

            // Crisp KO indicator floating above the head of knocked-out guards
            if (g.fallState == GuardFallState.KNOCKED_OUT) {
                val hx = g.pos.x - sinDeg(g.yawDeg) * 0.62f
                val hy = g.pos.y + 0.72f
                val hz = g.pos.z - cosDeg(g.yawDeg) * 0.62f
                val koPulse = 0.78f + 0.22f * sin(engine.worldTime * 3.8f + i)
                val t = engine.worldTime * 2.4f + i * 1.3f

                // Soft glowing KO halo ring
                shaders.bindTexture0(textures.ringTex)
                GLES20.glUniform1f(shaders.unlitUseTexLoc, 1f)
                GLES20.glUniform4f(shaders.unlitColorLoc, 0.98f, 0.84f, 0.34f, 0.62f * koPulse)
                drawBillboardQuad(hx, hy, hz, 0.50f, 0.28f)

                // 3 orbiting golden KO stars
                GLES20.glUniform1f(shaders.unlitUseTexLoc, 0f)
                for (sIdx in 0 until 3) {
                    val ang = t + sIdx * 2.0944f
                    val sx = hx + cos(ang) * 0.26f
                    val sz = hz + sin(ang) * 0.26f
                    val sy = hy + 0.04f + sin(ang * 2f) * 0.04f
                    GLES20.glUniform4f(shaders.unlitColorLoc, 1.0f, 0.88f, 0.32f, 0.95f)
                    drawBillboardQuad(sx, sy, sz, 0.085f, 0.085f, rollDeg = 45f + engine.worldTime * 65f)
                    GLES20.glUniform4f(shaders.unlitColorLoc, 1.0f, 0.98f, 0.86f, 0.95f)
                    drawBillboardQuad(sx, sy, sz, 0.042f, 0.042f, rollDeg = engine.worldTime * 65f)
                }
                continue
            }

            val baseY = g.pos.y + if (g.fallState == GuardFallState.KNOCKED_DOWN) 0.92f else 2.10f
            val hpFrac = (g.hp / GameEngine.GUARD_MAX_HP).coerceIn(0f, 1f)
            val balFrac = (g.balance / GameEngine.GUARD_MAX_BALANCE).coerceIn(0f, 1f)

            // HP bar (crimson) centered on top
            val hpY = baseY + (hpHeight + balHeight + gap) * 0.5f
            drawBillboardBar(g.pos.x, hpY, g.pos.z, rx, ry, rz, barWidth, hpHeight, hpFrac, 0.85f, 0.22f, 0.22f, 0.96f)

            // Balance bar (warm gold, pulses when balance-broken stagger is active)
            val balY = hpY - (hpHeight + balHeight) * 0.5f - gap
            val br = if (g.isBalanceBroken) 1.0f else 0.92f
            val bg = if (g.isBalanceBroken) 0.58f + 0.36f * pulse else 0.70f
            val bb = if (g.isBalanceBroken) 0.22f + 0.28f * pulse else 0.26f
            drawBillboardBar(
                g.pos.x + ux * 0f, balY + uy * 0f, g.pos.z + uz * 0f,
                rx, ry, rz, barWidth, balHeight, balFrac,
                br, bg, bb, 0.96f,
                borderR = if (g.isBalanceBroken) 0.95f else 0.08f,
                borderG = if (g.isBalanceBroken) 0.58f else 0.09f,
                borderB = if (g.isBalanceBroken) 0.22f else 0.12f
            )
        }
    }

    private fun drawBillboardBar(
        cx: Float, cy: Float, cz: Float,
        rx: Float, ry: Float, rz: Float,
        fullW: Float, h: Float,
        fillFrac: Float,
        r: Float, g: Float, b: Float, a: Float,
        borderR: Float = 0.08f, borderG: Float = 0.09f, borderB: Float = 0.12f
    ) {
        // Outer iron hairline border
        GLES20.glUniform4f(shaders.unlitColorLoc, borderR, borderG, borderB, 0.92f)
        drawBillboardQuad(cx, cy, cz, fullW + 0.036f, h + 0.034f)
        // Recessed dark track
        GLES20.glUniform4f(shaders.unlitColorLoc, 0.12f, 0.13f, 0.16f, 0.88f)
        drawBillboardQuad(cx, cy, cz, fullW, h)
        // Left-aligned fill
        if (fillFrac > 0.005f) {
            val fillW = fullW * fillFrac
            val offset = -0.5f * (fullW - fillW)
            GLES20.glUniform4f(shaders.unlitColorLoc, r, g, b, a)
            drawBillboardQuad(cx + rx * offset, cy + ry * offset, cz + rz * offset, fillW, h)
        }
    }

    /** Full 8-step shadow finisher FX matching [SHADOW FINISHER FX: ON] concept sheet. */
    private fun drawFinisherShadowFx() {
        val finishing = engine.isFinishing
        val p = engine.finisherProgress.coerceIn(0f, 1f)
        val flashTimer = engine.finisherImpactFlashTimer
        val afterTimer = engine.finisherAftermathTimer
        if (!finishing && flashTimer <= 0f && afterTimer <= 0f) return

        shaders.useUnlit()
        val px = engine.playerPos.x
        val py = engine.playerPos.y + engine.finisherLeapY
        val pz = engine.playerPos.z

        // A. Aerial dark smoke trail & drifting ink wisps chasing the leaping rogue (Steps 1–7)
        if (finishing) {
            shaders.bindTexture0(textures.shadowWispTex)
            GLES20.glUniform1f(shaders.unlitUseTexLoc, 1f)
            val wispCount = 10
            val trailEnv = sin(p * Math.PI.toFloat()).coerceIn(0.25f, 1f)
            for (k in 0 until wispCount) {
                val frac = k.toFloat() / wispCount
                val backOff = frac * 0.65f
                val bx = px - sinDeg(engine.playerYaw) * backOff
                val bz = pz - cosDeg(engine.playerYaw) * backOff
                val by = py + 0.14f + (1f - frac) * 0.55f - if (p in 0.12f..0.46f) frac * 0.62f else 0f
                val sz = 0.36f + frac * 0.32f
                val alpha = (0.38f + (1f - frac) * 0.36f) * trailEnv
                GLES20.glUniform4f(shaders.unlitColorLoc, 0.04f, 0.04f, 0.06f, alpha)
                drawBillboardQuad(bx, by.coerceAtLeast(engine.playerPos.y + 0.10f), bz, sz, sz * 0.90f, rollDeg = k * 42f + engine.worldTime * 75f)
            }
            // Sweeping dark overhead shadow arc during apex/plunge (Steps 3–6)
            if (p in 0.24f..0.64f) {
                val u = ((p - 0.24f) / 0.40f).coerceIn(0f, 1f)
                val arcEnv = sin(u * Math.PI.toFloat()).coerceIn(0f, 1f)
                shaders.bindTexture0(textures.shadowArcTex)
                GLES20.glUniform4f(shaders.unlitColorLoc, 0.04f, 0.04f, 0.06f, 0.90f * arcEnv)
                Matrix.setIdentityM(modelMat, 0)
                Matrix.translateM(modelMat, 0, px, py + 0.25f, pz)
                Matrix.rotateM(modelMat, 0, engine.playerYaw - 90f, 0f, 1f, 0f)
                Matrix.rotateM(modelMat, 0, 78f, 1f, 0f, 0f)
                Matrix.scaleM(modelMat, 0, 0.88f, 1.0f, 0.96f)
                Matrix.multiplyMM(mvpMat, 0, vpMat, 0, modelMat, 0)
                GLES20.glUniformMatrix4fv(shaders.unlitMvpLoc, 1, false, mvpMat, 0)
                shadowSpiralRibbon.drawUnlit(shaders)
            }
        }

        // B. Step 6 Impact: Dramatic dark explosion starburst + flying spikes (lethal vs non-lethal)
        if (flashTimer > 0f) {
            val f = (flashTimer / 0.52f).coerceIn(0f, 1f)
            val u = 1f - f
            val c = engine.finisherImpactPos
            shaders.bindTexture0(textures.shadowBurstTex)
            GLES20.glUniform1f(shaders.unlitUseTexLoc, 1f)
            val burstSz = 0.85f + kotlin.math.sqrt(u) * 1.45f
            if (engine.finisherIsLethal) {
                GLES20.glUniform4f(shaders.unlitColorLoc, 1f, 1f, 1f, (f * 1.25f).coerceIn(0f, 1f))
            } else {
                // Softer smoky-charcoal shockburst for non-lethal knockout
                GLES20.glUniform4f(shaders.unlitColorLoc, 0.28f, 0.26f, 0.24f, f * 0.95f)
            }
            drawBillboardQuad(c.x, c.y + 0.14f, c.z, burstSz, burstSz, rollDeg = u * 24f)

            // Secondary dark jagged impact silhouette
            GLES20.glUniform4f(shaders.unlitColorLoc, 0.06f, 0.06f, 0.09f, f * 0.78f)
            drawBillboardQuad(c.x, c.y + 0.08f, c.z, burstSz * 1.32f, burstSz * 1.32f, rollDeg = -18f - u * 16f)

            // Flying dark obsidian shards bursting outward like Step 6 artwork
            GLES20.glUniform1f(shaders.unlitUseTexLoc, 0f)
            GLES20.glUniform4f(shaders.unlitColorLoc, 0.04f, 0.04f, 0.06f, 0.90f * f)
            for (d in 0 until 10) {
                val ang = d * 36f + 8f
                val dist = 0.18f + u * 1.28f
                val lift = 0.08f + sin(u * Math.PI.toFloat()) * (0.42f + (d % 3) * 0.16f)
                val sz = 0.042f + (1f - u) * 0.028f
                modelMat[0] = sz * 1.2f; modelMat[1] = 0f; modelMat[2] = 0f; modelMat[3] = 0f
                modelMat[4] = 0f; modelMat[5] = sz; modelMat[6] = 0f; modelMat[7] = 0f
                modelMat[8] = 0f; modelMat[9] = 0f; modelMat[10] = sz * 1.2f; modelMat[11] = 0f
                modelMat[12] = c.x + sinDeg(ang) * dist
                modelMat[13] = c.y + lift
                modelMat[14] = c.z + cosDeg(ang) * dist
                modelMat[15] = 1f
                Matrix.multiplyMM(mvpMat, 0, vpMat, 0, modelMat, 0)
                GLES20.glUniformMatrix4fv(shaders.unlitMvpLoc, 1, false, mvpMat, 0)
                lowSphereMesh.drawUnlit(shaders)
            }
        }

        // C. Step 8 Recovery wisps peeling off the rogue's shoulders and feet
        if (!finishing && afterTimer > 0f) {
            val af = (afterTimer / 0.65f).coerceIn(0f, 1f)
            val rise = 1f - af
            shaders.bindTexture0(textures.shadowWispTex)
            GLES20.glUniform1f(shaders.unlitUseTexLoc, 1f)
            for (k in 0 until 5) {
                val ang = engine.playerYaw + k * 72f + rise * 32f
                val rad = 0.24f + rise * 0.30f
                val wy = engine.playerPos.y + 0.16f + (k % 3) * 0.34f + rise * 0.44f
                val sz = 0.38f + rise * 0.28f
                GLES20.glUniform4f(shaders.unlitColorLoc, 0.05f, 0.05f, 0.07f, 0.46f * af * af)
                drawBillboardQuad(
                    engine.playerPos.x + sinDeg(ang) * rad,
                    wy,
                    engine.playerPos.z + cosDeg(ang) * rad,
                    sz, sz,
                    rollDeg = k * 52f + rise * 38f
                )
            }
        }
    }

    /** Shadow crescent sweep + chest starburst (hit) / shield deflection sparks (block) for Spinning Kick. */
    private fun drawSpinKickShadowFx() {
        val kicking = engine.isSpinKicking
        val p = engine.spinKickProgress.coerceIn(0f, 1f)
        val flashTimer = engine.kickImpactFlashTimer
        val afterTimer = engine.kickAftermathTimer
        if (!kicking && flashTimer <= 0f && afterTimer <= 0f) return

        shaders.useUnlit()
        val px = engine.playerPos.x
        val py = engine.playerPos.y
        val pz = engine.playerPos.z
        val spinYaw = engine.playerYaw + engine.spinKickSpinYaw

        if (kicking) {
            // A. Subtle mid-height shadow arc during spin launch (Steps 2–5)
            if (p in 0.16f..0.60f) {
                val u = ((p - 0.16f) / 0.44f).coerceIn(0f, 1f)
                val arcEnv = sin(u * Math.PI.toFloat()).coerceIn(0f, 1f)
                shaders.bindTexture0(textures.shadowArcTex)
                GLES20.glUniform1f(shaders.unlitUseTexLoc, 1f)
                GLES20.glUniform4f(shaders.unlitColorLoc, 0.08f, 0.09f, 0.12f, 0.42f * arcEnv)
                val sc = 0.88f + u * 0.18f
                Matrix.setIdentityM(modelMat, 0)
                Matrix.translateM(modelMat, 0, px, py + 0.56f, pz)
                Matrix.rotateM(modelMat, 0, spinYaw + 20f, 0f, 1f, 0f)
                Matrix.rotateM(modelMat, 0, -8f, 0f, 0f, 1f)
                Matrix.scaleM(modelMat, 0, sc * 1.04f, 1.0f, sc * 1.04f)
                Matrix.multiplyMM(mvpMat, 0, vpMat, 0, modelMat, 0)
                GLES20.glUniformMatrix4fv(shaders.unlitMvpLoc, 1, false, mvpMat, 0)
                shadowWaistRibbon.drawUnlit(shaders)

                // Soft outer ground echo arc
                GLES20.glUniform4f(shaders.unlitColorLoc, 0.10f, 0.11f, 0.14f, 0.24f * arcEnv)
                Matrix.setIdentityM(modelMat, 0)
                Matrix.translateM(modelMat, 0, px, py + 0.06f, pz)
                Matrix.rotateM(modelMat, 0, spinYaw - 26f, 0f, 1f, 0f)
                Matrix.scaleM(modelMat, 0, sc * 0.80f, 1.0f, sc * 0.80f)
                Matrix.multiplyMM(mvpMat, 0, vpMat, 0, modelMat, 0)
                GLES20.glUniformMatrix4fv(shaders.unlitMvpLoc, 1, false, mvpMat, 0)
                shadowGroundRibbon.drawUnlit(shaders)
            }

            // B. Light trailing shadow wisps around pivoting boots
            shaders.bindTexture0(textures.shadowWispTex)
            GLES20.glUniform1f(shaders.unlitUseTexLoc, 1f)
            val env = sin(p * Math.PI.toFloat()).coerceIn(0.15f, 1f)
            for (k in 0 until 4) {
                val frac = k.toFloat() / 4f
                val ang = spinYaw + 12f - frac * 165f
                val rad = 0.24f + (k % 2) * 0.20f
                val wy = py + 0.18f + (k % 3) * 0.22f
                val sz = 0.24f + (k % 2) * 0.10f
                GLES20.glUniform4f(shaders.unlitColorLoc, 0.08f, 0.09f, 0.12f, (0.14f + (1f - frac) * 0.12f) * env)
                drawBillboardQuad(px + sinDeg(ang) * rad, wy, pz + cosDeg(ang) * rad, sz, sz * 0.86f, rollDeg = k * 52f + engine.worldTime * 54f)
            }
        }

        // C. Step 4 Impact FX: Warm shield deflection sparks (BLOCKED 60%) vs Silver-black shadow starburst (HIT 40%)
        if (flashTimer > 0f) {
            val f = (flashTimer / 0.44f).coerceIn(0f, 1f)
            val u = 1f - f
            val c = engine.kickContactPos
            if (engine.kickImpactWasBlocked) {
                // Shield Block Impact: bright orange-gold + white starburst & flying shield sparks
                shaders.bindTexture0(textures.shadowBurstTex)
                GLES20.glUniform1f(shaders.unlitUseTexLoc, 1f)
                val burstSz = 0.72f + kotlin.math.sqrt(u) * 1.15f
                GLES20.glUniform4f(shaders.unlitColorLoc, 1.0f, 0.72f, 0.28f, (f * 1.25f).coerceIn(0f, 1f))
                drawBillboardQuad(c.x, c.y, c.z, burstSz, burstSz, rollDeg = u * 32f)

                GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE)
                GLES20.glUniform4f(shaders.unlitColorLoc, 1.0f, 0.94f, 0.76f, f * 0.92f)
                drawBillboardQuad(c.x, c.y, c.z, burstSz * 0.68f, burstSz * 0.68f, rollDeg = -18f - u * 24f)
                GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)

                // Hot amber spark shards + deflected shadow droplets scattering off the shield boss
                GLES20.glUniform1f(shaders.unlitUseTexLoc, 0f)
                for (d in 0 until 10) {
                    val ang = d * 36f + 15f
                    val dist = 0.14f + u * 0.92f
                    val lift = sin(u * Math.PI.toFloat()) * (0.28f + (d % 3) * 0.14f) - u * 0.22f
                    val sz = 0.032f + (1f - u) * 0.020f
                    if (d % 3 == 0) {
                        GLES20.glUniform4f(shaders.unlitColorLoc, 0.05f, 0.05f, 0.08f, 0.85f * f)
                    } else {
                        GLES20.glUniform4f(shaders.unlitColorLoc, 1.0f, 0.78f, 0.32f, 0.92f * f)
                    }
                    modelMat[0] = sz; modelMat[1] = 0f; modelMat[2] = 0f; modelMat[3] = 0f
                    modelMat[4] = 0f; modelMat[5] = sz; modelMat[6] = 0f; modelMat[7] = 0f
                    modelMat[8] = 0f; modelMat[9] = 0f; modelMat[10] = sz; modelMat[11] = 0f
                    modelMat[12] = c.x + sinDeg(ang) * dist
                    modelMat[13] = c.y + lift
                    modelMat[14] = c.z + cosDeg(ang) * dist
                    modelMat[15] = 1f
                    Matrix.multiplyMM(mvpMat, 0, vpMat, 0, modelMat, 0)
                    GLES20.glUniformMatrix4fv(shaders.unlitMvpLoc, 1, false, mvpMat, 0)
                    lowSphereMesh.drawUnlit(shaders)
                }
            } else {
                // Direct Hit Impact: toned-down shadow starburst + crisp ink droplets
                shaders.bindTexture0(textures.shadowBurstTex)
                GLES20.glUniform1f(shaders.unlitUseTexLoc, 1f)
                val burstSz = 0.56f + kotlin.math.sqrt(u) * 0.82f
                GLES20.glUniform4f(shaders.unlitColorLoc, 1f, 1f, 1f, (f * 0.72f).coerceIn(0f, 1f))
                drawBillboardQuad(c.x, c.y, c.z, burstSz, burstSz, rollDeg = u * 26f)

                GLES20.glUniform4f(shaders.unlitColorLoc, 0.12f, 0.12f, 0.16f, f * 0.34f)
                drawBillboardQuad(c.x, c.y, c.z, burstSz * 1.15f, burstSz * 1.15f, rollDeg = -20f - u * 16f)

                if (f > 0.62f) {
                    val coreA = ((f - 0.62f) / 0.38f).coerceIn(0f, 1f)
                    GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE)
                    GLES20.glUniform1f(shaders.unlitUseTexLoc, 0f)
                    val coreD = 0.18f + (1f - coreA) * 0.24f
                    GLES20.glUniform4f(shaders.unlitColorLoc, 0.90f, 0.94f, 1.0f, 0.58f * coreA)
                    modelMat[0] = coreD; modelMat[1] = 0f; modelMat[2] = 0f; modelMat[3] = 0f
                    modelMat[4] = 0f; modelMat[5] = coreD; modelMat[6] = 0f; modelMat[7] = 0f
                    modelMat[8] = 0f; modelMat[9] = 0f; modelMat[10] = coreD; modelMat[11] = 0f
                    modelMat[12] = c.x; modelMat[13] = c.y; modelMat[14] = c.z; modelMat[15] = 1f
                    Matrix.multiplyMM(mvpMat, 0, vpMat, 0, modelMat, 0)
                    GLES20.glUniformMatrix4fv(shaders.unlitMvpLoc, 1, false, mvpMat, 0)
                    lowSphereMesh.drawUnlit(shaders)
                    GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)
                }

                GLES20.glUniform1f(shaders.unlitUseTexLoc, 0f)
                GLES20.glUniform4f(shaders.unlitColorLoc, 0.08f, 0.09f, 0.12f, 0.52f * f)
                for (d in 0 until 5) {
                    val ang = d * 72f + 10f
                    val dist = 0.14f + u * 0.78f
                    val lift = sin(u * Math.PI.toFloat()) * (0.24f + (d % 3) * 0.10f)
                    val sz = 0.030f + (1f - u) * 0.016f
                    modelMat[0] = sz; modelMat[1] = 0f; modelMat[2] = 0f; modelMat[3] = 0f
                    modelMat[4] = 0f; modelMat[5] = sz; modelMat[6] = 0f; modelMat[7] = 0f
                    modelMat[8] = 0f; modelMat[9] = 0f; modelMat[10] = sz; modelMat[11] = 0f
                    modelMat[12] = c.x + sinDeg(ang) * dist
                    modelMat[13] = c.y + lift
                    modelMat[14] = c.z + cosDeg(ang) * dist
                    modelMat[15] = 1f
                    Matrix.multiplyMM(mvpMat, 0, vpMat, 0, modelMat, 0)
                    GLES20.glUniformMatrix4fv(shaders.unlitMvpLoc, 1, false, mvpMat, 0)
                    lowSphereMesh.drawUnlit(shaders)
                }
            }
        }

        // D. Subtle re-stance aftermath wisps
        if (!kicking && afterTimer > 0f) {
            val af = (afterTimer / 0.50f).coerceIn(0f, 1f)
            val rise = 1f - af
            shaders.bindTexture0(textures.shadowWispTex)
            GLES20.glUniform1f(shaders.unlitUseTexLoc, 1f)
            for (k in 0 until 3) {
                val ang = engine.playerYaw + k * 120f + rise * 28f
                val rad = 0.20f + rise * 0.20f
                val wy = py + 0.20f + (k % 2) * 0.30f + rise * 0.28f
                val sz = 0.24f + rise * 0.16f
                GLES20.glUniform4f(shaders.unlitColorLoc, 0.08f, 0.09f, 0.12f, 0.18f * af * af)
                drawBillboardQuad(px + sinDeg(ang) * rad, wy, pz + cosDeg(ang) * rad, sz, sz, rollDeg = k * 56f + rise * 32f)
            }
        }
    }

    /** Shadowy evade dash wisps, afterimage streaks, and golden Perfect Dodge flash. */
    private fun drawBackJumpShadowFx() {
        val dashing = engine.isBackJumping && engine.backJumpIsShadowDash
        val afterTimer = engine.backJumpAftermathTimer
        val perfectFlash = engine.perfectDodgeFlashTimer
        if (!dashing && (!engine.backJumpIsShadowDash || afterTimer <= 0f) && perfectFlash <= 0f) return

        shaders.useUnlit()
        val px = engine.playerPos.x
        val py = engine.playerPos.y
        val pz = engine.playerPos.z
        val fwdX = sinDeg(engine.playerYaw)
        val fwdZ = cosDeg(engine.playerYaw)
        val rightX = -fwdZ
        val rightZ = fwdX

        if (perfectFlash > 0f) {
            val pf = (perfectFlash / 0.50f).coerceIn(0f, 1f)
            val pu = 1f - pf
            shaders.bindTexture0(textures.shadowBurstTex)
            GLES20.glUniform1f(shaders.unlitUseTexLoc, 1f)
            GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE)
            val ringSz = 0.85f + kotlin.math.sqrt(pu) * 1.45f
            GLES20.glUniform4f(shaders.unlitColorLoc, 1.0f, 0.86f, 0.42f, pf * 0.92f)
            drawBillboardQuad(px, py + 0.88f, pz, ringSz, ringSz, rollDeg = pu * 48f)
            GLES20.glUniform4f(shaders.unlitColorLoc, 1.0f, 0.97f, 0.86f, pf * pf * 0.85f)
            drawBillboardQuad(px, py + 0.88f, pz, ringSz * 0.62f, ringSz * 0.62f, rollDeg = -pu * 34f)
            GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)

            // Crisp golden sparks radiating on Perfect Dodge timing
            GLES20.glUniform1f(shaders.unlitUseTexLoc, 0f)
            GLES20.glUniform4f(shaders.unlitColorLoc, 1.0f, 0.88f, 0.48f, pf * 0.92f)
            for (s in 0 until 8) {
                val ang = engine.playerYaw + s * 45f + pu * 26f
                val dist = 0.22f + pu * 1.05f
                val lift = 0.68f + sin(pu * Math.PI.toFloat()) * (0.28f + (s % 2) * 0.20f)
                val sz = 0.028f + pf * 0.022f
                modelMat[0] = sz; modelMat[1] = 0f; modelMat[2] = 0f; modelMat[3] = 0f
                modelMat[4] = 0f; modelMat[5] = sz; modelMat[6] = 0f; modelMat[7] = 0f
                modelMat[8] = 0f; modelMat[9] = 0f; modelMat[10] = sz; modelMat[11] = 0f
                modelMat[12] = px + sinDeg(ang) * dist
                modelMat[13] = py + lift
                modelMat[14] = pz + cosDeg(ang) * dist
                modelMat[15] = 1f
                Matrix.multiplyMM(mvpMat, 0, vpMat, 0, modelMat, 0)
                GLES20.glUniformMatrix4fv(shaders.unlitMvpLoc, 1, false, mvpMat, 0)
                lowSphereMesh.drawUnlit(shaders)
            }
        }

        if (dashing) {
            val p = engine.backJumpProgress.coerceIn(0f, 1f)
            val env = sin(p * Math.PI.toFloat()).coerceIn(0.20f, 1f)
            val goldTint = engine.isPerfectDodge
            if (p < 0.40f) {
                val f = 1f - (p / 0.40f)
                shaders.bindTexture0(textures.shadowBurstTex)
                GLES20.glUniform1f(shaders.unlitUseTexLoc, 1f)
                if (goldTint) {
                    GLES20.glUniform4f(shaders.unlitColorLoc, 0.92f, 0.78f, 0.42f, 0.36f * f)
                } else {
                    GLES20.glUniform4f(shaders.unlitColorLoc, 0.08f, 0.09f, 0.12f, 0.24f * f)
                }
                val bSz = 0.50f + (1f - f) * 0.48f
                drawBillboardQuad(px + fwdX * 0.45f, py + 0.58f, pz + fwdZ * 0.45f, bSz, bSz, rollDeg = p * 30f)
            }

            shaders.bindTexture0(textures.shadowWispTex)
            GLES20.glUniform1f(shaders.unlitUseTexLoc, 1f)
            for (k in 0 until 5) {
                val frac = k / 4f
                val forwardTrail = 0.12f + frac * 1.15f
                val lat = ((k % 3) - 1) * (0.14f + frac * 0.08f)
                val wy = py + 0.24f + (k % 3) * 0.24f
                val sz = 0.24f + (1f - frac) * 0.16f
                val alpha = (0.19f - frac * 0.10f) * env
                if (goldTint && k % 2 == 0) {
                    GLES20.glUniform4f(shaders.unlitColorLoc, 0.95f, 0.82f, 0.46f, (alpha * 1.25f).coerceIn(0f, 1f))
                } else {
                    GLES20.glUniform4f(shaders.unlitColorLoc, 0.08f, 0.09f, 0.12f, alpha.coerceIn(0f, 1f))
                }
                drawBillboardQuad(
                    px + fwdX * forwardTrail + rightX * lat,
                    wy,
                    pz + fwdZ * forwardTrail + rightZ * lat,
                    sz, sz * 0.86f,
                    rollDeg = k * 48f + engine.worldTime * 70f
                )
            }
        }

        if (afterTimer > 0f && engine.backJumpIsShadowDash) {
            val af = (afterTimer / 0.22f).coerceIn(0f, 1f)
            val rise = 1f - af
            shaders.bindTexture0(textures.shadowWispTex)
            GLES20.glUniform1f(shaders.unlitUseTexLoc, 1f)
            for (k in 0 until 3) {
                val ang = engine.playerYaw + k * 120f + rise * 30f
                val rad = 0.18f + rise * 0.24f
                val wy = py + 0.22f + k * 0.24f + rise * 0.26f
                val sz = 0.22f + rise * 0.14f
                GLES20.glUniform4f(shaders.unlitColorLoc, 0.08f, 0.09f, 0.12f, 0.16f * af * af)
                drawBillboardQuad(
                    px + sinDeg(ang) * rad,
                    wy,
                    pz + cosDeg(ang) * rad,
                    sz, sz,
                    rollDeg = k * 64f + rise * 36f
                )
            }
        }
    }

    /** Rising swirl of sand and warm orange-gold motes while crouching and holding Gathering Dust stance. */
    private fun drawGatherDustFx() {
        if (!engine.isGatheringDust) return
        val p = engine.gatherDustProgress.coerceIn(0f, 1f)
        val holdPulse = 0.72f + 0.28f * sin(engine.worldTime * 7.2f)
        val scoopEnv = sin(p * Math.PI.toFloat()).coerceIn(0.25f, 1f)
        val env = maxOf(scoopEnv * 0.90f, if (p >= 0.45f) holdPulse * 0.72f else 0.25f)
        shaders.useUnlit()
        val px = engine.playerPos.x
        val py = engine.playerPos.y
        val pz = engine.playerPos.z
        val fwdX = sinDeg(engine.playerYaw)
        val fwdZ = cosDeg(engine.playerYaw)
        val rightX = -fwdZ
        val rightZ = fwdX
        val scoopX = px + fwdX * 0.32f + rightX * 0.18f
        val scoopZ = pz + fwdZ * 0.32f + rightZ * 0.18f
        val spinOffset = engine.worldTime * 150f

        shaders.bindTexture0(textures.shadowWispTex)
        GLES20.glUniform1f(shaders.unlitUseTexLoc, 1f)
        for (i in 0 until 5) {
            val frac = i / 4f
            val spiral = p * 220f + spinOffset * 0.45f + i * 72f
            val rad = (1f - p * 0.72f) * (0.36f + frac * 0.26f)
            val wy = py + 0.08f + p * 0.56f + (i % 2) * 0.08f + sin(engine.worldTime * 5f + i) * 0.03f
            val sz = 0.22f + (1f - p) * 0.14f
            if (i % 2 == 0) {
                GLES20.glUniform4f(shaders.unlitColorLoc, 0.96f, 0.58f, 0.18f, 0.36f * env)
            } else {
                GLES20.glUniform4f(shaders.unlitColorLoc, 0.86f, 0.74f, 0.44f, 0.34f * env)
            }
            drawBillboardQuad(
                scoopX + sinDeg(spiral) * rad,
                wy,
                scoopZ + cosDeg(spiral) * rad,
                sz, sz,
                rollDeg = spiral
            )
        }

        GLES20.glUniform1f(shaders.unlitUseTexLoc, 0f)
        for (i in 0 until 8) {
            val ang = i * 45f - p * 180f - spinOffset * 0.6f
            val rad = (1f - p * 0.62f) * (0.46f - (i % 3) * 0.09f)
            val wy = py + 0.08f + p * (0.48f + (i % 3) * 0.10f) + sin(engine.worldTime * 6f + i) * 0.03f
            val sz = 0.026f + (i % 2) * 0.012f
            if (i % 2 == 0) {
                GLES20.glUniform4f(shaders.unlitColorLoc, 1.0f, 0.62f, 0.16f, 0.90f * env)
            } else {
                GLES20.glUniform4f(shaders.unlitColorLoc, 1.0f, 0.84f, 0.42f, 0.82f * env)
            }
            modelMat[0] = sz; modelMat[1] = 0f; modelMat[2] = 0f; modelMat[3] = 0f
            modelMat[4] = 0f; modelMat[5] = sz; modelMat[6] = 0f; modelMat[7] = 0f
            modelMat[8] = 0f; modelMat[9] = 0f; modelMat[10] = sz; modelMat[11] = 0f
            modelMat[12] = scoopX + sinDeg(ang) * rad
            modelMat[13] = wy
            modelMat[14] = scoopZ + cosDeg(ang) * rad
            modelMat[15] = 1f
            Matrix.multiplyMM(mvpMat, 0, vpMat, 0, modelMat, 0)
            GLES20.glUniformMatrix4fv(shaders.unlitMvpLoc, 1, false, mvpMat, 0)
            lowSphereMesh.drawUnlit(shaders)
        }
    }

    /** 2.0m (2.5m when enhanced from Gathering Dust) directional sand-spray cone with orange particles when enhanced. */
    private fun drawDustThrowConeFx() {
        val timer = engine.dustThrowSplashTimer
        if (timer <= 0f) return
        val enhanced = engine.dustThrowSplashEnhanced
        val maxDur = if (enhanced) 0.82f else 0.72f
        val f = (timer / maxDur).coerceIn(0f, 1f)
        val u = 1f - f
        val origin = engine.dustThrowSplashPos
        val yaw = engine.dustThrowSplashYaw
        val maxRange = if (enhanced) {
            GameEngine.DUST_THROW_RANGE + GameEngine.DUST_THROW_ENHANCED_EXTRA_RANGE
        } else {
            GameEngine.DUST_THROW_RANGE
        }
        val maxConeAngle = GameEngine.DUST_THROW_CONE_HALF_DEG * 2f

        shaders.useUnlit()
        // Billowing cone-tapered wisps: tight at throwing hand apex, widening smoothly out to maxRange
        shaders.bindTexture0(textures.shadowWispTex)
        GLES20.glUniform1f(shaders.unlitUseTexLoc, 1f)
        val puffs = if (enhanced) 12 else 9
        for (k in 0 until puffs) {
            val rayIndex = k % 5
            val rayFrac = (rayIndex / 4f) - 0.5f
            val depthLayer = k / 5
            val layerScale = 0.48f + depthLayer * 0.44f
            val spreadDeg = rayFrac * (maxConeAngle * 0.88f) + ((k % 2) - 0.5f) * 5f
            val dist = (0.14f + u * maxRange * 0.94f) * layerScale
            val distNorm = (dist / maxRange).coerceIn(0f, 1f)
            val wx = origin.x + sinDeg(yaw + spreadDeg) * dist
            val wz = origin.z + cosDeg(yaw + spreadDeg) * dist
            val wy = origin.y + ((k % 3) - 1) * (0.04f + 0.16f * distNorm) + u * 0.18f * distNorm
            val sz = (0.14f + distNorm * 0.56f) * if (enhanced) 1.14f else 1.0f
            val alpha = f * f * (0.58f - depthLayer * 0.10f)
            if (enhanced) {
                if (k % 2 == 0) {
                    GLES20.glUniform4f(shaders.unlitColorLoc, 1.0f, 0.52f, 0.12f, (alpha * 1.10f).coerceIn(0f, 1f))
                } else {
                    GLES20.glUniform4f(shaders.unlitColorLoc, 0.96f, 0.64f, 0.20f, alpha.coerceIn(0f, 1f))
                }
            } else {
                GLES20.glUniform4f(shaders.unlitColorLoc, 0.82f, 0.72f, 0.52f, alpha.coerceIn(0f, 1f))
            }
            drawBillboardQuad(wx, wy, wz, sz, sz * 0.86f, rollDeg = k * 37f + u * 65f)
        }

        // Tumbling sand grains & fiery orange particles flying along the directional cone
        GLES20.glUniform1f(shaders.unlitUseTexLoc, 0f)
        val grains = if (enhanced) 34 else 20
        for (i in 0 until grains) {
            val fan = ((i.toFloat() / (grains - 1).coerceAtLeast(1)) - 0.5f) * maxConeAngle * 0.95f
            val speedScale = 0.42f + (i % 4) * 0.18f
            val dist = (0.10f + u * maxRange * speedScale).coerceAtMost(maxRange + 0.14f)
            val distNorm = (dist / maxRange).coerceIn(0f, 1f)
            val verticalFan = ((i % 3) - 1) * (0.04f + 0.24f * distNorm)
            val arcY = (0.06f + (i % 4) * 0.05f) * sin(u * Math.PI.toFloat() * 0.85f) + verticalFan
            val sz = (0.022f + (i % 3) * 0.009f) * (if (enhanced) 1.25f else 1f)
            if (enhanced) {
                when (i % 3) {
                    0 -> GLES20.glUniform4f(shaders.unlitColorLoc, 1.0f, 0.44f, 0.06f, f * 0.96f)
                    1 -> GLES20.glUniform4f(shaders.unlitColorLoc, 1.0f, 0.60f, 0.12f, f * 0.95f)
                    else -> GLES20.glUniform4f(shaders.unlitColorLoc, 1.0f, 0.78f, 0.26f, f * 0.92f)
                }
            } else {
                GLES20.glUniform4f(shaders.unlitColorLoc, 0.86f, 0.75f, 0.52f, f * 0.88f)
            }
            modelMat[0] = sz; modelMat[1] = 0f; modelMat[2] = 0f; modelMat[3] = 0f
            modelMat[4] = 0f; modelMat[5] = sz; modelMat[6] = 0f; modelMat[7] = 0f
            modelMat[8] = 0f; modelMat[9] = 0f; modelMat[10] = sz; modelMat[11] = 0f
            modelMat[12] = origin.x + sinDeg(yaw + fan) * dist
            modelMat[13] = (origin.y + arcY).coerceAtLeast(engine.playerPos.y + 0.05f)
            modelMat[14] = origin.z + cosDeg(yaw + fan) * dist
            modelMat[15] = 1f
            Matrix.multiplyMM(mvpMat, 0, vpMat, 0, modelMat, 0)
            GLES20.glUniformMatrix4fv(shaders.unlitMvpLoc, 1, false, mvpMat, 0)
            lowSphereMesh.drawUnlit(shaders)
        }
    }

    /** Swirling chalk-sand haze around the head of guards blinded by Dust Throw. */
    private fun drawGuardBlindedFx() {
        var anyBlinded = false
        for (gi in engine.guards.indices) {
            val g = engine.guards[gi]
            if (g.fallState == GuardFallState.STANDING && g.dustBlindedTimer > 0f) {
                anyBlinded = true
                break
            }
        }
        if (!anyBlinded) return

        shaders.useUnlit()
        for (gi in engine.guards.indices) {
            val g = engine.guards[gi]
            if (g.fallState != GuardFallState.STANDING || g.dustBlindedTimer <= 0f) continue
            val fade = (g.dustBlindedTimer / 0.45f).coerceIn(0f, 1f)
            val hx = g.pos.x
            val hy = g.pos.y + 1.62f
            val hz = g.pos.z

            shaders.bindTexture0(textures.shadowWispTex)
            GLES20.glUniform1f(shaders.unlitUseTexLoc, 1f)
            for (k in 0 until 3) {
                val ang = engine.worldTime * 190f + k * 120f + gi * 33f
                val rad = 0.24f + (k % 2) * 0.06f
                val wy = hy + sin(engine.worldTime * 4f + k) * 0.06f
                GLES20.glUniform4f(shaders.unlitColorLoc, 0.86f, 0.76f, 0.56f, 0.42f * fade)
                drawBillboardQuad(
                    hx + sinDeg(ang) * rad,
                    wy,
                    hz + cosDeg(ang) * rad,
                    0.34f, 0.30f,
                    rollDeg = ang
                )
            }

            GLES20.glUniform1f(shaders.unlitUseTexLoc, 0f)
            GLES20.glUniform4f(shaders.unlitColorLoc, 0.94f, 0.84f, 0.58f, 0.86f * fade)
            for (k in 0 until 5) {
                val ang = -engine.worldTime * 240f + k * 72f + gi * 17f
                val rad = 0.28f + (k % 2) * 0.07f
                val sz = 0.024f
                modelMat[0] = sz; modelMat[1] = 0f; modelMat[2] = 0f; modelMat[3] = 0f
                modelMat[4] = 0f; modelMat[5] = sz; modelMat[6] = 0f; modelMat[7] = 0f
                modelMat[8] = 0f; modelMat[9] = 0f; modelMat[10] = sz; modelMat[11] = 0f
                modelMat[12] = hx + sinDeg(ang) * rad
                modelMat[13] = hy + 0.14f + (k % 2) * 0.08f
                modelMat[14] = hz + cosDeg(ang) * rad
                modelMat[15] = 1f
                Matrix.multiplyMM(mvpMat, 0, vpMat, 0, modelMat, 0)
                GLES20.glUniformMatrix4fv(shaders.unlitMvpLoc, 1, false, mvpMat, 0)
                lowSphereMesh.drawUnlit(shaders)
            }
        }
    }

    /** Splintered oak planks and broken iron rim shards bursting outward when a guard's shield shatters. */
    private fun drawGuardShieldBreakFx() {
        for (gi in engine.guards.indices) {
            val g = engine.guards[gi]
            if (g.shieldBreakTimer <= 0f) continue
            val f = (g.shieldBreakTimer / GameEngine.SHIELD_BREAK_FX_DURATION).coerceIn(0f, 1f)
            val u = 1f - f
            val c = g.shieldBreakPos

            shaders.useUnlit()
            // Warm oak-dust impact flash
            shaders.bindTexture0(textures.shadowBurstTex)
            GLES20.glUniform1f(shaders.unlitUseTexLoc, 1f)
            val puffSz = 0.65f + kotlin.math.sqrt(u) * 1.10f
            GLES20.glUniform4f(shaders.unlitColorLoc, 0.82f, 0.64f, 0.40f, f * 0.88f)
            drawBillboardQuad(c.x, c.y, c.z, puffSz, puffSz, rollDeg = u * 42f)

            // Flying wooden plank splinters + broken iron rim chunks with gravity arc
            GLES20.glUniform1f(shaders.unlitUseTexLoc, 0f)
            for (i in 0 until 14) {
                val isIron = i >= 10
                val ang = i * 25.7f + 12f
                val dist = (0.16f + u * (0.95f + (i % 3) * 0.28f))
                val vy0 = 0.48f + (i % 4) * 0.18f
                val lift = vy0 * sin(u * Math.PI.toFloat() * 0.85f) - u * u * 0.72f
                val sx = if (isIron) 0.08f else 0.18f + (i % 3) * 0.05f
                val sy = if (isIron) 0.032f else 0.042f + (i % 2) * 0.014f
                val sz = 0.024f
                val sxPos = c.x + sinDeg(ang) * dist
                val syPos = (c.y + lift).coerceAtLeast(g.pos.y + 0.04f)
                val szPos = c.z + cosDeg(ang) * dist

                if (isIron) {
                    GLES20.glUniform4f(shaders.unlitColorLoc, 0.48f, 0.51f, 0.56f, f * 0.96f)
                } else if (i % 2 == 0) {
                    GLES20.glUniform4f(shaders.unlitColorLoc, 0.56f, 0.39f, 0.22f, f * 0.96f)
                } else {
                    GLES20.glUniform4f(shaders.unlitColorLoc, 0.40f, 0.26f, 0.14f, f * 0.96f)
                }
                Matrix.setIdentityM(modelMat, 0)
                Matrix.translateM(modelMat, 0, sxPos, syPos, szPos)
                Matrix.rotateM(modelMat, 0, ang + u * (160f + i * 24f), 0f, 1f, 0f)
                Matrix.rotateM(modelMat, 0, u * (240f + i * 35f), 1f, 0f, 0f)
                Matrix.rotateM(modelMat, 0, i * 33f + u * 180f, 0f, 0f, 1f)
                Matrix.scaleM(modelMat, 0, sx, sy, sz)
                Matrix.multiplyMM(mvpMat, 0, vpMat, 0, modelMat, 0)
                GLES20.glUniformMatrix4fv(shaders.unlitMvpLoc, 1, false, mvpMat, 0)
                boxMesh.drawUnlit(shaders)
            }
        }
    }
}
