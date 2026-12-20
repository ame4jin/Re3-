package com.example.game

import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

enum class PlayerActionState {
    IDLE,
    WALK,
    RUN,
    CROUCH_IDLE,
    CROUCH_WALK,
    JUMP,
    FALL,
    CLIMB,
    MANTLE,
    WALL_LEAN,
    WALL_LEAN_CROUCH,
    COVER_DASH
}

enum class StealthLevel {
    HIDDEN,
    LOW_PROFILE,
    EXPOSED,
    CAUTION,
    DETECTED
}

enum class ContextPrompt {
    NONE,
    CLIMB,
    VAULT,
    COVER,
    COVER_DASH,
    CORNER_TURN
}

data class GameSettings(
    val cameraSensitivity: Float = 1.0f,
    val invertY: Boolean = false,
    val guardsEnabled: Boolean = true,
    val showTelemetry: Boolean = true,
    val highlightClimbLedges: Boolean = true,
    val gentleCameraFollow: Boolean = true,
    val leftScreenCameraSwap: Boolean = false,
    val weaponsDrawn: Boolean = false
)

data class HudSnapshot(
    val actionState: PlayerActionState = PlayerActionState.IDLE,
    val stealthLevel: StealthLevel = StealthLevel.EXPOSED,
    val detectionProgress: Float = 0f,
    val speedMps: Float = 0f,
    val heightMeters: Float = 0f,
    val isCrouching: Boolean = false,
    val isSprinting: Boolean = false,
    val isInGrass: Boolean = false,
    val isLowCeiling: Boolean = false,
    val shoulderRight: Boolean = true,
    val contextPrompt: ContextPrompt = ContextPrompt.NONE,
    val isWallLeaning: Boolean = false,
    val canWallLean: Boolean = false,
    val isCornerPeek: Boolean = false,
    val canCoverDash: Boolean = false,
    val isCoverDashing: Boolean = false,
    val coverDashDistMeters: Float = 0f,
    val canCornerTurn: Boolean = false,
    val cornerTurnRight: Boolean = true,
    val isAimingDustBag: Boolean = false,
    val dustAimHitEnemy: Boolean = false,
    val dustCooldownFrac: Float = 0f,
    val isInDustScreen: Boolean = false
)

data class FootstepRipple(
    val x: Float,
    val y: Float,
    val z: Float,
    var age: Float,
    val maxAge: Float,
    val maxRadius: Float,
    val loud: Boolean
)

data class GuardRuntime(
    val def: PatrolGuardDef,
    var pos: Vec3,
    var yawDeg: Float,
    var waypointIndex: Int = 1,
    var waitTimer: Float = 0f,
    var walkCycle: Float = 0f,
    var alertLevel: Float = 0f, // 0..1
    var seesPlayer: Boolean = false,
    var stunTimer: Float = 0f
)

data class DustBagProjectile(
    var px: Float,
    var py: Float,
    var pz: Float,
    var vx: Float,
    var vy: Float,
    var vz: Float,
    var age: Float = 0f,
    var spin: Float = 0f
)

data class DustCloud(
    val center: Vec3,
    var age: Float = 0f,
    val maxAge: Float = GameEngine.DUST_CLOUD_DURATION,
    val maxRadius: Float = GameEngine.DUST_CLOUD_RADIUS
) {
    val radius: Float
        get() {
            val g = (age / GameEngine.DUST_CLOUD_GROW_TIME).coerceIn(0f, 1f)
            val eased = 1f - (1f - g) * (1f - g) * (1f - g)
            return 0.45f + (maxRadius - 0.45f) * eased
        }

    val alpha: Float
        get() {
            val fadeIn = (age / 0.14f).coerceIn(0f, 1f)
            val remaining = maxAge - age
            val fadeOut = (remaining / GameEngine.DUST_CLOUD_FADE_TIME).coerceIn(0f, 1f)
            return fadeIn * fadeOut
        }
}

data class ClimbCandidate(
    val block: WorldBlock,
    val face: ClimbFace,
    val normal: Vec3,
    val wallCoord: Float, // plane coordinate of the wall face
    val distToWall: Float
)

data class CoverDashTarget(
    val block: WorldBlock,
    val face: ClimbFace,
    val normal: Vec3,
    val wallCoord: Float,
    val landPos: Vec3,
    val controlPos: Vec3,
    val distance: Float
)

/**
 * Pure Kotlin real-time simulation engine for Shade Step.
 * Accessed from the GL thread on each frame, with synchronized input setters from Compose UI.
 */
class GameEngine {
    companion object {
        const val PLAYER_RADIUS = 0.40f
        const val GUARD_RADIUS = 0.46f
        const val COVER_BACK_OFF = 0.155f
        const val COVER_DASH_MIN_DIST = 0.65f
        const val COVER_DASH_MAX_DIST = 4.5f
        const val COVER_DASH_MIN_AIM_DOT = 0.44f
        const val COVER_DASH_STICKY_DOT = 0.36f
        const val STAND_HEIGHT = 1.58f
        const val CROUCH_HEIGHT = 0.96f
        const val MAX_JUMP_GRAB_HEIGHT = STAND_HEIGHT * 1.40f
        const val SHORT_WALL_AUTO_MANTLE_MAX = STAND_HEIGHT * 1.05f
        const val CLIMB_STAND_OFF = 0.345f
        const val CAM_COLLISION_RADIUS = 0.22f

        const val WALK_SPEED = 2.95f
        const val RUN_SPEED = 6.35f
        const val CROUCH_SPEED = 1.85f
        const val CLIMB_SPEED = 1.45f
        const val CLIMB_STRAFE_SPEED = 1.15f
        const val GRAVITY = 19.5f
        const val JUMP_VEL = 7.4f

        const val CAM_BASE_DIST = 3.05f
        const val CAM_CROUCH_DIST = 2.60f
        const val CAM_RUN_DIST = 3.55f
        const val CAM_SHOULDER_OFFSET = 0.54f

        const val DUST_GRAVITY = 15.0f
        const val DUST_THROW_SPEED = 11.4f
        const val DUST_BAG_RADIUS = 0.14f
        const val DUST_CLOUD_RADIUS = 2.85f
        const val DUST_CLOUD_DURATION = 5.5f
        const val DUST_CLOUD_GROW_TIME = 0.36f
        const val DUST_CLOUD_FADE_TIME = 1.25f
        const val DUST_THROW_COOLDOWN = 0.45f
        const val DUST_MAX_FLIGHT_TIME = 2.6f
    }

    // Lock for cross-thread input/settings updates
    private val inputLock = Any()
    private var inJoyX = 0f
    private var inJoyY = 0f
    private var inCamDeltaX = 0f
    private var inCamDeltaY = 0f
    private var inSprintHeld = false
    private var inCrouchRequested = false
    private var inJumpQueued = false
    private var inShoulderSwapQueued = false
    private var inRecenterQueued = false
    private var inResetQueued = false
    private var inCoverToggleQueued = false
    private var inDustActionQueued = false
    private var inDustCancelQueued = false
    private var pendingSettings = GameSettings()

    @Volatile
    var settings: GameSettings = GameSettings()
        private set

    @Volatile
    var playerTriangleCount: Int = 0

    @Volatile
    var dummyTriangleCount: Int = 0

    // Player physical state
    var playerPos = LevelData.PLAYER_SPAWN
        private set
    var playerVel = Vec3(0f, 0f, 0f)
        private set
    var playerYaw = LevelData.PLAYER_SPAWN_YAW
        private set
    var grounded = true
        private set
    var crouching = false
        private set
    var crouchBlend = 0f // 0 stand .. 1 crouch
        private set
    var currentHeight = STAND_HEIGHT
        private set
    var actionState = PlayerActionState.IDLE
        private set
    var animTime = 0f
        private set
    var walkCycle = 0f
        private set
    var climbCycle = 0f
        private set
    var idleTime = 0f
        private set
    var worldTime = 0f
        private set
    var horizontalSpeed = 0f
        private set
    var inTallGrass = false
        private set
    var underLowCeiling = false
        private set
    var landingImpact = 0f
        private set
    var fallElapsed = 0f
        private set
    var landingRecoverTimer = 0f
        private set
    var landingRecoverDuration = 0.68f
        private set
    var landingRecoverIntensity = 0f
        private set
    var ledgeShimmyCycle = 0f
        private set
    var turnLean = 0f
        private set
    var lastFrameDt = 0.016f
        private set

    // Climbing & mantling state
    var isClimbing = false
        private set
    var isClimbLeaping = false
        private set
    var climbLeapProgress = 0f
        private set
    private var climbLeapTimer = 0f
    private var climbLeapDuration = 0.28f
    private var climbLeapStart = Vec3()
    private var climbLeapEnd = Vec3()
    private var climbLeapBlock: WorldBlock? = null
    private var climbLeapFace: ClimbFace? = null
    private var climbLeapNormal = Vec3(0f, 0f, 1f)
    private var climbLeapHangY = 0f
    private var climbLeapShouldSnap = false
    private var climbLeapHanging = false
    private var activeClimbBlock: WorldBlock? = null
    private var activeClimbFace: ClimbFace? = null
    private var climbNormal = Vec3(0f, 0f, 1f)
    private var climbCooldown = 0f
    private var nearbyClimb: ClimbCandidate? = null
    var climbStrafeDir = 0f
        private set
    var isHangingOnLedge = false
        private set
    private var climbSnapTargetY = 0f
    private var climbSnapTimer = 0f

    private var isMantling = false
    private var mantleTimer = 0f
    private var mantleDuration = 0.42f
    private var mantleStart = Vec3()
    private var mantleEnd = Vec3()
    private var mantleNormal = Vec3(0f, 0f, 1f)
    private var mantleLedgeY = 0f
    var mantleProgress = 0f
        private set
    var mantleIsLowVault = false
        private set

    // Dust bag aiming, projectile & spherical smoke screen state
    var isAimingDustBag = false
        private set
    val dustAimCoords = FloatArray(80 * 3)
    var dustAimCount = 0
        private set
    var dustAimHasHit = false
        private set
    var dustAimHitX = 0f
        private set
    var dustAimHitY = 0f
        private set
    var dustAimHitZ = 0f
        private set
    var dustAimHitEnemy = false
        private set
    var dustAimAssistedGuard: GuardRuntime? = null
        private set
    var dustEquipAnim = 0f // 0..1 equip+ignite -> wind-up progress while aiming
        private set
    var dustThrowAnim = 0f // 0..1 countdown during release -> follow-through
        private set
    var dustThrowCrouched = false
        private set
    var dustThrowCooldown = 0f
        private set
    var inDustScreen = false
        private set
    var dustCoverThrowSide = 0f
        private set
    val dustProjectiles = mutableListOf<DustBagProjectile>()
    val dustClouds = mutableListOf<DustCloud>()

    // Wall-lean cover state
    var isWallLeaning = false
        private set
    private var activeCoverBlock: WorldBlock? = null
    private var activeCoverFace: ClimbFace? = null
    private var activeCoverNormal = Vec3(0f, 0f, 1f)
    private var nearbyCover: ClimbCandidate? = null
    private var autoCrouchedForCover = false
    var wallSlideDir = 1f // +1 right along wall, -1 left along wall (from player outward view)
        private set
    var isCornerPeek = false
        private set
    var wallCornerSide = 0f // -1 left end, +1 right end
        private set
    var wallSlideCycle = 0f
        private set
    var wallCoverCooldown = 0f
        private set
    private var exitingCoverBlock: WorldBlock? = null
    private var exitingCoverTimer = 0f
    var wallFrontClearance = 1f // 0 = nose at wall, 1 = clear ahead
        private set

    // Cover-to-cover corner dash state
    var isCoverDashing = false
        private set
    var coverDashTarget: CoverDashTarget? = null
        private set
    private val reachableDashTargetsBuf = ArrayList<CoverDashTarget>(3)
    val reachableDashTargets: List<CoverDashTarget> get() = reachableDashTargetsBuf
    var cornerTurnTarget: CoverDashTarget? = null
        private set
    var cornerTurnSide = 0f // +1 right corner, -1 left corner
        private set
    private var activeDashTarget: CoverDashTarget? = null
    private var dashStartPos = Vec3()
    private var dashControlPos = Vec3()
    private var dashEndPos = Vec3()
    private var dashTimer = 0f
    private var dashDuration = 0.32f
    var dashProgress = 0f
        private set
    var dashIsLow = false
        private set
    var activeDashDistance = 1.5f
        private set

    // Over-the-shoulder camera state
    var camYaw = LevelData.PLAYER_SPAWN_YAW
        private set
    var camPitch = 14f
        private set
    var shoulderSide = 1f // +1 right shoulder, -1 left shoulder
        private set
    private var currentShoulderOffset = CAM_SHOULDER_OFFSET
    private var currentCamDist = CAM_BASE_DIST
    private var smoothedCamClipDist = CAM_BASE_DIST
    private var currentCamPivotY = 1.56f
    private var coverCamSettleTimer = 0f
    private var coverCamTargetYaw = LevelData.PLAYER_SPAWN_YAW
    private var dustCamSettleTimer = 0f
    private var dustCamTargetYaw = LevelData.PLAYER_SPAWN_YAW
    var currentFov = 58f
        private set
    var camPos = Vec3(0f, 2.2f, 12f)
        private set
    var camLookAt = Vec3(0f, 1.5f, 8f)
        private set

    // Stealth & patrol state
    var stealthLevel = StealthLevel.EXPOSED
        private set
    var maxAlert = 0f
        private set
    var footstepTimer = 0f
    val ripples = mutableListOf<FootstepRipple>()
    val guards: List<GuardRuntime> = LevelData.patrolGuards.map { def ->
        val start = def.waypoints.first()
        val next = def.waypoints.getOrElse(1) { start }
        GuardRuntime(
            def = def,
            pos = start,
            yawDeg = yawFromDir(next.x - start.x, next.z - start.z),
            waypointIndex = if (def.waypoints.size > 1) 1 else 0
        )
    }

    // Reusable zero-allocation scratch buffers (GL/simulation thread only)
    private val tmpXZ = FloatArray(2)
    private val tmpXZ2 = FloatArray(2)
    private val tmpColXZ = FloatArray(2)
    private val tmpDustXZ = FloatArray(2)
    private val tmpCamXZ = FloatArray(2)
    private val tmpCamOffX = FloatArray(5)
    private val tmpCamOffY = floatArrayOf(0f, 0f, 0f, 0.12f, -0.12f)
    private val tmpCamOffZ = FloatArray(5)
    private val dashCandidatesBuf = ArrayList<CoverDashTarget>(24)
    private val dashAnchorX = FloatArray(2)
    private val dashAnchorZ = FloatArray(2)
    private val allClimbFaces = arrayOf(ClimbFace.SOUTH, ClimbFace.NORTH, ClimbFace.EAST, ClimbFace.WEST)
    private var tmpDustOx = 0f
    private var tmpDustOy = 0f
    private var tmpDustOz = 0f
    private var tmpDustVx = 0f
    private var tmpDustVy = 0f
    private var tmpDustVz = 0f

    // ---- Thread-safe UI input methods ----

    fun setJoystick(x: Float, y: Float) {
        synchronized(inputLock) {
            val mag = hypot(x, y)
            if (mag > 1f) {
                inJoyX = x / mag
                inJoyY = y / mag
            } else {
                inJoyX = x
                inJoyY = y
            }
        }
    }

    fun addCameraDrag(dxPx: Float, dyPx: Float) {
        synchronized(inputLock) {
            inCamDeltaX += dxPx
            inCamDeltaY += dyPx
        }
    }

    fun setSprintHeld(held: Boolean) {
        synchronized(inputLock) {
            inSprintHeld = held
        }
    }

    fun toggleCrouch() {
        synchronized(inputLock) {
            inCrouchRequested = !inCrouchRequested
        }
    }

    fun setCrouch(crouch: Boolean) {
        synchronized(inputLock) {
            inCrouchRequested = crouch
        }
    }

    fun triggerJumpOrClimb() {
        synchronized(inputLock) {
            inJumpQueued = true
        }
    }

    fun toggleShoulder() {
        synchronized(inputLock) {
            inShoulderSwapQueued = true
        }
    }

    fun recenterCamera() {
        synchronized(inputLock) {
            inRecenterQueued = true
        }
    }

    fun resetPlayer() {
        synchronized(inputLock) {
            inResetQueued = true
        }
    }

    fun toggleWallCover() {
        synchronized(inputLock) {
            inCoverToggleQueued = true
        }
    }

    fun updateSettings(newSettings: GameSettings) {
        synchronized(inputLock) {
            pendingSettings = newSettings
        }
    }

    fun triggerCoverDash() {
        synchronized(inputLock) {
            if (isWallLeaning && coverDashTarget != null && cornerTurnTarget == null && !isCoverDashing) {
                inCoverToggleQueued = true
            }
        }
    }

    fun toggleDustBagAimOrThrow() {
        synchronized(inputLock) {
            inDustActionQueued = true
        }
    }

    fun cancelDustBagAim() {
        synchronized(inputLock) {
            inDustCancelQueued = true
        }
    }

    fun triggerCornerTurn() {
        synchronized(inputLock) {
            if (isWallLeaning && cornerTurnTarget != null && !isCoverDashing) {
                inCoverToggleQueued = true
            }
        }
    }

