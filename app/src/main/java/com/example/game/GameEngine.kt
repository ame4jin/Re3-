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
    COVER_DASH,
    HELL_SWEEP,
    SPIN_KICK,
    FINISHER,
    STEP_UP,
    BACK_JUMP,
    SIDE_DODGE,
    GATHER_DUST,
    DUST_THROW,
    STAGGER
}

enum class QuickItemType {
    DUST_BOMB,
    DUST_THROW
}

enum class DodgeDirection {
    BACK,
    LEFT,
    RIGHT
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
    CORNER_TURN,
    HELL_SWEEP,
    FINISHER,
    BREAK_WALL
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
    val isInDustScreen: Boolean = false,
    val canHellSweep: Boolean = false,
    val hellSweepDistMeters: Float = 0f,
    val isHellSweeping: Boolean = false,
    val canSpinKick: Boolean = false,
    val isSpinKicking: Boolean = false,
    val spinKickBlocked: Boolean = false,
    val kickDistMeters: Float = 0f,
    val isEnemyLockedOn: Boolean = false,
    val canFinisher: Boolean = false,
    val finisherIsLethal: Boolean = false,
    val finisherDistMeters: Float = 0f,
    val isFinishing: Boolean = false,
    val weaponsDrawn: Boolean = false,
    val selectedQuickItem: QuickItemType = QuickItemType.DUST_BOMB,
    val itemsLockedByStance: Boolean = false,
    val enhancedDustWindowFrac: Float = 0f,
    val isGatheringDust: Boolean = false,
    val isThrowingDust: Boolean = false,
    val isPerfectDodgeActive: Boolean = false,
    val perfectDodgeCount: Int = 0,
    val canDodge: Boolean = true,
    val dodgeDirection: DodgeDirection = DodgeDirection.BACK,
    val playerHp: Float = GameEngine.PLAYER_MAX_HP,
    val playerMaxHp: Float = GameEngine.PLAYER_MAX_HP,
    val playerBalance: Float = GameEngine.PLAYER_MAX_BALANCE,
    val playerMaxBalance: Float = GameEngine.PLAYER_MAX_BALANCE,
    val playerStaggered: Boolean = false,
    val hasPrisonKeys: Boolean = false,
    val levelComplete: Boolean = false,
    val levelElapsedSec: Float = 0f,
    val showSewerLockedHint: Boolean = false,
    val showKeyCollectedBanner: Boolean = false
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

enum class GuardFallState {
    STANDING,
    SWEPT_FALLING,
    KNOCKED_DOWN,
    GETTING_UP,
    KNOCKED_OUT,
    DEFEATED
}

enum class GuardKickReactState {
    NONE,
    HIT_STAGGER,
    BLOCKED
}

data class GuardRuntime(
    val def: PatrolGuardDef,
    var pos: Vec3,
    var yawDeg: Float,
    var waypointIndex: Int = 1,
    var waitTimer: Float = 0f,
    var walkCycle: Float = 0f,
    var alertLevel: Float = 0f, // 0..1
    var seesPlayer: Boolean = false,
    var stunTimer: Float = 0f,
    var fallState: GuardFallState = GuardFallState.STANDING,
    var fallTimer: Float = 0f,
    var fallAnimProgress: Float = 0f,
    var sweepHitDirX: Float = 0f,
    var sweepHitDirZ: Float = 0f,
    var kickReactState: GuardKickReactState = GuardKickReactState.NONE,
    var kickReactTimer: Float = 0f,
    var kickReactDuration: Float = 0f,
    var kickHitDirX: Float = 0f,
    var kickHitDirZ: Float = 0f,
    var shieldHp: Int = GameEngine.GUARD_SHIELD_MAX_HITS,
    var shieldBroken: Boolean = false,
    var shieldBreakTimer: Float = 0f,
    var shieldBreakPos: Vec3 = Vec3(),
    var attackTimer: Float = 0f,
    var attackDuration: Float = 1.15f,
    var isAttacking: Boolean = false,
    var hasDealtDamageThisAttack: Boolean = false,
    var hasPlayedAttackSound: Boolean = false,
    var attackCooldown: Float = 0f,
    var dustBlindedTimer: Float = 0f,
    var evadeTimer: Float = 0f,
    var evadeDirX: Float = 0f,
    var evadeDirZ: Float = 0f,
    var hp: Float = GameEngine.GUARD_MAX_HP,
    var balance: Float = GameEngine.GUARD_MAX_BALANCE,
    var balanceRegenDelay: Float = 0f,
    var isBalanceBroken: Boolean = false,
    var lastKnownPlayerPos: Vec3? = null,
    var memoryTimer: Float = 0f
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
        const val STEP_OVER_MAX_HEIGHT = STAND_HEIGHT * 0.35f
        const val MAX_JUMP_GRAB_HEIGHT = STAND_HEIGHT * 1.55f
        const val SHORT_WALL_AUTO_MANTLE_MAX = STAND_HEIGHT * 1.15f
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

        const val HELL_SWEEP_RANGE = 2.85f
        const val HELL_SWEEP_BLINK_RANGE = 4.60f
        const val HELL_SWEEP_CONTACT_DIST = 1.06f
        const val HELL_SWEEP_DURATION = 1.65f
        const val HELL_SWEEP_CONTACT_T = 0.29f
        const val KICK_RANGE = 2.95f
        const val KICK_BLINK_RANGE = 5.40f
        const val KICK_CONTACT_DIST = 1.12f
        const val KICK_HIT_DURATION = 1.18f
        const val KICK_BLOCK_DURATION = 1.32f
        const val KICK_IMPACT_T = 0.42f
        const val KICK_BLOCK_CHANCE = 0.50f
        const val GUARD_SHIELD_MAX_HITS = 3 // Max spear blocks before spear shaft snaps
        const val GUARD_ATTACK_MIN_INTERVAL = 2.0f
        const val GUARD_ATTACK_MAX_INTERVAL = 5.0f
        const val GUARD_PUNCH_DURATION = 0.80f
        const val SHIELD_BREAK_FX_DURATION = 0.62f
        const val PLAYER_MAX_HP = 100f
        const val PLAYER_MAX_BALANCE = 100f
        const val GUARD_MAX_HP = 100f
        const val GUARD_MAX_BALANCE = 100f
        const val KICK_BALANCE_DAMAGE = 40f
        const val KICK_BLOCK_BALANCE_DAMAGE = 20f
        const val SWEEP_BALANCE_DAMAGE = 15f
        const val GUARD_SPEAR_HP_DAMAGE = 25f
        const val GUARD_SPEAR_BALANCE_DAMAGE = 25f
        const val BALANCE_STAGGER_DURATION = 4.5f
        const val BALANCE_REGEN_DELAY = 2.0f
        const val ACTION_BALANCE_REGEN_DELAY = 1.05f
        const val BALANCE_REGEN_RATE_SHEATHED = 12.0f
        const val BALANCE_REGEN_RATE_UNSHEATHED = 5.5f
        const val BALANCE_REGEN_RATE_GATHER_DUST = 28.0f
        const val BALANCE_REGEN_RATE = 6.0f
        const val DODGE_BALANCE_COST = 16f
        const val KICK_BALANCE_COST = 18f
        const val SWEEP_BALANCE_COST = 22f
        const val FINISHER_RANGE = 3.60f
        const val FINISHER_BLINK_RANGE = 4.90f
        const val FINISHER_DURATION = 1.48f
        const val FINISHER_IMPACT_T = 0.60f
        const val COVER_DARK_DELAY = 0.50f
        const val GUARD_FALL_DURATION = 0.72f
        const val GUARD_DOWN_DURATION = 5.40f
        const val GUARD_GETUP_DURATION = 1.10f
        const val DUAL_SHEATH_ANIM_DURATION = 0.52f
        const val BACK_JUMP_DURATION = 0.34f
        const val BACK_JUMP_SHADOW_DURATION = 0.23f
        const val BACK_JUMP_DIST = 1.55f
        const val BACK_JUMP_SHADOW_DIST = 2.65f
        const val BACK_JUMP_HEIGHT = 0.28f
        const val BACK_JUMP_SHADOW_HEIGHT = 0.18f
        const val SIDE_DODGE_DURATION = 0.24f
        const val SIDE_DODGE_DIST = 2.05f
        const val SIDE_DODGE_HEIGHT = 0.16f
        const val DODGE_COOLDOWN = 0.75f
        const val DODGE_UNSHEATHED_EXTRA_IFRAMES = 0f
        const val GATHER_DUST_DURATION = 0.70f
        const val PERFECT_DODGE_WINDOW_DURATION = 1.50f
        const val DUST_THROW_RANGE = 2.0f
        const val DUST_THROW_ENHANCED_EXTRA_RANGE = 0.5f
        const val DUST_THROW_CONE_HALF_DEG = 38f
        const val DUST_THROW_DURATION = 1.0f
        const val DUST_THROW_FAST_DURATION = 0.38f
        const val DUST_THROW_BLIND_DURATION = 2.0f
        const val DUST_THROW_EVADE_CHANCE = 0.65f
        const val GUARD_EVADE_DURATION = 0.36f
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
    private var inHellSweepQueued = false
    private var inSpinKickQueued = false
    private var inFinisherQueued = false
    private var inBackJumpQueued = false
    private var inSelectedQuickItem = QuickItemType.DUST_BOMB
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
    var playerStaggerTimer = 0f
        private set
    var playerStaggerDuration = 0.65f
        private set
    var playerHp: Float = PLAYER_MAX_HP
        private set
    var playerBalance: Float = PLAYER_MAX_BALANCE
        private set
    private var playerBalanceRegenDelay = 0f
    private var playerRespawnTimer = 0f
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
    private var climbLeapIsLadder = false
    var isClimbingLadder = false
        private set
    private var activeClimbBlock: WorldBlock? = null
    private var activeClimbFace: ClimbFace? = null
    private var climbNormal = Vec3(0f, 0f, 1f)
    private var climbCooldown = 0f
    private var nearbyClimb: ClimbCandidate? = null
    var climbStrafeDir = 0f
        private set
    var climbVerticalDir = 0f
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
    private var mantlePostVel = Vec3()
    private var mantleLedgeY = 0f
    var mantleProgress = 0f
        private set
    var mantleIsLowVault = false
        private set
    var mantleFromSprint = false
        private set

    // Automatic step-over state for small obstacles (<= 35% of STAND_HEIGHT)
    private var lastGroundedY = 0f
    var isSteppingUp = false
        private set
    private var stepUpTimer = 0f
    private var stepUpDuration = 0.30f
    var stepUpProgress = 0f
        private set
    private var stepUpStart = Vec3()
    private var stepUpEnd = Vec3()
    var stepUpHeightDelta = 0.3f
        private set
    var stepUpLeadLeft = true
        private set
    private var stepUpPostVel = Vec3()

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

    // Hell Sweep close-quarters sweep & knockdown state
    var isHellSweeping = false
        private set
    var hellSweepIsEnhanced = false
        private set
    var hellSweepProgress = 0f
        private set
    var hellSweepSpinYaw = 0f
        private set
    var sweepTargetGuard: GuardRuntime? = null
        private set
    var lockedGuard: GuardRuntime? = null
        private set
    private var activeSweepGuard: GuardRuntime? = null
    private var hellSweepTimer = 0f
    private var hellSweepStartPos = Vec3()
    private var hellSweepDashEndPos = Vec3()
    private var hellSweepHitApplied = false
    var hellSweepContactPos = Vec3()
        private set
    var hellSweepContactFlashTimer = 0f
    var hellSweepAftermathTimer = 0f
        private set
    var guardSlamDustPos = Vec3()
        private set
    var guardSlamDustTimer = 0f
        private set
    private var combatShakeTimer = 0f
    private var combatShakeMag = 0f

    // 7-Step Hit / 8-Step Shield-Blocked Spinning Kick state
    var isSpinKicking = false
        private set
    var spinKickIsEnhanced = false
        private set
    var spinKickProgress = 0f
        private set
    var spinKickSpinYaw = 0f
        private set
    var spinKickIsBlocked = false
        private set
    var kickTargetGuard: GuardRuntime? = null
        private set
    private var activeKickGuard: GuardRuntime? = null
    private var spinKickTimer = 0f
    private var spinKickDuration = KICK_HIT_DURATION
    private var spinKickStartPos = Vec3()
    private var spinKickDashEndPos = Vec3()
    private var spinKickReboundEndPos = Vec3()
    private var spinKickHitApplied = false
    var kickContactPos = Vec3()
        private set
    var kickImpactFlashTimer = 0f
        private set
    var kickImpactWasBlocked = false
        private set
    var kickAftermathTimer = 0f
        private set

    // 8-Step Dagger Plunge / Non-Lethal Ground Finisher state
    var isFinishing = false
        private set
    var finisherIsLethal = false
        private set
    var finisherProgress = 0f
        private set
    var finisherLeapY = 0f
        private set
    var finisherImpactPos = Vec3()
        private set
    var finisherImpactFlashTimer = 0f
        private set
    var finisherAftermathTimer = 0f
        private set
    var finisherTargetGuard: GuardRuntime? = null
        private set
    private var activeFinisherGuard: GuardRuntime? = null
    private var finisherTimer = 0f
    private var finisherStartPos = Vec3()
    private var finisherEndPos = Vec3()
    private var finisherImpactApplied = false

    // Back-jump, side-dodge, Perfect Dodge -> Gather Dust & Quick Item Dust Throw state
    var selectedQuickItem = QuickItemType.DUST_BOMB
        private set
    var isBackJumping = false
        private set
    var backJumpIsShadowDash = false
        private set
    var dodgeDirection = DodgeDirection.BACK
        private set
    var isPerfectDodge = false
        private set
    private var perfectDodgePendingGather = false
    var perfectDodgeFlashTimer = 0f
        private set
    var perfectDodgeCount = 0
        private set
    var backJumpProgress = 0f
        private set
    var backJumpAftermathTimer = 0f
        private set
    private var backJumpTimer = 0f
    private var backJumpDuration = BACK_JUMP_DURATION
    private var backJumpDistance = BACK_JUMP_DIST
    private var backJumpPeakHeight = BACK_JUMP_HEIGHT
    private var backJumpDirX = 0f
    private var backJumpDirZ = -1f
    private var backJumpStartX = 0f
    private var backJumpStartY = 0f
    private var backJumpStartZ = 0f
    private var dodgeCooldownTimer = 0f
    private var dodgeIFrameTimer = 0f

    var isGatheringDust = false
        private set
    var gatherDustProgress = 0f
        private set
    private var gatherDustTimer = 0f
    var enhancedDustWindowTimer = 0f
        private set

    var isDustThrowing = false
        private set
    var dustThrowActionProgress = 0f
        private set
    var dustThrowIsEnhanced = false
        private set
    private var dustThrowActionTimer = 0f
    private var dustThrowActionDuration = DUST_THROW_DURATION
    private var dustThrowHitApplied = false
    private var dustThrowStartPos = Vec3()
    private var dustThrowLungeEndPos = Vec3()
    var dustThrowSplashTimer = 0f
        private set
    var dustThrowSplashPos = Vec3()
        private set
    var dustThrowSplashYaw = 0f
        private set
    var dustThrowSplashEnhanced = false
        private set

    // Dual-dagger sheathing / unsheathing animation state
    var isSheathingAnim = false
        private set
    var sheathAnimDrawing = true
        private set
    var sheathAnimProgress = 0f
        private set
    private var sheathAnimTimer = 0f

    // Cover shadow fade: fades player model to dark 0.5s after entering cover while undetected
    private var coverDarkenTimer = 0f
    var playerShadowFade = 0f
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
    // Prison Block 4 objective & interactive state
    var breakableWallBroken = false
    var breakableWallDustTimer = 0f
    var lockedOnBreakableWall = false
    private var spinKickTargetsBreakableWall = false
    var hasPrisonKeys = false
    var levelComplete = false
    var levelElapsedSec = 0f
    var sewerLockedHintTimer = 0f
    var keyCollectedBannerTimer = 0f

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

    private fun isBlockActive(block: WorldBlock): Boolean = !(block.breakable && breakableWallBroken)

    private fun getBreakableWallBlock(): WorldBlock? {
        if (breakableWallBroken) return null
        return LevelData.blocks.firstOrNull { it.id == LevelData.BREAKABLE_WALL_ID }
    }

    private fun getDistanceToBreakableWall(): Float {
        val wall = getBreakableWallBlock() ?: return Float.POSITIVE_INFINITY
        val b = wall.bounds
        val dx = max(0f, max(b.minX - playerPos.x, playerPos.x - b.maxX))
        val dz = max(0f, max(b.minZ - playerPos.z, playerPos.z - b.maxZ))
        return hypot(dx, dz)
    }

    private fun canKickBreakableWall(): Boolean {
        val wall = getBreakableWallBlock() ?: return false
        if (abs(playerPos.y - wall.bounds.minY) > 0.90f) return false
        val maxRange = when {
            isGatheringDust -> KICK_BLINK_RANGE
            lockedOnBreakableWall -> KICK_RANGE + 0.65f
            else -> KICK_RANGE
        }
        val dist = getDistanceToBreakableWall()
        if (dist > maxRange) return false
        if (lockedOnBreakableWall) return true
        // When not locked on, require being reasonably close and roughly facing the wall
        val dx = wall.bounds.centerX - playerPos.x
        val dz = wall.bounds.centerZ - playerPos.z
        val len = hypot(dx, dz).coerceAtLeast(1e-4f)
        val dot = (dx / len) * sinDeg(playerYaw) + (dz / len) * cosDeg(playerYaw)
        return dist <= 1.85f && dot >= 0.35f
    }

    private fun isBreakableWallLockCandidate(): Float? {
        val wall = getBreakableWallBlock() ?: return null
        val b = wall.bounds
        val dx = b.centerX - playerPos.x
        val dz = b.centerZ - playerPos.z
        val dist = hypot(dx, dz)
        if (dist > 9.5f || dist < 0.25f) return null
        val invD = 1f / dist
        val dot = (dx * sinDeg(camYaw) + dz * cosDeg(camYaw)) * invD
        if (dot < 0.15f) return null
        return dot * 3.0f + 1.6f - dist * 0.14f
    }

    private fun shatterBreakableWall() {
        if (breakableWallBroken) return
        val wall = LevelData.blocks.firstOrNull { it.id == LevelData.BREAKABLE_WALL_ID }
        breakableWallBroken = true
        lockedOnBreakableWall = false
        breakableWallDustTimer = 1.05f
        combatShakeTimer = 0.24f
        combatShakeMag = 0.095f
        SoundEffects.playSpearBreak()
        if (wall != null) {
            kickContactPos = Vec3(wall.bounds.centerX, 1.05f, wall.bounds.centerZ)
            kickImpactFlashTimer = 0.40f
            kickImpactWasBlocked = false
            spawnRipple(wall.bounds.centerX, 0.04f, wall.bounds.centerZ, 3.2f, loud = true)
        }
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

    fun toggleEnemyLockOn() {
        synchronized(inputLock) {
            inRecenterQueued = true
        }
    }

    fun recenterCamera() = toggleEnemyLockOn()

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

    fun selectQuickItem(item: QuickItemType) {
        synchronized(inputLock) {
            inSelectedQuickItem = item
            if (item != QuickItemType.DUST_BOMB) {
                inDustCancelQueued = true
            }
        }
    }

    fun useQuickItem() {
        synchronized(inputLock) {
            inDustActionQueued = true
        }
    }

    fun toggleDustBagAimOrThrow() = useQuickItem()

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

    fun triggerHellSweep() {
        synchronized(inputLock) {
            inHellSweepQueued = true
        }
    }

    fun triggerSpinKick() {
        synchronized(inputLock) {
            inSpinKickQueued = true
        }
    }

    fun triggerFinisher() {
        synchronized(inputLock) {
            inFinisherQueued = true
        }
    }

    fun triggerBackJump() {
        synchronized(inputLock) {
            inBackJumpQueued = true
        }
    }

    fun triggerPlayerHit(sourcePos: Vec3, sourceYaw: Float) {
        if (actionState == PlayerActionState.FINISHER || actionState == PlayerActionState.HELL_SWEEP) return
        if (dodgeIFrameTimer > 0f || (isBackJumping && isPerfectDodge)) return
        if (playerRespawnTimer > 0f) return
        SoundEffects.playHitImpact()
        playerHp = (playerHp - GUARD_SPEAR_HP_DAMAGE).coerceAtLeast(0f)
        playerBalance = (playerBalance - GUARD_SPEAR_BALANCE_DAMAGE).coerceAtLeast(0f)
        playerBalanceRegenDelay = BALANCE_REGEN_DELAY
        isGatheringDust = false
        gatherDustProgress = 0f
        isDustThrowing = false
        dustThrowActionProgress = 0f
        enhancedDustWindowTimer = 0f
        val balanceBroken = playerBalance <= 0f
        actionState = PlayerActionState.STAGGER
        playerStaggerDuration = if (balanceBroken) 1.45f else 0.65f
        playerStaggerTimer = playerStaggerDuration
        if (playerHp <= 0f) {
            playerRespawnTimer = 1.0f
        }
        combatShakeTimer = 0.28f
        combatShakeMag = if (balanceBroken) 0.14f else 0.11f
        isAimingDustBag = false
        crouching = false
        val fwdX = sinDeg(sourceYaw)
        val fwdZ = cosDeg(sourceYaw)
        playerVel = Vec3(fwdX * 3.2f, 1.2f, fwdZ * 3.2f)
        grounded = false
        if (isWallLeaning) exitWallCover()
        spawnRipple(playerPos.x, playerPos.y + 0.03f, playerPos.z, 2.2f, loud = true)
    }

    /**
     * Applies attack damage obeying stealth/combat balance rules:
     * - Non-lethal attacks (kick, sweep): hpDamage = 0f, reduce balance.
     * - Lethal attacks: blocked -> reduce balance only; unblocked -> reduce HP.
     * Reaching 0 balance triggers a 4.5s stagger.
     */
    private fun applyGuardDamage(
        target: GuardRuntime,
        hpDamage: Float,
        balanceDamage: Float,
        wasBlocked: Boolean
    ): Boolean {
        if (target.fallState == GuardFallState.DEFEATED || target.fallState == GuardFallState.KNOCKED_OUT) return false
        if (hpDamage > 0f && !wasBlocked) {
            target.hp = (target.hp - hpDamage).coerceAtLeast(0f)
            if (target.hp <= 0f) {
                target.fallState = GuardFallState.DEFEATED
                target.fallTimer = 0f
                target.fallAnimProgress = 1f
                target.seesPlayer = false
                target.alertLevel = 0f
                target.stunTimer = 999f
                target.isAttacking = false
                target.attackTimer = 0f
                if (lockedGuard === target) lockedGuard = null
                return false
            }
        }
        if (balanceDamage > 0f) {
            val wasAlreadyBroken = target.isBalanceBroken
            target.balance = (target.balance - balanceDamage).coerceAtLeast(0f)
            target.balanceRegenDelay = BALANCE_REGEN_DELAY
            if (target.balance <= 0f && !wasAlreadyBroken) {
                target.isBalanceBroken = true
                target.stunTimer = max(target.stunTimer, BALANCE_STAGGER_DURATION)
                target.isAttacking = false
                target.attackTimer = 0f
                target.hasDealtDamageThisAttack = false
                target.hasPlayedAttackSound = false
                if (target.fallState == GuardFallState.STANDING) {
                    target.kickReactState = GuardKickReactState.HIT_STAGGER
                    target.kickReactTimer = 0f
                    target.kickReactDuration = 1.25f
                }
                return true
            }
        }
        return false
    }

    fun toggleWeaponsDrawn(): Boolean {
        val next = synchronized(inputLock) {
            val updated = !pendingSettings.weaponsDrawn
            pendingSettings = pendingSettings.copy(weaponsDrawn = updated)
            updated
        }
        return next
    }

    fun getHudSnapshot(): HudSnapshot {
        val turnTarget = cornerTurnTarget
        val dashTarget = if (turnTarget == null) coverDashTarget else null
        val sweepTarget = sweepTargetGuard
        val kickTarget = kickTargetGuard
        val finTarget = finisherTargetGuard
        val prompt = when {
            isHellSweeping || isSpinKicking || isFinishing || isBackJumping || isDustThrowing -> ContextPrompt.NONE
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
            isMantling || isSteppingUp -> ContextPrompt.NONE
            finTarget != null -> ContextPrompt.FINISHER
            sweepTarget != null -> ContextPrompt.HELL_SWEEP
            nearbyCover != null && (crouching || nearbyClimb == null) -> ContextPrompt.COVER
            nearbyClimb != null -> {
                val b = nearbyClimb!!.block
                val topY = getBlockLedgeTopY(b, playerPos.x, playerPos.z)
                if (topY - playerPos.y <= SHORT_WALL_AUTO_MANTLE_MAX) ContextPrompt.VAULT else ContextPrompt.CLIMB
            }
            nearbyCover != null -> ContextPrompt.COVER
            else -> ContextPrompt.NONE
        }
        val sweepDist = if (sweepTarget != null) {
            hypot(sweepTarget.pos.x - playerPos.x, sweepTarget.pos.z - playerPos.z)
        } else 0f
        val kickDist = when {
            kickTarget != null -> hypot(kickTarget.pos.x - playerPos.x, kickTarget.pos.z - playerPos.z)
            canKickBreakableWall() -> getDistanceToBreakableWall()
            else -> 0f
        }
        val finDist = if (finTarget != null) {
            hypot(finTarget.pos.x - playerPos.x, finTarget.pos.z - playerPos.z)
        } else 0f
        val combatBusy = isFinishing || isHellSweeping || isSpinKicking || isBackJumping || isDustThrowing || isClimbing || isClimbLeaping || isMantling || isCoverDashing || isAimingDustBag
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
            isInDustScreen = inDustScreen,
            canHellSweep = finTarget == null && sweepTarget != null && !combatBusy && playerBalance >= SWEEP_BALANCE_COST && playerStaggerTimer <= 0f,
            hellSweepDistMeters = sweepDist,
            isHellSweeping = isHellSweeping,
            canSpinKick = (kickTarget != null || canKickBreakableWall()) && !combatBusy && grounded && playerBalance >= KICK_BALANCE_COST && playerStaggerTimer <= 0f,
            isSpinKicking = isSpinKicking,
            spinKickBlocked = spinKickIsBlocked,
            kickDistMeters = kickDist,
            isEnemyLockedOn = (lockedGuard != null && settings.guardsEnabled) || lockedOnBreakableWall,
            canFinisher = finTarget != null && !combatBusy,
            finisherIsLethal = settings.weaponsDrawn,
            finisherDistMeters = finDist,
            isFinishing = isFinishing,
            weaponsDrawn = settings.weaponsDrawn,
            selectedQuickItem = selectedQuickItem,
            itemsLockedByStance = settings.weaponsDrawn && !isGatheringDust && enhancedDustWindowTimer <= 0f,
            enhancedDustWindowFrac = if (isGatheringDust) 1f else (enhancedDustWindowTimer / PERFECT_DODGE_WINDOW_DURATION).coerceIn(0f, 1f),
            isGatheringDust = isGatheringDust,
            isThrowingDust = isDustThrowing,
            isPerfectDodgeActive = isPerfectDodge,
            perfectDodgeCount = perfectDodgeCount,
            canDodge = playerBalance >= DODGE_BALANCE_COST && dodgeCooldownTimer <= 0f && playerStaggerTimer <= 0f,
            dodgeDirection = dodgeDirection,
            playerHp = playerHp,
            playerMaxHp = PLAYER_MAX_HP,
            playerBalance = playerBalance,
            playerMaxBalance = PLAYER_MAX_BALANCE,
            playerStaggered = playerStaggerTimer > 0f && playerBalance <= 0.01f,
            hasPrisonKeys = hasPrisonKeys,
            levelComplete = levelComplete,
            levelElapsedSec = levelElapsedSec,
            showSewerLockedHint = sewerLockedHintTimer > 0f,
            showKeyCollectedBanner = keyCollectedBannerTimer > 0f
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
        if (hellSweepContactFlashTimer > 0f) {
            hellSweepContactFlashTimer = (hellSweepContactFlashTimer - dt).coerceAtLeast(0f)
        }
        if (hellSweepAftermathTimer > 0f) {
            hellSweepAftermathTimer = (hellSweepAftermathTimer - dt).coerceAtLeast(0f)
        }
        if (kickImpactFlashTimer > 0f) {
            kickImpactFlashTimer = (kickImpactFlashTimer - dt).coerceAtLeast(0f)
        }
        if (kickAftermathTimer > 0f) {
            kickAftermathTimer = (kickAftermathTimer - dt).coerceAtLeast(0f)
        }
        if (finisherImpactFlashTimer > 0f) {
            finisherImpactFlashTimer = (finisherImpactFlashTimer - dt).coerceAtLeast(0f)
        }
        if (finisherAftermathTimer > 0f) {
            finisherAftermathTimer = (finisherAftermathTimer - dt).coerceAtLeast(0f)
        }
        if (backJumpAftermathTimer > 0f) {
            backJumpAftermathTimer = (backJumpAftermathTimer - dt).coerceAtLeast(0f)
        }
        if (dodgeCooldownTimer > 0f) {
            dodgeCooldownTimer = (dodgeCooldownTimer - dt).coerceAtLeast(0f)
        }
        if (dodgeIFrameTimer > 0f) {
            dodgeIFrameTimer = (dodgeIFrameTimer - dt).coerceAtLeast(0f)
        }
        if (perfectDodgeFlashTimer > 0f) {
            perfectDodgeFlashTimer = (perfectDodgeFlashTimer - dt).coerceAtLeast(0f)
        }
        if (enhancedDustWindowTimer > 0f) {
            enhancedDustWindowTimer = (enhancedDustWindowTimer - dt).coerceAtLeast(0f)
        }
        if (dustThrowSplashTimer > 0f) {
            dustThrowSplashTimer = (dustThrowSplashTimer - dt).coerceAtLeast(0f)
        }
        if (guardSlamDustTimer > 0f) {
            guardSlamDustTimer = (guardSlamDustTimer - dt).coerceAtLeast(0f)
        }
        if (combatShakeTimer > 0f) {
            combatShakeTimer = (combatShakeTimer - dt).coerceAtLeast(0f)
        }
        if (playerStaggerTimer > 0f) {
            playerStaggerTimer = (playerStaggerTimer - dt).coerceAtLeast(0f)
        }
        if (isGatheringDust) {
            playerBalanceRegenDelay = 0f
        }
        if (playerBalanceRegenDelay > 0f) {
            playerBalanceRegenDelay = (playerBalanceRegenDelay - dt).coerceAtLeast(0f)
        } else if (playerStaggerTimer <= 0f && playerRespawnTimer <= 0f && playerBalance < PLAYER_MAX_BALANCE) {
            val regenRate = when {
                isGatheringDust -> BALANCE_REGEN_RATE_GATHER_DUST
                settings.weaponsDrawn -> BALANCE_REGEN_RATE_UNSHEATHED
                else -> BALANCE_REGEN_RATE_SHEATHED
            }
            playerBalance = (playerBalance + regenRate * dt).coerceAtMost(PLAYER_MAX_BALANCE)
        }
        if (playerRespawnTimer > 0f) {
            playerRespawnTimer = (playerRespawnTimer - dt).coerceAtLeast(0f)
            if (playerRespawnTimer <= 0f) {
                performReset()
                return
            }
        }
        if (isSheathingAnim) {
            sheathAnimTimer += dt
            sheathAnimProgress = (sheathAnimTimer / DUAL_SHEATH_ANIM_DURATION).coerceIn(0f, 1f)
            if (sheathAnimTimer >= DUAL_SHEATH_ANIM_DURATION) {
                isSheathingAnim = false
                sheathAnimProgress = 0f
            }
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
        val hellSweepPressed: Boolean
        val spinKickPressed: Boolean
        val finisherPressed: Boolean
        val backJumpPressed: Boolean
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
            hellSweepPressed = inHellSweepQueued
            inHellSweepQueued = false
            spinKickPressed = inSpinKickQueued
            inSpinKickQueued = false
            finisherPressed = inFinisherQueued
            inFinisherQueued = false
            backJumpPressed = inBackJumpQueued
            inBackJumpQueued = false
            selectedQuickItem = inSelectedQuickItem
            val prevDrawn = settings.weaponsDrawn
            settings = pendingSettings
            if (settings.weaponsDrawn != prevDrawn && !resetPos && !isFinishing) {
                isSheathingAnim = true
                sheathAnimDrawing = settings.weaponsDrawn
                sheathAnimTimer = 0f
                sheathAnimProgress = 0f
                if (settings.weaponsDrawn) {
                    isAimingDustBag = false
                    dustCamSettleTimer = 0f
                    SoundEffects.playUnsheath()
                } else {
                    SoundEffects.playSheath()
                }
            }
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
            if (lockedGuard != null || lockedOnBreakableWall) {
                lockedGuard = null
                lockedOnBreakableWall = false
            } else {
                val guardCand = findLockOnTargetGuard()
                val wallScore = isBreakableWallLockCandidate()
                if (wallScore != null) {
                    val guardScore = if (guardCand != null) {
                        val dx = guardCand.pos.x - playerPos.x
                        val dz = guardCand.pos.z - playerPos.z
                        val dist = hypot(dx, dz).coerceAtLeast(0.05f)
                        val dot = (dx * sinDeg(camYaw) + dz * cosDeg(camYaw)) / dist
                        val losBonus = if (hasLineOfSightRaw(playerPos.x, playerPos.y + 1.2f, playerPos.z, guardCand.pos.x, guardCand.pos.y + 1.1f, guardCand.pos.z)) 1.6f else 0f
                        dot * 3.0f + losBonus - dist * 0.14f
                    } else Float.NEGATIVE_INFINITY
                    if (wallScore >= guardScore) {
                        lockedOnBreakableWall = true
                        lockedGuard = null
                    } else {
                        lockedGuard = guardCand
                        lockedOnBreakableWall = false
                    }
                } else {
                    lockedGuard = guardCand
                }
            }
            coverCamSettleTimer = 0f
            dustCamSettleTimer = 0f
        }

        // Validate active enemy / breakable wall lock-on and smoothly track the locked target
        if (lockedOnBreakableWall) {
            val wall = getBreakableWallBlock()
            if (wall == null || getDistanceToBreakableWall() > 11f) {
                lockedOnBreakableWall = false
            } else {
                val dx = wall.bounds.centerX - playerPos.x
                val dz = wall.bounds.centerZ - playerPos.z
                val dist = hypot(dx, dz)
                if (dist > 0.25f) {
                    val targetYaw = yawFromDir(dx, dz)
                    camYaw = wrapAngleDeg(lerpAngleDeg(camYaw, targetYaw, (11.5f * dt).coerceIn(0f, 1f)))
                    val dy = 1.15f - (playerPos.y + currentCamPivotY)
                    val targetPitch = clamp(radToDeg(kotlin.math.atan2(-dy, dist)) + 11f, -10f, 38f)
                    camPitch = lerp(camPitch, targetPitch, (7.5f * dt).coerceIn(0f, 1f))
                }
            }
        }
        val curLocked = lockedGuard
        if (curLocked != null) {
            val dx = curLocked.pos.x - playerPos.x
            val dz = curLocked.pos.z - playerPos.z
            val dist = hypot(dx, dz)
            if (!settings.guardsEnabled || dist > 24f || curLocked.fallState == GuardFallState.DEFEATED || curLocked.fallState == GuardFallState.KNOCKED_OUT) {
                lockedGuard = null
            } else if (dist > 0.25f) {
                val targetYaw = yawFromDir(dx, dz)
                camYaw = wrapAngleDeg(lerpAngleDeg(camYaw, targetYaw, (11.5f * dt).coerceIn(0f, 1f)))
                val aimH = if (curLocked.fallState == GuardFallState.KNOCKED_DOWN || curLocked.fallState == GuardFallState.SWEPT_FALLING) 0.45f else 1.18f
                val dy = (curLocked.pos.y + aimH) - (playerPos.y + currentCamPivotY)
                val targetPitch = clamp(radToDeg(kotlin.math.atan2(-dy, dist)) + 13f, -10f, 38f)
                camPitch = lerp(camPitch, targetPitch, (7.5f * dt).coerceIn(0f, 1f))
            }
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

        // Gathering Dust stance persists after a perfect dodge until a deliberate move or action
        if (isGatheringDust) {
            val joyMagNow = hypot(joyX, joyY)
            if ((gatherDustTimer >= 0.55f && joyMagNow > 0.55f) || (gatherDustTimer >= 0.28f && crouchReq) || jumpPressed) {
                isGatheringDust = false
                gatherDustProgress = 0f
            }
        }

        // Check nearby sweepable standing guard when eligible for close combat
        if (grounded) {
            lastGroundedY = playerPos.y
        }
        val canMeleeInput = !isFinishing && !isHellSweeping && !isSpinKicking && !isBackJumping && !isDustThrowing && !isSteppingUp && !isClimbing && !isClimbLeaping && !isMantling && !isCoverDashing && playerStaggerTimer <= 0f && grounded

        // Grounded close-range finisher check (requires lock-on to a downed enemy in close range)
        finisherTargetGuard = if (settings.guardsEnabled && canMeleeInput && !isAimingDustBag) {
            findFinisherTargetGuard()
        } else null

        if (finisherPressed && canMeleeInput) {
            val target = finisherTargetGuard ?: findFinisherTargetGuard()
            if (target != null) {
                isGatheringDust = false
                gatherDustProgress = 0f
                isAimingDustBag = false
                dustCamSettleTimer = 0f
                if (isWallLeaning) exitWallCover()
                if (crouching) {
                    crouching = false
                    synchronized(inputLock) { inCrouchRequested = false }
                }
                startFinisher(target)
            }
        }

        sweepTargetGuard = if (settings.guardsEnabled && canMeleeInput && !isAimingDustBag && finisherTargetGuard == null && lockedGuard != null) {
            findSweepTargetGuard()
        } else null

        if (hellSweepPressed && canMeleeInput && !isFinishing && playerBalance >= SWEEP_BALANCE_COST) {
            val target = sweepTargetGuard ?: findSweepTargetGuard()
            if (target != null) {
                val fromGather = isGatheringDust
                isGatheringDust = false
                gatherDustProgress = 0f
                isAimingDustBag = false
                dustCamSettleTimer = 0f
                if (isWallLeaning) exitWallCover()
                if (crouching) {
                    crouching = false
                    synchronized(inputLock) { inCrouchRequested = false }
                }
                startHellSweep(target, enhanced = fromGather)
            }
        }

        kickTargetGuard = if (settings.guardsEnabled && canMeleeInput && !isAimingDustBag && lockedGuard != null) {
            findKickTargetGuard()
        } else null

        if (spinKickPressed && canMeleeInput && !isFinishing && !isHellSweeping && playerBalance >= KICK_BALANCE_COST) {
            val target = kickTargetGuard ?: findKickTargetGuard()
            if (target != null) {
                val fromGather = isGatheringDust
                isGatheringDust = false
                gatherDustProgress = 0f
                isAimingDustBag = false
                dustCamSettleTimer = 0f
                if (isWallLeaning) exitWallCover()
                if (crouching) {
                    crouching = false
                    synchronized(inputLock) { inCrouchRequested = false }
                }
                startSpinKick(target, enhanced = fromGather)
            } else if (canKickBreakableWall()) {
                val fromGather = isGatheringDust
                isGatheringDust = false
                gatherDustProgress = 0f
                isAimingDustBag = false
                dustCamSettleTimer = 0f
                if (isWallLeaning) exitWallCover()
                if (crouching) {
                    crouching = false
                    synchronized(inputLock) { inCrouchRequested = false }
                }
                startSpinKickBreakableWall(enhanced = fromGather)
            }
        }

        if (backJumpPressed && canMeleeInput && !isFinishing && !isHellSweeping && !isSpinKicking && !isAimingDustBag && !underLowCeiling && dodgeCooldownTimer <= 0f && playerBalance >= DODGE_BALANCE_COST) {
            val fromGather = isGatheringDust
            isGatheringDust = false
            gatherDustProgress = 0f
            if (isWallLeaning) exitWallCover()
            if (crouching) {
                crouching = false
                synchronized(inputLock) { inCrouchRequested = false }
            }
            startBackJump(joyX, enhanced = fromGather)
        }

        // Check nearby cover face when not climbing/mantling/dashing/sweeping/kicking/finishing/stepping/back-jumping/throwing
        nearbyCover = if (!isFinishing && !isHellSweeping && !isSpinKicking && !isBackJumping && !isDustThrowing && !isSteppingUp && !isClimbing && !isClimbLeaping && !isMantling && !isCoverDashing && grounded && wallCoverCooldown <= 0f) {
            findWallCoverCandidate(maxDist = 0.65f)
        } else null

        if (coverPressed && !isFinishing && !isHellSweeping && !isSpinKicking && !isBackJumping && !isDustThrowing && !isSteppingUp && !isClimbing && !isClimbLeaping && !isMantling && !isCoverDashing) {
            if (isAimingDustBag && !settings.weaponsDrawn) {
                // While aiming a dust bomb (in or out of cover), the Fire button throws it!
                isGatheringDust = false
                gatherDustProgress = 0f
                throwDustBag()
                isAimingDustBag = false
                dustCamSettleTimer = 0f
            } else if (isWallLeaning) {
                isGatheringDust = false
                gatherDustProgress = 0f
                val turnTarget = cornerTurnTarget
                val dashTarget = coverDashTarget
                when {
                    turnTarget != null -> startCoverDash(turnTarget, isCornerWrap = true)
                    dashTarget != null -> startCoverDash(dashTarget, isCornerWrap = false)
                    else -> exitWallCover()
                }
            } else {
                val cand = nearbyCover
                if (cand != null) {
                    isGatheringDust = false
                    gatherDustProgress = 0f
                    enterWallCover(cand)
                }
            }
        }

        // Handle Quick Item action (Dust Bomb / Dust Throw) with unsheathed lock & Gathering Dust enhanced override
        if (dustCancelPressed) {
            isAimingDustBag = false
            dustCamSettleTimer = 0f
        }
        if (dustActionPressed) {
            if (isGatheringDust || enhancedDustWindowTimer > 0f) {
                if (canMeleeInput && !isFinishing && !isHellSweeping && !isSpinKicking) {
                    isGatheringDust = false
                    gatherDustProgress = 0f
                    isAimingDustBag = false
                    dustCamSettleTimer = 0f
                    if (isWallLeaning) exitWallCover()
                    if (crouching) {
                        crouching = false
                        synchronized(inputLock) { inCrouchRequested = false }
                    }
                    enhancedDustWindowTimer = 0f
                    startDustThrow(enhanced = true)
                }
            } else if (settings.weaponsDrawn) {
                // Unsheathed stance locks normal items
                isAimingDustBag = false
                dustCamSettleTimer = 0f
            } else if (isClimbing || isClimbLeaping || isMantling || isCoverDashing) {
                isAimingDustBag = false
                dustCamSettleTimer = 0f
            } else if (selectedQuickItem == QuickItemType.DUST_THROW) {
                if (canMeleeInput && !isFinishing && !isHellSweeping && !isSpinKicking && dustThrowCooldown <= 0f) {
                    isAimingDustBag = false
                    dustCamSettleTimer = 0f
                    if (isWallLeaning) exitWallCover()
                    if (crouching) {
                        crouching = false
                        synchronized(inputLock) { inCrouchRequested = false }
                    }
                    startDustThrow(enhanced = false)
                }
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
        if (isClimbing || isClimbLeaping || isMantling || isCoverDashing || settings.weaponsDrawn) {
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
            climbVerticalDir = 0f
            isHangingOnLedge = false
            climbSnapTimer = 0f
        }
        when {
            isFinishing -> updateFinisher(dt)
            isHellSweeping -> updateHellSweep(dt)
            isSpinKicking -> updateSpinKick(dt)
            isDustThrowing -> updateDustThrow(dt)
            isGatheringDust -> updateGatherDust(dt)
            isBackJumping -> updateBackJump(dt)
            isCoverDashing -> updateCoverDash(dt)
            isMantling -> updateMantle(dt)
            isSteppingUp -> updateStepUp(dt)
            isClimbLeaping -> updateClimbLeap(dt)
            isClimbing -> updateClimbing(dt, joyX, joyY, jumpPressed, sprintHeld)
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

        // Gentle camera auto-follow behind strafing movement when not manually orbiting or locked on
        if (lockedGuard == null && settings.gentleCameraFollow && abs(camDx) < 0.05f && !isClimbing && !isClimbLeaping && !isMantling && !isWallLeaning && !isCoverDashing && !isAimingDustBag) {
            val joyMag = hypot(joyX, joyY)
            if (joyMag > 0.3f && abs(joyX) > 0.35f) {
                val followStrength = if (actionState == PlayerActionState.RUN) 1.6f else 0.7f
                camYaw = wrapAngleDeg(lerpAngleDeg(camYaw, playerYaw, (followStrength * dt * abs(joyX)).coerceIn(0f, 0.25f)))
            }
        }

        // Evaluate Courtyard Stealth Bushes concealment
        var inBush = false
        if (playerPos.y < 0.85f) {
            for (i in LevelData.grassPatches.indices) {
                val gp = LevelData.grassPatches[i]
                val dx = playerPos.x - gp.cx
                val dz = playerPos.z - gp.cz
                if (dx * dx + dz * dz <= gp.radius * gp.radius) {
                    inBush = true
                    break
                }
            }
        }
        inTallGrass = inBush

        // Prison Block 4 objective timers & pickup/exit checks
        if (!levelComplete) {
            levelElapsedSec += dt
        }
        if (breakableWallDustTimer > 0f) {
            breakableWallDustTimer = (breakableWallDustTimer - dt).coerceAtLeast(0f)
        }
        if (sewerLockedHintTimer > 0f) {
            sewerLockedHintTimer = (sewerLockedHintTimer - dt).coerceAtLeast(0f)
        }
        if (keyCollectedBannerTimer > 0f) {
            keyCollectedBannerTimer = (keyCollectedBannerTimer - dt).coerceAtLeast(0f)
        }
        if (!hasPrisonKeys) {
            val kd = hypot(playerPos.x - LevelData.PRISON_KEYS_POS.x, playerPos.z - LevelData.PRISON_KEYS_POS.z)
            if (kd <= 1.85f && abs(playerPos.y) < 1.2f) {
                hasPrisonKeys = true
                keyCollectedBannerTimer = 2.8f
                SoundEffects.playObjectiveChime()
            }
        }
        if (!levelComplete) {
            val ed = hypot(playerPos.x - LevelData.SEWER_EXIT_POS.x, playerPos.z - LevelData.SEWER_EXIT_POS.z)
            if (ed <= LevelData.SEWER_EXIT_RADIUS && abs(playerPos.y) < 0.9f) {
                if (hasPrisonKeys) {
                    levelComplete = true
                    SoundEffects.playEscape()
                } else {
                    sewerLockedHintTimer = 0.35f
                }
            }
        }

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

        // Character fades smoothly to dark 0.5s after entering cover while undetected, or briefly during shadow back-dash / blink kick
        val undetectedInCover = isWallLeaning && maxAlert < 0.18f && stealthLevel != StealthLevel.DETECTED && stealthLevel != StealthLevel.CAUTION
        val enhancedBlinkActive = (isSpinKicking && spinKickIsEnhanced && spinKickProgress < 0.14f) ||
            (isHellSweeping && hellSweepIsEnhanced && hellSweepProgress < 0.14f)
        if (enhancedBlinkActive) {
            playerShadowFade = smoothDamp(playerShadowFade, 0.48f, 34f, dt)
        } else if (isBackJumping && backJumpIsShadowDash) {
            val dashShade = sin(backJumpProgress * Math.PI.toFloat()).coerceIn(0f, 1f) * 0.28f
            playerShadowFade = smoothDamp(playerShadowFade, dashShade, 26f, dt)
        } else if (undetectedInCover) {
            coverDarkenTimer += dt
            val targetFade = if (coverDarkenTimer >= COVER_DARK_DELAY) 1f else 0f
            playerShadowFade = smoothDamp(playerShadowFade, targetFade, 5.8f, dt)
        } else {
            coverDarkenTimer = 0f
            playerShadowFade = smoothDamp(playerShadowFade, 0f, 10.5f, dt)
        }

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
        isClimbingLadder = false
        isClimbLeaping = false
        climbLeapIsLadder = false
        climbLeapProgress = 0f
        climbLeapTimer = 0f
        climbLeapBlock = null
        climbLeapFace = null
        climbStrafeDir = 0f
        climbVerticalDir = 0f
        isHangingOnLedge = false
        ledgeShimmyCycle = 0f
        fallElapsed = 0f
        landingRecoverTimer = 0f
        landingRecoverIntensity = 0f
        climbSnapTimer = 0f
        idleTime = 0f
        isSheathingAnim = false
        sheathAnimTimer = 0f
        sheathAnimProgress = 0f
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
        mantleFromSprint = false
        mantlePostVel = Vec3()
        lastGroundedY = 0f
        isSteppingUp = false
        stepUpTimer = 0f
        stepUpProgress = 0f
        stepUpHeightDelta = 0.3f
        stepUpPostVel = Vec3()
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
        isHellSweeping = false
        hellSweepIsEnhanced = false
        hellSweepProgress = 0f
        hellSweepSpinYaw = 0f
        sweepTargetGuard = null
        lockedGuard = null
        lockedOnBreakableWall = false
        spinKickTargetsBreakableWall = false
        activeSweepGuard = null
        hellSweepTimer = 0f
        hellSweepHitApplied = false
        hellSweepContactFlashTimer = 0f
        hellSweepAftermathTimer = 0f
        isFinishing = false
        finisherIsLethal = false
        finisherProgress = 0f
        finisherLeapY = 0f
        finisherImpactFlashTimer = 0f
        finisherAftermathTimer = 0f
        finisherTargetGuard = null
        activeFinisherGuard = null
        finisherTimer = 0f
        finisherImpactApplied = false
        isSpinKicking = false
        spinKickIsEnhanced = false
        spinKickProgress = 0f
        spinKickSpinYaw = 0f
        spinKickIsBlocked = false
        kickTargetGuard = null
        activeKickGuard = null
        spinKickTimer = 0f
        spinKickHitApplied = false
        kickImpactFlashTimer = 0f
        kickImpactWasBlocked = false
        kickAftermathTimer = 0f
        isBackJumping = false
        backJumpIsShadowDash = false
        dodgeDirection = DodgeDirection.BACK
        isPerfectDodge = false
        perfectDodgePendingGather = false
        perfectDodgeFlashTimer = 0f
        perfectDodgeCount = 0
        SoundEffects.stopEscape()
        backJumpProgress = 0f
        backJumpAftermathTimer = 0f
        backJumpTimer = 0f
        dodgeCooldownTimer = 0f
        dodgeIFrameTimer = 0f
        isGatheringDust = false
        gatherDustProgress = 0f
        gatherDustTimer = 0f
        enhancedDustWindowTimer = 0f
        isDustThrowing = false
        dustThrowActionProgress = 0f
        dustThrowIsEnhanced = false
        dustThrowActionTimer = 0f
        dustThrowHitApplied = false
        dustThrowSplashTimer = 0f
        coverDarkenTimer = 0f
        playerShadowFade = 0f
        guardSlamDustTimer = 0f
        combatShakeTimer = 0f
        combatShakeMag = 0f
        breakableWallBroken = false
        breakableWallDustTimer = 0f
        hasPrisonKeys = false
        levelComplete = false
        levelElapsedSec = 0f
        sewerLockedHintTimer = 0f
        keyCollectedBannerTimer = 0f
        smoothedCamClipDist = CAM_BASE_DIST
        synchronized(inputLock) {
            inCrouchRequested = false
            inBackJumpQueued = false
        }
        guards.forEach { g ->
            val start = g.def.waypoints.first()
            val next = g.def.waypoints.getOrElse(1) { start }
            g.pos = start
            g.yawDeg = yawFromDir(next.x - start.x, next.z - start.z)
            g.waitTimer = 0f
            g.waypointIndex = if (g.def.waypoints.size > 1) 1 else 0
            g.alertLevel = 0f
            g.seesPlayer = false
            g.stunTimer = 0f
            g.dustBlindedTimer = 0f
            g.evadeTimer = 0f
            g.fallState = GuardFallState.STANDING
            g.fallTimer = 0f
            g.fallAnimProgress = 0f
            g.sweepHitDirX = 0f
            g.sweepHitDirZ = 0f
            g.kickReactState = GuardKickReactState.NONE
            g.kickReactTimer = 0f
            g.kickReactDuration = 0f
            g.kickHitDirX = 0f
            g.kickHitDirZ = 0f
            g.shieldHp = GUARD_SHIELD_MAX_HITS
            g.shieldBroken = false
            g.shieldBreakTimer = 0f
            g.shieldBreakPos = Vec3()
            g.isAttacking = false
            g.attackTimer = 0f
            g.attackCooldown = 0f
            g.hasDealtDamageThisAttack = false
            g.hasPlayedAttackSound = false
            g.hp = GUARD_MAX_HP
            g.balance = GUARD_MAX_BALANCE
            g.balanceRegenDelay = 0f
            g.isBalanceBroken = false
            g.lastKnownPlayerPos = null
            g.memoryTimer = 0f
        }
        playerHp = PLAYER_MAX_HP
        playerBalance = PLAYER_MAX_BALANCE
        playerBalanceRegenDelay = 0f
        playerRespawnTimer = 0f
        playerStaggerTimer = 0f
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
        px = clamp(px, LevelData.WORLD_MIN_X + COVER_BACK_OFF, LevelData.WORLD_MAX_X - COVER_BACK_OFF)
        pz = clamp(pz, LevelData.WORLD_MIN_Z + COVER_BACK_OFF, LevelData.WORLD_MAX_Z - COVER_BACK_OFF)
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
        // Always resolve collisions against ALL solid walls during dash/turn so player can never clip through
        resolveHorizontalCollisionsInto(
            nextPos.x, prevPos.y, nextPos.z,
            outXZ = tmpXZ,
            ignoreBlock = null,
            radius = COVER_BACK_OFF - 0.015f,
            includeGuards = false,
            arenaBoundRadius = COVER_BACK_OFF
        )
        val pushDist = hypot(tmpXZ[0] - nextPos.x, tmpXZ[1] - nextPos.z)
        if (pushDist > 0.28f) {
            // Path was obstructed by a solid wall — stop safely on the current side
            playerPos = Vec3(tmpXZ[0], prevPos.y, tmpXZ[1])
            isCoverDashing = false
            activeDashTarget = null
            dashProgress = 0f
            horizontalSpeed = 0f
            actionState = if (crouching) PlayerActionState.CROUCH_IDLE else PlayerActionState.IDLE
            return
        }
        playerPos = Vec3(tmpXZ[0], prevPos.y, tmpXZ[1])
        horizontalSpeed = if (dt > 1e-4f) hypot(tmpXZ[0] - prevPos.x, tmpXZ[1] - prevPos.z) / dt else 0f

        // Face forward along travel tangent, then whip back cleanly onto destination cover normal near arrival
        val dx = tmpXZ[0] - prevPos.x
        val dz = tmpXZ[1] - prevPos.z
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
            // Confirm arrival is safely on the outward face of the destination wall (never teleport through)
            resolveHorizontalCollisionsInto(
                dashEndPos.x, prevPos.y, dashEndPos.z,
                outXZ = tmpXZ,
                ignoreBlock = null,
                radius = COVER_BACK_OFF - 0.015f,
                includeGuards = false,
                arenaBoundRadius = COVER_BACK_OFF
            )
            val arrErr = hypot(tmpXZ[0] - dashEndPos.x, tmpXZ[1] - dashEndPos.z)
            if (arrErr > 0.22f) {
                horizontalSpeed = 0f
                actionState = if (crouching) PlayerActionState.CROUCH_IDLE else PlayerActionState.IDLE
                return
            }
            playerPos = Vec3(tmpXZ[0], dashEndPos.y, tmpXZ[1])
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
        val sameWallFlags = if (activeFace != null) {
            collectConnectedSameWallFlags(sourceBlock, activeFace, playerPos.y, planeTol = 0.42f, gapTol = 0.25f)
        } else {
            BooleanArray(LevelData.blocks.size)
        }

        for (bi in LevelData.blocks.indices) {
            val block = LevelData.blocks[bi]
            if (!isBlockActive(block)) continue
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

                    // Ensure the entire curved dash arc stays strictly clear of ALL solid walls (including sourceBlock!)
                    val pyProbe = playerPos.y + 0.55f
                    val arcClear = isDashCurveClear(playerPos.x, playerPos.z, cx, cz, ax, az, pyProbe, radius = COVER_BACK_OFF - 0.015f)
                    if (!arcClear) continue
                    val lx = ax + normal.x * 0.12f
                    val lz = az + normal.z * 0.12f
                    val lineClear = isDashSegmentClearRaw(probeOrigin.x, probeOrigin.y, probeOrigin.z, cx, pyProbe, cz, null) &&
                        isDashSegmentClearRaw(cx, pyProbe, cz, lx, pyProbe, lz, null)
                    if (!lineClear) continue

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
        ignoreBlock: WorldBlock?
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
            if (ignoreBlock != null && block === ignoreBlock) continue
            val hit = block.bounds.rayIntersectF(fx, fy, fz, rx, ry, rz, dist - 0.12f)
            if (hit > 0.04f) return false
        }
        return true
    }

    /** Samples points along a quadratic Bezier dash/corner-turn arc and ensures zero penetration of any solid wall. */
    private fun isDashCurveClear(
        sx: Float, sz: Float,
        cx: Float, cz: Float,
        ex: Float, ez: Float,
        probeY: Float,
        radius: Float = 0.22f,
        steps: Int = 10
    ): Boolean {
        for (step in 1 until steps) {
            val t = step.toFloat() / steps.toFloat()
            val u = 1f - t
            val px = u * u * sx + 2f * u * t * cx + t * t * ex
            val pz = u * u * sz + 2f * u * t * cz + t * t * ez
            for (bi in LevelData.blocks.indices) {
                val b = LevelData.blocks[bi].bounds
                if (probeY <= b.minY + 0.05f || probeY >= b.maxY - 0.05f) continue
                if (b.intersectsXZ(px, pz, radius)) return false
            }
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

        // Pulling decisively away from the wall along the outward normal exits cover cleanly
        val pullOutDot = moveVec.x * activeCoverNormal.x + moveVec.z * activeCoverNormal.z
        if (jumpPressed || (joyMag > 0.62f && pullOutDot > 0.72f)) {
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

        val desiredNx = playerPos.x + wallRight.x * slideSpeed * dt
        val desiredNz = playerPos.z + wallRight.z * slideSpeed * dt
        var nx = desiredNx
        var nz = desiredNz

        // Treat all flush coplanar blocks touching along the same face as ONE continuous cover wall
        val wallFlags = collectConnectedSameWallFlags(block, face, playerPos.y, planeTol = 0.22f, gapTol = 0.22f, minHeight = 0.68f)
        var connectedCount = 0
        var spanMin = when (face) {
            ClimbFace.NORTH, ClimbFace.SOUTH -> block.bounds.minX
            ClimbFace.WEST, ClimbFace.EAST -> block.bounds.minZ
        }
        var spanMax = when (face) {
            ClimbFace.NORTH, ClimbFace.SOUTH -> block.bounds.maxX
            ClimbFace.WEST, ClimbFace.EAST -> block.bounds.maxZ
        }
        for (i in LevelData.blocks.indices) {
            if (!wallFlags[i]) continue
            connectedCount++
            val sb = LevelData.blocks[i].bounds
            when (face) {
                ClimbFace.NORTH, ClimbFace.SOUTH -> {
                    if (sb.minX < spanMin) spanMin = sb.minX
                    if (sb.maxX > spanMax) spanMax = sb.maxX
                }
                ClimbFace.WEST, ClimbFace.EAST -> {
                    if (sb.minZ < spanMin) spanMin = sb.minZ
                    if (sb.maxZ > spanMax) spanMax = sb.maxZ
                }
            }
        }
        val totalSpan = spanMax - spanMin
        val margin = min(0.32f, max(0.02f, totalSpan * 0.5f - 0.02f))
        var distToLeft = 9f
        var distToRight = 9f
        when (face) {
            ClimbFace.NORTH, ClimbFace.SOUTH -> {
                nx = clamp(nx, spanMin + margin, spanMax - margin)
                val dMin = nx - spanMin
                val dMax = spanMax - nx
                if (wallRight.x > 0f) { distToRight = dMax; distToLeft = dMin }
                else { distToRight = dMin; distToLeft = dMax }
            }
            ClimbFace.WEST, ClimbFace.EAST -> {
                nz = clamp(nz, spanMin + margin, spanMax - margin)
                val dMin = nz - spanMin
                val dMax = spanMax - nz
                if (wallRight.z > 0f) { distToRight = dMax; distToLeft = dMin }
                else { distToRight = dMin; distToLeft = dMax }
            }
        }

        // Seamless segment handoff as player slides across adjacent flush blocks of the same wall
        var curBlock: WorldBlock = block
        val alongPos = if (face == ClimbFace.NORTH || face == ClimbFace.SOUTH) nx else nz
        val curMin = if (face == ClimbFace.NORTH || face == ClimbFace.SOUTH) block.bounds.minX else block.bounds.minZ
        val curMax = if (face == ClimbFace.NORTH || face == ClimbFace.SOUTH) block.bounds.maxX else block.bounds.maxZ
        if (alongPos < curMin || alongPos > curMax) {
            for (i in LevelData.blocks.indices) {
                if (!wallFlags[i]) continue
                val cand = LevelData.blocks[i]
                val cb = cand.bounds
                val cMin = if (face == ClimbFace.NORTH || face == ClimbFace.SOUTH) cb.minX else cb.minZ
                val cMax = if (face == ClimbFace.NORTH || face == ClimbFace.SOUTH) cb.maxX else cb.maxZ
                if (alongPos >= cMin - 0.02f && alongPos <= cMax + 0.02f) {
                    curBlock = cand
                    activeCoverBlock = cand
                    break
                }
            }
        }
        val b = curBlock.bounds

        // Prevent sliding sideways into perpendicular walls, crates, pillars, or braziers
        // while ignoring internal seams between connected flush segments of this wall.
        // Use slim shoulder clearance (0.30f) along the wall face so inner corners stay reachable.
        val preColX = nx
        val preColZ = nz
        resolveHorizontalCollisionsInto(
            nx, playerPos.y, nz,
            outXZ = tmpXZ,
            ignoreBlock = curBlock,
            radius = 0.30f,
            arenaBoundRadius = COVER_BACK_OFF,
            ignoreBlocks = wallFlags
        )
        nx = tmpXZ[0]
        nz = tmpXZ[1]
        val blockedBySideWall = hypot(nx - preColX, nz - preColZ) > 0.015f
        // Re-lock perpendicular distance to cover face for buttery drift-free sliding
        when (face) {
            ClimbFace.WEST -> nx = min(nx, b.minX - COVER_BACK_OFF)
            ClimbFace.EAST -> nx = max(nx, b.maxX + COVER_BACK_OFF)
            ClimbFace.NORTH -> nz = min(nz, b.minZ - COVER_BACK_OFF)
            ClimbFace.SOUTH -> nz = max(nz, b.maxZ + COVER_BACK_OFF)
        }
        nx = clamp(nx, LevelData.WORLD_MIN_X + COVER_BACK_OFF, LevelData.WORLD_MAX_X - COVER_BACK_OFF)
        nz = clamp(nz, LevelData.WORLD_MIN_Z + COVER_BACK_OFF, LevelData.WORLD_MAX_Z - COVER_BACK_OFF)

        val actualDx = nx - playerPos.x
        val actualDz = nz - playerPos.z
        val actualSignedSlide = if (dt > 1e-4f) (actualDx * wallRight.x + actualDz * wallRight.z) / dt else 0f
        val actualSlideSpeed = abs(actualSignedSlide)

        if (actualSlideSpeed > 0.12f) {
            wallSlideDir = if (actualSignedSlide > 0f) 1f else -1f
            wallSlideCycle += dt * actualSlideSpeed * 9.45f
        }

        // Check if either outer end of this wall is actually blocked by a perpendicular wall (inner corner)
        val probeOff = 0.42f
        val leftProbeX = when (face) {
            ClimbFace.NORTH, ClimbFace.SOUTH -> if (wallRight.x > 0f) spanMin - probeOff else spanMax + probeOff
            else -> nx
        }
        val leftProbeZ = when (face) {
            ClimbFace.WEST, ClimbFace.EAST -> if (wallRight.z > 0f) spanMin - probeOff else spanMax + probeOff
            else -> nz
        }
        val rightProbeX = when (face) {
            ClimbFace.NORTH, ClimbFace.SOUTH -> if (wallRight.x > 0f) spanMax + probeOff else spanMin - probeOff
            else -> nx
        }
        val rightProbeZ = when (face) {
            ClimbFace.WEST, ClimbFace.EAST -> if (wallRight.z > 0f) spanMax + probeOff else spanMin - probeOff
            else -> nz
        }
        val leftEndOpen = isPointClearOfOtherBlocks(leftProbeX, playerPos.y + 0.55f, leftProbeZ, wallFlags)
        val rightEndOpen = isPointClearOfOtherBlocks(rightProbeX, playerPos.y + 0.55f, rightProbeZ, wallFlags)

        // Never corner-peek or turn into a solid perpendicular wall at an inner corner
        val atLeftEdge = leftEndOpen && !blockedBySideWall && distToLeft <= margin + 0.12f
        val atRightEdge = rightEndOpen && !blockedBySideWall && distToRight <= margin + 0.12f
        isCornerPeek = atLeftEdge || atRightEdge
        wallCornerSide = when {
            atRightEdge && atLeftEdge -> if (distToRight <= distToLeft) 1f else -1f
            atRightEdge -> 1f
            atLeftEdge -> -1f
            else -> 0f
        }

        if (isLowCoverBlock(curBlock)) {
            crouching = true
        }
        playerPos = Vec3(nx, playerPos.y, nz)
        horizontalSpeed = actualSlideSpeed
        // Strictly lock player orientation back-to-wall while leaning (no turning off the wall line)
        playerYaw = yawFromDir(activeCoverNormal.x, activeCoverNormal.z)
        actionState = if (crouching) PlayerActionState.WALL_LEAN_CROUCH else PlayerActionState.WALL_LEAN

        // Stop cover-dash aiming completely while in cover dust-throw state
        if (isAimingDustBag) {
            cornerTurnTarget = null
            cornerTurnSide = 0f
            coverDashTarget = null
            reachableDashTargetsBuf.clear()
            return
        }

        // Disable corner turning on continuous multi-block walls, courtyard ruined walls, and perimeter walls
        // so you walk straight back and forth alongside them without turning around corners.
        cornerTurnTarget = null
        cornerTurnSide = 0f
        val allowCornerTurnOnBlock = connectedCount == 1 &&
            !curBlock.id.startsWith("wall_") &&
            !curBlock.id.startsWith("left_ruin_") &&
            !curBlock.id.startsWith("mid_ruin_") &&
            !curBlock.id.startsWith("back_link_") &&
            !curBlock.id.startsWith("hall_") &&
            curBlock.id != "watch_tower"

        val atVeryLeftEdge = atLeftEdge && distToLeft <= margin + 0.05f
        val atVeryRightEdge = atRightEdge && distToRight <= margin + 0.05f
        val desiredTurnSide = when {
            allowCornerTurnOnBlock && atVeryRightEdge && slideInput > 0.25f -> 1f
            allowCornerTurnOnBlock && atVeryLeftEdge && slideInput < -0.25f -> -1f
            else -> 0f
        }
        val turnTarget = if (desiredTurnSide != 0f) findCornerTurnTarget(curBlock, face, desiredTurnSide) else null
        if (turnTarget != null) {
            cornerTurnTarget = turnTarget
            cornerTurnSide = desiredTurnSide
            coverDashTarget = null
            reachableDashTargetsBuf.clear()
        } else {
            val canSearchDash = isCornerPeek ||
                distToLeft <= margin + 0.68f ||
                distToRight <= margin + 0.68f ||
                totalSpan <= 2.6f
            if (canSearchDash) {
                coverDashTarget = findCoverDashTarget(curBlock)
            } else {
                coverDashTarget = null
                reachableDashTargetsBuf.clear()
            }
        }
    }

    private fun isPointClearOfOtherBlocks(x: Float, y: Float, z: Float, ignoreBlocks: BooleanArray): Boolean {
        for (i in LevelData.blocks.indices) {
            if (ignoreBlocks[i]) continue
            val b = LevelData.blocks[i].bounds
            if (y <= b.minY + 0.05f || y >= b.maxY - 0.05f) continue
            if (b.intersectsXZ(x, z, 0.22f)) return false
        }
        return true
    }

    private fun collectConnectedSameWallFlags(
        sourceBlock: WorldBlock,
        face: ClimbFace,
        playerY: Float,
        planeTol: Float,
        gapTol: Float,
        minHeight: Float = 0.85f
    ): BooleanArray {
        val flags = BooleanArray(LevelData.blocks.size)
        val srcIdx = LevelData.blocks.indexOf(sourceBlock)
        if (srcIdx < 0) return flags
        flags[srcIdx] = true
        var changed = true
        while (changed) {
            changed = false
            for (i in LevelData.blocks.indices) {
                if (!flags[i]) continue
                val a = LevelData.blocks[i]
                if (!a.allowWallCover) continue
                val ab = a.bounds
                val aPlane = when (face) {
                    ClimbFace.SOUTH -> ab.maxZ
                    ClimbFace.NORTH -> ab.minZ
                    ClimbFace.EAST -> ab.maxX
                    ClimbFace.WEST -> ab.minX
                }
                for (j in LevelData.blocks.indices) {
                    if (flags[j]) continue
                    val bObj = LevelData.blocks[j]
                    if (!bObj.allowWallCover) continue
                    val bb = bObj.bounds
                    if (bb.maxY - playerY < minHeight || bb.minY > playerY + 0.15f) continue
                    val bPlane = when (face) {
                        ClimbFace.SOUTH -> bb.maxZ
                        ClimbFace.NORTH -> bb.minZ
                        ClimbFace.EAST -> bb.maxX
                        ClimbFace.WEST -> bb.minX
                    }
                    if (abs(aPlane - bPlane) > planeTol) continue
                    val touchesAlongWall = when (face) {
                        ClimbFace.NORTH, ClimbFace.SOUTH ->
                            bb.minX <= ab.maxX + gapTol && bb.maxX >= ab.minX - gapTol
                        ClimbFace.EAST, ClimbFace.WEST ->
                            bb.minZ <= ab.maxZ + gapTol && bb.maxZ >= ab.minZ - gapTol
                    }
                    if (touchesAlongWall) {
                        flags[j] = true
                        changed = true
                    }
                }
            }
        }
        return flags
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

        // Verify adjacent side landing spot is strictly clear of ALL neighboring walls/crates & perimeter bounds
        resolveHorizontalCollisionsInto(
            landX, playerPos.y, landZ,
            outXZ = tmpXZ,
            ignoreBlock = null,
            radius = COVER_BACK_OFF,
            includeGuards = false,
            arenaBoundRadius = COVER_BACK_OFF
        )
        if (hypot(tmpXZ[0] - landX, tmpXZ[1] - landZ) > 0.04f) return null

        // Outer corner Bezier control point wraps smoothly outside the obstacle corner
        val pad = COVER_BACK_OFF + 0.18f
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
        // Ensure wrap control point AND every sampled point along the turn arc stays outside ALL solid blocks
        if (!isDashCurveClear(playerPos.x, playerPos.z, cornerX, cornerZ, landX, landZ, pyProbe, radius = COVER_BACK_OFF - 0.015f) ||
            !isDashSegmentClearRaw(playerPos.x, pyProbe, playerPos.z, cornerX, pyProbe, cornerZ, null) ||
            !isDashSegmentClearRaw(cornerX, pyProbe, cornerZ, landX, pyProbe, landZ, null)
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

        // Determine target speed (joystick walks only; holding the Run button engages sprint)
        val sprinting = sprintHeld && !crouching && joyMag > 0.25f && grounded
        val targetSpeed = when {
            playerStaggerTimer > 0f -> 0f
            crouching -> CROUCH_SPEED * joyMag
            sprinting -> RUN_SPEED * joyMag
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

        // Stay locked facing target whenever locked on; otherwise face movement direction
        val locked = lockedGuard
        if (locked != null) {
            val ldx = locked.pos.x - playerPos.x
            val ldz = locked.pos.z - playerPos.z
            if (hypot(ldx, ldz) > 0.05f) {
                val lockYaw = yawFromDir(ldx, ldz)
                val yawDiff = wrapAngleDeg(lockYaw - playerYaw)
                playerYaw = wrapAngleDeg(lerpAngleDeg(playerYaw, lockYaw, (18f * dt).coerceIn(0f, 1f)))
                val strafeLean = clamp(joyX * (if (sprinting) 9f else 5f) + yawDiff * 0.12f, -12f, 12f)
                turnLean = smoothDamp(turnLean, strafeLean, 9f, dt)
            } else {
                turnLean = smoothDamp(turnLean, 0f, 9f, dt)
            }
        } else if (joyMag > 0.12f) {
            val targetYaw = yawFromDir(moveDir.x, moveDir.z)
            val yawDiff = wrapAngleDeg(targetYaw - playerYaw)
            turnLean = smoothDamp(turnLean, clamp(yawDiff * 0.22f, -14f, 14f) * (if (sprinting) 1f else 0.45f), 8f, dt)
            playerYaw = wrapAngleDeg(lerpAngleDeg(playerYaw, targetYaw, (13f * dt).coerceIn(0f, 1f)))
        } else {
            turnLean = smoothDamp(turnLean, 0f, 9f, dt)
        }

        // Only run-climb when holding the Run button and colliding/running into a climbable wall or ladder
        if (grounded && !underLowCeiling && climbCooldown <= 0f && joyMag > 0.25f && !crouching) {
            if (sprintHeld) {
                val sprintClimb = findClimbCandidate(moveDir, maxDist = 0.42f)
                if (sprintClimb != null) {
                    val onLadder = isPlayerOnLadderFace(sprintClimb.block, sprintClimb.face, playerPos.x, playerPos.z)
                    val intoDot = moveDir.x * (-sprintClimb.normal.x) + moveDir.z * (-sprintClimb.normal.z)
                    val topDelta = sprintClimb.block.bounds.maxY - playerPos.y
                    if (intoDot >= 0.40f) {
                        if (!onLadder &&
                            topDelta > STEP_OVER_MAX_HEIGHT &&
                            topDelta < MAX_JUMP_GRAB_HEIGHT &&
                            hasLedgeLandingClearance(sprintClimb.block, sprintClimb.face)
                        ) {
                            landingRecoverTimer = 0f
                            fallElapsed = 0f
                            startMantle(sprintClimb.block, sprintClimb.face, sprintClimb.normal, fromSprint = true)
                            return
                        } else if (onLadder) {
                            landingRecoverTimer = 0f
                            fallElapsed = 0f
                            startClimb(sprintClimb)
                            return
                        }
                    }
                }
            } else {
                // Allow stepping directly onto a ladder face when pushing straight against the rungs
                val ladderCand = findClimbCandidate(moveDir, maxDist = 0.16f)
                if (ladderCand != null && isPlayerOnLadderFace(ladderCand.block, ladderCand.face, playerPos.x, playerPos.z)) {
                    val intoDot = moveDir.x * (-ladderCand.normal.x) + moveDir.z * (-ladderCand.normal.z)
                    if (intoDot >= 0.62f) {
                        landingRecoverTimer = 0f
                        fallElapsed = 0f
                        startClimb(ladderCand)
                        return
                    }
                }
            }
        }

        if (jumpPressed) {
            val climb = nearbyClimb
            if (climb != null && !underLowCeiling) {
                val topDelta = climb.block.bounds.maxY - playerPos.y
                val onLadder = isPlayerOnLadderFace(climb.block, climb.face, playerPos.x, playerPos.z)
                if (!onLadder && topDelta in 0.22f..SHORT_WALL_AUTO_MANTLE_MAX &&
                    (climb.block.autoMantle || sprintHeld) && hasLedgeLandingClearance(climb.block, climb.face)
                ) {
                    landingRecoverTimer = 0f
                    fallElapsed = 0f
                    startMantle(climb.block, climb.face, climb.normal, fromSprint = sprintHeld)
                    return
                } else if (!onLadder && topDelta > SHORT_WALL_AUTO_MANTLE_MAX && topDelta < MAX_JUMP_GRAB_HEIGHT &&
                    hasLedgeLandingClearance(climb.block, climb.face)
                ) {
                    landingRecoverTimer = 0f
                    fallElapsed = 0f
                    if (sprintHeld) {
                        startMantle(climb.block, climb.face, climb.normal, fromSprint = true)
                    } else {
                        startClimb(climb)
                    }
                    return
                } else if (topDelta > SHORT_WALL_AUTO_MANTLE_MAX && onLadder) {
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

        // Auto-grab climb wall mid-air when holding into any climbable obstacle or ladder
        if (!grounded && climbCooldown <= 0f) {
            if (playerVel.y <= 0.25f && tryAutoGrabTopLadder()) {
                fallElapsed = 0f
                return
            }
            if (joyMag > 0.22f) {
                val airClimb = findClimbCandidate(moveDir, maxDist = 0.58f)
                if (airClimb != null && isFaceClimbable(airClimb.block, airClimb.face)) {
                    val topDelta = airClimb.block.bounds.maxY - playerPos.y
                    val topFromFloor = airClimb.block.bounds.maxY - lastGroundedY
                    val onLadder = isPlayerOnLadderFace(airClimb.block, airClimb.face, playerPos.x, playerPos.z)
                    if (!onLadder && topDelta in 0.15f..SHORT_WALL_AUTO_MANTLE_MAX && airClimb.block.autoMantle &&
                        hasLedgeLandingClearance(airClimb.block, airClimb.face)
                    ) {
                        fallElapsed = 0f
                        startMantle(airClimb.block, airClimb.face, airClimb.normal, fromSprint = sprintHeld)
                        return
                    } else if (topDelta > SHORT_WALL_AUTO_MANTLE_MAX && playerVel.y < 4.5f &&
                        (onLadder || (topFromFloor < MAX_JUMP_GRAB_HEIGHT && hasLedgeLandingClearance(airClimb.block, airClimb.face)))
                    ) {
                        fallElapsed = 0f
                        startClimb(airClimb)
                        return
                    }
                }
            }
        }

        // Automatically step over small obstacles up to 35% of player height with dedicated STEP_UP animation
        if (grounded && !underLowCeiling && !isAimingDustBag && joyMag > 0.25f) {
            val stepTarget = findStepUpTarget(moveDir)
            if (stepTarget != null) {
                startStepUp(stepTarget.first, stepTarget.second, stepTarget.third, moveDir, targetSpeed)
                return
            }
        }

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
        val minX = LevelData.WORLD_MIN_X + exitOuterEase
        val maxX = LevelData.WORLD_MAX_X - exitOuterEase
        val minZ = LevelData.WORLD_MIN_Z + exitOuterEase
        val maxZ = LevelData.WORLD_MAX_Z - exitOuterEase
        if (nx <= minX && curVx < 0f) curVx = 0f
        if (nx >= maxX && curVx > 0f) curVx = 0f
        if (nz <= minZ && curVz < 0f) curVz = 0f
        if (nz >= maxZ && curVz > 0f) curVz = 0f
        nx = clamp(nx, minX, maxX)
        nz = clamp(nz, minZ, maxZ)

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
            playerStaggerTimer > 0f -> PlayerActionState.STAGGER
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
                        spawnRipple(playerPos.x, playerPos.y + 0.03f, playerPos.z, 2.5f, loud = true)
                    }
                    PlayerActionState.WALK -> {
                        footstepTimer = 0.44f
                        spawnRipple(playerPos.x, playerPos.y + 0.03f, playerPos.z, 1.6f, loud = false)
                    }
                    PlayerActionState.CROUCH_WALK -> {
                        footstepTimer = 0.56f
                        // Crouch walking emits no alertable sound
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
        px = clamp(px, LevelData.WORLD_MIN_X + PLAYER_RADIUS, LevelData.WORLD_MAX_X - PLAYER_RADIUS)
        pz = clamp(pz, LevelData.WORLD_MIN_Z + PLAYER_RADIUS, LevelData.WORLD_MAX_Z - PLAYER_RADIUS)

        // Hang-grab the TOP LEDGE of high walls (hands hooked over the top lip) rather than grabbing mid-wall!
        val ledgeTopY = getBlockLedgeTopY(candidate.block, px, pz)
        val hangY = max(b.minY + 0.08f, ledgeTopY - 1.535f)
        val onLadder = isPlayerOnLadderFace(candidate.block, candidate.face, px, pz)
        if (onLadder) {
            getLadderAnchorXZ(candidate.block, candidate.face)?.let { anchor ->
                px = anchor.first
                pz = anchor.second
            }
        }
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
        isClimbingLadder = false
        climbLeapIsLadder = onLadder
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
            isClimbingLadder = climbLeapIsLadder
            climbLeapIsLadder = false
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

    private fun updateClimbing(dt: Float, joyX: Float, joyY: Float, jumpPressed: Boolean, sprintHeld: Boolean = false) {
        val block = activeClimbBlock
        val face = activeClimbFace
        if (block == null || face == null || !isFaceClimbable(block, face)) {
            isClimbing = false
            isClimbingLadder = false
            isHangingOnLedge = false
            activeClimbBlock = null
            activeClimbFace = null
            climbSnapTimer = 0f
            return
        }

        // Tangential right axis when facing INTO the wall
        val intoWall = Vec3(-climbNormal.x, 0f, -climbNormal.z)
        val climbRight = Vec3(-intoWall.z, 0f, intoWall.x) // cross(intoWall, up)
        val onLadder = isClimbingLadder || isPlayerOnLadderFace(block, face, playerPos.x, playerPos.z)
        isClimbingLadder = onLadder

        val climbUpVel = joyY * CLIMB_SPEED
        val strafeVel = if (onLadder) 0f else joyX * CLIMB_STRAFE_SPEED

        // Face straight into wall / ladder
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

        if (onLadder) {
            // Strictly lock horizontal position onto the ladder rail center — only up/down allowed!
            getLadderAnchorXZ(block, face)?.let { anchor ->
                nx = anchor.first
                nz = anchor.second
            }
        } else {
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
        }

        val ledgeTopY = getBlockLedgeTopY(block, nx, nz)

        // Mantle over the top ledge when reaching the top and pushing up, holding Run, or pressing Vault!
        if (ny >= ledgeTopY - 1.66f && (joyY > 0.25f || sprintHeld || jumpPressed)) {
            startMantle(block, face, climbNormal, fromSprint = sprintHeld)
            return
        }

        // Jump off / push away from stone ledge (disabled mid-ladder so ladder movement is strictly up/down)
        if (!onLadder && jumpPressed && joyY <= 0.25f) {
            isClimbing = false
            isClimbingLadder = false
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
            isClimbingLadder = false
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
        horizontalSpeed = if (onLadder) abs(climbUpVel) else hypot(strafeVel, climbUpVel)
        climbStrafeDir = if (onLadder) 0f else smoothDamp(climbStrafeDir, if (abs(joyX) > 0.10f) joyX else 0f, 10f, dt)
        if (!onLadder && isHangingOnLedge && abs(joyX) > 0.10f) {
            ledgeShimmyCycle += dt * abs(strafeVel) * 5.2f
        }
        val twoPi = (Math.PI * 2.0).toFloat()
        if (onLadder) {
            climbVerticalDir = when {
                climbUpVel > 0.08f -> 1f
                climbUpVel < -0.08f -> -1f
                else -> 0f
            }
            if (abs(climbUpVel) > 0.08f) {
                // Synchronize 1 full 2-rung stride cycle (2*PI) to 2 * 0.38m = 0.76m ladder pitch
                climbCycle += dt * climbUpVel * (twoPi / 0.76f)
            } else {
                // Settle onto the nearest alternating staggered rung hold (cos=0, sin=±1)
                val halfPi = (Math.PI * 0.5).toFloat()
                val nearestHold = kotlin.math.round((climbCycle - halfPi) / Math.PI.toFloat()) * Math.PI.toFloat() + halfPi
                climbCycle = smoothDamp(climbCycle, nearestHold, 8.5f, dt)
            }
        } else if (horizontalSpeed > 0.10f) {
            climbVerticalDir = 0f
            climbCycle += dt * horizontalSpeed * 1.45f
        } else {
            climbVerticalDir = 0f
            // Gently settle onto the nearest stable 4-point climber hold pose when paused on wall
            val holdOffset = twoPi * 0.75f
            val nearestHold = kotlin.math.round((climbCycle - holdOffset) / twoPi) * twoPi + holdOffset
            climbCycle = smoothDamp(climbCycle, nearestHold, 7.5f, dt)
        }
        actionState = PlayerActionState.CLIMB
    }

    private fun startMantle(block: WorldBlock, face: ClimbFace, normal: Vec3, fromSprint: Boolean = false) {
        isClimbing = false
        isClimbingLadder = false
        isClimbLeaping = false
        climbLeapIsLadder = false
        climbLeapProgress = 0f
        isHangingOnLedge = false
        climbSnapTimer = 0f
        isMantling = true
        activeClimbBlock = null
        activeClimbFace = null
        climbStrafeDir = 0f
        mantleNormal = normal
        val heightDelta = block.bounds.maxY - playerPos.y
        mantleIsLowVault = heightDelta <= 1.25f
        mantleFromSprint = fromSprint
        mantleTimer = 0f
        mantleProgress = 0f
        mantleDuration = when {
            fromSprint && mantleIsLowVault -> 0.46f
            fromSprint -> 0.62f
            mantleIsLowVault -> 0.64f
            else -> 0.84f
        }

        // Push start slightly clear of the vertical face so knees/boots never clip during vertical rise
        val b = block.bounds
        val clearDist = CLIMB_STAND_OFF + 0.06f
        val startPadX = min(0.38f, b.sizeX * 0.45f)
        val startPadZ = min(0.38f, b.sizeZ * 0.45f)
        val startX = when (face) {
            ClimbFace.WEST -> min(playerPos.x, b.minX - clearDist)
            ClimbFace.EAST -> max(playerPos.x, b.maxX + clearDist)
            else -> clamp(playerPos.x, b.minX + startPadX, b.maxX - startPadX)
        }
        val startZ = when (face) {
            ClimbFace.NORTH -> min(playerPos.z, b.minZ - clearDist)
            ClimbFace.SOUTH -> max(playerPos.z, b.maxZ + clearDist)
            else -> clamp(playerPos.z, b.minZ + startPadZ, b.maxZ - startPadZ)
        }
        mantleStart = Vec3(startX, playerPos.y, startZ)

        val intoWall = Vec3(-normal.x, 0f, -normal.z)
        val depthAcross = when (face) {
            ClimbFace.NORTH, ClimbFace.SOUTH -> b.sizeZ
            ClimbFace.EAST, ClimbFace.WEST -> b.sizeX
        }
        val inset = min(if (fromSprint) 0.48f else 0.45f, depthAcross * 0.50f)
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
        // Finish cleanly perched on top of the wall (STAYS ON TOP); held stick will smoothly resume movement
        mantlePostVel = Vec3()
        playerPos = mantleStart
        playerYaw = yawFromDir(intoWall.x, intoWall.z)
        playerVel = Vec3()
        actionState = PlayerActionState.MANTLE
        spawnRipple(tx, landedY + 0.03f, tz, if (fromSprint) 1.65f else 1.35f, loud = fromSprint)
    }

    private fun updateMantle(dt: Float) {
        mantleTimer += dt
        val t = (mantleTimer / mantleDuration).coerceIn(0f, 1f)
        mantleProgress = t

        val upT: Float
        val fwdT: Float
        val outwardArc: Float
        val topArc: Float
        if (mantleFromSprint && mantleIsLowVault) {
            // Short Wall 8-step running climb: step plant -> hand&foot launch -> knee hoist -> stay on top
            upT = (t / 0.56f).coerceIn(0f, 1f)
            fwdT = ((t - 0.22f) / 0.62f).coerceIn(0f, 1f)
            outwardArc = sin(upT * kotlin.math.PI).toFloat() * 0.055f
            topArc = sin(fwdT * kotlin.math.PI).toFloat() * 0.050f
        } else if (mantleFromSprint) {
            // High Wall 8-step running climb: wall foot plant -> vertical drive -> ledge grab -> pull-up & leg hook -> stay on top
            upT = (t / 0.64f).coerceIn(0f, 1f)
            fwdT = ((t - 0.42f) / 0.46f).coerceIn(0f, 1f)
            outwardArc = sin(upT * kotlin.math.PI).toFloat() * 0.065f
            topArc = sin(fwdT * kotlin.math.PI).toFloat() * 0.055f
        } else {
            // Standard quiet ledge pull-up
            upT = (t / 0.48f).coerceIn(0f, 1f)
            fwdT = ((t - 0.42f) / 0.40f).coerceIn(0f, 1f)
            outwardArc = sin(upT * kotlin.math.PI).toFloat() * 0.085f
            topArc = sin(fwdT * kotlin.math.PI).toFloat() * 0.055f
        }
        val smoothUp = upT * upT * (3f - 2f * upT)
        val smoothFwd = fwdT * fwdT * (3f - 2f * fwdT)

        playerPos = Vec3(
            x = lerp(mantleStart.x, mantleEnd.x, smoothFwd) + mantleNormal.x * outwardArc,
            y = lerp(mantleStart.y, mantleEnd.y, smoothUp) + topArc,
            z = lerp(mantleStart.z, mantleEnd.z, smoothFwd) + mantleNormal.z * outwardArc
        )
        horizontalSpeed = if (mantleFromSprint) {
            if (t < 0.80f) RUN_SPEED * 0.72f else lerp(RUN_SPEED * 0.72f, 0.4f, (t - 0.80f) / 0.20f)
        } else 2.4f
        actionState = PlayerActionState.MANTLE
        if (t >= 1f) {
            isMantling = false
            mantleProgress = 0f
            val carry = mantlePostVel
            mantleFromSprint = false
            mantlePostVel = Vec3()
            grounded = true
            climbCooldown = 0.28f
            playerPos = mantleEnd
            playerVel = carry
        }
    }

    private fun isPlayerOnLadderFace(block: WorldBlock, face: ClimbFace, px: Float, pz: Float): Boolean {
        if (!block.hasLadder) return false
        val b = block.bounds
        return if (block.id == "watch_tower") {
            if (face != ClimbFace.SOUTH) return false
            val ladderX = b.centerX + 0.90f
            abs(px - ladderX) <= 0.65f && abs(pz - b.maxZ) <= 1.25f
        } else {
            true
        }
    }

    private fun getLadderAnchorXZ(block: WorldBlock, face: ClimbFace): Pair<Float, Float>? {
        if (!block.hasLadder) return null
        val b = block.bounds
        return if (block.id == "watch_tower" && face == ClimbFace.SOUTH) {
            Pair(b.centerX + 0.90f, b.maxZ + CLIMB_STAND_OFF + 0.05f)
        } else {
            null
        }
    }

    private fun tryAutoGrabTopLadder(): Boolean {
        if (climbCooldown > 0f) return false
        val tower = LevelData.blocks.firstOrNull { it.id == "watch_tower" && it.hasLadder } ?: return false
        val b = tower.bounds
        val ladderX = b.centerX + 0.90f
        if (abs(playerPos.x - ladderX) > 0.58f) return false
        if (playerPos.z < b.maxZ - 0.12f || playerPos.z > b.maxZ + 0.85f) return false
        if (playerPos.y < b.maxY - 1.85f || playerPos.y > b.maxY + 0.12f) return false
        isClimbing = true
        isClimbingLadder = true
        isSheathingAnim = false
        isClimbLeaping = false
        climbLeapIsLadder = false
        grounded = false
        crouching = false
        playerVel = Vec3()
        activeClimbBlock = tower
        activeClimbFace = ClimbFace.SOUTH
        climbNormal = Vec3(0f, 0f, 1f)
        playerPos = Vec3(ladderX, min(b.maxY - 1.68f, playerPos.y), b.maxZ + CLIMB_STAND_OFF + 0.05f)
        playerYaw = yawFromDir(0f, -1f)
        isHangingOnLedge = true
        climbSnapTimer = 0f
        actionState = PlayerActionState.CLIMB
        return true
    }

    private fun isSurfaceClimbable(block: WorldBlock): Boolean {
        if (block.id.startsWith("wall_")) return false
        if (block.id.startsWith("scaffold_post_")) return false
        if (block.id == "hall_east_gate_bars" || block.id == "sewer_gate_bars" || block.id.endsWith("_door_bars")) return false
        if (block.breakable) return false
        if (block.material == BlockMaterial.ROOF_CAP) return false
        if (block.climbFaces.isNotEmpty()) return true
        // Interior walls and obstacles up to player reach/jump-grab height are climbable from any side
        val floorRef = if (grounded) playerPos.y else lastGroundedY
        return (block.bounds.maxY - floorRef) < MAX_JUMP_GRAB_HEIGHT
    }

    private fun isFaceClimbable(block: WorldBlock, face: ClimbFace): Boolean {
        if (!isSurfaceClimbable(block)) return false
        if (block.id == "watch_tower" && block.climbFaces.isNotEmpty()) {
            return face in block.climbFaces
        }
        val floorRef = if (grounded) playerPos.y else lastGroundedY
        if ((block.bounds.maxY - floorRef) < MAX_JUMP_GRAB_HEIGHT) {
            return true
        }
        if (block.climbFaces.isNotEmpty()) {
            return face in block.climbFaces
        }
        return true
    }

    private fun findStepUpTarget(moveDir: Vec3): Triple<Vec3, Float, WorldBlock?>? {
        val probeX = playerPos.x + moveDir.x * (PLAYER_RADIUS + 0.16f)
        val probeZ = playerPos.z + moveDir.z * (PLAYER_RADIUS + 0.16f)
        var bestLand: Vec3? = null
        var bestDelta = 0f
        var bestBlock: WorldBlock? = null
        var bestDist = Float.MAX_VALUE

        for (block in LevelData.blocks) {
            if (block.id.startsWith("fence_") || block.id == "hall_east_gate_bars" || block.id.startsWith("scaffold_post_")) continue
            val b = block.bounds
            val topDelta = b.maxY - playerPos.y
            if (topDelta <= 0.11f || topDelta > STEP_OVER_MAX_HEIGHT) continue
            if (!b.intersectsXZ(probeX, probeZ, 0.08f)) continue
            // Make sure player isn't already standing on top of this block
            if (b.intersectsXZ(playerPos.x, playerPos.z, PLAYER_RADIUS * 0.45f) && playerPos.y >= b.maxY - 0.16f) continue

            val insetX = min(0.28f, b.sizeX * 0.44f)
            val insetZ = min(0.28f, b.sizeZ * 0.44f)
            val lx = clamp(playerPos.x + moveDir.x * (PLAYER_RADIUS + 0.24f), b.minX + insetX, b.maxX - insetX)
            val lz = clamp(playerPos.z + moveDir.z * (PLAYER_RADIUS + 0.24f), b.minZ + insetZ, b.maxZ - insetZ)

            // Check landing clearance above step top
            val ceil = findCeilingAbove(lx, b.maxY, lz)
            if (ceil != null && ceil - b.maxY < currentHeight + 0.02f) continue
            var blocked = false
            for (other in LevelData.blocks) {
                if (other === block) continue
                val ob = other.bounds
                if (ob.intersectsXZ(lx, lz, PLAYER_RADIUS * 0.55f) && ob.minY < b.maxY + currentHeight && ob.maxY > b.maxY + 0.12f) {
                    blocked = true
                    break
                }
            }
            if (blocked) continue

            val d = hypot(lx - playerPos.x, lz - playerPos.z)
            if (d < bestDist) {
                bestDist = d
                bestLand = Vec3(lx, b.maxY, lz)
                bestDelta = topDelta
                bestBlock = block
            }
        }
        return if (bestLand != null) Triple(bestLand, bestDelta, bestBlock) else null
    }

    private fun startStepUp(landPos: Vec3, heightDelta: Float, @Suppress("UNUSED_PARAMETER") block: WorldBlock?, moveDir: Vec3, targetSpeed: Float) {
        isSteppingUp = true
        stepUpTimer = 0f
        stepUpProgress = 0f
        stepUpDuration = clamp(0.24f + heightDelta * 0.26f, 0.26f, 0.40f)
        stepUpStart = playerPos
        stepUpEnd = landPos
        stepUpHeightDelta = heightDelta
        stepUpLeadLeft = !stepUpLeadLeft
        val carrySpeed = min(targetSpeed, WALK_SPEED * 1.15f)
        stepUpPostVel = Vec3(moveDir.x * carrySpeed, 0f, moveDir.z * carrySpeed)
        playerYaw = yawFromDir(landPos.x - playerPos.x, landPos.z - playerPos.z)
        landingRecoverTimer = 0f
        fallElapsed = 0f
        actionState = PlayerActionState.STEP_UP
        spawnRipple(playerPos.x, playerPos.y + 0.03f, playerPos.z, 0.75f, loud = false)
    }

    private fun updateStepUp(dt: Float) {
        stepUpTimer += dt
        val t = (stepUpTimer / stepUpDuration).coerceIn(0f, 1f)
        stepUpProgress = t
        val upT = (t / 0.58f).coerceIn(0f, 1f)
        val smoothUp = upT * upT * (3f - 2f * upT)
        val fwdT = ((t - 0.14f) / 0.86f).coerceIn(0f, 1f)
        val smoothFwd = fwdT * fwdT * (3f - 2f * fwdT)
        val clearanceArc = sin(upT * kotlin.math.PI).toFloat() * 0.05f
        val prevPos = playerPos
        val nx = lerp(stepUpStart.x, stepUpEnd.x, smoothFwd)
        val ny = lerp(stepUpStart.y, stepUpEnd.y, smoothUp) + clearanceArc
        val nz = lerp(stepUpStart.z, stepUpEnd.z, smoothFwd)
        playerPos = Vec3(nx, ny, nz)
        horizontalSpeed = if (dt > 1e-4f) hypot(nx - prevPos.x, nz - prevPos.z) / dt else 0f
        actionState = PlayerActionState.STEP_UP
        if (t >= 1f) {
            isSteppingUp = false
            stepUpProgress = 0f
            playerPos = stepUpEnd
            playerVel = stepUpPostVel
            grounded = true
            lastGroundedY = stepUpEnd.y
            spawnRipple(stepUpEnd.x, stepUpEnd.y + 0.03f, stepUpEnd.z, 0.85f, loud = false)
        }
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
        val floorRef = if (grounded) playerPos.y else lastGroundedY

        for (block in LevelData.blocks) {
            if (!isSurfaceClimbable(block)) continue
            val b = block.bounds
            // Don't grab floating overhead lintels while standing under them in a crouch archway
            if (underLowCeiling && b.minY > playerPos.y + 0.8f) continue
            // Player feet must be below ledge top and torso able to reach
            if (playerPos.y > b.maxY - 0.22f) continue
            if (playerPos.y + currentHeight < b.minY + 0.2f) continue

            val topFromFloor = b.maxY - floorRef

            for (face in allClimbFaces) {
                if (!isFaceClimbable(block, face)) continue
                // Enforce 140% jump-height grab cap from the player's launch floor unless on the watchtower ladder
                val onLadder = isPlayerOnLadderFace(block, face, playerPos.x, playerPos.z)
                if (!onLadder && topFromFloor >= MAX_JUMP_GRAB_HEIGHT) continue
                if (!onLadder && !hasLedgeLandingClearance(block, face)) continue

                val withinSpan: Boolean
                val dist: Float
                val normal: Vec3
                val wallCoord: Float

                when (face) {
                    ClimbFace.SOUTH -> {
                        withinSpan = playerPos.x in (b.minX - 0.16f)..(b.maxX + 0.16f)
                        dist = playerPos.z - PLAYER_RADIUS - b.maxZ
                        normal = Vec3(0f, 0f, 1f)
                        wallCoord = b.maxZ
                    }
                    ClimbFace.NORTH -> {
                        withinSpan = playerPos.x in (b.minX - 0.16f)..(b.maxX + 0.16f)
                        dist = b.minZ - (playerPos.z + PLAYER_RADIUS)
                        normal = Vec3(0f, 0f, -1f)
                        wallCoord = b.minZ
                    }
                    ClimbFace.EAST -> {
                        withinSpan = playerPos.z in (b.minZ - 0.16f)..(b.maxZ + 0.16f)
                        dist = playerPos.x - PLAYER_RADIUS - b.maxX
                        normal = Vec3(1f, 0f, 0f)
                        wallCoord = b.maxX
                    }
                    ClimbFace.WEST -> {
                        withinSpan = playerPos.z in (b.minZ - 0.16f)..(b.maxZ + 0.16f)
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
        arenaBoundRadius: Float? = null,
        ignoreBlocks: BooleanArray? = null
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
                if (g.fallState != GuardFallState.STANDING) continue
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
                if (!isBlockActive(block)) continue
                if (block === ignoreBlock) continue
                if (ignoreBlocks != null && ignoreBlocks[bi]) continue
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
        outXZ[0] = clamp(rx, LevelData.WORLD_MIN_X + effectiveBoundRad, LevelData.WORLD_MAX_X - effectiveBoundRad)
        outXZ[1] = clamp(rz, LevelData.WORLD_MIN_Z + effectiveBoundRad, LevelData.WORLD_MAX_Z - effectiveBoundRad)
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
            if (!isBlockActive(block)) continue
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
            inTallGrass && crouching -> 0.16f
            isWallLeaning && crouching -> 0.18f
            isWallLeaning -> 0.42f
            isCoverDashing -> 0.52f
            inTallGrass -> 0.62f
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
            if (g.dustBlindedTimer > 0f) {
                g.dustBlindedTimer = (g.dustBlindedTimer - dt).coerceAtLeast(0f)
            }
            if (g.evadeTimer > 0f) {
                g.evadeTimer = (g.evadeTimer - dt).coerceAtLeast(0f)
                val evFrac = (g.evadeTimer / GUARD_EVADE_DURATION).coerceIn(0f, 1f)
                val evSpeed = 3.6f * sin(evFrac * Math.PI.toFloat()).coerceIn(0.25f, 1f)
                resolveHorizontalCollisionsInto(
                    g.pos.x + g.evadeDirX * evSpeed * dt,
                    g.pos.y,
                    g.pos.z + g.evadeDirZ * evSpeed * dt,
                    outXZ = tmpXZ,
                    radius = GUARD_RADIUS,
                    includeGuards = false
                )
                g.pos = Vec3(tmpXZ[0], g.pos.y, tmpXZ[1])
            }
            if (g.stunTimer <= 0f && g.isBalanceBroken && g.fallState == GuardFallState.STANDING) {
                g.isBalanceBroken = false
            }
            if (g.balanceRegenDelay > 0f) {
                g.balanceRegenDelay = (g.balanceRegenDelay - dt).coerceAtLeast(0f)
            } else if (
                !g.isBalanceBroken &&
                g.balance < GUARD_MAX_BALANCE &&
                (g.fallState == GuardFallState.STANDING || (g.fallState == GuardFallState.KNOCKED_DOWN && g.balance > 0f))
            ) {
                g.balance = (g.balance + BALANCE_REGEN_RATE * dt).coerceAtMost(GUARD_MAX_BALANCE)
            }
            if (g.shieldBreakTimer > 0f) {
                g.shieldBreakTimer = (g.shieldBreakTimer - dt).coerceAtLeast(0f)
            }
            if (g.attackCooldown > 0f) {
                g.attackCooldown = (g.attackCooldown - dt).coerceAtLeast(0f)
            }
            if (g.fallState != GuardFallState.STANDING) {
                g.seesPlayer = false
                g.alertLevel = clamp(g.alertLevel - dt * 0.04f, 0f, 1f)
                g.fallTimer += dt
                when (g.fallState) {
                    GuardFallState.SWEPT_FALLING -> {
                        val p = (g.fallTimer / GUARD_FALL_DURATION).coerceIn(0f, 1f)
                        g.fallAnimProgress = p
                        // Slide guard backward out from the sweep impact before slamming onto his back
                        val slideSpeed = when {
                            p < 0.72f -> 1.15f * (1f - p * 0.45f)
                            else -> 0.25f * (1f - (p - 0.72f) / 0.28f)
                        }
                        if (slideSpeed > 0.01f) {
                            resolveHorizontalCollisionsInto(
                                g.pos.x + g.sweepHitDirX * slideSpeed * dt,
                                g.pos.y,
                                g.pos.z + g.sweepHitDirZ * slideSpeed * dt,
                                outXZ = tmpXZ,
                                radius = GUARD_RADIUS * 0.85f,
                                includeGuards = false
                            )
                            g.pos = Vec3(tmpXZ[0], g.pos.y, tmpXZ[1])
                        }
                        if (p >= 1f) {
                            g.fallState = GuardFallState.KNOCKED_DOWN
                            g.fallTimer = 0f
                            g.fallAnimProgress = 1f
                            g.stunTimer = max(g.stunTimer, GUARD_DOWN_DURATION)
                            SoundEffects.playEnemyKnockedDown()
                            // Dramatic hard slam shockwave ripple + dust burst + subtle camera shake
                            val backX = g.pos.x + g.sweepHitDirX * 0.48f
                            val backZ = g.pos.z + g.sweepHitDirZ * 0.48f
                            guardSlamDustPos = Vec3(backX, g.pos.y + 0.14f, backZ)
                            guardSlamDustTimer = 0.65f
                            combatShakeTimer = 0.24f
                            combatShakeMag = 0.095f
                            spawnRipple(backX, g.pos.y + 0.03f, backZ, 2.35f, loud = true)
                        }
                    }
                    GuardFallState.KNOCKED_DOWN -> {
                        g.fallAnimProgress = 1f
                        if (
                            activeFinisherGuard !== g &&
                            g.fallTimer >= GUARD_DOWN_DURATION &&
                            !g.isBalanceBroken &&
                            g.balance > 0f
                        ) {
                            g.fallState = GuardFallState.GETTING_UP
                            g.fallTimer = 0f
                            g.fallAnimProgress = 0f
                        }
                    }
                    GuardFallState.GETTING_UP -> {
                        val p = (g.fallTimer / GUARD_GETUP_DURATION).coerceIn(0f, 1f)
                        g.fallAnimProgress = p
                        if (p >= 1f) {
                            g.fallState = GuardFallState.STANDING
                            g.fallTimer = 0f
                            g.fallAnimProgress = 0f
                            g.waitTimer = 0.55f
                        }
                    }
                    GuardFallState.KNOCKED_OUT, GuardFallState.DEFEATED -> {
                        g.fallAnimProgress = 1f
                    }
                    GuardFallState.STANDING -> Unit
                }
                if (g.alertLevel > highestAlert) highestAlert = g.alertLevel
                continue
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
            val disoriented = g.stunTimer > 0f || g.dustBlindedTimer > 0f || g.evadeTimer > 0f || blindedByCloud

            if (g.kickReactState != GuardKickReactState.NONE) {
                g.kickReactTimer += dt
                val kp = (g.kickReactTimer / g.kickReactDuration.coerceAtLeast(0.1f)).coerceIn(0f, 1f)
                if (g.kickReactState == GuardKickReactState.HIT_STAGGER) {
                    // Steps 4–6: Heavy knockback slide backward after chest impact
                    val slideSpeed = when {
                        kp in 0.04f..0.60f -> 2.15f * (1f - (kp - 0.04f) / 0.56f)
                        else -> 0f
                    }
                    if (slideSpeed > 0.01f) {
                        resolveHorizontalCollisionsInto(
                            g.pos.x + g.kickHitDirX * slideSpeed * dt,
                            g.pos.y,
                            g.pos.z + g.kickHitDirZ * slideSpeed * dt,
                            outXZ = tmpXZ,
                            radius = GUARD_RADIUS * 0.85f,
                            includeGuards = false
                        )
                        g.pos = Vec3(tmpXZ[0], g.pos.y, tmpXZ[1])
                    }
                } else if (g.kickReactState == GuardKickReactState.BLOCKED) {
                    // Step 7: Slight forward spear counter-lunge after deflecting kick
                    val counterSpeed = when {
                        kp in 0.66f..0.82f -> 1.15f
                        kp in 0.82f..0.96f -> -0.75f
                        else -> 0f
                    }
                    if (abs(counterSpeed) > 0.01f) {
                        resolveHorizontalCollisionsInto(
                            g.pos.x - g.kickHitDirX * counterSpeed * dt,
                            g.pos.y,
                            g.pos.z - g.kickHitDirZ * counterSpeed * dt,
                            outXZ = tmpXZ,
                            radius = GUARD_RADIUS * 0.85f,
                            includeGuards = false
                        )
                        g.pos = Vec3(tmpXZ[0], g.pos.y, tmpXZ[1])
                    }
                }
                if (kp >= 1f) {
                    g.kickReactState = GuardKickReactState.NONE
                    g.kickReactTimer = 0f
                }
            } else if (!disoriented) {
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
                        g.waitTimer = 0f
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
                    // Alerted & detected player (or investigating last-known position while remembering them)
                    val targetPos = if (g.seesPlayer || g.lastKnownPlayerPos == null) {
                        Vec3(px, playerPos.y, pz)
                    } else {
                        g.lastKnownPlayerPos!!
                    }
                    val attackTrackingStopped = g.isAttacking && (g.attackDuration - g.attackTimer) >= 0.30f
                    if (!attackTrackingStopped) {
                        val tdx = targetPos.x - g.pos.x
                        val tdz = targetPos.z - g.pos.z
                        if (hypot(tdx, tdz) > 0.25f) {
                            val lookYaw = yawFromDir(tdx, tdz)
                            g.yawDeg = wrapAngleDeg(lerpAngleDeg(g.yawDeg, lookYaw, (12f * dt).coerceIn(0f, 1f)))
                        } else if (!g.seesPlayer) {
                            // Scanning left and right at last-known position before calming down
                            val scanYaw = g.yawDeg + sin(worldTime * 2.4f + gi) * 55f * dt
                            g.yawDeg = wrapAngleDeg(scanYaw)
                        }
                    }

                    val tpx = targetPos.x - g.pos.x
                    val tpz = targetPos.z - g.pos.z
                    val pDist = hypot(tpx, tpz)

                    if (g.attackTimer > 0f) {
                        g.waitTimer = 0f
                        g.attackTimer = (g.attackTimer - dt).coerceIn(0f, 1.2f)
                        val pAtk = (1f - g.attackTimer / g.attackDuration.coerceAtLeast(0.1f)).coerceIn(0f, 1f)
                        val isPunch = g.shieldBroken
                        if (!g.hasPlayedAttackSound && pAtk >= (if (isPunch) 0.34f else 0.28f)) {
                            g.hasPlayedAttackSound = true
                            if (isPunch) SoundEffects.playPunchSwing() else SoundEffects.playSpearAttack()
                        }
                        val gFwdX = sinDeg(g.yawDeg)
                        val gFwdZ = cosDeg(g.yawDeg)
                        val thrustDot = if (pDist > 1e-4f) (gFwdX * (tpx / pDist) + gFwdZ * (tpz / pDist)) else 1f
                        if (isPunch) {
                            // Unarmed Viking punch hit window: frames 3-4 (full cross extension)
                            val inPunchCone = pDist < 0.72f || thrustDot >= 0.50f
                            if (pAtk in 0.38f..0.60f && pDist <= 1.65f && inPunchCone && !g.hasDealtDamageThisAttack) {
                                g.hasDealtDamageThisAttack = true
                                triggerPlayerHit(g.pos, g.yawDeg)
                            }
                        } else {
                            val inThrustCone = pDist < 0.72f || thrustDot >= 0.45f
                            if (g.attackTimer in 0.40f..0.65f && pDist <= 2.35f && inThrustCone && !g.hasDealtDamageThisAttack) {
                                // Guard spear strike hits player!
                                g.hasDealtDamageThisAttack = true
                                triggerPlayerHit(g.pos, g.yawDeg)
                            }
                        }
                        if (g.attackTimer <= 0.02f) {
                            g.isAttacking = false
                            g.hasDealtDamageThisAttack = false
                            g.hasPlayedAttackSound = false
                            // Wait 2 to 5 seconds before next spear thrust or punch
                            g.attackCooldown = GUARD_ATTACK_MIN_INTERVAL +
                                kotlin.random.Random.nextFloat() * (GUARD_ATTACK_MAX_INTERVAL - GUARD_ATTACK_MIN_INTERVAL)
                        }
                    } else if (pDist > (if (g.shieldBroken) 1.45f else 1.95f)) {
                        // Advance toward player (closer engage distance when unarmed)
                        g.waitTimer = 0f
                        val invD = 1f / pDist
                        val dirX = tpx * invD
                        val dirZ = tpz * invD
                        val speedMul = if (g.shieldBroken) 1.18f else 1.35f
                        val step = g.def.speed * speedMul * dt
                        resolveHorizontalCollisionsInto(
                            g.pos.x + dirX * step, g.pos.y, g.pos.z + dirZ * step,
                            outXZ = tmpXZ,
                            radius = GUARD_RADIUS,
                            includeGuards = false
                        )
                        g.pos = Vec3(tmpXZ[0], g.pos.y, tmpXZ[1])
                        g.walkCycle += dt * g.def.speed * (if (g.shieldBroken) 2.8f else 3.2f)
                    } else if (g.attackCooldown <= 0f && g.seesPlayer) {
                        // In attack range and cooldown ready! Trigger spear thrust or unarmed Viking punch
                        g.waitTimer = 0f
                        val dur = if (g.shieldBroken) GUARD_PUNCH_DURATION else 1.15f
                        g.attackTimer = dur
                        g.attackDuration = dur
                        g.isAttacking = true
                        g.hasDealtDamageThisAttack = false
                        g.hasPlayedAttackSound = false
                    } else {
                        // Holding combat diagonal spear brace or boxing guard between attacks (2-5s interval)
                        g.waitTimer = 0.1f
                    }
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
            val angleDeg = if (hLen <= 0.15f) {
                0f
            } else {
                val horizX = tpx / hLen
                val horizZ = tpz / hLen
                val cosAngle = clamp(gFwdX * horizX + gFwdZ * horizZ, -1f, 1f)
                radToDeg(acos(cosAngle))
            }

            val effRange = g.def.viewDistance * visibilityMult
            val playerHidden = inDustScreen || (inTallGrass && crouching) || (isWallLeaning && crouching)
            val closeAwareness = !playerHidden && pDist <= 1.75f && angleDeg <= 78f
            val inCone = !disoriented && ((pDist <= effRange && angleDeg <= g.def.viewHalfAngleDeg) || closeAwareness)
            val isDashing = isCoverDashing || isBackJumping
            val sameFloor = abs(playerPos.y - g.pos.y) < 1.8f
            val heardLoud = !disoriented && sameFloor && (actionState == PlayerActionState.RUN || isDashing) && pDist < 2.5f
            val heardWalk = !disoriented && sameFloor && !crouching && actionState == PlayerActionState.WALK && pDist < 1.6f
            val heardPlayer = heardLoud || heardWalk

            val hasLos = if (inCone) hasLineOfSightRaw(ex, ey, ez, px, py, pz) else false
            g.seesPlayer = hasLos || heardPlayer

            if (disoriented) {
                val disorientedDecay = if (g.dustBlindedTimer > 0f || blindedByCloud) 0.12f else 0.05f
                g.alertLevel = clamp(g.alertLevel - dt * disorientedDecay, 0f, 1f)
            } else if (g.seesPlayer) {
                g.lastKnownPlayerPos = Vec3(px, playerPos.y, pz)
                g.memoryTimer = 6.5f
                // Smoothly scale detection speed with distance: much faster up close, slower at max range
                val normDist = clamp(pDist / effRange.coerceAtLeast(1.0f), 0f, 1f)
                val closeness = 1f - normDist
                val baseRate = 0.40f + 4.80f * closeness * closeness
                val speed = when {
                    heardLoud -> max(baseRate, 3.0f + 2.2f * closeness)
                    heardWalk -> max(baseRate, 1.85f + 1.4f * closeness)
                    else -> baseRate
                }
                g.alertLevel = clamp(g.alertLevel + dt * speed, 0f, 1f)
            } else if (g.memoryTimer > 0f) {
                // Keep alert persistent after leaving vision cone while guard remembers & searches last-known position
                g.memoryTimer = (g.memoryTimer - dt).coerceAtLeast(0f)
                val decayRate = if (g.alertLevel >= 0.7f) 0.025f else 0.08f
                g.alertLevel = clamp(g.alertLevel - dt * decayRate, 0f, 1f)
                if (g.memoryTimer <= 0f) {
                    g.lastKnownPlayerPos = null
                }
            } else {
                g.alertLevel = clamp(g.alertLevel - dt * 0.14f, 0f, 1f)
            }
            if (g.alertLevel > highestAlert) highestAlert = g.alertLevel
        }

        maxAlert = highestAlert
        stealthLevel = when {
            maxAlert >= 0.82f -> StealthLevel.DETECTED
            maxAlert >= 0.18f -> StealthLevel.CAUTION
            inDustScreen || (inTallGrass && crouching) || (isWallLeaning && crouching) -> StealthLevel.HIDDEN
            inTallGrass || isWallLeaning || crouching -> StealthLevel.LOW_PROFILE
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
            val block = LevelData.blocks[bi]
            if (!isBlockActive(block)) continue
            if (block.id.endsWith("_door_bars") || block.id == "sewer_gate_bars") continue
            val hit = block.bounds.rayIntersectF(fx, fy, fz, dirX, dirY, dirZ, dist - 0.15f)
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

    // ---- 10-Step Hell Sweep Close-Combat Takedown ----

    private fun findSweepTargetGuard(): GuardRuntime? {
        if (!settings.guardsEnabled) return null
        val locked = lockedGuard ?: return null
        if (locked.fallState != GuardFallState.STANDING) return null
        if (abs(locked.pos.y - playerPos.y) > 0.65f) return null
        val dist = hypot(locked.pos.x - playerPos.x, locked.pos.z - playerPos.z)
        val maxRange = if (isGatheringDust) HELL_SWEEP_BLINK_RANGE else HELL_SWEEP_RANGE
        if (dist > maxRange || dist < 0.05f) return null
        if (!hasLineOfSightRaw(playerPos.x, playerPos.y + 0.9f, playerPos.z, locked.pos.x, locked.pos.y + 0.9f, locked.pos.z)) return null
        return locked
    }

    private fun findLockOnTargetGuard(): GuardRuntime? {
        if (!settings.guardsEnabled || guards.isEmpty()) return null
        val camFwdX = sinDeg(camYaw)
        val camFwdZ = cosDeg(camYaw)
        var best: GuardRuntime? = null
        var bestScore = Float.NEGATIVE_INFINITY
        for (i in guards.indices) {
            val g = guards[i]
            val dx = g.pos.x - playerPos.x
            val dz = g.pos.z - playerPos.z
            val dist = hypot(dx, dz)
            if (dist > 22f || dist < 0.05f) continue
            if (g.fallState == GuardFallState.DEFEATED || g.fallState == GuardFallState.KNOCKED_OUT) continue
            val invD = 1f / dist
            val dot = (dx * camFwdX + dz * camFwdZ) * invD
            val losBonus = if (hasLineOfSightRaw(playerPos.x, playerPos.y + 1.2f, playerPos.z, g.pos.x, g.pos.y + 1.1f, g.pos.z)) 1.6f else 0f
            val score = dot * 3.0f + losBonus - dist * 0.14f
            if (score > bestScore) {
                bestScore = score
                best = g
            }
        }
        return best
    }

    private fun startHellSweep(target: GuardRuntime, enhanced: Boolean = false) {
        if (playerBalance < SWEEP_BALANCE_COST) return
        playerBalance = (playerBalance - SWEEP_BALANCE_COST).coerceAtLeast(0f)
        playerBalanceRegenDelay = max(playerBalanceRegenDelay, ACTION_BALANCE_REGEN_DELAY)
        isHellSweeping = true
        hellSweepIsEnhanced = enhanced
        isSheathingAnim = false
        activeSweepGuard = target
        sweepTargetGuard = null
        hellSweepTimer = 0f
        hellSweepProgress = 0f
        hellSweepSpinYaw = 0f
        hellSweepHitApplied = false
        hellSweepStartPos = playerPos

        var dx = target.pos.x - playerPos.x
        var dz = target.pos.z - playerPos.z
        var dist = hypot(dx, dz)
        if (dist < 0.05f) {
            dx = sinDeg(playerYaw)
            dz = cosDeg(playerYaw)
            dist = 1f
        }
        val nx = dx / dist
        val nz = dz / dist
        // Dash smoothly right into ankle-sweep striking distance in front of the guard
        val rawEndX = target.pos.x - nx * HELL_SWEEP_CONTACT_DIST
        val rawEndZ = target.pos.z - nz * HELL_SWEEP_CONTACT_DIST
        resolveHorizontalCollisionsInto(
            rawEndX, playerPos.y, rawEndZ,
            outXZ = tmpXZ,
            includeGuards = false
        )
        hellSweepDashEndPos = Vec3(tmpXZ[0], playerPos.y, tmpXZ[1])
        playerYaw = yawFromDir(nx, nz)
        // Orient guard toward the incoming attacker so his ankle gets swept cleanly in front of us
        target.yawDeg = yawFromDir(-nx, -nz)
        target.sweepHitDirX = nx
        target.sweepHitDirZ = nz
        target.waitTimer = 0f
        playerVel = Vec3()
        horizontalSpeed = 0f
        actionState = PlayerActionState.HELL_SWEEP
        spawnRipple(playerPos.x, playerPos.y + 0.03f, playerPos.z, 1.45f, loud = false)
    }

    private fun updateHellSweep(dt: Float) {
        hellSweepTimer += dt
        val p = (hellSweepTimer / HELL_SWEEP_DURATION).coerceIn(0f, 1f)
        hellSweepProgress = p
        val target = activeSweepGuard

        // Step 1: Dash (or instant shadow blink from Gathering Dust) into close sweep range
        val dashWindow = if (hellSweepIsEnhanced) 0.08f else 0.13f
        if (p <= dashWindow) {
            val u = (p / dashWindow).coerceIn(0f, 1f)
            val e = 1f - (1f - u) * (1f - u)
            val nx = lerp(hellSweepStartPos.x, hellSweepDashEndPos.x, e)
            val nz = lerp(hellSweepStartPos.z, hellSweepDashEndPos.z, e)
            resolveHorizontalCollisionsInto(nx, playerPos.y, nz, tmpXZ, includeGuards = false)
            horizontalSpeed = if (dt > 1e-4f) hypot(tmpXZ[0] - playerPos.x, tmpXZ[1] - playerPos.z) / dt else 0f
            playerPos = Vec3(tmpXZ[0], playerPos.y, tmpXZ[1])
        } else {
            horizontalSpeed = 0f
        }

        // Smooth 360-degree clockwise low spinning rotation (Steps 3 -> 8) with slightly longer recovery afterward
        hellSweepSpinYaw = when {
            p < 0.19f -> 0f
            p < 0.29f -> lerp(0f, -26f, ((p - 0.19f) / 0.10f).let { it * it * (3f - 2f * it) })
            p < 0.68f -> {
                val u = ((p - 0.29f) / 0.39f).coerceIn(0f, 1f)
                val eased = u * u * (3f - 2f * u)
                lerp(-26f, 360f, eased)
            }
            else -> 360f
        }

        // Exact Step 4 contact moment: Sweep deals 15 balance damage (+20% if enhanced), alerts guard, and only knocks down unaware or unbalanced guards
        if (!hellSweepHitApplied && p >= HELL_SWEEP_CONTACT_T && target != null) {
            hellSweepHitApplied = true
            SoundEffects.playHitImpact()
            hellSweepContactPos = Vec3(
                target.pos.x - target.sweepHitDirX * 0.24f,
                target.pos.y + 0.16f,
                target.pos.z - target.sweepHitDirZ * 0.24f
            )
            hellSweepContactFlashTimer = 0.42f
            combatShakeTimer = 0.18f
            combatShakeMag = if (hellSweepIsEnhanced) 0.082f else 0.065f

            val unaware = target.alertLevel < 0.70f && !target.seesPlayer
            val wasUnbalanced = target.isBalanceBroken
            target.alertLevel = 1f
            target.seesPlayer = true
            target.isAttacking = false
            target.attackTimer = 0f
            target.hasDealtDamageThisAttack = false
            target.hasPlayedAttackSound = false
            val sweepDmg = if (hellSweepIsEnhanced) SWEEP_BALANCE_DAMAGE * 1.20f else SWEEP_BALANCE_DAMAGE
            val brokeBalance = applyGuardDamage(target, hpDamage = 0f, balanceDamage = sweepDmg, wasBlocked = false)
            if (unaware || wasUnbalanced || brokeBalance) {
                target.kickReactState = GuardKickReactState.NONE
                target.kickReactTimer = 0f
                target.fallState = GuardFallState.SWEPT_FALLING
                target.fallTimer = 0f
                target.fallAnimProgress = 0f
                target.stunTimer = GUARD_DOWN_DURATION + GUARD_FALL_DURATION
            } else {
                target.kickReactState = GuardKickReactState.HIT_STAGGER
                target.kickReactTimer = 0f
                target.kickReactDuration = 0.90f
                target.kickHitDirX = target.sweepHitDirX
                target.kickHitDirZ = target.sweepHitDirZ
                target.stunTimer = max(target.stunTimer, 1.05f)
            }
            spawnRipple(hellSweepContactPos.x, target.pos.y + 0.03f, hellSweepContactPos.z, 2.0f, loud = true)
        }

        actionState = PlayerActionState.HELL_SWEEP
        if (p >= 1f) {
            isHellSweeping = false
            hellSweepIsEnhanced = false
            hellSweepProgress = 0f
            hellSweepSpinYaw = 0f
            hellSweepAftermathTimer = 0.60f
            activeSweepGuard = null
            actionState = PlayerActionState.IDLE
        }
    }

    private fun findKickTargetGuard(): GuardRuntime? {
        if (!settings.guardsEnabled) return null
        val locked = lockedGuard ?: return null
        if (locked.fallState != GuardFallState.STANDING) return null
        if (abs(locked.pos.y - playerPos.y) > 0.80f) return null
        val dist = hypot(locked.pos.x - playerPos.x, locked.pos.z - playerPos.z)
        val maxRange = if (isGatheringDust) KICK_BLINK_RANGE else KICK_RANGE
        if (dist !in 0.05f..maxRange) return null
        if (!hasLineOfSightRaw(playerPos.x, playerPos.y + 0.9f, playerPos.z, locked.pos.x, locked.pos.y + 0.9f, locked.pos.z)) {
            return null
        }
        return locked
    }

    private fun startSpinKickBreakableWall(enhanced: Boolean = false) {
        val wall = getBreakableWallBlock() ?: return
        if (playerBalance < KICK_BALANCE_COST) return
        playerBalance = (playerBalance - KICK_BALANCE_COST).coerceAtLeast(0f)
        playerBalanceRegenDelay = max(playerBalanceRegenDelay, ACTION_BALANCE_REGEN_DELAY)
        isSpinKicking = true
        spinKickTargetsBreakableWall = true
        spinKickIsEnhanced = enhanced
        isSheathingAnim = false
        activeKickGuard = null
        kickTargetGuard = null
        spinKickTimer = 0f
        spinKickProgress = 0f
        spinKickSpinYaw = 0f
        spinKickHitApplied = false
        spinKickIsBlocked = false
        spinKickDuration = KICK_HIT_DURATION
        spinKickStartPos = playerPos

        val b = wall.bounds
        val dx = b.centerX - playerPos.x
        val dz = b.centerZ - playerPos.z
        val dist = hypot(dx, dz).coerceAtLeast(0.05f)
        val nx = dx / dist
        val nz = dz / dist
        playerYaw = yawFromDir(nx, nz)
        // Step up smoothly right against the wall face for the spinning kick
        val targetZ = if (playerPos.z >= b.centerZ) b.maxZ + 0.68f else b.minZ - 0.68f
        val targetX = clamp(playerPos.x, b.minX + 0.35f, b.maxX - 0.35f)
        resolveHorizontalCollisionsInto(targetX, playerPos.y, targetZ, outXZ = tmpXZ, includeGuards = false)
        spinKickDashEndPos = Vec3(tmpXZ[0], playerPos.y, tmpXZ[1])
        spinKickReboundEndPos = spinKickDashEndPos
        playerVel = Vec3()
        horizontalSpeed = 0f
        actionState = PlayerActionState.SPIN_KICK
        spawnRipple(playerPos.x, playerPos.y + 0.03f, playerPos.z, 1.30f, loud = false)
    }

    private fun startSpinKick(target: GuardRuntime?, enhanced: Boolean = false) {
        if (playerBalance < KICK_BALANCE_COST) return
        playerBalance = (playerBalance - KICK_BALANCE_COST).coerceAtLeast(0f)
        playerBalanceRegenDelay = max(playerBalanceRegenDelay, ACTION_BALANCE_REGEN_DELAY)
        isSpinKicking = true
        spinKickTargetsBreakableWall = false
        spinKickIsEnhanced = enhanced
        isSheathingAnim = false
        activeKickGuard = target
        kickTargetGuard = null
        spinKickTimer = 0f
        spinKickProgress = 0f
        spinKickSpinYaw = 0f
        spinKickHitApplied = false
        spinKickStartPos = playerPos

        // Dust-blinded guards still reflexively block mid & high kicks unless balance-broken or spear-broken
        val canBlock = target != null && !target.shieldBroken && !target.isBalanceBroken &&
            (target.stunTimer <= 0f || target.dustBlindedTimer > 0f)
        val blockChance = if (target != null && target.dustBlindedTimer > 0f) 0.72f else KICK_BLOCK_CHANCE
        val blocked = canBlock && kotlin.random.Random.nextFloat() < blockChance
        spinKickIsBlocked = blocked
        spinKickDuration = if (blocked) KICK_BLOCK_DURATION else KICK_HIT_DURATION

        if (target != null) {
            var dx = target.pos.x - playerPos.x
            var dz = target.pos.z - playerPos.z
            var dist = hypot(dx, dz)
            if (dist < 0.05f) {
                dx = sinDeg(playerYaw)
                dz = cosDeg(playerYaw)
                dist = 1f
            }
            val nx = dx / dist
            val nz = dz / dist
            val rawEndX = target.pos.x - nx * KICK_CONTACT_DIST
            val rawEndZ = target.pos.z - nz * KICK_CONTACT_DIST
            resolveHorizontalCollisionsInto(rawEndX, playerPos.y, rawEndZ, outXZ = tmpXZ, includeGuards = false)
            spinKickDashEndPos = Vec3(tmpXZ[0], playerPos.y, tmpXZ[1])

            // Rebound target ~0.82m back behind contact point when blocked
            val rawRebX = spinKickDashEndPos.x - nx * 0.82f
            val rawRebZ = spinKickDashEndPos.z - nz * 0.82f
            resolveHorizontalCollisionsInto(rawRebX, playerPos.y, rawRebZ, outXZ = tmpXZ2, includeGuards = false)
            spinKickReboundEndPos = Vec3(tmpXZ2[0], playerPos.y, tmpXZ2[1])

            playerYaw = yawFromDir(nx, nz)
            target.yawDeg = yawFromDir(-nx, -nz)
            target.kickHitDirX = nx
            target.kickHitDirZ = nz
            target.waitTimer = 0f
            target.isAttacking = false
            target.hasDealtDamageThisAttack = false
            target.hasPlayedAttackSound = false
            if (blocked) {
                // Guard raises spear diagonally across chest in DIAGONAL SPEAR BRACE to deflect kick
                target.kickReactState = GuardKickReactState.BLOCKED
                target.kickReactTimer = 0f
                target.kickReactDuration = 1.22f
                target.alertLevel = 1f
                target.seesPlayer = true
            }
        } else {
            val nx = sinDeg(playerYaw)
            val nz = cosDeg(playerYaw)
            resolveHorizontalCollisionsInto(playerPos.x + nx * 0.36f, playerPos.y, playerPos.z + nz * 0.36f, outXZ = tmpXZ, includeGuards = false)
            spinKickDashEndPos = Vec3(tmpXZ[0], playerPos.y, tmpXZ[1])
            spinKickReboundEndPos = spinKickDashEndPos
        }

        playerVel = Vec3()
        horizontalSpeed = 0f
        actionState = PlayerActionState.SPIN_KICK
        spawnRipple(playerPos.x, playerPos.y + 0.03f, playerPos.z, 1.30f, loud = false)
    }

    private fun updateSpinKick(dt: Float) {
        spinKickTimer += dt
        val p = (spinKickTimer / spinKickDuration).coerceIn(0f, 1f)
        spinKickProgress = p
        val target = activeKickGuard

        // Step 1: Dash (or rapid blink from Gathering Dust) into kick effective range
        val dashWindow = if (spinKickIsEnhanced) 0.08f else 0.18f
        if (p <= dashWindow) {
            val u = (p / dashWindow).coerceIn(0f, 1f)
            val e = 1f - (1f - u) * (1f - u)
            val nx = lerp(spinKickStartPos.x, spinKickDashEndPos.x, e)
            val nz = lerp(spinKickStartPos.z, spinKickDashEndPos.z, e)
            resolveHorizontalCollisionsInto(nx, playerPos.y, nz, tmpXZ, includeGuards = false)
            horizontalSpeed = if (dt > 1e-4f) hypot(tmpXZ[0] - playerPos.x, tmpXZ[1] - playerPos.z) / dt else 0f
            playerPos = Vec3(tmpXZ[0], playerPos.y, tmpXZ[1])
        } else if (spinKickIsBlocked && p in 0.50f..0.78f) {
            // Step 6 (Blocked): Protagonist rebounds backward off the shield deflection
            val u = ((p - 0.50f) / 0.28f).coerceIn(0f, 1f)
            val e = 1f - (1f - u) * (1f - u)
            val nx = lerp(spinKickDashEndPos.x, spinKickReboundEndPos.x, e)
            val nz = lerp(spinKickDashEndPos.z, spinKickReboundEndPos.z, e)
            resolveHorizontalCollisionsInto(nx, playerPos.y, nz, tmpXZ, includeGuards = false)
            horizontalSpeed = if (dt > 1e-4f) hypot(tmpXZ[0] - playerPos.x, tmpXZ[1] - playerPos.z) / dt else 0f
            playerPos = Vec3(tmpXZ[0], playerPos.y, tmpXZ[1])
        } else {
            horizontalSpeed = 0f
        }

        // Smooth 360-degree back-turn spinning kick rotation (Steps 1 -> 4 impact -> 7/8 re-stance)
        spinKickSpinYaw = when {
            p < 0.08f -> lerp(0f, -20f, p / 0.08f)
            p < 0.44f -> {
                val u = ((p - 0.08f) / 0.36f).coerceIn(0f, 1f)
                val eased = u * u * (3f - 2f * u)
                lerp(-20f, 360f, eased)
            }
            else -> 360f
        }

        // Step 4 Impact moment (either hits guard chest or deflects off guard's raised oak shield)
        if (!spinKickHitApplied && p >= KICK_IMPACT_T) {
            spinKickHitApplied = true
            if (spinKickTargetsBreakableWall) {
                shatterBreakableWall()
            } else if (target != null) {
                kickImpactWasBlocked = spinKickIsBlocked
                kickContactPos = if (spinKickIsBlocked) {
                    Vec3(
                        target.pos.x - target.kickHitDirX * 0.44f,
                        target.pos.y + 1.10f,
                        target.pos.z - target.kickHitDirZ * 0.44f
                    )
                } else {
                    Vec3(
                        target.pos.x - target.kickHitDirX * 0.28f,
                        target.pos.y + 1.02f,
                        target.pos.z - target.kickHitDirZ * 0.28f
                    )
                }
                kickImpactFlashTimer = 0.44f
                combatShakeTimer = 0.20f
                combatShakeMag = (if (spinKickIsBlocked) 0.068f else 0.088f) * (if (spinKickIsEnhanced) 1.20f else 1f)
                if (!spinKickIsBlocked) {
                    // Direct non-lethal kick hit: deals 40 balance damage (+20% = 48 if from Gathering Dust stance)
                    SoundEffects.playHitImpact()
                    val directBalDmg = if (spinKickIsEnhanced) KICK_BALANCE_DAMAGE * 1.20f else KICK_BALANCE_DAMAGE
                    val brokeBalance = applyGuardDamage(target, hpDamage = 0f, balanceDamage = directBalDmg, wasBlocked = false)
                    target.kickReactState = GuardKickReactState.HIT_STAGGER
                    target.kickReactTimer = 0f
                    target.kickReactDuration = if (brokeBalance) 1.25f else 0.96f
                    target.stunTimer = max(target.stunTimer, if (brokeBalance) BALANCE_STAGGER_DURATION else 1.35f)
                    target.alertLevel = 1f
                    target.seesPlayer = true
                    spawnRipple(kickContactPos.x, target.pos.y + 0.03f, kickContactPos.z, 2.0f, loud = true)
                } else {
                    // Blocked non-lethal kick: deals 20 balance damage (+20% = 24 if from Gathering Dust stance) and consumes spear durability
                    val blockedBalDmg = if (spinKickIsEnhanced) KICK_BLOCK_BALANCE_DAMAGE * 1.20f else KICK_BLOCK_BALANCE_DAMAGE
                    val brokeBalance = applyGuardDamage(target, hpDamage = 0f, balanceDamage = blockedBalDmg, wasBlocked = true)
                    target.shieldHp = (target.shieldHp - 1).coerceAtLeast(0)
                    if (target.shieldHp <= 0 && !target.shieldBroken) {
                        target.shieldBroken = true
                        target.shieldBreakTimer = SHIELD_BREAK_FX_DURATION
                        target.shieldBreakPos = kickContactPos
                        target.kickReactState = GuardKickReactState.HIT_STAGGER
                        target.kickReactTimer = 0f
                        target.kickReactDuration = 1.15f
                        target.stunTimer = max(target.stunTimer, if (brokeBalance) BALANCE_STAGGER_DURATION else 2.0f)
                        target.isAttacking = false
                        target.attackTimer = 0f
                        combatShakeMag = 0.125f
                        combatShakeTimer = 0.28f
                        SoundEffects.playSpearBreak()
                        spawnRipple(kickContactPos.x, target.pos.y + 0.03f, kickContactPos.z, 2.8f, loud = true)
                    } else if (brokeBalance) {
                        SoundEffects.playSpearBlock()
                        target.kickReactState = GuardKickReactState.HIT_STAGGER
                        target.kickReactTimer = 0f
                        target.kickReactDuration = 1.25f
                        target.stunTimer = max(target.stunTimer, BALANCE_STAGGER_DURATION)
                        target.isAttacking = false
                        target.attackTimer = 0f
                        combatShakeMag = 0.105f
                        combatShakeTimer = 0.24f
                        spawnRipple(kickContactPos.x, target.pos.y + 0.03f, kickContactPos.z, 2.4f, loud = true)
                    } else {
                        // Spear block deflection sound + shockwave
                        SoundEffects.playSpearBlock()
                        spawnRipple(kickContactPos.x, target.pos.y + 0.03f, kickContactPos.z, 1.75f, loud = true)
                    }
                }
            }
        }

        actionState = PlayerActionState.SPIN_KICK
        if (p >= 1f) {
            isSpinKicking = false
            spinKickTargetsBreakableWall = false
            spinKickIsEnhanced = false
            spinKickProgress = 0f
            spinKickSpinYaw = 0f
            kickAftermathTimer = 0.50f
            activeKickGuard = null
            actionState = PlayerActionState.IDLE
        }
    }

    private fun startBackJump(joyX: Float = 0f, enhanced: Boolean = false) {
        if (dodgeCooldownTimer > 0f || playerBalance < DODGE_BALANCE_COST) return
        playerBalance = (playerBalance - DODGE_BALANCE_COST).coerceAtLeast(0f)
        playerBalanceRegenDelay = max(playerBalanceRegenDelay, ACTION_BALANCE_REGEN_DELAY)

        val locked = lockedGuard
        val inCombatShadow = locked != null || enhanced
        val isSideDodge = locked != null && abs(joyX) > 0.35f
        dodgeDirection = when {
            !isSideDodge -> DodgeDirection.BACK
            joyX < 0f -> DodgeDirection.LEFT
            else -> DodgeDirection.RIGHT
        }

        if (locked != null) {
            val dx = locked.pos.x - playerPos.x
            val dz = locked.pos.z - playerPos.z
            if (hypot(dx, dz) > 0.05f) {
                playerYaw = yawFromDir(dx, dz)
            }
        }

        // Perfect Dodge is exclusive to sheathed stance and cleanly timed with an enemy spear thrust
        var triggeredPerfect = false
        if (!settings.weaponsDrawn && settings.guardsEnabled) {
            for (gi in guards.indices) {
                val g = guards[gi]
                if (g.fallState != GuardFallState.STANDING) continue
                if (!g.isAttacking || g.hasDealtDamageThisAttack) continue
                val maxAtkWin = if (g.shieldBroken) GUARD_PUNCH_DURATION * 0.85f else 0.98f
                if (g.attackTimer !in 0.18f..maxAtkWin) continue
                val d = hypot(g.pos.x - playerPos.x, g.pos.z - playerPos.z)
                val maxRange = if (g === locked) 3.55f else 3.20f
                if (d <= maxRange) {
                    triggeredPerfect = true
                    g.hasDealtDamageThisAttack = true
                }
            }
        }

        isBackJumping = true
        backJumpIsShadowDash = inCombatShadow || isSideDodge
        isPerfectDodge = triggeredPerfect
        perfectDodgePendingGather = triggeredPerfect
        if (triggeredPerfect) {
            perfectDodgeFlashTimer = 0.50f
            perfectDodgeCount++
            SoundEffects.playPerfectDodge()
        }
        backJumpTimer = 0f
        backJumpProgress = 0f
        if (isSideDodge && locked != null) {
            val ldx = locked.pos.x - playerPos.x
            val ldz = locked.pos.z - playerPos.z
            val lDist = hypot(ldx, ldz).coerceAtLeast(0.05f)
            val fwdX = ldx / lDist
            val fwdZ = ldz / lDist
            val rightX = -fwdZ
            val rightZ = fwdX
            val sideSign = if (dodgeDirection == DodgeDirection.RIGHT) 1f else -1f
            val rawX = rightX * sideSign + fwdX * 0.22f
            val rawZ = rightZ * sideSign + fwdZ * 0.22f
            val rawMag = hypot(rawX, rawZ).coerceAtLeast(1e-4f)
            backJumpDirX = rawX / rawMag
            backJumpDirZ = rawZ / rawMag
            backJumpDuration = SIDE_DODGE_DURATION
            backJumpDistance = SIDE_DODGE_DIST * (if (enhanced) 1.22f else 1f)
            backJumpPeakHeight = SIDE_DODGE_HEIGHT
        } else {
            backJumpDuration = if (inCombatShadow) BACK_JUMP_SHADOW_DURATION else BACK_JUMP_DURATION
            backJumpDistance = (if (inCombatShadow) BACK_JUMP_SHADOW_DIST else BACK_JUMP_DIST) * (if (enhanced) 1.22f else 1f)
            backJumpPeakHeight = if (inCombatShadow) BACK_JUMP_SHADOW_HEIGHT else BACK_JUMP_HEIGHT
            backJumpDirX = -sinDeg(playerYaw)
            backJumpDirZ = -cosDeg(playerYaw)
        }
        dodgeCooldownTimer = backJumpDuration + DODGE_COOLDOWN
        val baseIFrames = if (triggeredPerfect) backJumpDuration else backJumpDuration * 0.65f
        dodgeIFrameTimer = baseIFrames + (if (enhanced) 0.12f else 0f)
        backJumpStartX = playerPos.x
        backJumpStartY = playerPos.y
        backJumpStartZ = playerPos.z
        turnLean = 0f
        playerVel = Vec3()
        horizontalSpeed = 0f
        actionState = if (dodgeDirection == DodgeDirection.BACK) PlayerActionState.BACK_JUMP else PlayerActionState.SIDE_DODGE
        if (triggeredPerfect) {
            backJumpAftermathTimer = 0.26f
            combatShakeTimer = 0.12f
            combatShakeMag = 0.038f
            spawnRipple(playerPos.x, playerPos.y + 0.03f, playerPos.z, 1.95f, loud = false)
        } else if (inCombatShadow) {
            backJumpAftermathTimer = 0.22f
            combatShakeTimer = 0.11f
            combatShakeMag = 0.032f
            spawnRipple(playerPos.x, playerPos.y + 0.03f, playerPos.z, 1.55f, loud = false)
        } else {
            spawnRipple(playerPos.x, playerPos.y + 0.03f, playerPos.z, 1.10f, loud = false)
        }
    }

    private fun updateBackJump(dt: Float) {
        backJumpTimer += dt
        val p = (backJumpTimer / backJumpDuration).coerceIn(0f, 1f)
        backJumpProgress = p

        val locked = lockedGuard
        if (locked != null) {
            val dx = locked.pos.x - playerPos.x
            val dz = locked.pos.z - playerPos.z
            if (hypot(dx, dz) > 0.05f) {
                playerYaw = wrapAngleDeg(lerpAngleDeg(playerYaw, yawFromDir(dx, dz), (22f * dt).coerceIn(0f, 1f)))
            }
        }

        val inv = 1f - p
        val ease = if (backJumpIsShadowDash) {
            1f - inv * inv * inv
        } else {
            1f - inv * inv
        }
        val targetX = backJumpStartX + backJumpDirX * backJumpDistance * ease
        val targetZ = backJumpStartZ + backJumpDirZ * backJumpDistance * ease

        val rawDx = targetX - playerPos.x
        val rawDz = targetZ - playerPos.z
        val stepDist = hypot(rawDx, rawDz)
        val subSteps = max(1, min(6, (stepDist / 0.10f).toInt() + 1))
        var nx = playerPos.x
        var nz = playerPos.z
        val minX = LevelData.WORLD_MIN_X + PLAYER_RADIUS
        val maxX = LevelData.WORLD_MAX_X - PLAYER_RADIUS
        val minZ = LevelData.WORLD_MIN_Z + PLAYER_RADIUS
        val maxZ = LevelData.WORLD_MAX_Z - PLAYER_RADIUS
        for (i in 0 until subSteps) {
            val candX = clamp(nx + rawDx / subSteps, minX, maxX)
            val candZ = clamp(nz + rawDz / subSteps, minZ, maxZ)
            resolveHorizontalCollisionsInto(candX, backJumpStartY, candZ, tmpXZ, includeGuards = true)
            nx = clamp(tmpXZ[0], minX, maxX)
            nz = clamp(tmpXZ[1], minZ, maxZ)
        }

        horizontalSpeed = if (dt > 1e-4f) hypot(nx - playerPos.x, nz - playerPos.z) / dt else 0f
        val hopY = sin(p * Math.PI.toFloat()) * backJumpPeakHeight
        val floorAtPos = findSupportFloor(nx, backJumpStartY + 0.18f, nz)
        val ny = max(floorAtPos, backJumpStartY + hopY)
        playerPos = Vec3(nx, ny, nz)
        actionState = if (dodgeDirection == DodgeDirection.BACK) PlayerActionState.BACK_JUMP else PlayerActionState.SIDE_DODGE

        if (p >= 1f) {
            val wasPerfect = perfectDodgePendingGather
            isBackJumping = false
            isPerfectDodge = false
            perfectDodgePendingGather = false
            backJumpProgress = 0f
            dodgeCooldownTimer = DODGE_COOLDOWN
            val endFloor = findSupportFloor(nx, backJumpStartY + 0.18f, nz)
            if (endFloor < backJumpStartY - 0.12f) {
                grounded = false
                playerVel = Vec3(backJumpDirX * 1.4f, -0.4f, backJumpDirZ * 1.4f)
                actionState = PlayerActionState.FALL
            } else {
                grounded = true
                playerPos = Vec3(nx, endFloor, nz)
                playerVel = Vec3()
                landingImpact = if (backJumpIsShadowDash) 0.24f else 0.18f
                spawnRipple(nx, endFloor + 0.03f, nz, 0.95f, loud = false)
                if (wasPerfect) {
                    startGatherDust()
                } else {
                    actionState = PlayerActionState.IDLE
                }
            }
        }
    }

    private fun startGatherDust() {
        isGatheringDust = true
        gatherDustTimer = 0f
        gatherDustProgress = 0f
        enhancedDustWindowTimer = 0f
        playerBalanceRegenDelay = 0f
        horizontalSpeed = 0f
        playerVel = Vec3()
        val locked = lockedGuard
        if (locked != null) {
            val dx = locked.pos.x - playerPos.x
            val dz = locked.pos.z - playerPos.z
            if (hypot(dx, dz) > 0.05f) playerYaw = yawFromDir(dx, dz)
        }
        actionState = PlayerActionState.GATHER_DUST
        spawnRipple(playerPos.x, playerPos.y + 0.03f, playerPos.z, 1.0f, loud = false)
    }

    private fun updateGatherDust(dt: Float) {
        gatherDustTimer += dt
        gatherDustProgress = (gatherDustTimer / GATHER_DUST_DURATION).coerceIn(0f, 1f)
        horizontalSpeed = 0f
        val locked = lockedGuard
        if (locked != null) {
            val dx = locked.pos.x - playerPos.x
            val dz = locked.pos.z - playerPos.z
            if (hypot(dx, dz) > 0.05f) {
                playerYaw = wrapAngleDeg(lerpAngleDeg(playerYaw, yawFromDir(dx, dz), (18f * dt).coerceIn(0f, 1f)))
            }
        }
        actionState = PlayerActionState.GATHER_DUST
    }

    private fun startDustThrow(enhanced: Boolean) {
        isDustThrowing = true
        dustThrowIsEnhanced = enhanced
        dustThrowActionTimer = 0f
        dustThrowActionDuration = if (enhanced) DUST_THROW_FAST_DURATION else DUST_THROW_DURATION
        dustThrowActionProgress = 0f
        dustThrowHitApplied = false
        dustThrowCooldown = if (enhanced) 0.20f else DUST_THROW_COOLDOWN
        val effRange = if (enhanced) DUST_THROW_RANGE + DUST_THROW_ENHANCED_EXTRA_RANGE else DUST_THROW_RANGE

        // Face locked guard or nearest guard in front camera cone
        val locked = lockedGuard
        if (locked != null) {
            val dx = locked.pos.x - playerPos.x
            val dz = locked.pos.z - playerPos.z
            if (hypot(dx, dz) > 0.05f) playerYaw = yawFromDir(dx, dz)
        } else {
            val camFwdX = sinDeg(camYaw)
            val camFwdZ = cosDeg(camYaw)
            var bestG: GuardRuntime? = null
            var bestScore = Float.NEGATIVE_INFINITY
            if (settings.guardsEnabled) {
                for (gi in guards.indices) {
                    val g = guards[gi]
                    if (g.fallState != GuardFallState.STANDING) continue
                    val dx = g.pos.x - playerPos.x
                    val dz = g.pos.z - playerPos.z
                    val d = hypot(dx, dz)
                    if (d > effRange + 0.8f || d < 0.05f) continue
                    val dot = (dx / d) * camFwdX + (dz / d) * camFwdZ
                    if (dot > 0.35f) {
                        val score = dot * 2f - d * 0.4f
                        if (score > bestScore) {
                            bestScore = score
                            bestG = g
                        }
                    }
                }
            }
            if (bestG != null) {
                playerYaw = yawFromDir(bestG.pos.x - playerPos.x, bestG.pos.z - playerPos.z)
            } else {
                playerYaw = camYaw
            }
        }

        val fwdX = sinDeg(playerYaw)
        val fwdZ = cosDeg(playerYaw)
        dustThrowStartPos = playerPos
        val rawEndX = playerPos.x + fwdX * 0.44f
        val rawEndZ = playerPos.z + fwdZ * 0.44f
        resolveHorizontalCollisionsInto(rawEndX, playerPos.y, rawEndZ, outXZ = tmpXZ, includeGuards = true)
        dustThrowLungeEndPos = Vec3(tmpXZ[0], playerPos.y, tmpXZ[1])

        playerVel = Vec3()
        horizontalSpeed = 0f
        actionState = PlayerActionState.DUST_THROW
        spawnRipple(playerPos.x, playerPos.y + 0.03f, playerPos.z, 1.1f, loud = false)
    }

    private fun updateDustThrow(dt: Float) {
        dustThrowActionTimer += dt
        val p = (dustThrowActionTimer / dustThrowActionDuration).coerceIn(0f, 1f)
        dustThrowActionProgress = p

        // Forward lunge during Step 02 (release)
        val lungeStart = if (dustThrowIsEnhanced) 0.14f else 0.22f
        val lungeEnd = if (dustThrowIsEnhanced) 0.46f else 0.50f
        if (p in lungeStart..lungeEnd) {
            val u = ((p - lungeStart) / (lungeEnd - lungeStart)).coerceIn(0f, 1f)
            val e = 1f - (1f - u) * (1f - u)
            val nx = lerp(dustThrowStartPos.x, dustThrowLungeEndPos.x, e)
            val nz = lerp(dustThrowStartPos.z, dustThrowLungeEndPos.z, e)
            resolveHorizontalCollisionsInto(nx, playerPos.y, nz, tmpXZ, includeGuards = true)
            horizontalSpeed = if (dt > 1e-4f) hypot(tmpXZ[0] - playerPos.x, tmpXZ[1] - playerPos.z) / dt else 0f
            playerPos = Vec3(tmpXZ[0], playerPos.y, tmpXZ[1])
        } else {
            horizontalSpeed = 0f
        }

        val impactT = if (dustThrowIsEnhanced) 0.34f else 0.44f
        if (!dustThrowHitApplied && p >= impactT) {
            dustThrowHitApplied = true
            val fwdX = sinDeg(playerYaw)
            val fwdZ = cosDeg(playerYaw)
            dustThrowSplashPos = Vec3(
                playerPos.x + fwdX * 0.34f,
                playerPos.y + 1.04f,
                playerPos.z + fwdZ * 0.34f
            )
            dustThrowSplashYaw = playerYaw
            dustThrowSplashEnhanced = dustThrowIsEnhanced
            dustThrowSplashTimer = if (dustThrowIsEnhanced) 0.80f else 0.72f
            spawnRipple(playerPos.x, playerPos.y + 0.03f, playerPos.z, 0.90f, loud = false)

            var landedAny = false
            if (settings.guardsEnabled) {
                val effRange = if (dustThrowIsEnhanced) DUST_THROW_RANGE + DUST_THROW_ENHANCED_EXTRA_RANGE else DUST_THROW_RANGE
                val apexX = playerPos.x - fwdX * 0.18f
                val apexZ = playerPos.z - fwdZ * 0.18f
                val minConeDot = cosDeg(DUST_THROW_CONE_HALF_DEG)
                for (gi in guards.indices) {
                    val g = guards[gi]
                    if (g.fallState != GuardFallState.STANDING) continue
                    if (abs(g.pos.y - playerPos.y) > 1.25f) continue
                    val dx = g.pos.x - playerPos.x
                    val dz = g.pos.z - playerPos.z
                    val d = hypot(dx, dz)
                    if (d > effRange + 0.15f) continue
                    val cdx = g.pos.x - apexX
                    val cdz = g.pos.z - apexZ
                    val cd = hypot(cdx, cdz)
                    val cInv = if (cd > 1e-4f) 1f / cd else 1f
                    val coneDot = (cdx * cInv) * fwdX + (cdz * cInv) * fwdZ
                    if (coneDot < minConeDot) continue
                    if (!hasLineOfSightRaw(playerPos.x, playerPos.y + 1.0f, playerPos.z, g.pos.x, g.pos.y + 1.05f, g.pos.z)) continue
                    val invD = if (d > 1e-4f) 1f / d else 1f
                    val dirX = dx * invD
                    val dirZ = dz * invD

                    // Normal 1s throw can be evaded by alert facing guards; enhanced throw from Gathering Dust stance hits cleanly
                    val gFwdX = sinDeg(g.yawDeg)
                    val gFwdZ = cosDeg(g.yawDeg)
                    val guardFacing = (gFwdX * (-dirX) + gFwdZ * (-dirZ)) > 0.18f
                    val canEvade = !dustThrowIsEnhanced && guardFacing && g.stunTimer <= 0f && !g.isBalanceBroken &&
                        g.kickReactState == GuardKickReactState.NONE && g.alertLevel >= 0.35f
                    if (canEvade && kotlin.random.Random.nextFloat() < DUST_THROW_EVADE_CHANCE) {
                        val sideSign = if (gi % 2 == 0) 1f else -1f
                        g.evadeDirX = -dirZ * sideSign
                        g.evadeDirZ = dirX * sideSign
                        g.evadeTimer = GUARD_EVADE_DURATION
                        g.isAttacking = false
                        g.attackTimer = 0f
                        g.hasDealtDamageThisAttack = false
                        g.hasPlayedAttackSound = false
                        g.seesPlayer = true
                        g.alertLevel = 1f
                    } else {
                        landedAny = true
                        g.dustBlindedTimer = DUST_THROW_BLIND_DURATION
                        g.stunTimer = max(g.stunTimer, DUST_THROW_BLIND_DURATION)
                        g.isAttacking = false
                        g.attackTimer = 0f
                        g.hasDealtDamageThisAttack = false
                        g.hasPlayedAttackSound = false
                        g.seesPlayer = true
                        g.alertLevel = 1f
                    }
                }
            }
            if (landedAny) {
                SoundEffects.playHitImpact()
                combatShakeTimer = 0.14f
                combatShakeMag = if (dustThrowIsEnhanced) 0.062f else 0.044f
            }
        }

        actionState = PlayerActionState.DUST_THROW
        if (p >= 1f) {
            isDustThrowing = false
            dustThrowActionProgress = 0f
            dustThrowIsEnhanced = false
            actionState = PlayerActionState.IDLE
        }
    }

    private fun findFinisherTargetGuard(): GuardRuntime? {
        if (!settings.guardsEnabled) return null
        val target = lockedGuard ?: return null
        val onGround = target.fallState == GuardFallState.KNOCKED_DOWN ||
            target.fallState == GuardFallState.SWEPT_FALLING ||
            (target.fallState == GuardFallState.GETTING_UP && target.fallAnimProgress < 0.35f)
        if (!onGround) return null
        if (abs(target.pos.y - playerPos.y) > 0.85f) return null
        val dist = hypot(target.pos.x - playerPos.x, target.pos.z - playerPos.z)
        val maxRange = if (isGatheringDust) FINISHER_BLINK_RANGE else FINISHER_RANGE
        if (dist > maxRange || dist < 0.05f) return null
        if (!hasLineOfSightRaw(playerPos.x, playerPos.y + 0.85f, playerPos.z, target.pos.x, target.pos.y + 0.65f, target.pos.z)) return null
        return target
    }

    private fun startFinisher(target: GuardRuntime) {
        isFinishing = true
        isSheathingAnim = false
        finisherIsLethal = settings.weaponsDrawn
        activeFinisherGuard = target
        finisherTargetGuard = null
        finisherTimer = 0f
        finisherProgress = 0f
        finisherLeapY = 0f
        finisherImpactApplied = false
        finisherStartPos = playerPos

        // Land right astride/beside the downed guard's torso
        val chestX = target.pos.x + target.sweepHitDirX * 0.14f
        val chestZ = target.pos.z + target.sweepHitDirZ * 0.14f
        val dx = chestX - playerPos.x
        val dz = chestZ - playerPos.z
        val dist = hypot(dx, dz).coerceAtLeast(0.05f)
        val nx = dx / dist
        val nz = dz / dist
        val landX = chestX - nx * 0.42f
        val landZ = chestZ - nz * 0.42f
        resolveHorizontalCollisionsInto(landX, playerPos.y, landZ, outXZ = tmpXZ, includeGuards = false)
        finisherEndPos = Vec3(tmpXZ[0], playerPos.y, tmpXZ[1])
        playerYaw = yawFromDir(nx, nz)
        playerVel = Vec3()
        horizontalSpeed = 0f
        actionState = PlayerActionState.FINISHER
        // Freeze guard flat on the ground during the plunge so he never pops up mid-animation
        target.fallState = GuardFallState.KNOCKED_DOWN
        target.fallTimer = 0f
        target.fallAnimProgress = 1f
        spawnRipple(playerPos.x, playerPos.y + 0.03f, playerPos.z, 1.35f, loud = false)
    }

    private fun updateFinisher(dt: Float) {
        finisherTimer += dt
        val p = (finisherTimer / FINISHER_DURATION).coerceIn(0f, 1f)
        finisherProgress = p
        val target = activeFinisherGuard

        // Travel cleanly over the guard during Steps 2–5 (0.14..0.60)
        if (p in 0.12f..FINISHER_IMPACT_T) {
            val u = ((p - 0.12f) / (FINISHER_IMPACT_T - 0.12f)).coerceIn(0f, 1f)
            val eased = u * u * (3f - 2f * u)
            val nx = lerp(finisherStartPos.x, finisherEndPos.x, eased)
            val nz = lerp(finisherStartPos.z, finisherEndPos.z, eased)
            resolveHorizontalCollisionsInto(nx, playerPos.y, nz, tmpXZ, includeGuards = false)
            playerPos = Vec3(tmpXZ[0], playerPos.y, tmpXZ[1])
        }

        // Dramatic leaping plunge arc (apex at Step 3 ~0.34, dive slam down at Step 6 ~0.60)
        finisherLeapY = when {
            p < 0.12f -> 0f
            p < 0.36f -> {
                val u = (p - 0.12f) / 0.24f
                sin(u * Math.PI.toFloat() * 0.5f) * 1.18f
            }
            p < FINISHER_IMPACT_T -> {
                val u = (p - 0.36f) / (FINISHER_IMPACT_T - 0.36f)
                val slam = 1f - u * u
                slam * 1.18f
            }
            else -> 0f
        }

        // Step 6 Impact (exact plunge contact!)
        if (!finisherImpactApplied && p >= FINISHER_IMPACT_T && target != null) {
            finisherImpactApplied = true
            SoundEffects.playHitImpact()
            finisherImpactPos = Vec3(target.pos.x + target.sweepHitDirX * 0.12f, target.pos.y + 0.28f, target.pos.z + target.sweepHitDirZ * 0.12f)
            finisherImpactFlashTimer = 0.52f
            guardSlamDustPos = Vec3(target.pos.x, target.pos.y + 0.12f, target.pos.z)
            guardSlamDustTimer = 0.72f
            combatShakeTimer = 0.26f
            combatShakeMag = if (finisherIsLethal) 0.12f else 0.095f
            target.fallState = if (finisherIsLethal) GuardFallState.DEFEATED else GuardFallState.KNOCKED_OUT
            target.fallTimer = 0f
            target.fallAnimProgress = 1f
            if (finisherIsLethal) {
                target.hp = 0f
            } else {
                target.balance = 0f
                target.isBalanceBroken = true
            }
            target.seesPlayer = false
            target.alertLevel = 0f
            target.stunTimer = 999f
            lockedGuard = null
            spawnRipple(finisherImpactPos.x, target.pos.y + 0.03f, finisherImpactPos.z, if (finisherIsLethal) 2.5f else 2.0f, loud = true)
        }

        actionState = PlayerActionState.FINISHER
        if (p >= 1f) {
            isFinishing = false
            finisherProgress = 0f
            finisherLeapY = 0f
            finisherAftermathTimer = 0.65f
            activeFinisherGuard = null
            actionState = PlayerActionState.IDLE
        }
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
            hitGuard.alertLevel = 1f
            hitGuard.seesPlayer = true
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
            isHellSweeping -> 3.45f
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
            isHellSweeping -> 1.12f
            isCoverDashing && dashIsLow -> 0.96f
            isWallLeaning && crouching -> 1.16f
            isWallLeaning -> 1.44f
            crouching -> 1.02f
            isClimbing -> 1.36f
            else -> 1.42f
        }
        val targetFov = when {
            isCoverDashing -> 65f
            isHellSweeping -> 62f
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
                if (!isBlockActive(block)) continue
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
                val block = LevelData.blocks[bi]
                if (!isBlockActive(block)) continue
                val b = block.bounds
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
                val block = LevelData.blocks[bi]
                if (!isBlockActive(block)) continue
                val b = block.bounds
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
                val block = LevelData.blocks[bi]
                if (!isBlockActive(block)) continue
                val b = block.bounds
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

        // Keep camera inside Prison Block 4 bounds and strictly below any room roof/ceiling
        cx = clamp(cx, LevelData.WORLD_MIN_X + CAM_COLLISION_RADIUS, LevelData.WORLD_MAX_X - CAM_COLLISION_RADIUS)
        cz = clamp(cz, LevelData.WORLD_MIN_Z + CAM_COLLISION_RADIUS, LevelData.WORLD_MAX_Z - CAM_COLLISION_RADIUS)
        val finalCeil = findCeilingAbove(cx, playerPos.y, cz)
        if (finalCeil != null) {
            cy = min(cy, finalCeil - 0.22f)
        }

        // Subtle impact micro-shake on Hell Sweep contact and guard hard slam
        val shakeX = if (combatShakeTimer > 0f) sin(worldTime * 68f) * combatShakeMag * (combatShakeTimer / 0.24f).coerceIn(0f, 1f) else 0f
        val shakeY = if (combatShakeTimer > 0f) kotlin.math.cos(worldTime * 54f) * combatShakeMag * 0.7f * (combatShakeTimer / 0.24f).coerceIn(0f, 1f) else 0f
        camPos = Vec3(cx + shakeX, cy + shakeY, cz)
        val lookAheadDist = when {
            isAimingDustBag -> 3.15f
            isWallLeaning -> 2.85f
            else -> 2.20f
        }
        val lookDownScale = if (isAimingDustBag) 0.72f else 0.85f
        // Look slightly past the player's shoulder along camera forward
        camLookAt = Vec3(
            x = pivot.x + fwd.x * lookAheadDist + shakeX * 0.4f,
            y = pivot.y - sinDeg(camPitch) * lookDownScale + shakeY * 0.4f,
            z = pivot.z + fwd.z * lookAheadDist
        )
    }
}
