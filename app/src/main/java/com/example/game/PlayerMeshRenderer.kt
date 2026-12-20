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
    private val vikingFaceTex: Int
) {
    private val hoodShell = HighPolyCharacterMeshes.createHoodShell()
    private val hoodRim = HighPolyCharacterMeshes.createHoodRim()
    private val hoodLining = HighPolyCharacterMeshes.createHoodLining()
    private val shoulderCowl = HighPolyCharacterMeshes.createShoulderCowl()
    private val headMesh = HighPolyCharacterMeshes.createSculptedHead()
    private val hairCap = HighPolyCharacterMeshes.createHairCap()
    private val hairLocks = HighPolyCharacterMeshes.createHairLocks()
    private val torsoMesh = HighPolyCharacterMeshes.createTorso()
    private val tunicSkirt = HighPolyCharacterMeshes.createTunicSkirt()
    private val underTunicSkirt = HighPolyCharacterMeshes.createUnderTunicSkirt()
    private val beltRing = HighPolyCharacterMeshes.createBeltRing(rx = 0.144f, rz = 0.104f, tubeH = 0.026f, tubeW = 0.012f)
    private val crossStrap = HighPolyCharacterMeshes.createBeltRing(rx = 0.150f, rz = 0.109f, tubeH = 0.017f, tubeW = 0.009f)
    private val pouchMesh = HighPolyCharacterMeshes.createPouch()
    private val pouchFlap = HighPolyCharacterMeshes.createPouchFlap()
    private val shortSleeve = HighPolyCharacterMeshes.createShortSleeve()
    private val upperArmMesh = HighPolyCharacterMeshes.createUpperArm()
    private val forearmMesh = HighPolyCharacterMeshes.createForearmBracer()
    private val forearmStraps = HighPolyCharacterMeshes.createForearmStraps()
    private val handMesh = HighPolyCharacterMeshes.createHandMesh()
    private val thighMesh = HighPolyCharacterMeshes.createThigh()
    private val shinMesh = HighPolyCharacterMeshes.createShin()
    private val shinStraps = HighPolyCharacterMeshes.createShinStraps()
    private val bootMesh = HighPolyCharacterMeshes.createBoot()
    private val bootCuff = HighPolyCharacterMeshes.createBootCuff()
    private val bootSole = HighPolyCharacterMeshes.createBootSole()
    private val detailedBlade = HighPolyCharacterMeshes.createDetailedDaggerBlade()
    private val daggerHilt = HighPolyCharacterMeshes.createDaggerHilt()
    private val daggerGuard = HighPolyCharacterMeshes.createCrossguard()
    private val daggerSheath = HighPolyCharacterMeshes.createDaggerSheath()
    private val sheathTip = HighPolyCharacterMeshes.createSheathTip()

    // Dedicated high-poly PS2 Viking Guard meshes matched to turnaround sheet
    private val vikingHelm = HighPolyCharacterMeshes.createVikingHelm()
    private val vikingAventail = HighPolyCharacterMeshes.createVikingAventail()
    private val vikingBeard = HighPolyCharacterMeshes.createVikingBeard()
    private val vikingHair = HighPolyCharacterMeshes.createVikingHair()
    private val vikingShield = HighPolyCharacterMeshes.createVikingRoundShield(radius = 0.44f)
    private val vikingShieldRim = HighPolyCharacterMeshes.createVikingShieldRim(radius = 0.44f)
    private val vikingShieldBoss = HighPolyCharacterMeshes.createVikingShieldBoss()
    private val vikingFurMantle = HighPolyCharacterMeshes.createVikingFurMantle()
    private val vikingScaleShoulder = HighPolyCharacterMeshes.createVikingScaleShoulder()
    private val vikingLoinApron = HighPolyCharacterMeshes.createVikingLoinApron()
    private val vikingBrigandinePanel = HighPolyCharacterMeshes.createVikingBrigandinePanel()
    private val vikingTorso = HighPolyCharacterMeshes.createVikingTorso()
    private val vikingBroochDisc = HighPolyCharacterMeshes.createDiscMesh(radius = 0.050f, thickness = 0.020f, segs = 16)
    private val vikingSpearHead = HighPolyCharacterMeshes.createVikingSpearHead()
    private val vikingHandAxeHead = HighPolyCharacterMeshes.createVikingHandAxeHead()

    private val jointSphere = MeshFactory.createSphere(stacks = 6, slices = 8, insideOut = false)
    private val detailSphere = MeshFactory.createSphere(stacks = 4, slices = 6, insideOut = false)

    val playerTriangleCount: Int = run {
        val core = (hoodShell.vertexCount + hoodRim.vertexCount + hoodLining.vertexCount +
            shoulderCowl.vertexCount + headMesh.vertexCount + hairCap.vertexCount +
            hairLocks.vertexCount + torsoMesh.vertexCount + tunicSkirt.vertexCount +
            underTunicSkirt.vertexCount + beltRing.vertexCount + crossStrap.vertexCount +
            pouchMesh.vertexCount + pouchFlap.vertexCount + boxMesh.vertexCount * 16 +
            detailSphere.vertexCount + cylMesh.vertexCount) / 3
        val weapons = ((daggerSheath.vertexCount + sheathTip.vertexCount + daggerHilt.vertexCount +
            daggerGuard.vertexCount + detailSphere.vertexCount + boxMesh.vertexCount) * 2) / 3
        val oneArm = (shortSleeve.vertexCount + upperArmMesh.vertexCount + forearmMesh.vertexCount +
            forearmStraps.vertexCount + handMesh.vertexCount) / 3
        val oneLeg = (thighMesh.vertexCount + shinMesh.vertexCount + shinStraps.vertexCount +
            bootMesh.vertexCount + bootCuff.vertexCount + bootSole.vertexCount) / 3
        core + weapons + oneArm * 2 + oneLeg * 2
    }

    val dummyTriangleCount: Int = run {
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

    // Matte olive-charcoal, sandy under-tunic, espresso leather & golden-blonde palette matching PS2 player sheet
    private val colWhite = floatArrayOf(1f, 1f, 1f, 1f)
    private val colHoodDark = floatArrayOf(0.36f, 0.38f, 0.35f, 1f)
    private val colHoodRim = floatArrayOf(0.33f, 0.35f, 0.32f, 1f)
    private val colHoodInner = floatArrayOf(0.11f, 0.11f, 0.12f, 1f)
    private val colTunic = floatArrayOf(0.38f, 0.40f, 0.36f, 1f)
    private val colUnderTunic = floatArrayOf(0.64f, 0.56f, 0.44f, 1f)
    private val colBelt = floatArrayOf(0.38f, 0.24f, 0.14f, 1f)
    private val colPouch = floatArrayOf(0.50f, 0.32f, 0.18f, 1f)
    private val colPouchFlap = floatArrayOf(0.40f, 0.25f, 0.14f, 1f)
    private val colSheath = floatArrayOf(0.44f, 0.28f, 0.17f, 1f)
    private val colLace = floatArrayOf(0.76f, 0.60f, 0.41f, 1f)
    private val colBrass = floatArrayOf(0.84f, 0.68f, 0.40f, 1f)
    private val colSilver = floatArrayOf(0.80f, 0.83f, 0.88f, 1f)
    private val colSkin = floatArrayOf(0.95f, 0.80f, 0.66f, 1f)
    private val colHairTint = floatArrayOf(1.0f, 0.92f, 0.74f, 1f)
    private val colWrapTint = floatArrayOf(0.72f, 0.62f, 0.50f, 1f)
    private val colTrousers = floatArrayOf(0.38f, 0.31f, 0.25f, 1f)
    private val colBoot = floatArrayOf(0.42f, 0.29f, 0.19f, 1f)
    private val colBootSole = floatArrayOf(0.20f, 0.15f, 0.12f, 1f)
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
    private val colBombBody = floatArrayOf(0.18f, 0.19f, 0.22f, 1f)
    private val colBombSpark = floatArrayOf(1.0f, 0.76f, 0.28f, 1f)
    private val colFuseCord = floatArrayOf(0.74f, 0.60f, 0.36f, 1f)
    private val colDustTie = floatArrayOf(0.36f, 0.24f, 0.14f, 1f)
    private val noEmissive = floatArrayOf(0f, 0f, 0f)
    private val daggerEmissive = floatArrayOf(0.10f, 0.11f, 0.15f)
    private val bombSparkEmissive = floatArrayOf(1.0f, 0.56f, 0.12f)
    private val guardStunEmissive = floatArrayOf(0.88f, 0.76f, 0.44f)
    private val guardRedEmissive = floatArrayOf(0.95f, 0.16f, 0.12f)
    private val guardAmberEmissive = floatArrayOf(0.92f, 0.60f, 0.12f)

    companion object {
        const val PLAYER_SCALE = 0.90f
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

    private val modelMat = FloatArray(16)
    private val mvpMat = FloatArray(16)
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
        GLES20.glUniform4fv(shaders.litColorLoc, 1, color, 0)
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
        val weaponsDrawn = engine.settings.weaponsDrawn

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
                // Natural subtle ambient look-around left and right during base standing
                val lookAround = sin(t * 0.55f) * 24.0f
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

            PlayerActionState.CROUCH_IDLE -> {
                val breath = sin(t * 2.35f)
                tHipY = 0.515f + breath * 0.016f
                tHipYaw = 18f
                tHipRoll = -3f
                tHipZ = -0.05f
                tTorsoPitch = 46f + breath * 1.8f
                tTorsoYaw = -16f
                tTorsoRoll = 2f
                tHeadPitch = -34f - breath * 1.5f
                tHeadYaw = sin(t * 0.8f) * 10f
                tLLegSwing = 66f
                tLKneeBend = 98f
                tLFootPitch = -28f
                tLLegSpread = 5.0f
                tRLegSwing = -14f
                tRKneeBend = 86f
                tRFootPitch = 32f
                tRLegSpread = -4.5f
                tLArmPitch = 44f + breath * 2.2f
                tLArmSpread = 22f
                tLElbowBend = 56f
                tRArmPitch = -22f - breath * 2.0f
                tRArmSpread = -26f
                tRElbowBend = 68f
                tSkirtFlare = 1.16f
                tSkirtPitch = 14f
                tCowlBob = -0.010f + breath * 0.004f
                tSheathRock = breath * 1.5f
                blendSpeed = 12f
            }

            PlayerActionState.CROUCH_WALK -> {
                val s = sin(wc)
                val c = cos(wc)
                val lFwd = maxOf(0f, s)
                val rFwd = maxOf(0f, -s)
                tHipYaw = -s * 11f
                tHipRoll = s * 3.8f
                tHipZ = -0.04f
                tTorsoPitch = 50f + abs(c) * 1.5f
                tTorsoYaw = s * 12f
                tTorsoRoll = -s * 3.5f
                tHeadPitch = -40f
                tHeadYaw = -s * 6f

                tLLegSwing = 34f + s * 34f
                tRLegSwing = 34f - s * 34f
                // Tuck trailing/swing knee cleanly during forward pass (c>0 for L, c<0 for R)
                tLKneeBend = 66f + maxOf(0f, c) * 34f + rFwd * 12f
                tRKneeBend = 66f + maxOf(0f, -c) * 34f + lFwd * 12f
                tLLegSpread = 3.8f
                tRLegSpread = -3.8f
                val lWorldTilt = lFwd * -10f + rFwd * 18f
                val rWorldTilt = rFwd * -10f + lFwd * 18f
                tLFootPitch = (tLLegSwing - tLKneeBend) + lWorldTilt
                tRFootPitch = (tRLegSwing - tRKneeBend) + rWorldTilt

                val lDrop = (0.39f * cosDeg(tLLegSwing) + 0.365f * cosDeg(tLLegSwing - tLKneeBend)) * cosDeg(tLLegSpread)
                val rDrop = (0.39f * cosDeg(tRLegSwing) + 0.365f * cosDeg(tRLegSwing - tRKneeBend)) * cosDeg(tRLegSpread)
                tHipY = (0.090f + maxOf(lDrop, rDrop)).coerceIn(0.495f, 0.565f)

                // Compact stealth-prowl arm carriage (forward arm tucked across chest, back arm swept low behind hip)
                val lArmFwd = 0.5f - 0.5f * s
                val rArmFwd = 0.5f + 0.5f * s
                tLArmPitch = lerp(-14f, 48f, lArmFwd)
                tRArmPitch = lerp(-14f, 48f, rArmFwd)
                tLElbowBend = lerp(34f, 78f, lArmFwd)
                tRElbowBend = lerp(34f, 78f, rArmFwd)
                tLArmSpread = lerp(24f, 15f, lArmFwd)
                tRArmSpread = -lerp(24f, 15f, rArmFwd)
                tLArmYaw = lerp(-8f, 16f, lArmFwd)
                tRArmYaw = lerp(-8f, 16f, rArmFwd)

                tSkirtFlare = 1.18f + abs(s) * 0.08f
                tSkirtPitch = 18f
                tCowlBob = c * 0.006f
                tSheathRock = s * 4.2f
                blendSpeed = 15f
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
                    // Athletic upward jump reaching BOTH hands up toward the cliff/wall ledge to cling
                    val k = engine.climbLeapProgress.coerceIn(0f, 1f)
                    val s = k * k * (3f - 2f * k)
                    tHipY = lerp(0.84f, 0.88f, s)
                    tTorsoPitch = lerp(18f, 10f, s)
                    tHeadPitch = lerp(-18f, -26f, s)
                    tLLegSwing = lerp(42f, 54f, s)
                    tLKneeBend = lerp(66f, 74f, s)
                    tRLegSwing = lerp(14f, 30f, s)
                    tRKneeBend = lerp(44f, 40f, s)
                    tLFootPitch = lerp(-12f, 14f, s)
                    tRFootPitch = lerp(8f, 18f, s)
                    tLArmPitch = lerp(52f, 140f, s)
                    tRArmPitch = lerp(52f, 140f, s)
                    tLArmSpread = lerp(22f, 16f, s)
                    tRArmSpread = -lerp(22f, 16f, s)
                    tLElbowBend = lerp(42f, 18f, s)
                    tRElbowBend = lerp(42f, 18f, s)
                    tLHandFlat = s * 0.90f
                    tRHandFlat = s * 0.90f
                    tSkirtFlare = 1.18f
                    tSkirtPitch = lerp(14f, -2f, s)
                    blendSpeed = 20f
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

            PlayerActionState.MANTLE -> {
                // Smooth pull-up -> ledge press (palms flush on stone top, knees tucked clear) -> stealth stand
                val p = engine.mantleProgress.coerceIn(0f, 1f)
                if (p < 0.36f) {
                    // Phase 1: Pull-up off the wall edge (chest rising over ledge)
                    val k = p / 0.36f
                    val s = k * k * (3f - 2f * k)
                    tHipY = lerp(0.84f, 0.54f, s)
                    tHipZ = lerp(-0.05f, -0.03f, s)
                    tTorsoPitch = lerp(12f, 52f, s)
                    tHeadPitch = lerp(-24f, -42f, s)
                    tLArmPitch = lerp(138f, 76f, s)
                    tRArmPitch = lerp(138f, 76f, s)
                    tLElbowBend = lerp(24f, 44f, s)
                    tRElbowBend = lerp(24f, 44f, s)
                    tLArmSpread = 18f
                    tRArmSpread = -18f
                    tLHandFlat = 1f
                    tRHandFlat = 1f
                    tLLegSwing = lerp(42f, 46f, s)
                    tLKneeBend = lerp(60f, 88f, s)
                    tRLegSwing = lerp(26f, 24f, s)
                    tRKneeBend = lerp(40f, 68f, s)
                    tLLegSpread = 16f
                    tRLegSpread = -16f
                    tLFootPitch = 14f
                    tRFootPitch = 22f
                    tSkirtFlare = 1.16f
                    tSkirtPitch = 10f
                } else if (p < 0.74f) {
                    // Phase 2: Palms braced directly onto top ledge surface, knees tucked cleanly above stone
                    val k = (p - 0.36f) / 0.38f
                    val s = k * k * (3f - 2f * k)
                    tHipY = lerp(0.54f, 0.415f, s)
                    tHipZ = lerp(-0.03f, -0.02f, s)
                    tTorsoPitch = lerp(52f, 80f, s)
                    tHeadPitch = lerp(-42f, -66f, s)
                    // Straight-down braced arms pressing firmly into the top stone lip (y ≈ 0.034)
                    tLArmPitch = lerp(76f, 86f, s)
                    tRArmPitch = lerp(76f, 86f, s)
                    tLElbowBend = lerp(44f, 12f, s)
                    tRElbowBend = lerp(44f, 12f, s)
                    tLArmSpread = 14f
                    tRArmSpread = -14f
                    tLHandFlat = 1f
                    tRHandFlat = 1f
                    // Kneeling tuck: both knees & shins stay strictly above ledge Y = 0
                    tLLegSwing = lerp(46f, 56f, s)
                    tLKneeBend = lerp(88f, 124f, s)
                    tRLegSwing = lerp(24f, 36f, s)
                    tRKneeBend = lerp(68f, 114f, s)
                    tLLegSpread = 12f
                    tRLegSpread = -12f
                    tLFootPitch = 10f
                    tRFootPitch = 14f
                    tSkirtFlare = 1.24f
                    tSkirtPitch = 20f
                } else {
                    // Phase 3: Smoothly push off ledge top from hands-and-knees into alert stealth stance
                    val k = (p - 0.74f) / 0.26f
                    val s = k * k * (3f - 2f * k)
                    tHipY = lerp(0.415f, 0.844f, s)
                    tHipZ = lerp(-0.02f, 0f, s)
                    tTorsoPitch = lerp(80f, 12f, s)
                    tHeadPitch = lerp(-66f, -8f, s)
                    tLArmPitch = lerp(86f, 12f, s)
                    tRArmPitch = lerp(86f, 36f, s)
                    tLElbowBend = lerp(12f, 28f, s)
                    tRElbowBend = lerp(12f, 66f, s)
                    tLArmSpread = lerp(14f, 24f, s)
                    tRArmSpread = lerp(-14f, -18f, s)
                    tLHandFlat = lerp(1f, 0f, s)
                    tRHandFlat = lerp(1f, 0f, s)
                    tLLegSwing = lerp(56f, 16f, s)
                    tLKneeBend = lerp(124f, 26f, s)
                    tRLegSwing = lerp(36f, -10f, s)
                    tRKneeBend = lerp(114f, 22f, s)
                    tLLegSpread = 10f
                    tRLegSpread = -10f
                    tLFootPitch = lerp(10f, -8f, s)
                    tRFootPitch = lerp(14f, 6f, s)
                    tSkirtFlare = lerp(1.24f, 1.05f, s)
                    tSkirtPitch = lerp(20f, 5f, s)
                }
                tCowlBob = 0.006f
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
            state != PlayerActionState.COVER_DASH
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

        // Dynamic wall-proximity tuck: prevents crouched/sprinting head, hood & arms from clipping walls
        val frontTuck = (1f - engine.wallFrontClearance).coerceIn(0f, 1f)
        if (frontTuck > 0.02f &&
            state != PlayerActionState.WALL_LEAN &&
            state != PlayerActionState.WALL_LEAN_CROUCH &&
            state != PlayerActionState.COVER_DASH &&
            state != PlayerActionState.CLIMB &&
            state != PlayerActionState.MANTLE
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

        sp = 0
        Matrix.setIdentityM(modelMat, 0)
        Matrix.translateM(modelMat, 0, engine.playerPos.x, engine.playerPos.y, engine.playerPos.z)
        Matrix.rotateM(modelMat, 0, engine.playerYaw, 0f, 1f, 0f)
        Matrix.scaleM(modelMat, 0, PLAYER_SCALE, PLAYER_SCALE, PLAYER_SCALE)
        Matrix.translateM(modelMat, 0, hipX, hipY, hipZ)
        Matrix.rotateM(modelMat, 0, hipYaw, 0f, 1f, 0f)
        Matrix.rotateM(modelMat, 0, hipRoll, 0f, 0f, 1f)

        // Asymmetric layered ragged skirts (matte charcoal over warm dark taupe-olive)
        shaders.setCullFace(false)
        drawPart(shaders, vpMatrix, underTunicSkirt, colUnderTunic, ty = 0.04f, sx = skirtFlare, sz = skirtFlare, rx = skirtPitch * 0.85f, texId = clothTex, texStrength = 0.72f, uvX = 2.0f, uvY = 1.0f)
        drawPart(shaders, vpMatrix, tunicSkirt, colTunic, ty = 0.05f, sx = skirtFlare, sz = skirtFlare, rx = skirtPitch, texId = clothTex, texStrength = 0.84f, uvX = 2.2f, uvY = 1.0f)
        shaders.setCullFace(true)

        // Snug dark espresso waist belt + angled hip strap + brass buckle + silver keeper loop + compact front straps
        drawPart(shaders, vpMatrix, beltRing, colBelt, ty = 0.088f, sx = 0.96f, sz = 1.00f, texId = leatherTex, texStrength = 0.80f, uvX = 3f, uvY = 1f, specular = 0.26f)
        drawPart(shaders, vpMatrix, crossStrap, colBelt, ty = 0.040f, sx = 0.96f, sz = 1.00f, rz = -10f, texId = leatherTex, texStrength = 0.80f, uvX = 3f, uvY = 1f, specular = 0.26f)
        drawPart(shaders, vpMatrix, boxMesh, colBrass, 0.01f, 0.088f, 0.110f, 0.058f, 0.049f, 0.020f, specular = 0.72f)
        drawPart(shaders, vpMatrix, boxMesh, colBelt, 0.01f, 0.088f, 0.115f, 0.035f, 0.029f, 0.015f, specular = 0.24f)
        drawPart(shaders, vpMatrix, boxMesh, colSilver, -0.038f, 0.088f, 0.110f, 0.016f, 0.056f, 0.021f, specular = 0.80f)
        drawPart(shaders, vpMatrix, boxMesh, colBelt, 0.036f, -0.058f, 0.112f, 0.029f, 0.19f, 0.014f, rz = 6f, texId = leatherTex, texStrength = 0.78f, specular = 0.24f)
        drawPart(shaders, vpMatrix, boxMesh, colSilver, 0.045f, -0.150f, 0.112f, 0.031f, 0.033f, 0.015f, rz = 6f, specular = 0.78f)
        drawPart(shaders, vpMatrix, boxMesh, colBelt, -0.036f, -0.075f, 0.109f, 0.025f, 0.21f, 0.013f, rz = -13f, texId = leatherTex, texStrength = 0.78f, specular = 0.24f)
        drawPart(shaders, vpMatrix, boxMesh, colSilver, -0.060f, -0.175f, 0.109f, 0.027f, 0.031f, 0.014f, rz = -13f, specular = 0.78f)

        // Detailed right-hip leather satchel pouch (-X) with overhanging lid flap, dark closure strap & brass clasp
        drawPart(shaders, vpMatrix, pouchMesh, colPouch, -0.144f, -0.008f, 0.027f, rz = 9f, texId = leatherTex, texStrength = 0.86f, specular = 0.24f)
        shaders.setCullFace(false)
        drawPart(shaders, vpMatrix, pouchFlap, colPouchFlap, -0.144f, -0.008f, 0.027f, rz = 9f, texId = leatherTex, texStrength = 0.88f, specular = 0.28f)
        shaders.setCullFace(true)
        drawPart(shaders, vpMatrix, boxMesh, colBelt, -0.196f, 0.016f, 0.027f, 0.012f, 0.066f, 0.026f, rz = 9f, texId = leatherTex, texStrength = 0.80f, specular = 0.28f)
        drawPart(shaders, vpMatrix, detailSphere, colBrass, -0.200f, -0.014f, 0.027f, 0.021f, 0.021f, 0.021f, specular = 0.75f)

        // Stowed single right-hip dagger sheath (matches PS2 run sheet); hidden when dual daggers are drawn
        if (!weaponsDrawn) {
            drawHipSheath(shaders, vpMatrix, side = -1f, tiltPitch = 34f + sheathRock, showHilt = true)
        }

        // ---- Nimble Athletic Torso + Compact Cowl + Hooded Anime Head + Seamless Limbs ----
        push()
        Matrix.translateM(modelMat, 0, 0f, 0.088f, 0f)
        Matrix.rotateM(modelMat, 0, torsoPitch, 1f, 0f, 0f)
        Matrix.rotateM(modelMat, 0, torsoYaw, 0f, 1f, 0f)
        Matrix.rotateM(modelMat, 0, torsoRoll, 0f, 0f, 1f)

        drawPart(shaders, vpMatrix, torsoMesh, colTunic, texId = tunicChestTex, texStrength = 0.90f, uvX = 1.0f, uvY = 1.0f, specular = 0.05f)

        // Subtle 3D V-neck skin throat + sleek thin leather lace cords hugging chest collar
        drawPart(shaders, vpMatrix, boxMesh, colSkin, 0f, 0.392f, 0.108f, 0.027f, 0.066f, 0.009f, specular = 0.06f)
        drawPart(shaders, vpMatrix, boxMesh, colLace, 0f, 0.386f, 0.114f, 0.037f, 0.0045f, 0.0045f, rz = 28f, specular = 0.14f)
        drawPart(shaders, vpMatrix, boxMesh, colLace, 0f, 0.386f, 0.114f, 0.037f, 0.0045f, 0.0045f, rz = -28f, specular = 0.14f)
        drawPart(shaders, vpMatrix, boxMesh, colLace, 0f, 0.362f, 0.114f, 0.031f, 0.0045f, 0.0045f, rz = 24f, specular = 0.14f)
        drawPart(shaders, vpMatrix, boxMesh, colLace, 0f, 0.362f, 0.114f, 0.031f, 0.0045f, 0.0045f, rz = -24f, specular = 0.14f)

        // Compact neck-base hood collar drape
        shaders.setCullFace(false)
        drawPart(shaders, vpMatrix, shoulderCowl, colHoodDark, ty = 0.420f + cowlBob, texId = clothTex, texStrength = 0.88f, uvX = 2.2f, uvY = 1.0f, specular = 0.05f)
        shaders.setCullFace(true)

        // ---- Hand-Painted Anime Face + Layered Blonde Hair Cap & 11 Overlapping Bang Locks + Tailored Hood ----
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

            // Neck tucked smoothly into collar
            drawPart(shaders, vpMatrix, cylMesh, colSkin, ty = -0.056f, sx = 0.090f, sy = 0.11f, sz = 0.090f, specular = 0.06f)
            // Smooth sculpted anime head with high-res hand-painted eyes, irises, catchlights, brows & nose
            drawPart(shaders, vpMatrix, headMesh, colWhite, ty = 0.072f, texId = faceTex, texStrength = 1.0f, specular = 0.14f)

            // Layered sculpted honey-blonde hair cap + 13 full bangs & side locks (outward normals!)
            shaders.setCullFace(false)
            drawPart(shaders, vpMatrix, hairCap, colHairTint, ty = 0.076f, tz = 0.004f, texId = hairTex, texStrength = 0.94f, specular = 0.30f)
            drawPart(shaders, vpMatrix, hairLocks, colHairTint, ty = 0.076f, tz = 0.004f, texId = hairTex, texStrength = 0.94f, specular = 0.32f)

            // Tailored deep matte charcoal hood shell + thick rim + dark lining
            drawPart(shaders, vpMatrix, hoodShell, colHoodDark, ty = 0.010f + cowlBob * 0.5f, tz = -0.006f + wallLeanHoodBlend * 0.014f, sz = hoodTailZ, texId = clothTex, texStrength = 0.88f, uvX = 2.0f, uvY = 1.6f, specular = 0.05f)
            drawPart(shaders, vpMatrix, hoodRim, colHoodRim, ty = 0.010f + cowlBob * 0.5f, tz = -0.006f + wallLeanHoodBlend * 0.014f, sz = hoodTailZ, texId = clothTex, texStrength = 0.82f, uvX = 2.6f, uvY = 0.6f, specular = 0.07f)
            drawPart(shaders, vpMatrix, hoodLining, colHoodInner, ty = 0.010f + cowlBob * 0.5f, tz = -0.006f + wallLeanHoodBlend * 0.014f, sz = hoodTailZ, specular = 0.02f)
            shaders.setCullFace(true)
            pop()
        }

        // ---- Seamless Arms + 3D-Ridged Wrapped Forearms + Sculpted Open Hands ----
        drawArm(shaders, vpMatrix, side = 1f, shoulderPitch = lArmPitch, shoulderSpread = lArmSpread, shoulderYaw = lArmYaw, elbowBend = lElbowBend, handFlat = lHandFlatWall, holdDagger = weaponsDrawn, reverseGrip = false, holdDustBag = false)
        drawArm(shaders, vpMatrix, side = -1f, shoulderPitch = rArmPitch, shoulderSpread = rArmSpread, shoulderYaw = rArmYaw, elbowBend = rElbowBend, handFlat = rHandFlatWall, holdDagger = weaponsDrawn && !holdDustBag, reverseGrip = true, holdDustBag = holdDustBag)
        pop()

        // ---- Seamless Legs + 3D-Ridged Shin Bindings + Sleek Leather Boots & Soles ----
        drawLeg(shaders, vpMatrix, side = 1f, hipPitch = lLegSwing, hipSpread = lLegSpread, kneeBend = lKneeBend, footPitch = lFootPitch, footRoll = lFootRoll)
        drawLeg(shaders, vpMatrix, side = -1f, hipPitch = rLegSwing, hipSpread = rLegSpread, kneeBend = rKneeBend, footPitch = rFootPitch, footRoll = rFootRoll)
    }

    private fun drawHipSheath(
        shaders: GlShaders,
        vpMatrix: FloatArray,
        side: Float,
        tiltPitch: Float,
        showHilt: Boolean
    ) {
        push()
        Matrix.translateM(modelMat, 0, side * 0.146f, 0.056f, -0.015f)
        Matrix.rotateM(modelMat, 0, -side * 14f, 0f, 0f, 1f)
        Matrix.rotateM(modelMat, 0, 180f, 0f, 1f, 0f)
        Matrix.rotateM(modelMat, 0, tiltPitch, 1f, 0f, 0f)
        Matrix.rotateM(modelMat, 0, 90f, 0f, 0f, 1f)
        drawPart(shaders, vpMatrix, daggerSheath, colSheath, tz = -0.14f, texId = leatherTex, texStrength = 0.85f, uvX = 1.5f, uvY = 2.5f, specular = 0.28f)
        // Brass throat band at scabbard mouth
        drawPart(shaders, vpMatrix, boxMesh, colBrass, tz = -0.118f, sx = 0.098f, sy = 0.048f, sz = 0.028f, specular = 0.72f)
        drawPart(shaders, vpMatrix, sheathTip, colSilver, tz = -0.14f, specular = 0.80f)
        if (showHilt) {
            drawPart(shaders, vpMatrix, daggerGuard, colBrass, tz = -0.14f, specular = 0.74f)
            drawPart(shaders, vpMatrix, daggerHilt, colBelt, tz = -0.155f, texId = leatherTex, texStrength = 0.7f, specular = 0.22f)
            drawPart(shaders, vpMatrix, detailSphere, colBrass, tz = -0.28f, sx = 0.040f, sy = 0.040f, sz = 0.040f, specular = 0.76f)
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
        Matrix.translateM(modelMat, 0, side * 0.176f, 0.390f, 0f)
        if (shoulderYaw != 0f) Matrix.rotateM(modelMat, 0, -side * shoulderYaw, 0f, 1f, 0f)
        Matrix.rotateM(modelMat, 0, shoulderSpread, 0f, 0f, 1f)
        Matrix.rotateM(modelMat, 0, -shoulderPitch, 1f, 0f, 0f)

        shaders.setCullFace(false)
        drawPart(shaders, vpMatrix, shortSleeve, colTunic, texId = clothTex, texStrength = 0.86f, uvX = 1.6f, uvY = 1.0f)
        shaders.setCullFace(true)
        drawPart(shaders, vpMatrix, upperArmMesh, colSkin, sx = 1.06f, sz = 1.06f)

        // Seamless overlapping elbow transition (no clunky ball cap!)
        Matrix.translateM(modelMat, 0, 0f, -0.285f, 0f)
        Matrix.rotateM(modelMat, 0, -elbowBend, 1f, 0f, 0f)

        drawPart(shaders, vpMatrix, forearmMesh, colWrapTint, sx = 1.06f, sz = 1.06f, texId = bandageTex, texStrength = 0.94f, uvX = 2.0f, uvY = 1.6f)
        drawPart(shaders, vpMatrix, forearmStraps, colBelt, sx = 1.06f, sz = 1.06f, texId = leatherTex, texStrength = 0.80f, uvX = 2.0f, uvY = 1.0f, specular = 0.28f)

        // Sculpted open splayed hand
        val palmTwistY = lerp(0f, side * 85f, handFlat)
        val palmFlareZ = lerp(0f, side * 22f, handFlat)
        drawPart(
            shaders, vpMatrix, handMesh, colSkin,
            ty = -0.228f, rx = handFlat * 16f, ry = palmTwistY, rz = palmFlareZ
        )

        if (holdDustBag) {
            push()
            val sparkPulse = 1.0f + sin(lastAnimTime * 28f) * 0.24f
            Matrix.translateM(modelMat, 0, 0f, -0.27f, 0.04f)
            // Dark iron bomb sphere + collar + lit fuse + pulsing spark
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
            drawPart(shaders, vpMatrix, daggerHilt, colBelt, texId = leatherTex, texStrength = 0.7f, specular = 0.22f)
            drawPart(shaders, vpMatrix, detailSphere, colBrass, tz = -0.128f, sx = 0.042f, sy = 0.042f, sz = 0.042f, specular = 0.78f)
            drawPart(shaders, vpMatrix, daggerGuard, colBrass, specular = 0.74f)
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
        Matrix.translateM(modelMat, 0, side * 0.082f, -0.02f, 0f)
        Matrix.rotateM(modelMat, 0, hipSpread, 0f, 0f, 1f)
        Matrix.rotateM(modelMat, 0, -hipPitch, 1f, 0f, 0f)

        drawPart(shaders, vpMatrix, thighMesh, colTrousers, sx = 1.06f, sz = 1.06f, texId = clothTex, texStrength = 0.84f, uvX = 1.6f, uvY = 1.4f, specular = 0.05f)

        // Seamless overlapping knee bend (no bulbous sphere cap!)
        Matrix.translateM(modelMat, 0, 0f, -0.39f, 0f)
        Matrix.rotateM(modelMat, 0, kneeBend, 1f, 0f, 0f)

        drawPart(shaders, vpMatrix, shinMesh, colWrapTint, sx = 1.05f, sz = 1.05f, texId = bandageTex, texStrength = 0.96f, uvX = 2.0f, uvY = 2.2f, specular = 0.08f)
        drawPart(shaders, vpMatrix, shinStraps, colBelt, sx = 1.05f, sz = 1.05f, texId = leatherTex, texStrength = 0.80f, uvX = 2.0f, uvY = 1.0f, specular = 0.28f)
        push()
        Matrix.translateM(modelMat, 0, 0f, -0.365f, 0f)
        Matrix.rotateM(modelMat, 0, footPitch, 1f, 0f, 0f)
        Matrix.rotateM(modelMat, 0, footRoll, 0f, 0f, 1f)
        drawPart(shaders, vpMatrix, bootMesh, colBoot, texId = leatherTex, texStrength = 0.86f, uvX = 1.6f, uvY = 1.6f, specular = 0.24f)
        drawPart(shaders, vpMatrix, bootCuff, colBelt, texId = leatherTex, texStrength = 0.86f, uvX = 2.0f, uvY = 1.0f, specular = 0.22f)
        drawPart(shaders, vpMatrix, bootSole, colBootSole, specular = 0.12f)
        pop()
        pop()
    }

    /** Renders the PS2 Viking Guard Sentinel matched to the turnaround model sheet. */
    fun drawGuard(shaders: GlShaders, vpMatrix: FloatArray, guard: GuardRuntime) {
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
        if (guard.stunTimer > 0f) {
            Matrix.rotateM(modelMat, 0, sin(guard.stunTimer * 14f) * 6f, 0f, 0f, 1f)
            Matrix.rotateM(modelMat, 0, 8f, 1f, 0f, 0f)
        }
        Matrix.translateM(modelMat, 0, 0f, 0.91f + abs(s) * 0.022f, 0f)

        // 1. Chainmail shirt skirt hem underneath center-split riveted brown brigandine thigh panels
        shaders.setCullFace(false)
        drawPart(shaders, vpMatrix, vikingLoinApron, colVikingMail, ty = 0.04f, rx = -abs(s) * 5f, texId = chainmailTex, texStrength = 0.95f, uvX = 2.6f, uvY = 2.4f, specular = 0.44f)
        drawPart(shaders, vpMatrix, vikingLoinApron, colVikingMail, ty = 0.04f, ry = 180f, rx = -abs(s) * 5f, texId = chainmailTex, texStrength = 0.95f, uvX = 2.6f, uvY = 2.4f, specular = 0.44f)
        // Front center-split brigandine panels
        drawPart(shaders, vpMatrix, vikingBrigandinePanel, colVikingBrigandine, tx = -0.098f, ty = 0.055f, ry = -6f, rx = -abs(s) * 5f, texId = vikingBrigandineTex, texStrength = 0.98f, uvX = 1.0f, uvY = 1.2f, specular = 0.24f)
        drawPart(shaders, vpMatrix, vikingBrigandinePanel, colVikingBrigandine, tx =  0.098f, ty = 0.055f, ry =  6f, rx = -abs(s) * 5f, texId = vikingBrigandineTex, texStrength = 0.98f, uvX = 1.0f, uvY = 1.2f, specular = 0.24f)
        // Back center-split brigandine panels
        drawPart(shaders, vpMatrix, vikingBrigandinePanel, colVikingBrigandine, tx = -0.098f, ty = 0.055f, ry = 186f, rx = abs(s) * 4f, texId = vikingBrigandineTex, texStrength = 0.98f, uvX = 1.0f, uvY = 1.2f, specular = 0.24f)
        drawPart(shaders, vpMatrix, vikingBrigandinePanel, colVikingBrigandine, tx =  0.098f, ty = 0.055f, ry = 174f, rx = abs(s) * 4f, texId = vikingBrigandineTex, texStrength = 0.98f, uvX = 1.0f, uvY = 1.2f, specular = 0.24f)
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

        // 5. 12-sided warm weathered vertical oak round shield strapped across upper back
        push()
        Matrix.translateM(modelMat, 0, 0f, 0.34f, -0.235f)
        Matrix.rotateM(modelMat, 0, 6f, 1f, 0f, 0f)
        shaders.setCullFace(false)
        drawPart(shaders, vpMatrix, vikingShield, colWhite, texId = vikingShieldTex, texStrength = 1.0f, specular = 0.14f)
        shaders.setCullFace(true)
        drawPart(shaders, vpMatrix, vikingShieldRim, colVikingIron, specular = 0.76f)
        drawPart(shaders, vpMatrix, vikingShieldBoss, colVikingIron, specular = 0.86f)
        pop()

        // 6. Neck + Stern Painted Norse Face + Golden-Ochre Hair + Snug Central-Braided Beard + Aventail + Gjermundbu Steel Helm
        drawPart(shaders, vpMatrix, cylMesh, colVikingSkin, ty = 0.56f, sx = 0.116f, sy = 0.12f, sz = 0.116f, specular = 0.08f)
        drawPart(shaders, vpMatrix, headMesh, colWhite, ty = 0.675f, sx = 1.04f, sy = 1.03f, sz = 1.04f, texId = vikingFaceTex, texStrength = 1.0f, emissive = alertGlow, specular = 0.12f)
        shaders.setCullFace(false)
        drawPart(shaders, vpMatrix, vikingHair, colVikingHair, ty = 0.675f, texId = hairTex, texStrength = 0.90f, specular = 0.22f)
        drawPart(shaders, vpMatrix, vikingBeard, colVikingBeard, ty = 0.678f, texId = hairTex, texStrength = 0.92f, specular = 0.22f)
        // Metal braid band ring near tip of central Viking beard braid
        drawPart(shaders, vpMatrix, cylMesh, colVikingIron, tx = 0f, ty = 0.380f, tz = 0.124f, sx = 0.056f, sy = 0.024f, sz = 0.050f, specular = 0.82f)
        // Short chainmail aventail draping snugly around sides/back of neck beneath helmet
        drawPart(shaders, vpMatrix, vikingAventail, colVikingMail, ty = 0.652f, texId = chainmailTex, texStrength = 0.96f, uvX = 3.0f, uvY = 1.4f, specular = 0.48f)
        drawPart(shaders, vpMatrix, vikingHelm, colVikingIron, ty = 0.690f, specular = 0.84f)
        shaders.setCullFace(true)

        // 7. Chainmail upper arms + chestnut leather bracers: upright spear (right/-1), bearded hand-axe (left/+1)
        drawGuardArm(shaders, vpMatrix, side = 1f, swing = -4f - s * 10f, elbowBend = 22f, weapon = GuardWeapon.HAND_AXE)
        drawGuardArm(shaders, vpMatrix, side = -1f, swing = 12f, elbowBend = 78f, weapon = GuardWeapon.SPEAR)

        // 8. Olive-brown trousers + criss-cross tan shin leg-wraps + warm brown ankle boots
        drawGuardLeg(shaders, vpMatrix, side = 1f, swing = s * 22f, kneeBend = maxOf(6f, -s * 26f))
        drawGuardLeg(shaders, vpMatrix, side = -1f, swing = -s * 22f, kneeBend = maxOf(6f, s * 26f))
    }

    private enum class GuardWeapon { NONE, SPEAR, HAND_AXE }

    private fun drawGuardArm(
        shaders: GlShaders,
        vpMatrix: FloatArray,
        side: Float,
        swing: Float,
        elbowBend: Float,
        weapon: GuardWeapon
    ) {
        push()
        Matrix.translateM(modelMat, 0, side * 0.270f, 0.440f, 0f)
        Matrix.rotateM(modelMat, 0, side * 12f, 0f, 0f, 1f)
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
                // Tall nearly-vertical upright Viking spear planted down beside right foot
                Matrix.translateM(modelMat, 0, -0.02f, -0.24f, 0.02f)
                Matrix.rotateM(modelMat, 0, 90f, 1f, 0f, 0f)
                Matrix.rotateM(modelMat, 0, -side * 10f, 0f, 0f, 1f)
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
            GuardWeapon.NONE -> Unit
        }
        pop()
    }

    private fun drawGuardLeg(
        shaders: GlShaders,
        vpMatrix: FloatArray,
        side: Float,
        swing: Float,
        kneeBend: Float
    ) {
        push()
        Matrix.translateM(modelMat, 0, side * 0.098f, -0.01f, 0f)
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
        drawGhostPart(shaders, vpMatrix, beltRing, ty = 0.088f, sx = 0.96f, sz = 1.00f)
        drawGhostPart(shaders, vpMatrix, pouchMesh, tx = -0.144f, ty = -0.008f, tz = 0.027f, rz = 9f)

        push()
        Matrix.translateM(modelMat, 0, 0f, 0.088f, 0f)
        Matrix.rotateM(modelMat, 0, gTorsoPitch, 1f, 0f, 0f)
        drawGhostPart(shaders, vpMatrix, torsoMesh)
        drawGhostPart(shaders, vpMatrix, shoulderCowl, ty = 0.420f)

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
        Matrix.translateM(modelMat, 0, side * 0.176f, 0.390f, 0f)
        Matrix.rotateM(modelMat, 0, shoulderSpread, 0f, 0f, 1f)
        Matrix.rotateM(modelMat, 0, -shoulderPitch, 1f, 0f, 0f)
        drawGhostPart(shaders, vpMatrix, shortSleeve)
        drawGhostPart(shaders, vpMatrix, upperArmMesh)
        Matrix.translateM(modelMat, 0, 0f, -0.285f, 0f)
        Matrix.rotateM(modelMat, 0, -elbowBend, 1f, 0f, 0f)
        drawGhostPart(shaders, vpMatrix, forearmMesh)
        drawGhostPart(shaders, vpMatrix, handMesh, ty = -0.228f)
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
        Matrix.translateM(modelMat, 0, side * 0.082f, -0.02f, 0f)
        Matrix.rotateM(modelMat, 0, hipSpread, 0f, 0f, 1f)
        Matrix.rotateM(modelMat, 0, -hipPitch, 1f, 0f, 0f)
        drawGhostPart(shaders, vpMatrix, thighMesh)
        Matrix.translateM(modelMat, 0, 0f, -0.39f, 0f)
        Matrix.rotateM(modelMat, 0, kneeBend, 1f, 0f, 0f)
        drawGhostPart(shaders, vpMatrix, shinMesh)
        push()
        Matrix.translateM(modelMat, 0, 0f, -0.365f, 0f)
        Matrix.rotateM(modelMat, 0, footPitch, 1f, 0f, 0f)
        Matrix.rotateM(modelMat, 0, footRoll, 0f, 0f, 1f)
        drawGhostPart(shaders, vpMatrix, bootMesh)
        drawGhostPart(shaders, vpMatrix, bootSole)
        pop()
        pop()
    }
}