    fun getHudSnapshot(): HudSnapshot {
        val turnTarget = cornerTurnTarget
        val dashTarget = if (turnTarget == null) coverDashTarget else null
        val prompt = when {
            isCoverDashing -> ContextPrompt.NONE
            isAimingDustBag -> ContextPrompt.NONE
            isWallLeaning && turnTarget != null -> ContextPrompt.CORNER_TURN
            isWallLeaning && dashTarget != null -> ContextPrompt.COVER_DASH
            isWallLeaning -> ContextPrompt.NONE
            isClimbing || isClimbLeaping -> {
                val b = activeClimbBlock ?: climbLeapBlock
                val topY = if (b != null) getBlockLedgeTopY(b, playerPos.x, playerPos.z) else 0f
                if (b != null && isClimbing && topY - playerPos.y <= 1.72f) ContextPrompt.VAULT else ContextPrompt.NONE
            }
            isMantling -> ContextPrompt.NONE
            nearbyCover != null && (crouching || nearbyClimb == null) -> ContextPrompt.COVER
            nearbyClimb != null -> {
                val b = nearbyClimb!!.block
                val topY = getBlockLedgeTopY(b, playerPos.x, playerPos.z)
                if (topY - playerPos.y <= SHORT_WALL_AUTO_MANTLE_MAX) ContextPrompt.VAULT else ContextPrompt.CLIMB
            }
            nearbyCover != null -> ContextPrompt.COVER
            else -> ContextPrompt.NONE
        }
        return HudSnapshot(
            actionState = actionState,
            stealthLevel = stealthLevel,
            detectionProgress = maxAlert,
            speedMps = horizontalSpeed,
            heightMeters = max(0f, playerPos.y),
            isCrouching = crouching,
            isSprinting = actionState == PlayerActionState.RUN,
            isInGrass = inTallGrass,
            isLowCeiling = underLowCeiling,
            shoulderRight = shoulderSide > 0f,
            contextPrompt = prompt,
            isWallLeaning = isWallLeaning,
            canWallLean = nearbyCover != null,
            isCornerPeek = isCornerPeek,
            canCoverDash = isWallLeaning && dashTarget != null && !isCoverDashing,
            isCoverDashing = isCoverDashing,
            coverDashDistMeters = dashTarget?.distance ?: 0f,
            canCornerTurn = isWallLeaning && turnTarget != null && !isCoverDashing,
            cornerTurnRight = cornerTurnSide >= 0f,
            isAimingDustBag = isAimingDustBag,
            dustAimHitEnemy = dustAimHitEnemy,
            dustCooldownFrac = (dustThrowCooldown / DUST_THROW_COOLDOWN).coerceIn(0f, 1f),
            isInDustScreen = inDustScreen
        )
    }

    fun evalCoverDashCurve(t: Float, start: Vec3, control: Vec3, end: Vec3): Vec3 {
        val u = 1f - t
        return Vec3(
            x = u * u * start.x + 2f * u * t * control.x + t * t * end.x,
            y = lerp(start.y, end.y, t),
            z = u * u * start.z + 2f * u * t * control.z + t * t * end.z
        )
    }

    // ---- Main fixed-safe step ----

    fun update(rawDt: Float) {
        val dt = rawDt.coerceIn(0.001f, 0.05f)
        lastFrameDt = dt
        worldTime += dt
        animTime += dt
        if (climbCooldown > 0f) climbCooldown -= dt
        if (wallCoverCooldown > 0f) wallCoverCooldown -= dt
        if (dustThrowCooldown > 0f) dustThrowCooldown = (dustThrowCooldown - dt).coerceAtLeast(0f)
        if (dustThrowAnim > 0f) dustThrowAnim = (dustThrowAnim - dt * 2.2f).coerceAtLeast(0f)
        dustEquipAnim = if (isAimingDustBag) {
            (dustEquipAnim + dt * 4.2f).coerceAtMost(1f)
        } else {
            0f
        }
        if (exitingCoverTimer > 0f) {
            exitingCoverTimer = (exitingCoverTimer - dt).coerceAtLeast(0f)
            if (exitingCoverTimer <= 0f) exitingCoverBlock = null
        }
        landingImpact = (landingImpact - dt * 4.5f).coerceAtLeast(0f)
        if (landingRecoverTimer > 0f) {
            landingRecoverTimer = (landingRecoverTimer - dt).coerceAtLeast(0f)
        }

        // Consume inputs atomically
        val joyX: Float
        val joyY: Float
        val camDx: Float
        val camDy: Float
        val sprintHeld: Boolean
        val crouchReq: Boolean
        val jumpPressed: Boolean
        val coverPressed: Boolean
        val swapShoulder: Boolean
        val recenter: Boolean
        val resetPos: Boolean
        val dustActionPressed: Boolean
        val dustCancelPressed: Boolean
        synchronized(inputLock) {
            joyX = inJoyX
            joyY = inJoyY
            camDx = inCamDeltaX
            camDy = inCamDeltaY
            inCamDeltaX = 0f
            inCamDeltaY = 0f
            sprintHeld = inSprintHeld
            crouchReq = inCrouchRequested
            jumpPressed = inJumpQueued
            inJumpQueued = false
            coverPressed = inCoverToggleQueued
            inCoverToggleQueued = false
            swapShoulder = inShoulderSwapQueued
            inShoulderSwapQueued = false
            recenter = inRecenterQueued
            inRecenterQueued = false
            resetPos = inResetQueued
            inResetQueued = false
            dustActionPressed = inDustActionQueued
            inDustActionQueued = false
            dustCancelPressed = inDustCancelQueued
            inDustCancelQueued = false
            settings = pendingSettings
        }

        if (resetPos) {
            performReset()
        }
        if (swapShoulder) {
            shoulderSide = -shoulderSide
        }

        // Camera orbit from touch drag (drag up = look up, drag down = look down)
        if (abs(camDx) > 0.5f || abs(camDy) > 0.5f) {
            coverCamSettleTimer = 0f
            dustCamSettleTimer = 0f
        }
        val sens = 0.22f * settings.cameraSensitivity
        camYaw = wrapAngleDeg(camYaw - camDx * sens)
        val pitchSign = if (settings.invertY) -1f else 1f
        camPitch = clamp(camPitch + camDy * sens * 0.78f * pitchSign, -22f, 58f)

        if (recenter) {
            camYaw = playerYaw
            camPitch = 14f
            coverCamSettleTimer = 0f
            dustCamSettleTimer = 0f
        }

        // Update crouch state with ceiling clearance & low-cover auto-crouch check
        underLowCeiling = isCeilingBlockingStand(playerPos.x, playerPos.y, playerPos.z)
        val onLowCover = isWallLeaning && activeCoverBlock?.let { isLowCoverBlock(it) } == true
        if (isClimbing || isClimbLeaping || isMantling) {
            crouching = false
        } else if (crouchReq || onLowCover) {
            crouching = true
        } else if (!underLowCeiling) {
            crouching = false
        }

        // If sprinting while crouching in open area, auto-stand & exit cover
        if (sprintHeld && hypot(joyX, joyY) > 0.25f && !underLowCeiling && !isCoverDashing) {
            if (isWallLeaning) exitWallCover()
            if (crouching) {
                synchronized(inputLock) { inCrouchRequested = false }
                crouching = false
            }
        }

        crouchBlend = smoothDamp(crouchBlend, if (crouching) 1f else 0f, 11f, dt)
        currentHeight = lerp(STAND_HEIGHT, CROUCH_HEIGHT, crouchBlend)

        // Check nearby cover face when not climbing/mantling/dashing
        nearbyCover = if (!isClimbing && !isClimbLeaping && !isMantling && !isCoverDashing && grounded && wallCoverCooldown <= 0f) {
            findWallCoverCandidate(maxDist = 0.65f)
        } else null

        if (coverPressed && !isClimbing && !isClimbLeaping && !isMantling && !isCoverDashing) {
            if (isAimingDustBag) {
                // While aiming a dust bomb (in or out of cover), the Fire button throws it!
                throwDustBag()
                isAimingDustBag = false
                dustCamSettleTimer = 0f
            } else if (isWallLeaning) {
                val turnTarget = cornerTurnTarget
                val dashTarget = coverDashTarget
                when {
                    turnTarget != null -> startCoverDash(turnTarget, isCornerWrap = true)
                    dashTarget != null -> startCoverDash(dashTarget, isCornerWrap = false)
                    else -> exitWallCover()
                }
            } else {
                val cand = nearbyCover
                if (cand != null) enterWallCover(cand)
            }
        }

        // Handle dust bag aim / throw / cancel actions
        if (dustCancelPressed) {
            isAimingDustBag = false
            dustCamSettleTimer = 0f
        }
        if (dustActionPressed) {
            if (isClimbing || isClimbLeaping || isMantling || isCoverDashing) {
                isAimingDustBag = false
                dustCamSettleTimer = 0f
            } else if (!isAimingDustBag) {
                if (dustThrowCooldown <= 0f) {
                    isAimingDustBag = true
                    coverCamSettleTimer = 0f
                    dustCamSettleTimer = 0.42f
                    val cFwd = Vec3(sinDeg(camYaw), 0f, cosDeg(camYaw))
                    if (isWallLeaning) {
                        val wallRight = Vec3(-activeCoverNormal.z, 0f, activeCoverNormal.x)
                        // activeCoverNormal points AWAY from cover; -activeCoverNormal points INTO/OVER the cover side.
                        val wallDot = cFwd.x * activeCoverNormal.x + cFwd.z * activeCoverNormal.z
                        if (wallDot < -0.25f) {
                            // Already looking toward the cover side — preserve player's aim angle
                            dustCamTargetYaw = camYaw
                        } else {
                            val peekSign = when {
                                wallCornerSide != 0f -> wallCornerSide
                                (cFwd.x * wallRight.x + cFwd.z * wallRight.z) >= 0f -> 1f
                                else -> -1f
                            }
                            val isLow = activeCoverBlock?.let { isLowCoverBlock(it) } == true
                            val targetDirX: Float
                            val targetDirZ: Float
                            if (isLow) {
                                targetDirX = -activeCoverNormal.x
                                targetDirZ = -activeCoverNormal.z
                            } else {
                                val cornerBias = if (wallCornerSide != 0f) 0.52f else 0.66f
                                val coverBias = if (wallCornerSide != 0f) 0.85f else 0.75f
                                targetDirX = -activeCoverNormal.x * coverBias + wallRight.x * (peekSign * cornerBias)
                                targetDirZ = -activeCoverNormal.z * coverBias + wallRight.z * (peekSign * cornerBias)
                            }
                            dustCamTargetYaw = yawFromDir(targetDirX, targetDirZ)
                        }
                    } else {
                        dustCamTargetYaw = camYaw
                    }
                }
            } else {
                // While aiming, tapping the Dust button ALWAYS cancels throw state cleanly
                isAimingDustBag = false
                dustCamSettleTimer = 0f
            }
        }
        if (isClimbing || isClimbLeaping || isMantling || isCoverDashing) {
            isAimingDustBag = false
            dustCamSettleTimer = 0f
        }

        // Smooth tactical camera assists on cover entry or dust-aim toggle (immediately aborted on manual drag)
        if (isAimingDustBag && dustCamSettleTimer > 0f) {
            dustCamSettleTimer = (dustCamSettleTimer - dt).coerceAtLeast(0f)
            if (isWallLeaning) {
                camYaw = wrapAngleDeg(lerpAngleDeg(camYaw, dustCamTargetYaw, (8.5f * dt).coerceIn(0f, 1f)))
            }
            if (camPitch < 7f || camPitch > 28f) {
                camPitch = smoothDamp(camPitch, 15.5f, 7.5f, dt)
            }
        } else if (isWallLeaning && !isAimingDustBag && coverCamSettleTimer > 0f) {
            coverCamSettleTimer = (coverCamSettleTimer - dt).coerceAtLeast(0f)
            camYaw = wrapAngleDeg(lerpAngleDeg(camYaw, coverCamTargetYaw, (7.5f * dt).coerceIn(0f, 1f)))
            if (camPitch < 17f) {
                camPitch = smoothDamp(camPitch, 20.5f, 6.5f, dt)
            }
        }

        // Update movement states
        if (!isClimbing) {
            climbStrafeDir = 0f
            isHangingOnLedge = false
            climbSnapTimer = 0f
        }
        when {
            isCoverDashing -> updateCoverDash(dt)
            isMantling -> updateMantle(dt)
            isClimbLeaping -> updateClimbLeap(dt)
            isClimbing -> updateClimbing(dt, joyX, joyY, jumpPressed)
            isWallLeaning -> updateWallLean(dt, joyX, joyY, jumpPressed)
            else -> updateGroundAndAir(dt, joyX, joyY, sprintHeld, jumpPressed)
        }

        if (actionState == PlayerActionState.IDLE && !isAimingDustBag && dustThrowAnim <= 0.01f && !isClimbLeaping) {
            idleTime += dt
        } else {
            idleTime = 0f
        }

        // Face player toward camera when aiming dust bag (outside wall-lean so back stays pressed to wall)
        if (isAimingDustBag && !isWallLeaning && !isClimbing && !isClimbLeaping && !isMantling && !isCoverDashing) {
            playerYaw = wrapAngleDeg(lerpAngleDeg(playerYaw, camYaw, (16f * dt).coerceIn(0f, 1f)))
        }

        // Keep cover-dash and corner-turn targets strictly empty when not actively peeking or while aiming dust
        if (!isWallLeaning || isCoverDashing || isAimingDustBag) {
            coverDashTarget = null
            reachableDashTargetsBuf.clear()
            cornerTurnTarget = null
            cornerTurnSide = 0f
        }

        // Gentle camera auto-follow behind strafing movement when not manually orbiting
        if (settings.gentleCameraFollow && abs(camDx) < 0.05f && !isClimbing && !isClimbLeaping && !isMantling && !isWallLeaning && !isCoverDashing && !isAimingDustBag) {
            val joyMag = hypot(joyX, joyY)
            if (joyMag > 0.3f && abs(joyX) > 0.35f) {
                val followStrength = if (actionState == PlayerActionState.RUN) 1.6f else 0.7f
                camYaw = wrapAngleDeg(lerpAngleDeg(camYaw, playerYaw, (followStrength * dt * abs(joyX)).coerceIn(0f, 0.25f)))
            }
        }

        inTallGrass = false

        // Update dust bag projectiles, spherical dust clouds & curved aim arc
        updateDustProjectilesAndClouds(dt)
        if (isAimingDustBag) {
            computeDustAimArc()
        } else {
            dustCoverThrowSide = 0f
            if (dustAimCount > 0 || dustAimHasHit || dustAimAssistedGuard != null) {
                dustAimCount = 0
                dustAimHasHit = false
                dustAimHitEnemy = false
                dustAimAssistedGuard = null
            }
        }

        // Update footstep ripples
        updateRipples(dt)

        // Update practice sentinel dummy & stealth detection
        updateGuardsAndStealth(dt)

        // Probe forward chest clearance so leaned-forward head/hood/hands tuck cleanly near walls
        wallFrontClearance = computeFrontWallClearance(dt)

        // Update over-the-shoulder camera
        updateCamera(dt)
    }

    private fun performReset() {
        playerPos = LevelData.PLAYER_SPAWN
        playerVel = Vec3()
        playerYaw = LevelData.PLAYER_SPAWN_YAW
        camYaw = LevelData.PLAYER_SPAWN_YAW
        camPitch = 14f
        grounded = true
        crouching = false
        crouchBlend = 0f
        isClimbing = false
        isClimbLeaping = false
        climbLeapProgress = 0f
        climbLeapTimer = 0f
        climbLeapBlock = null
        climbLeapFace = null
        climbStrafeDir = 0f
        isHangingOnLedge = false
        ledgeShimmyCycle = 0f
        fallElapsed = 0f
        landingRecoverTimer = 0f
        landingRecoverIntensity = 0f
        climbSnapTimer = 0f
        idleTime = 0f
        isMantling = false
        isWallLeaning = false
        isCoverDashing = false
        coverDashTarget = null
        reachableDashTargetsBuf.clear()
        activeDashTarget = null
        dashTimer = 0f
        dashProgress = 0f
        activeDashDistance = 1.5f
        isCornerPeek = false
        wallCornerSide = 0f
        activeClimbBlock = null
        activeClimbFace = null
        activeCoverBlock = null
        activeCoverFace = null
        autoCrouchedForCover = false
        exitingCoverBlock = null
        exitingCoverTimer = 0f
        wallFrontClearance = 1f
        mantleProgress = 0f
        isAimingDustBag = false
        dustAimCount = 0
        dustAimHasHit = false
        dustAimHitEnemy = false
        dustAimAssistedGuard = null
        dustEquipAnim = 0f
        dustThrowAnim = 0f
        dustThrowCrouched = false
        dustThrowCooldown = 0f
        dustCoverThrowSide = 0f
        coverCamSettleTimer = 0f
        dustCamSettleTimer = 0f
        inDustScreen = false
        dustProjectiles.clear()
        dustClouds.clear()
        smoothedCamClipDist = CAM_BASE_DIST
        synchronized(inputLock) { inCrouchRequested = false }
        guards.forEach { g ->
            val start = g.def.waypoints.first()
            g.pos = start
            g.waypointIndex = if (g.def.waypoints.size > 1) 1 else 0
            g.alertLevel = 0f
            g.seesPlayer = false
            g.stunTimer = 0f
        }
        ripples.clear()
    }

    private fun isLowCoverBlock(block: WorldBlock): Boolean {
        return block.material == BlockMaterial.LOW_COVER || (block.bounds.maxY - playerPos.y) < STAND_HEIGHT
    }

