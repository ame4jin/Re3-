package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import android.os.SystemClock
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import com.example.R
import com.example.game.ContextPrompt
import com.example.game.GameEngine
import com.example.game.GameSettings
import com.example.game.HudSnapshot
import com.example.game.PlayerActionState
import com.example.game.QuickItemType
import com.example.game.StealthLevel
import com.example.ui.theme.BrassContainer
import com.example.ui.theme.BrassPrimary
import com.example.ui.theme.CharcoalSurface
import com.example.ui.theme.CharcoalSurfaceSolid
import com.example.ui.theme.ClimbCyan
import com.example.ui.theme.CoverDashYellow
import com.example.ui.theme.DustSand
import com.example.ui.theme.MistText
import com.example.ui.theme.ParchmentText
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.StealthCaution
import com.example.ui.theme.StealthDetected
import com.example.ui.theme.StealthHidden
import com.example.ui.theme.StealthShadow
import java.util.Locale
import kotlin.math.hypot

private val JOYSTICK_TICK_DIRS = arrayOf(
    Offset(0f, -1f),
    Offset(0f, 1f),
    Offset(-1f, 0f),
    Offset(1f, 0f)
)

@Composable
fun StealthHud(
    engine: GameEngine,
    snapshot: HudSnapshot,
    settings: GameSettings,
    onToggleWeapons: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    var activeLookPos by remember { mutableStateOf<Offset?>(null) }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val compactWidth = maxWidth < 520.dp || maxHeight < 420.dp
        val joystickSize = if (compactWidth) 114.dp else 138.dp
        val primaryBtnSize = if (compactWidth) 62.dp else 72.dp
        val secondaryBtnSize = if (compactWidth) 50.dp else 56.dp
        val leftMedallionSize = if (compactWidth) 48.dp else 54.dp
        val camCd = stringResource(R.string.cd_camera_pad)

        // Full-screen true MULTI-TOUCH camera look layer:
        // Tracks every unconsumed pointer independently so movement joystick + action buttons + camera look
        // all work simultaneously with zero stolen touches!
        Box(
            modifier = Modifier
                .fillMaxSize()
                .semantics { contentDescription = camCd }
                .testTag("camera_drag_surface")
                .pointerInput(Unit) {
                    val activeCamPointers = mutableSetOf<PointerId>()
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent()
                            var primaryLook: Offset? = null
                            val midX = size.width * 0.5f
                            for (change in event.changes) {
                                if (change.isConsumed) {
                                    activeCamPointers.remove(change.id)
                                    continue
                                }
                                if (change.pressed) {
                                    if (activeCamPointers.contains(change.id)) {
                                        val delta = change.positionChange()
                                        if (delta.x != 0f || delta.y != 0f) {
                                            engine.addCameraDrag(delta.x, delta.y)
                                            change.consume()
                                        }
                                        primaryLook = change.position
                                    } else {
                                        // Standard camera orbit: right half and upper screen
                                        val onCameraSide = change.position.x >= midX * 0.65f || change.position.y <= size.height * 0.65f
                                        if (onCameraSide) {
                                            activeCamPointers.add(change.id)
                                            primaryLook = change.position
                                        }
                                    }
                                } else {
                                    activeCamPointers.remove(change.id)
                                }
                            }
                            activeLookPos = if (activeCamPointers.isEmpty()) null else primaryLook
                        }
                    }
                }
        )

        // Subtle floating touch-look reticle ring while dragging the camera
        val lookOffset = activeLookPos
        if (lookOffset != null) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawCircle(
                    color = BrassPrimary.copy(alpha = 0.22f),
                    radius = 28.dp.toPx(),
                    center = lookOffset,
                    style = Stroke(width = 1.6.dp.toPx())
                )
                drawCircle(
                    color = BrassPrimary.copy(alpha = 0.45f),
                    radius = 4.dp.toPx(),
                    center = lookOffset
                )
            }
        }

        // Subtle vignette edge framing around top/bottom for readability over dusk sky
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(92.dp)
                .align(Alignment.TopCenter)
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0x78090B10), Color.Transparent)
                    )
                )
        )

        // Safe-area HUD chrome
        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            // ===== TOP BAR =====
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Top-Left: Player vital bars and stance toggle medallion
                val bladesOut = settings.weaponsDrawn
                val sheathColor = if (bladesOut) StealthDetected else BrassPrimary

                Column(verticalArrangement = Arrangement.spacedBy(if (compactWidth) 5.dp else 8.dp)) {

                    // Player HP & Balance ornate bar switching crest between unsheathed (blade) and sheathed (empty)
                    PlayerVitalBars(
                        hp = snapshot.playerHp,
                        maxHp = snapshot.playerMaxHp,
                        balance = snapshot.playerBalance,
                        maxBalance = snapshot.playerMaxBalance,
                        staggered = snapshot.playerStaggered,
                        weaponsDrawn = bladesOut,
                        compact = compactWidth,
                        onToggleWeapons = onToggleWeapons,
                        modifier = Modifier.testTag("player_vital_bars")
                    )

                    TapActionButton(
                        icon = StealthIcons.CrossedBlades,
                        label = stringResource(if (bladesOut) R.string.action_sheathe else R.string.action_draw),
                        size = leftMedallionSize,
                        active = bladesOut,
                        activeColor = sheathColor,
                        onClick = onToggleWeapons,
                        modifier = Modifier.testTag("sheathe_toggle_button")
                    )
                }

                // Top-Center: Subtle forged stealth badge + Prison Block 4 key/exit status pills
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    androidx.compose.animation.AnimatedVisibility(
                        visible = snapshot.stealthLevel != StealthLevel.EXPOSED || snapshot.isLowCeiling,
                        enter = fadeIn(),
                        exit = fadeOut()
                    ) {
                        StealthIndicatorPill(
                            stealthLevel = snapshot.stealthLevel,
                            detectionProgress = snapshot.detectionProgress,
                            isLowCeiling = snapshot.isLowCeiling,
                            modifier = Modifier.testTag("stealth_indicator_pill")
                        )
                    }
                    if (snapshot.hasPrisonKeys && !snapshot.levelComplete) {
                        Surface(
                            color = CharcoalSurfaceSolid.copy(alpha = 0.78f),
                            shape = RoundedCornerShape(10.dp),
                            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE8B945).copy(alpha = 0.75f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.hud_obj_keys).uppercase(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFFF6D273)
                                )
                            }
                        }
                    }
                    androidx.compose.animation.AnimatedVisibility(
                        visible = snapshot.showKeyCollectedBanner || snapshot.showSewerLockedHint,
                        enter = fadeIn(),
                        exit = fadeOut()
                    ) {
                        val isKey = snapshot.showKeyCollectedBanner
                        Surface(
                            color = CharcoalSurfaceSolid.copy(alpha = 0.88f),
                            shape = RoundedCornerShape(10.dp),
                            border = androidx.compose.foundation.BorderStroke(
                                1.dp,
                                if (isKey) Color(0xFFE8B945) else StealthCaution
                            )
                        ) {
                            Text(
                                text = stringResource(
                                    if (isKey) R.string.hud_keys_collected else R.string.hud_sewer_locked
                                ),
                                style = MaterialTheme.typography.labelMedium,
                                color = if (isKey) Color(0xFFF6D273) else StealthCaution,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                            )
                        }
                    }
                }

                // Top-Right: Shoulder Swap, Lock-On, Reset, Settings (with corner filigree plaque)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TopIconControl(
                        icon = StealthIcons.SwapHoriz,
                        contentDescription = stringResource(R.string.action_shoulder),
                        badgeText = if (snapshot.shoulderRight) "R" else "L",
                        onClick = { engine.toggleShoulder() },
                        testTag = "shoulder_swap_button"
                    )
                    TopIconControl(
                        icon = StealthIcons.CenterFocusStrong,
                        contentDescription = stringResource(R.string.action_lock_on),
                        active = snapshot.isEnemyLockedOn,
                        onClick = { engine.toggleEnemyLockOn() },
                        testTag = "lock_on_button"
                    )
                    TopIconControl(
                        icon = Icons.Rounded.Refresh,
                        contentDescription = stringResource(R.string.action_reset),
                        onClick = { engine.resetPlayer() },
                        testTag = "reset_position_button"
                    )
                    TopIconControl(
                        icon = Icons.Rounded.Settings,
                        contentDescription = stringResource(R.string.action_settings),
                        isCornerCrest = true,
                        onClick = onOpenSettings,
                        testTag = "settings_button"
                    )
                }
            }

            // Subtle over-the-shoulder center focus dot (yellow ring on cover dash lock, sand/red when aiming dust bag)
            when {
                snapshot.isAimingDustBag -> {
                    val aimTint = if (snapshot.dustAimHitEnemy) StealthDetected else DustSand
                    Box(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .size(22.dp)
                            .clip(CircleShape)
                            .border(1.8.dp, aimTint.copy(alpha = 0.90f), CircleShape)
                    )
                }
                snapshot.canCoverDash -> {
                    Box(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .size(20.dp)
                            .clip(CircleShape)
                            .border(1.8.dp, CoverDashYellow.copy(alpha = 0.92f), CircleShape)
                    )
                }
                else -> {
                    Box(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .size(4.dp)
                            .clip(CircleShape)
                            .background(Color(0x55F3ECE0))
                    )
                }
            }

            // Subtle aiming banner floating cleanly above the mid-bottom item button while holding Dust Bomb
            if (snapshot.isAimingDustBag) {
                val aimAccent = if (snapshot.dustAimHitEnemy) StealthDetected else DustSand
                Surface(
                    color = CharcoalSurface,
                    shape = RoundedCornerShape(16.dp),
                    border = androidx.compose.foundation.BorderStroke(1.2.dp, aimAccent),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = secondaryBtnSize + 24.dp)
                        .minimumInteractiveComponentSize()
                        .clickable { engine.cancelDustBagAim() }
                        .testTag("cancel_aim_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.hud_dust_cancel),
                            tint = aimAccent,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = stringResource(R.string.hud_dust_cancel),
                            style = MaterialTheme.typography.labelLarge,
                            color = aimAccent
                        )
                    }
                }
            }

            val isClimbContext = snapshot.contextPrompt == ContextPrompt.CLIMB ||
                snapshot.contextPrompt == ContextPrompt.VAULT ||
                snapshot.actionState == PlayerActionState.CLIMB
            val isAimingBomb = snapshot.isAimingDustBag
            val showCoverButton = isAimingBomb ||
                snapshot.isWallLeaning ||
                snapshot.canWallLean ||
                snapshot.canCoverDash ||
                snapshot.canCornerTurn
            val isCoverHighlighted = isAimingBomb ||
                snapshot.isWallLeaning ||
                snapshot.canWallLean ||
                snapshot.canCoverDash ||
                snapshot.canCornerTurn
            val coverBtnIcon = when {
                isAimingBomb -> StealthIcons.DustPouch
                snapshot.canCornerTurn -> if (snapshot.cornerTurnRight) StealthIcons.TurnRight else StealthIcons.TurnLeft
                snapshot.canCoverDash -> Icons.AutoMirrored.Rounded.ArrowForward
                else -> StealthIcons.WallLean
            }
            val coverBtnLabel = when {
                isAimingBomb -> stringResource(R.string.action_fire)
                snapshot.canCornerTurn -> stringResource(R.string.action_turn)
                snapshot.canCoverDash -> stringResource(R.string.action_dash)
                else -> stringResource(R.string.action_cover)
            }
            val coverBtnColor = when {
                isAimingBomb && snapshot.dustAimHitEnemy -> StealthDetected
                isAimingBomb -> DustSand
                snapshot.canCornerTurn -> BrassPrimary
                snapshot.canCoverDash -> CoverDashYellow
                snapshot.isWallLeaning -> BrassPrimary
                else -> StealthHidden
            }

            // ===== CROUCH ABOVE LEFT COMPASS-ROSE JOYSTICK & RIGHT IRON MEDALLIONS =====
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(if (compactWidth) 5.dp else 8.dp),
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 8.dp, bottom = 6.dp)
            ) {
                TapActionButton(
                    icon = if (snapshot.isLowCeiling) StealthIcons.Lock else StealthIcons.CrouchStealth,
                    label = stringResource(R.string.action_crouch),
                    size = secondaryBtnSize,
                    active = snapshot.isCrouching,
                    activeColor = StealthHidden,
                    onClick = { engine.toggleCrouch() },
                    modifier = Modifier.testTag("crouch_button")
                )

                VirtualJoystick(
                    size = joystickSize,
                    isCrouching = snapshot.isCrouching,
                    isSprinting = snapshot.isSprinting,
                    onMove = { x, y -> engine.setJoystick(x, y) },
                    modifier = Modifier.testTag("movement_joystick")
                )
            }

            // Mid-bottom Quick Item medallion: hold & slide left/right to switch item, tap to use
            QuickItemButton(
                selectedItem = snapshot.selectedQuickItem,
                isAimingDustBag = isAimingBomb,
                isThrowingDust = snapshot.isThrowingDust,
                itemsLockedByStance = snapshot.itemsLockedByStance,
                enhancedDustWindowFrac = snapshot.enhancedDustWindowFrac,
                size = secondaryBtnSize,
                onUseItem = { engine.useQuickItem() },
                onSelectItem = { item -> engine.selectQuickItem(item) },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 8.dp)
                    .testTag("dust_bag_button")
            )

            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 6.dp, bottom = 8.dp)
                    .width(if (compactWidth) 268.dp else 306.dp)
                    .height(if (compactWidth) 164.dp else 180.dp)
            ) {
                if (showCoverButton) {
                    TapActionButton(
                        icon = coverBtnIcon,
                        label = coverBtnLabel,
                        size = secondaryBtnSize,
                        active = isCoverHighlighted,
                        activeColor = coverBtnColor,
                        onClick = { engine.toggleWallCover() },
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(end = 6.dp, top = 6.dp)
                            .testTag("cover_button")
                    )
                }

                val kickBtnSize = if (compactWidth) 54.dp else 60.dp
                val enhancedStanceColor = Color(0xFFFF8C2B)
                val gatherEnhanced = snapshot.isGatheringDust
                if (!isAimingBomb && snapshot.actionState != PlayerActionState.CLIMB && snapshot.actionState != PlayerActionState.MANTLE) {
                    if (snapshot.canFinisher) {
                        val finColor = when {
                            gatherEnhanced -> enhancedStanceColor
                            snapshot.finisherIsLethal -> StealthDetected
                            else -> BrassPrimary
                        }
                        TapActionButton(
                            icon = StealthIcons.Finisher,
                            label = stringResource(if (snapshot.finisherIsLethal) R.string.action_finish else R.string.action_ko),
                            size = kickBtnSize,
                            active = true,
                            activeColor = finColor,
                            emphasized = true,
                            onClick = { engine.triggerFinisher() },
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(end = primaryBtnSize + kickBtnSize + 24.dp, bottom = 10.dp)
                                .testTag("finisher_button")
                        )
                    } else {
                        val sweepReady = snapshot.canHellSweep
                        val sweepActive = sweepReady || snapshot.isHellSweeping
                        TapActionButton(
                            icon = StealthIcons.HellSweep,
                            label = stringResource(R.string.action_sweep),
                            size = kickBtnSize,
                            active = sweepActive,
                            activeColor = if (gatherEnhanced && sweepReady) enhancedStanceColor else StealthDetected,
                            emphasized = sweepReady,
                            enabled = sweepReady,
                            onClick = { engine.triggerHellSweep() },
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(end = primaryBtnSize + kickBtnSize + 24.dp, bottom = 10.dp)
                                .testTag("hell_sweep_button")
                        )
                    }

                    val kickReady = snapshot.canSpinKick
                    var lastBlinkedDodge by remember { mutableIntStateOf(snapshot.perfectDodgeCount) }
                    val kickBlinkPulse = remember { Animatable(0f) }
                    LaunchedEffect(snapshot.perfectDodgeCount) {
                        if (snapshot.perfectDodgeCount > lastBlinkedDodge) {
                            lastBlinkedDodge = snapshot.perfectDodgeCount
                            kickBlinkPulse.snapTo(0f)
                            kickBlinkPulse.animateTo(1f, animationSpec = tween(durationMillis = 150))
                            kickBlinkPulse.animateTo(0f, animationSpec = tween(durationMillis = 280))
                        } else if (snapshot.perfectDodgeCount < lastBlinkedDodge) {
                            lastBlinkedDodge = snapshot.perfectDodgeCount
                            kickBlinkPulse.snapTo(0f)
                        }
                    }
                    val blinkVal = kickBlinkPulse.value
                    val isBlinking = blinkVal > 0.04f
                    val kickActive = snapshot.isSpinKicking || isBlinking
                    TapActionButton(
                        icon = StealthIcons.SpinKick,
                        label = stringResource(R.string.action_kick),
                        size = kickBtnSize,
                        active = kickActive,
                        activeColor = if (isBlinking) enhancedStanceColor.copy(alpha = (0.55f + 0.45f * blinkVal).coerceIn(0f, 1f)) else BrassPrimary,
                        emphasized = isBlinking,
                        enabled = kickReady,
                        onClick = { engine.triggerSpinKick() },
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(end = primaryBtnSize + 12.dp, bottom = 6.dp)
                            .testTag("kick_attack_button")
                    )
                }

                if (!isAimingBomb) {
                    val dodgingNow = snapshot.actionState == PlayerActionState.BACK_JUMP ||
                        snapshot.actionState == PlayerActionState.SIDE_DODGE ||
                        snapshot.actionState == PlayerActionState.GATHER_DUST
                    HoldActionButton(
                        icon = StealthIcons.DirectionsRun,
                        label = stringResource(R.string.action_sprint),
                        size = primaryBtnSize,
                        active = snapshot.isSprinting || isClimbContext || dodgingNow,
                        activeColor = when {
                            snapshot.isPerfectDodgeActive || snapshot.actionState == PlayerActionState.GATHER_DUST -> enhancedStanceColor
                            isClimbContext -> ClimbCyan
                            else -> BrassPrimary
                        },
                        emphasized = isClimbContext || snapshot.isSprinting || dodgingNow,
                        onHoldChange = { held -> engine.setSprintHeld(held) },
                        onTap = { engine.triggerBackJump() },
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .alpha(if (snapshot.canDodge || snapshot.isSprinting || isClimbContext || dodgingNow) 1f else 0.74f)
                            .testTag("sprint_run_button")
                    )
                }
            }

            // ===== PRISON BLOCK 4: LEVEL COMPLETE OVERLAY =====
            if (snapshot.levelComplete) {
                val mins = (snapshot.levelElapsedSec / 60f).toInt()
                val secs = (snapshot.levelElapsedSec % 60f).toInt()
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.56f))
                ) {
                    Surface(
                        color = CharcoalSurfaceSolid.copy(alpha = 0.94f),
                        shape = RoundedCornerShape(18.dp),
                        border = androidx.compose.foundation.BorderStroke(1.5.dp, Color(0xFF47D196))
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.padding(horizontal = 32.dp, vertical = 22.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.hud_level_complete_title),
                                style = MaterialTheme.typography.headlineSmall,
                                color = Color(0xFF66E2AD)
                            )
                            Text(
                                text = stringResource(R.string.hud_level_complete_subtitle),
                                style = MaterialTheme.typography.bodyMedium,
                                color = ParchmentText
                            )
                            Text(
                                text = "%02d:%02d".format(mins, secs),
                                style = MaterialTheme.typography.titleMedium,
                                color = BrassPrimary
                            )
                            Surface(
                                color = Color(0xFF285F49),
                                shape = RoundedCornerShape(12.dp),
                                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF66E2AD)),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clickable { engine.resetPlayer() }
                                    .testTag("play_again_button")
                            ) {
                                Text(
                                    text = stringResource(R.string.hud_play_again),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Color(0xFFF3FBF7),
                                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}


@Composable
private fun StealthIndicatorPill(
    stealthLevel: StealthLevel,
    detectionProgress: Float,
    isLowCeiling: Boolean,
    modifier: Modifier = Modifier
) {
    val targetColor = when (stealthLevel) {
        StealthLevel.HIDDEN -> StealthHidden
        StealthLevel.LOW_PROFILE -> StealthShadow
        StealthLevel.EXPOSED -> ParchmentText
        StealthLevel.CAUTION -> StealthCaution
        StealthLevel.DETECTED -> StealthDetected
    }
    val accent by animateColorAsState(targetColor, label = "stealth_color")
    val barHighlight = when (stealthLevel) {
        StealthLevel.DETECTED -> Color(0xFFFF6E75)
        StealthLevel.CAUTION -> Color(0xFFF6D273)
        StealthLevel.HIDDEN -> Color(0xFF66E2AD)
        StealthLevel.LOW_PROFILE -> Color(0xFF9AC8EA)
        StealthLevel.EXPOSED -> Color(0xFFF7EFE2)
    }
    val openness by animateFloatAsState(
        targetValue = when (stealthLevel) {
            StealthLevel.HIDDEN -> 0.14f
            StealthLevel.LOW_PROFILE -> 0.44f
            StealthLevel.EXPOSED -> 0.78f
            StealthLevel.CAUTION -> 0.90f
            StealthLevel.DETECTED -> 1.0f
        },
        animationSpec = spring(),
        label = "eye_openness"
    )
    val stateDesc = when {
        isLowCeiling && stealthLevel != StealthLevel.DETECTED -> stringResource(R.string.hud_crouch_locked)
        stealthLevel == StealthLevel.HIDDEN -> stringResource(R.string.hud_stealth_hidden)
        stealthLevel == StealthLevel.LOW_PROFILE -> stringResource(R.string.hud_stealth_shadow)
        stealthLevel == StealthLevel.EXPOSED -> stringResource(R.string.hud_stealth_exposed)
        stealthLevel == StealthLevel.CAUTION -> stringResource(R.string.hud_stealth_caution)
        else -> stringResource(R.string.hud_stealth_detected)
    }
    val alertFrac = detectionProgress.coerceIn(0f, 1f)
    val eyeAlpha = when (stealthLevel) {
        StealthLevel.HIDDEN -> 0.68f
        StealthLevel.LOW_PROFILE -> 0.76f
        StealthLevel.CAUTION -> 0.90f
        StealthLevel.DETECTED -> 0.96f
        StealthLevel.EXPOSED -> 0.65f
    }
    val eyePath = remember { Path() }
    val markPath = remember { Path() }
    val barPath = remember { Path() }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
        modifier = modifier
            .semantics { contentDescription = stateDesc }
            .padding(top = 2.dp)
            .drawBehind {
                // Soft feathered glow wash so the emblem melts directly into the top screen vignette
                val glowRadius = maxOf(size.width, size.height) * 1.15f
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0x4D07090D),
                            accent.copy(alpha = if (stealthLevel == StealthLevel.DETECTED) 0.16f else 0.06f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.5f, size.height * 0.48f),
                        radius = glowRadius
                    ),
                    radius = glowRadius,
                    center = Offset(size.width * 0.5f, size.height * 0.48f)
                )
            }
            .padding(horizontal = 12.dp, vertical = 4.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            // Subtle flanking wing hairlines blending outward into the dusk gradient
            Canvas(modifier = Modifier.size(width = 16.dp, height = 2.dp)) {
                drawLine(
                    brush = Brush.horizontalGradient(
                        listOf(Color.Transparent, accent.copy(alpha = eyeAlpha * 0.55f))
                    ),
                    start = Offset(0f, size.height * 0.5f),
                    end = Offset(size.width, size.height * 0.5f),
                    strokeWidth = 1.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }

            // Minimalist diamond-framed stealth eye (symbol only, no box/text)
            Canvas(modifier = Modifier.size(width = 22.dp, height = 13.dp)) {
                val w = size.width
                val h = size.height
                val cx = w * 0.5f
                val cy = h * 0.5f
                val halfOpen = (h * 0.44f) * openness
                eyePath.reset()
                eyePath.moveTo(1.dp.toPx(), cy)
                eyePath.quadraticTo(cx, cy - halfOpen * 2f, w - 1.dp.toPx(), cy)
                eyePath.quadraticTo(cx, cy + halfOpen * 2f, 1.dp.toPx(), cy)
                eyePath.close()
                drawPath(
                    path = eyePath,
                    color = accent.copy(alpha = eyeAlpha * 0.14f)
                )
                drawPath(
                    path = eyePath,
                    color = accent.copy(alpha = eyeAlpha),
                    style = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Round)
                )
                if (openness > 0.25f) {
                    val irisR = (1.5f + openness * 1.1f).dp.toPx()
                    drawCircle(
                        color = accent.copy(alpha = eyeAlpha),
                        radius = irisR,
                        center = Offset(cx, cy)
                    )
                    if (stealthLevel == StealthLevel.DETECTED) {
                        // Sharp inner diamond pupil for detected state
                        markPath.reset()
                        markPath.moveTo(cx, cy - irisR * 0.65f)
                        markPath.lineTo(cx + irisR * 0.45f, cy)
                        markPath.lineTo(cx, cy + irisR * 0.65f)
                        markPath.lineTo(cx - irisR * 0.45f, cy)
                        markPath.close()
                        drawPath(markPath, color = Color(0xFF1A090B))
                    }
                }
            }

            // State glyph (? for caution, ! for detected) or balanced right hairline (fixed 16.dp keeps eye dead-center)
            Box(
                contentAlignment = Alignment.CenterStart,
                modifier = Modifier.size(width = 16.dp, height = 13.dp)
            ) {
                if (stealthLevel == StealthLevel.CAUTION || stealthLevel == StealthLevel.DETECTED) {
                    Canvas(modifier = Modifier.size(width = 10.dp, height = 13.dp)) {
                        val cx = size.width * 0.45f
                        val col = accent.copy(alpha = eyeAlpha)
                        val sw = 1.6.dp.toPx()
                        if (stealthLevel == StealthLevel.DETECTED) {
                            drawLine(
                                color = col,
                                start = Offset(cx, 1.5.dp.toPx()),
                                end = Offset(cx, 8.dp.toPx()),
                                strokeWidth = sw,
                                cap = StrokeCap.Round
                            )
                            drawCircle(
                                color = col,
                                radius = 1.1.dp.toPx(),
                                center = Offset(cx, 11.2.dp.toPx())
                            )
                        } else {
                            markPath.reset()
                            markPath.moveTo(cx - 2.6.dp.toPx(), 4.2.dp.toPx())
                            markPath.cubicTo(
                                cx - 2.4.dp.toPx(), 1.2.dp.toPx(),
                                cx + 2.8.dp.toPx(), 1.2.dp.toPx(),
                                cx + 2.6.dp.toPx(), 4.4.dp.toPx()
                            )
                            markPath.quadraticTo(
                                cx + 2.4.dp.toPx(), 6.3.dp.toPx(),
                                cx, 7.6.dp.toPx()
                            )
                            markPath.lineTo(cx, 8.4.dp.toPx())
                            drawPath(
                                path = markPath,
                                color = col,
                                style = Stroke(width = sw, cap = StrokeCap.Round)
                            )
                            drawCircle(
                                color = col,
                                radius = 1.05.dp.toPx(),
                                center = Offset(cx, 11.2.dp.toPx())
                            )
                        }
                    }
                } else {
                    Canvas(modifier = Modifier.size(width = 16.dp, height = 2.dp)) {
                        drawLine(
                            brush = Brush.horizontalGradient(
                                listOf(accent.copy(alpha = eyeAlpha * 0.55f), Color.Transparent)
                            ),
                            start = Offset(0f, size.height * 0.5f),
                            end = Offset(size.width, size.height * 0.5f),
                            strokeWidth = 1.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    }
                }
            }
        }

        // Low-ceiling lock symbol (tiny ceiling bar + down chevron)
        if (isLowCeiling && stealthLevel != StealthLevel.DETECTED) {
            Canvas(modifier = Modifier.size(width = 14.dp, height = 6.dp)) {
                val col = accent.copy(alpha = 0.72f)
                val sw = 1.2.dp.toPx()
                drawLine(
                    color = col,
                    start = Offset(1.dp.toPx(), 1.dp.toPx()),
                    end = Offset(size.width - 1.dp.toPx(), 1.dp.toPx()),
                    strokeWidth = sw,
                    cap = StrokeCap.Round
                )
                markPath.reset()
                markPath.moveTo(size.width * 0.5f - 3.dp.toPx(), 3.dp.toPx())
                markPath.lineTo(size.width * 0.5f, 5.2.dp.toPx())
                markPath.lineTo(size.width * 0.5f + 3.dp.toPx(), 3.dp.toPx())
                drawPath(markPath, color = col, style = Stroke(width = sw, cap = StrokeCap.Round))
            }
        }

        // Slim hairline detection meter only while alertness is building
        if (alertFrac > 0.03f) {
            Canvas(
                modifier = Modifier
                    .width(54.dp)
                    .height(2.5.dp)
            ) {
                val bw = size.width
                val bh = size.height
                val skew = 2.dp.toPx()
                barPath.reset()
                barPath.moveTo(skew, 0f)
                barPath.lineTo(bw, 0f)
                barPath.lineTo(bw - skew, bh)
                barPath.lineTo(0f, bh)
                barPath.close()
                drawPath(barPath, color = Color(0x660B0D12))
                val fillW = (bw - skew) * alertFrac
                barPath.reset()
                barPath.moveTo(skew, 0f)
                barPath.lineTo(skew + fillW, 0f)
                barPath.lineTo(fillW, bh)
                barPath.lineTo(0f, bh)
                barPath.close()
                drawPath(
                    path = barPath,
                    brush = Brush.verticalGradient(listOf(barHighlight, accent.copy(alpha = 0.90f)))
                )
            }
        }
    }
}

