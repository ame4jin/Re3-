package com.example.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.cos
import kotlin.math.sin
import com.example.R
import com.example.game.ContextPrompt
import com.example.game.GameEngine
import com.example.game.GameSettings
import com.example.game.HudSnapshot
import com.example.game.PlayerActionState
import com.example.game.StealthLevel
import com.example.ui.theme.BrassContainer
import com.example.ui.theme.BrassPrimary
import com.example.ui.theme.CharcoalSurface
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
                // Top-Left: Compact forged iron badge, optional telemetry, plus stacked Dust & Blades medallions (mockup layout!)
                val isAimingTopLeft = snapshot.isAimingDustBag
                val dustTopIcon = if (isAimingTopLeft) Icons.Rounded.Close else StealthIcons.DustPouch
                val dustTopLabel = if (isAimingTopLeft) {
                    stringResource(R.string.hud_dust_cancel)
                } else {
                    stringResource(R.string.action_dust)
                }
                val dustTopColor = if (isAimingTopLeft) MistText else DustSand
                val bladesOut = settings.weaponsDrawn
                val sheathColor = if (bladesOut) StealthDetected else BrassPrimary

                Column(verticalArrangement = Arrangement.spacedBy(if (compactWidth) 5.dp else 8.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            color = Color(0xCC1B1E24),
                            shape = RoundedCornerShape(10.dp),
                            border = androidx.compose.foundation.BorderStroke(1.2.dp, Color(0xFF686F7A))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(BrassPrimary)
                                )
                                Text(
                                    text = stringResource(R.string.app_name).uppercase(Locale.getDefault()),
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontFamily = com.example.ui.theme.CinzelFontFamily,
                                        letterSpacing = 1.4.sp
                                    ),
                                    color = ParchmentText
                                )
                            }
                        }

                        if (settings.showTelemetry) {
                            TelemetryChip(snapshot = snapshot)
                        }
                    }

                    // Stacked left-side forged iron medallions matching the mockup's Bag & Crossed Swords!
                    TapActionButton(
                        icon = dustTopIcon,
                        label = dustTopLabel,
                        size = leftMedallionSize,
                        active = isAimingTopLeft,
                        activeColor = dustTopColor,
                        onClick = { engine.toggleDustBagAimOrThrow() },
                        modifier = Modifier.testTag("dust_bag_button")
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

                // Top-Center: Stealth Visibility Eye Pill
                StealthIndicatorPill(
                    stealthLevel = snapshot.stealthLevel,
                    detectionProgress = snapshot.detectionProgress,
                    isLowCeiling = snapshot.isLowCeiling,
                    modifier = Modifier.testTag("stealth_indicator_pill")
                )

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

            // Subtle aiming banner floating cleanly at lower center while holding Dust Bomb
            if (snapshot.isAimingDustBag) {
                val aimAccent = if (snapshot.dustAimHitEnemy) StealthDetected else DustSand
                Surface(
                    color = CharcoalSurface,
                    shape = RoundedCornerShape(16.dp),
                    border = androidx.compose.foundation.BorderStroke(1.2.dp, aimAccent),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 72.dp)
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
            } else if (snapshot.contextPrompt != ContextPrompt.NONE) {
                // Context Climb/Vault/Cover/Dash/Turn/Sweep hint chip floating gently near lower center
                val promptAccent = when (snapshot.contextPrompt) {
                    ContextPrompt.COVER, ContextPrompt.CORNER_TURN -> BrassPrimary
                    ContextPrompt.COVER_DASH -> CoverDashYellow
                    ContextPrompt.HELL_SWEEP -> StealthDetected
                    ContextPrompt.FINISHER -> if (snapshot.finisherIsLethal) StealthDetected else BrassPrimary
                    else -> ClimbCyan
                }
                val promptIcon = when (snapshot.contextPrompt) {
                    ContextPrompt.COVER -> StealthIcons.Shield
                    ContextPrompt.CORNER_TURN -> if (snapshot.cornerTurnRight) StealthIcons.TurnRight else StealthIcons.TurnLeft
                    ContextPrompt.COVER_DASH -> Icons.AutoMirrored.Rounded.ArrowForward
                    ContextPrompt.HELL_SWEEP -> StealthIcons.HellSweep
                    ContextPrompt.FINISHER -> StealthIcons.Finisher
                    else -> StealthIcons.FilterHdr
                }
                val promptText = when (snapshot.contextPrompt) {
                    ContextPrompt.VAULT -> stringResource(R.string.hud_vault_prompt)
                    ContextPrompt.CLIMB -> stringResource(R.string.hud_climb_prompt)
                    ContextPrompt.COVER -> stringResource(R.string.hud_cover_prompt)
                    ContextPrompt.CORNER_TURN -> stringResource(R.string.hud_corner_turn_prompt)
                    ContextPrompt.COVER_DASH -> stringResource(R.string.hud_cover_dash_prompt, snapshot.coverDashDistMeters)
                    ContextPrompt.HELL_SWEEP -> stringResource(R.string.hud_hell_sweep_prompt, snapshot.hellSweepDistMeters)
                    ContextPrompt.FINISHER -> if (snapshot.finisherIsLethal) {
                        stringResource(R.string.hud_finisher_lethal_prompt, snapshot.finisherDistMeters)
                    } else {
                        stringResource(R.string.hud_finisher_ko_prompt, snapshot.finisherDistMeters)
                    }
                    ContextPrompt.NONE -> ""
                }
                val chipClickable = snapshot.contextPrompt == ContextPrompt.COVER_DASH ||
                    snapshot.contextPrompt == ContextPrompt.CORNER_TURN ||
                    snapshot.contextPrompt == ContextPrompt.HELL_SWEEP ||
                    snapshot.contextPrompt == ContextPrompt.FINISHER
                Surface(
                    color = CharcoalSurface,
                    shape = RoundedCornerShape(16.dp),
                    border = androidx.compose.foundation.BorderStroke(1.2.dp, promptAccent),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 72.dp)
                        .then(
                            if (chipClickable) {
                                Modifier
                                    .minimumInteractiveComponentSize()
                                    .clickable {
                                        when (snapshot.contextPrompt) {
                                            ContextPrompt.CORNER_TURN -> engine.triggerCornerTurn()
                                            ContextPrompt.HELL_SWEEP -> engine.triggerHellSweep()
                                            ContextPrompt.FINISHER -> engine.triggerFinisher()
                                            else -> engine.triggerCoverDash()
                                        }
                                    }
                            } else Modifier
                        )
                        .testTag("context_prompt_chip")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = promptIcon,
                            contentDescription = null,
                            tint = promptAccent,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = promptText,
                            style = MaterialTheme.typography.labelLarge,
                            color = promptAccent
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
                if (!isAimingBomb && snapshot.actionState != PlayerActionState.CLIMB && snapshot.actionState != PlayerActionState.MANTLE) {
                    if (snapshot.canFinisher) {
                        val finColor = if (snapshot.finisherIsLethal) StealthDetected else BrassPrimary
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
                            activeColor = StealthDetected,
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
                    val kickActive = kickReady || snapshot.isSpinKicking
                    TapActionButton(
                        icon = StealthIcons.SpinKick,
                        label = stringResource(R.string.action_kick),
                        size = kickBtnSize,
                        active = kickActive,
                        activeColor = BrassPrimary,
                        emphasized = kickReady,
                        enabled = kickReady,
                        onClick = { engine.triggerSpinKick() },
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(end = primaryBtnSize + 12.dp, bottom = 6.dp)
                            .testTag("kick_attack_button")
                    )
                }

                if (!isAimingBomb) {
                    HoldActionButton(
                        icon = StealthIcons.DirectionsRun,
                        label = stringResource(R.string.action_sprint),
                        size = primaryBtnSize,
                        active = snapshot.isSprinting || isClimbContext || snapshot.actionState == PlayerActionState.BACK_JUMP,
                        activeColor = if (isClimbContext) ClimbCyan else BrassPrimary,
                        emphasized = isClimbContext || snapshot.isSprinting || snapshot.actionState == PlayerActionState.BACK_JUMP,
                        onHoldChange = { held -> engine.setSprintHeld(held) },
                        onTap = { engine.triggerBackJump() },
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .testTag("sprint_run_button")
                    )
                }
            }
        }
    }
}