    private fun enterWallCover(candidate: ClimbCandidate) {
        isWallLeaning = true
        grounded = true
        activeCoverBlock = candidate.block
        activeCoverFace = candidate.face
        activeCoverNormal = candidate.normal
        if (isLowCoverBlock(candidate.block) && !crouching) {
            autoCrouchedForCover = true
            crouching = true
        } else {
            autoCrouchedForCover = false
        }
        playerVel = Vec3()
        val b = candidate.block.bounds
        val backOff = COVER_BACK_OFF
        val marginX = min(PLAYER_RADIUS, max(0.02f, b.sizeX * 0.5f - 0.02f))
        val marginZ = min(PLAYER_RADIUS, max(0.02f, b.sizeZ * 0.5f - 0.02f))
        var px = when (candidate.face) {
            ClimbFace.WEST -> b.minX - backOff
            ClimbFace.EAST -> b.maxX + backOff
            else -> clamp(playerPos.x, b.minX + marginX, b.maxX - marginX)
        }
        var pz = when (candidate.face) {
            ClimbFace.NORTH -> b.minZ - backOff
            ClimbFace.SOUTH -> b.maxZ + backOff
            else -> clamp(playerPos.z, b.minZ + marginZ, b.maxZ - marginZ)
        }
        resolveHorizontalCollisionsInto(
            px, playerPos.y, pz,
            outXZ = tmpXZ,
            ignoreBlock = candidate.block,
            arenaBoundRadius = COVER_BACK_OFF
        )
        px = tmpXZ[0]
        pz = tmpXZ[1]
        // Enforce perpendicular stand-off on cover wall so back/hood never clip in
        when (candidate.face) {
            ClimbFace.WEST -> px = min(px, b.minX - backOff)
            ClimbFace.EAST -> px = max(px, b.maxX + backOff)
            ClimbFace.NORTH -> pz = min(pz, b.minZ - backOff)
            ClimbFace.SOUTH -> pz = max(pz, b.maxZ + backOff)
        }
        val bound = LevelData.ARENA_HALF_SIZE - 0.5f - COVER_BACK_OFF
        px = clamp(px, -bound, bound)
        pz = clamp(pz, -bound, bound)
        playerPos = Vec3(px, playerPos.y, pz)
        playerYaw = yawFromDir(activeCoverNormal.x, activeCoverNormal.z)
        actionState = if (crouching) PlayerActionState.WALL_LEAN_CROUCH else PlayerActionState.WALL_LEAN

        // Keep camera steady on short cover so the player keeps looking cleanly over the low wall;
        // only gently angle away from flat tall walls when staring directly into brick.
        val isLow = isLowCoverBlock(candidate.block)
        val camFwd = Vec3(sinDeg(camYaw), 0f, cosDeg(camYaw))
        val wallDot = camFwd.x * activeCoverNormal.x + camFwd.z * activeCoverNormal.z
        if (!isLow && wallDot < -0.22f) {
            val wallRight = Vec3(-activeCoverNormal.z, 0f, activeCoverNormal.x)
            val sideSign = if ((camFwd.x * wallRight.x + camFwd.z * wallRight.z) >= 0f) 1f else -1f
            val tx = activeCoverNormal.x * 0.56f + wallRight.x * (sideSign * 0.83f)
            val tz = activeCoverNormal.z * 0.56f + wallRight.z * (sideSign * 0.83f)
            coverCamTargetYaw = yawFromDir(tx, tz)
            coverCamSettleTimer = 0.45f
        } else {
            coverCamTargetYaw = camYaw
            coverCamSettleTimer = 0f
        }
    }

    private fun exitWallCover() {
        exitingCoverBlock = activeCoverBlock
        exitingCoverTimer = 0.16f
        isWallLeaning = false
        isCornerPeek = false
        wallCornerSide = 0f
        coverDashTarget = null
        reachableDashTargetsBuf.clear()
        cornerTurnTarget = null
        cornerTurnSide = 0f
        activeCoverBlock = null
        activeCoverFace = null
        wallCoverCooldown = 0.28f
        coverCamSettleTimer = 0f
        dustCoverThrowSide = 0f
        if (autoCrouchedForCover) {
            autoCrouchedForCover = false
            val manualCrouch = synchronized(inputLock) { inCrouchRequested }
            if (!manualCrouch && !underLowCeiling) {
                crouching = false
            }
        }
    }

    private fun startCoverDash(target: CoverDashTarget, isCornerWrap: Boolean = false) {
        isWallLeaning = false
        isCornerPeek = false
        coverDashTarget = null
        reachableDashTargetsBuf.clear()
        cornerTurnTarget = null
        cornerTurnSide = 0f
        coverCamSettleTimer = 0f
        activeDashTarget = target
        isCoverDashing = true
        dashStartPos = playerPos
        dashControlPos = target.controlPos
        dashEndPos = target.landPos
        dashTimer = 0f
        dashProgress = 0f
        activeDashDistance = target.distance
        dashDuration = if (isCornerWrap) {
            0.38f
        } else {
            clamp(target.distance / 4.2f, 0.52f, 1.15f)
        }
        dashIsLow = crouching || isLowCoverBlock(target.block)
        if (dashIsLow) crouching = true
        activeCoverBlock = null
        activeCoverFace = null
        playerVel = Vec3()
        spawnRipple(playerPos.x, playerPos.y + 0.03f, playerPos.z, if (isCornerWrap) 0.9f else 1.5f, loud = false)
        actionState = PlayerActionState.COVER_DASH
    }

    private fun updateCoverDash(dt: Float) {
        val target = activeDashTarget
        if (target == null) {
            isCoverDashing = false
            return
        }
        dashTimer += dt
        val rawT = (dashTimer / dashDuration).coerceIn(0f, 1f)
        dashProgress = rawT
        // Smooth ease-in-out athletic dash curve
        val smoothT = rawT * rawT * (3f - 2f * rawT)
        val prevPos = playerPos
        val nextPos = evalCoverDashCurve(smoothT, dashStartPos, dashControlPos, dashEndPos)
        playerPos = Vec3(nextPos.x, prevPos.y, nextPos.z)
        horizontalSpeed = if (dt > 1e-4f) hypot(nextPos.x - prevPos.x, nextPos.z - prevPos.z) / dt else 0f

        // Face forward along travel tangent, then whip back cleanly onto destination cover normal near arrival
        val dx = nextPos.x - prevPos.x
        val dz = nextPos.z - prevPos.z
        val targetYaw = if (rawT < 0.78f && hypot(dx, dz) > 0.005f) {
            yawFromDir(dx, dz)
        } else {
            yawFromDir(target.normal.x, target.normal.z)
        }
        playerYaw = wrapAngleDeg(lerpAngleDeg(playerYaw, targetYaw, (34f * dt).coerceIn(0f, 1f)))
        actionState = PlayerActionState.COVER_DASH

        if (rawT >= 1f) {
            isCoverDashing = false
            activeDashTarget = null
            dashProgress = 0f
            playerPos = dashEndPos
            // Respect manual crouch preference vs low/tall destination obstacle height
            val manualCrouch = synchronized(inputLock) { inCrouchRequested }
            if (isLowCoverBlock(target.block)) {
                if (!manualCrouch) autoCrouchedForCover = true
                crouching = true
            } else {
                autoCrouchedForCover = false
                crouching = manualCrouch || underLowCeiling
            }
            enterWallCover(
                ClimbCandidate(
                    block = target.block,
                    face = target.face,
                    normal = target.normal,
                    wallCoord = target.wallCoord,
                    distToWall = COVER_BACK_OFF
                )
            )
            spawnRipple(playerPos.x, playerPos.y + 0.03f, playerPos.z, 1.15f, loud = false)
        }
    }

    private fun findCoverDashTarget(sourceBlock: WorldBlock): CoverDashTarget? {
        val camFwd = Vec3(sinDeg(camYaw), 0f, cosDeg(camYaw))
        val wallRight = Vec3(-activeCoverNormal.z, 0f, activeCoverNormal.x)
        val prevLocked = coverDashTarget
        // Slight outward departure anchor so mid-wall or near-edge dashes never self-clip
        val cornerOut = Vec3(
            activeCoverNormal.x * 0.36f + wallRight.x * (wallCornerSide * 0.24f),
            0f,
            activeCoverNormal.z * 0.36f + wallRight.z * (wallCornerSide * 0.24f)
        )
        val probeOrigin = Vec3(
            playerPos.x + cornerOut.x,
            playerPos.y + 0.55f,
            playerPos.z + cornerOut.z
        )

        dashCandidatesBuf.clear()
        var best: CoverDashTarget? = null
        var bestScore = Float.NEGATIVE_INFINITY

        // Reject any face that belongs to the same continuous coplanar wall as sourceBlock
        // (e.g., mid_ruin_rubble <-> mid_ruin_e <-> mid_ruin_c, hall_south_w <-> hall_south_e).
        val activeFace = activeCoverFace
        val sameWallFlags = BooleanArray(LevelData.blocks.size)
        if (activeFace != null) {
            val srcIdx = LevelData.blocks.indexOf(sourceBlock)
            if (srcIdx >= 0) {
                sameWallFlags[srcIdx] = true
                var changed = true
                while (changed) {
                    changed = false
                    for (i in LevelData.blocks.indices) {
                        if (!sameWallFlags[i]) continue
                        val a = LevelData.blocks[i]
                        if (!a.allowWallCover) continue
                        val ab = a.bounds
                        val aPlane = when (activeFace) {
                            ClimbFace.SOUTH -> ab.maxZ
                            ClimbFace.NORTH -> ab.minZ
                            ClimbFace.EAST -> ab.maxX
                            ClimbFace.WEST -> ab.minX
                        }
                        for (j in LevelData.blocks.indices) {
                            if (sameWallFlags[j]) continue
                            val bObj = LevelData.blocks[j]
                            if (!bObj.allowWallCover) continue
                            val bb = bObj.bounds
                            if (bb.maxY - playerPos.y < 0.85f || bb.minY > playerPos.y + 0.15f) continue
                            val bPlane = when (activeFace) {
                                ClimbFace.SOUTH -> bb.maxZ
                                ClimbFace.NORTH -> bb.minZ
                                ClimbFace.EAST -> bb.maxX
                                ClimbFace.WEST -> bb.minX
                            }
                            if (abs(aPlane - bPlane) > 0.42f) continue
                            val touchesAlongWall = when (activeFace) {
                                ClimbFace.NORTH, ClimbFace.SOUTH ->
                                    bb.minX <= ab.maxX + 0.25f && bb.maxX >= ab.minX - 0.25f
                                ClimbFace.EAST, ClimbFace.WEST ->
                                    bb.minZ <= ab.maxZ + 0.25f && bb.maxZ >= ab.minZ - 0.25f
                            }
                            if (touchesAlongWall) {
                                sameWallFlags[j] = true
                                changed = true
                            }
                        }
                    }
                }
            }
        }

        for (bi in LevelData.blocks.indices) {
            val block = LevelData.blocks[bi]
            if (!block.allowWallCover || block === sourceBlock) continue
            val b = block.bounds
            // Same horizontal floor tier and tall enough for at least crouched cover
            if (b.maxY - playerPos.y < 0.85f || b.minY > playerPos.y + 0.15f) continue

            for (fi in allClimbFaces.indices) {
                val face = allClimbFaces[fi]
                // Never dash onto the same face of a connected/coplanar segment of the current cover wall
                if (activeFace != null && face == activeFace && sameWallFlags[bi]) continue
                val sb = sourceBlock.bounds
                val directlyAttached = b.minX <= sb.maxX + 0.12f && b.maxX >= sb.minX - 0.12f &&
                    b.minZ <= sb.maxZ + 0.12f && b.maxZ >= sb.minZ - 0.12f
                val span = when (face) {
                    ClimbFace.NORTH, ClimbFace.SOUTH -> b.sizeX
                    ClimbFace.EAST, ClimbFace.WEST -> b.sizeZ
                }
                val edgeMargin = min(PLAYER_RADIUS + 0.04f, max(0.05f, span * 0.5f - 0.05f))
                val normal: Vec3
                val wallCoord: Float
                val anchorCount: Int
                when (face) {
                    ClimbFace.SOUTH -> {
                        normal = Vec3(0f, 0f, 1f)
                        wallCoord = b.maxZ
                        val az = b.maxZ + COVER_BACK_OFF
                        if (span <= 1.6f) {
                            dashAnchorX[0] = b.centerX; dashAnchorZ[0] = az
                            anchorCount = 1
                        } else {
                            dashAnchorX[0] = b.minX + edgeMargin; dashAnchorZ[0] = az
                            dashAnchorX[1] = b.maxX - edgeMargin; dashAnchorZ[1] = az
                            anchorCount = 2
                        }
                    }
                    ClimbFace.NORTH -> {
                        normal = Vec3(0f, 0f, -1f)
                        wallCoord = b.minZ
                        val az = b.minZ - COVER_BACK_OFF
                        if (span <= 1.6f) {
                            dashAnchorX[0] = b.centerX; dashAnchorZ[0] = az
                            anchorCount = 1
                        } else {
                            dashAnchorX[0] = b.minX + edgeMargin; dashAnchorZ[0] = az
                            dashAnchorX[1] = b.maxX - edgeMargin; dashAnchorZ[1] = az
                            anchorCount = 2
                        }
                    }
                    ClimbFace.EAST -> {
                        normal = Vec3(1f, 0f, 0f)
                        wallCoord = b.maxX
                        val ax = b.maxX + COVER_BACK_OFF
                        if (span <= 1.6f) {
                            dashAnchorX[0] = ax; dashAnchorZ[0] = b.centerZ
                            anchorCount = 1
                        } else {
                            dashAnchorX[0] = ax; dashAnchorZ[0] = b.minZ + edgeMargin
                            dashAnchorX[1] = ax; dashAnchorZ[1] = b.maxZ - edgeMargin
                            anchorCount = 2
                        }
                    }
                    ClimbFace.WEST -> {
                        normal = Vec3(-1f, 0f, 0f)
                        wallCoord = b.minX
                        val ax = b.minX - COVER_BACK_OFF
                        if (span <= 1.6f) {
                            dashAnchorX[0] = ax; dashAnchorZ[0] = b.centerZ
                            anchorCount = 1
                        } else {
                            dashAnchorX[0] = ax; dashAnchorZ[0] = b.minZ + edgeMargin
                            dashAnchorX[1] = ax; dashAnchorZ[1] = b.maxZ - edgeMargin
                            anchorCount = 2
                        }
                    }
                }

                for (ai in 0 until anchorCount) {
                    val ax = dashAnchorX[ai]
                    val az = dashAnchorZ[ai]
                    val toX = ax - playerPos.x
                    val toZ = az - playerPos.z
                    val dist = hypot(toX, toZ)
                    if (dist < COVER_DASH_MIN_DIST || dist > COVER_DASH_MAX_DIST) continue
                    if (directlyAttached && activeFace != null && face == activeFace && dist < 1.35f) continue

                    // Verify anchor point isn't wedged inside another obstacle or past courtyard walls
                    resolveHorizontalCollisionsInto(
                        ax, playerPos.y, az,
                        outXZ = tmpXZ,
                        ignoreBlock = block,
                        radius = COVER_BACK_OFF,
                        includeGuards = false,
                        arenaBoundRadius = COVER_BACK_OFF
                    )
                    if (hypot(tmpXZ[0] - ax, tmpXZ[1] - az) > 0.14f) continue

                    // Build curved Bezier control point clearing the departure corner smoothly
                    val midX = (playerPos.x + ax) * 0.5f + activeCoverNormal.x * 0.40f + wallRight.x * (wallCornerSide * 0.22f)
                    val midZ = (playerPos.z + az) * 0.5f + activeCoverNormal.z * 0.40f + wallRight.z * (wallCornerSide * 0.22f)
                    resolveHorizontalCollisionsInto(
                        midX, playerPos.y, midZ,
                        outXZ = tmpXZ2,
                        ignoreBlock = null,
                        radius = COVER_BACK_OFF + 0.08f,
                        includeGuards = false,
                        arenaBoundRadius = COVER_BACK_OFF
                    )
                    val cx = tmpXZ2[0]
                    val cz = tmpXZ2[1]

                    // Ensure both halves of the dash arc are unobstructed (rejects hidden far sides of walls!)
                    val pyProbe = playerPos.y + 0.55f
                    val lx = ax + normal.x * 0.12f
                    val lz = az + normal.z * 0.12f
                    val straightClear = isDashSegmentClearRaw(probeOrigin.x, probeOrigin.y, probeOrigin.z, lx, pyProbe, lz, sourceBlock)
                    val curvedClear = isDashSegmentClearRaw(probeOrigin.x, probeOrigin.y, probeOrigin.z, cx, pyProbe, cz, sourceBlock) &&
                        isDashSegmentClearRaw(cx, pyProbe, cz, lx, pyProbe, lz, sourceBlock)
                    if (!straightClear && !curvedClear) continue

                    val candidate = CoverDashTarget(
                        block = block,
                        face = face,
                        normal = normal,
                        wallCoord = wallCoord,
                        landPos = Vec3(ax, playerPos.y, az),
                        controlPos = Vec3(cx, playerPos.y, cz),
                        distance = dist
                    )
                    dashCandidatesBuf.add(candidate)

                    // Score aim primarily from the actual over-the-shoulder camera center ray (crosshair!)
                    val invD = 1f / dist
                    val playerDirX = toX * invD
                    val playerDirZ = toZ * invD
                    val playerAimDot = playerDirX * camFwd.x + playerDirZ * camFwd.z

                    val camToX = ax - camPos.x
                    val camToZ = az - camPos.z
                    val camDist = hypot(camToX, camToZ).coerceAtLeast(0.01f)
                    val camCrosshairDot = (camToX * camFwd.x + camToZ * camFwd.z) / camDist

                    val isPrevLocked = prevLocked != null &&
                        prevLocked.block === block &&
                        prevLocked.face == face &&
                        hypot(prevLocked.landPos.x - ax, prevLocked.landPos.z - az) < 0.18f

                    // Reject targets behind the player or far outside the camera view cone
                    val minPlayerDot = if (isPrevLocked) 0.05f else 0.12f
                    val minCrosshairDot = if (isPrevLocked) COVER_DASH_STICKY_DOT else COVER_DASH_MIN_AIM_DOT
                    if (camCrosshairDot < minCrosshairDot || playerAimDot < minPlayerDot) continue

                    // Prioritize interior courtyard obstacles and surfaces parallel to current cover wall
                    val isInterior = !block.id.startsWith("wall_")
                    val isParallel = abs(normal.x * activeCoverNormal.x + normal.z * activeCoverNormal.z) > 0.85f
                    val interiorBonus = if (isInterior) 0.70f else 0f
                    val parallelBonus = if (isParallel) 0.60f else 0f

                    // Strong alignment to crosshair + parallel/interior priority + sticky hysteresis
                    val stickyBonus = if (isPrevLocked) 0.34f else 0f
                    val score = camCrosshairDot * 3.8f + playerAimDot * 1.15f - dist * 0.14f +
                        interiorBonus + parallelBonus + stickyBonus
                    if (score > bestScore) {
                        bestScore = score
                        best = candidate
                    }
                }
            }
        }
        // Keep up to 3 closest reachable alternative cover edges (preferring interior & parallel faces) without allocations
        reachableDashTargetsBuf.clear()
        for (i in dashCandidatesBuf.indices) {
            val cand = dashCandidatesBuf[i]
            if (cand === best) continue
            var insertIdx = reachableDashTargetsBuf.size
            for (j in reachableDashTargetsBuf.indices) {
                val other = reachableDashTargetsBuf[j]
                val candInterior = !cand.block.id.startsWith("wall_")
                val otherInterior = !other.block.id.startsWith("wall_")
                if (candInterior != otherInterior) {
                    if (candInterior) { insertIdx = j; break }
                } else {
                    val candPar = abs(cand.normal.x * activeCoverNormal.x + cand.normal.z * activeCoverNormal.z) > 0.85f
                    val otherPar = abs(other.normal.x * activeCoverNormal.x + other.normal.z * activeCoverNormal.z) > 0.85f
                    if (candPar != otherPar) {
                        if (candPar) { insertIdx = j; break }
                    } else if (cand.distance < other.distance) {
                        insertIdx = j; break
                    }
                }
            }
            if (insertIdx < 3) {
                reachableDashTargetsBuf.add(insertIdx, cand)
                if (reachableDashTargetsBuf.size > 3) {
                    reachableDashTargetsBuf.removeAt(3)
                }
            }
        }
        return best
    }