@Composable
private fun TopIconControl(
    icon: ImageVector,
    contentDescription: String,
    badgeText: String? = null,
    active: Boolean = false,
    isCornerCrest: Boolean = false,
    onClick: () -> Unit,
    testTag: String
) {
    val activeAccent = if (active) StealthDetected else BrassPrimary
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(48.dp)
            .drawBehind {
                if (isCornerCrest) {
                    drawCornerCrestBacking(center = Offset(size.width * 0.5f, size.height * 0.5f), radius = size.minDimension * 0.56f)
                }
                drawIronMedallion(
                    center = Offset(size.width * 0.5f, size.height * 0.5f),
                    radius = size.minDimension * 0.43f,
                    active = active,
                    emphasized = false,
                    activeColor = activeAccent,
                    withRivets = false
                )
            }
    ) {
        IconButton(
            onClick = onClick,
            modifier = Modifier.testTag(testTag)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = if (active) activeAccent else Color(0xFFF2EEE6),
                modifier = Modifier.size(20.dp)
            )
        }
        if (badgeText != null) {
            Text(
                text = badgeText,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                color = BrassPrimary,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 6.dp, bottom = 5.dp)
            )
        }
    }
}

@Composable
private fun VirtualJoystick(
    size: Dp,
    isCrouching: Boolean,
    isSprinting: Boolean,
    onMove: (Float, Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val maxRadiusPx = with(density) { (size * 0.33f).toPx() }
    var knobOffset by remember { mutableStateOf(Offset.Zero) }
    val ringAccent by animateColorAsState(
        when {
            isSprinting -> BrassPrimary
            isCrouching -> StealthHidden
            else -> Color(0xFFD5D9E0)
        },
        label = "joy_accent"
    )
    val cdText = stringResource(R.string.cd_joystick)

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .semantics { contentDescription = cdText }
            .pointerInput(maxRadiusPx) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = true)
                    val center = Offset(this.size.width * 0.5f, this.size.height * 0.5f)
                    fun emit(pos: Offset) {
                        val delta = pos - center
                        val dist = hypot(delta.x, delta.y)
                        val clamped = if (dist > maxRadiusPx && dist > 0f) {
                            delta * (maxRadiusPx / dist)
                        } else delta
                        knobOffset = clamped
                        onMove(clamped.x / maxRadiusPx, -clamped.y / maxRadiusPx)
                    }
                    emit(down.position)
                    down.consume()
                    drag(down.id) { change ->
                        emit(change.position)
                        change.consume()
                    }
                    knobOffset = Offset.Zero
                    onMove(0f, 0f)
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val c = Offset(this.size.width * 0.5f, this.size.height * 0.5f)
            val ringR = this.size.minDimension * 0.39f
            val spikePath = Path()

            // 8 forged medieval compass-rose points projecting from the iron wheel
            for (i in 0 until 8) {
                val angleRad = Math.toRadians(i * 45.0 - 90.0)
                val isMajor = i % 2 == 0
                val baseR = ringR * 0.96f
                val tipR = ringR * (if (isMajor) 1.24f else 1.13f)
                val halfSpreadRad = Math.toRadians(if (isMajor) 9.5 else 6.8)
                val tip = Offset(
                    c.x + (cos(angleRad) * tipR).toFloat(),
                    c.y + (sin(angleRad) * tipR).toFloat()
                )
                val leftBase = Offset(
                    c.x + (cos(angleRad - halfSpreadRad) * baseR).toFloat(),
                    c.y + (sin(angleRad - halfSpreadRad) * baseR).toFloat()
                )
                val rightBase = Offset(
                    c.x + (cos(angleRad + halfSpreadRad) * baseR).toFloat(),
                    c.y + (sin(angleRad + halfSpreadRad) * baseR).toFloat()
                )
                val midBase = Offset(
                    c.x + (cos(angleRad) * baseR).toFloat(),
                    c.y + (sin(angleRad) * baseR).toFloat()
                )

                // Dark bevel shadow facet
                spikePath.reset()
                spikePath.moveTo(tip.x, tip.y)
                spikePath.lineTo(rightBase.x, rightBase.y)
                spikePath.lineTo(midBase.x, midBase.y)
                spikePath.close()
                drawPath(spikePath, color = Color(0xFF2B2F37))

                // Bright pewter highlight facet
                spikePath.reset()
                spikePath.moveTo(tip.x, tip.y)
                spikePath.lineTo(leftBase.x, leftBase.y)
                spikePath.lineTo(midBase.x, midBase.y)
                spikePath.close()
                drawPath(spikePath, color = Color(0xFF888F9C))

                // Crisp dark iron outline around each compass spike
                spikePath.reset()
                spikePath.moveTo(tip.x, tip.y)
                spikePath.lineTo(leftBase.x, leftBase.y)
                spikePath.lineTo(rightBase.x, rightBase.y)
                spikePath.close()
                drawPath(spikePath, color = Color(0xFF101216), style = Stroke(width = 1.2.dp.toPx()))
            }

            // Translucent dark interior dish
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0x66121419), Color(0xAA191C22)),
                    center = c,
                    radius = ringR
                ),
                radius = ringR,
                center = c
            )

            // Brushed metallic outer wheel rim with recessed dark inner groove
            drawCircle(
                color = Color(0xFF101216),
                radius = ringR,
                center = c,
                style = Stroke(width = 9.dp.toPx())
            )
            drawCircle(
                brush = Brush.linearGradient(
                    colors = listOf(Color(0xFF8C929F), Color(0xFF474C56), Color(0xFF22252C)),
                    start = Offset(c.x - ringR, c.y - ringR),
                    end = Offset(c.x + ringR, c.y + ringR)
                ),
                radius = ringR,
                center = c,
                style = Stroke(width = 6.5.dp.toPx())
            )
            drawCircle(
                color = ringAccent.copy(alpha = if (isSprinting || isCrouching) 0.70f else 0.25f),
                radius = ringR * 0.87f,
                center = c,
                style = Stroke(width = 1.4.dp.toPx())
            )

            // Subtle cardinal tick marks inside the ring
            for (i in JOYSTICK_TICK_DIRS.indices) {
                val dir = JOYSTICK_TICK_DIRS[i]
                drawLine(
                    color = ringAccent.copy(alpha = 0.55f),
                    start = c + dir * (ringR * 0.56f),
                    end = c + dir * (ringR * 0.80f),
                    strokeWidth = 1.8.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }

            // Domed 3D iron shield-boss thumb knob with 4 collar rivets
            val knobCenter = c + knobOffset
            val knobR = ringR * 0.42f
            drawCircle(
                color = Color(0x88000000),
                radius = knobR + 2.dp.toPx(),
                center = knobCenter + Offset(0f, 2.dp.toPx())
            )
            drawCircle(
                brush = Brush.linearGradient(
                    colors = listOf(Color(0xFF7B818E), Color(0xFF2E323A)),
                    start = knobCenter - Offset(knobR, knobR),
                    end = knobCenter + Offset(knobR, knobR)
                ),
                radius = knobR,
                center = knobCenter
            )
            drawCircle(
                color = Color(0xFF101216),
                radius = knobR,
                center = knobCenter,
                style = Stroke(width = 1.6.dp.toPx())
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF9EA5B2), Color(0xFF474C55), Color(0xFF191C22)),
                    center = knobCenter - Offset(knobR * 0.28f, knobR * 0.28f),
                    radius = knobR * 1.1f
                ),
                radius = knobR * 0.72f,
                center = knobCenter
            )
            drawCircle(
                color = ringAccent.copy(alpha = 0.55f),
                radius = knobR * 0.72f,
                center = knobCenter,
                style = Stroke(width = 1.2.dp.toPx())
            )
            val rivetR = knobR * 0.86f
            for (d in JOYSTICK_TICK_DIRS) {
                drawCircle(
                    color = Color(0xFFD6DCE6),
                    radius = 1.3.dp.toPx(),
                    center = knobCenter + d * rivetR
                )
            }
        }
    }
}

