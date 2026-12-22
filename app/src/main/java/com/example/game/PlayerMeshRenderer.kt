package com.example.game

import android.opengl.GLES20
import android.opengl.Matrix
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * Optimized high-polygon renderer matched to the hooded rogue turnaround video:
 *  - Deep matte charcoal hood hugging the head closely with a trailing pointed tail
 *  - Continuous sculpted honey-blonde hair cap with jagged fringe (no disconnected stick cones)
 *  - Flush curved anime eye strips beneath the bangs (no bulging eye spheres)
 *  - Seamless overlapping tapered limbs & trousers (no protruding shoulder/elbow/knee balls)
 *  - Snug espresso leather belt, right-hip satchel pouch, flat X-crossed lower-back sheaths
 *  - Alert slight-crouch default stealth stance + dynamic run, crouch, climb & wall-lean poses
 */
class PlayerMeshRenderer(
    private val boxMesh: GlMesh,
    private val cylMesh: GlMesh,
    private val sphereMesh: GlMesh,
    private val clothTex: Int,
    private val tunicChestTex: Int,
    private val faceTex: Int,
    private val hairTex: Int,
    private val bandageTex: Int,
    private val leatherTex: Int,
    private val chainmailTex: Int,
    private val vikingShieldTex: Int,
    private val vikingBrigandineTex: Int,
    private val vikingFaceTex: Int,
    private val glbPlayerModel: GlbPlayerModel? = null,
    private val glbGuardModel: GlbPlayerModel? = null,
    private val glbDaggerModel: GlbPropModel? = null
) {
    private val hoodShell by lazy(LazyThreadSafetyMode.NONE) { HighPolyCharacterMeshes.createHoodShell() }
    private val hoodRim by lazy(LazyThreadSafetyMode.NONE) { HighPolyCharacterMeshes.createHoodRim() }
    private val hoodLining by lazy(LazyThreadSafetyMode.NONE) { HighPolyCharacterMeshes.createHoodLining() }
    private val shoulderCowl by lazy(LazyThreadSafetyMode.NONE) { HighPolyCharacterMeshes.createShoulderCowl() }
    private val headMesh by lazy(LazyThreadSafetyMode.NONE) { HighPolyCharacterMeshes.createSculptedHead() }
    private val hairCap by lazy(LazyThreadSafetyMode.NONE) { HighPolyCharacterMeshes.createHairCap() }
    private val hairLocks by lazy(LazyThreadSafetyMode.NONE) { HighPolyCharacterMeshes.createHairLocks() }
    private val torsoMesh by lazy(LazyThreadSafetyMode.NONE) { HighPolyCharacterMeshes.createTorso() }
    private val tunicSkirt by lazy(LazyThreadSafetyMode.NONE) { HighPolyCharacterMeshes.createTunicSkirt() }
    private val underTunicSkirt by lazy(LazyThreadSafetyMode.NONE) { HighPolyCharacterMeshes.createUnderTunicSkirt() }
    private val beltRing by lazy(LazyThreadSafetyMode.NONE) { HighPolyCharacterMeshes.createBeltRing(rx = 0.144f, rz = 0.104f, tubeH = 0.026f, tubeW = 0.012f) }
    private val crossStrap by lazy(LazyThreadSafetyMode.NONE) { HighPolyCharacterMeshes.createBeltRing(rx = 0.150f, rz = 0.109f, tubeH = 0.017f, tubeW = 0.009f) }
    private val pouchMesh by lazy(LazyThreadSafetyMode.NONE) { HighPolyCharacterMeshes.createPouch() }
    private val pouchFlap by lazy(LazyThreadSafetyMode.NONE) { HighPolyCharacterMeshes.createPouchFlap() }
    private val shortSleeve by lazy(LazyThreadSafetyMode.NONE) { HighPolyCharacterMeshes.createShortSleeve() }
    private val upperArmMesh by lazy(LazyThreadSafetyMode.NONE) { HighPolyCharacterMeshes.createUpperArm() }
    private val forearmMesh by lazy(LazyThreadSafetyMode.NONE) { HighPolyCharacterMeshes.createForearmBracer() }
    private val forearmStraps by lazy(LazyThreadSafetyMode.NONE) { HighPolyCharacterMeshes.createForearmStraps() }
    private val handWrapMesh by lazy(LazyThreadSafetyMode.NONE) { HighPolyCharacterMeshes.createHandWrapMesh() }
    private val handMesh by lazy(LazyThreadSafetyMode.NONE) { HighPolyCharacterMeshes.createHandMesh() }
    private val thighMesh by lazy(LazyThreadSafetyMode.NONE) { HighPolyCharacterMeshes.createThigh() }
    private val shinMesh by lazy(LazyThreadSafetyMode.NONE) { HighPolyCharacterMeshes.createShin() }
    private val shinStraps by lazy(LazyThreadSafetyMode.NONE) { HighPolyCharacterMeshes.createShinStraps() }
    private val bootMesh by lazy(LazyThreadSafetyMode.NONE) { HighPolyCharacterMeshes.createBoot() }
    private val bootCuff by lazy(LazyThreadSafetyMode.NONE) { HighPolyCharacterMeshes.createBootCuff() }
    private val bootSole by lazy(LazyThreadSafetyMode.NONE) { HighPolyCharacterMeshes.createBootSole() }
    private val detailedBlade by lazy(LazyThreadSafetyMode.NONE) { HighPolyCharacterMeshes.createDetailedDaggerBlade() }
    private val daggerHilt by lazy(LazyThreadSafetyMode.NONE) { HighPolyCharacterMeshes.createDaggerHilt() }
    private val daggerGuard by lazy(LazyThreadSafetyMode.NONE) { HighPolyCharacterMeshes.createCrossguard() }
    private val daggerSheath by lazy(LazyThreadSafetyMode.NONE) { HighPolyCharacterMeshes.createDaggerSheath() }
    private val sheathTip by lazy(LazyThreadSafetyMode.NONE) { HighPolyCharacterMeshes.createSheathTip() }

    // Dedicated high-poly PS2 Viking Guard meshes matched to turnaround sheet
    private val vikingHelm by lazy(LazyThreadSafetyMode.NONE) { HighPolyCharacterMeshes.createVikingHelm() }
    private val vikingAventail by lazy(LazyThreadSafetyMode.NONE) { HighPolyCharacterMeshes.createVikingAventail() }
    private val vikingBeard by lazy(LazyThreadSafetyMode.NONE) { HighPolyCharacterMeshes.createVikingBeard() }
    private val vikingHair by lazy(LazyThreadSafetyMode.NONE) { HighPolyCharacterMeshes.createVikingHair() }
    private val vikingShield by lazy(LazyThreadSafetyMode.NONE) { HighPolyCharacterMeshes.createVikingRoundShield(radius = 0.44f) }
    private val vikingShieldRim by lazy(LazyThreadSafetyMode.NONE) { HighPolyCharacterMeshes.createVikingShieldRim(radius = 0.44f) }
    private val vikingShieldBoss by lazy(LazyThreadSafetyMode.NONE) { HighPolyCharacterMeshes.createVikingShieldBoss() }
    private val vikingFurMantle by lazy(LazyThreadSafetyMode.NONE) { HighPolyCharacterMeshes.createVikingFurMantle() }
    private val vikingScaleShoulder by lazy(LazyThreadSafetyMode.NONE) { HighPolyCharacterMeshes.createVikingScaleShoulder() }
    private val vikingLoinApron by lazy(LazyThreadSafetyMode.NONE) { HighPolyCharacterMeshes.createVikingLoinApron() }
    private val vikingBrigandinePanel by lazy(LazyThreadSafetyMode.NONE) { HighPolyCharacterMeshes.createVikingBrigandinePanel() }
    private val vikingTorso by lazy(LazyThreadSafetyMode.NONE) { HighPolyCharacterMeshes.createVikingTorso() }
    private val vikingBroochDisc by lazy(LazyThreadSafetyMode.NONE) { HighPolyCharacterMeshes.createDiscMesh(radius = 0.050f, thickness = 0.020f, segs = 16) }
    private val vikingSpearHead by lazy(LazyThreadSafetyMode.NONE) { HighPolyCharacterMeshes.createVikingSpearHead() }
    private val vikingHandAxeHead by lazy(LazyThreadSafetyMode.NONE) { HighPolyCharacterMeshes.createVikingHandAxeHead() }

    private val jointSphere by lazy(LazyThreadSafetyMode.NONE) { MeshFactory.createSphere(stacks = 6, slices = 8, insideOut = false) }
    private val detailSphere by lazy(LazyThreadSafetyMode.NONE) { MeshFactory.createSphere(stacks = 4, slices = 6, insideOut = false) }

    val playerTriangleCount: Int = (glbPlayerModel?.triangleCount?.let {
        it + (glbDaggerModel?.triangleCount ?: 0) * 2
    }) ?: run {
        val core = (hoodShell.vertexCount + hoodRim.vertexCount + hoodLining.vertexCount +
            shoulderCowl.vertexCount + headMesh.vertexCount + hairCap.vertexCount +
            hairLocks.vertexCount + torsoMesh.vertexCount + tunicSkirt.vertexCount +
            underTunicSkirt.vertexCount + beltRing.vertexCount + crossStrap.vertexCount +
            pouchMesh.vertexCount + pouchFlap.vertexCount + boxMesh.vertexCount * 10 +
            detailSphere.vertexCount + cylMesh.vertexCount) / 3
        val weapons = ((daggerSheath.vertexCount + sheathTip.vertexCount + daggerHilt.vertexCount +
            daggerGuard.vertexCount + detailSphere.vertexCount + boxMesh.vertexCount * 2) * 2) / 3
        val oneArm = (shortSleeve.vertexCount + upperArmMesh.vertexCount + forearmMesh.vertexCount +
            forearmStraps.vertexCount + handWrapMesh.vertexCount + handMesh.vertexCount) / 3
        val oneLeg = (thighMesh.vertexCount + shinMesh.vertexCount + shinStraps.vertexCount +
            bootMesh.vertexCount + bootCuff.vertexCount + bootSole.vertexCount) / 3
        core + weapons + oneArm * 2 + oneLeg * 2
    }

    val dummyTriangleCount: Int = glbGuardModel?.triangleCount ?: run {
        val core = (headMesh.vertexCount + vikingHelm.vertexCount + vikingAventail.vertexCount +
            vikingBeard.vertexCount + vikingHair.vertexCount + vikingShield.vertexCount +
            vikingShieldRim.vertexCount + vikingShieldBoss.vertexCount + vikingFurMantle.vertexCount +
            vikingScaleShoulder.vertexCount * 2 + vikingLoinApron.vertexCount * 2 +
            vikingBrigandinePanel.vertexCount * 6 + vikingTorso.vertexCount + vikingBroochDisc.vertexCount * 2 +
            beltRing.vertexCount * 2 + daggerSheath.vertexCount * 2 + sheathTip.vertexCount * 2 +
            daggerHilt.vertexCount + boxMesh.vertexCount * 10 + detailSphere.vertexCount * 4 +
            cylMesh.vertexCount * 3 + vikingSpearHead.vertexCount + vikingHandAxeHead.vertexCount) / 3
        val oneArm = (upperArmMesh.vertexCount + forearmMesh.vertexCount + forearmStraps.vertexCount +
            handMesh.vertexCount + jointSphere.vertexCount) / 3
        val oneLeg = (thighMesh.vertexCount + shinMesh.vertexCount + shinStraps.vertexCount +
            bootMesh.vertexCount + bootCuff.vertexCount + bootSole.vertexCount) / 3
        core + oneArm * 2 + oneLeg * 2
    }

    // Exact PS2 PROT_BOY_01 palette (#2E2F32 hood/cowl, #3B3C40 tunic, #5A4E44 trousers, #D9B782 hair, #443832 leather, #8B7355 wraps)
    private val colWhite = floatArrayOf(1f, 1f, 1f, 1f)
    private val colHoodDark = floatArrayOf(0.22f, 0.23f, 0.25f, 1f)
    private val colHoodRim = floatArrayOf(0.20f, 0.21f, 0.23f, 1f)
    private val colHoodInner = floatArrayOf(0.08f, 0.08f, 0.09f, 1f)
    private val colTunic = floatArrayOf(0.28f, 0.29f, 0.31f, 1f)
    private val colUnderTunic = floatArrayOf(0.20f, 0.20f, 0.22f, 1f)
    private val colBelt = floatArrayOf(0.32f, 0.26f, 0.23f, 1f)
    private val colPouch = floatArrayOf(0.39f, 0.31f, 0.25f, 1f)
    private val colPouchFlap = floatArrayOf(0.31f, 0.25f, 0.21f, 1f)
    private val colSheath = floatArrayOf(0.36f, 0.29f, 0.25f, 1f)
    private val colBrass = floatArrayOf(0.76f, 0.62f, 0.36f, 1f)
    private val colDaggerMetal = floatArrayOf(0.76f, 0.79f, 0.84f, 1f)
    private val colSilver = floatArrayOf(0.78f, 0.81f, 0.86f, 1f)
    private val colSkin = floatArrayOf(0.95f, 0.80f, 0.66f, 1f)
    private val colHairTint = floatArrayOf(1.0f, 0.96f, 0.88f, 1f)
    private val colWrapTint = floatArrayOf(0.64f, 0.53f, 0.40f, 1f)
    private val colTrousers = floatArrayOf(0.41f, 0.36f, 0.31f, 1f)
    private val colBoot = floatArrayOf(0.34f, 0.28f, 0.24f, 1f)
    private val colBootSole = floatArrayOf(0.18f, 0.15f, 0.14f, 1f)
    private val colSteel = floatArrayOf(0.88f, 0.91f, 0.96f, 1f)

    // Brushed-steel, riveted brown brigandine & golden-ochre palette matching PS2 Viking Guard sheet
    private val colVikingIron = floatArrayOf(0.72f, 0.75f, 0.79f, 1f)
    private val colVikingDarkIron = floatArrayOf(0.38f, 0.41f, 0.44f, 1f)
    private val colVikingMail = floatArrayOf(0.84f, 0.86f, 0.89f, 1f)
    private val colVikingBrigandine = floatArrayOf(1.0f, 0.94f, 0.88f, 1f)
    private val colVikingFur = floatArrayOf(0.36f, 0.28f, 0.21f, 1f)
    private val colVikingBeard = floatArrayOf(0.76f, 0.55f, 0.32f, 1f)
    private val colVikingHair = floatArrayOf(0.74f, 0.54f, 0.32f, 1f)
    private val colVikingLeather = floatArrayOf(0.46f, 0.29f, 0.18f, 1f)
    private val colVikingBracer = floatArrayOf(0.56f, 0.36f, 0.22f, 1f)
    private val colVikingWood = floatArrayOf(0.58f, 0.42f, 0.26f, 1f)
    private val colVikingPants = floatArrayOf(0.38f, 0.34f, 0.28f, 1f)
    private val colVikingSkin = floatArrayOf(0.86f, 0.69f, 0.56f, 1f)
    private val colVikingSeax = floatArrayOf(0.54f, 0.32f, 0.20f, 1f)
    private val colVikingBronze = floatArrayOf(0.80f, 0.68f, 0.46f, 1f)
    private val colVikingBoot = floatArrayOf(0.42f, 0.29f, 0.19f, 1f)
    private val colShieldDamaged = floatArrayOf(0.88f, 0.80f, 0.72f, 1f)
    private val colShieldCritical = floatArrayOf(0.70f, 0.56f, 0.46f, 1f)
    private val colShieldCrack = floatArrayOf(0.14f, 0.09f, 0.06f, 1f)
    private val colBombBody = floatArrayOf(0.18f, 0.19f, 0.22f, 1f)
    private val colBombSpark = floatArrayOf(1.0f, 0.76f, 0.28f, 1f)
    private val colFuseCord = floatArrayOf(0.74f, 0.60f, 0.36f, 1f)
    private val colDustTie = floatArrayOf(0.36f, 0.24f, 0.14f, 1f)
    private val noEmissive = floatArrayOf(0f, 0f, 0f)
    private val daggerEmissive = floatArrayOf(0.10f, 0.11f, 0.15f)
    private val glbDaggerEmissive = floatArrayOf(0.055f, 0.060f, 0.072f)
    private val glbDaggerTint = FloatArray(4)
    private val playerWorldMat = FloatArray(16)
    private val propBaseMat = FloatArray(16)
    private val propDrawMat = FloatArray(16)
    private val bombSparkEmissive = floatArrayOf(1.0f, 0.56f, 0.12f)
    private val guardStunEmissive = floatArrayOf(0.88f, 0.76f, 0.44f)
    private val guardRedEmissive = floatArrayOf(0.95f, 0.16f, 0.12f)
    private val guardAmberEmissive = floatArrayOf(0.92f, 0.60f, 0.12f)

    companion object {
        const val PLAYER_SCALE = 0.91f
    }

    // Smooth blended joint state across frames (initialized to natural upright standing)
    private var lastAnimTime = 0f
    private var hipY = 0.840f
    private var hipX = 0f
    private var hipRoll = 0f
    private var hipYaw = 0f
    private var hipZ = 0f
    private var torsoPitch = 0f
    private var torsoYaw = 0f
    private var torsoRoll = 0f
    private var headPitch = 0f
    private var headYaw = 0f
    private var lLegSwing = 0f
    private var rLegSwing = 0f
    private var lKneeBend = 2f
    private var rKneeBend = 2f
    private var lFootPitch = 0f
    private var rFootPitch = 0f
    private var lFootRoll = -1.6f
    private var rFootRoll = 1.6f
    private var lLegSpread = 1.6f
    private var rLegSpread = -1.6f
    private var lArmPitch = 0f
    private var rArmPitch = 0f
    private var lArmSpread = 8.5f
    private var rArmSpread = -8.5f
    private var lArmYaw = 0f
    private var rArmYaw = 0f
    private var lElbowBend = 10f
    private var rElbowBend = 10f
    private var lHandFlatWall = 0f
    private var rHandFlatWall = 0f
    private var skirtFlare = 1.0f
    private var skirtPitch = 0f
    private var cowlBob = 0f
    private var sheathRock = 0f
    private var smoothLookSide = 1f
    private var smoothSlideDir = 1f
    private var smoothWallSlideAmt = 0f
    private var wallLeanHoodBlend = 0f
    private var crouchLFootTilt = 0f
    private var crouchRFootTilt = 10f
    private var smoothCrouchAnkleBlend = 0f

    // Per-guard smoothed pose state (avoids instant snapping between patrol, brace, thrust, block, stagger & unarmed)
    private class GuardPoseState {
        var initialized = false
        var lastTime = -1f
        var hipZ = 0f
        var hipYaw = 0f
        var lSw = 0f; var rSw = 0f
        var lKn = 0f; var rKn = 0f
        var lLegSpr = 0f; var rLegSpr = 0f
        var tPitch = 0f; var tYaw = 0f; var tRoll = 0f
        var headP = 0f; var headY = 0f
        var lArmP = 0f; var lArmSpr = 0f; var lArmYaw = 0f; var lElb = 0f
        var rArmP = 0f; var rArmSpr = 0f; var rArmYaw = 0f; var rElb = 0f
        var spearPitch = 0f; var spearRoll = 0f; var spearYaw = 0f
    }
    private val guardPoseStates = HashMap<Int, GuardPoseState>(8)

    private val modelMat = FloatArray(16)
    private val mvpMat = FloatArray(16)
    private val tintedColor = FloatArray(4)
    private var activeShadowMul = 1f
    private val stack = Array(10) { FloatArray(16) }
    private var sp = 0

    private fun push() {
        System.arraycopy(modelMat, 0, stack[sp], 0, 16)
        sp++
    }

    private fun pop() {
        sp--
        System.arraycopy(stack[sp], 0, modelMat, 0, 16)
    }

    private fun drawPart(
        shaders: GlShaders,
        vpMatrix: FloatArray,
        mesh: GlMesh,
        color: FloatArray,
        tx: Float = 0f, ty: Float = 0f, tz: Float = 0f,
        sx: Float = 1f, sy: Float = 1f, sz: Float = 1f,
        rx: Float = 0f, ry: Float = 0f, rz: Float = 0f,
        texId: Int = 0,
        texStrength: Float = 0.85f,
        uvX: Float = 1f,
        uvY: Float = 1f,
        emissive: FloatArray = noEmissive,
        specular: Float = 0.06f
    ) {
        push()
        if (tx != 0f || ty != 0f || tz != 0f) Matrix.translateM(modelMat, 0, tx, ty, tz)
        if (ry != 0f) Matrix.rotateM(modelMat, 0, ry, 0f, 1f, 0f)
        if (rx != 0f) Matrix.rotateM(modelMat, 0, rx, 1f, 0f, 0f)
        if (rz != 0f) Matrix.rotateM(modelMat, 0, rz, 0f, 0f, 1f)
        if (sx != 1f || sy != 1f || sz != 1f) Matrix.scaleM(modelMat, 0, sx, sy, sz)
        Matrix.multiplyMM(mvpMat, 0, vpMatrix, 0, modelMat, 0)

        GLES20.glUniformMatrix4fv(shaders.litMvpLoc, 1, false, mvpMat, 0)
        GLES20.glUniformMatrix4fv(shaders.litModelLoc, 1, false, modelMat, 0)
        if (activeShadowMul < 0.999f) {
            val shade = activeShadowMul
            tintedColor[0] = color[0] * shade * 0.92f
            tintedColor[1] = color[1] * shade * 0.95f
            tintedColor[2] = color[2] * shade
            tintedColor[3] = color[3]
            GLES20.glUniform4fv(shaders.litColorLoc, 1, tintedColor, 0)
        } else {
            GLES20.glUniform4fv(shaders.litColorLoc, 1, color, 0)
        }
        if (texId != 0) {
            shaders.bindTexture0(texId)
            GLES20.glUniform1f(shaders.litUseTexLoc, texStrength)
        } else {
            GLES20.glUniform1f(shaders.litUseTexLoc, 0f)
        }
        GLES20.glUniform2f(shaders.litUvScaleLoc, uvX, uvY)
        GLES20.glUniform3fv(shaders.litEmissiveLoc, 1, emissive, 0)
        GLES20.glUniform1f(shaders.litSpecularLoc, specular)
        mesh.drawLit(shaders)
        pop()
    }

    fun drawPlayer(shaders: GlShaders, vpMatrix: FloatArray, engine: GameEngine) {
        val state = engine.actionState
        val dt = engine.lastFrameDt
        val t = engine.animTime
        lastAnimTime = t
        val wc = engine.walkCycle
        val cc = engine.climbCycle
        val land = engine.landingImpact
        val lean = engine.turnLean
        val weaponsDrawn = when {
            engine.isFinishing && engine.finisherIsLethal -> true
            engine.isSheathingAnim -> if (engine.sheathAnimDrawing) engine.sheathAnimProgress >= 0.42f else engine.sheathAnimProgress < 0.58f
            else -> engine.settings.weaponsDrawn
        }
        // Fade player smoothly to deep shadow after 0.5s in cover while undetected
        activeShadowMul = lerp(1.0f, 0.24f, engine.playerShadowFade.coerceIn(0f, 1f))

        var tHipY = 0.840f
        var tHipX = 0f
        var tHipRoll = 0f
        var tHipYaw = 0f
        var tHipZ = 0f
        var tTorsoPitch = 0f
        var tTorsoYaw = 0f
        var tTorsoRoll = -lean * 0.7f
        var tHeadPitch = 0f
        var tHeadYaw = 0f
        var tLLegSwing = 0f
        var tRLegSwing = 0f
        var tLKneeBend = 2f
        var tRKneeBend = 2f
        var tLFootPitch = 0f
        var tRFootPitch = 0f
        var tLFootRoll = -1.6f
        var tRFootRoll = 1.6f
        var tLLegSpread = 1.6f
        var tRLegSpread = -1.6f
        var tLArmPitch = 0f
        var tRArmPitch = 0f
        var tLArmSpread = 8.5f
        var tRArmSpread = -8.5f
        var tLArmYaw = 0f
        var tRArmYaw = 0f
        var tLElbowBend = 10f
        var tRElbowBend = 10f
        var tLHandFlat = 0f
        var tRHandFlat = 0f
        var tSkirtFlare = 1.0f
        var tSkirtPitch = 0f
        var tCowlBob = 0f
        var tSheathRock = 0f
        var blendSpeed = 12f

        when (state) {
            // === BASE READY STANCE + SLOW DUAL IDLE SEQUENCES (Hood Adjust & Check Weapon; Cross Arms & Scan/Shift) ===
            PlayerActionState.IDLE -> {
                fun smooth(x: Float): Float {
                    val c = x.coerceIn(0f, 1f)
                    return c * c * (3f - 2f * c)
                }

                val breath = sin(t * 1.65f)
                // Natural upright standing: legs straight and grounded, spine straight with ZERO forward lean (0° torso pitch)
                tHipY = 0.840f + breath * 0.002f
                tHipX = 0f
                tHipYaw = 0f
                tHipRoll = 0f
                tTorsoPitch = 0.0f
                tTorsoYaw = 0f
                tTorsoRoll = 0f
                tHeadPitch = 0f
                // Natural subtle ambient look-around left and right during base standing (stay squared on target when locked on)
                val lookAround = if (engine.lockedGuard == null) sin(t * 0.55f) * 24.0f else 0f
                tHeadYaw = lookAround
                tTorsoYaw = lookAround * 0.35f

                // Both feet flat on the ground side-by-side, shoulder-width apart, knees relaxed and nearly straight (2° bend)
                tLLegSwing = 0.0f
                tRLegSwing = 0.0f
                tLKneeBend = 2.0f
                tRKneeBend = 2.0f
                tLLegSpread = 1.6f
                tRLegSpread = -1.6f

                // Flat on ground (pitch and roll cancellation)
                tLFootPitch = 0.0f
                tRFootPitch = 0.0f
                tLFootRoll = -1.6f
                tRFootRoll = 1.6f

                // Natural arms hanging relaxed at the sides (matching Concept Art Step 1: Base Ready)
                tLArmPitch = 0.0f
                tLArmSpread = 8.5f
                tLArmYaw = 0.0f
                tLElbowBend = 10.0f

                tRArmPitch = 0.0f
                tRArmSpread = -8.5f
                tRArmYaw = 0.0f
                tRElbowBend = 10.0f

                tCowlBob = breath * 0.002f
                tSkirtFlare = 1.0f
                tSkirtPitch = 0.0f
                blendSpeed = 14.0f // Snaps smoothly and quickly into natural upright idle from run/walk

                // Slowly blend through the two concept-art idle sequences when standing idle
                val idleElapsed = engine.idleTime
                if (idleElapsed > 3.0f) {
                    val cyc = (idleElapsed - 3.0f) % 22.0f
                    if (cyc < 6.8f) {
                        // Sequence A: Base Ready -> Adjust Hood & Scan -> Check Weapon -> Reset to Base
                        val hoodW = when {
                            cyc < 1.40f -> smooth(cyc / 1.40f)
                            cyc < 3.00f -> 1f
                            cyc < 3.90f -> 1f - smooth((cyc - 3.00f) / 0.90f)
                            else -> 0f
                        }
                        val wpnW = when {
                            cyc < 3.20f -> 0f
                            cyc < 4.30f -> smooth((cyc - 3.20f) / 1.10f)
                            cyc < 5.60f -> 1f
                            cyc < 6.80f -> 1f - smooth((cyc - 5.60f) / 1.20f)
                            else -> 0f
                        }
                        if (hoodW > 0.001f) {
                            val hoodScan = sin(((cyc - 0.7f) * 1.5f)).coerceIn(-1f, 1f)
                            // Left hand reaches up to adjust hood rim at forehead; torso stays completely upright
                            tLArmPitch = lerp(tLArmPitch, 112f, hoodW)
                            tLArmSpread = lerp(tLArmSpread, -3f, hoodW)
                            tLArmYaw = lerp(tLArmYaw, 18f, hoodW)
                            tLElbowBend = lerp(tLElbowBend, 112f, hoodW)
                            tLHandFlat = lerp(tLHandFlat, 0.20f, hoodW)
                            tTorsoPitch = 0.0f // Strictly upright
                            tHeadYaw = lerp(tHeadYaw, -16f + hoodScan * 12f, hoodW)
                            tHeadPitch = lerp(tHeadPitch, -2f, hoodW)
                            tCowlBob += hoodW * 0.005f
                        }
                        if (wpnW > 0.001f) {
                            // Right hand checks weapon at hip; torso stays upright with no forward lean
                            tTorsoPitch = 0.0f // Strictly upright!
                            tHeadPitch = lerp(tHeadPitch, 6f, wpnW) // Gentle glance down toward dagger
                            tHeadYaw = lerp(tHeadYaw, -8f, wpnW)
                            tRArmPitch = lerp(tRArmPitch, 16f, wpnW)
                            tRArmSpread = lerp(tRArmSpread, -10f, wpnW)
                            tRArmYaw = lerp(tRArmYaw, 6f, wpnW)
                            tRElbowBend = lerp(tRElbowBend, 56f, wpnW)
                            tSheathRock = lerp(tSheathRock, 3.0f, wpnW)
                        }
                    } else if (cyc in 9.5f..18.0f) {
                        // Sequence B: Base Ready -> Cross Arms -> Scan & Shift -> Reset to Base
                        val b = cyc - 9.5f // 0..8.5s
                        val crossW = when {
                            b < 1.40f -> smooth(b / 1.40f)
                            b < 7.00f -> 1f
                            b < 8.50f -> 1f - smooth((b - 7.00f) / 1.50f)
                            else -> 0f
                        }
                        val shiftCurve = if (b in 1.4f..7.0f) {
                            sin(((b - 1.4f) / 5.6f) * Math.PI.toFloat())
                        } else 0f
                        val scanDir = if (b in 1.4f..7.0f) {
                            sin(((b - 1.4f) / 5.6f) * Math.PI.toFloat() * 2.0f)
                        } else 0f

                        if (crossW > 0.001f) {
                            tTorsoPitch = 0.0f // Strictly upright!
                            tTorsoYaw = lerp(tTorsoYaw, shiftCurve * 4f, crossW)
                            tHipX = lerp(tHipX, -shiftCurve * 0.015f, crossW)
                            tHipRoll = lerp(tHipRoll, shiftCurve * 1.5f, crossW)
                            tHeadYaw = lerp(tHeadYaw, scanDir * 18f, crossW)
                            tHeadPitch = 0.0f
                            // Fold arms cleanly across chest, torso straight and tall
                            tLArmPitch = lerp(tLArmPitch, 38f, crossW)
                            tLArmSpread = lerp(tLArmSpread, 4f, crossW)
                            tLArmYaw = lerp(tLArmYaw, 32f, crossW)
                            tLElbowBend = lerp(tLElbowBend, 100f, crossW)
                            tRArmPitch = lerp(tRArmPitch, 34f, crossW)
                            tRArmSpread = lerp(tRArmSpread, -4f, crossW)
                            tRArmYaw = lerp(tRArmYaw, 32f, crossW)
                            tRElbowBend = lerp(tRElbowBend, 96f, crossW)
                        }
                    }
                }
            }

            // === COMPACT MGS3-STYLE TACTICAL CROUCH (tight stance, zero back-foot drag) ===
            PlayerActionState.CROUCH_IDLE -> {
                val breath = sin(t * 1.9f)
                // Coiled athletic crouch: 24° forward torso, level gaze (-17° head), feet tucked close under center of mass
                tHipYaw = -4f
                tHipRoll = 0f
                tHipZ = 0f
                tTorsoPitch = 24f + breath * 0.7f
                tTorsoYaw = 4f
                tTorsoRoll = 0f
                tHeadPitch = -17f - breath * 0.4f
                tHeadYaw = 2f + sin(t * 0.55f) * 5f

                // FK-solved compact MGS3 stance (ankleZ: L=+0.229m, R=-0.196m -> 0.425m total split, down from 0.701m):
                // Front (L): bent under chest (74° thigh, 90° knee), boot flat on sole (drop=0.479m)
                // Back  (R): knee bent deeply right below hip (22° thigh, 108° knee, 26° toe pitch), ankle tucked under hip (drop=0.464m)
                tLLegSwing = 74f
                tLKneeBend = 90f
                tLFootPitch = -16f
                tLLegSpread = 2.4f
                tRLegSwing = 22f
                tRKneeBend = 108f
                tRFootPitch = -60f
                tRLegSpread = -2.6f
                crouchLFootTilt = 0f
                crouchRFootTilt = 26f

                val lDrop = 0.33f * cosDeg(tLLegSwing) + 0.32f * cosDeg(tLLegSwing - tLKneeBend) + 0.080f
                val rDrop = 0.33f * cosDeg(tRLegSwing) + 0.32f * cosDeg(tRLegSwing - tRKneeBend) +
                    (0.080f * cosDeg(crouchRFootTilt) + 0.145f * sinDeg(crouchRFootTilt))
                tHipY = (maxOf(lDrop, rDrop) + breath * 0.002f).coerceIn(0.45f, 0.52f)

                // True GLB FK arm angles (world forward = (armP - 8) - torsoP):
                // Left arm forward over/outside front knee (world +18° upper arm, relaxed elbow bend)
                // Right arm hangs down naturally near right hip/thigh (world -2° upper arm)
                tLArmPitch = 50f + breath * 0.7f
                tLArmSpread = 15f
                tLArmYaw = 6f
                tLElbowBend = 72f + breath * 0.7f
                tRArmPitch = 30f - breath * 0.6f
                tRArmSpread = -14f
                tRArmYaw = -6f
                tRElbowBend = 52f + breath * 0.6f

                tSkirtFlare = 1.10f
                tSkirtPitch = 7f
                tCowlBob = -0.015f + breath * 0.002f
                tSheathRock = breath * 0.4f
                blendSpeed = 14f
            }

            PlayerActionState.CROUCH_WALK -> {
                // Glide-tuned 8-frame MGS3 crouch walk:
                // Back foot stays tucked beneath the hip (never trails past -0.196m), max split 0.425m,
                // and hip height glides cleanly between 0.479m and 0.500m (only 2.1cm vertical bob).
                val twoPi = (Math.PI * 2.0).toFloat()
                val phase = (((wc % twoPi) + twoPi) % twoPi) / twoPi * 8f
                val k0 = phase.toInt().coerceIn(0, 7)
                val k1 = (k0 + 1) % 8
                val rawF = phase - k0
                val f = rawF * rawF * (3f - 2f * rawF)

                //                         F0(L plant) F1(L load) F2(pass) F3(R reach) F4(R plant) F5(R load) F6(pass) F7(L reach)
                val kfLSwing = floatArrayOf( 74f,        62f,     46f,     30f,        22f,        34f,     54f,      68f)
                val kfLKnee  = floatArrayOf( 90f,       102f,    106f,    104f,       108f,       106f,    106f,      92f)
                val kfLFootT = floatArrayOf(  0f,         2f,     10f,     20f,        26f,        16f,      6f,      -4f)
                val kfRSwing = floatArrayOf( 22f,        34f,     54f,     68f,        74f,        62f,     46f,      30f)
                val kfRKnee  = floatArrayOf(108f,       106f,    106f,     92f,        90f,       102f,    106f,     104f)
                val kfRFootT = floatArrayOf( 26f,        16f,      6f,     -4f,         0f,         2f,     10f,      20f)
                val kfTorsoP = floatArrayOf( 24f,        25f,     23f,     23f,        24f,        25f,     23f,      23f)
                val kfHeadP  = floatArrayOf(-17f,       -18f,    -16f,    -16f,       -17f,       -18f,    -16f,     -16f)
                val kfHipYaw = floatArrayOf( -4f,        -3f,      0f,      3f,         4f,         3f,      0f,      -3f)
                // True FK arm sway around the coiled pose (always forward-poised, never behind back)
                val kfLArmP  = floatArrayOf( 30f,        29f,     38f,     46f,        50f,        52f,     42f,      34f)
                val kfLElb   = floatArrayOf( 50f,        48f,     58f,     68f,        72f,        74f,     62f,      54f)
                val kfRArmP  = floatArrayOf( 50f,        52f,     42f,     34f,        30f,        29f,     38f,      46f)
                val kfRElb   = floatArrayOf( 72f,        74f,     62f,     54f,        50f,        48f,     58f,      68f)

                tLLegSwing = lerp(kfLSwing[k0], kfLSwing[k1], f)
                tLKneeBend = lerp(kfLKnee[k0], kfLKnee[k1], f)
                tRLegSwing = lerp(kfRSwing[k0], kfRSwing[k1], f)
                tRKneeBend = lerp(kfRKnee[k0], kfRKnee[k1], f)
                crouchLFootTilt = lerp(kfLFootT[k0], kfLFootT[k1], f)
                crouchRFootTilt = lerp(kfRFootT[k0], kfRFootT[k1], f)
                tLFootPitch = (tLLegSwing - tLKneeBend) + crouchLFootTilt
                tRFootPitch = (tRLegSwing - tRKneeBend) + crouchRFootTilt
                tLLegSpread = 2.6f
                tRLegSpread = -2.6f

                tTorsoPitch = lerp(kfTorsoP[k0], kfTorsoP[k1], f)
                tHeadPitch = lerp(kfHeadP[k0], kfHeadP[k1], f)
                tHipYaw = lerp(kfHipYaw[k0], kfHipYaw[k1], f)
                tTorsoYaw = -tHipYaw * 0.85f
                tHipRoll = 0f
                tTorsoRoll = 0f
                tHeadYaw = -tTorsoYaw * 0.55f
                tHipZ = 0f

                val lAnkDrop = if (crouchLFootTilt >= 0f) 0.080f * cosDeg(crouchLFootTilt) + 0.145f * sinDeg(crouchLFootTilt)
                               else 0.080f * cosDeg(-crouchLFootTilt) + 0.066f * sinDeg(-crouchLFootTilt)
                val rAnkDrop = if (crouchRFootTilt >= 0f) 0.080f * cosDeg(crouchRFootTilt) + 0.145f * sinDeg(crouchRFootTilt)
                               else 0.080f * cosDeg(-crouchRFootTilt) + 0.066f * sinDeg(-crouchRFootTilt)
                val lDrop = 0.33f * cosDeg(tLLegSwing) + 0.32f * cosDeg(tLLegSwing - tLKneeBend) + lAnkDrop
                val rDrop = 0.33f * cosDeg(tRLegSwing) + 0.32f * cosDeg(tRLegSwing - tRKneeBend) + rAnkDrop
                tHipY = maxOf(lDrop, rDrop).coerceIn(0.45f, 0.53f)

                tLArmPitch = lerp(kfLArmP[k0], kfLArmP[k1], f)
                tLElbowBend = lerp(kfLElb[k0], kfLElb[k1], f)
                tRArmPitch = lerp(kfRArmP[k0], kfRArmP[k1], f)
                tRElbowBend = lerp(kfRElb[k0], kfRElb[k1], f)
                tLArmSpread = 15f
                tRArmSpread = -15f
                tLArmYaw = 5f + sin(wc) * 3f
                tRArmYaw = -5f + sin(wc) * 3f

                tSkirtFlare = 1.10f + abs(sin(wc)) * 0.025f
                tSkirtPitch = 7f
                tCowlBob = -0.015f + cos(wc * 2f) * 0.002f
                tSheathRock = sin(wc) * 1.4f
                blendSpeed = 14f
            }

            PlayerActionState.WALK -> {
                // Realistic biomechanical walking gait:
                //  wc=0: L swinging mid-stride forward, R planted mid-stance
                //  wc=PI/2 (s=+1,c=0): L heel strike, R toe-off
                val s = sin(wc)
                val c = cos(wc)
                val lSw = maxOf(0f, c)
                val rSw = maxOf(0f, -c)
                val lHeel = maxOf(0f, s)
                val rHeel = maxOf(0f, -s)

                tHipRoll = s * 2.6f
                tHipYaw = -s * 6.5f
                tHipX = -c * 0.016f
                tTorsoYaw = s * 8.0f
                tTorsoPitch = 6.5f + abs(s) * 1.5f
                tTorsoRoll = -s * 2.2f
                tHeadPitch = -4.0f
                tHeadYaw = -s * 3.0f

                tLLegSwing = 2f + s * 25f
                tRLegSwing = 2f - s * 25f
                // Straight near heel strike, smooth 48° ground-clearance bend in mid-swing, soft load cushion after strike
                val lLoad = maxOf(0f, s) * maxOf(0f, -c)
                val rLoad = maxOf(0f, -s) * maxOf(0f, c)
                val lPreSwing = maxOf(0f, -s) * maxOf(0f, c)
                val rPreSwing = maxOf(0f, s) * maxOf(0f, -c)
                tLKneeBend = 6f + lSw * 44f + lLoad * 12f + lPreSwing * 18f
                tRKneeBend = 6f + rSw * 44f + rLoad * 12f + rPreSwing * 18f
                tLLegSpread = 1.0f
                tRLegSpread = -1.0f

                // Anatomical ankle rocker: dorsiflexed toe-up on heel strike, flat mid-stance, plantar push-off
                val lWorldTilt = lHeel * -12f + rHeel * 16f + lSw * 8f
                val rWorldTilt = rHeel * -12f + lHeel * 16f + rSw * 8f
                tLFootPitch = (tLLegSwing - tLKneeBend) + lWorldTilt
                tRFootPitch = (tRLegSwing - tRKneeBend) + rWorldTilt

                val lDrop = 0.39f * cosDeg(tLLegSwing) + 0.365f * cosDeg(tLLegSwing - tLKneeBend)
                val rDrop = 0.39f * cosDeg(tRLegSwing) + 0.365f * cosDeg(tRLegSwing - tRKneeBend)
                tHipY = (0.068f + maxOf(lDrop, rDrop)).coerceIn(0.790f, 0.855f)

                // Natural relaxed pendulum arm swing opposite legs
                val lArmFwd = 0.5f - 0.5f * s
                val rArmFwd = 0.5f + 0.5f * s
                tLArmPitch = lerp(-18f, 22f, lArmFwd)
                tRArmPitch = lerp(-18f, 22f, rArmFwd)
                tLElbowBend = lerp(16f, 36f, lArmFwd)
                tRElbowBend = lerp(16f, 36f, rArmFwd)
                tLArmSpread = 13f
                tRArmSpread = -13f
                tLArmYaw = lerp(-3f, 6f, lArmFwd)
                tRArmYaw = lerp(-3f, 6f, rArmFwd)

                tSkirtFlare = 1.06f + abs(s) * 0.07f
                tSkirtPitch = 7f + abs(s) * 4f
                tCowlBob = -cos(wc * 2f) * 0.006f
                tSheathRock = s * 3.0f
                blendSpeed = 14f
            }

            // === 6-STEP PS2 RUNNING CYCLE (Contact R -> Down -> Push-off -> Flight -> Contact L -> Recovery) ===
            PlayerActionState.RUN -> {
                val twoPi = (kotlin.math.PI * 2.0).toFloat()
                val phase = (((wc % twoPi) + twoPi) % twoPi) / twoPi * 6f
                val k0 = phase.toInt().coerceIn(0, 5)
                val k1 = (k0 + 1) % 6
                val rawF = phase - k0
                val f = rawF * rawF * (3f - 2f * rawF)

                // Keyframe values: [RSwing, RKnee, RFootTilt, LSwing, LKnee, LFootTilt, LArm, LElbow, RArm, RElbow, TorsoPitch, HeadPitch, HipYaw, TorsoYaw, AirLift]
                val kfRSwing = floatArrayOf( 36f,  12f, -36f, -38f, -28f,  40f)
                val kfRKnee  = floatArrayOf( 12f,  38f,   8f,  14f,  64f,  62f)
                val kfRFoot  = floatArrayOf(-12f,   4f,  34f,  28f,  22f,   8f)
                val kfLSwing = floatArrayOf(-28f, -14f,  46f,  44f,  36f, -34f)
                val kfLKnee  = floatArrayOf( 64f,  96f,  72f,  54f,  12f,  10f)
                val kfLFoot  = floatArrayOf( 22f,  18f,   8f,  10f, -12f,  30f)
                val kfLArm   = floatArrayOf( 36f,  12f, -36f, -42f, -34f,  30f)
                val kfLElbow = floatArrayOf( 88f,  92f,  62f,  54f,  66f,  88f)
                val kfRArm   = floatArrayOf(-34f, -12f,  38f,  46f,  36f, -26f)
                val kfRElbow = floatArrayOf( 66f,  84f,  90f,  92f,  88f,  72f)
                val kfTorsoP = floatArrayOf( 14f,  17f,  16f,  13f,  14f,  15f)
                val kfHeadP  = floatArrayOf(-11f, -14f, -13f, -10f, -11f, -12f)
                val kfHipYaw = floatArrayOf( 10f,   3f,  -8f, -12f, -10f,   6f)
                val kfTorsoY = floatArrayOf(-12f,  -4f,  10f,  14f,  12f,  -8f)
                val kfAir    = floatArrayOf(0.000f, 0.000f, 0.022f, 0.062f, 0.000f, 0.022f)

                val s = sin(wc)
                val c = cos(wc)

                tHipRoll = -s * 2.4f
                tHipYaw = lerp(kfHipYaw[k0], kfHipYaw[k1], f)
                tHipX = -c * 0.010f
                tHipZ = 0.010f
                tTorsoPitch = lerp(kfTorsoP[k0], kfTorsoP[k1], f)
                tTorsoYaw = lerp(kfTorsoY[k0], kfTorsoY[k1], f)
                tTorsoRoll = -lean * 0.55f + s * 2.0f
                tHeadPitch = lerp(kfHeadP[k0], kfHeadP[k1], f)
                tHeadYaw = -tTorsoYaw * 0.40f

                tRLegSwing = lerp(kfRSwing[k0], kfRSwing[k1], f)
                tRKneeBend = lerp(kfRKnee[k0], kfRKnee[k1], f)
                val rWorldTilt = lerp(kfRFoot[k0], kfRFoot[k1], f)
                tLLegSwing = lerp(kfLSwing[k0], kfLSwing[k1], f)
                tLKneeBend = lerp(kfLKnee[k0], kfLKnee[k1], f)
                val lWorldTilt = lerp(kfLFoot[k0], kfLFoot[k1], f)
                tLLegSpread = 0.0f
                tRLegSpread = 0.0f

                tLFootPitch = (tLLegSwing - tLKneeBend) + lWorldTilt
                tRFootPitch = (tRLegSwing - tRKneeBend) + rWorldTilt

                val airLift = lerp(kfAir[k0], kfAir[k1], f)
                val lDrop = 0.39f * cosDeg(tLLegSwing) + 0.365f * cosDeg(tLLegSwing - tLKneeBend)
                val rDrop = 0.39f * cosDeg(tRLegSwing) + 0.365f * cosDeg(tRLegSwing - tRKneeBend)
                tHipY = (0.072f + maxOf(lDrop, rDrop) + airLift).coerceIn(0.77f, 0.90f)

                tLArmPitch = lerp(kfLArm[k0], kfLArm[k1], f)
                tLElbowBend = lerp(kfLElbow[k0], kfLElbow[k1], f)
                tRArmPitch = lerp(kfRArm[k0], kfRArm[k1], f)
                tRElbowBend = lerp(kfRElbow[k0], kfRElbow[k1], f)
                val lArmFwd = ((tLArmPitch + 42f) / 88f).coerceIn(0f, 1f)
                val rArmFwd = ((tRArmPitch + 42f) / 88f).coerceIn(0f, 1f)
                tLArmSpread = lerp(13f, 8f, lArmFwd)
                tRArmSpread = -lerp(13f, 8f, rArmFwd)
                tLArmYaw = lerp(-3f, 10f, lArmFwd)
                tRArmYaw = lerp(-3f, 10f, rArmFwd)

                tSkirtFlare = 1.07f + abs(c) * 0.04f
                tSkirtPitch = 9f + abs(c) * 3f
                tCowlBob = -0.003f + airLift * 0.32f
                tSheathRock = s * 4.5f
                blendSpeed = 18f
            }

            PlayerActionState.JUMP -> {
                if (engine.isClimbLeaping) {
                    // Concept Art Frames 1 -> 2 -> 3: Low crouch prep -> explosive upward leap reaching BOTH arms high overhead
                    val k = engine.climbLeapProgress.coerceIn(0f, 1f)
                    val s = k * k * (3f - 2f * k)
                    val prepW = (1f - s).coerceIn(0f, 1f)
                    tHipY = lerp(0.56f, 0.87f, s)
                    tTorsoPitch = lerp(36f, 12f, s)
                    tHeadPitch = lerp(-28f, -32f, s)
                    tLLegSwing = lerp(52f, 64f, s)
                    tLKneeBend = lerp(74f, 88f, s)
                    tRLegSwing = lerp(-18f, -24f, s)
                    tRKneeBend = lerp(42f, 18f, s)
                    tLFootPitch = lerp(-12f, 16f, s)
                    tRFootPitch = lerp(16f, 28f, s)
                    tLArmPitch = lerp(42f, 150f, s)
                    tRArmPitch = lerp(36f, 152f, s)
                    tLArmSpread = lerp(16f, 12f, s)
                    tRArmSpread = -lerp(16f, 12f, s)
                    tLElbowBend = lerp(46f, 16f, s)
                    tRElbowBend = lerp(46f, 16f, s)
                    tLHandFlat = s * 0.92f
                    tRHandFlat = s * 0.92f
                    tSkirtFlare = 1.14f + prepW * 0.04f
                    tSkirtPitch = lerp(16f, -2f, s)
                    blendSpeed = 22f
                } else {
                    tHipY = 0.88f
                    tTorsoPitch = 14f
                    tHeadPitch = -10f
                    tLLegSwing = 44f
                    tLKneeBend = 74f
                    tLFootPitch = -22f
                    tRLegSwing = -20f
                    tRKneeBend = 32f
                    tRFootPitch = 18f
                    tLArmPitch = 52f
                    tRArmPitch = -22f
                    tLArmSpread = 22f
                    tRArmSpread = -22f
                    tLElbowBend = 48f
                    tRElbowBend = 36f
                    tSkirtFlare = 1.22f
                    tSkirtPitch = 16f
                    tSheathRock = 5f
                    blendSpeed = 15f
                }
            }

            // === 7-STEP CONTROLLED DESCENT & LANDING (Steps 1–4 while airborne) ===
            PlayerActionState.FALL -> {
                val ft = (engine.fallElapsed / 0.58f).coerceIn(0f, 1f)
                val flutter = sin(t * 7.0f) * 0.015f
                if (ft < 0.33f) {
                    // Step 1: Ledge Drop-off -> Step 2: Controlled Descent
                    val u = (ft / 0.33f).coerceIn(0f, 1f)
                    val k = u * u * (3f - 2f * u)
                    tHipY = lerp(0.86f, 0.84f, k)
                    tTorsoPitch = lerp(24f, 20f, k)
                    tHeadPitch = lerp(-16f, -14f, k)
                    tLLegSwing = lerp(18f, 18f, k)
                    tLKneeBend = lerp(20f, 38f, k)
                    tRLegSwing = lerp(-28f, 16f, k)
                    tRKneeBend = lerp(26f, 38f, k)
                    tLFootPitch = lerp(-8f, -12f, k)
                    tRFootPitch = lerp(16f, -12f, k)
                    tLLegSpread = lerp(1.5f, 2.5f, k)
                    tRLegSpread = -tLLegSpread
                    tLArmPitch = lerp(28f, -10f, k)
                    tRArmPitch = lerp(-18f, 18f, k)
                    tLArmSpread = lerp(18f, 28f, k)
                    tRArmSpread = -lerp(18f, 28f, k)
                    tLElbowBend = lerp(28f, 34f, k)
                    tRElbowBend = lerp(22f, 30f, k)
                    tSkirtFlare = lerp(1.18f, 1.24f, k)
                    tSkirtPitch = lerp(18f, 22f, k)
                } else if (ft < 0.66f) {
                    // Step 2: Controlled Descent -> Step 3: Airborne Tuck
                    val u = ((ft - 0.33f) / 0.33f).coerceIn(0f, 1f)
                    val k = u * u * (3f - 2f * u)
                    tHipY = lerp(0.84f, 0.78f, k)
                    tTorsoPitch = lerp(20f, 26f, k)
                    tHeadPitch = lerp(-14f, -18f, k)
                    tLLegSwing = lerp(18f, 52f, k)
                    tLKneeBend = lerp(38f, 92f, k)
                    tRLegSwing = lerp(16f, 50f, k)
                    tRKneeBend = lerp(38f, 90f, k)
                    tLFootPitch = lerp(-12f, -18f, k)
                    tRFootPitch = lerp(-12f, -18f, k)
                    tLLegSpread = 2.5f
                    tRLegSpread = -2.5f
                    tLArmPitch = lerp(-10f, 44f, k)
                    tRArmPitch = lerp(18f, 44f, k)
                    tLArmSpread = lerp(28f, 14f, k)
                    tRArmSpread = -lerp(28f, 14f, k)
                    tLElbowBend = lerp(34f, 88f, k)
                    tRElbowBend = lerp(30f, 88f, k)
                    tSkirtFlare = lerp(1.24f, 1.28f, k)
                    tSkirtPitch = lerp(22f, 26f, k)
                } else {
                    // Step 3: Airborne Tuck -> Step 4: Feet-First Brace
                    val u = ((ft - 0.66f) / 0.34f).coerceIn(0f, 1f)
                    val k = u * u * (3f - 2f * u)
                    tHipY = lerp(0.78f, 0.85f, k)
                    tTorsoPitch = lerp(26f, 16f, k)
                    tHeadPitch = lerp(-18f, -12f, k)
                    tLLegSwing = lerp(52f, 20f, k)
                    tLKneeBend = lerp(92f, 24f, k)
                    tRLegSwing = lerp(50f, 8f, k)
                    tRKneeBend = lerp(90f, 18f, k)
                    tLFootPitch = lerp(-18f, -10f, k)
                    tRFootPitch = lerp(-18f, -8f, k)
                    tLLegSpread = lerp(2.5f, 3.0f, k)
                    tRLegSpread = -tLLegSpread
                    tLArmPitch = lerp(44f, 10f, k)
                    tRArmPitch = lerp(44f, 10f, k)
                    tLArmSpread = lerp(14f, 42f, k)
                    tRArmSpread = -lerp(14f, 42f, k)
                    tLElbowBend = lerp(88f, 26f, k)
                    tRElbowBend = lerp(88f, 26f, k)
                    tSkirtFlare = lerp(1.28f, 1.22f, k)
                    tSkirtPitch = lerp(26f, 20f, k)
                }
                tCowlBob = 0.012f + flutter
                tSheathRock = -5f
                blendSpeed = 16f
            }

            PlayerActionState.CLIMB -> {
                if (engine.isClimbingLadder) {
                    // Dedicated vertical wooden-ladder hand-over-hand & knee-forward climbing cycle
                    // Calibrated to 0.38m rung pitch (2*PI = 2 rungs) & rails at ±0.36m
                    val s = sin(cc) // +1 = L high / R low, -1 = R high / L low
                    val c = cos(cc) // >0 during ascending swing on L, <0 on R
                    val dir = if (engine.climbVerticalDir < -0.1f) -1f else 1f
                    val moveBlend = clamp(engine.horizontalSpeed / GameEngine.CLIMB_SPEED, 0f, 1f)

                    val lUp = ((s + 1f) * 0.5f).coerceIn(0f, 1f)
                    val rUp = ((1f - s) * 0.5f).coerceIn(0f, 1f)
                    // Detach pulse when reaching/stepping to the next rung (strongest while moving)
                    val lReachOut = maxOf(0f, c * dir) * moveBlend
                    val rReachOut = maxOf(0f, -c * dir) * moveBlend

                    tHipY = 0.855f + abs(c) * 0.014f * moveBlend
                    tHipX = -s * 0.018f
                    tHipZ = -0.024f - abs(c) * 0.012f * moveBlend
                    tHipRoll = s * 3.8f
                    tHipYaw = s * 6.5f
                    tTorsoPitch = 6.5f + abs(c) * 2.5f * moveBlend
                    tTorsoYaw = -s * 7.0f
                    tTorsoRoll = -s * 2.6f

                    // Look upward toward upper rungs when climbing up, glance down when climbing down
                    tHeadPitch = if (dir >= 0f) -21f else 13f
                    tHeadYaw = c * 7f * dir * moveBlend - s * 4f

                    // Opposite arm moves with opposite foot (lArm follows rUp, rArm follows lUp):
                    // Reach high overhead (148°) -> grip horizontal rung & pull firmly down beside chest (66°)
                    tLArmPitch = lerp(66f, 148f, rUp) - rReachOut * 12f
                    tRArmPitch = lerp(66f, 148f, lUp) - lReachOut * 12f
                    tLElbowBend = lerp(94f, 24f, rUp) + rReachOut * 18f
                    tRElbowBend = lerp(94f, 24f, lUp) + lReachOut * 18f
                    tLArmSpread = 9.5f + rReachOut * 4f
                    tRArmSpread = -9.5f - lReachOut * 4f
                    tLArmYaw = -4f
                    tRArmYaw = -4f
                    // Palms grip rungs horizontally rather than rock-wall sideways splay
                    tLHandFlat = 0.06f
                    tRHandFlat = 0.06f

                    // Knees drive straight forward between ladder rails — never splayed outward
                    tLLegSwing = lerp(18f, 76f, lUp) + lReachOut * 8f
                    tRLegSwing = lerp(18f, 76f, rUp) + rReachOut * 8f
                    tLKneeBend = lerp(18f, 102f, lUp) + lReachOut * 14f
                    tRKneeBend = lerp(18f, 102f, rUp) + rReachOut * 14f
                    tLLegSpread = 5.5f
                    tRLegSpread = -5.5f
                    tLFootPitch = lerp(12f, -14f, lUp)
                    tRFootPitch = lerp(12f, -14f, rUp)
                    tLFootRoll = -3f
                    tRFootRoll = 3f

                    tSkirtFlare = 1.08f + abs(c) * 0.03f
                    tSkirtPitch = 6f
                    tCowlBob = (tHipY - 0.855f) * 0.25f
                    tSheathRock = s * 3.0f
                    blendSpeed = 20f
                } else {
                // 4-step vertical wall-climbing cycle calibrated for CLIMB_STAND_OFF = 0.345m:
                // hands & planted boot toes contact the wall face (z_local ≈ 0.383) while knees splay clear!
                val twoPi = (Math.PI * 2.0).toFloat()
                val rawPhase = (cc % (twoPi * 2f) + twoPi * 2f) % (twoPi * 2f)
                val mirror = if (rawPhase >= twoPi) -1f else 1f
                val u = (rawPhase % twoPi) / twoPi // 0..1 across 4 distinct steps

                fun smooth(t: Float): Float {
                    val c = t.coerceIn(0f, 1f)
                    return c * c * (3f - 2f * c)
                }

                data class ClimbPose(
                    val hipY: Float, val hipZ: Float, val hipRoll: Float, val torsoPitch: Float, val headPitch: Float,
                    val leadArmP: Float, val trailArmP: Float, val leadElbow: Float, val trailElbow: Float,
                    val leadLegP: Float, val trailLegP: Float, val leadKnee: Float, val trailKnee: Float,
                    val leadFootP: Float, val trailFootP: Float
                )

                val pReach = ClimbPose(
                    hipY = 0.855f, hipZ = -0.055f, hipRoll = 5.0f, torsoPitch = 12f, headPitch = -24f,
                    leadArmP = 142f, trailArmP = 112f, leadElbow = 16f, trailElbow = 60f,
                    leadLegP = 72f, trailLegP = 28f, leadKnee = 82f, trailKnee = 26f,
                    leadFootP = 10f, trailFootP = 22f
                )
                val pHang = ClimbPose(
                    hipY = 0.895f, hipZ = -0.050f, hipRoll = 0f, torsoPitch = 10f, headPitch = -26f,
                    leadArmP = 144f, trailArmP = 140f, leadElbow = 18f, trailElbow = 20f,
                    leadLegP = 42f, trailLegP = 30f, leadKnee = 54f, trailKnee = 42f,
                    leadFootP = 20f, trailFootP = 26f
                )
                val pHoist = ClimbPose(
                    hipY = 0.835f, hipZ = -0.052f, hipRoll = -4.5f, torsoPitch = 14f, headPitch = -20f,
                    leadArmP = 122f, trailArmP = 118f, leadElbow = 50f, trailElbow = 54f,
                    leadLegP = 70f, trailLegP = 24f, leadKnee = 82f, trailKnee = 28f,
                    leadFootP = 10f, trailFootP = 24f
                )
                val pFootHold = ClimbPose(
                    hipY = 0.820f, hipZ = -0.055f, hipRoll = -2.0f, torsoPitch = 14f, headPitch = -16f,
                    leadArmP = 116f, trailArmP = 112f, leadElbow = 58f, trailElbow = 62f,
                    leadLegP = 70f, trailLegP = 42f, leadKnee = 84f, trailKnee = 52f,
                    leadFootP = 10f, trailFootP = 18f
                )

                val (a, b, k) = when {
                    u < 0.25f -> Triple(pReach, pHang, smooth(u / 0.25f))
                    u < 0.50f -> Triple(pHang, pHoist, smooth((u - 0.25f) / 0.25f))
                    u < 0.75f -> Triple(pHoist, pFootHold, smooth((u - 0.50f) / 0.25f))
                    else -> Triple(pFootHold, pReach, smooth((u - 0.75f) / 0.25f))
                }

                val strafe = engine.climbStrafeDir
                tHipY = lerp(a.hipY, b.hipY, k)
                tHipZ = lerp(a.hipZ, b.hipZ, k)
                tHipX = mirror * 0.014f
                tHipRoll = lerp(a.hipRoll, b.hipRoll, k) * mirror + strafe * 5f
                tHipYaw = mirror * lerp(a.hipRoll, b.hipRoll, k) * 0.7f
                tTorsoPitch = lerp(a.torsoPitch, b.torsoPitch, k)
                tTorsoYaw = -mirror * 4f
                tTorsoRoll = -tHipRoll * 0.45f - strafe * 4f
                tHeadPitch = lerp(a.headPitch, b.headPitch, k)
                tHeadYaw = mirror * 5f + strafe * 16f

                val leadArm = lerp(a.leadArmP, b.leadArmP, k)
                val trailArm = lerp(a.trailArmP, b.trailArmP, k)
                val leadElb = lerp(a.leadElbow, b.leadElbow, k)
                val trailElb = lerp(a.trailElbow, b.trailElbow, k)
                val leadLeg = lerp(a.leadLegP, b.leadLegP, k)
                val trailLeg = lerp(a.trailLegP, b.trailLegP, k)
                val leadKn = lerp(a.leadKnee, b.leadKnee, k)
                val trailKn = lerp(a.trailKnee, b.trailKnee, k)
                val leadFt = lerp(a.leadFootP, b.leadFootP, k)
                val trailFt = lerp(a.trailFootP, b.trailFootP, k)

                // Mirror left/right sides across alternating climb cycles (opposite arm leads opposite leg)
                if (mirror >= 0f) {
                    tRArmPitch = leadArm; tRElbowBend = leadElb
                    tLArmPitch = trailArm; tLElbowBend = trailElb
                    tLLegSwing = leadLeg; tLKneeBend = leadKn; tLFootPitch = leadFt
                    tRLegSwing = trailLeg; tRKneeBend = trailKn; tRFootPitch = trailFt
                } else {
                    tLArmPitch = leadArm; tLElbowBend = leadElb
                    tRArmPitch = trailArm; tRElbowBend = trailElb
                    tRLegSwing = leadLeg; tRKneeBend = leadKn; tRFootPitch = leadFt
                    tLLegSwing = trailLeg; tLKneeBend = trailKn; tLFootPitch = trailFt
                }
                tLArmSpread = 16f
                tRArmSpread = -16f
                tLHandFlat = 0.94f
                tRHandFlat = 0.94f
                // Keep knees slightly splayed outward so bent knees never clip into the stone face
                tLLegSpread = 20f + maxOf(0f, strafe) * 6f
                tRLegSpread = -20f - maxOf(0f, -strafe) * 6f
                tLFootRoll = -9f
                tRFootRoll = 9f

                // When hanging on the top ledge of a high wall: animated sideways shimmy OR steady idle hang
                if (engine.isHangingOnLedge && abs(engine.climbStrafeDir) > 0.08f) {
                    val sh = engine.ledgeShimmyCycle
                    val sw = sin(sh)
                    val cw = cos(sh)
                    val dir = if (engine.climbStrafeDir >= 0f) 1f else -1f
                    val reachL = maxOf(0f, sw)
                    val reachR = maxOf(0f, -sw)
                    tHipY = 0.870f + abs(cw) * 0.014f
                    tHipZ = -0.048f
                    tHipRoll = -dir * 5f + sw * 4.5f
                    tHipYaw = sw * 5f
                    tTorsoPitch = 13f
                    tTorsoRoll = -tHipRoll * 0.65f
                    tTorsoYaw = -sw * 6f
                    tHeadPitch = -28f
                    tHeadYaw = dir * 28f
                    // Alternating hand release & sideways reach along the stone lip
                    tLArmPitch = 132f + reachL * 14f
                    tRArmPitch = 132f + reachR * 14f
                    tLElbowBend = 16f + reachL * 18f
                    tRElbowBend = 16f + reachR * 18f
                    tLArmSpread = 16f + reachL * 20f
                    tRArmSpread = -16f - reachR * 20f
                    tLArmYaw = sw * 12f
                    tRArmYaw = sw * 12f
                    // Cross-shuffling dangling knees underneath
                    tLLegSwing = 52f + sw * 10f
                    tRLegSwing = 52f - sw * 10f
                    tLKneeBend = 64f + maxOf(0f, cw) * 14f
                    tRKneeBend = 64f + maxOf(0f, -cw) * 14f
                    tLLegSpread = 18f + reachL * 8f
                    tRLegSpread = -18f - reachR * 8f
                    tLFootPitch = 16f + sw * 8f
                    tRFootPitch = 16f - sw * 8f
                } else if (engine.isHangingOnLedge && engine.horizontalSpeed < 0.22f) {
                    val breath = sin(t * 2.2f)
                    tHipY = 0.875f + breath * 0.005f
                    tHipZ = -0.045f
                    tHipRoll = strafe * 4f
                    tTorsoPitch = 14f
                    tTorsoRoll = -strafe * 3f
                    tHeadPitch = -30f
                    tHeadYaw = strafe * 18f
                    tLArmPitch = 138f
                    tRArmPitch = 138f
                    tLElbowBend = 16f
                    tRElbowBend = 16f
                    tLArmSpread = 18f
                    tRArmSpread = -18f
                    tLLegSwing = 56f
                    tLKneeBend = 66f
                    tRLegSwing = 44f
                    tRKneeBend = 54f
                    tLFootPitch = 14f
                    tRFootPitch = 18f
                }

                tSkirtFlare = 1.06f
                tSkirtPitch = -4f
                tCowlBob = (tHipY - 0.84f) * 0.2f
                tSheathRock = mirror * 2.5f
                blendSpeed = 18f
                }
            }

            PlayerActionState.MANTLE -> {
                val p = engine.mantleProgress.coerceIn(0f, 1f)
                if (engine.mantleFromSprint && engine.mantleIsLowVault) {
                    // === 8-STEP SHORT WALL RUNNING CLIMB (STAYS ON TOP) ===
                    // 1: Sprint Approach -> 2: Wall Step Plant -> 3: Hand & Foot Plant -> 4: Upward Launch ->
                    // 5: Knee to Ledge -> 6: Hoist to Surface -> 7: Crouch on Top -> 8: Remain on Top
                    val phase = p * 7f
                    val k0 = phase.toInt().coerceIn(0, 6)
                    val k1 = k0 + 1
                    val rawF = phase - k0
                    val f = rawF * rawF * (3f - 2f * rawF)

                    val kfHipY      = floatArrayOf(0.80f, 0.72f, 0.65f, 0.62f, 0.50f, 0.47f, 0.46f, 0.55f)
                    val kfHipZ      = floatArrayOf(0.01f, -0.02f, -0.03f, -0.03f, -0.02f, -0.01f, 0.00f, 0.00f)
                    val kfTorsoP    = floatArrayOf(  22f,   24f,   38f,   46f,   58f,   64f,   62f,   28f)
                    val kfTorsoY    = floatArrayOf(  -8f,   10f,   14f,   -4f,   -8f,   -4f,    0f,    0f)
                    val kfHeadP     = floatArrayOf( -16f,  -20f,  -30f,  -36f,  -44f,  -48f,  -44f,  -20f)
                    val kfLArm      = floatArrayOf(  42f,  -16f,   56f,   94f,   78f,   72f,   68f,   26f)
                    val kfLElbow    = floatArrayOf(  68f,   58f,   46f,   34f,   26f,   22f,   24f,   48f)
                    val kfLArmSpr   = floatArrayOf(  12f,   16f,   18f,   16f,   16f,   16f,   18f,   22f)
                    val kfLFlat     = floatArrayOf( 0.0f,  0.0f,  0.4f,  1.0f,  1.0f,  1.0f,  1.0f,  0.0f)
                    val kfRArm      = floatArrayOf( -30f,   92f,   72f,   82f,   78f,   72f,   68f,   24f)
                    val kfRElbow    = floatArrayOf(  64f,   32f,   28f,   24f,   26f,   22f,   24f,   48f)
                    val kfRArmSpr   = floatArrayOf( -12f,  -14f,  -14f,  -16f,  -16f,  -16f,  -18f,  -22f)
                    val kfRFlat     = floatArrayOf( 0.0f,  0.4f,  1.0f,  1.0f,  1.0f,  1.0f,  1.0f,  0.0f)
                    val kfLLeg      = floatArrayOf( -26f,  -22f,   16f,   58f,   42f,   58f,   56f,   44f)
                    val kfLKnee     = floatArrayOf(  24f,   20f,   48f,   92f,   82f,  102f,  106f,   88f)
                    val kfLLegSpr   = floatArrayOf(   2f,    4f,    6f,    8f,   10f,   12f,   12f,   11f)
                    val kfLFoot     = floatArrayOf(  20f,   24f,    8f,  -10f,   -6f,  -12f,  -14f,  -14f)
                    val kfRLeg      = floatArrayOf(  44f,   78f,   68f,   32f,   84f,   74f,   62f,   52f)
                    val kfRKnee     = floatArrayOf(  58f,   90f,   84f,   44f,  102f,  108f,  108f,   96f)
                    val kfRLegSpr   = floatArrayOf(  -2f,   -4f,   -6f,   -6f,  -14f,  -12f,  -12f,  -11f)
                    val kfRFoot     = floatArrayOf( -10f,  -16f,   -8f,   22f,  -10f,  -16f,  -14f,  -18f)
                    val kfSkirtF    = floatArrayOf(1.10f, 1.16f, 1.18f, 1.20f, 1.22f, 1.24f, 1.24f, 1.16f)
                    val kfSkirtP    = floatArrayOf(  10f,   14f,   16f,   14f,   18f,   20f,   18f,   10f)

                    tHipY = lerp(kfHipY[k0], kfHipY[k1], f)
                    tHipZ = lerp(kfHipZ[k0], kfHipZ[k1], f)
                    tTorsoPitch = lerp(kfTorsoP[k0], kfTorsoP[k1], f)
                    tTorsoYaw = lerp(kfTorsoY[k0], kfTorsoY[k1], f)
                    tHeadPitch = lerp(kfHeadP[k0], kfHeadP[k1], f)
                    tHeadYaw = -tTorsoYaw * 0.6f
                    tLArmPitch = lerp(kfLArm[k0], kfLArm[k1], f)
                    tLElbowBend = lerp(kfLElbow[k0], kfLElbow[k1], f)
                    tLArmSpread = lerp(kfLArmSpr[k0], kfLArmSpr[k1], f)
                    tLHandFlat = lerp(kfLFlat[k0], kfLFlat[k1], f)
                    tRArmPitch = lerp(kfRArm[k0], kfRArm[k1], f)
                    tRElbowBend = lerp(kfRElbow[k0], kfRElbow[k1], f)
                    tRArmSpread = lerp(kfRArmSpr[k0], kfRArmSpr[k1], f)
                    tRHandFlat = lerp(kfRFlat[k0], kfRFlat[k1], f)
                    tLLegSwing = lerp(kfLLeg[k0], kfLLeg[k1], f)
                    tLKneeBend = lerp(kfLKnee[k0], kfLKnee[k1], f)
                    tLLegSpread = lerp(kfLLegSpr[k0], kfLLegSpr[k1], f)
                    tLFootPitch = lerp(kfLFoot[k0], kfLFoot[k1], f)
                    tRLegSwing = lerp(kfRLeg[k0], kfRLeg[k1], f)
                    tRKneeBend = lerp(kfRKnee[k0], kfRKnee[k1], f)
                    tRLegSpread = lerp(kfRLegSpr[k0], kfRLegSpr[k1], f)
                    tRFootPitch = lerp(kfRFoot[k0], kfRFoot[k1], f)
                    tSkirtFlare = lerp(kfSkirtF[k0], kfSkirtF[k1], f)
                    tSkirtPitch = lerp(kfSkirtP[k0], kfSkirtP[k1], f)
                    tCowlBob = 0.008f
                    tSheathRock = -8f
                    blendSpeed = 28f
                } else if (engine.mantleFromSprint) {
                    // === 8-STEP HIGH WALL RUNNING CLIMB (STAYS ON TOP) ===
                    // 1: Approach Run -> 2: Wall Foot Plant -> 3: Vertical Drive -> 4: Ledge Grab ->
                    // 5: Pull-Up & Press -> 6: Leg Hook -> 7: Hoist to Top -> 8: Remain on Top
                    val phase = p * 7f
                    val k0 = phase.toInt().coerceIn(0, 6)
                    val k1 = k0 + 1
                    val rawF = phase - k0
                    val f = rawF * rawF * (3f - 2f * rawF)

                    val kfHipY      = floatArrayOf(0.80f, 0.72f, 0.82f, 0.78f, 0.62f, 0.50f, 0.45f, 0.55f)
                    val kfHipZ      = floatArrayOf(0.01f, -0.02f, -0.04f, -0.05f, -0.03f, -0.02f, 0.00f, 0.00f)
                    val kfTorsoP    = floatArrayOf(  24f,   26f,   12f,   18f,   48f,   64f,   68f,   28f)
                    val kfTorsoY    = floatArrayOf( -10f,    8f,    0f,    0f,   -4f,  -12f,   -4f,    0f)
                    val kfHeadP     = floatArrayOf( -18f,  -34f,  -36f,  -28f,  -38f,  -48f,  -50f,  -20f)
                    val kfLArm      = floatArrayOf(  44f,   92f,  152f,  136f,   84f,   76f,   80f,   26f)
                    val kfLElbow    = floatArrayOf(  72f,   38f,   16f,   34f,   56f,   26f,   18f,   48f)
                    val kfLArmSpr   = floatArrayOf(  12f,   14f,   16f,   18f,   18f,   16f,   16f,   22f)
                    val kfLFlat     = floatArrayOf( 0.0f,  1.0f,  1.0f,  1.0f,  1.0f,  1.0f,  1.0f,  0.0f)
                    val kfRArm      = floatArrayOf( -34f,   58f,  156f,  136f,   84f,   76f,   80f,   24f)
                    val kfRElbow    = floatArrayOf(  64f,   66f,   14f,   34f,   56f,   26f,   18f,   48f)
                    val kfRArmSpr   = floatArrayOf( -12f,  -14f,  -16f,  -18f,  -18f,  -16f,  -16f,  -22f)
                    val kfRFlat     = floatArrayOf( 0.0f,  0.3f,  1.0f,  1.0f,  1.0f,  1.0f,  1.0f,  0.0f)
                    val kfLLeg      = floatArrayOf( -28f,  -22f,   72f,   32f,   42f,   32f,   62f,   44f)
                    val kfLKnee     = floatArrayOf(  22f,   24f,   96f,   54f,   78f,   82f,  104f,   88f)
                    val kfLLegSpr   = floatArrayOf(   2f,    4f,    8f,   10f,   12f,   10f,   12f,   11f)
                    val kfLFoot     = floatArrayOf(  22f,   24f,  -10f,   12f,   12f,    8f,  -12f,  -14f)
                    val kfRLeg      = floatArrayOf(  48f,   82f,   26f,   24f,   38f,   84f,   68f,   52f)
                    val kfRKnee     = floatArrayOf(  64f,   88f,   32f,   48f,   72f,   88f,  106f,   96f)
                    val kfRLegSpr   = floatArrayOf(  -2f,   -4f,   -6f,  -10f,  -12f,  -20f,  -12f,  -11f)
                    val kfRFoot     = floatArrayOf( -10f,  -18f,   28f,   16f,   14f,  -12f,  -16f,  -18f)
                    val kfSkirtF    = floatArrayOf(1.10f, 1.16f, 1.14f, 1.12f, 1.18f, 1.24f, 1.24f, 1.16f)
                    val kfSkirtP    = floatArrayOf(  10f,   12f,    4f,    6f,   14f,   20f,   20f,   10f)

                    tHipY = lerp(kfHipY[k0], kfHipY[k1], f)
                    tHipZ = lerp(kfHipZ[k0], kfHipZ[k1], f)
                    tTorsoPitch = lerp(kfTorsoP[k0], kfTorsoP[k1], f)
                    tTorsoYaw = lerp(kfTorsoY[k0], kfTorsoY[k1], f)
                    tHeadPitch = lerp(kfHeadP[k0], kfHeadP[k1], f)
                    tHeadYaw = -tTorsoYaw * 0.6f
                    tLArmPitch = lerp(kfLArm[k0], kfLArm[k1], f)
                    tLElbowBend = lerp(kfLElbow[k0], kfLElbow[k1], f)
                    tLArmSpread = lerp(kfLArmSpr[k0], kfLArmSpr[k1], f)
                    tLHandFlat = lerp(kfLFlat[k0], kfLFlat[k1], f)
                    tRArmPitch = lerp(kfRArm[k0], kfRArm[k1], f)
                    tRElbowBend = lerp(kfRElbow[k0], kfRElbow[k1], f)
                    tRArmSpread = lerp(kfRArmSpr[k0], kfRArmSpr[k1], f)
                    tRHandFlat = lerp(kfRFlat[k0], kfRFlat[k1], f)
                    tLLegSwing = lerp(kfLLeg[k0], kfLLeg[k1], f)
                    tLKneeBend = lerp(kfLKnee[k0], kfLKnee[k1], f)
                    tLLegSpread = lerp(kfLLegSpr[k0], kfLLegSpr[k1], f)
                    tLFootPitch = lerp(kfLFoot[k0], kfLFoot[k1], f)
                    tRLegSwing = lerp(kfRLeg[k0], kfRLeg[k1], f)
                    tRKneeBend = lerp(kfRKnee[k0], kfRKnee[k1], f)
                    tRLegSpread = lerp(kfRLegSpr[k0], kfRLegSpr[k1], f)
                    tRFootPitch = lerp(kfRFoot[k0], kfRFoot[k1], f)
                    tSkirtFlare = lerp(kfSkirtF[k0], kfSkirtF[k1], f)
                    tSkirtPitch = lerp(kfSkirtP[k0], kfSkirtP[k1], f)
                    tCowlBob = 0.008f
                    tSheathRock = -7f
                    blendSpeed = 28f
                } else {
                    // === 10-FRAME WALL CLIMB & MANTLE (Frames 4 -> 5 -> 6 -> 7 -> 8 -> 9 -> 10 concept sheet) ===
                    // 4: Two-hand ledge hang -> 5: Pull-up tuck -> 6: Chest-over-lip -> 7: One-leg-up/one-hanging crouch press ->
                    // 8-9: Push-up clearing edge -> 10: Low stealth crouch landing on top
                    val stops      = floatArrayOf(0.00f, 0.16f, 0.34f, 0.52f, 0.68f, 0.84f, 1.00f)
                    val kfHipY     = floatArrayOf(0.86f, 0.80f, 0.72f, 0.52f, 0.50f, 0.49f, 0.53f)
                    val kfHipZ     = floatArrayOf(-0.05f, -0.05f, -0.04f, -0.02f, -0.01f, 0.00f, -0.01f)
                    val kfTorsoP   = floatArrayOf( 12f,   16f,   28f,   46f,   50f,   46f,   36f)
                    val kfHeadP    = floatArrayOf(-26f,  -28f,  -30f,  -36f,  -40f,  -36f,  -30f)
                    val kfLArmP    = floatArrayOf(146f,  126f,  106f,   76f,   72f,   62f,   34f)
                    val kfRArmP    = floatArrayOf(146f,  126f,  106f,   76f,   72f,   62f,   30f)
                    val kfLElb     = floatArrayOf( 18f,   70f,   78f,   34f,   26f,   30f,   44f)
                    val kfRElb     = floatArrayOf( 18f,   70f,   78f,   34f,   26f,   30f,   40f)
                    val kfLArmSpr  = floatArrayOf( 14f,   16f,   18f,   16f,   16f,   18f,   14f)
                    val kfRArmSpr  = floatArrayOf(-14f,  -16f,  -18f,  -16f,  -16f,  -18f,  -14f)
                    val kfHandFlat = floatArrayOf(1.0f,  1.0f,  1.0f,  1.0f,  1.0f,  0.85f, 0.0f)
                    // Lead leg (L) tucks up high onto top stone lip by F7; trail leg (R) stays hanging down wall side in F7-F8!
                    val kfLLeg     = floatArrayOf( 46f,   74f,   78f,   82f,   80f,   70f,   62f)
                    val kfLKnee    = floatArrayOf( 58f,   96f,  104f,  116f,  112f,   98f,   86f)
                    val kfRLeg     = floatArrayOf( 20f,   44f,   26f,   -6f,   10f,   38f,   48f)
                    val kfRKnee    = floatArrayOf( 32f,   72f,   56f,   26f,   44f,   78f,   88f)
                    val kfLLegSpr  = floatArrayOf( 12f,   14f,   14f,   12f,   12f,   10f,    6f)
                    val kfRLegSpr  = floatArrayOf(-12f,  -14f,  -14f,  -12f,  -12f,  -10f,   -6f)
                    val kfLFoot    = floatArrayOf( 16f,   12f,   10f,  -18f,  -16f,  -18f,  -22f)
                    val kfRFoot    = floatArrayOf( 22f,   18f,   20f,   28f,   22f,   10f,  -16f)
                    val kfSkirtF   = floatArrayOf(1.08f, 1.12f, 1.16f, 1.20f, 1.20f, 1.18f, 1.14f)
                    val kfSkirtP   = floatArrayOf(  2f,    6f,   12f,   18f,   18f,   16f,   14f)

                    var idx = 0
                    while (idx < stops.size - 2 && p > stops[idx + 1]) idx++
                    val u = ((p - stops[idx]) / (stops[idx + 1] - stops[idx]).coerceAtLeast(1e-4f)).coerceIn(0f, 1f)
                    val s = u * u * (3f - 2f * u)

                    tHipY = lerp(kfHipY[idx], kfHipY[idx + 1], s)
                    tHipZ = lerp(kfHipZ[idx], kfHipZ[idx + 1], s)
                    tTorsoPitch = lerp(kfTorsoP[idx], kfTorsoP[idx + 1], s)
                    tHeadPitch = lerp(kfHeadP[idx], kfHeadP[idx + 1], s)
                    tLArmPitch = lerp(kfLArmP[idx], kfLArmP[idx + 1], s)
                    tRArmPitch = lerp(kfRArmP[idx], kfRArmP[idx + 1], s)
                    tLElbowBend = lerp(kfLElb[idx], kfLElb[idx + 1], s)
                    tRElbowBend = lerp(kfRElb[idx], kfRElb[idx + 1], s)
                    tLArmSpread = lerp(kfLArmSpr[idx], kfLArmSpr[idx + 1], s)
                    tRArmSpread = lerp(kfRArmSpr[idx], kfRArmSpr[idx + 1], s)
                    tLHandFlat = lerp(kfHandFlat[idx], kfHandFlat[idx + 1], s)
                    tRHandFlat = lerp(kfHandFlat[idx], kfHandFlat[idx + 1], s)
                    tLLegSwing = lerp(kfLLeg[idx], kfLLeg[idx + 1], s)
                    tLKneeBend = lerp(kfLKnee[idx], kfLKnee[idx + 1], s)
                    tRLegSwing = lerp(kfRLeg[idx], kfRLeg[idx + 1], s)
                    tRKneeBend = lerp(kfRKnee[idx], kfRKnee[idx + 1], s)
                    tLLegSpread = lerp(kfLLegSpr[idx], kfLLegSpr[idx + 1], s)
                    tRLegSpread = lerp(kfRLegSpr[idx], kfRLegSpr[idx + 1], s)
                    tLFootPitch = lerp(kfLFoot[idx], kfLFoot[idx + 1], s)
                    tRFootPitch = lerp(kfRFoot[idx], kfRFoot[idx + 1], s)
                    tSkirtFlare = lerp(kfSkirtF[idx], kfSkirtF[idx + 1], s)
                    tSkirtPitch = lerp(kfSkirtP[idx], kfSkirtP[idx + 1], s)
                    tCowlBob = 0.006f
                    blendSpeed = 24f
                }
            }

            PlayerActionState.STEP_UP -> {
                // Dedicated 3-phase step-over for small obstacles <= 35% of STAND_HEIGHT (no hands on stone!):
                // 0.00..0.38: Lead knee lifts high over lip, trailing leg pushes off lower floor, torso leans in
                // 0.38..0.72: Lead foot plants firmly on raised top, weight drives forward, trailing knee lifts clear
                // 0.72..1.00: Both feet level smoothly into upright stride
                val p = engine.stepUpProgress.coerceIn(0f, 1f)
                val hScale = (engine.stepUpHeightDelta / GameEngine.STEP_OVER_MAX_HEIGHT).coerceIn(0.42f, 1.0f)
                val leadSwing: Float
                val leadKnee: Float
                val leadFoot: Float
                val trailSwing: Float
                val trailKnee: Float
                val trailFoot: Float
                val leadArm: Float
                val trailArm: Float
                val leadElb: Float
                val trailElb: Float

                if (p < 0.38f) {
                    val k = p / 0.38f
                    val s = k * k * (3f - 2f * k)
                    tHipY = lerp(0.840f, 0.800f - hScale * 0.045f, s)
                    tTorsoPitch = lerp(8f, 14f + hScale * 10f, s)
                    tHeadPitch = lerp(-6f, -12f - hScale * 4f, s)
                    leadSwing = lerp(16f, 48f + hScale * 34f, s)
                    leadKnee = lerp(24f, 64f + hScale * 42f, s)
                    leadFoot = lerp(-8f, -14f, s)
                    trailSwing = lerp(-8f, -24f, s)
                    trailKnee = lerp(16f, 10f, s)
                    trailFoot = lerp(8f, 28f, s)
                    leadArm = lerp(-12f, -28f, s)
                    trailArm = lerp(14f, 40f, s)
                    leadElb = lerp(22f, 34f, s)
                    trailElb = lerp(28f, 54f, s)
                    tSkirtFlare = lerp(1.06f, 1.18f, s)
                    tSkirtPitch = lerp(8f, 16f, s)
                } else if (p < 0.72f) {
                    val k = (p - 0.38f) / 0.34f
                    val s = k * k * (3f - 2f * k)
                    tHipY = lerp(0.800f - hScale * 0.045f, 0.842f, s)
                    tTorsoPitch = lerp(14f + hScale * 10f, 11f, s)
                    tHeadPitch = lerp(-12f - hScale * 4f, -8f, s)
                    leadSwing = lerp(48f + hScale * 34f, 14f, s)
                    leadKnee = lerp(64f + hScale * 42f, 20f, s)
                    leadFoot = lerp(-14f, -6f, s)
                    trailSwing = lerp(-24f, 34f + hScale * 22f, s)
                    trailKnee = lerp(10f, 56f + hScale * 34f, s)
                    trailFoot = lerp(28f, -10f, s)
                    leadArm = lerp(-28f, 20f, s)
                    trailArm = lerp(40f, -16f, s)
                    leadElb = lerp(34f, 40f, s)
                    trailElb = lerp(54f, 24f, s)
                    tSkirtFlare = lerp(1.18f, 1.14f, s)
                    tSkirtPitch = lerp(16f, 10f, s)
                } else {
                    val k = (p - 0.72f) / 0.28f
                    val s = k * k * (3f - 2f * k)
                    tHipY = lerp(0.842f, 0.840f, s)
                    tTorsoPitch = lerp(11f, 5f, s)
                    tHeadPitch = lerp(-8f, -3f, s)
                    leadSwing = lerp(14f, 0f, s)
                    leadKnee = lerp(20f, 6f, s)
                    leadFoot = lerp(-6f, 0f, s)
                    trailSwing = lerp(34f + hScale * 22f, 6f, s)
                    trailKnee = lerp(56f + hScale * 34f, 10f, s)
                    trailFoot = lerp(-10f, -2f, s)
                    leadArm = lerp(20f, 2f, s)
                    trailArm = lerp(-16f, -2f, s)
                    leadElb = lerp(40f, 16f, s)
                    trailElb = lerp(24f, 16f, s)
                    tSkirtFlare = lerp(1.14f, 1.04f, s)
                    tSkirtPitch = lerp(10f, 4f, s)
                }

                if (engine.stepUpLeadLeft) {
                    tLLegSwing = leadSwing; tLKneeBend = leadKnee; tLFootPitch = leadFoot
                    tRLegSwing = trailSwing; tRKneeBend = trailKnee; tRFootPitch = trailFoot
                    tLArmPitch = leadArm; tLElbowBend = leadElb
                    tRArmPitch = trailArm; tRElbowBend = trailElb
                    tTorsoYaw = lerp(-6f, 4f, p)
                    tHipRoll = sin(p * Math.PI.toFloat()) * 3.2f
                } else {
                    tRLegSwing = leadSwing; tRKneeBend = leadKnee; tRFootPitch = leadFoot
                    tLLegSwing = trailSwing; tLKneeBend = trailKnee; tLFootPitch = trailFoot
                    tRArmPitch = leadArm; tRElbowBend = leadElb
                    tLArmPitch = trailArm; tLElbowBend = trailElb
                    tTorsoYaw = lerp(6f, -4f, p)
                    tHipRoll = -sin(p * Math.PI.toFloat()) * 3.2f
                }
                tLLegSpread = 2.0f
                tRLegSpread = -2.0f
                tLArmSpread = 14f
                tRArmSpread = -14f
                tLHandFlat = 0f
                tRHandFlat = 0f
                tCowlBob = sin(p * Math.PI.toFloat()) * 0.010f
                tSheathRock = sin(p * Math.PI.toFloat()) * 3.5f
                blendSpeed = 24f
            }

            PlayerActionState.COVER_DASH -> {
                val p = engine.dashProgress
                val low = engine.dashIsLow
                val strides = (engine.activeDashDistance / 0.85f).coerceIn(1.6f, 4.5f)
                val phase = p * Math.PI.toFloat() * strides
                val s = sin(phase)
                val c = cos(phase)
                val arcDip = sin(p * Math.PI.toFloat())
                tHipY = (if (low) 0.56f else 0.75f) - arcDip * 0.03f + abs(c) * 0.038f
                tHipRoll = s * 4.5f
                tHipYaw = -s * 9f
                tTorsoPitch = (if (low) 46f else 34f) + arcDip * 5f
                tTorsoYaw = s * 12f
                tHeadPitch = if (low) -32f else -24f
                tHeadYaw = -s * 4f
                tLLegSwing = 16f + s * 44f
                tRLegSwing = 16f - s * 44f
                tLKneeBend = 32f + maxOf(0f, c) * 52f + maxOf(0f, s) * 18f
                tRKneeBend = 32f + maxOf(0f, -c) * 52f + maxOf(0f, -s) * 18f
                tLFootPitch = -s * 16f
                tRFootPitch = s * 16f
                tLLegSpread = 1.5f
                tRLegSpread = -1.5f
                tLArmPitch = -s * 40f + 12f
                tRArmPitch = s * 40f + 12f
                tLArmSpread = 18f
                tRArmSpread = -18f
                tLElbowBend = 74f + maxOf(0f, -s) * 20f
                tRElbowBend = 74f + maxOf(0f, s) * 20f
                tSkirtFlare = 1.24f + arcDip * 0.08f
                tSkirtPitch = 24f
                tCowlBob = -0.008f + abs(c) * 0.012f
                tSheathRock = s * 5.5f
                blendSpeed = 16f
            }

            // === 10-STEP PS2 HELL SWEEP (Stance & Dash -> Crouch Load -> Contact -> Spin -> Recovery Re-Stance) ===
            PlayerActionState.HELL_SWEEP -> {
                fun sm(x: Float): Float {
                    val c = x.coerceIn(0f, 1f)
                    return c * c * (3f - 2f * c)
                }
                val p = engine.hellSweepProgress.coerceIn(0f, 1f)
                // Keyframe stops matching the 10-step concept sheet:
                // 0: Step 1 Stance & Dash (0.00)
                // 1: Step 2 Crouch Spin Init (0.16)
                // 2: Step 3 Low Rotation Load (0.26)
                // 3: Step 4 Hell Sweep Contact (0.35)
                // 4: Step 5 Guard Ankle Swept (0.46)
                // 5: Step 6 Spinning Follow-Through (0.58)
                // 6: Step 7 Mid-Air Rotation / High Whip (0.70)
                // 7: Step 8 Guard Hard Impact / Low Arrest (0.80)
                // 8: Step 9 Recovery Spin (0.90)
                // 9: Step 10 Combat Re-Stance (1.00)
                val stops = floatArrayOf(0.00f, 0.13f, 0.22f, 0.29f, 0.39f, 0.49f, 0.59f, 0.70f, 0.84f, 1.00f)
                val kfHipY   = floatArrayOf(0.76f, 0.38f, 0.34f, 0.33f, 0.33f, 0.34f, 0.38f, 0.42f, 0.64f, 0.79f)
                val kfTorsoP = floatArrayOf(22f,   56f,   62f,   60f,   58f,   54f,   46f,   44f,   28f,   12f)
                val kfTorsoY = floatArrayOf(14f,  -18f,  -36f,   22f,   28f,   24f,   18f,  -10f,  -12f,    8f)
                val kfTorsoR = floatArrayOf( 0f,    6f,   10f,  -14f,  -16f,  -14f,  -12f,    4f,    0f,    0f)
                val kfHeadP  = floatArrayOf(-16f, -38f,  -40f,  -38f,  -36f,  -34f,  -30f,  -28f,  -18f,   -8f)
                val kfHeadY  = floatArrayOf(-10f,  16f,   30f,  -20f,  -24f,  -18f,  -12f,    8f,   10f,   -6f)
                // Sweeping LEFT leg lashes straight out sideways/forward along ankle height
                val kfLSwing = floatArrayOf(38f,   54f,   62f,   82f,   84f,   78f,   94f,   58f,   36f,   22f)
                val kfLKnee  = floatArrayOf(46f,  104f,  122f,    6f,    5f,   12f,   18f,   96f,   62f,   24f)
                val kfLSprd  = floatArrayOf( 8f,   14f,   22f,   30f,   34f,   28f,   22f,   12f,    8f,    6f)
                val kfLFoot  = floatArrayOf(-12f,  18f,   24f,   30f,   32f,   26f,   16f,  -16f,  -12f,   -8f)
                // Pivot RIGHT leg crouched low beneath torso
                val kfRSwing = floatArrayOf(-16f,  60f,   64f,   64f,   62f,   60f,   58f,   56f,   22f,  -10f)
                val kfRKnee  = floatArrayOf(34f,  126f,  132f,  130f,  128f,  126f,  122f,  118f,   48f,   18f)
                val kfRSprd  = floatArrayOf(-8f,  -14f,  -16f,  -16f,  -16f,  -14f,  -12f,  -10f,   -8f,   -6f)
                val kfRFoot  = floatArrayOf(14f,   30f,   34f,   34f,   34f,   32f,   28f,   26f,  -10f,    8f)
                // RIGHT arm plants onto cobblestones for low pivot spin support (Steps 2–8)
                val kfRArmP  = floatArrayOf(-18f,  58f,   74f,   76f,   72f,   64f,   48f,   52f,   22f,  -10f)
                val kfRArmS  = floatArrayOf(-20f, -14f,  -18f,  -22f,  -24f,  -22f,  -28f,  -18f,  -22f,  -16f)
                val kfRElb   = floatArrayOf(38f,   24f,   14f,   12f,   14f,   18f,   30f,   26f,   52f,   30f)
                val kfRFlat  = floatArrayOf(0f,   0.85f, 0.96f, 0.98f, 0.95f, 0.85f, 0.40f, 0.72f, 0.15f,   0f)
                // LEFT arm swings wide back for rotational torque
                val kfLArmP  = floatArrayOf(36f,  -38f,  -52f,  -60f,  -56f,  -48f,  -30f,   18f,   42f,   28f)
                val kfLArmS  = floatArrayOf(18f,   42f,   56f,   66f,   64f,   54f,   42f,   28f,   20f,   16f)
                val kfLElb   = floatArrayOf(68f,   40f,   28f,   22f,   24f,   32f,   46f,   58f,   72f,   56f)

                var idx = 0
                while (idx < stops.size - 2 && p > stops[idx + 1]) idx++
                val span = (stops[idx + 1] - stops[idx]).coerceAtLeast(1e-4f)
                val k = sm((p - stops[idx]) / span)

                tHipY = lerp(kfHipY[idx], kfHipY[idx + 1], k)
                tTorsoPitch = lerp(kfTorsoP[idx], kfTorsoP[idx + 1], k)
                tTorsoYaw = lerp(kfTorsoY[idx], kfTorsoY[idx + 1], k)
                tTorsoRoll = lerp(kfTorsoR[idx], kfTorsoR[idx + 1], k)
                tHeadPitch = lerp(kfHeadP[idx], kfHeadP[idx + 1], k)
                tHeadYaw = lerp(kfHeadY[idx], kfHeadY[idx + 1], k)
                tLLegSwing = lerp(kfLSwing[idx], kfLSwing[idx + 1], k)
                tLKneeBend = lerp(kfLKnee[idx], kfLKnee[idx + 1], k)
                tLLegSpread = lerp(kfLSprd[idx], kfLSprd[idx + 1], k)
                tLFootPitch = lerp(kfLFoot[idx], kfLFoot[idx + 1], k)
                tRLegSwing = lerp(kfRSwing[idx], kfRSwing[idx + 1], k)
                tRKneeBend = lerp(kfRKnee[idx], kfRKnee[idx + 1], k)
                tRLegSpread = lerp(kfRSprd[idx], kfRSprd[idx + 1], k)
                tRFootPitch = lerp(kfRFoot[idx], kfRFoot[idx + 1], k)
                tRArmPitch = lerp(kfRArmP[idx], kfRArmP[idx + 1], k)
                tRArmSpread = lerp(kfRArmS[idx], kfRArmS[idx + 1], k)
                tRElbowBend = lerp(kfRElb[idx], kfRElb[idx + 1], k)
                tRHandFlat = lerp(kfRFlat[idx], kfRFlat[idx + 1], k)
                tLArmPitch = lerp(kfLArmP[idx], kfLArmP[idx + 1], k)
                tLArmSpread = lerp(kfLArmS[idx], kfLArmS[idx + 1], k)
                tLElbowBend = lerp(kfLElb[idx], kfLElb[idx + 1], k)
                tLHandFlat = 0f
                tSkirtFlare = lerp(1.16f, 1.34f, sin(p * Math.PI.toFloat()))
                tSkirtPitch = 20f
                tCowlBob = -0.008f
                tSheathRock = sin(p * Math.PI.toFloat() * 2f) * 8f
                blendSpeed = 28f
            }

            // === 7-STEP HIT / 8-STEP BLOCKED SPINNING KICK ===
            PlayerActionState.SPIN_KICK -> {
                fun sm(x: Float): Float {
                    val c = x.coerceIn(0f, 1f)
                    return c * c * (3f - 2f * c)
                }
                val p = engine.spinKickProgress.coerceIn(0f, 1f)
                val blocked = engine.spinKickIsBlocked
                if (!blocked) {
                    // 7-Step Hit Variation: Stance & Pivot -> Back Turn -> Spin Load -> Kick Impact -> Follow-through -> Low Recoil -> Re-Stance
                    val stops    = floatArrayOf(0.00f, 0.14f, 0.28f, 0.42f, 0.58f, 0.78f, 1.00f)
                    val kfHipY   = floatArrayOf(0.80f, 0.81f, 0.82f, 0.83f, 0.76f, 0.56f, 0.82f)
                    val kfTorsoP = floatArrayOf(12f,   16f,    8f,    4f,   18f,   42f,   10f)
                    val kfTorsoY = floatArrayOf(12f,   28f,   16f,   -6f,   18f,   10f,    4f)
                    val kfTorsoR = floatArrayOf( 0f,    6f,  -12f,  -18f,   -8f,    4f,    0f)
                    val kfHeadP  = floatArrayOf(-10f, -12f,   -8f,   -6f,  -14f,  -28f,   -6f)
                    val kfRSwing = floatArrayOf(-14f,  46f,   82f,   94f,   56f,  -22f,   -8f)
                    val kfRKnee  = floatArrayOf(22f,   98f,   26f,    6f,   68f,   64f,   18f)
                    val kfRSprd  = floatArrayOf(-6f,  -10f,  -16f,  -14f,  -10f,   -8f,   -4f)
                    val kfRFoot  = floatArrayOf( 8f,   14f,    8f,   12f,    6f,   18f,    6f)
                    val kfLSwing = floatArrayOf(22f,   10f,    8f,   -6f,   18f,   54f,   16f)
                    val kfLKnee  = floatArrayOf(28f,   22f,   18f,   12f,   28f,   88f,   20f)
                    val kfLSprd  = floatArrayOf( 6f,    4f,    4f,    4f,    6f,   10f,    4f)
                    val kfLArmP  = floatArrayOf(28f,   42f,   46f,   48f,   32f,   46f,   22f)
                    val kfLArmS  = floatArrayOf(16f,   18f,   24f,   28f,   32f,   22f,   14f)
                    val kfLElb   = floatArrayOf(64f,   78f,   72f,   68f,   52f,   38f,   52f)
                    val kfRArmP  = floatArrayOf(-12f, -24f,  -34f,  -40f,  -28f,  -44f,   10f)
                    val kfRArmS  = floatArrayOf(-16f, -24f,  -34f,  -38f,  -28f,  -22f,  -14f)
                    val kfRElb   = floatArrayOf(42f,   54f,   36f,   28f,   34f,   26f,   40f)

                    var idx = 0
                    while (idx < stops.size - 2 && p > stops[idx + 1]) idx++
                    val k = sm((p - stops[idx]) / (stops[idx + 1] - stops[idx]).coerceAtLeast(1e-4f))

                    tHipY = lerp(kfHipY[idx], kfHipY[idx + 1], k)
                    tTorsoPitch = lerp(kfTorsoP[idx], kfTorsoP[idx + 1], k)
                    tTorsoYaw = lerp(kfTorsoY[idx], kfTorsoY[idx + 1], k)
                    tTorsoRoll = lerp(kfTorsoR[idx], kfTorsoR[idx + 1], k)
                    tHeadPitch = lerp(kfHeadP[idx], kfHeadP[idx + 1], k)
                    tRLegSwing = lerp(kfRSwing[idx], kfRSwing[idx + 1], k)
                    tRKneeBend = lerp(kfRKnee[idx], kfRKnee[idx + 1], k)
                    tRLegSpread = lerp(kfRSprd[idx], kfRSprd[idx + 1], k)
                    tRFootPitch = lerp(kfRFoot[idx], kfRFoot[idx + 1], k)
                    tLLegSwing = lerp(kfLSwing[idx], kfLSwing[idx + 1], k)
                    tLKneeBend = lerp(kfLKnee[idx], kfLKnee[idx + 1], k)
                    tLLegSpread = lerp(kfLSprd[idx], kfLSprd[idx + 1], k)
                    tLFootPitch = (tLLegSwing - tLKneeBend)
                    tLArmPitch = lerp(kfLArmP[idx], kfLArmP[idx + 1], k)
                    tLArmSpread = lerp(kfLArmS[idx], kfLArmS[idx + 1], k)
                    tLElbowBend = lerp(kfLElb[idx], kfLElb[idx + 1], k)
                    tRArmPitch = lerp(kfRArmP[idx], kfRArmP[idx + 1], k)
                    tRArmSpread = lerp(kfRArmS[idx], kfRArmS[idx + 1], k)
                    tRElbowBend = lerp(kfRElb[idx], kfRElb[idx + 1], k)
                } else {
                    // 8-Step Blocked Variation: Wind-Up -> Back Spin -> Kick Launch -> Shield Block -> Deflection -> Rebound -> Recovery -> Re-Stance
                    val stops    = floatArrayOf(0.00f, 0.14f, 0.28f, 0.42f, 0.54f, 0.70f, 0.84f, 1.00f)
                    val kfHipY   = floatArrayOf(0.80f, 0.81f, 0.82f, 0.83f, 0.82f, 0.87f, 0.58f, 0.82f)
                    val kfTorsoP = floatArrayOf(12f,   16f,    8f,    2f,  -10f,  -22f,   36f,   10f)
                    val kfTorsoY = floatArrayOf(12f,   28f,   16f,   -6f,  -10f,   -6f,   12f,    4f)
                    val kfTorsoR = floatArrayOf( 0f,    6f,  -12f,  -16f,  -10f,    6f,    0f,    0f)
                    val kfHeadP  = floatArrayOf(-10f, -12f,   -8f,   -4f,    8f,   14f,  -24f,   -6f)
                    val kfRSwing = floatArrayOf(-14f,  46f,   82f,   94f,   74f,   52f,  -14f,   -8f)
                    val kfRKnee  = floatArrayOf(22f,   98f,   26f,    6f,   48f,   92f,   68f,   18f)
                    val kfRSprd  = floatArrayOf(-6f,  -10f,  -16f,  -14f,  -10f,   -8f,   -6f,   -4f)
                    val kfRFoot  = floatArrayOf( 8f,   14f,    8f,   10f,   -6f,  -18f,   16f,    6f)
                    val kfLSwing = floatArrayOf(22f,   10f,    8f,   -6f,  -12f,  -18f,   48f,   16f)
                    val kfLKnee  = floatArrayOf(28f,   22f,   18f,   14f,   26f,   34f,   86f,   20f)
                    val kfLSprd  = floatArrayOf( 6f,    4f,    4f,    4f,    6f,    8f,   10f,    4f)
                    val kfLArmP  = floatArrayOf(28f,   42f,   46f,   44f,   32f,   26f,   42f,   22f)
                    val kfLArmS  = floatArrayOf(16f,   18f,   24f,   28f,   38f,   48f,   24f,   14f)
                    val kfLElb   = floatArrayOf(64f,   78f,   72f,   64f,   42f,   24f,   44f,   52f)
                    val kfRArmP  = floatArrayOf(-12f, -24f,  -34f,  -36f,  -26f,  -24f,   22f,   12f)
                    val kfRArmS  = floatArrayOf(-16f, -24f,  -34f,  -36f,  -40f,  -46f,  -22f,  -14f)
                    val kfRElb   = floatArrayOf(42f,   54f,   36f,   28f,   32f,   26f,   48f,   40f)

                    var idx = 0
                    while (idx < stops.size - 2 && p > stops[idx + 1]) idx++
                    val k = sm((p - stops[idx]) / (stops[idx + 1] - stops[idx]).coerceAtLeast(1e-4f))

                    tHipY = lerp(kfHipY[idx], kfHipY[idx + 1], k)
                    tTorsoPitch = lerp(kfTorsoP[idx], kfTorsoP[idx + 1], k)
                    tTorsoYaw = lerp(kfTorsoY[idx], kfTorsoY[idx + 1], k)
                    tTorsoRoll = lerp(kfTorsoR[idx], kfTorsoR[idx + 1], k)
                    tHeadPitch = lerp(kfHeadP[idx], kfHeadP[idx + 1], k)
                    tRLegSwing = lerp(kfRSwing[idx], kfRSwing[idx + 1], k)
                    tRKneeBend = lerp(kfRKnee[idx], kfRKnee[idx + 1], k)
                    tRLegSpread = lerp(kfRSprd[idx], kfRSprd[idx + 1], k)
                    tRFootPitch = lerp(kfRFoot[idx], kfRFoot[idx + 1], k)
                    tLLegSwing = lerp(kfLSwing[idx], kfLSwing[idx + 1], k)
                    tLKneeBend = lerp(kfLKnee[idx], kfLKnee[idx + 1], k)
                    tLLegSpread = lerp(kfLSprd[idx], kfLSprd[idx + 1], k)
                    tLFootPitch = (tLLegSwing - tLKneeBend)
                    tLArmPitch = lerp(kfLArmP[idx], kfLArmP[idx + 1], k)
                    tLArmSpread = lerp(kfLArmS[idx], kfLArmS[idx + 1], k)
                    tLElbowBend = lerp(kfLElb[idx], kfLElb[idx + 1], k)
                    tRArmPitch = lerp(kfRArmP[idx], kfRArmP[idx + 1], k)
                    tRArmSpread = lerp(kfRArmS[idx], kfRArmS[idx + 1], k)
                    tRElbowBend = lerp(kfRElb[idx], kfRElb[idx + 1], k)
                }
                tSkirtFlare = lerp(1.12f, 1.32f, sin(p * Math.PI.toFloat()))
                tSkirtPitch = 16f
                tCowlBob = -0.006f
                tSheathRock = sin(p * Math.PI.toFloat() * 2f) * 7f
                blendSpeed = 28f
            }

            // === 8-STEP DAGGER PLUNGE (Lethal) / LEAPING KNEE-DROP (Non-Lethal) FINISHER ===
            PlayerActionState.FINISHER -> {
                fun sm(x: Float): Float {
                    val c = x.coerceIn(0f, 1f)
                    return c * c * (3f - 2f * c)
                }
                val p = engine.finisherProgress.coerceIn(0f, 1f)
                val lethal = engine.finisherIsLethal
                // Keyframe stops matching the 8-step Dagger Plunge sheet:
                // 0: Step 1 Blade Draw & Crouch (0.00)
                // 1: Step 2 Leaping Ascent (0.18)
                // 2: Step 3 Mid-Air Apex (0.34)
                // 3: Step 4 Diving Plunge (0.46)
                // 4: Step 5 Final Strike Ready (0.54)
                // 5: Step 6 Dual Dagger Impact (0.61)
                // 6: Step 7 Blade Extract (0.78)
                // 7: Step 8 Sheathe & Recovery (1.00)
                val stops = floatArrayOf(0.00f, 0.18f, 0.34f, 0.46f, 0.54f, 0.61f, 0.78f, 1.00f)
                val kfHipY   = floatArrayOf(0.60f, 0.80f, 0.84f, 0.72f, 0.78f, 0.36f, 0.66f, 0.82f)
                val kfTorsoP = floatArrayOf(28f,   14f,   -6f,   36f,   22f,   56f,   34f,   14f)
                val kfTorsoY = floatArrayOf(12f,    6f,    0f,   -4f,    0f,    0f,    8f,    6f)
                val kfHeadP  = floatArrayOf(-16f, -12f,   10f,  -22f,  -12f,  -28f,  -20f,   -8f)
                val kfLSwing = floatArrayOf(46f,   74f,   92f,   72f,   88f,   54f,   38f,   24f)
                val kfLKnee  = floatArrayOf(68f,   96f,  112f,  104f,  116f,  108f,   56f,   24f)
                val kfRSwing = floatArrayOf(-24f, -34f,  -38f,  -46f,  -24f,   44f,  -18f,  -12f)
                val kfRKnee  = floatArrayOf(42f,   68f,   76f,   88f,   92f,  124f,   42f,   18f)
                // Arms: raise high overhead at Step 3/5 then slam straight downward at Step 6
                val kfRArmP  = if (lethal) floatArrayOf(24f,  -18f,  156f,   96f,  158f,   74f,  -26f,   18f)
                               else        floatArrayOf(22f,   10f,  118f,   62f,  128f,   62f,  -18f,   14f)
                val kfRArmS  = if (lethal) floatArrayOf(-24f, -32f,  -22f,  -14f,  -20f,  -10f,  -34f,  -18f)
                               else        floatArrayOf(-20f, -26f,  -32f,  -22f,  -34f,  -28f,  -24f,  -16f)
                val kfRElb   = if (lethal) floatArrayOf(38f,   30f,   16f,   26f,   14f,   18f,   34f,   42f)
                               else        floatArrayOf(46f,   58f,   76f,   66f,   82f,   34f,   52f,   38f)
                val kfLArmP  = if (lethal) floatArrayOf(36f,   28f,  156f,   92f,  158f,   74f,   24f,   28f)
                               else        floatArrayOf(32f,   14f,  114f,   58f,  124f,   58f,   20f,   20f)
                val kfLArmS  = if (lethal) floatArrayOf(22f,   34f,   22f,   14f,   20f,   10f,   32f,   18f)
                               else        floatArrayOf(18f,   28f,   32f,   22f,   34f,   28f,   24f,   16f)
                val kfLElb   = if (lethal) floatArrayOf(42f,   32f,   16f,   24f,   14f,   18f,   36f,   44f)
                               else        floatArrayOf(48f,   60f,   78f,   68f,   82f,   36f,   54f,   40f)

                var idx = 0
                while (idx < stops.size - 2 && p > stops[idx + 1]) idx++
                val span = (stops[idx + 1] - stops[idx]).coerceAtLeast(1e-4f)
                val k = sm((p - stops[idx]) / span)

                tHipY = lerp(kfHipY[idx], kfHipY[idx + 1], k)
                tTorsoPitch = lerp(kfTorsoP[idx], kfTorsoP[idx + 1], k)
                tTorsoYaw = lerp(kfTorsoY[idx], kfTorsoY[idx + 1], k)
                tTorsoRoll = 0f
                tHeadPitch = lerp(kfHeadP[idx], kfHeadP[idx + 1], k)
                tHeadYaw = 0f
                tLLegSwing = lerp(kfLSwing[idx], kfLSwing[idx + 1], k)
                tLKneeBend = lerp(kfLKnee[idx], kfLKnee[idx + 1], k)
                tLLegSpread = 10f
                tLFootPitch = -14f
                tRLegSwing = lerp(kfRSwing[idx], kfRSwing[idx + 1], k)
                tRKneeBend = lerp(kfRKnee[idx], kfRKnee[idx + 1], k)
                tRLegSpread = -10f
                tRFootPitch = 16f
                tRArmPitch = lerp(kfRArmP[idx], kfRArmP[idx + 1], k)
                tRArmSpread = lerp(kfRArmS[idx], kfRArmS[idx + 1], k)
                tRElbowBend = lerp(kfRElb[idx], kfRElb[idx + 1], k)
                tLArmPitch = lerp(kfLArmP[idx], kfLArmP[idx + 1], k)
                tLArmSpread = lerp(kfLArmS[idx], kfLArmS[idx + 1], k)
                tLElbowBend = lerp(kfLElb[idx], kfLElb[idx + 1], k)
                tSkirtFlare = lerp(1.12f, 1.42f, sin(p * Math.PI.toFloat()))
                tSkirtPitch = if (p < 0.62f) 26f else 10f
                tCowlBob = if (p in 0.56f..0.68f) -0.016f else 0f
                blendSpeed = 30f
            }

            PlayerActionState.BACK_JUMP -> {
                val p = engine.backJumpProgress.coerceIn(0f, 1f)
                fun sm(x: Float): Float {
                    val c = x.coerceIn(0f, 1f)
                    return c * c * (3f - 2f * c)
                }
                // 5-frame Ultra-Low Back-Jump Evasion (01. Coil -> 02. Low Take-off -> 03. Ultra-Low Apex -> 04. Descent -> 05. Touchdown)
                val stops   = floatArrayOf(0.00f, 0.16f, 0.38f, 0.62f, 0.84f, 1.00f)
                val kfHipY  = floatArrayOf(0.62f, 0.72f, 0.76f, 0.71f, 0.56f, 0.60f)
                val kfTPit  = floatArrayOf( 26f,   28f,   36f,   30f,   32f,   24f)
                val kfTYaw  = floatArrayOf( -8f,  -12f,  -14f,  -10f,  -6f,   -4f)
                val kfHPit  = floatArrayOf(-20f,  -22f,  -28f,  -22f,  -24f,  -18f)
                val kfLSw   = floatArrayOf( 38f,   54f,   62f,   46f,   42f,   32f)
                val kfLKn   = floatArrayOf( 76f,   88f,  114f,   86f,   82f,   64f)
                val kfLFoot = floatArrayOf(-18f,  -16f,  -24f,  -18f,  -16f,  -14f)
                val kfRSw   = floatArrayOf(-18f,  -28f,   24f,  -12f,  -18f,  -14f)
                val kfRKn   = floatArrayOf( 46f,   36f,   96f,   68f,   58f,   44f)
                val kfRFoot = floatArrayOf( 16f,   24f,  -12f,   14f,   18f,   14f)
                val kfLArmP = floatArrayOf( 32f,   44f,   46f,   38f,   42f,   28f)
                val kfLArmS = floatArrayOf( 22f,   26f,   34f,   28f,   24f,   18f)
                val kfLElb  = floatArrayOf( 66f,   42f,   36f,   44f,   48f,   52f)
                val kfRArmP = floatArrayOf(-16f,  -36f,  -46f,  -32f,  -22f,  -12f)
                val kfRArmS = floatArrayOf(-22f,  -30f,  -38f,  -28f,  -24f,  -18f)
                val kfRElb  = floatArrayOf( 44f,   34f,   24f,   32f,   42f,   44f)
                var idx = 0
                while (idx < stops.size - 2 && p > stops[idx + 1]) idx++
                val k = sm((p - stops[idx]) / (stops[idx + 1] - stops[idx]).coerceAtLeast(1e-4f))

                tHipY = lerp(kfHipY[idx], kfHipY[idx + 1], k)
                tHipYaw = if (engine.backJumpIsShadowDash) 10f else 5f
                tTorsoPitch = lerp(kfTPit[idx], kfTPit[idx + 1], k)
                tTorsoYaw = lerp(kfTYaw[idx], kfTYaw[idx + 1], k)
                tHeadPitch = lerp(kfHPit[idx], kfHPit[idx + 1], k)
                tHeadYaw = 6f
                tLLegSwing = lerp(kfLSw[idx], kfLSw[idx + 1], k)
                tLKneeBend = lerp(kfLKn[idx], kfLKn[idx + 1], k)
                tLFootPitch = lerp(kfLFoot[idx], kfLFoot[idx + 1], k)
                tRLegSwing = lerp(kfRSw[idx], kfRSw[idx + 1], k)
                tRKneeBend = lerp(kfRKn[idx], kfRKn[idx + 1], k)
                tRFootPitch = lerp(kfRFoot[idx], kfRFoot[idx + 1], k)
                tLLegSpread = 5.5f
                tRLegSpread = -5.5f
                tLArmPitch = lerp(kfLArmP[idx], kfLArmP[idx + 1], k)
                tLArmSpread = lerp(kfLArmS[idx], kfLArmS[idx + 1], k)
                tLElbowBend = lerp(kfLElb[idx], kfLElb[idx + 1], k)
                tRArmPitch = lerp(kfRArmP[idx], kfRArmP[idx + 1], k)
                tRArmSpread = lerp(kfRArmS[idx], kfRArmS[idx + 1], k)
                tRElbowBend = lerp(kfRElb[idx], kfRElb[idx + 1], k)
                val arc = sin(p * Math.PI.toFloat()).coerceIn(0f, 1f)
                tSkirtFlare = 1.18f + arc * 0.16f
                tSkirtPitch = -10f - arc * 14f
                tCowlBob = -0.010f
                tSheathRock = -5f * arc
                blendSpeed = 28f
            }

            PlayerActionState.SIDE_DODGE -> {
                val p = engine.backJumpProgress.coerceIn(0f, 1f)
                val arc = sin(p * Math.PI.toFloat()).coerceIn(0f, 1f)
                val sign = if (engine.dodgeDirection == DodgeDirection.RIGHT) 1f else -1f
                // Low banked combat sidestep: eyes stay locked forward on target while body cuts laterally
                tHipY = lerp(0.72f, 0.54f, arc)
                tHipYaw = sign * 24f * arc
                tHipRoll = -sign * 14f * arc
                tTorsoPitch = lerp(18f, 30f, arc)
                tTorsoYaw = -sign * 18f * arc
                tTorsoRoll = -sign * 18f * arc
                tHeadPitch = lerp(-12f, -20f, arc)
                tHeadYaw = sign * 12f * arc
                tLLegSwing = if (sign > 0f) lerp(12f, 42f, arc) else lerp(16f, -14f, arc)
                tLKneeBend = if (sign > 0f) lerp(36f, 86f, arc) else lerp(32f, 54f, arc)
                tRLegSwing = if (sign > 0f) lerp(16f, -14f, arc) else lerp(12f, 42f, arc)
                tRKneeBend = if (sign > 0f) lerp(32f, 54f, arc) else lerp(36f, 86f, arc)
                tLLegSpread = if (sign > 0f) 18f * arc + 5f else 6f
                tRLegSpread = if (sign > 0f) -6f else -(18f * arc + 5f)
                tLFootPitch = -14f * arc
                tRFootPitch = -14f * arc
                tLArmPitch = lerp(24f, 46f, arc)
                tLArmSpread = 24f + arc * 14f
                tLElbowBend = 68f
                tRArmPitch = lerp(18f, -18f, arc)
                tRArmSpread = -(24f + arc * 14f)
                tRElbowBend = 56f
                tSkirtFlare = 1.22f + arc * 0.14f
                tSkirtPitch = -10f - arc * 10f
                tCowlBob = -0.012f
                tSheathRock = sign * 6f * arc
                blendSpeed = 30f
            }

            PlayerActionState.GATHER_DUST -> {
                val p = engine.gatherDustProgress.coerceIn(0f, 1f)
                fun sm(x: Float): Float {
                    val c = x.coerceIn(0f, 1f)
                    return c * c * (3f - 2f * c)
                }
                // 0.3s rapid crouch scoop: drop low, sweep right hand across dirt/sand, rise into loaded coil
                val stops   = floatArrayOf(0.00f, 0.42f, 0.72f, 1.00f)
                val kfHipY  = floatArrayOf(0.64f, 0.43f, 0.46f, 0.66f)
                val kfTPit  = floatArrayOf( 24f,   52f,   46f,   22f)
                val kfTYaw  = floatArrayOf( -8f,  -28f,   12f,  -16f)
                val kfHPit  = floatArrayOf(-16f,  -30f,  -28f,  -18f)
                val kfLSw   = floatArrayOf( 46f,   74f,   70f,   42f)
                val kfLKn   = floatArrayOf( 74f,  102f,   98f,   64f)
                val kfRSw   = floatArrayOf(-18f,  -34f,  -28f,  -16f)
                val kfRKn   = floatArrayOf( 64f,  112f,  106f,   52f)
                val kfRArmP = floatArrayOf( 24f,   92f,   78f,   48f)
                val kfRArmS = floatArrayOf(-16f,  -28f,  -14f,  -30f)
                val kfRElb  = floatArrayOf( 48f,   14f,   32f,   84f)
                val kfLArmP = floatArrayOf( 30f,   54f,   46f,   26f)
                val kfLArmS = floatArrayOf( 18f,   24f,   22f,   20f)
                val kfLElb  = floatArrayOf( 58f,   42f,   48f,   54f)
                var idx = 0
                while (idx < stops.size - 2 && p > stops[idx + 1]) idx++
                val k = sm((p - stops[idx]) / (stops[idx + 1] - stops[idx]).coerceAtLeast(1e-4f))

                tHipY = lerp(kfHipY[idx], kfHipY[idx + 1], k)
                tTorsoPitch = lerp(kfTPit[idx], kfTPit[idx + 1], k)
                tTorsoYaw = lerp(kfTYaw[idx], kfTYaw[idx + 1], k)
                tHeadPitch = lerp(kfHPit[idx], kfHPit[idx + 1], k)
                tHeadYaw = -tTorsoYaw * 0.65f
                tLLegSwing = lerp(kfLSw[idx], kfLSw[idx + 1], k)
                tLKneeBend = lerp(kfLKn[idx], kfLKn[idx + 1], k)
                tLFootPitch = -18f
                tRLegSwing = lerp(kfRSw[idx], kfRSw[idx + 1], k)
                tRKneeBend = lerp(kfRKn[idx], kfRKn[idx + 1], k)
                tRFootPitch = 22f
                tLLegSpread = 8f
                tRLegSpread = -8f
                tRArmPitch = lerp(kfRArmP[idx], kfRArmP[idx + 1], k)
                tRArmSpread = lerp(kfRArmS[idx], kfRArmS[idx + 1], k)
                tRElbowBend = lerp(kfRElb[idx], kfRElb[idx + 1], k)
                tLArmPitch = lerp(kfLArmP[idx], kfLArmP[idx + 1], k)
                tLArmSpread = lerp(kfLArmS[idx], kfLArmS[idx + 1], k)
                tLElbowBend = lerp(kfLElb[idx], kfLElb[idx + 1], k)
                tSkirtFlare = 1.18f
                tSkirtPitch = 8f
                tCowlBob = -0.012f
                blendSpeed = 34f
            }

            PlayerActionState.DUST_THROW -> {
                val p = engine.dustThrowActionProgress.coerceIn(0f, 1f)
                fun sm(x: Float): Float {
                    val c = x.coerceIn(0f, 1f)
                    return c * c * (3f - 2f * c)
                }
                // 4-Step Combat Dust Throw matching concept sheet:
                // 01. Wind-up & Coil (0.00..0.24) -> 02. Forward Lunge / Release (0.24..0.52)
                // -> 03. Dust Cloud Spread (0.52..0.72) -> 04. Low Braced Impact/Follow-through (0.72..1.00)
                val stops   = floatArrayOf(0.00f, 0.24f, 0.46f, 0.68f, 0.88f, 1.00f)
                val kfHipY  = floatArrayOf(0.76f, 0.66f, 0.72f, 0.56f, 0.48f, 0.64f)
                val kfTPit  = floatArrayOf( 14f,   18f,   28f,   38f,   46f,   24f)
                val kfTYaw  = floatArrayOf(-20f,  -40f,   28f,   24f,   14f,    4f)
                val kfHPit  = floatArrayOf(-10f,  -12f,  -20f,  -28f,  -34f,  -16f)
                val kfLSw   = floatArrayOf( 24f,   36f,   48f,   64f,   74f,   40f)
                val kfLKn   = floatArrayOf( 34f,   56f,   58f,   82f,   96f,   54f)
                val kfLFoot = floatArrayOf(-10f,  -18f,  -14f,  -20f,  -22f,  -12f)
                val kfRSw   = floatArrayOf(-18f,  -30f,  -38f,  -32f,  -24f,  -14f)
                val kfRKn   = floatArrayOf( 28f,   42f,   34f,   68f,  104f,   38f)
                val kfRFoot = floatArrayOf(  8f,   16f,   24f,   22f,   26f,   10f)
                val kfRArmP = floatArrayOf( 46f,   84f,   96f,   82f,  -26f,    8f)
                val kfRArmS = floatArrayOf(-30f,  -50f,   -6f,   -4f,  -26f,  -18f)
                val kfRElb  = floatArrayOf( 68f,  104f,    8f,   14f,   42f,   36f)
                val kfLArmP = floatArrayOf( 28f,   36f,  -24f,   54f,   78f,   34f)
                val kfLArmS = floatArrayOf( 26f,   36f,   28f,   22f,   16f,   18f)
                val kfLElb  = floatArrayOf( 44f,   32f,   42f,   28f,   12f,   36f)
                val kfFlatL = floatArrayOf(0.1f,  0.1f,  0.2f,  0.6f,  1.0f,  0.2f)
                var idx = 0
                while (idx < stops.size - 2 && p > stops[idx + 1]) idx++
                val k = sm((p - stops[idx]) / (stops[idx + 1] - stops[idx]).coerceAtLeast(1e-4f))

                tHipY = lerp(kfHipY[idx], kfHipY[idx + 1], k)
                tTorsoPitch = lerp(kfTPit[idx], kfTPit[idx + 1], k)
                tTorsoYaw = lerp(kfTYaw[idx], kfTYaw[idx + 1], k)
                tHeadPitch = lerp(kfHPit[idx], kfHPit[idx + 1], k)
                tHeadYaw = -tTorsoYaw * 0.72f
                tLLegSwing = lerp(kfLSw[idx], kfLSw[idx + 1], k)
                tLKneeBend = lerp(kfLKn[idx], kfLKn[idx + 1], k)
                tLFootPitch = lerp(kfLFoot[idx], kfLFoot[idx + 1], k)
                tRLegSwing = lerp(kfRSw[idx], kfRSw[idx + 1], k)
                tRKneeBend = lerp(kfRKn[idx], kfRKn[idx + 1], k)
                tRFootPitch = lerp(kfRFoot[idx], kfRFoot[idx + 1], k)
                tLLegSpread = 9f
                tRLegSpread = -9f
                tRArmPitch = lerp(kfRArmP[idx], kfRArmP[idx + 1], k)
                tRArmSpread = lerp(kfRArmS[idx], kfRArmS[idx + 1], k)
                tRElbowBend = lerp(kfRElb[idx], kfRElb[idx + 1], k)
                tLArmPitch = lerp(kfLArmP[idx], kfLArmP[idx + 1], k)
                tLArmSpread = lerp(kfLArmS[idx], kfLArmS[idx + 1], k)
                tLElbowBend = lerp(kfLElb[idx], kfLElb[idx + 1], k)
                tLHandFlat = lerp(kfFlatL[idx], kfFlatL[idx + 1], k)
                tSkirtFlare = 1.22f
                tSkirtPitch = 10f
                tCowlBob = -0.012f
                tSheathRock = -tTorsoYaw * 0.14f
                blendSpeed = if (engine.dustThrowIsEnhanced) 38f else 28f
            }

            PlayerActionState.WALL_LEAN -> {
                val breath = sin(t * 2.0f)
                val targetLook = if (engine.wallCornerSide != 0f) engine.wallCornerSide else engine.wallSlideDir
                smoothLookSide = smoothDamp(smoothLookSide, targetLook, 7.5f, dt)
                smoothSlideDir = smoothDamp(smoothSlideDir, engine.wallSlideDir, 18f, dt)
                val rawSlide = (engine.horizontalSpeed / 1.25f).coerceIn(0f, 1f)
                smoothWallSlideAmt = smoothDamp(smoothWallSlideAmt, rawSlide, 12f, dt)

                val ls = smoothLookSide // head/torso look side (+1 = right/-X, -1 = left/+X)
                val d = -smoothSlideDir // actual travel direction in local X (+1 = left/+X, -1 = right/-X)
                val sa = smoothWallSlideAmt
                val peek = engine.isCornerPeek
                val s = sin(engine.wallSlideCycle)
                val c = cos(engine.wallSlideCycle)

                // Direction-aware lateral side-step:
                //  L foot moves along +X at velocity -sin(theta), so lifts when (-s * d) > 0
                //  R foot moves along +X at velocity +sin(theta), so lifts when (+s * d) > 0
                val lLift = maxOf(0f, -s * d) * sa
                val rLift = maxOf(0f, s * d) * sa
                val baseSpread = if (peek) 17f else 13f
                val stride = 11.5f * sa
                // Wide stance at theta=0 (both planted), narrow closed stance at theta=PI (never cross!)
                tLLegSpread = (baseSpread + stride * c).coerceIn(2f, 28f)
                tRLegSpread = (-baseSpread - stride * c).coerceIn(-28f, -2f)

                val baseHipPitch = if (peek) 14f else 10f
                val baseKnee = if (peek) 26f else 18f
                tLLegSwing = baseHipPitch + lLift * 15f
                tRLegSwing = baseHipPitch + rLift * 15f
                tLKneeBend = baseKnee + lLift * 30f
                tRKneeBend = baseKnee + rLift * 30f

                // Keep planted boot sole 100% flat in pitch & roll; gently droop toe on lifted foot
                tLFootPitch = (tLLegSwing - tLKneeBend) + lLift * 12f
                tRFootPitch = (tRLegSwing - tRKneeBend) + rLift * 12f
                tLFootRoll = -tLLegSpread * (1f - lLift * 0.45f)
                tRFootRoll = -tRLegSpread * (1f - rLift * 0.45f)

                // Exact vertical grounding from the planted leg (thigh 0.39 + shin 0.365 + sole 0.070)
                val lDrop = (0.39f * cosDeg(tLLegSwing) + 0.365f * cosDeg(tLLegSwing - tLKneeBend)) * cosDeg(tLLegSpread)
                val rDrop = (0.39f * cosDeg(tRLegSwing) + 0.365f * cosDeg(tRLegSwing - tRKneeBend)) * cosDeg(tRLegSpread)
                tHipY = 0.02f + maxOf(lDrop, rDrop) + 0.070f + breath * 0.005f

                // Subtle lateral weight shift toward whichever foot is currently planted
                val weightTowardLeft = (rLift - lLift) // +1 when R lifted (weight on L/+X), -1 when L lifted (weight on R/-X)
                tHipX = weightTowardLeft * 0.032f
                tHipZ = if (peek) 0.03f else 0.0f
                tHipYaw = -ls * (if (peek) 20f else 6f) + weightTowardLeft * 2.5f
                tHipRoll = -weightTowardLeft * 2.4f
                tTorsoPitch = if (peek) 9f else 3f + sa * 2f
                tTorsoYaw = -ls * (if (peek) 15f else 5f) - weightTowardLeft * 4.0f
                tTorsoRoll = -ls * (if (peek) 6f else 1.8f) + weightTowardLeft * 3.0f
                tHeadYaw = -ls * (if (peek) 64f else 48f)
                tHeadPitch = if (peek) -6f else -2f + breath * 0.8f

                // Smooth blended arms: lead arm poised ahead, trailing hand skimming near the wall behind
                val rightFocus = ((ls + 1f) * 0.5f).coerceIn(0f, 1f)
                val leftFocus = 1f - rightFocus
                val armSway = weightTowardLeft * 5f
                val peekLeadPitch = if (peek) 60f else 30f + breath * 1.4f + armSway * 0.6f
                val peekLeadSpread = if (peek) 18f else 14f + sa * 3f
                val peekLeadElbow = if (peek) 46f else 78f - sa * 6f
                val peekLeadFlat = if (peek) 1f else 0.28f

                val bracePitch = -10f - armSway * 0.5f
                val braceSpread = 34f + sa * 5f
                val braceElbow = 30f + armSway * 0.7f

                tLArmPitch = lerp(peekLeadPitch, bracePitch, rightFocus)
                tLArmSpread = lerp(peekLeadSpread, braceSpread, rightFocus)
                tLElbowBend = lerp(peekLeadElbow, braceElbow, rightFocus)
                tLHandFlat = lerp(peekLeadFlat, 1f, rightFocus)

                tRArmPitch = lerp(peekLeadPitch, bracePitch, leftFocus)
                tRArmSpread = -lerp(peekLeadSpread, braceSpread, leftFocus)
                tRElbowBend = lerp(peekLeadElbow, braceElbow, leftFocus)
                tRHandFlat = lerp(peekLeadFlat, 1f, leftFocus)

                tSkirtFlare = 1.04f + sa * 0.04f
                tSkirtPitch = -3f
                tCowlBob = breath * 0.005f + (lLift + rLift) * 0.007f
                tSheathRock = weightTowardLeft * 2.8f
                blendSpeed = 14f
            }

            PlayerActionState.WALL_LEAN_CROUCH -> {
                val breath = sin(t * 2.3f)
                val targetLook = if (engine.wallCornerSide != 0f) engine.wallCornerSide else engine.wallSlideDir
                smoothLookSide = smoothDamp(smoothLookSide, targetLook, 7.5f, dt)
                smoothSlideDir = smoothDamp(smoothSlideDir, engine.wallSlideDir, 18f, dt)
                val rawSlide = (engine.horizontalSpeed / 1.0f).coerceIn(0f, 1f)
                smoothWallSlideAmt = smoothDamp(smoothWallSlideAmt, rawSlide, 12f, dt)

                val ls = smoothLookSide
                val d = -smoothSlideDir
                val sa = smoothWallSlideAmt
                val peek = engine.isCornerPeek
                val s = sin(engine.wallSlideCycle)
                val c = cos(engine.wallSlideCycle)

                val lLift = maxOf(0f, -s * d) * sa
                val rLift = maxOf(0f, s * d) * sa
                val baseSpread = if (peek) 24f else 22f
                val stride = 9.5f * sa
                tLLegSpread = (baseSpread + stride * c).coerceIn(8f, 34f)
                tRLegSpread = (-baseSpread - stride * c).coerceIn(-34f, -8f)

                val baseHipPitch = if (peek) 70f else 66f
                val baseKnee = if (peek) 116f else 112f
                tLLegSwing = baseHipPitch + lLift * 10f
                tRLegSwing = baseHipPitch + rLift * 10f
                tLKneeBend = baseKnee + lLift * 16f
                tRKneeBend = baseKnee + rLift * 16f

                tLFootPitch = (tLLegSwing - tLKneeBend) + lLift * 10f
                tRFootPitch = (tRLegSwing - tRKneeBend) + rLift * 10f
                tLFootRoll = -tLLegSpread * (1f - lLift * 0.45f)
                tRFootRoll = -tRLegSpread * (1f - rLift * 0.45f)

                val lDrop = (0.39f * cosDeg(tLLegSwing) + 0.365f * cosDeg(tLLegSwing - tLKneeBend)) * cosDeg(tLLegSpread)
                val rDrop = (0.39f * cosDeg(tRLegSwing) + 0.365f * cosDeg(tRLegSwing - tRKneeBend)) * cosDeg(tRLegSpread)
                tHipY = 0.02f + maxOf(lDrop, rDrop) + 0.070f + breath * 0.005f

                val weightTowardLeft = (rLift - lLift)
                tHipX = weightTowardLeft * 0.032f
                tHipZ = if (peek) 0.04f else 0.01f
                tHipYaw = -ls * (if (peek) 20f else 8f) + weightTowardLeft * 2.5f
                tHipRoll = -weightTowardLeft * 2.4f
                tTorsoPitch = if (peek) 24f else 22f + sa * 2f
                tTorsoYaw = -ls * (if (peek) 16f else 6f) - weightTowardLeft * 4.0f
                tTorsoRoll = -ls * (if (peek) 5f else 1.8f) + weightTowardLeft * 3.0f
                tHeadYaw = -ls * (if (peek) 66f else 52f)
                tHeadPitch = if (peek) -22f else -18f + breath * 0.8f

                val rightFocus = ((ls + 1f) * 0.5f).coerceIn(0f, 1f)
                val leftFocus = 1f - rightFocus
                val armSway = weightTowardLeft * 5f
                val peekLeadPitch = if (peek) 58f else 38f + breath * 1.4f + armSway * 0.6f
                val peekLeadSpread = if (peek) 22f else 19f + sa * 3f
                val peekLeadElbow = if (peek) 50f else 76f - sa * 6f
                val peekLeadFlat = if (peek) 1f else 0.34f

                val bracePitch = -6f - armSway * 0.5f
                val braceSpread = 36f + sa * 4f
                val braceElbow = 38f + armSway * 0.7f

                tLArmPitch = lerp(peekLeadPitch, bracePitch, rightFocus)
                tLArmSpread = lerp(peekLeadSpread, braceSpread, rightFocus)
                tLElbowBend = lerp(peekLeadElbow, braceElbow, rightFocus)
                tLHandFlat = lerp(peekLeadFlat, 1f, rightFocus)

                tRArmPitch = lerp(peekLeadPitch, bracePitch, leftFocus)
                tRArmSpread = -lerp(peekLeadSpread, braceSpread, leftFocus)
                tRElbowBend = lerp(peekLeadElbow, braceElbow, leftFocus)
                tRHandFlat = lerp(peekLeadFlat, 1f, leftFocus)

                tSkirtFlare = 1.22f + sa * 0.04f
                tSkirtPitch = -1f
                tCowlBob = -0.014f + breath * 0.004f + (lLift + rLift) * 0.005f
                tSheathRock = weightTowardLeft * 2.5f
                blendSpeed = 14f
            }

            PlayerActionState.STAGGER -> {
                val p = (1f - engine.playerStaggerTimer / engine.playerStaggerDuration.coerceAtLeast(0.1f)).coerceIn(0f, 1f)
                fun sm(x: Float): Float {
                    val c = x.coerceIn(0f, 1f)
                    return c * c * (3f - 2f * c)
                }
                if (p < 0.30f) {
                    // Phase 1: Sharp impact snap backward
                    val k = sm(p / 0.30f)
                    tHipY = lerp(0.84f, 0.72f, k)
                    tHipZ = lerp(0f, -0.10f, k)
                    tHipYaw = lerp(0f, 14f, k)
                    tTorsoPitch = lerp(0f, -24f, k)
                    tTorsoYaw = lerp(0f, -18f, k)
                    tTorsoRoll = lerp(0f, -8f, k)
                    tHeadPitch = lerp(0f, -24f, k)
                    tHeadYaw = lerp(0f, 16f, k)
                    tLLegSwing = lerp(0f, 30f, k)
                    tLKneeBend = lerp(2f, 48f, k)
                    tRLegSwing = lerp(0f, -24f, k)
                    tRKneeBend = lerp(2f, 36f, k)
                    tLArmPitch = lerp(0f, 34f, k)
                    tLArmSpread = lerp(8.5f, 48f, k)
                    tLElbowBend = lerp(10f, 36f, k)
                    tRArmPitch = lerp(0f, 28f, k)
                    tRArmSpread = lerp(-8.5f, -48f, k)
                    tRElbowBend = lerp(10f, 32f, k)
                } else if (p < 0.68f) {
                    // Phase 2: Stumble & catch balance hunched forward
                    val k = sm((p - 0.30f) / 0.38f)
                    tHipY = lerp(0.72f, 0.76f, k)
                    tHipZ = lerp(-0.10f, -0.04f, k)
                    tHipYaw = lerp(14f, -8f, k)
                    tTorsoPitch = lerp(-24f, 24f, k)
                    tTorsoYaw = lerp(-18f, 10f, k)
                    tTorsoRoll = lerp(-8f, 4f, k)
                    tHeadPitch = lerp(-24f, -12f, k)
                    tHeadYaw = lerp(16f, -6f, k)
                    tLLegSwing = lerp(30f, 18f, k)
                    tLKneeBend = lerp(48f, 42f, k)
                    tRLegSwing = lerp(-24f, -28f, k)
                    tRKneeBend = lerp(36f, 48f, k)
                    tLArmPitch = lerp(34f, 42f, k)
                    tLArmSpread = lerp(48f, 22f, k)
                    tLElbowBend = lerp(36f, 68f, k)
                    tRArmPitch = lerp(28f, 16f, k)
                    tRArmSpread = lerp(-48f, -24f, k)
                    tRElbowBend = lerp(32f, 58f, k)
                } else {
                    // Phase 3: Recover into upright stance
                    val k = sm((p - 0.68f) / 0.32f)
                    tHipY = lerp(0.76f, 0.84f, k)
                    tHipZ = lerp(-0.04f, 0f, k)
                    tHipYaw = lerp(-8f, 0f, k)
                    tTorsoPitch = lerp(24f, 0f, k)
                    tTorsoYaw = lerp(10f, 0f, k)
                    tTorsoRoll = lerp(4f, 0f, k)
                    tHeadPitch = lerp(-12f, 0f, k)
                    tHeadYaw = lerp(-6f, 0f, k)
                    tLLegSwing = lerp(18f, 0f, k)
                    tLKneeBend = lerp(42f, 4f, k)
                    tRLegSwing = lerp(-28f, 0f, k)
                    tRKneeBend = lerp(48f, 4f, k)
                    tLArmPitch = lerp(42f, 0f, k)
                    tLArmSpread = lerp(22f, 8.5f, k)
                    tLElbowBend = lerp(68f, 12f, k)
                    tRArmPitch = lerp(16f, 0f, k)
                    tRArmSpread = lerp(-24f, -8.5f, k)
                    tRElbowBend = lerp(58f, 12f, k)
                }
                tSkirtFlare = 1.18f
                tSkirtPitch = 8f
                blendSpeed = 24f
            }
        }

        // === 7-STEP DESCENT & LANDING (Steps 5–7 on touchdown: Contact -> Three-Point Landing -> Stealth Rise) ===
        if (engine.landingRecoverTimer > 0f && engine.grounded && engine.horizontalSpeed < 2.2f) {
            val recP = (1f - engine.landingRecoverTimer / engine.landingRecoverDuration).coerceIn(0f, 1f)
            val w = engine.landingRecoverIntensity.coerceIn(0.35f, 1f)
            if (recP < 0.42f) {
                // Step 5: Touchdown Contact -> Step 6: Three-Point Landing
                val u = (recP / 0.42f).coerceIn(0f, 1f)
                val k = u * u * (3f - 2f * u)
                tHipY = lerp(tHipY, lerp(0.62f, 0.43f, k), w)
                tTorsoPitch = lerp(tTorsoPitch, lerp(34f, 54f, k), w)
                tHeadPitch = lerp(tHeadPitch, lerp(-24f, -36f, k), w)
                tLLegSwing = lerp(tLLegSwing, lerp(34f, 64f, k), w)
                tLKneeBend = lerp(tLKneeBend, lerp(68f, 104f, k), w)
                tRLegSwing = lerp(tRLegSwing, lerp(24f, -12f, k), w)
                tRKneeBend = lerp(tRKneeBend, lerp(56f, 106f, k), w)
                tLFootPitch = lerp(tLFootPitch, lerp(-16f, -30f, k), w)
                tRFootPitch = lerp(tRFootPitch, lerp(-12f, 34f, k), w)
                tLArmPitch = lerp(tLArmPitch, lerp(28f, 34f, k), w)
                tLElbowBend = lerp(tLElbowBend, lerp(38f, 82f, k), w)
                tRArmPitch = lerp(tRArmPitch, lerp(28f, 68f, k), w)
                tRElbowBend = lerp(tRElbowBend, lerp(34f, 14f, k), w)
                tRHandFlat = lerp(tRHandFlat, k, w)
                tLArmSpread = lerp(tLArmSpread, lerp(22f, 14f, k), w)
                tRArmSpread = lerp(tRArmSpread, -lerp(22f, 10f, k), w)
                tSkirtFlare = lerp(tSkirtFlare, lerp(1.18f, 1.24f, k), w)
                tSkirtPitch = lerp(tSkirtPitch, lerp(12f, 18f, k), w)
            } else {
                // Step 6: Three-Point Landing -> Step 7: Stealth Rise / Recover
                val u = ((recP - 0.42f) / 0.58f).coerceIn(0f, 1f)
                val k = u * u * (3f - 2f * u)
                val rw = w * (1f - k * 0.65f)
                tHipY = lerp(tHipY, lerp(0.43f, 0.78f, k), rw)
                tTorsoPitch = lerp(tTorsoPitch, lerp(54f, 12f, k), rw)
                tHeadPitch = lerp(tHeadPitch, lerp(-36f, -8f, k), rw)
                tLLegSwing = lerp(tLLegSwing, lerp(64f, 18f, k), rw)
                tLKneeBend = lerp(tLKneeBend, lerp(104f, 24f, k), rw)
                tRLegSwing = lerp(tRLegSwing, lerp(-12f, 4f, k), rw)
                tRKneeBend = lerp(tRKneeBend, lerp(106f, 20f, k), rw)
                tLFootPitch = lerp(tLFootPitch, lerp(-30f, -6f, k), rw)
                tRFootPitch = lerp(tRFootPitch, lerp(34f, -4f, k), rw)
                tLArmPitch = lerp(tLArmPitch, lerp(34f, 18f, k), rw)
                tLElbowBend = lerp(tLElbowBend, lerp(82f, 28f, k), rw)
                tRArmPitch = lerp(tRArmPitch, lerp(68f, 10f, k), rw)
                tRElbowBend = lerp(tRElbowBend, lerp(14f, 20f, k), rw)
                tRHandFlat = lerp(tRHandFlat, 1f - k, w)
                tSkirtFlare = lerp(tSkirtFlare, lerp(1.24f, 1.04f, k), rw)
                tSkirtPitch = lerp(tSkirtPitch, lerp(18f, 4f, k), rw)
            }
            blendSpeed = 20f
        } else if (land > 0.02f) {
            tHipY -= land * 0.16f
            tTorsoPitch += land * 16f
            tLKneeBend += land * 28f
            tRKneeBend += land * 28f
            tLArmSpread += land * 10f
            tRArmSpread -= land * 10f
            tSkirtFlare += land * 0.12f
            tSheathRock += land * 6f
        }

        // === CROUCHING & STANDING BOMB THROW ANIMATION (matched to 4-step concept sheet) ===
        // Step 1: Equip & Ignite (hand low behind hip lighting fuse)
        // Step 2: Low Wind-Up (cocked back beside shoulder, front arm low for balance)
        // Step 3: Low Release (arm snaps forward, torso twists into throw)
        // Step 4: Follow-Through (throwing arm sweeps behind hip, front hand braces low by foot)
        val holdDustBag = engine.isAimingDustBag
        if (holdDustBag) {
            val eq = engine.dustEquipAnim.coerceIn(0f, 1f)
            val windBlend = if (eq <= 0.42f) 0f else {
                val u = ((eq - 0.42f) / 0.58f).coerceIn(0f, 1f)
                u * u * (3f - 2f * u)
            }
            val isCrouchAim = state == PlayerActionState.CROUCH_IDLE ||
                state == PlayerActionState.CROUCH_WALK ||
                state == PlayerActionState.WALL_LEAN_CROUCH

            if (isCrouchAim) {
                if (engine.horizontalSpeed < 0.45f || state == PlayerActionState.WALL_LEAN_CROUCH) {
                    // Low kneeling crouch stance from concept art (left knee forward, right knee trailing)
                    tLLegSwing = 72f; tLKneeBend = 94f; tLFootPitch = -22f; tLLegSpread = 10f
                    tRLegSwing = -20f; tRKneeBend = 108f; tRFootPitch = 26f; tRLegSpread = -10f
                    tHipY = if (state == PlayerActionState.WALL_LEAN_CROUCH) 0.68f else 0.505f
                }
                tTorsoPitch = lerp(36f, 30f, windBlend)
                tTorsoYaw = lerp(-14f, -22f, windBlend)
                tHeadPitch = lerp(-26f, -22f, windBlend)
                tHeadYaw = lerp(14f, 20f, windBlend)
                // Step 1 (low behind pouch) -> Step 2 (cocked wind-up beside shoulder/hood)
                tRArmPitch = lerp(-36f, 118f, windBlend)
                tRArmSpread = lerp(-24f, -32f, windBlend)
                tRElbowBend = lerp(34f, 86f, windBlend)
                tRArmYaw = lerp(-12f, -6f, windBlend)
                // Left balance arm: across knee -> reaching low forward for crouch balance
                tLArmPitch = lerp(46f, 64f, windBlend)
                tLArmSpread = lerp(14f, 22f, windBlend)
                tLElbowBend = lerp(72f, 24f, windBlend)
                tLArmYaw = lerp(18f, 4f, windBlend)
                tLHandFlat = lerp(0.05f, 0.45f, windBlend)
            } else if (state == PlayerActionState.WALL_LEAN) {
                val cs = if (engine.dustCoverThrowSide != 0f) engine.dustCoverThrowSide else 1f
                tHipX -= cs * 0.10f
                tHipYaw = -cs * 24f
                tTorsoYaw = -cs * 18f
                tTorsoRoll = -cs * 8f
                tHeadYaw = -cs * 44f
                tRArmPitch = lerp(-26f, 124f, windBlend)
                tRArmSpread = lerp(-24f, -32f, windBlend)
                tRElbowBend = lerp(32f, 46f, windBlend)
            } else {
                tTorsoYaw -= lerp(10f, 20f, windBlend)
                tHeadYaw += lerp(10f, 18f, windBlend)
                tRArmPitch = lerp(-28f, 126f, windBlend)
                tRArmSpread = lerp(-22f, -28f, windBlend)
                tRElbowBend = lerp(34f, 64f, windBlend)
                tLArmPitch = lerp(24f, 52f, windBlend)
                tLArmSpread = 20f
                tLElbowBend = lerp(52f, 36f, windBlend)
            }
            blendSpeed = 22f
        } else if (
            engine.dustThrowAnim > 0.02f &&
            state != PlayerActionState.CLIMB &&
            state != PlayerActionState.MANTLE &&
            state != PlayerActionState.STEP_UP &&
            state != PlayerActionState.COVER_DASH &&
            state != PlayerActionState.HELL_SWEEP &&
            state != PlayerActionState.SPIN_KICK &&
            state != PlayerActionState.FINISHER &&
            state != PlayerActionState.BACK_JUMP &&
            state != PlayerActionState.SIDE_DODGE &&
            state != PlayerActionState.GATHER_DUST &&
            state != PlayerActionState.DUST_THROW
        ) {
            val f = (1f - engine.dustThrowAnim).coerceIn(0f, 1f)
            if (engine.dustThrowCrouched) {
                if (engine.horizontalSpeed < 0.45f) {
                    tLLegSwing = 72f; tLKneeBend = 94f; tLFootPitch = -22f; tLLegSpread = 10f
                    tRLegSwing = -20f; tRKneeBend = 108f; tRFootPitch = 26f; tRLegSpread = -10f
                }
                if (f < 0.42f) {
                    // Step 3: Low Release
                    val u = f / 0.42f
                    val k = u * u * (3f - 2f * u)
                    if (engine.horizontalSpeed < 0.45f) tHipY = lerp(0.515f, 0.500f, k)
                    tTorsoPitch = lerp(30f, 44f, k)
                    tTorsoYaw = lerp(-22f, 20f, k)
                    tHeadPitch = lerp(-22f, -34f, k)
                    tHeadYaw = lerp(20f, -14f, k)
                    tRArmPitch = lerp(118f, 76f, k)
                    tRArmSpread = lerp(-32f, -10f, k)
                    tRElbowBend = lerp(86f, 18f, k)
                    tRArmYaw = lerp(-6f, 12f, k)
                    tLArmPitch = lerp(64f, 42f, k)
                    tLArmSpread = 20f
                    tLElbowBend = lerp(24f, 44f, k)
                    tLHandFlat = lerp(0.45f, 0.25f, k)
                } else {
                    // Step 4: Follow-Through (throwing arm swept back past hip, left fingertips brace near ground)
                    val u = ((f - 0.42f) / 0.58f).coerceIn(0f, 1f)
                    val k = u * u * (3f - 2f * u)
                    if (engine.horizontalSpeed < 0.45f) tHipY = lerp(0.500f, 0.490f, k)
                    tTorsoPitch = lerp(44f, 48f, k)
                    tTorsoYaw = lerp(20f, 8f, k)
                    tHeadPitch = -34f
                    tHeadYaw = lerp(-14f, -6f, k)
                    tRArmPitch = lerp(76f, -26f, k)
                    tRArmSpread = lerp(-10f, -24f, k)
                    tRElbowBend = lerp(18f, 30f, k)
                    tRArmYaw = lerp(12f, -10f, k)
                    tLArmPitch = lerp(42f, 74f, k)
                    tLArmSpread = lerp(20f, 18f, k)
                    tLElbowBend = lerp(44f, 14f, k)
                    tLHandFlat = lerp(0.25f, 0.94f, k)
                }
            } else {
                if (f < 0.45f) {
                    val u = f / 0.45f
                    val k = u * u * (3f - 2f * u)
                    tRArmPitch = lerp(126f, 64f, k)
                    tRArmSpread = lerp(-26f, -12f, k)
                    tRElbowBend = lerp(54f, 16f, k)
                    tTorsoYaw += lerp(-18f, 20f, k)
                    tTorsoPitch += k * 10f
                } else {
                    val u = ((f - 0.45f) / 0.55f).coerceIn(0f, 1f)
                    val k = u * u * (3f - 2f * u)
                    tRArmPitch = lerp(64f, -18f, k)
                    tRArmSpread = lerp(-12f, -22f, k)
                    tRElbowBend = lerp(16f, 28f, k)
                    tTorsoYaw += lerp(20f, 2f, k)
                    tTorsoPitch += (1f - k) * 10f
                }
            }
            blendSpeed = 24f
        }

        // === DUAL DAGGER SHEATHING & UNSHEATHING OVERLAY ===
        if (engine.isSheathingAnim &&
            !holdDustBag &&
            engine.dustThrowAnim <= 0.02f &&
            state != PlayerActionState.CLIMB &&
            state != PlayerActionState.MANTLE &&
            state != PlayerActionState.STEP_UP &&
            state != PlayerActionState.COVER_DASH &&
            state != PlayerActionState.HELL_SWEEP &&
            state != PlayerActionState.SPIN_KICK &&
            state != PlayerActionState.FINISHER &&
            state != PlayerActionState.BACK_JUMP &&
            state != PlayerActionState.SIDE_DODGE &&
            state != PlayerActionState.GATHER_DUST &&
            state != PlayerActionState.DUST_THROW
        ) {
            fun smooth(x: Float): Float {
                val c = x.coerceIn(0f, 1f)
                return c * c * (3f - 2f * c)
            }
            val p = engine.sheathAnimProgress.coerceIn(0f, 1f)
            val sArmPitch: Float
            val sArmSpreadAbs: Float
            val sArmYaw: Float
            val sElbowBend: Float
            val sTorsoLean: Float
            val sSheathRock: Float
            val overlayW: Float

            if (engine.sheathAnimDrawing) {
                // UNSHEATHE: Reach back to opposite hip scabbards -> Draw blades in crisp twin flourish -> Settle
                when {
                    p < 0.42f -> {
                        val k = smooth(p / 0.42f)
                        overlayW = k
                        sArmPitch = lerp(tRArmPitch, -46f, k)
                        sArmSpreadAbs = lerp(10f, 4f, k)
                        sArmYaw = lerp(0f, -22f, k)
                        sElbowBend = lerp(24f, 98f, k)
                        sTorsoLean = 6f * k
                        sSheathRock = 6f * k
                    }
                    p < 0.74f -> {
                        val k = smooth((p - 0.42f) / 0.32f)
                        overlayW = 1f
                        sArmPitch = lerp(-46f, 22f, k)
                        sArmSpreadAbs = lerp(4f, 44f, k)
                        sArmYaw = lerp(-22f, 10f, k)
                        sElbowBend = lerp(98f, 30f, k)
                        sTorsoLean = lerp(6f, -3f, k)
                        sSheathRock = lerp(6f, -5f, k)
                    }
                    else -> {
                        val k = smooth((p - 0.74f) / 0.26f)
                        overlayW = 1f - k
                        sArmPitch = 22f
                        sArmSpreadAbs = 44f
                        sArmYaw = 10f
                        sElbowBend = 30f
                        sTorsoLean = lerp(-3f, 0f, k)
                        sSheathRock = lerp(-5f, 0f, k)
                    }
                }
            } else {
                // SHEATHE: Sweep wide blades back toward waist -> Slide neatly into lower-back scabbards -> Relax
                when {
                    p < 0.30f -> {
                        val k = smooth(p / 0.30f)
                        overlayW = k
                        sArmPitch = lerp(tRArmPitch, -24f, k)
                        sArmSpreadAbs = lerp(14f, 36f, k)
                        sArmYaw = lerp(0f, -10f, k)
                        sElbowBend = lerp(28f, 76f, k)
                        sTorsoLean = 3f * k
                        sSheathRock = -3f * k
                    }
                    p < 0.64f -> {
                        val k = smooth((p - 0.30f) / 0.34f)
                        overlayW = 1f
                        sArmPitch = lerp(-24f, -48f, k)
                        sArmSpreadAbs = lerp(36f, 4f, k)
                        sArmYaw = lerp(-10f, -24f, k)
                        sElbowBend = lerp(76f, 104f, k)
                        sTorsoLean = lerp(3f, 6f, k)
                        sSheathRock = lerp(-3f, -6f, k)
                    }
                    else -> {
                        val k = smooth((p - 0.64f) / 0.36f)
                        overlayW = 1f - k
                        sArmPitch = -48f
                        sArmSpreadAbs = 4f
                        sArmYaw = -24f
                        sElbowBend = 104f
                        sTorsoLean = lerp(6f, 0f, k)
                        sSheathRock = lerp(-6f, 0f, k)
                    }
                }
            }

            tLArmPitch = lerp(tLArmPitch, sArmPitch - 2f, overlayW)
            tRArmPitch = lerp(tRArmPitch, sArmPitch + 2f, overlayW)
            tLArmSpread = lerp(tLArmSpread, sArmSpreadAbs, overlayW)
            tRArmSpread = lerp(tRArmSpread, -sArmSpreadAbs, overlayW)
            tLArmYaw = lerp(tLArmYaw, sArmYaw, overlayW)
            tRArmYaw = lerp(tRArmYaw, sArmYaw, overlayW)
            tLElbowBend = lerp(tLElbowBend, sElbowBend, overlayW)
            tRElbowBend = lerp(tRElbowBend, sElbowBend, overlayW)
            tTorsoPitch += sTorsoLean * overlayW
            tSheathRock += sSheathRock * overlayW
            blendSpeed = maxOf(blendSpeed, 28f)
        }

        // Dynamic wall-proximity tuck: prevents crouched/sprinting head, hood & arms from clipping walls
        val frontTuck = (1f - engine.wallFrontClearance).coerceIn(0f, 1f)
        if (frontTuck > 0.02f &&
            state != PlayerActionState.WALL_LEAN &&
            state != PlayerActionState.WALL_LEAN_CROUCH &&
            state != PlayerActionState.COVER_DASH &&
            state != PlayerActionState.CLIMB &&
            state != PlayerActionState.MANTLE &&
            state != PlayerActionState.STEP_UP &&
            state != PlayerActionState.HELL_SWEEP &&
            state != PlayerActionState.SPIN_KICK &&
            state != PlayerActionState.FINISHER &&
            state != PlayerActionState.BACK_JUMP &&
            state != PlayerActionState.SIDE_DODGE &&
            state != PlayerActionState.GATHER_DUST &&
            state != PlayerActionState.DUST_THROW
        ) {
            tHipZ -= frontTuck * 0.14f
            tTorsoPitch = lerp(tTorsoPitch, minOf(tTorsoPitch, 14f), frontTuck * 0.72f)
            tHeadPitch = lerp(tHeadPitch, -8f, frontTuck * 0.55f)
            tLArmPitch = lerp(tLArmPitch, 0f, frontTuck * 0.55f)
            tRArmPitch = lerp(tRArmPitch, 6f, frontTuck * 0.55f)
        }

        hipY = smoothDamp(hipY, tHipY, blendSpeed, dt)
        hipX = smoothDamp(hipX, tHipX, blendSpeed, dt)
        hipRoll = smoothDamp(hipRoll, tHipRoll, blendSpeed, dt)
        hipYaw = smoothDamp(hipYaw, tHipYaw, blendSpeed, dt)
        hipZ = smoothDamp(hipZ, tHipZ, blendSpeed, dt)
        torsoPitch = smoothDamp(torsoPitch, tTorsoPitch, blendSpeed, dt)
        torsoYaw = smoothDamp(torsoYaw, tTorsoYaw, blendSpeed, dt)
        torsoRoll = smoothDamp(torsoRoll, tTorsoRoll, blendSpeed, dt)
        headPitch = smoothDamp(headPitch, tHeadPitch, blendSpeed, dt)
        headYaw = smoothDamp(headYaw, tHeadYaw, blendSpeed * 0.8f, dt)
        lLegSwing = smoothDamp(lLegSwing, tLLegSwing, blendSpeed, dt)
        rLegSwing = smoothDamp(rLegSwing, tRLegSwing, blendSpeed, dt)
        lKneeBend = smoothDamp(lKneeBend, tLKneeBend, blendSpeed, dt)
        rKneeBend = smoothDamp(rKneeBend, tRKneeBend, blendSpeed, dt)
        lFootPitch = smoothDamp(lFootPitch, tLFootPitch, blendSpeed, dt)
        rFootPitch = smoothDamp(rFootPitch, tRFootPitch, blendSpeed, dt)
        lFootRoll = smoothDamp(lFootRoll, tLFootRoll, blendSpeed, dt)
        rFootRoll = smoothDamp(rFootRoll, tRFootRoll, blendSpeed, dt)
        lLegSpread = smoothDamp(lLegSpread, tLLegSpread, blendSpeed, dt)
        rLegSpread = smoothDamp(rLegSpread, tRLegSpread, blendSpeed, dt)
        lArmPitch = smoothDamp(lArmPitch, tLArmPitch, blendSpeed, dt)
        rArmPitch = smoothDamp(rArmPitch, tRArmPitch, blendSpeed, dt)
        lArmSpread = smoothDamp(lArmSpread, tLArmSpread, blendSpeed, dt)
        rArmSpread = smoothDamp(rArmSpread, tRArmSpread, blendSpeed, dt)
        lArmYaw = smoothDamp(lArmYaw, tLArmYaw, blendSpeed, dt)
        rArmYaw = smoothDamp(rArmYaw, tRArmYaw, blendSpeed, dt)
        lElbowBend = smoothDamp(lElbowBend, tLElbowBend, blendSpeed, dt)
        rElbowBend = smoothDamp(rElbowBend, tRElbowBend, blendSpeed, dt)
        lHandFlatWall = smoothDamp(lHandFlatWall, tLHandFlat, blendSpeed, dt)
        rHandFlatWall = smoothDamp(rHandFlatWall, tRHandFlat, blendSpeed, dt)
        skirtFlare = smoothDamp(skirtFlare, tSkirtFlare, 9f, dt)
        skirtPitch = smoothDamp(skirtPitch, tSkirtPitch, 9f, dt)
        cowlBob = smoothDamp(cowlBob, tCowlBob, 11f, dt)
        sheathRock = smoothDamp(sheathRock, tSheathRock, 11f, dt)
        val targetHoodCover = if (state == PlayerActionState.WALL_LEAN || state == PlayerActionState.WALL_LEAN_CROUCH) 1f else 0f
        wallLeanHoodBlend = smoothDamp(wallLeanHoodBlend, targetHoodCover, 12f, dt)

        val isCrouchPose = state == PlayerActionState.CROUCH_IDLE || state == PlayerActionState.CROUCH_WALK
        smoothCrouchAnkleBlend = smoothDamp(smoothCrouchAnkleBlend, if (isCrouchPose) 1f else 0f, 14f, dt)

        val glb = glbPlayerModel
        if (glb != null) {
            val groundPinState = state == PlayerActionState.IDLE ||
                state == PlayerActionState.WALK ||
                state == PlayerActionState.RUN ||
                state == PlayerActionState.CROUCH_IDLE ||
                state == PlayerActionState.CROUCH_WALK ||
                state == PlayerActionState.WALL_LEAN ||
                state == PlayerActionState.WALL_LEAN_CROUCH
            val pelvisY = if (groundPinState) {
                val lSw = lLegSwing.coerceIn(-68f, 92f)
                val rSw = rLegSwing.coerceIn(-68f, 92f)
                val lKn = lKneeBend.coerceIn(-5f, 134f)
                val rKn = rKneeBend.coerceIn(-5f, 134f)
                val lSp = (lLegSpread - 1.6f).coerceIn(-25f, 35f)
                val rSp = (rLegSpread + 1.6f).coerceIn(-35f, 25f)
                val stdLDrop = (GlbPlayerModel.THIGH_LEN * cosDeg(lSw) + GlbPlayerModel.SHIN_LEN * cosDeg(lSw - lKn)) * cosDeg(lSp)
                val stdRDrop = (GlbPlayerModel.THIGH_LEN * cosDeg(rSw) + GlbPlayerModel.SHIN_LEN * cosDeg(rSw - rKn)) * cosDeg(rSp)
                val stdPel = maxOf(stdLDrop, stdRDrop)
                if (smoothCrouchAnkleBlend > 0.01f) {
                    val lAnkDrop = if (crouchLFootTilt >= 0f) 0.080f * cosDeg(crouchLFootTilt) + 0.145f * sinDeg(crouchLFootTilt)
                                   else 0.080f * cosDeg(-crouchLFootTilt) + 0.066f * sinDeg(-crouchLFootTilt)
                    val rAnkDrop = if (crouchRFootTilt >= 0f) 0.080f * cosDeg(crouchRFootTilt) + 0.145f * sinDeg(crouchRFootTilt)
                                   else 0.080f * cosDeg(-crouchRFootTilt) + 0.066f * sinDeg(-crouchRFootTilt)
                    val crLDrop = (0.33f * cosDeg(lSw) + 0.32f * cosDeg(lSw - lKn) + lAnkDrop) * cosDeg(lSp)
                    val crRDrop = (0.33f * cosDeg(rSw) + 0.32f * cosDeg(rSw - rKn) + rAnkDrop) * cosDeg(rSp)
                    val crPel = maxOf(crLDrop, crRDrop)
                    lerp(stdPel, crPel, smoothCrouchAnkleBlend).coerceIn(0.32f, 0.78f)
                } else {
                    stdPel.coerceIn(0.28f, 0.76f)
                }
            } else {
                (0.73f + (hipY - 0.840f)).coerceIn(0.22f, 1.08f)
            }

            glb.updatePose(
                hipX = hipX,
                pelvisY = pelvisY,
                hipZ = hipZ,
                hipYaw = hipYaw,
                hipRoll = hipRoll,
                torsoPitch = torsoPitch,
                torsoYaw = torsoYaw,
                torsoRoll = torsoRoll,
                headPitch = headPitch,
                headYaw = headYaw,
                lLegSwing = lLegSwing,
                lKneeBend = lKneeBend,
                lLegSpread = lLegSpread,
                rLegSwing = rLegSwing,
                rKneeBend = rKneeBend,
                rLegSpread = rLegSpread,
                lArmPitch = lArmPitch,
                lArmSpread = lArmSpread,
                lArmYaw = lArmYaw,
                lElbowBend = lElbowBend,
                rArmPitch = rArmPitch,
                rArmSpread = rArmSpread,
                rArmYaw = rArmYaw,
                rElbowBend = rElbowBend,
                lFootWorldTilt = if (isCrouchPose) crouchLFootTilt else Float.NaN,
                rFootWorldTilt = if (isCrouchPose) crouchRFootTilt else Float.NaN
            )

            Matrix.setIdentityM(modelMat, 0)
            Matrix.translateM(modelMat, 0, engine.playerPos.x, engine.playerPos.y + engine.finisherLeapY, engine.playerPos.z)
            Matrix.rotateM(modelMat, 0, engine.playerYaw + engine.hellSweepSpinYaw + engine.spinKickSpinYaw, 0f, 1f, 0f)
            Matrix.scaleM(modelMat, 0, PLAYER_SCALE, PLAYER_SCALE, PLAYER_SCALE)
            System.arraycopy(modelMat, 0, playerWorldMat, 0, 16)
            shaders.setCullFace(false)
            glb.drawLit(shaders, modelMat, vpMatrix, mvpMat, activeShadowMul, tintedColor)
            shaders.setCullFace(true)

            val rightFreeForDust = holdDustBag || state == PlayerActionState.GATHER_DUST || state == PlayerActionState.DUST_THROW
            drawGlbPlayerDaggers(
                shaders = shaders,
                vpMatrix = vpMatrix,
                glb = glb,
                leftDrawn = weaponsDrawn,
                rightDrawn = weaponsDrawn && !rightFreeForDust,
                shadowMul = activeShadowMul
            )
            activeShadowMul = 1f
            return
        }

        sp = 0
        Matrix.setIdentityM(modelMat, 0)
        Matrix.translateM(modelMat, 0, engine.playerPos.x, engine.playerPos.y + engine.finisherLeapY, engine.playerPos.z)
        Matrix.rotateM(modelMat, 0, engine.playerYaw + engine.hellSweepSpinYaw + engine.spinKickSpinYaw, 0f, 1f, 0f)
        Matrix.scaleM(modelMat, 0, PLAYER_SCALE, PLAYER_SCALE, PLAYER_SCALE)
        Matrix.translateM(modelMat, 0, hipX, hipY, hipZ)
        Matrix.rotateM(modelMat, 0, hipYaw, 0f, 1f, 0f)
        Matrix.rotateM(modelMat, 0, hipRoll, 0f, 0f, 1f)

        // Clean tailored charcoal tunic coat hem over dark inner lining (zero ragged sawteeth)
        shaders.setCullFace(false)
        drawPart(shaders, vpMatrix, underTunicSkirt, colUnderTunic, ty = 0.04f, sx = skirtFlare, sz = skirtFlare, rx = skirtPitch * 0.85f, texId = clothTex, texStrength = 0.72f, uvX = 2.0f, uvY = 1.0f)
        drawPart(shaders, vpMatrix, tunicSkirt, colTunic, ty = 0.05f, sx = skirtFlare, sz = skirtFlare, rx = skirtPitch, texId = clothTex, texStrength = 0.84f, uvX = 2.2f, uvY = 1.0f)
        shaders.setCullFace(true)

        // Dark leather waist belt (#443832) + secondary tilted hip strap + brass buckle + compact tucked belt tail
        drawPart(shaders, vpMatrix, beltRing, colBelt, ty = 0.088f, sx = 1.18f, sz = 1.28f, texId = leatherTex, texStrength = 0.80f, uvX = 3f, uvY = 1f, specular = 0.26f)
        drawPart(shaders, vpMatrix, crossStrap, colBelt, ty = 0.040f, sx = 1.18f, sz = 1.28f, rz = 10f, texId = leatherTex, texStrength = 0.80f, uvX = 3f, uvY = 1f, specular = 0.26f)
        drawPart(shaders, vpMatrix, boxMesh, colBrass, 0.01f, 0.088f, 0.139f, 0.058f, 0.048f, 0.022f, specular = 0.72f)
        drawPart(shaders, vpMatrix, boxMesh, colBelt, 0.01f, 0.088f, 0.145f, 0.034f, 0.028f, 0.016f, specular = 0.24f)
        drawPart(shaders, vpMatrix, boxMesh, colBelt, -0.024f, -0.025f, 0.138f, 0.026f, 0.145f, 0.014f, rz = -7f, texId = leatherTex, texStrength = 0.78f, specular = 0.24f)
        drawPart(shaders, vpMatrix, boxMesh, colBelt, 0.068f, -0.018f, 0.135f, 0.024f, 0.130f, 0.013f, rz = 14f, texId = leatherTex, texStrength = 0.78f, specular = 0.24f)

        // Left-front hip leather satchel pouch (+X) matching PROT_BOY_01 front & 3/4 views
        drawPart(shaders, vpMatrix, pouchMesh, colPouch, 0.172f, -0.012f, 0.038f, sx = 1.06f, sy = 1.04f, sz = 1.06f, rz = -9f, texId = leatherTex, texStrength = 0.86f, specular = 0.24f)
        shaders.setCullFace(false)
        drawPart(shaders, vpMatrix, pouchFlap, colPouchFlap, 0.172f, -0.012f, 0.038f, sx = 1.06f, sy = 1.04f, sz = 1.06f, rz = -9f, texId = leatherTex, texStrength = 0.88f, specular = 0.28f)
        shaders.setCullFace(true)
        drawPart(shaders, vpMatrix, boxMesh, colBelt, 0.228f, 0.012f, 0.038f, 0.013f, 0.064f, 0.026f, rz = -9f, texId = leatherTex, texStrength = 0.80f, specular = 0.28f)
        drawPart(shaders, vpMatrix, detailSphere, colBrass, 0.232f, -0.018f, 0.038f, 0.020f, 0.020f, 0.020f, specular = 0.75f)

        // Stacked horizontal lower-back dual dagger scabbards (hilts opposite sides; daggers shown when sheathed)
        drawBackDualSheaths(shaders, vpMatrix, rock = sheathRock, showHilts = !weaponsDrawn)

        // ---- 12-Sided Flat-Shaded Torso + Layered Cowl + Faceted Hooded Head + Fingerless Wraps ----
        push()
        Matrix.translateM(modelMat, 0, 0f, 0.088f, 0f)
        Matrix.rotateM(modelMat, 0, torsoPitch, 1f, 0f, 0f)
        Matrix.rotateM(modelMat, 0, torsoYaw, 0f, 1f, 0f)
        Matrix.rotateM(modelMat, 0, torsoRoll, 0f, 0f, 1f)

        drawPart(shaders, vpMatrix, torsoMesh, colTunic, texId = tunicChestTex, texStrength = 0.90f, uvX = 1.0f, uvY = 1.0f, specular = 0.05f)

        // Clean subtle V/U collar throat opening (no heavy X cross-lacing, matching PROT_BOY_01)
        drawPart(shaders, vpMatrix, boxMesh, colSkin, 0f, 0.402f, 0.142f, 0.026f, 0.052f, 0.010f, rx = -14f, specular = 0.06f)

        // Layered scarf-cowl collar (#2E2F32)
        shaders.setCullFace(false)
        drawPart(shaders, vpMatrix, shoulderCowl, colHoodDark, ty = 0.422f + cowlBob, texId = clothTex, texStrength = 0.88f, uvX = 2.2f, uvY = 1.0f, specular = 0.05f)
        shaders.setCullFace(true)

        // ---- Anime Face + Layered Wheat-Blonde Hair (#D9B782) + Angular 78° Apex Hood ----
        val headWorldY = engine.playerPos.y + (hipY + 0.66f) * PLAYER_SCALE
        val camDx = engine.camPos.x - engine.playerPos.x
        val camDy = engine.camPos.y - headWorldY
        val camDz = engine.camPos.z - engine.playerPos.z
        val camToHeadSq = camDx * camDx + camDy * camDy + camDz * camDz
        if (camToHeadSq > 0.30f * 0.30f) {
            push()
            Matrix.translateM(modelMat, 0, 0f, 0.538f, 0.016f)
            Matrix.rotateM(modelMat, 0, headYaw, 0f, 1f, 0f)
            Matrix.rotateM(modelMat, 0, headPitch, 1f, 0f, 0f)
            val hs = 1.07f
            val hoodTailZ = lerp(1.0f, 0.90f, wallLeanHoodBlend)
            Matrix.scaleM(modelMat, 0, hs, hs * 0.99f, hs)

            drawPart(shaders, vpMatrix, cylMesh, colSkin, ty = -0.056f, sx = 0.090f, sy = 0.11f, sz = 0.090f, specular = 0.06f)
            drawPart(shaders, vpMatrix, headMesh, colWhite, ty = 0.072f, texId = faceTex, texStrength = 1.0f, specular = 0.14f)

            shaders.setCullFace(false)
            drawPart(shaders, vpMatrix, hairCap, colHairTint, ty = 0.076f, tz = 0.004f, texId = hairTex, texStrength = 0.94f, specular = 0.28f)
            drawPart(shaders, vpMatrix, hairLocks, colHairTint, ty = 0.076f, tz = 0.004f, texId = hairTex, texStrength = 0.94f, specular = 0.30f)

            drawPart(shaders, vpMatrix, hoodShell, colHoodDark, ty = 0.010f + cowlBob * 0.5f, tz = -0.006f + wallLeanHoodBlend * 0.014f, sz = hoodTailZ, texId = clothTex, texStrength = 0.88f, uvX = 2.0f, uvY = 1.6f, specular = 0.05f)
            drawPart(shaders, vpMatrix, hoodRim, colHoodRim, ty = 0.010f + cowlBob * 0.5f, tz = -0.006f + wallLeanHoodBlend * 0.014f, sz = hoodTailZ, texId = clothTex, texStrength = 0.82f, uvX = 2.6f, uvY = 0.6f, specular = 0.07f)
            drawPart(shaders, vpMatrix, hoodLining, colHoodInner, ty = 0.010f + cowlBob * 0.5f, tz = -0.006f + wallLeanHoodBlend * 0.014f, sz = hoodTailZ, specular = 0.02f)
            shaders.setCullFace(true)
            pop()
        }

        // ---- Short-Sleeved Arms + Khaki Fingerless Arm/Hand Wraps + Bare Fingers ----
        val rightFreeForDust = holdDustBag || state == PlayerActionState.GATHER_DUST || state == PlayerActionState.DUST_THROW
        drawArm(shaders, vpMatrix, side = 1f, shoulderPitch = lArmPitch, shoulderSpread = lArmSpread, shoulderYaw = lArmYaw, elbowBend = lElbowBend, handFlat = lHandFlatWall, holdDagger = weaponsDrawn, reverseGrip = false, holdDustBag = false)
        drawArm(shaders, vpMatrix, side = -1f, shoulderPitch = rArmPitch, shoulderSpread = rArmSpread, shoulderYaw = rArmYaw, elbowBend = rElbowBend, handFlat = rHandFlatWall, holdDagger = weaponsDrawn && !rightFreeForDust, reverseGrip = true, holdDustBag = holdDustBag)
        pop()

        // ---- Trousers (#5A4E44) + 28.5cm Cuffed Knee-High Cross-Laced Boots (#443832) ----
        drawLeg(shaders, vpMatrix, side = 1f, hipPitch = lLegSwing, hipSpread = lLegSpread, kneeBend = lKneeBend, footPitch = lFootPitch, footRoll = lFootRoll)
        drawLeg(shaders, vpMatrix, side = -1f, hipPitch = rLegSwing, hipSpread = rLegSpread, kneeBend = rKneeBend, footPitch = rFootPitch, footRoll = rFootRoll)
        activeShadowMul = 1f
    }

    /**
     * Draws both X-crossed lower-back dagger scabbards (matching the concept back view)
     * plus the uploaded `daggers.glb` models either nested inside the crossed back sheaths
     * or gripped in reverse grip in the left/right hands when unsheathed.
     */
    private fun drawGlbPlayerDaggers(
        shaders: GlShaders,
        vpMatrix: FloatArray,
        glb: GlbPlayerModel,
        leftDrawn: Boolean,
        rightDrawn: Boolean,
        shadowMul: Float
    ) {
        val daggerScale = 0.42f
        val dTint = glbDaggerTint
        dTint[0] = 1.95f * shadowMul
        dTint[1] = 1.95f * shadowMul
        dTint[2] = 2.04f * shadowMul
        dTint[3] = 1f

        val glbDagger = glbDaggerModel

        // 1. Crossed lower-back X leather scabbards locked to the animated torso matrix
        Matrix.multiplyMM(propBaseMat, 0, playerWorldMat, 0, glb.torsoLocalMat, 0)
        // Dagger A (inner): hilt up-left (+X,+Y), sheath & tip down-right (-X,-Y)
        drawGlbBackSheathAndDagger(
            shaders = shaders,
            vpMatrix = vpMatrix,
            localZ = -0.156f,
            crossDeg = -38f,
            daggerScale = daggerScale,
            sheathed = !leftDrawn,
            glbDagger = glbDagger,
            dTint = dTint
        )
        // Dagger B (outer): hilt up-right (-X,+Y), sheath & tip down-left (+X,-Y)
        drawGlbBackSheathAndDagger(
            shaders = shaders,
            vpMatrix = vpMatrix,
            localZ = -0.178f,
            crossDeg = 38f,
            daggerScale = daggerScale,
            sheathed = !rightDrawn,
            glbDagger = glbDagger,
            dTint = dTint
        )

        // Small leather X-cross belt binding strap right at the scabbard intersection
        sp = 0
        System.arraycopy(propBaseMat, 0, modelMat, 0, 16)
        drawPart(
            shaders, vpMatrix, boxMesh, colBelt,
            tx = 0f, ty = -0.025f, tz = -0.168f,
            sx = 0.088f, sy = 0.044f, sz = 0.036f,
            texId = leatherTex, texStrength = 0.85f, specular = 0.24f
        )

        // 2. Unsheathed daggers held in reverse grip (blade sweeping back along outer forearm)
        if (leftDrawn) {
            Matrix.multiplyMM(propBaseMat, 0, playerWorldMat, 0, glb.leftForearmLocalMat, 0)
            drawGlbHeldReverseGripDagger(
                shaders = shaders,
                vpMatrix = vpMatrix,
                side = 1f,
                daggerScale = daggerScale,
                glbDagger = glbDagger,
                dTint = dTint
            )
        }
        if (rightDrawn) {
            Matrix.multiplyMM(propBaseMat, 0, playerWorldMat, 0, glb.rightForearmLocalMat, 0)
            drawGlbHeldReverseGripDagger(
                shaders = shaders,
                vpMatrix = vpMatrix,
                side = -1f,
                daggerScale = daggerScale,
                glbDagger = glbDagger,
                dTint = dTint
            )
        }
    }

    private fun drawGlbBackSheathAndDagger(
        shaders: GlShaders,
        vpMatrix: FloatArray,
        localZ: Float,
        crossDeg: Float,
        daggerScale: Float,
        sheathed: Boolean,
        glbDagger: GlbPropModel?,
        dTint: FloatArray
    ) {
        // Common sheath/dagger X-cross frame centered on lower back (y=-0.025 relative to torso pivot)
        sp = 0
        System.arraycopy(propBaseMat, 0, modelMat, 0, 16)
        Matrix.translateM(modelMat, 0, 0f, -0.025f, localZ)
        Matrix.rotateM(modelMat, 0, crossDeg, 0f, 0f, 1f)
        Matrix.rotateM(modelMat, 0, -90f, 1f, 0f, 0f)
        // Shift grip upward along dagger +Z so blade crosspoint sits cleanly at the belt X center
        Matrix.translateM(modelMat, 0, 0f, 0f, 0.145f)

        // Leather scabbard + metal throat collar + chape tip covering the -Z blade
        push()
        Matrix.translateM(modelMat, 0, 0f, 0f, -0.072f)
        Matrix.rotateM(modelMat, 0, 180f, 0f, 1f, 0f)
        Matrix.scaleM(modelMat, 0, 0.90f, 0.88f, 0.69f)
        drawPart(shaders, vpMatrix, daggerSheath, colSheath, texId = leatherTex, texStrength = 0.88f, uvX = 1.5f, uvY = 2.5f, specular = 0.28f)
        drawPart(shaders, vpMatrix, boxMesh, colDaggerMetal, tz = 0.012f, sx = 0.094f, sy = 0.048f, sz = 0.026f, specular = 0.78f)
        drawPart(shaders, vpMatrix, sheathTip, colDaggerMetal, specular = 0.84f)
        pop()

        if (sheathed) {
            if (glbDagger != null) {
                System.arraycopy(modelMat, 0, propDrawMat, 0, 16)
                Matrix.scaleM(propDrawMat, 0, daggerScale, daggerScale, daggerScale)
                shaders.setCullFace(false)
                glbDagger.drawLit(shaders, propDrawMat, vpMatrix, mvpMat, dTint, glbDaggerEmissive, 0.88f)
                shaders.setCullFace(true)
            } else {
                drawPart(shaders, vpMatrix, daggerGuard, colDaggerMetal, tz = -0.074f, specular = 0.78f)
                drawPart(shaders, vpMatrix, daggerHilt, colBelt, tz = -0.070f, texId = leatherTex, texStrength = 0.75f, specular = 0.24f)
                drawPart(shaders, vpMatrix, detailSphere, colDaggerMetal, tz = 0.068f, sx = 0.040f, sy = 0.040f, sz = 0.040f, specular = 0.80f)
            }
        }
    }

    private fun drawGlbHeldReverseGripDagger(
        shaders: GlShaders,
        vpMatrix: FloatArray,
        side: Float,
        daggerScale: Float,
        glbDagger: GlbPropModel?,
        dTint: FloatArray
    ) {
        System.arraycopy(propBaseMat, 0, propDrawMat, 0, 16)
        // Measured player fist palm offset relative to elbow pivot (±0.206, 0.880, -0.020)
        Matrix.translateM(propDrawMat, 0, side * 0.014f, -0.212f, 0.018f)
        // Reverse grip: blade tip sweeps back along outer/pinky side of forearm (+Y), pommel forward out of fist (-Y)
        Matrix.rotateM(propDrawMat, 0, -side * 16f, 0f, 0f, 1f)
        Matrix.rotateM(propDrawMat, 0, -12f, 1f, 0f, 0f)
        Matrix.rotateM(propDrawMat, 0, 90f, 0f, 1f, 0f)
        Matrix.rotateM(propDrawMat, 0, 90f, 1f, 0f, 0f)

        if (glbDagger != null) {
            Matrix.scaleM(propDrawMat, 0, daggerScale, daggerScale, daggerScale)
            shaders.setCullFace(false)
            glbDagger.drawLit(shaders, propDrawMat, vpMatrix, mvpMat, dTint, glbDaggerEmissive, 0.90f)
            shaders.setCullFace(true)
        } else {
            sp = 0
            System.arraycopy(propDrawMat, 0, modelMat, 0, 16)
            drawPart(shaders, vpMatrix, daggerHilt, colBelt, texId = leatherTex, texStrength = 0.72f, specular = 0.24f)
            drawPart(shaders, vpMatrix, daggerGuard, colDaggerMetal, tz = -0.075f, specular = 0.78f)
            drawPart(shaders, vpMatrix, detailedBlade, colSteel, tz = -0.10f, emissive = daggerEmissive, specular = 0.92f)
        }
    }

    /**
     * Renders both horizontal lower-back dagger scabbards (0° to 10° waist-curve offset, hilts on
     * opposite sides matching PROT_BOY_01 Back View). Scabbards remain strapped even when drawn.
     */
    private fun drawBackDualSheaths(
        shaders: GlShaders,
        vpMatrix: FloatArray,
        rock: Float,
        showHilts: Boolean
    ) {
        // Upper horizontal scabbard: hilt on right (-X), tip pointing left (+X), slight +6.5° offset
        drawSingleBackSheath(
            shaders = shaders,
            vpMatrix = vpMatrix,
            tx = 0.015f,
            ty = 0.096f,
            tz = -0.142f,
            ry = 90f,
            tiltAngle = 6.5f + rock * 0.14f,
            showHilt = showHilts
        )
        // Lower horizontal scabbard: hilt on left (+X), tip pointing right (-X), slight +4.5° offset
        drawSingleBackSheath(
            shaders = shaders,
            vpMatrix = vpMatrix,
            tx = -0.015f,
            ty = 0.028f,
            tz = -0.144f,
            ry = -90f,
            tiltAngle = 4.5f - rock * 0.12f,
            showHilt = showHilts
        )
    }

    private fun drawSingleBackSheath(
        shaders: GlShaders,
        vpMatrix: FloatArray,
        tx: Float,
        ty: Float,
        tz: Float,
        ry: Float,
        tiltAngle: Float,
        showHilt: Boolean
    ) {
        push()
        Matrix.translateM(modelMat, 0, tx, ty, tz)
        Matrix.rotateM(modelMat, 0, ry, 0f, 1f, 0f)
        Matrix.rotateM(modelMat, 0, tiltAngle, 1f, 0f, 0f)
        Matrix.scaleM(modelMat, 0, 0.90f, 0.90f, 0.94f)
        drawPart(shaders, vpMatrix, daggerSheath, colSheath, tz = -0.14f, texId = leatherTex, texStrength = 0.88f, uvX = 1.5f, uvY = 2.5f, specular = 0.26f)
        // Leather suspension loop & steel scabbard throat + chape tip
        drawPart(shaders, vpMatrix, boxMesh, colBelt, tz = -0.04f, sx = 0.094f, sy = 0.048f, sz = 0.032f, texId = leatherTex, texStrength = 0.80f, specular = 0.24f)
        drawPart(shaders, vpMatrix, boxMesh, colDaggerMetal, tz = -0.124f, sx = 0.096f, sy = 0.046f, sz = 0.024f, specular = 0.72f)
        drawPart(shaders, vpMatrix, sheathTip, colDaggerMetal, tz = -0.14f, specular = 0.78f)
        if (showHilt) {
            drawPart(shaders, vpMatrix, daggerGuard, colDaggerMetal, tz = -0.158f, specular = 0.76f)
            drawPart(shaders, vpMatrix, daggerHilt, colBelt, tz = -0.155f, texId = leatherTex, texStrength = 0.75f, specular = 0.24f)
            drawPart(shaders, vpMatrix, detailSphere, colDaggerMetal, tz = -0.282f, sx = 0.040f, sy = 0.040f, sz = 0.040f, specular = 0.78f)
        }
        pop()
    }

    private fun drawArm(
        shaders: GlShaders,
        vpMatrix: FloatArray,
        side: Float,
        shoulderPitch: Float,
        shoulderSpread: Float,
        shoulderYaw: Float = 0f,
        elbowBend: Float,
        handFlat: Float,
        holdDagger: Boolean,
        reverseGrip: Boolean,
        holdDustBag: Boolean = false
    ) {
        push()
        Matrix.translateM(modelMat, 0, side * 0.204f, 0.388f, 0f)
        if (shoulderYaw != 0f) Matrix.rotateM(modelMat, 0, -side * shoulderYaw, 0f, 1f, 0f)
        Matrix.rotateM(modelMat, 0, shoulderSpread, 0f, 0f, 1f)
        Matrix.rotateM(modelMat, 0, -shoulderPitch, 1f, 0f, 0f)

        shaders.setCullFace(false)
        drawPart(shaders, vpMatrix, shortSleeve, colTunic, texId = clothTex, texStrength = 0.86f, uvX = 1.6f, uvY = 1.0f)
        shaders.setCullFace(true)
        drawPart(shaders, vpMatrix, upperArmMesh, colSkin, sx = 1.24f, sz = 1.24f)

        // Seamless overlapping elbow transition
        Matrix.translateM(modelMat, 0, 0f, -0.285f, 0f)
        Matrix.rotateM(modelMat, 0, -elbowBend, 1f, 0f, 0f)

        drawPart(shaders, vpMatrix, forearmMesh, colWrapTint, sx = 1.24f, sz = 1.24f, texId = bandageTex, texStrength = 0.94f, uvX = 2.0f, uvY = 1.6f)
        drawPart(shaders, vpMatrix, forearmStraps, colBelt, sx = 1.24f, sz = 1.24f, texId = leatherTex, texStrength = 0.80f, uvX = 2.0f, uvY = 1.0f, specular = 0.24f)

        // Bare articulated fingers + fingerless khaki hand-wrap covering palm & knuckles
        val palmTwistY = lerp(0f, side * 85f, handFlat)
        val palmFlareZ = lerp(0f, side * 22f, handFlat)
        drawPart(
            shaders, vpMatrix, handMesh, colSkin,
            ty = -0.228f, sx = 1.14f, sy = 1.06f, sz = 1.14f, rx = handFlat * 16f, ry = palmTwistY, rz = palmFlareZ
        )
        drawPart(
            shaders, vpMatrix, handWrapMesh, colWrapTint,
            ty = -0.228f, sx = 1.14f, sy = 1.06f, sz = 1.14f, rx = handFlat * 16f, ry = palmTwistY, rz = palmFlareZ,
            texId = bandageTex, texStrength = 0.92f, uvX = 1.5f, uvY = 1.0f, specular = 0.08f
        )

        if (holdDustBag) {
            push()
            val sparkPulse = 1.0f + sin(lastAnimTime * 28f) * 0.24f
            Matrix.translateM(modelMat, 0, 0f, -0.27f, 0.04f)
            drawPart(shaders, vpMatrix, detailSphere, colBombBody, sx = 0.140f, sy = 0.145f, sz = 0.140f)
            drawPart(shaders, vpMatrix, boxMesh, colDustTie, ty = 0.072f, sx = 0.046f, sy = 0.028f, sz = 0.046f)
            drawPart(shaders, vpMatrix, boxMesh, colFuseCord, ty = 0.102f, rz = 16f, sx = 0.016f, sy = 0.046f, sz = 0.016f)
            drawPart(
                shaders, vpMatrix, detailSphere, colBombSpark,
                tx = -0.010f, ty = 0.130f,
                sx = 0.036f * sparkPulse, sy = 0.036f * sparkPulse, sz = 0.036f * sparkPulse,
                emissive = bombSparkEmissive
            )
            pop()
        } else if (holdDagger) {
            push()
            Matrix.translateM(modelMat, 0, 0f, -0.26f, 0.01f)
            if (reverseGrip) {
                Matrix.rotateM(modelMat, 0, 180f, 0f, 1f, 0f)
                Matrix.rotateM(modelMat, 0, 18f, 1f, 0f, 0f)
            } else {
                Matrix.rotateM(modelMat, 0, -14f, 1f, 0f, 0f)
            }
            drawPart(shaders, vpMatrix, daggerHilt, colBelt, texId = leatherTex, texStrength = 0.72f, specular = 0.22f)
            drawPart(shaders, vpMatrix, detailSphere, colDaggerMetal, tz = -0.128f, sx = 0.042f, sy = 0.042f, sz = 0.042f, specular = 0.78f)
            drawPart(shaders, vpMatrix, daggerGuard, colDaggerMetal, specular = 0.78f)
            drawPart(shaders, vpMatrix, detailedBlade, colSteel, tz = 0.026f, emissive = daggerEmissive, specular = 0.92f)
            pop()
        }

        pop()
    }

    private fun drawLeg(
        shaders: GlShaders,
        vpMatrix: FloatArray,
        side: Float,
        hipPitch: Float,
        hipSpread: Float,
        kneeBend: Float,
        footPitch: Float,
        footRoll: Float = 0f
    ) {
        push()
        Matrix.translateM(modelMat, 0, side * 0.094f, -0.02f, 0f)
        Matrix.rotateM(modelMat, 0, hipSpread, 0f, 0f, 1f)
        Matrix.rotateM(modelMat, 0, -hipPitch, 1f, 0f, 0f)

        drawPart(shaders, vpMatrix, thighMesh, colTrousers, sx = 1.24f, sz = 1.24f, texId = clothTex, texStrength = 0.84f, uvX = 1.6f, uvY = 1.4f, specular = 0.05f)

        // Knee pivot & 28.5cm knee-high dark leather boot shaft (#443832) with folded knee cuff + cross-laced cloth cords (#8B7355)
        Matrix.translateM(modelMat, 0, 0f, -0.39f, 0f)
        Matrix.rotateM(modelMat, 0, kneeBend, 1f, 0f, 0f)

        drawPart(shaders, vpMatrix, shinMesh, colBoot, sx = 1.20f, sz = 1.20f, texId = leatherTex, texStrength = 0.88f, uvX = 1.6f, uvY = 2.0f, specular = 0.24f)
        drawPart(shaders, vpMatrix, bootCuff, colBoot, ty = -0.020f, sx = 1.22f, sy = 1.08f, sz = 1.22f, texId = leatherTex, texStrength = 0.88f, uvX = 2.0f, uvY = 1.0f, specular = 0.24f)
        drawPart(shaders, vpMatrix, shinStraps, colWrapTint, sx = 1.20f, sz = 1.20f, texId = bandageTex, texStrength = 0.78f, uvX = 2.0f, uvY = 1.0f, specular = 0.12f)
        push()
        Matrix.translateM(modelMat, 0, 0f, -0.365f, 0f)
        Matrix.rotateM(modelMat, 0, footPitch, 1f, 0f, 0f)
        Matrix.rotateM(modelMat, 0, footRoll, 0f, 0f, 1f)
        drawPart(shaders, vpMatrix, bootMesh, colBoot, sx = 1.18f, sy = 1.04f, sz = 1.16f, texId = leatherTex, texStrength = 0.86f, uvX = 1.6f, uvY = 1.6f, specular = 0.24f)
        drawPart(shaders, vpMatrix, bootSole, colBootSole, sx = 1.18f, sy = 1.04f, sz = 1.16f, specular = 0.14f)
        pop()
        pop()
    }

    /** Renders the PS2 Viking Guard Sentinel matched to the turnaround model sheet. */
    fun drawGuard(shaders: GlShaders, vpMatrix: FloatArray, guard: GuardRuntime) {
        val gg = glbGuardModel
        if (gg != null) {
            fun smg(x: Float): Float {
                val c = x.coerceIn(0f, 1f)
                return c * c * (3f - 2f * c)
            }

            Matrix.setIdentityM(modelMat, 0)
            Matrix.translateM(modelMat, 0, guard.pos.x, guard.pos.y, guard.pos.z)
            Matrix.rotateM(modelMat, 0, guard.yawDeg, 0f, 1f, 0f)
            Matrix.scaleM(modelMat, 0, 1.36f, 1.36f, 1.36f) // Towering burly Viking warrior vs nimble player

            val isStationaryWait = guard.fallState == GuardFallState.STANDING &&
                guard.waitTimer > 0f && !guard.isAttacking && guard.kickReactState == GuardKickReactState.NONE

            val s = sin(guard.walkCycle)
            val c = cos(guard.walkCycle)
            var tHipZ = 0f
            var tHipYaw = 0f
            // Zero-delta patrol pose for En2.glb (right arm already bent ~90° holding upright spear, left arm hanging straight)
            var tLSw = if (isStationaryWait) 2f else s * 28f
            var tRSw = if (isStationaryWait) -2f else -s * 28f
            var tLKn = if (isStationaryWait) 4f else 4f + maxOf(0f, c) * 32f + maxOf(0f, -s) * 8f
            var tRKn = if (isStationaryWait) 4f else 4f + maxOf(0f, -c) * 32f + maxOf(0f, s) * 8f
            var tLLegSpr = 2f
            var tRLegSpr = -2f

            var tTPitch = 0f
            var tTYaw = if (isStationaryWait) sin(lastAnimTime * 1.05f) * 6f else -s * 5f
            var tTRoll = if (isStationaryWait) 0f else s * 2.0f
            var tHeadP = 0f
            var tHeadY = 0f

            // Upright spear at rest (0,0,0), relaxed opposite left-arm swing during patrol
            var tLArmP = if (isStationaryWait) 0f else -s * 16f
            var tLArmSpr = 0f
            var tLArmYaw = 0f
            var tLElb = if (isStationaryWait) 4f else 10f + maxOf(0f, -s) * 10f
            var tRArmP = if (isStationaryWait) 0f else s * 5f
            var tRArmSpr = 0f
            var tRArmYaw = 0f
            var tRElb = 0f
            var tSpearPitch = 0f
            var tSpearRoll = 0f
            var tSpearYaw = 0f

            var fallPitch = 0f
            var fallPivotY = GlbPlayerModel.G_PIVOT_PELVIS_Y
            var poseBlendSpeed = 12f

            when (guard.fallState) {
                GuardFallState.STANDING -> {
                    val spearGone = guard.shieldBroken
                    // Ready DIAGONAL SPEAR BRACE smoothly when spotting player (or nervous unarmed guard if spear broke)
                    val readyBlend = if (guard.seesPlayer) 1f else smg(((guard.alertLevel - 0.25f) / 0.45f).coerceIn(0f, 1f))
                    if (readyBlend > 0.01f) {
                        if (!spearGone) {
                            // Python-verified DIAGONAL SPEAR BRACE (left hand grips shaft at d=0.032m!)
                            tTPitch = lerp(tTPitch, 2f, readyBlend)
                            tTYaw = lerp(tTYaw, if (isStationaryWait) -6f else -6f - s * 4f, readyBlend)
                            tRArmP = lerp(tRArmP, -8f, readyBlend)
                            tRArmSpr = lerp(tRArmSpr, -6f, readyBlend)
                            tRArmYaw = lerp(tRArmYaw, 0f, readyBlend)
                            tRElb = lerp(tRElb, 4f, readyBlend)
                            tSpearRoll = lerp(tSpearRoll, -50f, readyBlend)
                            tSpearPitch = lerp(tSpearPitch, 4f, readyBlend)
                            tSpearYaw = lerp(tSpearYaw, 0f, readyBlend)
                            tLArmP = lerp(tLArmP, 20f, readyBlend)
                            tLArmSpr = lerp(tLArmSpr, -40f, readyBlend)
                            tLArmYaw = lerp(tLArmYaw, -20f, readyBlend)
                            tLElb = lerp(tLElb, 90f, readyBlend)
                        } else {
                            // Natural human orthodox boxing guard stance (calibrated to guard_model.glb pre-bent R forearm)
                            val breathe = sin(lastAnimTime * 2.2f)
                            tHipYaw = lerp(tHipYaw, -6f, readyBlend)
                            tTPitch = lerp(tTPitch, 6f + breathe * 1.2f, readyBlend)
                            tTYaw = lerp(tTYaw, if (isStationaryWait) -12f + breathe * 2.5f else -10f - s * 4f, readyBlend)
                            tTRoll = lerp(tTRoll, 0f, readyBlend)
                            tHeadY = lerp(tHeadY, 16f, readyBlend)
                            tHeadP = lerp(tHeadP, -8f, readyBlend)
                            // Lead left fist forward protecting chin
                            tLArmP = lerp(tLArmP, 46f + breathe * 1.5f, readyBlend)
                            tLArmSpr = lerp(tLArmSpr, -6f, readyBlend)
                            tLArmYaw = lerp(tLArmYaw, -14f, readyBlend)
                            tLElb = lerp(tLElb, 78f, readyBlend)
                            // Rear right fist tucked at cheek/jaw with elbow down by ribs (0° rest = 90° bend!)
                            tRArmP = lerp(tRArmP, 34f + breathe * 1.5f, readyBlend)
                            tRArmSpr = lerp(tRArmSpr, 8f, readyBlend)
                            tRArmYaw = lerp(tRArmYaw, -14f, readyBlend)
                            tRElb = lerp(tRElb, 20f, readyBlend)
                        }
                        if (isStationaryWait) {
                            tLSw = lerp(tLSw, 18f, readyBlend)
                            tRSw = lerp(tRSw, -18f, readyBlend)
                            tLKn = lerp(tLKn, 24f, readyBlend)
                            tRKn = lerp(tRKn, 20f, readyBlend)
                            tLLegSpr = lerp(tLLegSpr, 6f, readyBlend)
                            tRLegSpr = lerp(tRLegSpr, -6f, readyBlend)
                        }
                    }

                    if (guard.kickReactState == GuardKickReactState.BLOCKED && !spearGone) {
                        // 50% Spear Block: Brace DIAGONAL SPEAR BRACE across chest -> absorb recoil -> quick thrust counter
                        val p = (guard.kickReactTimer / guard.kickReactDuration.coerceAtLeast(0.1f)).coerceIn(0f, 1f)
                        poseBlendSpeed = 20f
                        if (p < 0.50f) {
                            val k = smg(p / 0.16f)
                            val shock = if (p > 0.30f) sin(((p - 0.30f) / 0.20f) * Math.PI.toFloat()) else 0f
                            tTPitch = -4f * k - shock * 6f
                            tTYaw = lerp(-6f, -12f, k)
                            tRArmP = lerp(-8f, -14f, k)
                            tRArmSpr = -6f
                            tRArmYaw = 0f
                            tRElb = 6f + shock * 4f
                            tSpearRoll = -50f - shock * 5f
                            tSpearPitch = 4f + k * 6f - shock * 6f
                            tSpearYaw = 0f
                            tLArmP = lerp(20f, 24f, k)
                            tLArmSpr = -40f
                            tLArmYaw = -20f
                            tLElb = 90f + shock * 4f
                            tLSw = 20f; tLKn = 32f; tRSw = -22f; tRKn = 28f
                            tHipZ = -0.05f * k - shock * 0.04f
                        } else if (p < 0.82f) {
                            val u = ((p - 0.50f) / 0.32f).coerceIn(0f, 1f)
                            val thrust = if (u < 0.42f) smg(u / 0.42f) else 1f - smg((u - 0.42f) / 0.58f)
                            tTPitch = lerp(-4f, 18f, thrust)
                            tTYaw = lerp(-12f, 16f, thrust)
                            tRArmP = lerp(-10f, 62f, thrust)
                            tRArmSpr = lerp(-6f, 8f, thrust)
                            tRArmYaw = 0f
                            tRElb = lerp(4f, -56f, thrust)
                            tSpearPitch = lerp(6f, 64f, thrust)
                            tSpearRoll = lerp(-50f, 0f, thrust)
                            tSpearYaw = lerp(0f, -14f, thrust)
                            tLArmP = lerp(20f, 10f, thrust)
                            tLArmSpr = lerp(-40f, 18f, thrust)
                            tLArmYaw = lerp(-20f, 0f, thrust)
                            tLElb = lerp(90f, 34f, thrust)
                            tHipZ = lerp(-0.05f, 0.20f, thrust)
                            tLSw = lerp(20f, 36f, thrust)
                            tLKn = lerp(32f, 46f, thrust)
                            tRSw = lerp(-22f, -30f, thrust)
                            tRKn = lerp(28f, 14f, thrust)
                        } else {
                            val k = smg(((p - 0.82f) / 0.18f).coerceIn(0f, 1f))
                            tTPitch = lerp(4f, 2f, k); tTYaw = -6f
                            tRArmP = -8f; tRArmSpr = -6f; tRElb = 4f
                            tSpearRoll = -50f; tSpearPitch = 4f; tSpearYaw = 0f
                            tLArmP = 20f; tLArmSpr = -40f; tLArmYaw = -20f; tLElb = 90f
                            tHipZ = lerp(0.03f, 0f, k)
                        }
                    } else if (guard.kickReactState == GuardKickReactState.HIT_STAGGER) {
                        val p = (guard.kickReactTimer / guard.kickReactDuration.coerceAtLeast(0.1f)).coerceIn(0f, 1f)
                        val hitWave = sin(p * Math.PI.toFloat())
                        poseBlendSpeed = 20f
                        tTPitch = -22f * hitWave
                        tTYaw = 16f * hitWave
                        tTRoll = -7f * hitWave
                        tHeadP = -16f * hitWave
                        tHipZ = -0.14f * hitWave
                        tLSw = 22f * hitWave; tLKn = 32f * hitWave
                        tRSw = -20f * hitWave; tRKn = 26f * hitWave
                        tLArmP = lerp(tLArmP, 8f, hitWave)
                        tLArmSpr = lerp(tLArmSpr, 34f, hitWave)
                        tLElb = lerp(tLElb, 20f, hitWave)
                        tRArmP = lerp(tRArmP, 12f, hitWave)
                        tRArmSpr = lerp(tRArmSpr, -32f, hitWave)
                        tRElb = lerp(tRElb, -10f, hitWave)
                        if (!spearGone) {
                            tSpearRoll = lerp(-50f, -12f, hitWave)
                            tSpearPitch = lerp(4f, 12f, hitWave)
                        }
                    } else if (guard.isAttacking && !spearGone) {
                        // Python-verified 10-Frame Spear Thrust Animation (En2.glb zero-delta angles)
                        val p = (1f - guard.attackTimer / guard.attackDuration.coerceAtLeast(0.1f)).coerceIn(0f, 1f)
                        poseBlendSpeed = 22f
                        //                       F1      F2      F3      F4      F5      F6      F7      F8      F9     F10
                        val stops   = floatArrayOf(0.00f,  0.14f,  0.28f,  0.43f,  0.54f,  0.64f,  0.74f,  0.83f,  0.92f,  1.00f)
                        val kfHipZ  = floatArrayOf( 0.00f, -0.04f, -0.08f,  0.22f,  0.26f,  0.22f,  0.10f,  0.04f,  0.01f,  0.00f)
                        val kfTPit  = floatArrayOf(  2.0f,  -4.0f,  -6.0f,  18.0f,  20.0f,  16.0f,   4.0f,   3.0f,   2.0f,   2.0f)
                        val kfTYaw  = floatArrayOf( -6.0f, -20.0f, -28.0f,  16.0f,  18.0f,  14.0f,   4.0f,  -2.0f,  -5.0f,  -6.0f)
                        val kfRArmP = floatArrayOf( -8.0f, -28.0f, -44.0f,  58.0f,  66.0f,  54.0f,  10.0f,  -2.0f,  -6.0f,  -8.0f)
                        val kfRArmS = floatArrayOf( -6.0f,  -8.0f, -10.0f,   6.0f,   8.0f,   6.0f,  -4.0f,  -5.0f,  -6.0f,  -6.0f)
                        val kfRElb  = floatArrayOf(  4.0f,  10.0f,  18.0f, -52.0f, -60.0f, -48.0f, -12.0f,  -2.0f,   2.0f,   4.0f)
                        val kfLArmP = floatArrayOf( 20.0f,  36.0f,  42.0f,   4.0f,   0.0f,   6.0f,  18.0f,  20.0f,  20.0f,  20.0f)
                        val kfLArmS = floatArrayOf(-40.0f,   4.0f,  14.0f,  22.0f,  24.0f,  20.0f, -12.0f, -30.0f, -38.0f, -40.0f)
                        val kfLArmY = floatArrayOf(-20.0f,  -4.0f,   0.0f,   0.0f,   0.0f,   0.0f, -10.0f, -16.0f, -19.0f, -20.0f)
                        val kfLElb  = floatArrayOf( 90.0f,  44.0f,  26.0f,  36.0f,  32.0f,  38.0f,  68.0f,  84.0f,  88.0f,  90.0f)
                        val kfSpPit = floatArrayOf(  4.0f,  74.0f,  68.0f,  64.0f,  64.0f,  64.0f,  32.0f,  16.0f,   8.0f,   4.0f)
                        val kfSpRol = floatArrayOf(-50.0f,  -6.0f,  -2.0f,   0.0f,   0.0f,  -2.0f, -38.0f, -46.0f, -49.0f, -50.0f)
                        val kfSpYaw = floatArrayOf(  0.0f,  16.0f,  22.0f, -14.0f, -16.0f, -12.0f,   4.0f,   2.0f,   0.0f,   0.0f)
                        val kfLSw   = floatArrayOf( 14.0f,   8.0f,  16.0f,  36.0f,  40.0f,  34.0f,  22.0f,  16.0f,  14.0f,  14.0f)
                        val kfLKn   = floatArrayOf( 22.0f,  22.0f,  26.0f,  46.0f,  50.0f,  44.0f,  32.0f,  25.0f,  22.0f,  22.0f)
                        val kfRSw   = floatArrayOf(-14.0f,   4.0f, -12.0f, -32.0f, -36.0f, -30.0f, -20.0f, -16.0f, -14.0f, -14.0f)
                        val kfRKn   = floatArrayOf( 18.0f,  22.0f,  26.0f,  12.0f,  10.0f,  14.0f,  20.0f,  19.0f,  18.0f,  18.0f)

                        var idx = 0
                        while (idx < stops.size - 2 && p > stops[idx + 1]) idx++
                        val u = smg(((p - stops[idx]) / (stops[idx + 1] - stops[idx]).coerceAtLeast(1e-4f)))
                        tHipZ = lerp(kfHipZ[idx], kfHipZ[idx + 1], u)
                        tTPitch = lerp(kfTPit[idx], kfTPit[idx + 1], u)
                        tTYaw = lerp(kfTYaw[idx], kfTYaw[idx + 1], u)
                        tRArmP = lerp(kfRArmP[idx], kfRArmP[idx + 1], u)
                        tRArmSpr = lerp(kfRArmS[idx], kfRArmS[idx + 1], u)
                        tRElb = lerp(kfRElb[idx], kfRElb[idx + 1], u)
                        tLArmP = lerp(kfLArmP[idx], kfLArmP[idx + 1], u)
                        tLArmSpr = lerp(kfLArmS[idx], kfLArmS[idx + 1], u)
                        tLArmYaw = lerp(kfLArmY[idx], kfLArmY[idx + 1], u)
                        tLElb = lerp(kfLElb[idx], kfLElb[idx + 1], u)
                        tSpearPitch = lerp(kfSpPit[idx], kfSpPit[idx + 1], u)
                        tSpearRoll = lerp(kfSpRol[idx], kfSpRol[idx + 1], u)
                        tSpearYaw = lerp(kfSpYaw[idx], kfSpYaw[idx + 1], u)
                        tLSw = lerp(kfLSw[idx], kfLSw[idx + 1], u)
                        tLKn = lerp(kfLKn[idx], kfLKn[idx + 1], u)
                        tRSw = lerp(kfRSw[idx], kfRSw[idx + 1], u)
                        tRKn = lerp(kfRKn[idx], kfRKn[idx + 1], u)
                    } else if (guard.isAttacking && spearGone) {
                        // Anatomically verified 8-frame human straight right cross (calibrated for guard_model.glb pre-bent R forearm)
                        val p = (1f - guard.attackTimer / guard.attackDuration.coerceAtLeast(0.1f)).coerceIn(0f, 1f)
                        poseBlendSpeed = 28f
                        //                       F0      F1      F2      F3      F4      F5      F6      F7
                        val stops   = floatArrayOf(0.00f,  0.14f,  0.29f,  0.42f,  0.54f,  0.67f,  0.84f,  1.00f)
                        val kfHipZ  = floatArrayOf( 0.00f, -0.04f, -0.07f,  0.14f,  0.22f,  0.14f,  0.05f,  0.00f)
                        val kfHipY  = floatArrayOf( -6.0f, -14.0f, -20.0f,  10.0f,  18.0f,  10.0f,   2.0f,  -6.0f)
                        val kfTPit  = floatArrayOf(  6.0f,   4.0f,   5.0f,  12.0f,  14.0f,  10.0f,   7.0f,   6.0f)
                        val kfTYaw  = floatArrayOf(-12.0f, -26.0f, -36.0f,  16.0f,  28.0f,  16.0f,  -2.0f, -12.0f)
                        val kfTRol  = floatArrayOf(  0.0f,  -3.0f,  -5.0f,   4.0f,   6.0f,   3.0f,   0.0f,   0.0f)
                        val kfHYaw  = floatArrayOf( 16.0f,  34.0f,  46.0f, -24.0f, -38.0f, -24.0f,   4.0f,  16.0f)
                        val kfHPit  = floatArrayOf( -8.0f,  -8.0f,  -9.0f, -12.0f, -14.0f, -11.0f,  -9.0f,  -8.0f)
                        val kfRArmP = floatArrayOf( 34.0f,   8.0f, -10.0f,  88.0f, 102.0f,  82.0f,  46.0f,  34.0f)
                        val kfRArmS = floatArrayOf(  8.0f, -14.0f, -16.0f,   4.0f,   6.0f,   4.0f,   6.0f,   8.0f)
                        val kfRArmY = floatArrayOf(-14.0f,   4.0f,   6.0f,  -6.0f, -10.0f,  -8.0f, -12.0f, -14.0f)
                        val kfRElb  = floatArrayOf( 20.0f,  18.0f,  14.0f, -54.0f, -82.0f, -46.0f,   8.0f,  20.0f)
                        val kfLArmP = floatArrayOf( 46.0f,  52.0f,  58.0f,  40.0f,  34.0f,  38.0f,  44.0f,  46.0f)
                        val kfLArmS = floatArrayOf( -6.0f,  -6.0f,  -4.0f,  -6.0f,  -8.0f,  -6.0f,  -6.0f,  -6.0f)
                        val kfLArmY = floatArrayOf(-14.0f, -16.0f, -14.0f, -14.0f, -14.0f, -14.0f, -14.0f, -14.0f)
                        val kfLElb  = floatArrayOf( 78.0f,  72.0f,  62.0f,  92.0f,  98.0f,  94.0f,  82.0f,  78.0f)
                        val kfLSw   = floatArrayOf( 18.0f,  22.0f,  26.0f,  34.0f,  38.0f,  32.0f,  22.0f,  18.0f)
                        val kfLKn   = floatArrayOf( 24.0f,  30.0f,  34.0f,  40.0f,  42.0f,  36.0f,  28.0f,  24.0f)
                        val kfRSw   = floatArrayOf(-18.0f, -20.0f, -24.0f, -32.0f, -36.0f, -28.0f, -20.0f, -18.0f)
                        val kfRKn   = floatArrayOf( 20.0f,  24.0f,  28.0f,  16.0f,  12.0f,  16.0f,  18.0f,  20.0f)

                        var idx = 0
                        while (idx < stops.size - 2 && p > stops[idx + 1]) idx++
                        val u = smg((p - stops[idx]) / (stops[idx + 1] - stops[idx]).coerceAtLeast(1e-4f))
                        tHipZ = lerp(kfHipZ[idx], kfHipZ[idx + 1], u)
                        tHipYaw = lerp(kfHipY[idx], kfHipY[idx + 1], u)
                        tTPitch = lerp(kfTPit[idx], kfTPit[idx + 1], u)
                        tTYaw = lerp(kfTYaw[idx], kfTYaw[idx + 1], u)
                        tTRoll = lerp(kfTRol[idx], kfTRol[idx + 1], u)
                        tHeadY = lerp(kfHYaw[idx], kfHYaw[idx + 1], u)
                        tHeadP = lerp(kfHPit[idx], kfHPit[idx + 1], u)
                        tRArmP = lerp(kfRArmP[idx], kfRArmP[idx + 1], u)
                        tRArmSpr = lerp(kfRArmS[idx], kfRArmS[idx + 1], u)
                        tRArmYaw = lerp(kfRArmY[idx], kfRArmY[idx + 1], u)
                        tRElb = lerp(kfRElb[idx], kfRElb[idx + 1], u)
                        tLArmP = lerp(kfLArmP[idx], kfLArmP[idx + 1], u)
                        tLArmSpr = lerp(kfLArmS[idx], kfLArmS[idx + 1], u)
                        tLArmYaw = lerp(kfLArmY[idx], kfLArmY[idx + 1], u)
                        tLElb = lerp(kfLElb[idx], kfLElb[idx + 1], u)
                        tLSw = lerp(kfLSw[idx], kfLSw[idx + 1], u)
                        tLKn = lerp(kfLKn[idx], kfLKn[idx + 1], u)
                        tRSw = lerp(kfRSw[idx], kfRSw[idx + 1], u)
                        tRKn = lerp(kfRKn[idx], kfRKn[idx + 1], u)
                        tLLegSpr = 6f
                        tRLegSpr = -6f
                    } else if (guard.evadeTimer > 0f) {
                        // Alert guard sidestepping a telegraphed 1s Dust Throw
                        val ef = sin((guard.evadeTimer / GameEngine.GUARD_EVADE_DURATION).coerceIn(0f, 1f) * Math.PI.toFloat())
                        poseBlendSpeed = 24f
                        tTPitch = 8f * ef
                        tTRoll = 14f * ef
                        tHeadY = -12f * ef
                        tLSw = 24f * ef; tLKn = 38f * ef
                        tRSw = -16f * ef; tRKn = 26f * ef
                    } else if (guard.dustBlindedTimer > 0f) {
                        // Step 04 Concept Art: Dust-blinded guard reels back with both hands covering eyes/helm
                        val sway = sin(lastAnimTime * 7.5f)
                        val flinch = sin(lastAnimTime * 11.5f)
                        poseBlendSpeed = 18f
                        tTPitch = -14f + sway * 4f
                        tTRoll = sway * 7f
                        tTYaw = flinch * 10f
                        tHeadP = -18f + sway * 4f
                        tHeadY = flinch * 18f
                        tHipZ = -0.06f
                        tLSw = 18f; tLKn = 28f
                        tRSw = -16f; tRKn = 24f
                        tLArmP = 116f; tLArmSpr = 14f; tLArmYaw = 18f; tLElb = 104f
                        tRArmP = 112f; tRArmSpr = -16f; tRArmYaw = -16f; tRElb = 98f
                        if (!spearGone) {
                            tSpearPitch = -22f
                            tSpearRoll = -68f
                        }
                    } else if (guard.stunTimer > 0f) {
                        tTRoll = sin(guard.stunTimer * 14f) * 6f
                        tTPitch = 10f
                        tHeadP = 10f
                    }
                }
                GuardFallState.SWEPT_FALLING -> {
                    val k = smg(guard.fallAnimProgress.coerceIn(0f, 1f))
                    poseBlendSpeed = 24f
                    fallPitch = lerp(0f, -86f, k)
                    fallPivotY = lerp(GlbPlayerModel.G_PIVOT_PELVIS_Y, 0.16f, k)
                    tLSw = lerp(0f, 34f, k); tRSw = lerp(0f, 24f, k)
                    tLKn = lerp(6f, 48f, k); tRKn = lerp(6f, 40f, k)
                    tLArmSpr = lerp(0f, 52f, k); tRArmSpr = lerp(0f, -48f, k)
                    tLArmP = lerp(0f, 20f, k); tRArmP = lerp(0f, 14f, k)
                    tRElb = -10f
                }
                GuardFallState.KNOCKED_DOWN, GuardFallState.KNOCKED_OUT, GuardFallState.DEFEATED -> {
                    val groan = if (guard.fallState == GuardFallState.KNOCKED_DOWN) sin(guard.fallTimer * 3.1f) else 0f
                    poseBlendSpeed = 24f
                    fallPitch = -88f + groan * 1.5f
                    fallPivotY = 0.15f
                    tLSw = 26f; tRSw = 18f
                    tLKn = 40f; tRKn = 30f
                    tLArmSpr = 54f; tRArmSpr = -50f
                    tLArmP = 18f; tRArmP = 14f
                    tRElb = -10f
                    tHeadY = if (guard.fallState == GuardFallState.DEFEATED) 26f else groan * 14f
                }
                GuardFallState.GETTING_UP -> {
                    val k = smg(guard.fallAnimProgress.coerceIn(0f, 1f))
                    poseBlendSpeed = 20f
                    fallPitch = lerp(-88f, 0f, k)
                    fallPivotY = lerp(0.15f, GlbPlayerModel.G_PIVOT_PELVIS_Y, k)
                    tLSw = lerp(26f, 0f, k); tRSw = lerp(18f, 0f, k)
                    tLKn = lerp(40f, 4f, k); tRKn = lerp(30f, 4f, k)
                    tLArmSpr = lerp(54f, 0f, k); tRArmSpr = lerp(-50f, 0f, k)
                    tRElb = 0f
                }
            }

            if (guard.shieldBroken) {
                tSpearPitch = 0f
                tSpearRoll = 0f
                tSpearYaw = 0f
            }

            // Smooth per-guard interpolation so state transitions never snap in 1 frame
            val ps = guardPoseStates.getOrPut(guard.def.id) { GuardPoseState() }
            val gDt = if (ps.lastTime < 0f) 0.016f else (lastAnimTime - ps.lastTime).coerceIn(0.001f, 0.05f)
            ps.lastTime = lastAnimTime
            val alpha = if (!ps.initialized) 1f else (1f - kotlin.math.exp(-poseBlendSpeed * gDt)).coerceIn(0f, 1f)
            ps.initialized = true

            ps.hipZ = lerp(ps.hipZ, tHipZ, alpha)
            ps.hipYaw = lerp(ps.hipYaw, tHipYaw, alpha)
            ps.lSw = lerp(ps.lSw, tLSw, alpha)
            ps.rSw = lerp(ps.rSw, tRSw, alpha)
            ps.lKn = lerp(ps.lKn, tLKn, alpha)
            ps.rKn = lerp(ps.rKn, tRKn, alpha)
            ps.lLegSpr = lerp(ps.lLegSpr, tLLegSpr, alpha)
            ps.rLegSpr = lerp(ps.rLegSpr, tRLegSpr, alpha)
            ps.tPitch = lerp(ps.tPitch, tTPitch, alpha)
            ps.tYaw = lerp(ps.tYaw, tTYaw, alpha)
            ps.tRoll = lerp(ps.tRoll, tTRoll, alpha)
            ps.headP = lerp(ps.headP, tHeadP, alpha)
            ps.headY = lerp(ps.headY, tHeadY, alpha)
            ps.lArmP = lerp(ps.lArmP, tLArmP, alpha)
            ps.lArmSpr = lerp(ps.lArmSpr, tLArmSpr, alpha)
            ps.lArmYaw = lerp(ps.lArmYaw, tLArmYaw, alpha)
            ps.lElb = lerp(ps.lElb, tLElb, alpha)
            ps.rArmP = lerp(ps.rArmP, tRArmP, alpha)
            ps.rArmSpr = lerp(ps.rArmSpr, tRArmSpr, alpha)
            ps.rArmYaw = lerp(ps.rArmYaw, tRArmYaw, alpha)
            ps.rElb = lerp(ps.rElb, tRElb, alpha)
            ps.spearPitch = lerp(ps.spearPitch, tSpearPitch, alpha)
            ps.spearRoll = lerp(ps.spearRoll, tSpearRoll, alpha)
            ps.spearYaw = lerp(ps.spearYaw, tSpearYaw, alpha)

            if (fallPitch != 0f) {
                Matrix.translateM(modelMat, 0, 0f, fallPivotY, 0f)
                Matrix.rotateM(modelMat, 0, fallPitch, 1f, 0f, 0f)
                Matrix.translateM(modelMat, 0, 0f, -GlbPlayerModel.G_PIVOT_PELVIS_Y, 0f)
            }

            // Ground boots accurately using measured En2.glb leg segment lengths
            val lDrop = GlbPlayerModel.G_THIGH_LEN * cosDeg(ps.lSw.coerceIn(-68f, 92f)) +
                GlbPlayerModel.G_SHIN_LEN * cosDeg(ps.lSw.coerceIn(-68f, 92f) - ps.lKn.coerceIn(-5f, 134f))
            val rDrop = GlbPlayerModel.G_THIGH_LEN * cosDeg(ps.rSw.coerceIn(-68f, 92f)) +
                GlbPlayerModel.G_SHIN_LEN * cosDeg(ps.rSw.coerceIn(-68f, 92f) - ps.rKn.coerceIn(-5f, 134f))
            val guardPelvisY = if (guard.fallState == GuardFallState.STANDING) {
                (GlbPlayerModel.G_PIVOT_PELVIS_Y - GlbPlayerModel.G_PIVOT_HIP_Y + maxOf(lDrop, rDrop)).coerceIn(0.42f, 0.635f)
            } else {
                GlbPlayerModel.G_PIVOT_PELVIS_Y
            }

            gg.updatePose(
                hipX = 0f,
                pelvisY = guardPelvisY,
                hipZ = ps.hipZ,
                hipYaw = ps.hipYaw,
                hipRoll = 0f,
                torsoPitch = ps.tPitch,
                torsoYaw = ps.tYaw,
                torsoRoll = ps.tRoll,
                headPitch = ps.headP,
                headYaw = ps.headY,
                lLegSwing = ps.lSw,
                lKneeBend = ps.lKn,
                lLegSpread = ps.lLegSpr,
                rLegSwing = ps.rSw,
                rKneeBend = ps.rKn,
                rLegSpread = ps.rLegSpr,
                lArmPitch = ps.lArmP,
                lArmSpread = ps.lArmSpr,
                lArmYaw = ps.lArmYaw,
                lElbowBend = ps.lElb,
                rArmPitch = ps.rArmP,
                rArmSpread = ps.rArmSpr,
                rArmYaw = ps.rArmYaw,
                rElbowBend = ps.rElb,
                spearPitch = ps.spearPitch,
                spearRoll = ps.spearRoll,
                spearYaw = ps.spearYaw,
                spearBroken = guard.shieldBroken
            )
            val shadowMul = 1f
            shaders.setCullFace(false)
            gg.drawLit(shaders, modelMat, vpMatrix, mvpMat, shadowMul, tintedColor)
            shaders.setCullFace(true)
            return
        }

        sp = 0
        val s = sin(guard.walkCycle)
        val alertGlow = when {
            guard.stunTimer > 0f -> guardStunEmissive
            guard.alertLevel >= 0.8f -> guardRedEmissive
            guard.alertLevel >= 0.18f -> guardAmberEmissive
            else -> noEmissive
        }

        Matrix.setIdentityM(modelMat, 0)
        Matrix.translateM(modelMat, 0, guard.pos.x, guard.pos.y, guard.pos.z)
        Matrix.rotateM(modelMat, 0, guard.yawDeg, 0f, 1f, 0f)

        // Compute pose parameters for standing patrol vs Hell-Sweep balance loss, airborne fall, hard slam & recovery
        var gHipY = 0.91f + abs(s) * 0.022f
        var gBodyPitch = 0f
        var gBodyYaw = 0f
        var gBodyRoll = 0f
        var gHeadYaw = 0f
        var gHeadPitch = 0f
        var gLArmSwing = -4f - s * 10f
        var gRArmSwing = 12f
        var gLArmSpread = 14f
        var gRArmSpread = -12f
        var gLElbow = 28f
        var gRElbow = 78f
        var gSpearLayFlat = 0f
        var gShieldRaise = 0f
        var gLLegSwing = s * 22f
        var gRLegSwing = -s * 22f
        var gLKnee = maxOf(6f, -s * 26f)
        var gRKnee = maxOf(6f, s * 26f)
        var gLLegSpread = 0f
        var gRLegSpread = 0f
        var gSkirtSwing = abs(s) * 5f

        when (guard.fallState) {
            GuardFallState.STANDING -> {
                fun smg(x: Float): Float {
                    val c = x.coerceIn(0f, 1f)
                    return c * c * (3f - 2f * c)
                }
                when (guard.kickReactState) {
                    GuardKickReactState.HIT_STAGGER -> {
                        // Steps 4 -> 5 -> 6 -> 7: Chest kicked, front foot lifted, stagger backward recoil, re-stance
                        val p = (guard.kickReactTimer / guard.kickReactDuration.coerceAtLeast(0.1f)).coerceIn(0f, 1f)
                        val stops = floatArrayOf(0.00f, 0.14f, 0.36f, 0.62f, 0.84f, 1.00f)
                        val kfHipY   = floatArrayOf(0.91f, 0.88f, 0.85f, 0.87f, 0.90f, 0.91f)
                        val kfPitch  = floatArrayOf(  0f,  -18f,  -22f,  -14f,   -4f,    0f)
                        val kfRoll   = floatArrayOf(  0f,   -8f,   -6f,    4f,    2f,    0f)
                        val kfHeadP  = floatArrayOf(  0f,  -16f,  -20f,  -10f,   -4f,    0f)
                        val kfLLeg   = floatArrayOf(  4f,   44f,   32f,   18f,    8f,    0f)
                        val kfLKnee  = floatArrayOf(  8f,   56f,   42f,   28f,   14f,    6f)
                        val kfRLeg   = floatArrayOf( -4f,  -12f,  -22f,  -16f,   -8f,    0f)
                        val kfRKnee  = floatArrayOf(  8f,   22f,   36f,   28f,   14f,    6f)
                        val kfLArm   = floatArrayOf( -4f,   18f,   26f,   14f,    4f,   -4f)
                        val kfLSprdA = floatArrayOf( 14f,   44f,   48f,   32f,   18f,   14f)
                        val kfLElb   = floatArrayOf( 28f,   26f,   22f,   28f,   28f,   28f)
                        val kfRArm   = floatArrayOf( 12f,   62f,   74f,   48f,   24f,   12f)
                        val kfRSprdA = floatArrayOf(-12f,  -34f,  -38f,  -26f,  -16f,  -12f)
                        val kfRElb   = floatArrayOf( 78f,   34f,   28f,   52f,   68f,   78f)
                        var idx = 0
                        while (idx < stops.size - 2 && p > stops[idx + 1]) idx++
                        val k = smg((p - stops[idx]) / (stops[idx + 1] - stops[idx]).coerceAtLeast(1e-4f))
                        gHipY = lerp(kfHipY[idx], kfHipY[idx + 1], k)
                        gBodyPitch = lerp(kfPitch[idx], kfPitch[idx + 1], k)
                        gBodyRoll = lerp(kfRoll[idx], kfRoll[idx + 1], k)
                        gHeadPitch = lerp(kfHeadP[idx], kfHeadP[idx + 1], k)
                        gLLegSwing = lerp(kfLLeg[idx], kfLLeg[idx + 1], k)
                        gLKnee = lerp(kfLKnee[idx], kfLKnee[idx + 1], k)
                        gRLegSwing = lerp(kfRLeg[idx], kfRLeg[idx + 1], k)
                        gRKnee = lerp(kfRKnee[idx], kfRKnee[idx + 1], k)
                        gLArmSwing = lerp(kfLArm[idx], kfLArm[idx + 1], k)
                        gLArmSpread = lerp(kfLSprdA[idx], kfLSprdA[idx + 1], k)
                        gLElbow = lerp(kfLElb[idx], kfLElb[idx + 1], k)
                        gRArmSwing = lerp(kfRArm[idx], kfRArm[idx + 1], k)
                        gRArmSpread = lerp(kfRSprdA[idx], kfRSprdA[idx + 1], k)
                        gRElbow = lerp(kfRElb[idx], kfRElb[idx + 1], k)
                        gSkirtSwing = 4f
                    }
                    GuardKickReactState.BLOCKED -> {
                        // Steps 1 -> 8: Raise oak shield center-chest -> absorb deflection -> spear counter-thrust -> disengage
                        val p = (guard.kickReactTimer / guard.kickReactDuration.coerceAtLeast(0.1f)).coerceIn(0f, 1f)
                        val stops = floatArrayOf(0.00f, 0.20f, 0.42f, 0.56f, 0.72f, 0.86f, 1.00f)
                        val kfHipY   = floatArrayOf(0.91f, 0.88f, 0.86f, 0.87f, 0.85f, 0.89f, 0.91f)
                        val kfPitch  = floatArrayOf(  0f,    4f,   -6f,   -3f,   14f,    6f,    0f)
                        val kfYaw    = floatArrayOf(  0f,   -8f,   -6f,   -4f,   18f,    8f,    0f)
                        val kfShld   = floatArrayOf(0.0f,  1.0f,  1.0f,  1.0f, 0.65f, 0.25f,  0.0f)
                        val kfLArm   = floatArrayOf( -4f,   36f,   32f,   34f,   18f,    8f,   -4f)
                        val kfLSprdA = floatArrayOf( 14f,  -28f,  -28f,  -26f,  -10f,    6f,   14f)
                        val kfLElb   = floatArrayOf( 28f,   74f,   76f,   72f,   56f,   38f,   28f)
                        val kfRArm   = floatArrayOf( 12f,  -12f,  -16f,  -20f,   82f,   38f,   12f)
                        val kfRSprdA = floatArrayOf(-12f,  -16f,  -18f,  -16f,  -12f,  -12f,  -12f)
                        val kfRElb   = floatArrayOf( 78f,   92f,   94f,   98f,   16f,   52f,   78f)
                        val kfLLeg   = floatArrayOf(  0f,   14f,   16f,   14f,   26f,   12f,    0f)
                        val kfLKnee  = floatArrayOf(  8f,   24f,   28f,   26f,   38f,   18f,    8f)
                        val kfRLeg   = floatArrayOf(  0f,  -14f,  -18f,  -14f,  -22f,  -10f,    0f)
                        val kfRKnee  = floatArrayOf(  8f,   22f,   26f,   22f,   24f,   14f,    8f)
                        var idx = 0
                        while (idx < stops.size - 2 && p > stops[idx + 1]) idx++
                        val k = smg((p - stops[idx]) / (stops[idx + 1] - stops[idx]).coerceAtLeast(1e-4f))
                        gHipY = lerp(kfHipY[idx], kfHipY[idx + 1], k)
                        gBodyPitch = lerp(kfPitch[idx], kfPitch[idx + 1], k)
                        gBodyYaw = lerp(kfYaw[idx], kfYaw[idx + 1], k)
                        gShieldRaise = lerp(kfShld[idx], kfShld[idx + 1], k)
                        gLArmSwing = lerp(kfLArm[idx], kfLArm[idx + 1], k)
                        gLArmSpread = lerp(kfLSprdA[idx], kfLSprdA[idx + 1], k)
                        gLElbow = lerp(kfLElb[idx], kfLElb[idx + 1], k)
                        gRArmSwing = lerp(kfRArm[idx], kfRArm[idx + 1], k)
                        gRArmSpread = lerp(kfRSprdA[idx], kfRSprdA[idx + 1], k)
                        gRElbow = lerp(kfRElb[idx], kfRElb[idx + 1], k)
                        gLLegSwing = lerp(kfLLeg[idx], kfLLeg[idx + 1], k)
                        gLKnee = lerp(kfLKnee[idx], kfLKnee[idx + 1], k)
                        gRLegSwing = lerp(kfRLeg[idx], kfRLeg[idx + 1], k)
                        gRKnee = lerp(kfRKnee[idx], kfRKnee[idx + 1], k)
                        gLLegSpread = 7f
                        gRLegSpread = -7f
                        gSkirtSwing = 2f
                    }
                    GuardKickReactState.NONE -> {
                        if (guard.dustBlindedTimer > 0f) {
                            val sway = sin(lastAnimTime * 7.5f)
                            gBodyPitch = -14f
                            gBodyRoll = sway * 7f
                            gHeadPitch = -16f
                            gHeadYaw = sin(lastAnimTime * 11.5f) * 18f
                            gLArmSwing = 112f; gLArmSpread = 14f; gLElbow = 102f
                            gRArmSwing = 108f; gRArmSpread = -16f; gRElbow = 96f
                        } else if (guard.isAttacking && guard.shieldBroken) {
                            // Procedural fallback human straight right cross animation
                            val p = (1f - guard.attackTimer / guard.attackDuration.coerceAtLeast(0.1f)).coerceIn(0f, 1f)
                            val stops   = floatArrayOf(0.00f, 0.14f, 0.29f, 0.42f, 0.54f, 0.67f, 0.84f, 1.00f)
                            val kfPitch = floatArrayOf(   6f,    4f,    5f,   14f,   16f,   11f,    7f,    6f)
                            val kfYaw   = floatArrayOf( -12f,  -26f,  -36f,   18f,   30f,   16f,   -2f,  -12f)
                            val kfRoll  = floatArrayOf(   0f,   -3f,   -5f,    4f,    6f,    3f,    0f,    0f)
                            val kfRArm  = floatArrayOf(  38f,   12f,  -10f,   88f,   96f,   76f,   46f,   38f)
                            val kfRSpr  = floatArrayOf(  -8f,  -18f,  -20f,   -2f,    2f,   -4f,   -8f,   -8f)
                            val kfRElb  = floatArrayOf(  92f,   88f,   82f,   20f,    6f,   32f,   82f,   92f)
                            val kfLArm  = floatArrayOf(  46f,   52f,   58f,   42f,   36f,   40f,   44f,   46f)
                            val kfLSpr  = floatArrayOf(   8f,    8f,   10f,   12f,   14f,   10f,    8f,    8f)
                            val kfLElb  = floatArrayOf(  86f,   80f,   72f,   94f,   98f,   94f,   88f,   86f)
                            var idx = 0
                            while (idx < stops.size - 2 && p > stops[idx + 1]) idx++
                            val k = smg((p - stops[idx]) / (stops[idx + 1] - stops[idx]).coerceAtLeast(1e-4f))
                            gBodyPitch = lerp(kfPitch[idx], kfPitch[idx + 1], k)
                            gBodyYaw = lerp(kfYaw[idx], kfYaw[idx + 1], k)
                            gBodyRoll = lerp(kfRoll[idx], kfRoll[idx + 1], k)
                            gHeadYaw = -gBodyYaw * 0.82f
                            gHeadPitch = -8f
                            gRArmSwing = lerp(kfRArm[idx], kfRArm[idx + 1], k)
                            gRArmSpread = lerp(kfRSpr[idx], kfRSpr[idx + 1], k)
                            gRElbow = lerp(kfRElb[idx], kfRElb[idx + 1], k)
                            gLArmSwing = lerp(kfLArm[idx], kfLArm[idx + 1], k)
                            gLArmSpread = lerp(kfLSpr[idx], kfLSpr[idx + 1], k)
                            gLElbow = lerp(kfLElb[idx], kfLElb[idx + 1], k)
                        } else if (guard.stunTimer > 0f) {
                            gBodyRoll = sin(guard.stunTimer * 14f) * 6f
                            gBodyPitch = 8f
                        }
                    }
                }
            }
            GuardFallState.SWEPT_FALLING -> {
                fun sm(x: Float): Float {
                    val c = x.coerceIn(0f, 1f)
                    return c * c * (3f - 2f * c)
                }
                val p = guard.fallAnimProgress.coerceIn(0f, 1f)
                // Steps 4 -> 5 -> 6 -> 7 -> 8 (Ankle Swept -> Airborne Rotation -> Hard Impact on Back)
                val stops = floatArrayOf(0.00f, 0.22f, 0.50f, 0.78f, 0.90f, 1.00f)
                val kfHipY   = floatArrayOf(0.91f, 0.84f, 0.65f, 0.38f, 0.26f, 0.24f)
                val kfPitch  = floatArrayOf( 0f,  -26f,  -54f,  -78f,  -83f,  -88f)
                val kfRoll   = floatArrayOf( 0f,   -8f,    6f,    2f,   -2f,    0f)
                val kfLLeg   = floatArrayOf( 0f,   48f,   62f,   52f,   42f,   32f)
                val kfRLeg   = floatArrayOf( 0f,   14f,   54f,   46f,   34f,   24f)
                val kfLKnee  = floatArrayOf( 8f,   24f,   38f,   58f,   68f,   58f)
                val kfRKnee  = floatArrayOf( 8f,   34f,   48f,   62f,   58f,   48f)
                val kfLSprd  = floatArrayOf( 0f,    4f,    8f,   10f,   12f,   11f)
                val kfRSprd  = floatArrayOf( 0f,   -4f,   -7f,   -9f,  -12f,  -11f)
                val kfRArm   = floatArrayOf(12f,   68f,  122f,  152f,  144f,  150f)
                val kfRSprdA = floatArrayOf(-12f, -24f,  -34f,  -42f,  -48f,  -50f)
                val kfRElb   = floatArrayOf(78f,   44f,   30f,   22f,   28f,   18f)
                val kfLArm   = floatArrayOf(-4f,   34f,   56f,   36f,   24f,   18f)
                val kfLSprdA = floatArrayOf(12f,   34f,   48f,   54f,   58f,   56f)
                val kfLElb   = floatArrayOf(22f,   30f,   36f,   32f,   30f,   26f)
                val kfFlat   = floatArrayOf(0f,  0.15f, 0.45f, 0.78f, 0.94f,  1.0f)

                var idx = 0
                while (idx < stops.size - 2 && p > stops[idx + 1]) idx++
                val k = sm((p - stops[idx]) / (stops[idx + 1] - stops[idx]).coerceAtLeast(1e-4f))

                gHipY = lerp(kfHipY[idx], kfHipY[idx + 1], k)
                gBodyPitch = lerp(kfPitch[idx], kfPitch[idx + 1], k)
                gBodyRoll = lerp(kfRoll[idx], kfRoll[idx + 1], k)
                gLLegSwing = lerp(kfLLeg[idx], kfLLeg[idx + 1], k)
                gRLegSwing = lerp(kfRLeg[idx], kfRLeg[idx + 1], k)
                gLKnee = lerp(kfLKnee[idx], kfLKnee[idx + 1], k)
                gRKnee = lerp(kfRKnee[idx], kfRKnee[idx + 1], k)
                gLLegSpread = lerp(kfLSprd[idx], kfLSprd[idx + 1], k)
                gRLegSpread = lerp(kfRSprd[idx], kfRSprd[idx + 1], k)
                gRArmSwing = lerp(kfRArm[idx], kfRArm[idx + 1], k)
                gRArmSpread = lerp(kfRSprdA[idx], kfRSprdA[idx + 1], k)
                gRElbow = lerp(kfRElb[idx], kfRElb[idx + 1], k)
                gLArmSwing = lerp(kfLArm[idx], kfLArm[idx + 1], k)
                gLArmSpread = lerp(kfLSprdA[idx], kfLSprdA[idx + 1], k)
                gLElbow = lerp(kfLElb[idx], kfLElb[idx + 1], k)
                gSpearLayFlat = lerp(kfFlat[idx], kfFlat[idx + 1], k)
                gHeadPitch = lerp(0f, -14f, p)
                gSkirtSwing = 0f
            }
            GuardFallState.KNOCKED_DOWN -> {
                val groan = sin(guard.fallTimer * 3.1f)
                gHipY = 0.24f
                gBodyPitch = -88f + groan * 1.4f
                gBodyRoll = groan * 2.0f
                gHeadYaw = sin(guard.fallTimer * 2.4f) * 18f
                gHeadPitch = -10f
                gLLegSwing = 32f + groan * 2.5f
                gRLegSwing = 24f - groan * 2.0f
                gLKnee = 58f
                gRKnee = 48f
                gLLegSpread = 11f
                gRLegSpread = -11f
                gRArmSwing = 150f
                gRArmSpread = -50f
                gRElbow = 18f
                gLArmSwing = 18f
                gLArmSpread = 56f
                gLElbow = 26f
                gSpearLayFlat = 1.0f
                gSkirtSwing = 0f
            }
            GuardFallState.KNOCKED_OUT, GuardFallState.DEFEATED -> {
                // Still motionless body flat on back (defeated or knocked unconscious)
                gHipY = 0.23f
                gBodyPitch = -89f
                gBodyRoll = if (guard.fallState == GuardFallState.DEFEATED) 5f else -3f
                gHeadYaw = if (guard.fallState == GuardFallState.DEFEATED) 28f else -22f
                gHeadPitch = -8f
                gLLegSwing = 20f
                gRLegSwing = 14f
                gLKnee = 26f
                gRKnee = 18f
                gLLegSpread = 12f
                gRLegSpread = -10f
                gRArmSwing = 160f
                gRArmSpread = -58f
                gRElbow = 14f
                gLArmSwing = 12f
                gLArmSpread = 62f
                gLElbow = 20f
                gSpearLayFlat = 1.0f
                gSkirtSwing = 0f
            }
            GuardFallState.GETTING_UP -> {
                val p = guard.fallAnimProgress.coerceIn(0f, 1f)
                val k = p * p * (3f - 2f * p)
                gHipY = lerp(0.24f, 0.91f, k)
                gBodyPitch = lerp(-88f, 0f, k)
                gLLegSwing = lerp(32f, 0f, k)
                gRLegSwing = lerp(24f, 0f, k)
                gLKnee = lerp(58f, 6f, k)
                gRKnee = lerp(48f, 6f, k)
                gLLegSpread = lerp(11f, 0f, k)
                gRLegSpread = lerp(-11f, 0f, k)
                gRArmSwing = lerp(150f, 12f, k)
                gRArmSpread = lerp(-50f, -12f, k)
                gRElbow = lerp(18f, 78f, k)
                gLArmSwing = lerp(18f, -4f, k)
                gLArmSpread = lerp(56f, 12f, k)
                gLElbow = lerp(26f, 22f, k)
                gSpearLayFlat = 1f - k
                gSkirtSwing = 0f
            }
        }

        Matrix.translateM(modelMat, 0, 0f, gHipY, 0f)
        if (gBodyYaw != 0f) Matrix.rotateM(modelMat, 0, gBodyYaw, 0f, 1f, 0f)
        if (gBodyPitch != 0f) Matrix.rotateM(modelMat, 0, gBodyPitch, 1f, 0f, 0f)
        if (gBodyRoll != 0f) Matrix.rotateM(modelMat, 0, gBodyRoll, 0f, 0f, 1f)

        // 1. Chainmail shirt skirt hem underneath center-split riveted brown brigandine thigh panels
        shaders.setCullFace(false)
        drawPart(shaders, vpMatrix, vikingLoinApron, colVikingMail, ty = 0.04f, rx = -gSkirtSwing, texId = chainmailTex, texStrength = 0.95f, uvX = 2.6f, uvY = 2.4f, specular = 0.44f)
        drawPart(shaders, vpMatrix, vikingLoinApron, colVikingMail, ty = 0.04f, ry = 180f, rx = -gSkirtSwing, texId = chainmailTex, texStrength = 0.95f, uvX = 2.6f, uvY = 2.4f, specular = 0.44f)
        // Front center-split brigandine panels
        drawPart(shaders, vpMatrix, vikingBrigandinePanel, colVikingBrigandine, tx = -0.098f, ty = 0.055f, ry = -6f, rx = -gSkirtSwing, texId = vikingBrigandineTex, texStrength = 0.98f, uvX = 1.0f, uvY = 1.2f, specular = 0.24f)
        drawPart(shaders, vpMatrix, vikingBrigandinePanel, colVikingBrigandine, tx =  0.098f, ty = 0.055f, ry =  6f, rx = -gSkirtSwing, texId = vikingBrigandineTex, texStrength = 0.98f, uvX = 1.0f, uvY = 1.2f, specular = 0.24f)
        // Back center-split brigandine panels
        drawPart(shaders, vpMatrix, vikingBrigandinePanel, colVikingBrigandine, tx = -0.098f, ty = 0.055f, ry = 186f, rx = gSkirtSwing * 0.8f, texId = vikingBrigandineTex, texStrength = 0.98f, uvX = 1.0f, uvY = 1.2f, specular = 0.24f)
        drawPart(shaders, vpMatrix, vikingBrigandinePanel, colVikingBrigandine, tx =  0.098f, ty = 0.055f, ry = 174f, rx = gSkirtSwing * 0.8f, texId = vikingBrigandineTex, texStrength = 0.98f, uvX = 1.0f, uvY = 1.2f, specular = 0.24f)
        // Left & right hip brigandine flaps
        drawPart(shaders, vpMatrix, vikingBrigandinePanel, colVikingBrigandine, tx =  0.036f, ty = 0.055f, ry =  90f, sx = 0.92f, sy = 0.94f, texId = vikingBrigandineTex, texStrength = 0.98f, uvX = 0.9f, uvY = 1.2f, specular = 0.24f)
        drawPart(shaders, vpMatrix, vikingBrigandinePanel, colVikingBrigandine, tx = -0.036f, ty = 0.055f, ry = -90f, sx = 0.92f, sy = 0.94f, texId = vikingBrigandineTex, texStrength = 0.98f, uvX = 0.9f, uvY = 1.2f, specular = 0.24f)
        shaders.setCullFace(true)

        // 2. Wide waist belt + rectangular steel buckle + rivets + crossed lower belt + metal hanger ring
        drawPart(shaders, vpMatrix, beltRing, colVikingLeather, ty = 0.098f, sx = 1.38f, sy = 1.34f, sz = 1.38f, texId = leatherTex, texStrength = 0.90f, uvX = 3f, uvY = 1f, specular = 0.26f)
        drawPart(shaders, vpMatrix, beltRing, colVikingLeather, ty = 0.015f, sx = 1.42f, sy = 0.86f, sz = 1.40f, rz = -8f, texId = leatherTex, texStrength = 0.84f, specular = 0.24f)
        // Steel rectangular belt buckle & square rivets
        drawPart(shaders, vpMatrix, boxMesh, colVikingIron, 0f, 0.098f, 0.174f, 0.066f, 0.054f, 0.022f, specular = 0.82f)
        drawPart(shaders, vpMatrix, boxMesh, colVikingDarkIron, 0f, 0.098f, 0.182f, 0.038f, 0.032f, 0.012f, specular = 0.50f)
        drawPart(shaders, vpMatrix, boxMesh, colVikingIron, -0.108f, 0.098f, 0.158f, 0.020f, 0.020f, 0.016f, specular = 0.78f)
        drawPart(shaders, vpMatrix, boxMesh, colVikingIron,  0.108f, 0.098f, 0.158f, 0.020f, 0.020f, 0.016f, specular = 0.78f)
        // Metal ring hanger on left-front hip belt (clean disc instead of faceted ball)
        drawPart(shaders, vpMatrix, vikingBroochDisc, colVikingIron, tx = 0.114f, ty = -0.015f, tz = 0.168f, sx = 0.62f, sy = 0.62f, sz = 0.60f, specular = 0.82f)
        drawPart(shaders, vpMatrix, vikingBroochDisc, colVikingDarkIron, tx = 0.114f, ty = -0.015f, tz = 0.174f, sx = 0.36f, sy = 0.36f, sz = 0.45f, specular = 0.42f)
        // Horizontal front brown-leather seax sheath across waist
        push()
        Matrix.translateM(modelMat, 0, -0.015f, 0.154f, 0.188f)
        Matrix.rotateM(modelMat, 0, 82f, 0f, 1f, 0f)
        Matrix.rotateM(modelMat, 0, -8f, 1f, 0f, 0f)
        drawPart(shaders, vpMatrix, daggerSheath, colVikingSeax, tz = -0.14f, sx = 0.88f, sy = 0.88f, sz = 0.98f, texId = leatherTex, texStrength = 0.90f, specular = 0.28f)
        drawPart(shaders, vpMatrix, sheathTip, colVikingIron, tz = -0.14f, sx = 0.88f, sy = 0.88f, sz = 0.98f, specular = 0.74f)
        drawPart(shaders, vpMatrix, daggerHilt, colVikingWood, tz = -0.16f, sx = 0.92f, sy = 0.92f, sz = 0.92f, texId = leatherTex, texStrength = 0.8f)
        pop()
        // Two small belt hip pouches
        drawPart(shaders, vpMatrix, pouchMesh, colVikingLeather, tx = -0.220f, ty = 0.005f, tz = -0.02f, rz = 8f, sx = 0.90f, sy = 0.92f, sz = 0.90f, texId = leatherTex, texStrength = 0.88f)
        drawPart(shaders, vpMatrix, pouchFlap, colVikingSeax, tx = -0.220f, ty = 0.005f, tz = -0.02f, rz = 8f, sx = 0.90f, sy = 0.92f, sz = 0.90f, texId = leatherTex, texStrength = 0.88f)
        drawPart(shaders, vpMatrix, pouchMesh, colVikingLeather, tx =  0.220f, ty = 0.005f, tz = -0.02f, ry = 180f, rz = -8f, sx = 0.90f, sy = 0.92f, sz = 0.90f, texId = leatherTex, texStrength = 0.88f)
        drawPart(shaders, vpMatrix, pouchFlap, colVikingSeax, tx =  0.220f, ty = 0.005f, tz = -0.02f, ry = 180f, rz = -8f, sx = 0.90f, sy = 0.92f, sz = 0.90f, texId = leatherTex, texStrength = 0.88f)
        // Angled long sword/seax scabbard on left hip (+X) angled backward
        push()
        Matrix.translateM(modelMat, 0, 0.232f, -0.045f, -0.04f)
        Matrix.rotateM(modelMat, 0, -14f, 0f, 0f, 1f)
        Matrix.rotateM(modelMat, 0, 180f, 0f, 1f, 0f)
        Matrix.rotateM(modelMat, 0, -56f, 1f, 0f, 0f)
        drawPart(shaders, vpMatrix, daggerSheath, colVikingLeather, tz = -0.18f, sx = 0.92f, sy = 0.92f, sz = 1.62f, texId = leatherTex, texStrength = 0.90f, specular = 0.26f)
        drawPart(shaders, vpMatrix, sheathTip, colVikingIron, tz = -0.44f, sx = 0.92f, sy = 0.92f, sz = 1.25f, specular = 0.78f)
        pop()

        // 3. Broad barrel-chested Viking torso with riveted square brown-leather brigandine vest + diagonal baldric strap
        drawPart(shaders, vpMatrix, vikingTorso, colVikingBrigandine, ty = 0.06f, texId = vikingBrigandineTex, texStrength = 0.98f, uvX = 2.6f, uvY = 2.4f, specular = 0.28f)
        // Diagonal brown leather baldric/shield strap crossing right shoulder (-X) to left hip (+X)
        drawPart(shaders, vpMatrix, boxMesh, colVikingLeather, 0f, 0.305f, 0.178f, 0.42f, 0.056f, 0.024f, rz = -38f, texId = leatherTex, texStrength = 0.90f, specular = 0.26f)
        drawPart(shaders, vpMatrix, boxMesh, colVikingLeather, 0f, 0.305f, -0.178f, 0.42f, 0.056f, 0.024f, rz = 38f, texId = leatherTex, texStrength = 0.90f, specular = 0.26f)
        // Symmetrical twin circular bevelled silver Norse chest brooches
        for (bx in floatArrayOf(-0.145f, 0.145f)) {
            drawPart(shaders, vpMatrix, vikingBroochDisc, colVikingIron, tx = bx, ty = 0.43f, tz = 0.178f, specular = 0.88f)
            drawPart(shaders, vpMatrix, vikingBroochDisc, colVikingDarkIron, tx = bx, ty = 0.43f, tz = 0.184f, sx = 0.50f, sy = 0.50f, sz = 0.70f, specular = 0.46f)
        }

        // 4. Clean shoulder mantle collar & solid 3D 3-tier rectangular riveted brown-leather pauldrons
        shaders.setCullFace(false)
        drawPart(shaders, vpMatrix, vikingFurMantle, colVikingFur, ty = 0.465f, sx = 1.04f, sz = 1.06f, texId = clothTex, texStrength = 0.80f, uvX = 2.6f, uvY = 1.0f, specular = 0.08f)
        drawPart(shaders, vpMatrix, vikingScaleShoulder, colVikingBrigandine, tx =  0.258f, ty = 0.455f, rz = -10f, texId = vikingBrigandineTex, texStrength = 0.98f, uvX = 1.2f, uvY = 1.0f, specular = 0.28f)
        drawPart(shaders, vpMatrix, vikingScaleShoulder, colVikingBrigandine, tx = -0.258f, ty = 0.455f, ry = 180f, rz = 10f, texId = vikingBrigandineTex, texStrength = 0.98f, uvX = 1.2f, uvY = 1.0f, specular = 0.28f)
        shaders.setCullFace(true)

        // 5. 12-sided warm weathered vertical oak round shield (hidden once broken; strapped on back when downed)
        val shieldOnArm = guard.fallState == GuardFallState.STANDING
        if (!shieldOnArm && !guard.shieldBroken) {
            val shieldTint = when {
                guard.shieldHp <= 1 -> colShieldCritical
                guard.shieldHp == 2 -> colShieldDamaged
                else -> colWhite
            }
            push()
            Matrix.translateM(modelMat, 0, 0f, 0.34f, -0.235f)
            Matrix.rotateM(modelMat, 0, 6f, 1f, 0f, 0f)
            shaders.setCullFace(false)
            drawPart(shaders, vpMatrix, vikingShield, shieldTint, texId = vikingShieldTex, texStrength = 1.0f, specular = 0.14f)
            shaders.setCullFace(true)
            drawPart(shaders, vpMatrix, vikingShieldRim, colVikingIron, specular = 0.76f)
            drawPart(shaders, vpMatrix, vikingShieldBoss, colVikingIron, specular = 0.86f)
            if (guard.shieldHp <= 2) {
                drawPart(shaders, vpMatrix, boxMesh, colShieldCrack, tx = -0.05f, ty = 0.03f, tz = -0.025f, sx = 0.22f, sy = 0.016f, sz = 0.022f, rz = 28f)
            }
            if (guard.shieldHp <= 1) {
                drawPart(shaders, vpMatrix, boxMesh, colShieldCrack, tx = 0.05f, ty = -0.04f, tz = -0.025f, sx = 0.25f, sy = 0.018f, sz = 0.022f, rz = -42f)
            }
            pop()
        }

        // 6. Neck + Stern Painted Norse Face + Golden-Ochre Hair + Snug Central-Braided Beard + Aventail + Gjermundbu Steel Helm
        drawPart(shaders, vpMatrix, cylMesh, colVikingSkin, ty = 0.56f, sx = 0.116f, sy = 0.12f, sz = 0.116f, specular = 0.08f)
        push()
        Matrix.translateM(modelMat, 0, 0f, 0.675f, 0f)
        if (gHeadYaw != 0f) Matrix.rotateM(modelMat, 0, gHeadYaw, 0f, 1f, 0f)
        if (gHeadPitch != 0f) Matrix.rotateM(modelMat, 0, gHeadPitch, 1f, 0f, 0f)
        drawPart(shaders, vpMatrix, headMesh, colWhite, sx = 1.04f, sy = 1.03f, sz = 1.04f, texId = vikingFaceTex, texStrength = 1.0f, emissive = alertGlow, specular = 0.12f)
        shaders.setCullFace(false)
        drawPart(shaders, vpMatrix, vikingHair, colVikingHair, texId = hairTex, texStrength = 0.90f, specular = 0.22f)
        drawPart(shaders, vpMatrix, vikingBeard, colVikingBeard, ty = 0.003f, texId = hairTex, texStrength = 0.92f, specular = 0.22f)
        // Metal braid band ring near tip of central Viking beard braid
        drawPart(shaders, vpMatrix, cylMesh, colVikingIron, tx = 0f, ty = -0.295f, tz = 0.124f, sx = 0.056f, sy = 0.024f, sz = 0.050f, specular = 0.82f)
        // Short chainmail aventail draping snugly around sides/back of neck beneath helmet
        drawPart(shaders, vpMatrix, vikingAventail, colVikingMail, ty = -0.023f, texId = chainmailTex, texStrength = 0.96f, uvX = 3.0f, uvY = 1.4f, specular = 0.48f)
        drawPart(shaders, vpMatrix, vikingHelm, colVikingIron, ty = 0.015f, specular = 0.84f)
        shaders.setCullFace(true)
        pop()

        // 7. Chainmail upper arms + chestnut leather bracers: upright spear (right/-1), round shield or hand-axe (left/+1)
        drawGuardArm(
            shaders, vpMatrix, side = 1f, swing = gLArmSwing, spread = gLArmSpread, elbowBend = gLElbow,
            weapon = when {
                shieldOnArm && !guard.shieldBroken -> GuardWeapon.SHIELD
                !shieldOnArm -> GuardWeapon.HAND_AXE
                else -> GuardWeapon.NONE
            },
            spearLayFlat = 0f,
            shieldRaise = if (guard.shieldBroken) 0f else gShieldRaise,
            shieldHp = guard.shieldHp
        )
        drawGuardArm(
            shaders, vpMatrix, side = -1f, swing = gRArmSwing, spread = gRArmSpread, elbowBend = gRElbow,
            weapon = GuardWeapon.SPEAR, spearLayFlat = gSpearLayFlat
        )

        // 8. Olive-brown trousers + criss-cross tan shin leg-wraps + warm brown ankle boots
        drawGuardLeg(shaders, vpMatrix, side = 1f, swing = gLLegSwing, kneeBend = gLKnee, spread = gLLegSpread)
        drawGuardLeg(shaders, vpMatrix, side = -1f, swing = gRLegSwing, kneeBend = gRKnee, spread = gRLegSpread)
    }

    private enum class GuardWeapon { NONE, SPEAR, HAND_AXE, SHIELD }

    private fun drawGuardArm(
        shaders: GlShaders,
        vpMatrix: FloatArray,
        side: Float,
        swing: Float,
        spread: Float,
        elbowBend: Float,
        weapon: GuardWeapon,
        spearLayFlat: Float = 0f,
        shieldRaise: Float = 0f,
        shieldHp: Int = GameEngine.GUARD_SHIELD_MAX_HITS
    ) {
        push()
        Matrix.translateM(modelMat, 0, side * 0.270f, 0.440f, 0f)
        Matrix.rotateM(modelMat, 0, spread, 0f, 0f, 1f)
        Matrix.rotateM(modelMat, 0, -swing, 1f, 0f, 0f)

        drawPart(shaders, vpMatrix, jointSphere, colVikingMail, sx = 0.138f, sy = 0.138f, sz = 0.138f, texId = chainmailTex, texStrength = 0.90f, specular = 0.42f)
        drawPart(shaders, vpMatrix, upperArmMesh, colVikingMail, sx = 1.20f, sz = 1.20f, texId = chainmailTex, texStrength = 0.96f, uvX = 2.0f, uvY = 1.8f, specular = 0.44f)

        Matrix.translateM(modelMat, 0, 0f, -0.285f, 0f)
        Matrix.rotateM(modelMat, 0, -elbowBend, 1f, 0f, 0f)

        drawPart(shaders, vpMatrix, forearmMesh, colVikingBracer, sx = 1.18f, sz = 1.18f, texId = leatherTex, texStrength = 0.90f, specular = 0.28f)
        drawPart(shaders, vpMatrix, forearmStraps, colVikingLeather, sx = 1.18f, sz = 1.18f, texId = leatherTex, texStrength = 0.85f, specular = 0.26f)
        drawPart(shaders, vpMatrix, handMesh, colVikingSkin, ty = -0.228f, sx = 1.12f, sy = 1.06f, sz = 1.12f, specular = 0.08f)

        when (weapon) {
            GuardWeapon.SPEAR -> {
                push()
                // Upright Viking spear when patrolling; pitches smoothly flat onto cobblestones when swept down
                Matrix.translateM(modelMat, 0, -0.02f, -0.24f, 0.02f)
                Matrix.rotateM(modelMat, 0, 90f - spearLayFlat * 78f, 1f, 0f, 0f)
                Matrix.rotateM(modelMat, 0, -side * (10f + spearLayFlat * 22f), 0f, 0f, 1f)
                drawPart(shaders, vpMatrix, cylMesh, colVikingWood, ty = -0.06f, sx = 0.042f, sy = 1.98f, sz = 0.042f, texId = leatherTex, texStrength = 0.65f, specular = 0.14f)
                drawPart(shaders, vpMatrix, cylMesh, colVikingDarkIron, ty = 0.86f, sx = 0.048f, sy = 0.14f, sz = 0.048f, specular = 0.68f)
                drawPart(shaders, vpMatrix, vikingSpearHead, colSteel, ty = 0.98f, specular = 0.92f)
                pop()
            }
            GuardWeapon.HAND_AXE -> {
                push()
                // Bearded Norse hand-axe angled downward and outward in left hand
                Matrix.translateM(modelMat, 0, 0.01f, -0.24f, 0.02f)
                Matrix.rotateM(modelMat, 0, 148f, 1f, 0f, 0f)
                Matrix.rotateM(modelMat, 0, -18f, 0f, 0f, 1f)
                drawPart(shaders, vpMatrix, cylMesh, colVikingWood, ty = 0.12f, sx = 0.036f, sy = 0.58f, sz = 0.036f, texId = leatherTex, texStrength = 0.72f, specular = 0.14f)
                drawPart(shaders, vpMatrix, vikingHandAxeHead, colVikingIron, ty = 0.36f, specular = 0.88f)
                pop()
            }
            GuardWeapon.SHIELD -> {
                push()
                // Round oak shield strapped to left forearm: hangs outward (+X) on patrol, swings center-forward (-Y'' -> +Z world) when blocking
                val sr = shieldRaise.coerceIn(0f, 1f)
                val tx = lerp(0.085f, -0.06f, sr)
                val ty = lerp(-0.12f, -0.19f, sr)
                val tz = lerp(0.01f, 0.04f, sr)
                Matrix.translateM(modelMat, 0, tx, ty, tz)
                Matrix.rotateM(modelMat, 0, lerp(-90f, 0f, sr), 0f, 1f, 0f)
                Matrix.rotateM(modelMat, 0, lerp(0f, -90f, sr), 1f, 0f, 0f)
                val sc = 0.88f
                Matrix.scaleM(modelMat, 0, sc, sc, sc)
                val shieldTint = when {
                    shieldHp <= 1 -> colShieldCritical
                    shieldHp == 2 -> colShieldDamaged
                    else -> colWhite
                }
                shaders.setCullFace(false)
                drawPart(shaders, vpMatrix, vikingShield, shieldTint, texId = vikingShieldTex, texStrength = 1.0f, specular = 0.14f)
                shaders.setCullFace(true)
                drawPart(shaders, vpMatrix, vikingShieldRim, colVikingIron, specular = 0.76f)
                drawPart(shaders, vpMatrix, vikingShieldBoss, colVikingIron, specular = 0.86f)
                if (shieldHp <= 2) {
                    drawPart(shaders, vpMatrix, boxMesh, colShieldCrack, tx = -0.05f, ty = 0.03f, tz = -0.025f, sx = 0.24f, sy = 0.016f, sz = 0.022f, rz = 28f)
                }
                if (shieldHp <= 1) {
                    drawPart(shaders, vpMatrix, boxMesh, colShieldCrack, tx = 0.05f, ty = -0.04f, tz = -0.025f, sx = 0.27f, sy = 0.019f, sz = 0.022f, rz = -42f)
                }
                pop()
            }
            GuardWeapon.NONE -> Unit
        }
        pop()
    }

    private fun drawGuardLeg(
        shaders: GlShaders,
        vpMatrix: FloatArray,
        side: Float,
        swing: Float,
        kneeBend: Float,
        spread: Float = 0f
    ) {
        push()
        Matrix.translateM(modelMat, 0, side * 0.098f, -0.01f, 0f)
        if (spread != 0f) Matrix.rotateM(modelMat, 0, spread, 0f, 0f, 1f)
        Matrix.rotateM(modelMat, 0, -swing, 1f, 0f, 0f)

        drawPart(shaders, vpMatrix, thighMesh, colVikingPants, sx = 1.22f, sz = 1.22f, texId = clothTex, texStrength = 0.84f, specular = 0.05f)
        Matrix.translateM(modelMat, 0, 0f, -0.39f, 0f)
        Matrix.rotateM(modelMat, 0, kneeBend, 1f, 0f, 0f)

        // Criss-cross tan shin leg-wraps matching the PS2 Viking Guard sheet
        drawPart(shaders, vpMatrix, shinMesh, colWrapTint, sx = 1.18f, sz = 1.18f, texId = bandageTex, texStrength = 0.96f, uvX = 2.0f, uvY = 2.2f, specular = 0.08f)
        drawPart(shaders, vpMatrix, shinStraps, colVikingLeather, sx = 1.18f, sz = 1.18f, texId = leatherTex, texStrength = 0.85f, specular = 0.24f)
        drawPart(shaders, vpMatrix, bootMesh, colVikingBoot, ty = -0.37f, sx = 1.16f, sz = 1.14f, texId = leatherTex, texStrength = 0.88f, specular = 0.24f)
        drawPart(shaders, vpMatrix, bootCuff, colVikingLeather, ty = -0.37f, sx = 1.18f, sz = 1.16f, texId = leatherTex, texStrength = 0.85f, specular = 0.22f)
        drawPart(shaders, vpMatrix, bootSole, colBootSole, ty = -0.37f, sx = 1.16f, sz = 1.14f, specular = 0.12f)
        pop()
    }

    /**
     * Renders a clean, single-opacity translucent silhouette preview of the hooded rogue at the
     * cover-to-cover destination using a 2-pass depth pre-pass (zero blotchy joint overlap).
     */
    fun drawCoverGhost(
        shaders: GlShaders,
        vpMatrix: FloatArray,
        target: CoverDashTarget,
        crouching: Boolean
    ) {
        val low = crouching ||
            target.block.material == BlockMaterial.LOW_COVER ||
            (target.block.bounds.maxY - target.landPos.y) < GameEngine.STAND_HEIGHT
        val yaw = yawFromDir(target.normal.x, target.normal.z)

        shaders.useUnlit()
        GLES20.glUniform1f(shaders.unlitUseTexLoc, 0f)
        shaders.setCullFace(false)

        val glb = glbPlayerModel
        if (glb != null) {
            val gSpread = if (low) 22f else 13f
            val gHipPitch = if (low) 66f else 10f
            val gKnee = if (low) 112f else 18f
            val gDrop = (GlbPlayerModel.THIGH_LEN * cosDeg(gHipPitch) + GlbPlayerModel.SHIN_LEN * cosDeg(gHipPitch - gKnee)) * cosDeg(gSpread - 1.6f)
            glb.updatePose(
                hipX = 0f,
                pelvisY = gDrop.coerceIn(0.32f, 0.76f),
                hipZ = if (low) 0.01f else 0f,
                hipYaw = 0f,
                hipRoll = 0f,
                torsoPitch = if (low) 22f else 3f,
                torsoYaw = 0f,
                torsoRoll = 0f,
                headPitch = if (low) -18f else -2f,
                headYaw = 0f,
                lLegSwing = gHipPitch,
                lKneeBend = gKnee,
                lLegSpread = gSpread,
                rLegSwing = gHipPitch,
                rKneeBend = gKnee,
                rLegSpread = -gSpread,
                lArmPitch = if (low) 36f else 28f,
                lArmSpread = if (low) 19f else 14f,
                lArmYaw = 0f,
                lElbowBend = 76f,
                rArmPitch = if (low) -6f else -10f,
                rArmSpread = if (low) -36f else -34f,
                rArmYaw = 0f,
                rElbowBend = 34f
            )
            Matrix.setIdentityM(modelMat, 0)
            Matrix.translateM(modelMat, 0, target.landPos.x, target.landPos.y, target.landPos.z)
            Matrix.rotateM(modelMat, 0, yaw, 0f, 1f, 0f)

            GLES20.glColorMask(false, false, false, false)
            GLES20.glDepthMask(true)
            GLES20.glDepthFunc(GLES20.GL_LEQUAL)
            GLES20.glDisable(GLES20.GL_BLEND)
            glb.drawUnlit(shaders, modelMat, vpMatrix, mvpMat)

            GLES20.glColorMask(true, true, true, true)
            GLES20.glDepthMask(false)
            GLES20.glDepthFunc(GLES20.GL_EQUAL)
            GLES20.glEnable(GLES20.GL_BLEND)
            GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)
            GLES20.glUniform4f(shaders.unlitColorLoc, 1.0f, 0.86f, 0.22f, 0.22f)
            glb.drawUnlit(shaders, modelMat, vpMatrix, mvpMat)

            GLES20.glDepthFunc(GLES20.GL_LEQUAL)
            GLES20.glDepthMask(true)
            GLES20.glDisable(GLES20.GL_BLEND)
            shaders.setCullFace(true)
            return
        }

        // Pass 1: Depth pre-pass so overlapping limbs/torso/hood never double-blend
        GLES20.glColorMask(false, false, false, false)
        GLES20.glDepthMask(true)
        GLES20.glDepthFunc(GLES20.GL_LEQUAL)
        GLES20.glDisable(GLES20.GL_BLEND)
        emitGhostBody(shaders, vpMatrix, target.landPos, yaw, low)

        // Pass 2: Draw front-most surface pixels once with crisp translucent yellow silhouette tint
        GLES20.glColorMask(true, true, true, true)
        GLES20.glDepthMask(false)
        GLES20.glDepthFunc(GLES20.GL_EQUAL)
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)
        GLES20.glUniform4f(shaders.unlitColorLoc, 1.0f, 0.86f, 0.22f, 0.22f)
        emitGhostBody(shaders, vpMatrix, target.landPos, yaw, low)

        // Restore default render state for subsequent draws
        GLES20.glDepthFunc(GLES20.GL_LEQUAL)
        GLES20.glDepthMask(true)
        GLES20.glDisable(GLES20.GL_BLEND)
        shaders.setCullFace(true)
    }

    private fun drawGhostPart(
        shaders: GlShaders,
        vpMatrix: FloatArray,
        mesh: GlMesh,
        tx: Float = 0f,
        ty: Float = 0f,
        tz: Float = 0f,
        rx: Float = 0f,
        ry: Float = 0f,
        rz: Float = 0f,
        sx: Float = 1f,
        sy: Float = 1f,
        sz: Float = 1f
    ) {
        push()
        if (tx != 0f || ty != 0f || tz != 0f) Matrix.translateM(modelMat, 0, tx, ty, tz)
        if (ry != 0f) Matrix.rotateM(modelMat, 0, ry, 0f, 1f, 0f)
        if (rx != 0f) Matrix.rotateM(modelMat, 0, rx, 1f, 0f, 0f)
        if (rz != 0f) Matrix.rotateM(modelMat, 0, rz, 0f, 0f, 1f)
        if (sx != 1f || sy != 1f || sz != 1f) Matrix.scaleM(modelMat, 0, sx, sy, sz)
        Matrix.multiplyMM(mvpMat, 0, vpMatrix, 0, modelMat, 0)
        GLES20.glUniformMatrix4fv(shaders.unlitMvpLoc, 1, false, mvpMat, 0)
        mesh.drawUnlit(shaders)
        pop()
    }

    private fun emitGhostBody(
        shaders: GlShaders,
        vpMatrix: FloatArray,
        pos: Vec3,
        yawDeg: Float,
        low: Boolean
    ) {
        val gSpread = if (low) 22f else 13f
        val gHipPitch = if (low) 66f else 10f
        val gKnee = if (low) 112f else 18f
        val gFootPitch = gHipPitch - gKnee
        val gFootRoll = -gSpread
        val gDrop = (0.39f * cosDeg(gHipPitch) + 0.365f * cosDeg(gHipPitch - gKnee)) * cosDeg(gSpread)
        val gHipY = 0.02f + gDrop + 0.070f
        val gHipZ = if (low) 0.01f else 0f
        val gTorsoPitch = if (low) 22f else 3f
        val gHeadPitch = if (low) -18f else -2f
        val gSkirtFlare = if (low) 1.22f else 1.04f
        val gSkirtPitch = if (low) -1f else -3f

        sp = 0
        Matrix.setIdentityM(modelMat, 0)
        Matrix.translateM(modelMat, 0, pos.x, pos.y, pos.z)
        Matrix.rotateM(modelMat, 0, yawDeg, 0f, 1f, 0f)
        Matrix.scaleM(modelMat, 0, PLAYER_SCALE, PLAYER_SCALE, PLAYER_SCALE)
        Matrix.translateM(modelMat, 0, 0f, gHipY, gHipZ)

        drawGhostPart(shaders, vpMatrix, underTunicSkirt, ty = 0.04f, sx = gSkirtFlare, sz = gSkirtFlare, rx = gSkirtPitch * 0.85f)
        drawGhostPart(shaders, vpMatrix, tunicSkirt, ty = 0.05f, sx = gSkirtFlare, sz = gSkirtFlare, rx = gSkirtPitch)
        drawGhostPart(shaders, vpMatrix, beltRing, ty = 0.088f, sx = 1.18f, sz = 1.28f)
        drawGhostPart(shaders, vpMatrix, pouchMesh, tx = 0.172f, ty = -0.012f, tz = 0.038f, sx = 1.06f, sy = 1.04f, sz = 1.06f, rz = -9f)

        push()
        Matrix.translateM(modelMat, 0, 0f, 0.088f, 0f)
        Matrix.rotateM(modelMat, 0, gTorsoPitch, 1f, 0f, 0f)
        drawGhostPart(shaders, vpMatrix, torsoMesh)
        drawGhostPart(shaders, vpMatrix, shoulderCowl, ty = 0.422f)

        // Hooded head silhouette
        push()
        Matrix.translateM(modelMat, 0, 0f, 0.538f, 0.016f)
        Matrix.rotateM(modelMat, 0, gHeadPitch, 1f, 0f, 0f)
        val hs = 1.07f
        Matrix.scaleM(modelMat, 0, hs, hs * 0.99f, hs)
        drawGhostPart(shaders, vpMatrix, headMesh, ty = 0.072f)
        drawGhostPart(shaders, vpMatrix, hoodShell, ty = 0.010f, tz = -0.006f)
        drawGhostPart(shaders, vpMatrix, hoodRim, ty = 0.010f, tz = -0.006f)
        pop()

        emitGhostArm(shaders, vpMatrix, side = 1f, shoulderPitch = if (low) 36f else 28f, shoulderSpread = if (low) 19f else 14f, elbowBend = 76f)
        emitGhostArm(shaders, vpMatrix, side = -1f, shoulderPitch = if (low) -6f else -10f, shoulderSpread = if (low) -36f else -34f, elbowBend = 34f)
        pop()

        emitGhostLeg(shaders, vpMatrix, side = 1f, hipPitch = gHipPitch, hipSpread = gSpread, kneeBend = gKnee, footPitch = gFootPitch, footRoll = gFootRoll)
        emitGhostLeg(shaders, vpMatrix, side = -1f, hipPitch = gHipPitch, hipSpread = -gSpread, kneeBend = gKnee, footPitch = gFootPitch, footRoll = -gFootRoll)
    }

    private fun emitGhostArm(
        shaders: GlShaders,
        vpMatrix: FloatArray,
        side: Float,
        shoulderPitch: Float,
        shoulderSpread: Float,
        elbowBend: Float
    ) {
        push()
        Matrix.translateM(modelMat, 0, side * 0.204f, 0.388f, 0f)
        Matrix.rotateM(modelMat, 0, shoulderSpread, 0f, 0f, 1f)
        Matrix.rotateM(modelMat, 0, -shoulderPitch, 1f, 0f, 0f)
        drawGhostPart(shaders, vpMatrix, shortSleeve)
        drawGhostPart(shaders, vpMatrix, upperArmMesh, sx = 1.24f, sz = 1.24f)
        Matrix.translateM(modelMat, 0, 0f, -0.285f, 0f)
        Matrix.rotateM(modelMat, 0, -elbowBend, 1f, 0f, 0f)
        drawGhostPart(shaders, vpMatrix, forearmMesh, sx = 1.24f, sz = 1.24f)
        drawGhostPart(shaders, vpMatrix, handMesh, ty = -0.228f, sx = 1.14f, sy = 1.06f, sz = 1.14f)
        pop()
    }

    private fun emitGhostLeg(
        shaders: GlShaders,
        vpMatrix: FloatArray,
        side: Float,
        hipPitch: Float,
        hipSpread: Float,
        kneeBend: Float,
        footPitch: Float,
        footRoll: Float
    ) {
        push()
        Matrix.translateM(modelMat, 0, side * 0.094f, -0.02f, 0f)
        Matrix.rotateM(modelMat, 0, hipSpread, 0f, 0f, 1f)
        Matrix.rotateM(modelMat, 0, -hipPitch, 1f, 0f, 0f)
        drawGhostPart(shaders, vpMatrix, thighMesh, sx = 1.24f, sz = 1.24f)
        Matrix.translateM(modelMat, 0, 0f, -0.39f, 0f)
        Matrix.rotateM(modelMat, 0, kneeBend, 1f, 0f, 0f)
        drawGhostPart(shaders, vpMatrix, shinMesh, sx = 1.20f, sz = 1.20f)
        drawGhostPart(shaders, vpMatrix, bootCuff, ty = -0.020f, sx = 1.22f, sy = 1.08f, sz = 1.22f)
        push()
        Matrix.translateM(modelMat, 0, 0f, -0.365f, 0f)
        Matrix.rotateM(modelMat, 0, footPitch, 1f, 0f, 0f)
        Matrix.rotateM(modelMat, 0, footRoll, 0f, 0f, 1f)
        drawGhostPart(shaders, vpMatrix, bootMesh, sx = 1.18f, sy = 1.04f, sz = 1.16f)
        drawGhostPart(shaders, vpMatrix, bootSole, sx = 1.18f, sy = 1.04f, sz = 1.16f)
        pop()
        pop()
    }
}