    private fun isDashSegmentClearRaw(
        fx: Float, fy: Float, fz: Float,
        tx: Float, ty: Float, tz: Float,
        ignoreBlock: WorldBlock
    ): Boolean {
        val dx = tx - fx
        val dy = ty - fy
        val dz = tz - fz
        val dist = kotlin.math.sqrt(dx * dx + dy * dy + dz * dz)
        if (dist < 0.08f) return true
        val inv = 1f / dist
        val rx = dx * inv
        val ry = dy * inv
        val rz = dz * inv
        for (bi in LevelData.blocks.indices) {
            val block = LevelData.blocks[bi]
            if (block === ignoreBlock) continue
            val hit = block.bounds.rayIntersectF(fx, fy, fz, rx, ry, rz, dist - 0.12f)
            if (hit > 0.08f) return false
        }
        return true
    }



    private fun updateWallLean(dt: Float, joyX: Float, joyY: Float, jumpPressed: Boolean) {
        val block = activeCoverBlock
        val face = activeCoverFace
        if (block == null || face == null) {
            exitWallCover()
            return
        }

        // Convert camera-relative joystick input into wall-tangent slide & pull-away check
        val camFwd = Vec3(sinDeg(camYaw), 0f, cosDeg(camYaw))
        val camRight = Vec3(-cosDeg(camYaw), 0f, sinDeg(camYaw))
        val moveVec = camFwd * joyY + camRight * joyX
        val joyMag = moveVec.lengthXZ()

        // Pulling away from the wall along the outward normal exits cover cleanly
        val pullOutDot = moveVec.x * activeCoverNormal.x + moveVec.z * activeCoverNormal.z
        if (jumpPressed || (joyMag > 0.55f && pullOutDot > 0.58f)) {
            exitWallCover()
            if (jumpPressed) {
                playerVel = Vec3(activeCoverNormal.x * 2.2f, JUMP_VEL * 0.85f, activeCoverNormal.z * 2.2f)
                grounded = false
            }
            return
        }

        // Right vector when facing OUTWARD from the wall (back against wall):
        // out × up = (nx, 0, nz) × (0, 1, 0) = (-nz, 0, nx)
        val wallRight = Vec3(-activeCoverNormal.z, 0f, activeCoverNormal.x)
        val slideInput = moveVec.x * wallRight.x + moveVec.z * wallRight.z
        val slideSpeed = (if (crouching) 1.05f else 1.38f) * clamp(slideInput, -1f, 1f)

        var nx = playerPos.x + wallRight.x * slideSpeed * dt
        var nz = playerPos.z + wallRight.z * slideSpeed * dt

        val b = block.bounds
        val marginX = min(PLAYER_RADIUS + 0.02f, max(0.02f, b.sizeX * 0.5f - 0.02f))
        val marginZ = min(PLAYER_RADIUS + 0.02f, max(0.02f, b.sizeZ * 0.5f - 0.02f))
        var distToLeft = 9f
        var distToRight = 9f
        when (face) {
            ClimbFace.NORTH, ClimbFace.SOUTH -> {
                nx = clamp(nx, b.minX + marginX, b.maxX - marginX)
                val dMin = nx - b.minX
                val dMax = b.maxX - nx
                if (wallRight.x > 0f) { distToRight = dMax; distToLeft = dMin }
                else { distToRight = dMin; distToLeft = dMax }
            }
            ClimbFace.WEST, ClimbFace.EAST -> {
                nz = clamp(nz, b.minZ + marginZ, b.maxZ - marginZ)
                val dMin = nz - b.minZ
                val dMax = b.maxZ - nz
                if (wallRight.z > 0f) { distToRight = dMax; distToLeft = dMin }
                else { distToRight = dMin; distToLeft = dMax }
            }
        }

        // Prevent sliding sideways into adjacent walls, crates, pillars, or braziers
        resolveHorizontalCollisionsInto(
            nx, playerPos.y, nz,
            outXZ = tmpXZ,
            ignoreBlock = block,
            arenaBoundRadius = COVER_BACK_OFF
        )
        nx = tmpXZ[0]
        nz = tmpXZ[1]
        // Re-lock perpendicular distance to cover face for buttery drift-free sliding
        when (face) {
            ClimbFace.WEST -> nx = min(nx, b.minX - COVER_BACK_OFF)
            ClimbFace.EAST -> nx = max(nx, b.maxX + COVER_BACK_OFF)
            ClimbFace.NORTH -> nz = min(nz, b.minZ - COVER_BACK_OFF)
            ClimbFace.SOUTH -> nz = max(nz, b.maxZ + COVER_BACK_OFF)
        }
        val bound = LevelData.ARENA_HALF_SIZE - 0.5f - COVER_BACK_OFF
        nx = clamp(nx, -bound, bound)
        nz = clamp(nz, -bound, bound)

        val actualDx = nx - playerPos.x
        val actualDz = nz - playerPos.z
        val actualSignedSlide = if (dt > 1e-4f) (actualDx * wallRight.x + actualDz * wallRight.z) / dt else 0f
        val actualSlideSpeed = abs(actualSignedSlide)

        if (actualSlideSpeed > 0.12f) {
            wallSlideDir = if (actualSignedSlide > 0f) 1f else -1f
            wallSlideCycle += dt * actualSlideSpeed * 9.45f
        }

        // Edge detection tightly anchored to the actual stopping margin of the obstacle
        val edgeLimit = when (face) {
            ClimbFace.NORTH, ClimbFace.SOUTH -> marginX
            ClimbFace.WEST, ClimbFace.EAST -> marginZ
        }
        val atLeftEdge = distToLeft <= edgeLimit + 0.12f
        val atRightEdge = distToRight <= edgeLimit + 0.12f
        val atVeryLeftEdge = distToLeft <= edgeLimit + 0.05f
        val atVeryRightEdge = distToRight <= edgeLimit + 0.05f
        isCornerPeek = atLeftEdge || atRightEdge
        wallCornerSide = when {
            atRightEdge && atLeftEdge -> if (distToRight <= distToLeft) 1f else -1f
            atRightEdge -> 1f
            atLeftEdge -> -1f
            else -> 0f
        }

        if (isLowCoverBlock(block)) {
            crouching = true
        }
        playerPos = Vec3(nx, playerPos.y, nz)
        horizontalSpeed = actualSlideSpeed
        playerYaw = wrapAngleDeg(lerpAngleDeg(playerYaw, yawFromDir(activeCoverNormal.x, activeCoverNormal.z), (14f * dt).coerceIn(0f, 1f)))
        actionState = if (crouching) PlayerActionState.WALL_LEAN_CROUCH else PlayerActionState.WALL_LEAN

        // Stop cover-dash aiming completely while in cover dust-throw state
        if (isAimingDustBag) {
            cornerTurnTarget = null
            cornerTurnSide = 0f
            coverDashTarget = null
            reachableDashTargetsBuf.clear()
            return
        }

        // When at the VERY edge AND still pushing toward that edge, switch button to TURN corner & hide dash aim
        val pushingRightAtEdge = atVeryRightEdge && slideInput > 0.25f
        val pushingLeftAtEdge = atVeryLeftEdge && slideInput < -0.25f
        val desiredTurnSide = when {
            pushingRightAtEdge -> 1f
            pushingLeftAtEdge -> -1f
            else -> 0f
        }
        val turnTarget = if (desiredTurnSide != 0f) findCornerTurnTarget(block, face, desiredTurnSide) else null
        if (turnTarget != null) {
            cornerTurnTarget = turnTarget
            cornerTurnSide = desiredTurnSide
            coverDashTarget = null
            reachableDashTargetsBuf.clear()
        } else {
            cornerTurnTarget = null
            cornerTurnSide = 0f
            val faceSpan = when (face) {
                ClimbFace.NORTH, ClimbFace.SOUTH -> b.sizeX
                ClimbFace.WEST, ClimbFace.EAST -> b.sizeZ
            }
            val canSearchDash = isCornerPeek ||
                distToLeft <= edgeLimit + 0.68f ||
                distToRight <= edgeLimit + 0.68f ||
                faceSpan <= 2.6f
            if (canSearchDash) {
                coverDashTarget = findCoverDashTarget(block)
            } else {
                coverDashTarget = null
                reachableDashTargetsBuf.clear()
            }
        }
    }

    private fun findCornerTurnTarget(block: WorldBlock, currentFace: ClimbFace, turnSide: Float): CoverDashTarget? {
        val b = block.bounds
        val wallRight = Vec3(-activeCoverNormal.z, 0f, activeCoverNormal.x)
        val nextNormal = Vec3(wallRight.x * turnSide, 0f, wallRight.z * turnSide)
        val nextFace = when {
            nextNormal.z > 0.5f -> ClimbFace.SOUTH
            nextNormal.z < -0.5f -> ClimbFace.NORTH
            nextNormal.x > 0.5f -> ClimbFace.EAST
            else -> ClimbFace.WEST
        }
        val mX = min(PLAYER_RADIUS + 0.02f, max(0.02f, b.sizeX * 0.5f - 0.02f))
        val mZ = min(PLAYER_RADIUS + 0.02f, max(0.02f, b.sizeZ * 0.5f - 0.02f))
        val nextWallCoord: Float
        val landX: Float
        val landZ: Float
        when (nextFace) {
            ClimbFace.WEST -> {
                nextWallCoord = b.minX
                landX = b.minX - COVER_BACK_OFF
                landZ = clamp(playerPos.z, b.minZ + mZ, b.maxZ - mZ)
            }
            ClimbFace.EAST -> {
                nextWallCoord = b.maxX
                landX = b.maxX + COVER_BACK_OFF
                landZ = clamp(playerPos.z, b.minZ + mZ, b.maxZ - mZ)
            }
            ClimbFace.NORTH -> {
                nextWallCoord = b.minZ
                landX = clamp(playerPos.x, b.minX + mX, b.maxX - mX)
                landZ = b.minZ - COVER_BACK_OFF
            }
            ClimbFace.SOUTH -> {
                nextWallCoord = b.maxZ
                landX = clamp(playerPos.x, b.minX + mX, b.maxX - mX)
                landZ = b.maxZ + COVER_BACK_OFF
            }
        }

        // Verify adjacent side landing spot is clear of neighboring walls/crates & perimeter bounds
        resolveHorizontalCollisionsInto(
            landX, playerPos.y, landZ,
            outXZ = tmpXZ,
            ignoreBlock = block,
            radius = COVER_BACK_OFF,
            includeGuards = false,
            arenaBoundRadius = COVER_BACK_OFF
        )
        if (hypot(tmpXZ[0] - landX, tmpXZ[1] - landZ) > 0.12f) return null

        // Outer corner Bezier control point wraps smoothly outside the obstacle corner
        val pad = COVER_BACK_OFF + 0.16f
        val cornerX = when (nextFace) {
            ClimbFace.WEST -> b.minX - pad
            ClimbFace.EAST -> b.maxX + pad
            else -> when (currentFace) {
                ClimbFace.WEST -> b.minX - pad
                ClimbFace.EAST -> b.maxX + pad
                else -> (playerPos.x + landX) * 0.5f
            }
        }
        val cornerZ = when (nextFace) {
            ClimbFace.NORTH -> b.minZ - pad
            ClimbFace.SOUTH -> b.maxZ + pad
            else -> when (currentFace) {
                ClimbFace.NORTH -> b.minZ - pad
                ClimbFace.SOUTH -> b.maxZ + pad
                else -> (playerPos.z + landZ) * 0.5f
            }
        }
        val pyProbe = playerPos.y + 0.55f
        if (!isDashSegmentClearRaw(playerPos.x, pyProbe, playerPos.z, cornerX, pyProbe, cornerZ, block) ||
            !isDashSegmentClearRaw(cornerX, pyProbe, cornerZ, landX, pyProbe, landZ, block)
        ) {
            return null
        }

        val dist = hypot(landX - playerPos.x, landZ - playerPos.z)
        return CoverDashTarget(
            block = block,
            face = nextFace,
            normal = nextNormal,
            wallCoord = nextWallCoord,
            landPos = Vec3(landX, playerPos.y, landZ),
            controlPos = Vec3(cornerX, playerPos.y, cornerZ),
            distance = dist
        )
    }

    private fun findWallCoverCandidate(maxDist: Float): ClimbCandidate? {
        var best: ClimbCandidate? = null
        var bestScore = Float.MAX_VALUE
        for (block in LevelData.blocks) {
            if (!block.allowWallCover) continue
            val b = block.bounds
            // Must be tall enough for at least crouched cover
            if (b.maxY - playerPos.y < 0.85f || b.minY > playerPos.y + 0.5f) continue
            for (fi in allClimbFaces.indices) {
                val face = allClimbFaces[fi]
                val withinSpan: Boolean
                val dist: Float
                val normal: Vec3
                val wallCoord: Float
                when (face) {
                    ClimbFace.SOUTH -> {
                        withinSpan = playerPos.x in (b.minX + 0.18f)..(b.maxX - 0.18f)
                        dist = playerPos.z - PLAYER_RADIUS - b.maxZ
                        normal = Vec3(0f, 0f, 1f)
                        wallCoord = b.maxZ
                    }
                    ClimbFace.NORTH -> {
                        withinSpan = playerPos.x in (b.minX + 0.18f)..(b.maxX - 0.18f)
                        dist = b.minZ - (playerPos.z + PLAYER_RADIUS)
                        normal = Vec3(0f, 0f, -1f)
                        wallCoord = b.minZ
                    }
                    ClimbFace.EAST -> {
                        withinSpan = playerPos.z in (b.minZ + 0.18f)..(b.maxZ - 0.18f)
                        dist = playerPos.x - PLAYER_RADIUS - b.maxX
                        normal = Vec3(1f, 0f, 0f)
                        wallCoord = b.maxX
                    }
                    ClimbFace.WEST -> {
                        withinSpan = playerPos.z in (b.minZ + 0.18f)..(b.maxZ - 0.18f)
                        dist = b.minX - (playerPos.x + PLAYER_RADIUS)
                        normal = Vec3(-1f, 0f, 0f)
                        wallCoord = b.minX
                    }
                }
                if (!withinSpan || dist < -0.25f || dist > maxDist) continue
                val score = abs(dist)
                if (score < bestScore) {
                    bestScore = score
                    best = ClimbCandidate(block, face, normal, wallCoord, dist)
                }
            }
        }
        return best
    }