@Composable
private fun TapActionButton(
    icon: ImageVector,
    label: String,
    size: Dp,
    active: Boolean,
    activeColor: Color,
    emphasized: Boolean = false,
    enabled: Boolean = true,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tint by animateColorAsState(
        when {
            !enabled -> Color(0xAA9DA3AE)
            active -> activeColor
            else -> Color(0xFFF3F1EC)
        },
        label = "btn_tint"
    )
    val iconSize = (size * 0.52f).coerceIn(22.dp, 38.dp)

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .alpha(if (enabled) 1f else 0.44f)
            .drawBehind {
                drawIronMedallion(
                    center = Offset(this.size.width * 0.5f, this.size.height * 0.5f),
                    radius = this.size.minDimension * 0.49f,
                    active = active && enabled,
                    emphasized = emphasized && enabled,
                    activeColor = activeColor,
                    withRivets = size >= 56.dp
                )
            }
            .clip(CircleShape)
            .clickable(
                enabled = enabled,
                interactionSource = remember { MutableInteractionSource() },
                indication = androidx.compose.material3.ripple(bounded = true, color = activeColor),
                onClick = onClick
            )
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = tint,
            modifier = Modifier.size(iconSize)
        )
    }
}

@Composable
private fun QuickItemButton(
    selectedItem: QuickItemType,
    isAimingDustBag: Boolean,
    isThrowingDust: Boolean,
    itemsLockedByStance: Boolean,
    enhancedDustWindowFrac: Float,
    size: Dp,
    onUseItem: () -> Unit,
    onSelectItem: (QuickItemType) -> Unit,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    var isSelecting by remember { mutableStateOf(false) }
    var previewItem by remember { mutableStateOf(selectedItem) }
    val currentSelected by rememberUpdatedState(selectedItem)
    val currentEnhanced by rememberUpdatedState(enhancedDustWindowFrac)
    val currentOnUse by rememberUpdatedState(onUseItem)
    val currentOnSelect by rememberUpdatedState(onSelectItem)

    val enhancedActive = enhancedDustWindowFrac > 0f
    val displayItem = when {
        isSelecting -> previewItem
        enhancedActive -> QuickItemType.DUST_THROW
        else -> selectedItem
    }
    val icon = when {
        isAimingDustBag -> Icons.Rounded.Close
        displayItem == QuickItemType.DUST_THROW -> StealthIcons.DustThrow
        else -> StealthIcons.DustPouch
    }
    val label = when {
        isAimingDustBag -> stringResource(R.string.hud_dust_cancel)
        enhancedActive -> stringResource(R.string.action_counter_dust)
        itemsLockedByStance -> stringResource(R.string.action_items_locked)
        displayItem == QuickItemType.DUST_THROW -> stringResource(R.string.item_dust_throw)
        else -> stringResource(R.string.item_dust_bomb)
    }
    val activeColor = when {
        isAimingDustBag -> MistText
        enhancedActive -> Color(0xFFFF8C2B)
        isThrowingDust || isSelecting -> DustSand
        itemsLockedByStance -> Color(0xFF9EA5B2)
        else -> DustSand
    }
    val iconTint by animateColorAsState(
        targetValue = when {
            itemsLockedByStance && !enhancedActive && !isSelecting -> Color(0x99A6ACB8)
            enhancedActive || isThrowingDust || isSelecting -> activeColor
            isAimingDustBag -> MistText
            else -> Color(0xFFF3F1EC)
        },
        label = "quick_item_tint"
    )
    val iconSize = (size * 0.52f).coerceIn(22.dp, 38.dp)

    Box(
        contentAlignment = Alignment.BottomCenter,
        modifier = modifier
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .size(size)
                .semantics { contentDescription = label }
                .alpha(if (itemsLockedByStance && !enhancedActive && !isSelecting) 0.58f else 1f)
                .drawBehind {
                    val c = Offset(this.size.width * 0.5f, this.size.height * 0.5f)
                    val r = this.size.minDimension * 0.49f
                    drawIronMedallion(
                        center = c,
                        radius = r,
                        active = isAimingDustBag || enhancedActive || isThrowingDust || isSelecting,
                        emphasized = enhancedActive || isSelecting,
                        activeColor = activeColor,
                        withRivets = size >= 56.dp
                    )
                    if (enhancedActive) {
                        val arcR = r * 0.90f
                        drawArc(
                            color = Color(0xFFFF9B3A),
                            startAngle = -90f,
                            sweepAngle = 360f * enhancedDustWindowFrac.coerceIn(0f, 1f),
                            useCenter = false,
                            topLeft = Offset(c.x - arcR, c.y - arcR),
                            size = Size(arcR * 2f, arcR * 2f),
                            style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }
                }
                .clip(CircleShape)
                .pointerInput(Unit) {
                    val dragThresholdPx = 14.dp.toPx()
                    val selectDeadzonePx = 8.dp.toPx()
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = true)
                        down.consume()
                        var totalDragX = 0f
                        var selecting = false
                        var releasedCleanly = false
                        previewItem = if (currentEnhanced > 0f) QuickItemType.DUST_THROW else currentSelected

                        val holdJob: Job = scope.launch {
                            delay(175L)
                            selecting = true
                            isSelecting = true
                        }
                        try {
                            do {
                                val event = awaitPointerEvent()
                                val tracked = event.changes.firstOrNull { it.id == down.id }
                                if (tracked == null || !tracked.pressed) {
                                    tracked?.consume()
                                    releasedCleanly = true
                                    break
                                }
                                val dx = tracked.positionChange().x
                                totalDragX += dx
                                tracked.consume()

                                if (!selecting && abs(totalDragX) >= dragThresholdPx) {
                                    holdJob.cancel()
                                    selecting = true
                                    isSelecting = true
                                }
                                if (selecting) {
                                    if (totalDragX < -selectDeadzonePx) {
                                        previewItem = QuickItemType.DUST_BOMB
                                    } else if (totalDragX > selectDeadzonePx) {
                                        previewItem = QuickItemType.DUST_THROW
                                    }
                                }
                            } while (true)
                        } finally {
                            holdJob.cancel()
                            if (selecting) {
                                currentOnSelect(previewItem)
                            } else if (releasedCleanly) {
                                currentOnUse()
                            }
                            isSelecting = false
                        }
                    }
                }
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = iconTint,
                modifier = Modifier.size(iconSize)
            )
            if (itemsLockedByStance && !enhancedActive) {
                Icon(
                    imageVector = StealthIcons.Lock,
                    contentDescription = null,
                    tint = Color(0xFFE0B462),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 5.dp, bottom = 5.dp)
                        .size(13.dp)
                )
            }
        }

        // Inline horizontal item selector pill shown directly above the mid-bottom medallion while dragging left/right
        AnimatedVisibility(
            visible = isSelecting,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = size + 10.dp)
        ) {
            Surface(
                color = CharcoalSurface.copy(alpha = 0.94f),
                shape = RoundedCornerShape(16.dp),
                border = androidx.compose.foundation.BorderStroke(1.2.dp, DustSand.copy(alpha = 0.85f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val bombSelected = previewItem == QuickItemType.DUST_BOMB
                    val throwSelected = previewItem == QuickItemType.DUST_THROW
                    QuickItemChip(
                        icon = StealthIcons.DustPouch,
                        text = stringResource(R.string.item_dust_bomb),
                        selected = bombSelected
                    )
                    QuickItemChip(
                        icon = StealthIcons.DustThrow,
                        text = stringResource(R.string.item_dust_throw),
                        selected = throwSelected
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickItemChip(
    icon: ImageVector,
    text: String,
    selected: Boolean
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) DustSand.copy(alpha = 0.24f) else Color.Transparent)
            .border(
                width = if (selected) 1.dp else 0.dp,
                color = if (selected) DustSand else Color.Transparent,
                shape = RoundedCornerShape(12.dp)
            )
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (selected) DustSand else MistText.copy(alpha = 0.72f),
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) ParchmentText else MistText.copy(alpha = 0.72f),
            maxLines = 1
        )
    }
}