@Composable
private fun TelemetryChip(snapshot: HudSnapshot) {
    val stateLabel = when (snapshot.actionState) {
        PlayerActionState.IDLE -> stringResource(R.string.hud_state_idle)
        PlayerActionState.WALK -> stringResource(R.string.hud_state_walk)
        PlayerActionState.RUN -> stringResource(R.string.hud_state_run)
        PlayerActionState.CROUCH_IDLE -> stringResource(R.string.hud_state_crouch)
        PlayerActionState.CROUCH_WALK -> stringResource(R.string.hud_state_sneak)
        PlayerActionState.CLIMB -> stringResource(R.string.hud_state_climb)
        PlayerActionState.MANTLE -> stringResource(R.string.hud_state_mantle)
        PlayerActionState.WALL_LEAN -> stringResource(R.string.hud_state_cover)
        PlayerActionState.WALL_LEAN_CROUCH -> stringResource(R.string.hud_state_cover_crouch)
        PlayerActionState.COVER_DASH -> stringResource(R.string.hud_state_cover_dash)
        PlayerActionState.HELL_SWEEP -> stringResource(R.string.hud_state_hell_sweep)
        PlayerActionState.SPIN_KICK -> stringResource(R.string.hud_state_spin_kick)
        PlayerActionState.FINISHER -> stringResource(R.string.hud_state_finisher)
        PlayerActionState.STEP_UP -> stringResource(R.string.hud_state_step)
        PlayerActionState.BACK_JUMP -> stringResource(R.string.hud_state_back_jump)
        PlayerActionState.STAGGER -> stringResource(R.string.hud_state_stagger)
        PlayerActionState.JUMP, PlayerActionState.FALL -> stringResource(R.string.hud_state_air)
    }
    Surface(
        color = Color(0xAA14181F),
        shape = RoundedCornerShape(8.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0x388B94A3))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stateLabel,
                style = MaterialTheme.typography.labelSmall,
                color = when (snapshot.actionState) {
                    PlayerActionState.RUN, PlayerActionState.WALL_LEAN, PlayerActionState.SPIN_KICK, PlayerActionState.BACK_JUMP -> BrassPrimary
                    PlayerActionState.COVER_DASH -> CoverDashYellow
                    PlayerActionState.HELL_SWEEP, PlayerActionState.FINISHER -> StealthDetected
                    PlayerActionState.CLIMB, PlayerActionState.MANTLE, PlayerActionState.STEP_UP -> ClimbCyan
                    PlayerActionState.CROUCH_IDLE, PlayerActionState.CROUCH_WALK, PlayerActionState.WALL_LEAN_CROUCH -> StealthHidden
                    else -> ParchmentText
                }
            )
            Text(
                text = String.format(Locale.US, "%.1f m/s", snapshot.speedMps),
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                color = MistText
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = StealthIcons.Height,
                    contentDescription = null,
                    tint = MistText,
                    modifier = Modifier.size(12.dp)
                )
                Text(
                    text = String.format(Locale.US, "%.1fm", snapshot.heightMeters),
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                    color = MistText
                )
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
    val openness by animateFloatAsState(
        targetValue = when (stealthLevel) {
            StealthLevel.HIDDEN -> 0.14f
            StealthLevel.LOW_PROFILE -> 0.42f
            StealthLevel.EXPOSED -> 0.78f
            StealthLevel.CAUTION -> 0.92f
            StealthLevel.DETECTED -> 1.0f
        },
        animationSpec = spring(),
        label = "eye_openness"
    )
    val label = when {
        isLowCeiling && stealthLevel != StealthLevel.DETECTED -> stringResource(R.string.hud_crouch_locked)
        stealthLevel == StealthLevel.HIDDEN -> stringResource(R.string.hud_stealth_hidden)
        stealthLevel == StealthLevel.LOW_PROFILE -> stringResource(R.string.hud_stealth_shadow)
        stealthLevel == StealthLevel.EXPOSED -> stringResource(R.string.hud_stealth_exposed)
        stealthLevel == StealthLevel.CAUTION -> stringResource(R.string.hud_stealth_caution)
        else -> stringResource(R.string.hud_stealth_detected)
    }

    Surface(
        color = CharcoalSurface,
        shape = RoundedCornerShape(20.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, accent.copy(alpha = 0.55f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val eyePath = remember { Path() }
                Canvas(modifier = Modifier.size(width = 24.dp, height = 14.dp)) {
                    val w = size.width
                    val h = size.height
                    val cy = h * 0.5f
                    val halfOpen = (h * 0.46f) * openness
                    eyePath.reset()
                    eyePath.moveTo(0f, cy)
                    eyePath.quadraticTo(w * 0.5f, cy - halfOpen * 2f, w, cy)
                    eyePath.quadraticTo(w * 0.5f, cy + halfOpen * 2f, 0f, cy)
                    eyePath.close()
                    drawPath(eyePath, color = accent, style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round))
                    if (openness > 0.25f) {
                        drawCircle(
                            color = accent,
                            radius = (2.4f + openness * 1.4f).dp.toPx(),
                            center = Offset(w * 0.5f, cy)
                        )
                    }
                }
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    color = accent
                )
            }
            if (detectionProgress > 0.04f) {
                Spacer(modifier = Modifier.height(3.dp))
                Canvas(modifier = Modifier.width(84.dp).height(3.dp)) {
                    drawRect(color = Color(0x44FFFFFF))
                    drawRect(
                        color = accent,
                        size = Size(size.width * detectionProgress.coerceIn(0f, 1f), size.height)
                    )
                }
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