    private fun updateGroundAndAir(
        dt: Float,
        joyX: Float,
        joyY: Float,
        sprintHeld: Boolean,
        jumpPressed: Boolean
    ) {
        val fwd = Vec3(sinDeg(camYaw), 0f, cosDeg(camYaw))
        val right = Vec3(-cosDeg(camYaw), 0f, sinDeg(camYaw))
        val moveVec = fwd * joyY + right * joyX
        val joyMag = min(1f, moveVec.lengthXZ())
        val moveDir = if (joyMag > 0.05f) moveVec.normalized() else Vec3()

        // Find nearby climbable face (forgiving range for short walls & edges)
        nearbyClimb = if (climbCooldown <= 0f) findClimbCandidate(moveDir, maxDist = 0.72f) else null

        // Determine target speed
        val sprinting = sprintHeld && !crouching && joyMag > 0.35f && grounded
        val targetSpeed = when {
            crouching -> CROUCH_SPEED * joyMag
            sprinting -> RUN_SPEED * joyMag
            joyMag > 0.86f -> lerp(WALK_SPEED, RUN_SPEED * 0.78f, (joyMag - 0.86f) / 0.14f)
            else -> WALK_SPEED * joyMag
        }

        val accel = if (grounded) 12.5f else 5.2f
        val targetVx = moveDir.x * targetSpeed
        val targetVz = moveDir.z * targetSpeed
        playerVel = Vec3(
            x = smoothDamp(playerVel.x, targetVx, accel, dt),
            y = playerVel.y,
            z = smoothDamp(playerVel.z, targetVz, accel, dt)
        )

        // Rotate character smoothly toward movement direction + track subtle banking lean
        if (joyMag > 0.12f) {
            val targetYaw = yawFromDir(moveDir.x, moveDir.z)
            val yawDiff = wrapAngleDeg(targetYaw - playerYaw)
            turnLean = smoothDamp(turnLean, clamp(yawDiff * 0.22f, -14f, 14f) * (if (sprinting) 1f else 0.45f), 8f, dt)
            playerYaw = wrapAngleDeg(lerpAngleDeg(playerYaw, targetYaw, (13f * dt).coerceIn(0f, 1f)))
        } else {
            turnLean = smoothDamp(turnLean, 0f, 9f, dt)
        }

        // Jump or Initiate Climb / Vault
        if (jumpPressed) {
            val climb = nearbyClimb
            if (climb != null && !underLowCeiling) {
                val topDelta = climb.block.bounds.maxY - playerPos.y
                val onLadder = isPlayerOnLadderFace(climb.block, climb.face, playerPos.x, playerPos.z)
                if (topDelta in 0.25f..SHORT_WALL_AUTO_MANTLE_MAX && climb.block.autoMantle) {
                    landingRecoverTimer = 0f
                    fallElapsed = 0f
                    startMantle(climb.block, climb.face, climb.normal)
                    return
                } else if (topDelta > SHORT_WALL_AUTO_MANTLE_MAX && (onLadder || topDelta < MAX_JUMP_GRAB_HEIGHT)) {
                    landingRecoverTimer = 0f
                    fallElapsed = 0f
                    startClimb(climb)
                    return
                }
            }
            if (grounded && !underLowCeiling) {
                landingRecoverTimer = 0f
                fallElapsed = 0f
                if (crouching) {
                    crouching = false
                    synchronized(inputLock) { inCrouchRequested = false }
                }
                playerVel = Vec3(playerVel.x, JUMP_VEL, playerVel.z)
                grounded = false
                spawnRipple(playerPos.x, playerPos.y + 0.03f, playerPos.z, 1.4f, loud = false)
            }
        }

        // Auto-grab climb wall if jumping/moving directly into a climbable wall while airborne
        if (!grounded && climbCooldown <= 0f && joyMag > 0.30f) {
            val airClimb = findClimbCandidate(moveDir, maxDist = 0.62f)
            if (airClimb != null) {
                val topDelta = airClimb.block.bounds.maxY - playerPos.y
                val onLadder = isPlayerOnLadderFace(airClimb.block, airClimb.face, playerPos.x, playerPos.z)
                if (topDelta in 0.20f..SHORT_WALL_AUTO_MANTLE_MAX && airClimb.block.autoMantle) {
                    fallElapsed = 0f
                    startMantle(airClimb.block, airClimb.face, airClimb.normal)
                    return
                } else if (topDelta > SHORT_WALL_AUTO_MANTLE_MAX && playerVel.y < 3.5f && (onLadder || topDelta < MAX_JUMP_GRAB_HEIGHT)) {
                    fallElapsed = 0f
                    startClimb(airClimb)
                    return
                }
            }
        }

        // Auto-vault low crate / step if sprinting/pushing into it? Better to keep climb manual via Climb button for full control,
        // while allowing low step-up (<= 0.32m) automatically.

        // Fine sub-stepped horizontal movement with radial circle-vs-AABB resolution
        // + forward body probe when crouched/sprinting so limbs & hood never clip walls.
        val rawDx = playerVel.x * dt
        val rawDz = playerVel.z * dt
        val stepDist = hypot(rawDx, rawDz)
        val subSteps = max(1, min(8, (stepDist / 0.08f).toInt() + 1))
        val stepDx = rawDx / subSteps
        val stepDz = rawDz / subSteps

        val fwdProbeReach = when {
            crouching -> 0.16f
            sprinting -> 0.12f
            else -> 0.0f
        }
        val faceFx = sinDeg(playerYaw)
        val faceFz = cosDeg(playerYaw)

        var nx = playerPos.x
        var nz = playerPos.z
        var curVx = playerVel.x
        var curVz = playerVel.z
        for (i in 0 until subSteps) {
            val candX = nx + stepDx
            val candZ = nz + stepDz
            resolveHorizontalCollisionsInto(candX, playerPos.y, candZ, tmpXZ)
            // Secondary chest/head probe keeps leaned-forward crouch/sprint silhouette outside wall faces
            if (fwdProbeReach > 0.01f) {
                val probeX = tmpXZ[0] + faceFx * fwdProbeReach
                val probeZ = tmpXZ[1] + faceFz * fwdProbeReach
                resolveHorizontalCollisionsInto(
                    probeX, playerPos.y + currentHeight * 0.35f, probeZ,
                    outXZ = tmpXZ2,
                    radius = PLAYER_RADIUS * 0.78f,
                    includeGuards = false
                )
                val pdx = tmpXZ2[0] - probeX
                val pdz = tmpXZ2[1] - probeZ
                if (pdx != 0f || pdz != 0f) {
                    resolveHorizontalCollisionsInto(tmpXZ[0] + pdx, playerPos.y, tmpXZ[1] + pdz, tmpXZ)
                }
            }
            val pushX = tmpXZ[0] - candX
            val pushZ = tmpXZ[1] - candZ
            if (pushX != 0f || pushZ != 0f) {
                val pLen = hypot(pushX, pushZ)
                val pnx = pushX / pLen
                val pnz = pushZ / pLen
                val intoDot = curVx * pnx + curVz * pnz
                if (intoDot < 0f) {
                    curVx -= intoDot * pnx
                    curVz -= intoDot * pnz
                }
            }
            nx = tmpXZ[0]
            nz = tmpXZ[1]
        }

        // Gravity & vertical movement
        val prevY = playerPos.y
        var ny = prevY
        var vy = playerVel.y - GRAVITY * dt
        ny += vy * dt

        // Keep strictly inside inner faces of perimeter walls (ease outward smoothly when peeling off an outer cover wall)
        val exitOuterEase = if (exitingCoverTimer > 0f && exitingCoverBlock?.id?.startsWith("wall_") == true) {
            lerp(COVER_BACK_OFF, PLAYER_RADIUS, 1f - (exitingCoverTimer / 0.16f).coerceIn(0f, 1f))
        } else {
            PLAYER_RADIUS
        }
        val bound = LevelData.ARENA_HALF_SIZE - 0.5f - exitOuterEase
        if (nx <= -bound && curVx < 0f) curVx = 0f
        if (nx >= bound && curVx > 0f) curVx = 0f
        if (nz <= -bound && curVz < 0f) curVz = 0f
        if (nz >= bound && curVz > 0f) curVz = 0f
        nx = clamp(nx, -bound, bound)
        nz = clamp(nz, -bound, bound)

        // Floor / ceiling collision
        val floorY = findSupportFloor(nx, prevY, nz)
        val ceilingY = findCeilingAbove(nx, prevY, nz)
        if (ny <= floorY) {
            if (!grounded && vy < -3.4f) {
                landingImpact = clamp((-vy - 3.5f) / 8.5f, 0.25f, 1f)
                landingRecoverDuration = clamp(0.48f + (-vy - 3.4f) * 0.045f, 0.48f, 0.85f)
                landingRecoverTimer = landingRecoverDuration
                landingRecoverIntensity = clamp((-vy - 3.0f) / 7.5f, 0.42f, 1.0f)
                if (vy < -7.5f) {
                    spawnRipple(nx, floorY + 0.03f, nz, 2.3f, loud = true)
                } else {
                    spawnRipple(nx, floorY + 0.03f, nz, 1.15f, loud = false)
                }
            }
            ny = floorY
            vy = 0f
            grounded = true
            fallElapsed = 0f
        } else {
            grounded = false
            if (vy <= 0.3f) {
                fallElapsed += dt
            } else {
                fallElapsed = 0f
            }
        }

        if (ceilingY != null && ny + currentHeight > ceilingY) {
            ny = ceilingY - currentHeight
            if (vy > 0f) vy = 0f
        }

        playerPos = Vec3(nx, ny, nz)
        playerVel = Vec3(curVx, vy, curVz)
        horizontalSpeed = hypot(curVx, curVz)

        if (landingRecoverTimer > 0f && landingRecoverTimer < landingRecoverDuration - 0.18f && horizontalSpeed > 3.2f) {
            landingRecoverTimer = 0f
        }

        // Update animation state & cycles
        actionState = when {
            !grounded && vy > 0.3f -> PlayerActionState.JUMP
            !grounded -> PlayerActionState.FALL
            crouching && horizontalSpeed > 0.3f -> PlayerActionState.CROUCH_WALK
            crouching -> PlayerActionState.CROUCH_IDLE
            horizontalSpeed > 4.4f -> PlayerActionState.RUN
            horizontalSpeed > 0.25f -> PlayerActionState.WALK
            else -> PlayerActionState.IDLE
        }

        if (grounded && horizontalSpeed > 0.2f) {
            val cycleRate = when (actionState) {
                PlayerActionState.RUN -> horizontalSpeed * 1.95f
                PlayerActionState.CROUCH_WALK -> horizontalSpeed * 2.55f
                else -> horizontalSpeed * 2.15f
            }
            walkCycle += dt * cycleRate

            footstepTimer -= dt
            if (footstepTimer <= 0f) {
                when (actionState) {
                    PlayerActionState.RUN -> {
                        footstepTimer = 0.27f
                        spawnRipple(playerPos.x, playerPos.y + 0.03f, playerPos.z, 2.65f, loud = true)
                    }
                    PlayerActionState.WALK -> {
                        footstepTimer = 0.44f
                        spawnRipple(playerPos.x, playerPos.y + 0.03f, playerPos.z, 1.3f, loud = false)
                    }
                    PlayerActionState.CROUCH_WALK -> {
                        footstepTimer = 0.56f
                        spawnRipple(playerPos.x, playerPos.y + 0.03f, playerPos.z, 0.7f, loud = false)
                    }
                    else -> Unit
                }
            }
        }
    }

    private fun getBlockLedgeTopY(block: WorldBlock, x: Float, z: Float): Float {
        var topY = block.bounds.maxY
        for (other in LevelData.blocks) {
            if (other === block) continue
            val ob = other.bounds
            if (ob.intersectsXZ(x, z, PLAYER_RADIUS * 0.55f) && ob.maxY > topY && ob.maxY <= block.bounds.maxY + 0.30f) {
                topY = ob.maxY
            }
        }
        return topY
    }

    private fun startClimb(candidate: ClimbCandidate) {
        grounded = false
        crouching = false
        playerVel = Vec3()
        // Compute target wall cling spot with full body clearance so knees/hood never clip in
        val standOff = CLIMB_STAND_OFF
        val b = candidate.block.bounds
        val marginX = min(PLAYER_RADIUS, max(0.02f, b.sizeX * 0.5f - 0.02f))
        val marginZ = min(PLAYER_RADIUS, max(0.02f, b.sizeZ * 0.5f - 0.02f))
        var px = when (candidate.face) {
            ClimbFace.WEST -> b.minX - standOff
            ClimbFace.EAST -> b.maxX + standOff
            else -> clamp(playerPos.x, b.minX + marginX, b.maxX - marginX)
        }
        var pz = when (candidate.face) {
            ClimbFace.NORTH -> b.minZ - standOff
            ClimbFace.SOUTH -> b.maxZ + standOff
            else -> clamp(playerPos.z, b.minZ + marginZ, b.maxZ - marginZ)
        }
        resolveHorizontalCollisionsInto(px, max(b.minY + 0.08f, playerPos.y), pz, tmpXZ, ignoreBlock = candidate.block, includeGuards = false)
        px = tmpXZ[0]
        pz = tmpXZ[1]
        val bound = LevelData.ARENA_HALF_SIZE - 0.5f - PLAYER_RADIUS
        px = clamp(px, -bound, bound)
        pz = clamp(pz, -bound, bound)

        // Hang-grab the TOP LEDGE of high walls (hands hooked over the top lip) rather than grabbing mid-wall!
        val ledgeTopY = getBlockLedgeTopY(candidate.block, px, pz)
        val hangY = max(b.minY + 0.08f, ledgeTopY - 1.535f)
        val onLadder = isPlayerOnLadderFace(candidate.block, candidate.face, px, pz)
        val py: Float
        val shouldSnap: Boolean
        val hanging: Boolean
        if (!onLadder && ledgeTopY - playerPos.y <= MAX_JUMP_GRAB_HEIGHT) {
            shouldSnap = false
            py = hangY
            hanging = true
        } else {
            shouldSnap = false
            py = max(b.minY + 0.08f, playerPos.y + 0.28f)
            hanging = py >= ledgeTopY - 1.68f
        }

        // Perform a crisp small jump before hands catch and grab onto the ledge
        isClimbLeaping = true
        isClimbing = false
        climbLeapTimer = 0f
        climbLeapProgress = 0f
        climbLeapDuration = clamp(0.28f + abs(py - playerPos.y) * 0.14f, 0.28f, 0.42f)
        climbLeapStart = playerPos
        climbLeapEnd = Vec3(px, py, pz)
        climbLeapBlock = candidate.block
        climbLeapFace = candidate.face
        climbLeapNormal = candidate.normal
        climbLeapHangY = hangY
        climbLeapShouldSnap = shouldSnap
        climbLeapHanging = hanging
        actionState = PlayerActionState.JUMP
        spawnRipple(playerPos.x, playerPos.y + 0.03f, playerPos.z, 1.1f, loud = false)
    }

    private fun updateClimbLeap(dt: Float) {
        val block = climbLeapBlock
        val face = climbLeapFace
        if (block == null || face == null) {
            isClimbLeaping = false
            climbLeapProgress = 0f
            return
        }
        climbLeapTimer += dt
        val t = (climbLeapTimer / climbLeapDuration).coerceIn(0f, 1f)
        climbLeapProgress = t
        val smooth = t * t * (3f - 2f * t)
        val arcY = sin(t * kotlin.math.PI).toFloat() * 0.24f
        playerPos = Vec3(
            x = lerp(climbLeapStart.x, climbLeapEnd.x, smooth),
            y = lerp(climbLeapStart.y, climbLeapEnd.y, smooth) + arcY,
            z = lerp(climbLeapStart.z, climbLeapEnd.z, smooth)
        )
        val targetYaw = yawFromDir(-climbLeapNormal.x, -climbLeapNormal.z)
        playerYaw = wrapAngleDeg(lerpAngleDeg(playerYaw, targetYaw, (18f * dt).coerceIn(0f, 1f)))
        actionState = PlayerActionState.JUMP

        if (t >= 1f) {
            isClimbLeaping = false
            climbLeapProgress = 0f
            isClimbing = true
            activeClimbBlock = block
            activeClimbFace = face
            climbNormal = climbLeapNormal
            climbLeapBlock = null
            climbLeapFace = null
            playerPos = climbLeapEnd
            playerYaw = targetYaw
            climbSnapTargetY = climbLeapHangY
            climbSnapTimer = if (climbLeapShouldSnap) 0.34f else 0f
            isHangingOnLedge = climbLeapHanging
            actionState = PlayerActionState.CLIMB
            spawnRipple(climbLeapEnd.x, climbLeapEnd.y + 0.03f, climbLeapEnd.z, 0.9f, loud = false)
        }
    }