@Composable
private fun HoldActionButton(
    icon: ImageVector,
    label: String,
    size: Dp,
    active: Boolean,
    activeColor: Color,
    emphasized: Boolean = false,
    onHoldChange: (Boolean) -> Unit,
    onTap: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    var held by remember { mutableStateOf(false) }
    val currentOnHold by rememberUpdatedState(onHoldChange)
    val currentOnTap by rememberUpdatedState(onTap)
    DisposableEffect(Unit) {
        onDispose {
            if (held) {
                held = false
                currentOnHold(false)
            }
        }
    }
    val visualActive = held || active
    val tint by animateColorAsState(
        when {
            held || active -> activeColor
            else -> Color(0xFFF3F1EC)
        },
        label = "hold_btn_tint"
    )
    val iconSize = (size * 0.52f).coerceIn(22.dp, 38.dp)

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .semantics { contentDescription = label }
            .drawBehind {
                drawIronMedallion(
                    center = Offset(this.size.width * 0.5f, this.size.height * 0.5f),
                    radius = this.size.minDimension * 0.49f,
                    active = visualActive,
                    emphasized = held || emphasized,
                    activeColor = activeColor,
                    withRivets = size >= 56.dp
                )
            }
            .clip(CircleShape)
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = true)
                    down.consume()
                    val pressStartMs = SystemClock.uptimeMillis()
                    var releasedCleanly = false
                    held = true
                    currentOnHold(true)
                    try {
                        do {
                            val event = awaitPointerEvent()
                            val stillPressed = event.changes.any { it.id == down.id && it.pressed }
                            event.changes.forEach {
                                if (it.id == down.id) it.consume()
                            }
                            if (!stillPressed) {
                                releasedCleanly = true
                            }
                        } while (stillPressed)
                    } finally {
                        held = false
                        currentOnHold(false)
                        if (releasedCleanly && (SystemClock.uptimeMillis() - pressStartMs) < 220L) {
                            currentOnTap?.invoke()
                        }
                    }
                }
            }
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = tint,
            modifier = Modifier.size(iconSize)
        )
    }
}