    private fun updateClimbing(dt: Float, joyX: Float, joyY: Float, jumpPressed: Boolean) {
        val block = activeClimbBlock
        val face = activeClimbFace
        if (block == null || face == null) {
            isClimbing = false
            isHangingOnLedge = false
            climbSnapTimer = 0f
            return
        }

        // Tangential right axis when facing INTO the wall
        val intoWall = Vec3(-climbNormal.x, 0f, -climbNormal.z)
        val climbRight = Vec3(-intoWall.z, 0f, intoWall.x) // cross(intoWall, up)

        val climbUpVel = joyY * CLIMB_SPEED
        val strafeVel = joyX * CLIMB_STRAFE_SPEED

        // Face straight into wall
        playerYaw = wrapAngleDeg(lerpAngleDeg(playerYaw, yawFromDir(intoWall.x, intoWall.z), (16f * dt).coerceIn(0f, 1f)))

        var nx = playerPos.x + climbRight.x * strafeVel * dt
        var nz = playerPos.z + climbRight.z * strafeVel * dt
        var ny = playerPos.y + climbUpVel * dt

        if (joyY < -0.25f) {
            climbSnapTimer = 0f
        } else if (climbSnapTimer > 0f) {
            climbSnapTimer = (climbSnapTimer - dt).coerceAtLeast(0f)
            ny = smoothDamp(ny, climbSnapTargetY, 9.5f, dt)
        }

        // Keep horizontally within climb face bounds and clear of neighboring blocks
        val marginX = min(PLAYER_RADIUS, max(0.02f, block.bounds.sizeX * 0.5f - 0.02f))
        val marginZ = min(PLAYER_RADIUS, max(0.02f, block.bounds.sizeZ * 0.5f - 0.02f))
        when (face) {
            ClimbFace.NORTH, ClimbFace.SOUTH -> {
                nx = clamp(nx, block.bounds.minX + marginX, block.bounds.maxX - marginX)
            }
            ClimbFace.WEST, ClimbFace.EAST -> {
                nz = clamp(nz, block.bounds.minZ + marginZ, block.bounds.maxZ - marginZ)
            }
        }
        resolveHorizontalCollisionsInto(nx, ny, nz, tmpXZ, ignoreBlock = block, includeGuards = false)
        nx = tmpXZ[0]
        nz = tmpXZ[1]
        // Re-lock stand-off to climb wall so hands/knees never drift inward
        when (face) {
            ClimbFace.WEST -> nx = min(nx, block.bounds.minX - CLIMB_STAND_OFF)
            ClimbFace.EAST -> nx = max(nx, block.bounds.maxX + CLIMB_STAND_OFF)
            ClimbFace.NORTH -> nz = min(nz, block.bounds.minZ - CLIMB_STAND_OFF)
            ClimbFace.SOUTH -> nz = max(nz, block.bounds.maxZ + CLIMB_STAND_OFF)
        }

        val ledgeTopY = getBlockLedgeTopY(block, nx, nz)

        // Mantle over the top ledge when hanging on the ledge and pushing up or pressing Vault/Jump!
        if (ny >= ledgeTopY - 1.66f && (joyY > 0.25f || jumpPressed)) {
            startMantle(block, face, climbNormal)
            return
        }

        // Jump off / push away from wall
        if (jumpPressed && joyY <= 0.25f) {
            isClimbing = false
            isHangingOnLedge = false
            climbSnapTimer = 0f
            activeClimbBlock = null
            activeClimbFace = null
            climbCooldown = 0.35f
            playerVel = Vec3(climbNormal.x * 3.8f, 4.8f, climbNormal.z * 3.8f)
            return
        }

        // Climb down onto floor below
        val floorBelow = findSupportFloor(nx, playerPos.y, nz)
        if (ny <= floorBelow + 0.04f && joyY < -0.15f) {
            isClimbing = false
            isHangingOnLedge = false
            climbSnapTimer = 0f
            activeClimbBlock = null
            activeClimbFace = null
            grounded = true
            climbCooldown = 0.25f
            playerPos = Vec3(nx, floorBelow, nz)
            return
        }

        val ceilAbove = findCeilingAbove(nx, playerPos.y, nz)
        val ledgeHangCap = ledgeTopY - 1.52f
        val maxClimbY = if (ceilAbove != null) min(ledgeHangCap, ceilAbove - STAND_HEIGHT) else ledgeHangCap
        ny = clamp(ny, max(block.bounds.minY, floorBelow), max(block.bounds.minY, maxClimbY))
        playerPos = Vec3(nx, ny, nz)
        isHangingOnLedge = ny >= ledgeTopY - 1.68f
        horizontalSpeed = hypot(strafeVel, climbUpVel)
        climbStrafeDir = smoothDamp(climbStrafeDir, if (abs(joyX) > 0.10f) joyX else 0f, 10f, dt)
        if (isHangingOnLedge && abs(joyX) > 0.10f) {
            ledgeShimmyCycle += dt * abs(strafeVel) * 5.2f
        }
        val twoPi = (Math.PI * 2.0).toFloat()
        if (horizontalSpeed > 0.10f) {
            climbCycle += dt * horizontalSpeed * 1.45f
        } else {
            // Gently settle onto the nearest stable 4-point climber hold pose when paused on wall
            val holdOffset = twoPi * 0.75f
            val nearestHold = kotlin.math.round((climbCycle - holdOffset) / twoPi) * twoPi + holdOffset
            climbCycle = smoothDamp(climbCycle, nearestHold, 7.5f, dt)
        }
        actionState = PlayerActionState.CLIMB
    }

    private fun startMantle(block: WorldBlock, face: ClimbFace, normal: Vec3) {
        isClimbing = false
        isClimbLeaping = false
        climbLeapProgress = 0f
        isHangingOnLedge = false
        climbSnapTimer = 0f
        isMantling = true
        activeClimbBlock = null
        activeClimbFace = null
        climbStrafeDir = 0f
        mantleNormal = normal
        val heightDelta = block.bounds.maxY - playerPos.y
        mantleIsLowVault = heightDelta <= 1.38f
        mantleTimer = 0f
        mantleProgress = 0f
        mantleDuration = if (mantleIsLowVault) 0.64f else 0.84f

        // Push start slightly clear of the vertical face so knees/boots never clip during vertical rise
        val b = block.bounds
        val clearDist = CLIMB_STAND_OFF + 0.06f
        val startX = when (face) {
            ClimbFace.WEST -> min(playerPos.x, b.minX - clearDist)
            ClimbFace.EAST -> max(playerPos.x, b.maxX + clearDist)
            else -> clamp(playerPos.x, b.minX + 0.38f, b.maxX - 0.38f)
        }
        val startZ = when (face) {
            ClimbFace.NORTH -> min(playerPos.z, b.minZ - clearDist)
            ClimbFace.SOUTH -> max(playerPos.z, b.maxZ + clearDist)
            else -> clamp(playerPos.z, b.minZ + 0.38f, b.maxZ - 0.38f)
        }
        mantleStart = Vec3(startX, playerPos.y, startZ)

        val intoWall = Vec3(-normal.x, 0f, -normal.z)
        val depthAcross = when (face) {
            ClimbFace.NORTH, ClimbFace.SOUTH -> b.sizeZ
            ClimbFace.EAST, ClimbFace.WEST -> b.sizeX
        }
        val inset = min(0.45f, depthAcross * 0.5f)
        val spanPadX = min(0.28f, b.sizeX * 0.42f)
        val spanPadZ = min(0.28f, b.sizeZ * 0.42f)
        val txRaw = when (face) {
            ClimbFace.WEST -> min(b.minX + inset, b.centerX)
            ClimbFace.EAST -> max(b.maxX - inset, b.centerX)
            else -> clamp(startX, b.minX + spanPadX, b.maxX - spanPadX)
        }
        val tzRaw = when (face) {
            ClimbFace.NORTH -> min(b.minZ + inset, b.centerZ)
            ClimbFace.SOUTH -> max(b.maxZ - inset, b.centerZ)
            else -> clamp(startZ, b.minZ + spanPadZ, b.maxZ - spanPadZ)
        }
        // Account for any thin roof cap / trim sitting flush atop the climbable block
        var landedY = b.maxY
        for (other in LevelData.blocks) {
            val ob = other.bounds
            if (ob.intersectsXZ(txRaw, tzRaw, PLAYER_RADIUS * 0.45f) && ob.maxY > landedY && ob.maxY <= b.maxY + 0.28f) {
                landedY = ob.maxY
            }
        }
        mantleLedgeY = landedY
        resolveHorizontalCollisionsInto(txRaw, landedY + 0.08f, tzRaw, tmpXZ, ignoreBlock = block, includeGuards = false)
        // Clamp safely onto the target wall top so adjacent taller steps don't push the player back off narrow walls
        val tx = clamp(tmpXZ[0], b.minX + spanPadX * 0.7f, b.maxX - spanPadX * 0.7f)
        val tz = clamp(tmpXZ[1], b.minZ + spanPadZ * 0.7f, b.maxZ - spanPadZ * 0.7f)
        mantleEnd = Vec3(tx, landedY, tz)
        playerPos = mantleStart
        playerYaw = yawFromDir(intoWall.x, intoWall.z)
        playerVel = Vec3()
        actionState = PlayerActionState.MANTLE
        spawnRipple(tx, landedY + 0.03f, tz, 1.35f, loud = false)
    }

    private fun updateMantle(dt: Float) {
        mantleTimer += dt
        val t = (mantleTimer / mantleDuration).coerceIn(0f, 1f)
        mantleProgress = t

        // Strict 3-stage zero-clipping curve:
        //  1) 0.00..0.48: Pull vertically straight up outside the wall face (with subtle outward knee clearance)
        //  2) 0.42..0.84: Move horizontally onto top edge ONLY after torso & knees clear ledge height
        //  3) 0.80..1.00: Settle cleanly upright on top surface
        val upT = (t / 0.48f).coerceIn(0f, 1f)
        val smoothUp = upT * upT * (3f - 2f * upT)
        val fwdT = ((t - 0.42f) / 0.40f).coerceIn(0f, 1f)
        val smoothFwd = fwdT * fwdT * (3f - 2f * fwdT)

        // Slight outward bow during vertical lift keeps knees/boots outside the stone edge
        val outwardArc = sin(upT * kotlin.math.PI).toFloat() * 0.085f
        // Slight vertical clear above ledge top during forward step-over prevents boot sole clipping
        val topArc = sin(fwdT * kotlin.math.PI).toFloat() * 0.055f

        playerPos = Vec3(
            x = lerp(mantleStart.x, mantleEnd.x, smoothFwd) + mantleNormal.x * outwardArc,
            y = lerp(mantleStart.y, mantleEnd.y, smoothUp) + topArc,
            z = lerp(mantleStart.z, mantleEnd.z, smoothFwd) + mantleNormal.z * outwardArc
        )
        horizontalSpeed = 2.4f
        actionState = PlayerActionState.MANTLE
        if (t >= 1f) {
            isMantling = false
            mantleProgress = 0f
            grounded = true
            climbCooldown = 0.28f
            playerPos = mantleEnd
        }
    }

    private fun isPlayerOnLadderFace(block: WorldBlock, face: ClimbFace, px: Float, pz: Float): Boolean {
        if (!block.hasLadder) return false
        val b = block.bounds
        return if (block.id == "watch_tower" && face == ClimbFace.SOUTH) {
            val ladderX = b.centerX + 0.90f
            abs(px - ladderX) <= 0.65f && abs(pz - b.maxZ) <= 1.25f
        } else {
            true
        }
    }

    private fun isSurfaceClimbable(block: WorldBlock): Boolean {
        if (block.climbFaces.isNotEmpty()) return true
        if (block.material == BlockMaterial.ROOF_CAP) return false
        if (block.id.startsWith("wall_")) return false
        if (block.id.startsWith("fence_")) return false
        if (block.id.startsWith("scaffold_post_")) return false
        if (block.id == "hall_east_gate_bars") return false
        return true
    }

    private fun hasLedgeLandingClearance(block: WorldBlock, face: ClimbFace): Boolean {
        val b = block.bounds
        val depthAcross = when (face) {
            ClimbFace.NORTH, ClimbFace.SOUTH -> b.sizeZ
            ClimbFace.EAST, ClimbFace.WEST -> b.sizeX
        }
        val inset = min(0.45f, depthAcross * 0.5f)
        val spanPadX = min(0.28f, b.sizeX * 0.42f)
        val spanPadZ = min(0.28f, b.sizeZ * 0.42f)
        val tx = when (face) {
            ClimbFace.WEST -> min(b.minX + inset, b.centerX)
            ClimbFace.EAST -> max(b.maxX - inset, b.centerX)
            else -> clamp(playerPos.x, b.minX + spanPadX, b.maxX - spanPadX)
        }
        val tz = when (face) {
            ClimbFace.NORTH -> min(b.minZ + inset, b.centerZ)
            ClimbFace.SOUTH -> max(b.maxZ - inset, b.centerZ)
            else -> clamp(playerPos.z, b.minZ + spanPadZ, b.maxZ - spanPadZ)
        }
        val topY = b.maxY
        for (other in LevelData.blocks) {
            if (other === block) continue
            val ob = other.bounds
            if (ob.intersectsXZ(tx, tz, PLAYER_RADIUS * 0.5f) && ob.minY < topY + 0.90f && ob.maxY > topY + 0.25f) {
                return false
            }
        }
        return true
    }

    private fun findClimbCandidate(moveDir: Vec3, maxDist: Float): ClimbCandidate? {
        var best: ClimbCandidate? = null
        var bestScore = Float.MAX_VALUE
        val lookDir = if (moveDir.lengthXZ() > 0.2f) moveDir else Vec3(sinDeg(playerYaw), 0f, cosDeg(playerYaw))

        for (block in LevelData.blocks) {
            if (!isSurfaceClimbable(block)) continue
            val b = block.bounds
            // Don't grab floating overhead lintels while standing under them in a crouch archway
            if (underLowCeiling && b.minY > playerPos.y + 0.8f) continue
            // Player feet must be below ledge top and torso able to reach
            if (playerPos.y > b.maxY - 0.22f) continue
            if (playerPos.y + currentHeight < b.minY + 0.2f) continue

            val topDelta = b.maxY - playerPos.y

            for (face in allClimbFaces) {
                // Enforce 140% jump-height grab cap unless standing directly at the watchtower ladder
                val onLadder = isPlayerOnLadderFace(block, face, playerPos.x, playerPos.z)
                if (!onLadder && topDelta >= MAX_JUMP_GRAB_HEIGHT) continue
                if (!onLadder && !hasLedgeLandingClearance(block, face)) continue

                val withinSpan: Boolean
                val dist: Float
                val normal: Vec3
                val wallCoord: Float

                when (face) {
                    ClimbFace.SOUTH -> {
                        withinSpan = playerPos.x in (b.minX - 0.08f)..(b.maxX + 0.08f)
                        dist = playerPos.z - PLAYER_RADIUS - b.maxZ
                        normal = Vec3(0f, 0f, 1f)
                        wallCoord = b.maxZ
                    }
                    ClimbFace.NORTH -> {
                        withinSpan = playerPos.x in (b.minX - 0.08f)..(b.maxX + 0.08f)
                        dist = b.minZ - (playerPos.z + PLAYER_RADIUS)
                        normal = Vec3(0f, 0f, -1f)
                        wallCoord = b.minZ
                    }
                    ClimbFace.EAST -> {
                        withinSpan = playerPos.z in (b.minZ - 0.08f)..(b.maxZ + 0.08f)
                        dist = playerPos.x - PLAYER_RADIUS - b.maxX
                        normal = Vec3(1f, 0f, 0f)
                        wallCoord = b.maxX
                    }
                    ClimbFace.WEST -> {
                        withinSpan = playerPos.z in (b.minZ - 0.08f)..(b.maxZ + 0.08f)
                        dist = b.minX - (playerPos.x + PLAYER_RADIUS)
                        normal = Vec3(-1f, 0f, 0f)
                        wallCoord = b.minX
                    }
                }

                if (!withinSpan || dist < -0.35f || dist > maxDist) continue
                val facingDot = lookDir.x * (-normal.x) + lookDir.z * (-normal.z)
                if (facingDot < 0.05f) continue

                val score = abs(dist) - facingDot * 0.25f
                if (score < bestScore) {
                    bestScore = score
                    best = ClimbCandidate(block, face, normal, wallCoord, dist)
                }
            }
        }
        return best
    }

    private fun resolveHorizontalCollisionsInto(
        x: Float,
        y: Float,
        z: Float,
        outXZ: FloatArray,
        ignoreBlock: WorldBlock? = null,
        radius: Float = PLAYER_RADIUS,
        includeGuards: Boolean = true,
        arenaBoundRadius: Float? = null
    ) {
        var rx = x
        var rz = z
        val stepAllowance = 0.10f

        // Phase 1: Soft push against the practice sentinel dummy first
        if (includeGuards && settings.guardsEnabled) {
            val minDist = radius + GUARD_RADIUS * 0.90f
            val minDistSq = minDist * minDist
            for (gi in guards.indices) {
                val g = guards[gi]
                if (y + currentHeight <= g.pos.y + 0.1f || y >= g.pos.y + 1.8f) continue
                val dx = rx - g.pos.x
                val dz = rz - g.pos.z
                val dSq = dx * dx + dz * dz
                if (dSq < minDistSq) {
                    val d = kotlin.math.sqrt(dSq).coerceAtLeast(1e-4f)
                    val push = minDist - d
                    rx += (dx / d) * push
                    rz += (dz / d) * push
                }
            }
        }

        // Phase 2: Strict iterative radial resolution against static walls, crates, pillars & braziers.
        // Running static geometry last guarantees a guard can never shove the player inside a wall.
        for (iter in 0 until 6) {
            var moved = false
            for (bi in LevelData.blocks.indices) {
                val block = LevelData.blocks[bi]
                if (block === ignoreBlock) continue
                val b = block.bounds
                if (y + currentHeight <= b.minY + 0.03f || y >= b.maxY - stepAllowance) continue
                val effectiveRadius = if (block === exitingCoverBlock && exitingCoverTimer > 0f) {
                    val ease = 1f - (exitingCoverTimer / 0.16f).coerceIn(0f, 1f)
                    lerp(COVER_BACK_OFF, radius, ease)
                } else {
                    radius
                }
                if (b.resolveCircleXZInto(rx, rz, effectiveRadius, tmpColXZ)) {
                    rx = tmpColXZ[0]
                    rz = tmpColXZ[1]
                    moved = true
                }
            }
            for (pi in LevelData.brazierColliders.indices) {
                val prop = LevelData.brazierColliders[pi]
                if (y + currentHeight <= prop.minY + 0.03f || y >= prop.maxY - 0.10f) continue
                if (prop.resolveCircleXZInto(rx, rz, radius, tmpColXZ)) {
                    rx = tmpColXZ[0]
                    rz = tmpColXZ[1]
                    moved = true
                }
            }
            if (!moved) break
        }
        val effectiveBoundRad = arenaBoundRadius ?: if (exitingCoverTimer > 0f && exitingCoverBlock?.id?.startsWith("wall_") == true) {
            lerp(COVER_BACK_OFF, radius, 1f - (exitingCoverTimer / 0.16f).coerceIn(0f, 1f))
        } else {
            radius
        }
        val bound = LevelData.ARENA_HALF_SIZE - 0.5f - effectiveBoundRad
        outXZ[0] = clamp(rx, -bound, bound)
        outXZ[1] = clamp(rz, -bound, bound)
    }