private fun DrawScope.drawIronMedallion(
    center: Offset,
    radius: Float,
    active: Boolean,
    emphasized: Boolean,
    activeColor: Color,
    withRivets: Boolean
) {
    // Soft shadow behind forged medallion
    drawCircle(
        color = Color(0x8807080B),
        radius = radius * 1.03f,
        center = center + Offset(0f, 2.dp.toPx())
    )
    // Outer dark iron bevel base
    drawCircle(
        brush = Brush.linearGradient(
            colors = listOf(Color(0xFF7B818E), Color(0xFF3E424B), Color(0xFF1A1C21)),
            start = center - Offset(radius, radius),
            end = center + Offset(radius, radius)
        ),
        radius = radius,
        center = center
    )
    drawCircle(
        color = Color(0xFF0E1014),
        radius = radius,
        center = center,
        style = Stroke(width = 1.6.dp.toPx())
    )
    // Recessed dark groove between outer bezel & inner ring
    drawCircle(
        color = Color(0xFF111318),
        radius = radius * 0.87f,
        center = center,
        style = Stroke(width = 2.4.dp.toPx())
    )
    // Concave brushed gunmetal interior disk
    val diskCenterCol = if (active) {
        Color(0xFF282B33).copy(alpha = 0.96f)
    } else {
        Color(0xFF343841)
    }
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                if (active) activeColor.copy(alpha = 0.30f) else diskCenterCol,
                Color(0xFF1B1D23)
            ),
            center = center - Offset(radius * 0.18f, radius * 0.18f),
            radius = radius * 0.95f
        ),
        radius = radius * 0.82f,
        center = center
    )
    // Thin bright inner pewter specular bevel (tinted by activeColor when highlighted)
    drawCircle(
        color = when {
            active -> activeColor.copy(alpha = 0.92f)
            emphasized -> BrassPrimary.copy(alpha = 0.72f)
            else -> Color(0xAA8D94A2)
        },
        radius = radius * 0.81f,
        center = center,
        style = Stroke(width = if (active || emphasized) 2.0.dp.toPx() else 1.2.dp.toPx())
    )
    if (withRivets) {
        val rivetR = radius * 0.93f
        for (dir in JOYSTICK_TICK_DIRS) {
            drawCircle(
                color = Color(0xFFBCC3CF),
                radius = 1.2.dp.toPx(),
                center = center + dir * rivetR
            )
        }
    }
}