    private fun computeFrontWallClearance(dt: Float): Float {
        if (isWallLeaning || isCoverDashing || isClimbing || isMantling) {
            return smoothDamp(wallFrontClearance, 1f, 12f, dt)
        }
        val fx = sinDeg(playerYaw)
        val fz = cosDeg(playerYaw)
        val oy = playerPos.y + currentHeight * 0.58f
        val maxProbe = 0.72f
        var closest = maxProbe
        for (block in LevelData.blocks) {
            val hit = block.bounds.rayIntersect(playerPos.x, oy, playerPos.z, fx, 0f, fz, closest)
            if (hit != null && hit < closest) closest = hit
        }
        for (prop in LevelData.brazierColliders) {
            val hit = prop.rayIntersect(playerPos.x, oy, playerPos.z, fx, 0f, fz, closest)
            if (hit != null && hit < closest) closest = hit
        }
        val target = ((closest - 0.34f) / (maxProbe - 0.34f)).coerceIn(0f, 1f)
        return smoothDamp(wallFrontClearance, target, 18f, dt)
    }

    private fun findSupportFloor(x: Float, currentY: Float, z: Float): Float {
        var highest = 0f
        val footTolerance = 0.16f
        for (block in LevelData.blocks) {
            val b = block.bounds
            if (!b.intersectsXZ(x, z, PLAYER_RADIUS * 0.62f)) continue
            if (b.maxY <= currentY + footTolerance && b.maxY > highest) {
                highest = b.maxY
            }
        }
        for (prop in LevelData.brazierColliders) {
            if (!prop.intersectsXZ(x, z, PLAYER_RADIUS * 0.56f)) continue
            if (prop.maxY <= currentY + footTolerance && prop.maxY > highest) {
                highest = prop.maxY
            }
        }
        return highest
    }

    private fun findCeilingAbove(x: Float, currentY: Float, z: Float): Float? {
        var lowest: Float? = null
        for (block in LevelData.blocks) {
            val b = block.bounds
            if (!b.intersectsXZ(x, z, PLAYER_RADIUS * 0.7f)) continue
            if (b.minY >= currentY + 0.5f) {
                if (lowest == null || b.minY < lowest) {
                    lowest = b.minY
                }
            }
        }
        return lowest
    }

    private fun isCeilingBlockingStand(x: Float, y: Float, z: Float): Boolean {
        val ceil = findCeilingAbove(x, y, z) ?: return false
        return ceil - y < STAND_HEIGHT + 0.02f
    }

    private fun updateGuardsAndStealth(dt: Float) {
        // Check whether player is concealed inside any active spherical dust screen
        val px = playerPos.x
        val py = playerPos.y + currentHeight * 0.62f
        val pz = playerPos.z
        var playerCloudHit = false
        for (ci in dustClouds.indices) {
            val cloud = dustClouds[ci]
            if (cloud.alpha <= 0.25f) continue
            val dx = px - cloud.center.x
            val dy = py - cloud.center.y
            val dz = pz - cloud.center.z
            val maxD = cloud.radius * 0.92f
            if (dx * dx + dy * dy + dz * dz <= maxD * maxD) {
                playerCloudHit = true
                break
            }
        }
        inDustScreen = playerCloudHit

        if (!settings.guardsEnabled) {
            maxAlert = smoothDamp(maxAlert, 0f, 5f, dt)
            stealthLevel = when {
                inDustScreen || (isWallLeaning && crouching) -> StealthLevel.HIDDEN
                isWallLeaning || crouching -> StealthLevel.LOW_PROFILE
                else -> StealthLevel.EXPOSED
            }
            return
        }

        val visibilityMult = when {
            inDustScreen -> 0.12f
            isWallLeaning && crouching -> 0.18f
            isWallLeaning -> 0.42f
            isCoverDashing -> 0.52f
            crouching -> 0.56f
            actionState == PlayerActionState.RUN -> 1.35f
            else -> 1.0f
        }

        var highestAlert = 0f
        for (gi in guards.indices) {
            val g = guards[gi]
            if (g.stunTimer > 0f) {
                g.stunTimer = (g.stunTimer - dt).coerceAtLeast(0f)
            }
            val ex = g.pos.x
            val ey = g.pos.y + 1.52f
            val ez = g.pos.z
            var blindedByCloud = false
            for (ci in dustClouds.indices) {
                val cloud = dustClouds[ci]
                if (cloud.alpha <= 0.22f) continue
                val cdx = ex - cloud.center.x
                val cdy = ey - cloud.center.y
                val cdz = ez - cloud.center.z
                val maxD = cloud.radius + 0.30f
                if (cdx * cdx + cdy * cdy + cdz * cdz <= maxD * maxD) {
                    blindedByCloud = true
                    break
                }
            }
            val disoriented = g.stunTimer > 0f || blindedByCloud

            if (!disoriented) {
                val waypoints = g.def.waypoints
                val target = waypoints[g.waypointIndex]
                val tx = target.x - g.pos.x
                val tz = target.z - g.pos.z
                val dist = hypot(tx, tz)

                if (g.alertLevel < 0.7f) {
                    if (dist < 0.25f) {
                        g.waitTimer += dt
                        if (g.waitTimer > 1.25f) {
                            g.waitTimer = 0f
                            g.waypointIndex = (g.waypointIndex + 1) % waypoints.size
                        }
                    } else {
                        val invD = 1f / dist
                        val dirX = tx * invD
                        val dirZ = tz * invD
                        val step = g.def.speed * dt
                        resolveHorizontalCollisionsInto(
                            g.pos.x + dirX * step, g.pos.y, g.pos.z + dirZ * step,
                            outXZ = tmpXZ,
                            radius = GUARD_RADIUS,
                            includeGuards = false
                        )
                        g.pos = Vec3(tmpXZ[0], g.pos.y, tmpXZ[1])
                        g.yawDeg = wrapAngleDeg(lerpAngleDeg(g.yawDeg, yawFromDir(dirX, dirZ), (6.5f * dt).coerceIn(0f, 1f)))
                        g.walkCycle += dt * g.def.speed * 2.2f
                    }
                } else {
                    // Stare toward detected player
                    val lookYaw = yawFromDir(px - g.pos.x, pz - g.pos.z)
                    g.yawDeg = wrapAngleDeg(lerpAngleDeg(g.yawDeg, lookYaw, (9f * dt).coerceIn(0f, 1f)))
                }
            }

            // Vision cone + sound check (blocked by walls AND spherical dust screens!)
            val tpx = px - ex
            val tpy = py - ey
            val tpz = pz - ez
            val pDist = kotlin.math.sqrt(tpx * tpx + tpy * tpy + tpz * tpz)
            val gFwdX = sinDeg(g.yawDeg)
            val gFwdZ = cosDeg(g.yawDeg)
            val hLen = hypot(tpx, tpz)
            val horizX = if (hLen > 1e-5f) tpx / hLen else 0f
            val horizZ = if (hLen > 1e-5f) tpz / hLen else 0f
            val cosAngle = clamp(gFwdX * horizX + gFwdZ * horizZ, -1f, 1f)
            val angleDeg = radToDeg(acos(cosAngle))

            val effRange = g.def.viewDistance * visibilityMult
            val inCone = !disoriented && pDist <= effRange && angleDeg <= g.def.viewHalfAngleDeg
            val heardSprint = !disoriented && actionState == PlayerActionState.RUN && pDist < 4.5f && abs(playerPos.y - g.pos.y) < 1.8f

            val hasLos = if (inCone) hasLineOfSightRaw(ex, ey, ez, px, py, pz) else false
            g.seesPlayer = hasLos || heardSprint

            if (disoriented) {
                g.alertLevel = clamp(g.alertLevel - dt * 0.75f, 0f, 1f)
            } else if (g.seesPlayer) {
                val speed = if (pDist < 3.6f || heardSprint) 1.55f else 0.85f
                g.alertLevel = clamp(g.alertLevel + dt * speed, 0f, 1f)
            } else {
                g.alertLevel = clamp(g.alertLevel - dt * 0.42f, 0f, 1f)
            }
            if (g.alertLevel > highestAlert) highestAlert = g.alertLevel
        }

        maxAlert = highestAlert
        stealthLevel = when {
            maxAlert >= 0.82f -> StealthLevel.DETECTED
            maxAlert >= 0.18f -> StealthLevel.CAUTION
            inDustScreen || (isWallLeaning && crouching) -> StealthLevel.HIDDEN
            isWallLeaning || crouching -> StealthLevel.LOW_PROFILE
            else -> StealthLevel.EXPOSED
        }
    }

    private fun hasLineOfSightRaw(
        fx: Float, fy: Float, fz: Float,
        tx: Float, ty: Float, tz: Float
    ): Boolean {
        val dx = tx - fx
        val dy = ty - fy
        val dz = tz - fz
        val dist = kotlin.math.sqrt(dx * dx + dy * dy + dz * dz)
        if (dist < 0.1f) return true
        val inv = 1f / dist
        val dirX = dx * inv
        val dirY = dy * inv
        val dirZ = dz * inv
        for (bi in LevelData.blocks.indices) {
            val hit = LevelData.blocks[bi].bounds.rayIntersectF(fx, fy, fz, dirX, dirY, dirZ, dist - 0.15f)
            if (hit > 0.15f) return false
        }
        // Spherical dust screens cleanly block enemy line of sight
        for (ci in dustClouds.indices) {
            val cloud = dustClouds[ci]
            if (cloud.alpha < 0.25f) continue
            val tcx = cloud.center.x - fx
            val tcy = cloud.center.y - fy
            val tcz = cloud.center.z - fz
            val proj = clamp(tcx * dirX + tcy * dirY + tcz * dirZ, 0f, dist)
            val cx = fx + dirX * proj - cloud.center.x
            val cy = fy + dirY * proj - cloud.center.y
            val cz = fz + dirZ * proj - cloud.center.z
            val maxR = cloud.radius * 0.90f
            if (cx * cx + cy * cy + cz * cz <= maxR * maxR) {
                return false
            }
        }
        return true
    }

    // ---- Dust Bag Curvy Aim, Projectile Physics & Spherical Dust Screen ----

    private fun computeDustThrowParams() {
        val fwdX = sinDeg(camYaw)
        val fwdZ = cosDeg(camYaw)
        val rightX = -fwdZ
        val rightZ = fwdX

        val ox: Float
        val oy: Float
        val oz: Float
        val coverBlock = if (isWallLeaning) activeCoverBlock else null
        if (coverBlock != null) {
            val b = coverBlock.bounds
            val wallRightX = -activeCoverNormal.z
            val wallRightZ = activeCoverNormal.x
            val camAlongWall = fwdX * wallRightX + fwdZ * wallRightZ
            val throwSide = when {
                wallCornerSide != 0f -> wallCornerSide
                camAlongWall >= 0f -> 1f
                else -> -1f
            }
            dustCoverThrowSide = throwSide

            if (isLowCoverBlock(coverBlock)) {
                var tx = playerPos.x + rightX * 0.24f + fwdX * 0.24f
                var tz = playerPos.z + rightZ * 0.24f + fwdZ * 0.24f
                val ty = max(playerPos.y + 1.46f, b.maxY + 0.28f)
                for (bi in LevelData.blocks.indices) {
                    val other = LevelData.blocks[bi]
                    if (other === coverBlock) continue
                    val ob = other.bounds
                    if (ty in ob.minY..(ob.maxY + 0.10f) && ob.resolveCircleXZInto(tx, tz, DUST_BAG_RADIUS + 0.10f, tmpDustXZ)) {
                        tx = tmpDustXZ[0]
                        tz = tmpDustXZ[1]
                    }
                }
                ox = tx; oy = ty; oz = tz
            } else {
                val edgeLat = if (isCornerPeek) 0.64f else 0.36f
                val faceOut = 0.34f
                var tx = playerPos.x + activeCoverNormal.x * faceOut + wallRightX * (throwSide * edgeLat) + fwdX * 0.14f
                var tz = playerPos.z + activeCoverNormal.z * faceOut + wallRightZ * (throwSide * edgeLat) + fwdZ * 0.14f
                val ty = playerPos.y + if (crouching) 1.18f else 1.44f
                for (bi in LevelData.blocks.indices) {
                    val ob = LevelData.blocks[bi].bounds
                    if (ty in ob.minY..(ob.maxY + 0.10f) && ob.resolveCircleXZInto(tx, tz, DUST_BAG_RADIUS + 0.10f, tmpDustXZ)) {
                        tx = tmpDustXZ[0]
                        tz = tmpDustXZ[1]
                    }
                }
                ox = tx; oy = ty; oz = tz
            }
        } else {
            dustCoverThrowSide = 0f
            val handHeight = if (crouching) 1.06f else 1.44f
            ox = playerPos.x + rightX * 0.26f + fwdX * 0.28f
            oy = playerPos.y + handHeight
            oz = playerPos.z + rightZ * 0.26f + fwdZ * 0.28f
        }
        tmpDustOx = ox
        tmpDustOy = oy
        tmpDustOz = oz

        val elevDeg = clamp(-camPitch + 30f, 7f, 62f)
        val horizSpeed = DUST_THROW_SPEED * cosDeg(elevDeg)
        val rawVx = fwdX * horizSpeed
        val rawVy = DUST_THROW_SPEED * sinDeg(elevDeg)
        val rawVz = fwdZ * horizSpeed

        var outVx = rawVx
        var outVy = rawVy
        var outVz = rawVz
        var matchedGuard: GuardRuntime? = null
        if (settings.guardsEnabled && camPitch in -20f..48f) {
            var bestScore = Float.NEGATIVE_INFINITY
            var bestBlend = 0f
            var bestVx = 0f
            var bestVy = 0f
            var bestVz = 0f
            for (gi in guards.indices) {
                val g = guards[gi]
                val dx0 = g.pos.x - ox
                val dz0 = g.pos.z - oz
                val horizDist0 = hypot(dx0, dz0)
                if (horizDist0 < 1.1f || horizDist0 > 13.5f) continue

                val yawDot = (fwdX * dx0 + fwdZ * dz0) / horizDist0
                if (yawDot < 0.89f) continue

                val flightT = clamp(horizDist0 / 9.0f, 0.32f, 1.24f)
                val leadDist = if (g.alertLevel < 0.7f && g.stunTimer <= 0f && g.waitTimer <= 0f) {
                    g.def.speed * flightT * 0.32f
                } else 0f
                val targetX = g.pos.x + sinDeg(g.yawDeg) * leadDist
                val targetY = g.pos.y + 1.05f
                val targetZ = g.pos.z + cosDeg(g.yawDeg) * leadDist

                val vx = (targetX - ox) / flightT
                val vz = (targetZ - oz) / flightT
                val vy = (targetY - oy + 0.5f * DUST_GRAVITY * flightT * flightT) / flightT
                val solSpeed = kotlin.math.sqrt(vx * vx + vy * vy + vz * vz)
                if (solSpeed > DUST_THROW_SPEED * 1.25f) continue

                val score = yawDot * 4f - horizDist0 * 0.08f
                if (score > bestScore) {
                    bestScore = score
                    bestBlend = ((yawDot - 0.89f) / (0.955f - 0.89f)).coerceIn(0f, 1f)
                    bestVx = vx; bestVy = vy; bestVz = vz
                    matchedGuard = g
                }
            }
            if (matchedGuard != null && bestBlend > 0f) {
                val smoothBlend = bestBlend * bestBlend * (3f - 2f * bestBlend)
                outVx = lerp(rawVx, bestVx, smoothBlend)
                outVy = lerp(rawVy, bestVy, smoothBlend)
                outVz = lerp(rawVz, bestVz, smoothBlend)
            } else {
                matchedGuard = null
            }
        }
        dustAimAssistedGuard = if (isAimingDustBag) matchedGuard else null
        tmpDustVx = outVx
        tmpDustVy = outVy
        tmpDustVz = outVz
    }

    private var lastHitGuard: GuardRuntime? = null
    private var lastHitX = 0f
    private var lastHitY = 0f
    private var lastHitZ = 0f

    private fun checkDustBagHitRaw(
        px: Float, py: Float, pz: Float,
        nx: Float, ny: Float, nz: Float
    ): Boolean {
        val dx = nx - px
        val dy = ny - py
        val dz = nz - pz
        val dist = kotlin.math.sqrt(dx * dx + dy * dy + dz * dz)
        if (dist < 1e-4f) return false
        val inv = 1f / dist
        val dirX = dx * inv
        val dirY = dy * inv
        val dirZ = dz * inv
        var bestT = Float.MAX_VALUE
        var bestGuard: GuardRuntime? = null

        if (settings.guardsEnabled) {
            val hitRad = GUARD_RADIUS + DUST_BAG_RADIUS + 0.14f
            for (gi in guards.indices) {
                val g = guards[gi]
                val hit = Aabb.rayIntersectBounds(
                    g.pos.x - hitRad, g.pos.y, g.pos.z - hitRad,
                    g.pos.x + hitRad, g.pos.y + 1.88f, g.pos.z + hitRad,
                    px, py, pz, dirX, dirY, dirZ, dist
                )
                if (hit >= 0f && hit < bestT) {
                    bestT = hit
                    bestGuard = g
                }
            }
        }

        for (bi in LevelData.blocks.indices) {
            val hit = LevelData.blocks[bi].bounds.rayIntersectF(px, py, pz, dirX, dirY, dirZ, dist)
            if (hit >= 0f && hit < bestT) {
                bestT = hit
                bestGuard = null
            }
        }

        for (pi in LevelData.brazierColliders.indices) {
            val hit = LevelData.brazierColliders[pi].rayIntersectF(px, py, pz, dirX, dirY, dirZ, dist)
            if (hit >= 0f && hit < bestT) {
                bestT = hit
                bestGuard = null
            }
        }

        if (ny <= 0.08f && py > 0.08f && dy < -1e-4f) {
            val gt = ((0.08f - py) / dy) * dist
            if (gt in 0f..dist && gt < bestT) {
                bestT = gt
                bestGuard = null
            }
        }

        return if (bestT <= dist) {
            lastHitX = px + dirX * bestT
            lastHitY = py + dirY * bestT
            lastHitZ = pz + dirZ * bestT
            lastHitGuard = bestGuard
            true
        } else {
            false
        }
    }

    private fun computeDustAimArc() {
        computeDustThrowParams()
        var px = tmpDustOx
        var py = tmpDustOy
        var pz = tmpDustOz
        var vx = tmpDustVx
        var vy = tmpDustVy
        var vz = tmpDustVz
        val stepDt = 0.032f
        var hitEnemy = false
        var hasHit = false
        var hx = px
        var hy = py
        var hz = pz

        dustAimCoords[0] = px
        dustAimCoords[1] = py
        dustAimCoords[2] = pz
        var count = 1

        for (i in 0 until 78) {
            val nvy = vy - DUST_GRAVITY * stepDt
            val npx = px + vx * stepDt
            val npy = py + (vy + nvy) * 0.5f * stepDt
            val npz = pz + vz * stepDt
            if (checkDustBagHitRaw(px, py, pz, npx, npy, npz)) {
                hx = lastHitX
                hy = lastHitY
                hz = lastHitZ
                hasHit = true
                hitEnemy = lastHitGuard != null
                val base = count * 3
                dustAimCoords[base] = hx
                dustAimCoords[base + 1] = hy
                dustAimCoords[base + 2] = hz
                count++
                break
            }
            px = npx; py = npy; pz = npz
            vy = nvy
            val base = count * 3
            dustAimCoords[base] = px
            dustAimCoords[base + 1] = py
            dustAimCoords[base + 2] = pz
            count++
            if (py < -0.5f) break
        }
        dustAimCount = count
        dustAimHasHit = true
        dustAimHitX = if (hasHit) hx else px
        dustAimHitY = if (hasHit) hy else py
        dustAimHitZ = if (hasHit) hz else pz
        dustAimHitEnemy = hitEnemy
    }

    private fun throwDustBag() {
        if (dustThrowCooldown > 0f) return
        computeDustThrowParams()
        dustProjectiles.add(
            DustBagProjectile(
                px = tmpDustOx,
                py = tmpDustOy,
                pz = tmpDustOz,
                vx = tmpDustVx,
                vy = tmpDustVy,
                vz = tmpDustVz
            )
        )
        dustThrowCrouched = crouching || (isWallLeaning && activeCoverBlock?.let { isLowCoverBlock(it) } == true)
        dustThrowAnim = 1.0f
        dustThrowCooldown = DUST_THROW_COOLDOWN
        if (!isWallLeaning) {
            playerYaw = camYaw
        }
    }

    private fun explodeDustBag(hx: Float, hy: Float, hz: Float, hitGuard: GuardRuntime?) {
        val cy = max(hy, 0.72f)
        if (dustClouds.size >= 4) dustClouds.removeAt(0)
        dustClouds.add(DustCloud(center = Vec3(hx, cy, hz)))
        spawnRipple(hx, max(0.03f, hy), hz, 2.2f, loud = true)

        if (hitGuard != null) {
            hitGuard.stunTimer = 2.6f
            hitGuard.alertLevel = clamp(hitGuard.alertLevel - 0.65f, 0f, 1f)
            hitGuard.seesPlayer = false
        }
        val blastRadSq = (DUST_CLOUD_RADIUS * 0.85f) * (DUST_CLOUD_RADIUS * 0.85f)
        for (gi in guards.indices) {
            val g = guards[gi]
            if (g === hitGuard) continue
            val dx = g.pos.x - hx
            val dy = (g.pos.y + 1.0f) - cy
            val dz = g.pos.z - hz
            if (dx * dx + dy * dy + dz * dz <= blastRadSq) {
                g.stunTimer = max(g.stunTimer, 1.8f)
                g.alertLevel = clamp(g.alertLevel - 0.4f, 0f, 1f)
            }
        }
    }

    private fun updateDustProjectilesAndClouds(dt: Float) {
        for (i in dustProjectiles.lastIndex downTo 0) {
            val p = dustProjectiles[i]
            p.age += dt
            p.spin += dt * 11f
            val prevX = p.px
            val prevY = p.py
            val prevZ = p.pz
            val nextVy = p.vy - DUST_GRAVITY * dt
            val nextX = prevX + p.vx * dt
            val nextY = prevY + (p.vy + nextVy) * 0.5f * dt
            val nextZ = prevZ + p.vz * dt
            if (checkDustBagHitRaw(prevX, prevY, prevZ, nextX, nextY, nextZ)) {
                explodeDustBag(lastHitX, lastHitY, lastHitZ, lastHitGuard)
                dustProjectiles.removeAt(i)
            } else if (p.age >= DUST_MAX_FLIGHT_TIME || nextY < -0.5f) {
                explodeDustBag(nextX, max(0.2f, nextY), nextZ, null)
                dustProjectiles.removeAt(i)
            } else {
                p.px = nextX
                p.py = nextY
                p.pz = nextZ
                p.vy = nextVy
            }
        }

        for (i in dustClouds.lastIndex downTo 0) {
            val c = dustClouds[i]
            c.age += dt
            if (c.age >= c.maxAge) {
                dustClouds.removeAt(i)
            }
        }
    }

    private fun spawnRipple(x: Float, y: Float, z: Float, maxRadius: Float, loud: Boolean) {
        if (ripples.size > 10) ripples.removeAt(0)
        ripples.add(
            FootstepRipple(
                x = x, y = y, z = z,
                age = 0f,
                maxAge = if (loud) 0.58f else 0.42f,
                maxRadius = maxRadius,
                loud = loud
            )
        )
    }

    private fun updateRipples(dt: Float) {
        for (i in ripples.lastIndex downTo 0) {
            val r = ripples[i]
            val nextAge = r.age + dt
            if (nextAge >= r.maxAge) ripples.removeAt(i)
            else r.age = nextAge
        }
    }

    private fun updateCamera(dt: Float) {
        val fwd = Vec3(sinDeg(camYaw), 0f, cosDeg(camYaw))
        val right = Vec3(-cosDeg(camYaw), 0f, sinDeg(camYaw))

        // Smart corner-peeking / throw-biased shoulder offset in cover & dust aim
        val targetShoulder = when {
            isAimingDustBag && isWallLeaning -> {
                val wallRight = Vec3(-activeCoverNormal.z, 0f, activeCoverNormal.x)
                val sideBias = if (dustCoverThrowSide != 0f) dustCoverThrowSide else {
                    if ((fwd.x * wallRight.x + fwd.z * wallRight.z) >= 0f) 1f else -1f
                }
                val proj = wallRight.x * sideBias * right.x + wallRight.z * sideBias * right.z
                if (abs(proj) > 0.25f) {
                    (if (proj >= 0f) 1f else -1f) * 0.80f
                } else {
                    shoulderSide * 0.72f
                }
            }
            isAimingDustBag -> shoulderSide * 0.72f
            isWallLeaning -> {
                val wallRight = Vec3(-activeCoverNormal.z, 0f, activeCoverNormal.x)
                val peekSide = if (wallCornerSide != 0f) wallCornerSide else wallSlideDir
                val proj = wallRight.x * peekSide * right.x + wallRight.z * peekSide * right.z
                val blendSign = lerp(shoulderSide, if (proj >= 0f) 1f else -1f, (abs(proj) * 1.4f).coerceIn(0f, 1f))
                blendSign * lerp(0.66f, 0.88f, if (isCornerPeek) 1f else 0.35f)
            }
            else -> shoulderSide * CAM_SHOULDER_OFFSET
        }

        val targetDist = when {
            isAimingDustBag -> 2.42f
            isClimbing -> 2.75f
            isCoverDashing -> if (dashIsLow) 2.70f else 2.98f
            isWallLeaning -> if (crouching) 2.78f else 3.05f
            actionState == PlayerActionState.RUN -> CAM_RUN_DIST
            crouching -> CAM_CROUCH_DIST
            else -> CAM_BASE_DIST
        }
        val targetPivotY = when {
            isAimingDustBag && isWallLeaning -> if (crouching) 1.48f else 1.46f
            isAimingDustBag -> if (crouching) 1.24f else 1.52f
            isCoverDashing && dashIsLow -> 0.96f
            isWallLeaning && crouching -> 1.16f
            isWallLeaning -> 1.44f
            crouching -> 1.02f
            isClimbing -> 1.36f
            else -> 1.42f
        }
        val targetFov = when {
            isCoverDashing -> 65f
            isAimingDustBag -> 52f
            isWallLeaning -> 61f
            actionState == PlayerActionState.RUN -> 64f
            crouching -> 54f
            isClimbing -> 60f
            else -> 58f
        }

        currentShoulderOffset = smoothDamp(currentShoulderOffset, targetShoulder, 8.5f, dt)
        currentCamDist = smoothDamp(currentCamDist, targetDist, 6.5f, dt)
        currentCamPivotY = smoothDamp(currentCamPivotY, targetPivotY, 9.0f, dt)
        currentFov = smoothDamp(currentFov, targetFov, 6.5f, dt)

        // Raycast from player center to shoulder pivot FIRST so pivot never starts inside a side wall!
        // If active shoulder side is pinched against a wall, fall back to whichever lateral side has open space.
        val playerCenter = Vec3(playerPos.x, playerPos.y + currentCamPivotY, playerPos.z)
        fun maxLateralClearance(dirX: Float, dirZ: Float, maxWanted: Float): Float {
            var c = maxWanted
            for (block in LevelData.blocks) {
                val hit = block.bounds.rayIntersect(playerCenter.x, playerCenter.y, playerCenter.z, dirX, 0f, dirZ, c + 0.24f)
                if (hit != null) c = min(c, max(0f, hit - 0.24f))
            }
            for (prop in LevelData.brazierColliders) {
                val hit = prop.rayIntersect(playerCenter.x, playerCenter.y, playerCenter.z, dirX, 0f, dirZ, c + 0.22f)
                if (hit != null) c = min(c, max(0f, hit - 0.22f))
            }
            return c
        }

        val wantedMag = abs(currentShoulderOffset)
        val wantSign = if (currentShoulderOffset >= 0f) 1f else -1f
        var shDirX = right.x * wantSign
        var shDirZ = right.z * wantSign
        var safeShoulder = if (wantedMag > 0.02f) maxLateralClearance(shDirX, shDirZ, wantedMag) else 0f
        if (wantedMag > 0.02f && safeShoulder < 0.34f) {
            val altClear = maxLateralClearance(-shDirX, -shDirZ, wantedMag)
            if (altClear > safeShoulder + 0.14f) {
                shDirX = -shDirX
                shDirZ = -shDirZ
                safeShoulder = altClear
            }
        }

        val pivot = Vec3(
            x = playerCenter.x + shDirX * safeShoulder,
            y = playerCenter.y,
            z = playerCenter.z + shDirZ * safeShoulder
        )

        val horizDist = currentCamDist * cosDeg(camPitch)
        val vertDist = currentCamDist * sinDeg(camPitch)
        val rawBackDir = Vec3(-fwd.x * horizDist, vertDist, -fwd.z * horizDist)
        val rayLen = rawBackDir.length()
        val rayDir = if (rayLen > 1e-4f) rawBackDir * (1f / rayLen) else Vec3(0f, 0f, 1f)

        // Multi-ray (thick sphere-swept cross pattern) boom cast against walls AND braziers
        tmpCamOffX[0] = 0f; tmpCamOffZ[0] = 0f
        tmpCamOffX[1] = right.x * 0.16f; tmpCamOffZ[1] = right.z * 0.16f
        tmpCamOffX[2] = -right.x * 0.16f; tmpCamOffZ[2] = -right.z * 0.16f
        tmpCamOffX[3] = 0f; tmpCamOffZ[3] = 0f
        tmpCamOffX[4] = 0f; tmpCamOffZ[4] = 0f

        var clippedDist = rayLen
        for (ri in 0 until 5) {
            val ox = pivot.x + tmpCamOffX[ri]
            val oy = pivot.y + tmpCamOffY[ri]
            val oz = pivot.z + tmpCamOffZ[ri]
            for (bi in LevelData.blocks.indices) {
                val b = LevelData.blocks[bi].bounds
                if (b.containsXYZ(ox, oy, oz)) continue
                val hit = b.rayIntersectF(ox, oy, oz, rayDir.x, rayDir.y, rayDir.z, clippedDist)
                if (hit >= 0f && hit < clippedDist) {
                    clippedDist = max(0.32f, hit - 0.24f)
                }
            }
            for (pi in LevelData.brazierColliders.indices) {
                val prop = LevelData.brazierColliders[pi]
                if (prop.containsXYZ(ox, oy, oz)) continue
                val hit = prop.rayIntersectF(ox, oy, oz, rayDir.x, rayDir.y, rayDir.z, clippedDist)
                if (hit >= 0f && hit < clippedDist) {
                    clippedDist = max(0.32f, hit - 0.24f)
                }
            }
        }

        // Pull IN instantaneously on collision, glide OUT smoothly when clear
        smoothedCamClipDist = if (clippedDist < smoothedCamClipDist) {
            clippedDist
        } else {
            smoothDamp(smoothedCamClipDist, clippedDist, 7.5f, dt)
        }

        var cx = pivot.x + rayDir.x * smoothedCamClipDist
        var cy = max(0.45f, pivot.y + rayDir.y * smoothedCamClipDist)
        var cz = pivot.z + rayDir.z * smoothedCamClipDist

        // When a wall right behind forces the camera very close, smoothly lift slightly over the head
        if (smoothedCamClipDist < 1.05f) {
            val closeFrac = ((1.05f - smoothedCamClipDist) / 0.73f).coerceIn(0f, 1f)
            val ceil = findCeilingAbove(cx, playerPos.y, cz)
            val maxCamY = if (ceil != null) ceil - 0.24f else 99f
            cy = min(maxCamY, cy + closeFrac * 0.34f)
        }

        // 4-pass radial push-out keeps the camera lens clear of wall faces, corners & braziers
        for (iter in 0 until 4) {
            for (bi in LevelData.blocks.indices) {
                val b = LevelData.blocks[bi].bounds
                if (cy < b.minY - 0.14f || cy > b.maxY + 0.14f) continue
                if (b.resolveCircleXZInto(cx, cz, CAM_COLLISION_RADIUS, tmpCamXZ)) {
                    cx = tmpCamXZ[0]
                    cz = tmpCamXZ[1]
                }
            }
            for (pi in LevelData.brazierColliders.indices) {
                val prop = LevelData.brazierColliders[pi]
                if (cy < prop.minY - 0.12f || cy > prop.maxY + 0.12f) continue
                if (prop.resolveCircleXZInto(cx, cz, CAM_COLLISION_RADIUS * 0.85f, tmpCamXZ)) {
                    cx = tmpCamXZ[0]
                    cz = tmpCamXZ[1]
                }
            }
        }

        // Strict head-sphere exclusion: prevent walls pushing the camera inward into the character's face/hood
        val headX = playerPos.x
        val headY = playerPos.y + currentHeight * 0.86f
        val headZ = playerPos.z
        val minHeadDist = 0.56f
        val hx = cx - headX
        val hy = cy - headY
        val hz = cz - headZ
        val headDist = kotlin.math.sqrt(hx * hx + hy * hy + hz * hz)
        if (headDist < minHeadDist) {
            val ceil = findCeilingAbove(playerPos.x, playerPos.y, playerPos.z)
            val maxSafeY = if (ceil != null) ceil - 0.22f else headY + 0.72f
            var ux = if (hypot(hx, hz) > 0.04f) hx else shDirX
            var uz = if (hypot(hx, hz) > 0.04f) hz else shDirZ
            val uMag = hypot(ux, uz).coerceAtLeast(1e-4f)
            ux /= uMag
            uz /= uMag
            val horizNeed = 0.48f
            val tx = headX + ux * horizNeed
            val tz = headZ + uz * horizNeed
            var blockedSide = false
            for (bi in LevelData.blocks.indices) {
                val b = LevelData.blocks[bi].bounds
                if (cy < b.minY - 0.10f || cy > b.maxY + 0.10f) continue
                if (b.intersectsXZ(tx, tz, CAM_COLLISION_RADIUS * 0.8f)) {
                    blockedSide = true
                    break
                }
            }
            if (!blockedSide) {
                cx = tx
                cz = tz
                val remY = minHeadDist * minHeadDist - horizNeed * horizNeed
                if (remY > 0f && hy < kotlin.math.sqrt(remY)) {
                    cy = min(maxSafeY, headY + kotlin.math.sqrt(remY))
                }
            } else {
                cy = min(maxSafeY, max(cy, headY + 0.56f))
            }
        }

        // Keep camera inside perimeter courtyard
        val camLimit = LevelData.ARENA_HALF_SIZE - 0.5f - CAM_COLLISION_RADIUS
        cx = clamp(cx, -camLimit, camLimit)
        cz = clamp(cz, -camLimit, camLimit)

        camPos = Vec3(cx, cy, cz)
        val lookAheadDist = when {
            isAimingDustBag -> 3.15f
            isWallLeaning -> 2.85f
            else -> 2.20f
        }
        val lookDownScale = if (isAimingDustBag) 0.72f else 0.85f
        // Look slightly past the player's shoulder along camera forward
        camLookAt = Vec3(
            x = pivot.x + fwd.x * lookAheadDist,
            y = pivot.y - sinDeg(camPitch) * lookDownScale,
            z = pivot.z + fwd.z * lookAheadDist
        )
    }
}