private fun DrawScope.drawCornerCrestBacking(center: Offset, radius: Float) {
    // Ornate forged diamond/filigree corner crest matching top-right Pause/Settings plaque
    val crest = Path().apply {
        moveTo(center.x, center.y - radius * 1.10f)
        lineTo(center.x + radius * 1.10f, center.y)
        lineTo(center.x, center.y + radius * 1.15f)
        lineTo(center.x - radius * 1.10f, center.y)
        close()
    }
    drawPath(
        path = crest,
        brush = Brush.linearGradient(
            colors = listOf(Color(0xFF727884), Color(0xFF343841), Color(0xFF17191E)),
            start = center - Offset(radius, radius),
            end = center + Offset(radius, radius)
        )
    )
    drawPath(
        path = crest,
        color = Color(0xFF0E1014),
        style = Stroke(width = 1.5.dp.toPx())
    )
}

@Composable
private fun PlayerVitalBars(
    hp: Float,
    maxHp: Float,
    balance: Float,
    maxBalance: Float,
    staggered: Boolean,
    weaponsDrawn: Boolean,
    compact: Boolean,
    onToggleWeapons: () -> Unit,
    modifier: Modifier = Modifier
) {
    val hpFrac by animateFloatAsState(
        targetValue = (hp / maxHp.coerceAtLeast(1f)).coerceIn(0f, 1f),
        animationSpec = spring(dampingRatio = 0.85f, stiffness = 420f),
        label = "player_hp_fill"
    )
    val balFrac by animateFloatAsState(
        targetValue = (balance / maxBalance.coerceAtLeast(1f)).coerceIn(0f, 1f),
        animationSpec = spring(dampingRatio = 0.85f, stiffness = 420f),
        label = "player_balance_fill"
    )
    val balAlpha by animateFloatAsState(
        targetValue = if (staggered) 0.62f else 1f,
        label = "player_balance_stagger_alpha"
    )
    val barWidth = if (compact) 216.dp else 276.dp
    val frameRes = if (weaponsDrawn) {
        R.drawable.hud_vital_unsheathed
    } else {
        R.drawable.hud_vital_sheathed
    }
    val vitalDesc = stringResource(
        if (weaponsDrawn) R.string.action_sheathe else R.string.action_draw
    )
    val hpClipPath = remember { Path() }
    val balClipPath = remember { Path() }

    Box(
        modifier = modifier
            .width(barWidth)
            .aspectRatio(899f / 155f)
    ) {
        // 1. Base ornate frame with empty recessed metallic troughs and unsheathed/sheathed crest
        Image(
            painter = painterResource(id = frameRes),
            contentDescription = vitalDesc,
            contentScale = ContentScale.FillBounds,
            modifier = Modifier.fillMaxSize()
        )

        // 2. Dynamic glossy crimson HP fill clipped to the exact slanted trapezoid (899x155 space)
        if (hpFrac > 0.002f) {
            Image(
                painter = painterResource(id = R.drawable.hud_vital_fill_hp),
                contentDescription = null,
                contentScale = ContentScale.FillBounds,
                modifier = Modifier
                    .fillMaxSize()
                    .drawWithContent {
                        val w = size.width
                        val h = size.height
                        val topY = 43f / 155f * h
                        val botY = 72f / 155f * h
                        val lTop = 135f / 899f * w
                        val lBot = 163f / 899f * w
                        val rTop = (135f + (880f - 135f) * hpFrac) / 899f * w
                        val rBot = (163f + (852f - 163f) * hpFrac) / 899f * w
                        hpClipPath.reset()
                        hpClipPath.moveTo(lTop, topY)
                        hpClipPath.lineTo(rTop, topY)
                        hpClipPath.lineTo(rBot, botY)
                        hpClipPath.lineTo(lBot, botY)
                        hpClipPath.close()
                        clipPath(hpClipPath) {
                            this@drawWithContent.drawContent()
                        }
                    }
            )
        }

        // 3. Dynamic glossy gold Balance fill clipped to the exact slanted parallelogram (899x155 space)
        if (balFrac > 0.002f) {
            Image(
                painter = painterResource(id = R.drawable.hud_vital_fill_bal),
                contentDescription = null,
                contentScale = ContentScale.FillBounds,
                modifier = Modifier
                    .fillMaxSize()
                    .alpha(balAlpha)
                    .drawWithContent {
                        val w = size.width
                        val h = size.height
                        val topY = 90f / 155f * h
                        val botY = 108f / 155f * h
                        val lTop = 152f / 899f * w
                        val lBot = 134f / 899f * w
                        val rTop = (152f + (699f - 152f) * balFrac) / 899f * w
                        val rBot = (134f + (681f - 134f) * balFrac) / 899f * w
                        balClipPath.reset()
                        balClipPath.moveTo(lTop, topY)
                        balClipPath.lineTo(rTop, topY)
                        balClipPath.lineTo(rBot, botY)
                        balClipPath.lineTo(lBot, botY)
                        balClipPath.close()
                        clipPath(balClipPath) {
                            this@drawWithContent.drawContent()
                        }
                    }
            )
        }

        // 4. Tappable diamond crest hitbox (48dp minimum touch target) to toggle sheathe / unsheathe
        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .minimumInteractiveComponentSize()
                .size(48.dp)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onToggleWeapons
                )
        )
    }
}
